package com.likhon.totomusic.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QueueLogicTest {

    private val songs150 = (1L..150L).toList()

    @Test
    fun `150 song bag plays every song exactly once before any repeat`() {
        val bag = QueueLogic.shuffleBag(
            songs150, startIndex = 0, key = { it as Any }, random = Random(42)
        )
        assertEquals(150, bag.size)
        assertEquals(songs150.toSet(), bag.toSet())
        assertEquals("no duplicates in one cycle", 150, bag.distinct().size)
    }

    @Test
    fun `tapped song plays first, rest is a full bag`() {
        val bag = QueueLogic.shuffleBag(
            songs150, startIndex = 77, key = { it as Any }, random = Random(7)
        )
        assertEquals(78L, bag.first())
        assertEquals(songs150.toSet(), bag.toSet())
        assertEquals(150, bag.distinct().size)
    }

    @Test
    fun `recently played songs are pushed to the back`() {
        val recent = (1L..20L).toSet()
        val bag = QueueLogic.reshuffleBag(
            songs150,
            avoidFirstKey = null,
            recentKeys = recent.map { it as Any }.toSet(),
            key = { it as Any },
            random = Random(3)
        )
        val first130 = bag.take(130).toSet()
        assertTrue(
            "no recent song in the first 130 of 150",
            first130.intersect(recent).isEmpty()
        )
        assertEquals(recent, bag.takeLast(20).toSet())
    }

    @Test
    fun `reshuffle never starts with the song that just finished`() {
        repeat(50) { seed ->
            val bag = QueueLogic.reshuffleBag(
                songs150,
                avoidFirstKey = 99L,
                key = { it as Any },
                random = Random(seed.toLong())
            )
            assertNotEquals(99L, bag.first())
            assertEquals(150, bag.distinct().size)
        }
    }

    @Test
    fun `consecutive cycles are not the identical order`() {
        val first = QueueLogic.reshuffleBag(
            songs150, avoidFirstKey = null, key = { it as Any }, random = Random(1)
        )
        val second = QueueLogic.reshuffleBag(
            songs150, avoidFirstKey = first.last(), key = { it as Any }, random = Random(2)
        )
        assertNotEquals(first, second)
        assertNotEquals(first.last(), second.first())
    }

    @Test
    fun `small and empty queues are safe`() {
        assertEquals(
            emptyList<Long>(),
            QueueLogic.shuffleBag(emptyList<Long>(), 0, key = { it as Any })
        )
        assertEquals(
            listOf(5L),
            QueueLogic.reshuffleBag(listOf(5L), avoidFirstKey = 5L, key = { it as Any })
        )
        val two = QueueLogic.reshuffleBag(
            listOf(1L, 2L), avoidFirstKey = 1L, key = { it as Any }, random = Random(0)
        )
        assertEquals(2L, two.first())
    }

    @Test
    fun `all recent still returns a full bag`() {
        val bag = QueueLogic.shuffledWithRecentLast(
            songs150,
            recentKeys = songs150.map { it as Any }.toSet(),
            key = { it as Any },
            random = Random(9)
        )
        assertEquals(songs150.toSet(), bag.toSet())
        assertEquals(150, bag.distinct().size)
    }
}
