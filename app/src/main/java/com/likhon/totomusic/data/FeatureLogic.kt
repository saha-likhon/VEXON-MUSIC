package com.likhon.totomusic.data

/**
 * Pure logic for the v3.0.4 feature set (no Android dependencies,
 * unit-tested): A–B loop decisions, drag-reorder moves, seek steps and
 * the volume-button long-press decision.
 */
object FeatureLogic {

    /** Minimum A–B loop length so a loop can never be a zero-width trap. */
    const val MIN_AB_LOOP_MS: Long = 1_000L

    /**
     * Normalises raw A/B points against the track [durationMs].
     * Returns (start, end) with start < end and at least [MIN_AB_LOOP_MS]
     * between them, or null when the points cannot form a loop.
     */
    fun normalizeAbLoop(startMs: Long, endMs: Long, durationMs: Long): Pair<Long, Long>? {
        if (durationMs <= MIN_AB_LOOP_MS) return null
        var start = startMs.coerceIn(0L, durationMs - MIN_AB_LOOP_MS)
        var end = endMs.coerceIn(0L, durationMs)
        if (end < start) {
            val tmp = start; start = end; end = tmp
        }
        if (end - start < MIN_AB_LOOP_MS) {
            end = (start + MIN_AB_LOOP_MS).coerceAtMost(durationMs)
            if (end - start < MIN_AB_LOOP_MS) {
                start = (end - MIN_AB_LOOP_MS).coerceAtLeast(0L)
            }
        }
        return if (end - start >= MIN_AB_LOOP_MS) start to end else null
    }

    /**
     * Where playback should jump to right now for an A–B loop, or null to
     * keep playing. Jumps back to A once the position reaches/passes B
     * (with a small tolerance so the loop point is not overshot audibly).
     */
    fun abLoopJumpTarget(
        positionMs: Long,
        startMs: Long,
        endMs: Long,
        enabled: Boolean,
        toleranceMs: Long = 120L
    ): Long? {
        if (!enabled || startMs < 0L || endMs <= startMs) return null
        return if (positionMs >= endMs - toleranceMs.coerceAtLeast(0L)) startMs else null
    }

    /** Returns a copy of [list] with the item at [from] moved to [to]. */
    fun <T> moved(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        val copy = list.toMutableList()
        val item = copy.removeAt(from)
        copy.add(to, item)
        return copy
    }

    /** Only 5/10/15 second seek steps are offered; anything else becomes 10. */
    fun sanitizeSeekStepSeconds(seconds: Int): Int =
        if (seconds in listOf(5, 10, 15)) seconds else 10

    /** Long-press threshold for volume-button skip, in milliseconds. */
    const val VOLUME_LONG_PRESS_MS: Long = 550L

    /**
     * Decides what a volume-key release means when the long-press-skip
     * option is on: a hold of at least [VOLUME_LONG_PRESS_MS] skips,
     * a short tap adjusts the volume as usual.
     */
    fun volumeKeyAction(heldMs: Long, optionEnabled: Boolean): VolumeKeyAction =
        if (optionEnabled && heldMs >= VOLUME_LONG_PRESS_MS) {
            VolumeKeyAction.SKIP
        } else {
            VolumeKeyAction.VOLUME
        }

    enum class VolumeKeyAction { SKIP, VOLUME }

    /**
     * Orders favourites: songs the user dragged (favPosition >= 0) first in
     * that order, the rest after them by title. [positionOf] returns the
     * stored favPosition for a song id, or -1 when unplaced.
     */
    fun orderFavorites(songs: List<Song>, positionOf: (Long) -> Int): List<Song> =
        songs.sortedWith(
            compareBy<Song> { song ->
                val pos = positionOf(song.id)
                if (pos >= 0) pos else Int.MAX_VALUE
            }.thenBy { it.title.lowercase() }
        )

    /**
     * Reorders [songs] so the same artist rarely plays twice in a row
     * (radio queues): greedy pass that prefers the highest-ranked remaining
     * song whose artist differs from the previous one.
     */
    fun interleaveArtists(songs: List<Song>): List<Song> {
        if (songs.size < 3) return songs
        val remaining = songs.toMutableList()
        val result = mutableListOf<Song>()
        var lastArtist: String? = null
        while (remaining.isNotEmpty()) {
            val pickIndex = remaining.indexOfFirst {
                !it.artist.equals(lastArtist ?: "", ignoreCase = true)
            }.takeIf { it >= 0 } ?: 0
            val pick = remaining.removeAt(pickIndex)
            result += pick
            lastArtist = pick.artist
        }
        return result
    }
}
