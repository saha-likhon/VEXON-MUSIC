package com.likhon.totomusic.player

/**
 * Snapshot of playback for the UI, emitted by [PlayerController.state].
 *
 * [repeatMode] uses Media3 values: 0 = off, 1 = repeat one, 2 = repeat all
 * (Player.REPEAT_MODE_OFF / _ONE / _ALL).
 * [queueIds] are song ids in timeline order; [queueIndex] is the current
 * position in that list (-1 when nothing is loaded).
 * [sleepTimerEndsAt] is an epoch-millis deadline, null when no timer is set.
 */
data class PlayerState(
    val currentSongId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    /** True when playback is intended (incl. buffering); drives play/pause icon. */
    val playWhenReady: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
    val speed: Float = 1f,
    val queueIds: List<Long> = emptyList(),
    val queueIndex: Int = -1,
    val sleepTimerEndsAt: Long? = null,
    /** A–B loop points in ms; -1 when unset. Active only when [abLoopEnabled]. */
    val abLoopStartMs: Long = -1L,
    val abLoopEndMs: Long = -1L,
    val abLoopEnabled: Boolean = false
)
