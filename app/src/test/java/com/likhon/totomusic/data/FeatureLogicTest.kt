package com.likhon.totomusic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureLogicTest {

    private fun song(id: Long, title: String = "Song $id", artist: String = "Artist $id") =
        Song(
            id = id, title = title, artist = artist, album = "Album",
            albumId = id, durationMs = 200_000L, uri = "content://$id",
            path = "/music/$id.mp3", folder = "/music", dateAdded = 0L,
            track = 0, format = "mp3", bitrateKbps = 320, sizeBytes = 1L
        )

    @Test
    fun abLoopNormalizesAndRejectsTinyLoops() {
        assertEquals(10_000L to 40_000L, FeatureLogic.normalizeAbLoop(10_000, 40_000, 200_000))
        // Reversed points are swapped.
        assertEquals(10_000L to 40_000L, FeatureLogic.normalizeAbLoop(40_000, 10_000, 200_000))
        // Too-close points widen to the minimum loop length.
        val widened = FeatureLogic.normalizeAbLoop(10_000, 10_200, 200_000)
        assertTrue(widened != null && widened.second - widened.first >= 1_000L)
        // A track shorter than the minimum cannot loop.
        assertNull(FeatureLogic.normalizeAbLoop(0, 500, 800))
    }

    @Test
    fun abLoopJumpsBackAtBOnlyWhenEnabled() {
        assertEquals(10_000L, FeatureLogic.abLoopJumpTarget(39_950, 10_000, 40_000, true))
        assertNull(FeatureLogic.abLoopJumpTarget(30_000, 10_000, 40_000, true))
        assertNull(FeatureLogic.abLoopJumpTarget(45_000, 10_000, 40_000, false))
        assertNull(FeatureLogic.abLoopJumpTarget(45_000, -1, -1, true))
    }

    @Test
    fun movedReordersAndGuardsBounds() {
        assertEquals(listOf(2, 3, 1, 4), FeatureLogic.moved(listOf(1, 2, 3, 4), 0, 2))
        assertEquals(listOf(1, 4, 2, 3), FeatureLogic.moved(listOf(1, 2, 3, 4), 3, 1))
        assertEquals(listOf(1, 2, 3), FeatureLogic.moved(listOf(1, 2, 3), -1, 2))
        assertEquals(listOf(1, 2, 3), FeatureLogic.moved(listOf(1, 2, 3), 0, 9))
        assertEquals(listOf(1, 2, 3), FeatureLogic.moved(listOf(1, 2, 3), 1, 1))
    }

    @Test
    fun seekStepOnlyAllows5_10_15() {
        assertEquals(5, FeatureLogic.sanitizeSeekStepSeconds(5))
        assertEquals(15, FeatureLogic.sanitizeSeekStepSeconds(15))
        assertEquals(10, FeatureLogic.sanitizeSeekStepSeconds(7))
        assertEquals(10, FeatureLogic.sanitizeSeekStepSeconds(0))
    }

    @Test
    fun volumeLongPressSkipsShortTapAdjusts() {
        assertEquals(
            FeatureLogic.VolumeKeyAction.SKIP,
            FeatureLogic.volumeKeyAction(600, optionEnabled = true)
        )
        assertEquals(
            FeatureLogic.VolumeKeyAction.VOLUME,
            FeatureLogic.volumeKeyAction(120, optionEnabled = true)
        )
        assertEquals(
            FeatureLogic.VolumeKeyAction.VOLUME,
            FeatureLogic.volumeKeyAction(2_000, optionEnabled = false)
        )
    }

    @Test
    fun favoritesKeepDraggedOrderThenTitle() {
        val songs = listOf(song(1, "Banana"), song(2, "Apple"), song(3, "Cherry"))
        val positions = mapOf(3L to 0, 1L to 1)
        val ordered = FeatureLogic.orderFavorites(songs) { positions[it] ?: -1 }
        assertEquals(listOf(3L, 1L, 2L), ordered.map { it.id })
    }

    @Test
    fun interleaveAvoidsSameArtistTwiceInARow() {
        val songs = listOf(
            song(1, artist = "A"), song(2, artist = "A"), song(3, artist = "A"),
            song(4, artist = "B"), song(5, artist = "C"), song(6, artist = "B")
        )
        val result = FeatureLogic.interleaveArtists(songs)
        assertEquals(songs.map { it.id }.toSet(), result.map { it.id }.toSet())
        var backToBack = 0
        for (i in 1 until result.size) {
            if (result[i].artist == result[i - 1].artist) backToBack++
        }
        assertEquals(0, backToBack)
    }

    @Test
    fun radioQueueHasNoVersionDuplicatesOrArtistRuns() {
        val seed = song(1, title = "Tum Hi Ho", artist = "Arijit")
        val library = mutableListOf(seed)
        library += song(2, title = "Tum Hi Ho (Lofi Remix)", artist = "Arijit")
        for (i in 3..60) {
            library += song(
                i.toLong(),
                title = "Track $i",
                artist = if (i % 3 == 0) "Arijit" else "Artist ${i % 7}"
            )
        }
        val queue = SuggestionLogic.radioQueue(seed, library, limit = 30)
        assertEquals(1L, queue.first().id)
        assertTrue(queue.none { it.id == 2L })
        val keys = queue.map { SuggestionLogic.normalizedTitleKey(it.title) }
        assertEquals(keys.size, keys.toSet().size)
        var runs = 0
        for (i in 2 until queue.size) {
            if (queue[i].artist == queue[i - 1].artist) runs++
        }
        assertTrue("same-artist runs: $runs", runs <= 2)
    }

    @Test
    fun abLoopAtTrackEndJumpsEarlierWithTolerance() {
        // B at the very end: default tolerance would overshoot into the
        // next song between polls; the wider tolerance jumps in time.
        assertNull(FeatureLogic.abLoopJumpTarget(199_500, 180_000, 200_000, true))
        assertEquals(
            180_000L,
            FeatureLogic.abLoopJumpTarget(199_500, 180_000, 200_000, true, toleranceMs = 1_100)
        )
    }

    @Test
    fun radioQueueTinyLibrariesDoNotHangOrCrash() {
        val seed = song(1, title = "Only Song", artist = "A")
        assertEquals(listOf(1L), SuggestionLogic.radioQueue(seed, listOf(seed)).map { it.id })
        assertEquals(listOf(1L), SuggestionLogic.radioQueue(seed, emptyList()).map { it.id })
        val two = listOf(seed, song(2, title = "Second", artist = "B"))
        assertEquals(listOf(1L, 2L), SuggestionLogic.radioQueue(seed, two).map { it.id })
        // All same artist / unknown artist: caps relax, queue still fills.
        val unknown = listOf(seed) + (2..10).map {
            song(it.toLong(), title = "Track $it", artist = "<unknown>")
        }
        val queue = SuggestionLogic.radioQueue(seed, unknown, limit = 10)
        assertEquals(10, queue.size)
        assertEquals(queue.map { it.id }.toSet().size, queue.size)
    }
}
