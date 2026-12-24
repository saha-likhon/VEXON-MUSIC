package com.likhon.totomusic.player

import kotlin.random.Random

/**
 * Pure queue-ordering logic (no Android dependencies, unit-tested on the JVM).
 *
 * Shuffle is a "bag": the whole queue is shuffled once and every song plays
 * exactly once before any song can repeat. This replaces ExoPlayer's
 * shuffleModeEnabled, whose order was never persisted (restore created a new
 * order, so already-played songs came back while others never played) and
 * whose repeat-all wrap replayed the identical cycle.
 */
object QueueLogic {

    /**
     * Builds a shuffled playback order for [items].
     *
     * The item at [startIndex] (the song the user tapped) plays first; the
     * rest is shuffled with recently played songs pushed to the back, so a
     * fresh shuffle does not immediately replay what was just heard. Every
     * item appears exactly once.
     */
    fun <T> shuffleBag(
        items: List<T>,
        startIndex: Int,
        recentKeys: Set<Any> = emptySet(),
        key: (T) -> Any,
        random: Random = Random.Default
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val start = startIndex.coerceIn(items.indices)
        val first = items[start]
        val rest = items.filterIndexed { index, _ -> index != start }
        return listOf(first) + shuffledWithRecentLast(rest, recentKeys, key, random)
    }

    /**
     * A fresh bag for a new cycle (repeat-all wrap / replay after the queue
     * ended). The first song is never [avoidFirstKey] (the song that just
     * finished) when the queue has more than one distinct song, so the same
     * song never plays twice in a row across the wrap.
     */
    fun <T> reshuffleBag(
        items: List<T>,
        avoidFirstKey: Any?,
        recentKeys: Set<Any> = emptySet(),
        key: (T) -> Any,
        random: Random = Random.Default
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val bag = shuffledWithRecentLast(items, recentKeys, key, random).toMutableList()
        if (avoidFirstKey != null && key(bag.first()) == avoidFirstKey) {
            val swapIndex = bag.indexOfFirst { key(it) != avoidFirstKey }
            if (swapIndex > 0) {
                val tmp = bag[0]
                bag[0] = bag[swapIndex]
                bag[swapIndex] = tmp
            }
        }
        return bag
    }

    /**
     * Shuffles [items] with recently played songs at the back. Fresh songs
     * come first (shuffled), then recent songs (shuffled). If everything is
     * recent, the whole list is simply shuffled — nothing is dropped.
     */
    fun <T> shuffledWithRecentLast(
        items: List<T>,
        recentKeys: Set<Any>,
        key: (T) -> Any,
        random: Random = Random.Default
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val (recent, fresh) = items.partition { key(it) in recentKeys }
        if (fresh.isEmpty() || recent.isEmpty()) return items.shuffled(random)
        return fresh.shuffled(random) + recent.shuffled(random)
    }
}
