package com.likhon.totomusic.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.likhon.totomusic.data.FeatureLogic
import com.likhon.totomusic.data.SettingsStore
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI-facing playback controller. Talks to [PlaybackService] through a
 * MediaController; all calls are safe before the connection completes
 * (a pending play/restore request runs as soon as it connects).
 *
 * Queue, position, shuffle, repeat and speed are persisted to
 * SharedPreferences "player_state" so [restore] can rebuild the last
 * session paused. The home-screen widget is refreshed on song/play changes.
 *
 * Shuffle (v3.0.4) is our own no-repeat "bag" (see [QueueLogic]): the queue
 * itself is stored in shuffled playback order and ExoPlayer's
 * shuffleModeEnabled stays off. The old approach never persisted ExoPlayer's
 * shuffle order, so after a restore already-played songs came back while
 * others never played, and repeat-all replayed the identical cycle.
 */
class PlayerController(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Called when a new song actually starts (for play-count recording). */
    var onSongStarted: ((Long) -> Unit)? = null

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    @Volatile private var lockScreenArtwork = true

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            SettingsStore(appContext).settings.collect { value ->
                lockScreenArtwork = value.lockScreenPlayer
            }
        }
    }

    /** Songs backing the current queue, in playback (timeline) order. */
    private var queueSongs: List<Song> = emptyList()

    /** Queue in its original (unshuffled) order, for shuffle-off restore. */
    private var originalOrder: List<Song> = emptyList()

    /** Our shuffle flag; ExoPlayer's shuffleModeEnabled is always off. */
    private var shuffleEnabled: Boolean = false

    /** Song ids already played in this queue cycle (shuffle bag tracking). */
    private val playedIds = mutableSetOf<Long>()

    /** Recent play history (newest last), used to push repeats to the back. */
    private val playHistory = mutableListOf<Long>()

    /** Last known position/song, so a transition can save the previous song. */
    private var lastKnownSongId: Long? = null
    private var lastKnownPositionMs: Long = 0L
    private var lastKnownDurationMs: Long = 0L

    /** True when the next media-item transition is a deliberate new start. */
    private var expectStart: Boolean = false

    private var scope: CoroutineScope? = null
    private var sleepJob: Job? = null
    private var pollCount: Int = 0

    /** Foreground polls at 250 ms for a smooth seekbar; background at 1 s. */
    @Volatile private var appInForeground: Boolean = true

    /**
     * Restore guard: while a restored queue is settling, a transition/pause
     * save must not overwrite the saved exact position with 0 before the
     * player's seek to that position is reflected back to us.
     */
    private var restoreGuardSongId: Long? = null
    private var restoreGuardPositionMs: Long = 0L

    /** Last queue/original id lists written, to skip rewriting them every second. */
    private var lastSavedQueueIds: List<Long>? = null
    private var lastSavedOriginalIds: List<Long>? = null


    private val pollRunnable = object : Runnable {
        override fun run() {
            val c = controller ?: return
            val position = c.currentPosition.coerceAtLeast(0L)
            val duration = c.duration.coerceAtLeast(0L)
            // Perf: when paused and nothing changed, do not emit state
            // (avoids recomposing the whole UI twice a second) and poll slower.
            if (!c.isPlaying && !c.playWhenReady &&
                position == _state.value.positionMs &&
                _state.value.isPlaying == c.isPlaying
            ) {
                // Keep lastKnown fresh even on the slow path: after a seek
                // while paused this branch is taken, and a stale value here
                // would save the wrong per-song position on track change.
                lastKnownSongId = c.currentMediaItem?.mediaId?.toLongOrNull()
                lastKnownPositionMs = position
                if (duration > 0L) lastKnownDurationMs = duration
                mainHandler.postDelayed(this, pollIntervalMs() * 2)
                return
            }
            // A–B loop: jump back to A when playback reaches B.
            val ab = _state.value
            // When B sits at/near the track end, jump earlier: the poll
            // runs every 250 ms (1 s in background), so a 120 ms tolerance
            // could overshoot the end, auto-advance to the next song and
            // clear the loop instead of looping.
            val abTolerance = if (duration > 0L && duration - ab.abLoopEndMs < 1_300L) {
                if (appInForeground) 400L else 1_100L
            } else 120L
            val abTarget = FeatureLogic.abLoopJumpTarget(
                position, ab.abLoopStartMs, ab.abLoopEndMs, ab.abLoopEnabled,
                toleranceMs = abTolerance
            )
            if (abTarget != null && c.isPlaying) {
                c.seekTo(abTarget)
            }
            _state.update {
                it.copy(
                    positionMs = position,
                    durationMs = if (duration > 0L) duration else it.durationMs,
                    isPlaying = c.isPlaying,
                    playWhenReady = c.playWhenReady
                )
            }
            lastKnownSongId = c.currentMediaItem?.mediaId?.toLongOrNull()
            lastKnownPositionMs = position
            if (duration > 0L) lastKnownDurationMs = duration
            // Persist position every ~1 s so a process death (app swiped
            // away from recents) still resumes at the exact spot. The old
            // ~5 s interval lost several seconds of long audio.
            // Foreground: save every 4th 250 ms poll. Background polls are
            // already 1 s apart, so save on each one. Either way the exact
            // position is persisted about once a second while playing.
            if (c.isPlaying && (!appInForeground || ++pollCount % 4 == 0)) saveState()
            mainHandler.postDelayed(this, pollIntervalMs())
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromPlayer()
            // Commit on pause so the exact position survives process death.
            saveState(commit = !isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                // Last song finished: no transition follows, so clear its
                // per-song resume position here, or reopening it would
                // resume seconds before the end.
                _state.value.currentSongId?.let { clearSavedPosition(it) }
                controller?.currentMediaItem?.mediaId?.toLongOrNull()
                    ?.let { clearSavedPosition(it) }
            }
            syncFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val previousId = _state.value.currentSongId
            val newId = mediaItem?.mediaId?.toLongOrNull()
            // Save the outgoing song's exact position (long-audio resume);
            // a song that played to the end clears its saved position.
            if (previousId != null && previousId != newId) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    clearSavedPosition(previousId)
                } else if (lastKnownSongId == previousId) {
                    saveSongPosition(previousId, lastKnownPositionMs, lastKnownDurationMs)
                }
            }
            if (newId != null && newId != previousId) {
                // A–B loop belongs to one song only.
                if (_state.value.abLoopEnabled || _state.value.abLoopStartMs >= 0L) {
                    _state.update {
                        it.copy(abLoopStartMs = -1L, abLoopEndMs = -1L, abLoopEnabled = false)
                    }
                }
                playedIds += newId
                playHistory += newId
                if (playHistory.size > 50) {
                    playHistory.subList(0, playHistory.size - 50).clear()
                }
            }
            // Repeat-all wrap with shuffle on: build a fresh bag for the
            // upcoming songs instead of replaying the identical cycle.
            if (shuffleEnabled && reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
                _state.value.repeatMode == Player.REPEAT_MODE_ALL && queueSongs.size > 1
            ) {
                playedIds.clear()
                if (newId != null) playedIds += newId
                val recentKeys = playHistory.takeLast(10)
                    .filter { it != newId }.map { it as Any }.toSet()
                controller?.let { c ->
                    val upcoming = queueSongs.drop(c.currentMediaItemIndex + 1)
                    if (upcoming.isNotEmpty()) {
                        reorderUpcoming(
                            c,
                            QueueLogic.shuffledWithRecentLast(
                                upcoming, recentKeys, key = { it.id as Any }
                            )
                        )
                    }
                }
            }
            syncFromPlayer()
            saveState()
            if (newId != null) {
                val started = expectStart ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT ||
                    (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK && newId != previousId)
                if (started) {
                    expectStart = false
                    onSongStarted?.invoke(newId)
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            // Shuffle is managed by our bag; ExoPlayer's own shuffle stays
            // off. If anything turns it on, turn it back off.
            if (shuffleModeEnabled) controller?.shuffleModeEnabled = false
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromPlayer()
            saveState()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            _state.update { it.copy(speed = playbackParameters.speed) }
            saveState()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncFromPlayer()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            syncFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "Playback error", error)
            Toast.makeText(
                appContext,
                "Couldn't play this song (${error.errorCodeName})",
                Toast.LENGTH_LONG
            ).show()
            // Re-prepare so the next play tap can actually retry; after an
            // error ExoPlayer ignores play() until prepare() is called again.
            controller?.let { if (it.mediaItemCount > 0) it.prepare() }
            syncFromPlayer()
        }
    }

    // --- Connection -------------------------------------------------------------

    fun connect() {
        if (controller != null || controllerFuture != null) return
        if (scope == null) scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val token = SessionToken(
            appContext,
            ComponentName(appContext, PlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val connected = future.get()
                    controller = connected
                    connected.addListener(playerListener)
                    syncFromPlayer()
                    startPolling()
                    val pending = pendingAction
                    pendingAction = null
                    // A failing restore/play request must not crash startup.
                    try {
                        pending?.invoke(connected)
                    } catch (e: Exception) {
                        Log.e(TAG, "Pending playback action failed", e)
                    }
                } catch (e: Exception) {
                    // Service unavailable; a later connect() can retry.
                    controllerFuture = null
                }
            },
            { runnable -> mainHandler.post(runnable) }
        )
    }

    fun release() {
        saveState(commit = true)
        mainHandler.removeCallbacks(pollRunnable)
        sleepJob?.cancel()
        sleepJob = null
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        controllerFuture = null
        pendingAction = null
        scope?.cancel()
        scope = null
    }

    // --- Playback commands --------------------------------------------------------

    fun playQueue(
        songs: List<Song>,
        startIndex: Int,
        shuffle: Boolean = false,
        recentIds: List<Long> = emptyList()
    ) {
        if (songs.isEmpty()) return
        val start = startIndex.coerceIn(0, songs.lastIndex)
        val recentKeys = recentIds.map { it as Any }.toSet()
        val ordered: List<Song>
        val startPosition: Int
        if (shuffle && start > 0) {
            // A specific song was chosen: it plays first, the rest is a bag.
            ordered = QueueLogic.shuffleBag(songs, start, recentKeys, key = { it.id as Any })
            startPosition = 0
        } else if (shuffle) {
            // Shuffle button: random first song too (not always list[0]),
            // recently played songs pushed to the back of the bag.
            ordered = QueueLogic.reshuffleBag(
                songs, avoidFirstKey = null, recentKeys = recentKeys, key = { it.id as Any }
            )
            startPosition = 0
        } else {
            ordered = songs
            startPosition = start
        }
        val c = controller
        if (c == null) {
            pendingAction = { connected ->
                doPlayQueue(connected, songs, ordered, startPosition, shuffle)
            }
            connect()
        } else {
            doPlayQueue(c, songs, ordered, startPosition, shuffle)
        }
    }

    private fun doPlayQueue(
        c: MediaController,
        original: List<Song>,
        ordered: List<Song>,
        startPosition: Int,
        shuffle: Boolean
    ) {
        restoreGuardSongId = null
        originalOrder = original
        queueSongs = ordered
        shuffleEnabled = shuffle
        playedIds.clear()
        ordered.getOrNull(startPosition)?.let { first ->
            playedIds += first.id
            playHistory += first.id
        }
        expectStart = true
        c.shuffleModeEnabled = false
        c.repeatMode = _state.value.repeatMode
        c.setPlaybackSpeed(_state.value.speed)
        val startSong = ordered.getOrNull(startPosition)
        val resumeMs = startSong?.let { savedPositionFor(it) } ?: 0L
        c.setMediaItems(ordered.map { it.toMediaItem() }, startPosition, resumeMs)
        c.prepare()
        c.play()
        syncFromPlayer()
        saveState()
    }

    /** Immediate sync when the app returns to the foreground. */
    fun syncNow() {
        appInForeground = true
        if (controller == null) {
            connect()
            return
        }
        syncFromPlayer()
        // Restart the poll loop right away instead of waiting for the next
        // scheduled tick, so the seekbar is correct the moment the user
        // sees it (the old behaviour showed a position seconds behind).
        mainHandler.removeCallbacks(pollRunnable)
        pollCount = 0
        mainHandler.post(pollRunnable)
    }

    /** Exact-position save when the app goes to the background. */
    fun saveNow() {
        appInForeground = false
        syncFromPlayer()
        saveState(commit = true)
    }

    private fun pollIntervalMs(): Long =
        if (appInForeground) POLL_INTERVAL_MS else BACKGROUND_POLL_INTERVAL_MS

    fun toggle() {
        val c = controller
        if (c == null) {
            connect()
            return
        }
        if (c.mediaItemCount == 0) return
        if (c.playbackState == Player.STATE_ENDED) {
            // Queue finished: replay. With shuffle on, build a fresh bag
            // whose first song is not the one that just ended.
            if (shuffleEnabled && queueSongs.size > 1) {
                val lastId = c.currentMediaItem?.mediaId?.toLongOrNull()
                val recentKeys = playHistory.takeLast(10)
                    .filter { it != lastId }.map { it as Any }.toSet()
                val ordered = QueueLogic.reshuffleBag(
                    queueSongs, avoidFirstKey = lastId, recentKeys = recentKeys,
                    key = { it.id as Any }
                )
                doPlayQueue(c, originalOrder.ifEmpty { queueSongs }, ordered, 0, shuffle = true)
            } else {
                expectStart = true
                c.seekTo(0, 0L)
                c.prepare()
                c.play()
                syncFromPlayer()
                saveState()
            }
            return
        }
        if (c.playWhenReady) {
            c.pause()
        } else {
            // After an error (or before first prepare) play() alone is a
            // no-op; prepare first so the tap really starts playback.
            if (c.playbackState == Player.STATE_IDLE || c.playerError != null) {
                c.prepare()
            }
            c.volume = 1f
            c.play()
        }
        syncFromPlayer()
        saveState()
    }

    /** TWS mode: resume if a queue is loaded and currently paused. */
    fun resumeIfLoaded() {
        val c = controller ?: return
        if (c.mediaItemCount == 0 || c.playWhenReady) return
        if (c.playbackState == Player.STATE_IDLE || c.playerError != null) c.prepare()
        c.volume = 1f; c.play(); syncFromPlayer()
    }
    fun pausePlayback() {
        val c = controller ?: return
        if (c.playWhenReady) { c.pause(); syncFromPlayer(); saveState(commit = true) }
    }

    /** Snapshot the outgoing song's exact position before a manual skip. */
    private fun saveOutgoingPosition(c: MediaController) {
        val id = c.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        saveSongPosition(id, c.currentPosition.coerceAtLeast(0L),
            c.duration.coerceAtLeast(0L))
    }

    fun next() {
        val c = controller ?: return
        saveOutgoingPosition(c)
        expectStart = true
        // Skipping while paused only moves the cue point; it stays paused.
        c.seekToNextMediaItem()
        syncFromPlayer()
    }

    fun previous() {
        val c = controller ?: return
        saveOutgoingPosition(c)
        // ExoPlayer restarts the song when >3 s in; only count a real skip.
        expectStart = c.currentPosition <= RESTART_THRESHOLD_MS
        c.seekToPreviousMediaItem()
        syncFromPlayer()
    }

    fun seekTo(ms: Long) {
        val c = controller ?: return
        val duration = c.duration
        val target = if (duration > 0L) ms.coerceIn(0L, duration) else ms.coerceAtLeast(0L)
        // A deliberate seek ends any restore guard (seeking to 0 is real).
        restoreGuardSongId = null
        c.seekTo(target)
        _state.update { it.copy(positionMs = target) }
        lastKnownSongId = c.currentMediaItem?.mediaId?.toLongOrNull()
        lastKnownPositionMs = target
        if (duration > 0L) lastKnownDurationMs = duration
        saveState()
    }

    /** Fresh (songId, positionMs) straight from the player, for pinning a
     *  bookmark at the exact tap moment instead of the last poll value. */
    fun currentMoment(): Pair<Long, Long>? {
        val c = controller ?: return null
        val id = c.currentMediaItem?.mediaId?.toLongOrNull() ?: return null
        return id to c.currentPosition.coerceAtLeast(0L)
    }

    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        seekTo(c.currentPosition + deltaMs)
    }

    /** Sets A–B loop points (normalised); enables the loop when valid. */
    fun setAbLoop(startMs: Long, endMs: Long, enabled: Boolean = true) {
        val duration = _state.value.durationMs
            .takeIf { it > 0L } ?: controller?.duration?.coerceAtLeast(0L) ?: 0L
        val normalized = FeatureLogic.normalizeAbLoop(startMs, endMs, duration)
        if (normalized == null) {
            _state.update {
                it.copy(abLoopStartMs = -1L, abLoopEndMs = -1L, abLoopEnabled = false)
            }
            return
        }
        _state.update {
            it.copy(
                abLoopStartMs = normalized.first,
                abLoopEndMs = normalized.second,
                abLoopEnabled = enabled
            )
        }
        // If playback is already past B, jump into the loop right away.
        val c = controller
        if (enabled && c != null && c.currentPosition >= normalized.second) {
            c.seekTo(normalized.first)
        }
    }

    fun setAbLoopEnabled(enabled: Boolean) {
        val s = _state.value
        if (s.abLoopStartMs < 0L || s.abLoopEndMs <= s.abLoopStartMs) return
        _state.update { it.copy(abLoopEnabled = enabled) }
        val c = controller
        if (enabled && c != null && c.currentPosition >= s.abLoopEndMs) {
            c.seekTo(s.abLoopStartMs)
        }
    }

    fun clearAbLoop() {
        _state.update {
            it.copy(abLoopStartMs = -1L, abLoopEndMs = -1L, abLoopEnabled = false)
        }
    }

    fun setShuffle(enabled: Boolean) {
        if (enabled == shuffleEnabled) {
            _state.update { it.copy(shuffle = enabled) }
            return
        }
        shuffleEnabled = enabled
        // Persist the flag itself even when no queue is loaded yet
        // (saveState below is a no-op with an empty queue).
        prefs.edit().putBoolean(KEY_SHUFFLE, enabled).apply()
        val c = controller
        if (c != null && c.mediaItemCount > 1 && queueSongs.size == c.mediaItemCount) {
            c.shuffleModeEnabled = false
            val upcoming = queueSongs.drop(c.currentMediaItemIndex + 1)
            if (upcoming.isNotEmpty()) {
                val desired = if (enabled) {
                    // Bag for what is left: songs not yet played in this
                    // cycle first (shuffled), already-played ones at the
                    // back. If everything already played, fresh bag.
                    val unplayed = upcoming.filter { it.id !in playedIds }
                    val alreadyPlayed = upcoming.filter { it.id in playedIds }
                    if (unplayed.isEmpty()) {
                        QueueLogic.shuffledWithRecentLast(
                            upcoming,
                            playHistory.takeLast(10).map { it as Any }.toSet(),
                            key = { it.id as Any }
                        )
                    } else {
                        QueueLogic.shuffledWithRecentLast(
                            unplayed,
                            playHistory.takeLast(10).map { it as Any }.toSet(),
                            key = { it.id as Any }
                        ) + alreadyPlayed.shuffled()
                    }
                } else {
                    // Back to the original order for the upcoming songs.
                    val orderIndex = HashMap<Long, MutableList<Int>>()
                    originalOrder.forEachIndexed { index, song ->
                        orderIndex.getOrPut(song.id) { mutableListOf() } += index
                    }
                    upcoming.sortedBy { song ->
                        val indices = orderIndex[song.id]
                        if (indices.isNullOrEmpty()) Int.MAX_VALUE else indices.removeAt(0)
                    }
                }
                reorderUpcoming(c, desired)
            }
        }
        _state.update { it.copy(shuffle = enabled) }
        syncFromPlayer()
        saveState()
    }

    /**
     * Reorders the upcoming queue items (after the current song) to match
     * [desired] using moveMediaItem, so playback of the current song is
     * never interrupted. [desired] must contain exactly the upcoming songs.
     */
    private fun reorderUpcoming(c: MediaController, desired: List<Song>) {
        val firstUpcoming = c.currentMediaItemIndex + 1
        if (firstUpcoming >= c.mediaItemCount) return
        val working = queueSongs.toMutableList()
        for (offset in desired.indices) {
            val targetPos = firstUpcoming + offset
            if (targetPos >= working.size) break
            if (working[targetPos].id == desired[offset].id) continue
            val foundAt = (targetPos + 1 until working.size)
                .firstOrNull { working[it].id == desired[offset].id } ?: continue
            c.moveMediaItem(foundAt, targetPos)
            val moved = working.removeAt(foundAt)
            working.add(targetPos, moved)
        }
        queueSongs = working
    }

    /** Cycles repeat: off -> all -> one -> off. */
    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        _state.update { it.copy(repeatMode = next) }
        controller?.repeatMode = next
        syncFromPlayer()
        saveState()
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3f)
        _state.update { it.copy(speed = clamped) }
        controller?.setPlaybackSpeed(clamped)
        saveState()
    }

    /** Pauses playback after [minutes]; null (or <= 0) cancels the timer. */
    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerEndsAt = null) }
            return
        }
        if (scope == null) scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepTimerEndsAt = endsAt) }
        sleepJob = scope?.launch {
            val totalMs = minutes * 60_000L
            val fadeMs = 10_000L
            if (totalMs > fadeMs) delay(totalMs - fadeMs) else delay(totalMs)
            // Fade volume out over the last 10 seconds.
            val steps = 20
            for (i in steps downTo 0) {
                controller?.volume = i.toFloat() / steps
                delay(fadeMs / steps)
            }
            controller?.pause()
            controller?.volume = 1f
            _state.update { it.copy(sleepTimerEndsAt = null, isPlaying = false) }
            syncFromPlayer()
            saveState()
        }
    }

    /** Pauses and rewinds to the start of the current song, keeping the queue. */
    fun stop() {
        val c = controller ?: return
        c.pause()
        c.currentMediaItem?.mediaId?.toLongOrNull()?.let { clearSavedPosition(it) }
        c.seekTo(0L)
        syncFromPlayer()
        saveState()
    }

    /** Inserts [song] right after the current song; starts a queue if empty. */
    fun playNext(song: Song) {
        val c = controller
        if (c == null || c.mediaItemCount == 0) { playQueue(listOf(song), 0); return }
        val insertAt = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItem(insertAt, song.toMediaItem())
        queueSongs = queueSongs.toMutableList().also {
            it.add(insertAt.coerceAtMost(it.size), song)
        }
        if (originalOrder.none { it.id == song.id }) originalOrder = originalOrder + song
        Toast.makeText(appContext, "Playing next: ${song.title}", Toast.LENGTH_SHORT).show()
        syncFromPlayer(); saveState()
    }

    /** Appends [song] to the end of the queue; starts a queue if empty. */
    fun addToQueue(song: Song) {
        val c = controller
        if (c == null || c.mediaItemCount == 0) { playQueue(listOf(song), 0); return }
        c.addMediaItem(song.toMediaItem())
        queueSongs = queueSongs + song
        if (originalOrder.none { it.id == song.id }) originalOrder = originalOrder + song
        Toast.makeText(appContext, "Added to queue: ${song.title}", Toast.LENGTH_SHORT).show()
        syncFromPlayer(); saveState()
    }

    /** Smart shuffle: a no-repeat bag with recently played songs at the back. */
    fun smartShuffle(songs: List<Song>, recentIds: List<Long>) {
        if (songs.isEmpty()) return
        playQueue(songs, 0, shuffle = true, recentIds = recentIds.take(30))
        Toast.makeText(appContext, "Smart shuffle on", Toast.LENGTH_SHORT).show()
    }

    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        if (index != c.currentMediaItemIndex) saveOutgoingPosition(c)
        expectStart = true
        c.seekTo(index, 0L)
        if (c.playbackState == Player.STATE_IDLE || c.playerError != null) c.prepare()
        c.play()
        syncFromPlayer()
        saveState()
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.removeMediaItem(index)
        if (index in queueSongs.indices) {
            val removed = queueSongs[index]
            queueSongs = queueSongs.toMutableList().also { it.removeAt(index) }
            if (queueSongs.none { it.id == removed.id }) {
                originalOrder = originalOrder.filter { it.id != removed.id }
            }
        }
        syncFromPlayer()
        saveState()
    }

    fun moveQueueItem(from: Int, to: Int) {
        val c = controller ?: return
        if (from !in 0 until c.mediaItemCount || to !in 0 until c.mediaItemCount) return
        if (from == to) return
        c.moveMediaItem(from, to)
        if (from in queueSongs.indices && to in queueSongs.indices) {
            queueSongs = queueSongs.toMutableList().also {
                val item = it.removeAt(from)
                it.add(to, item)
            }
            // A manual reorder while shuffle is off IS the new original
            // order; otherwise toggling shuffle on/off would silently
            // revert the user's drag. While shuffle is on, the bag order
            // (queueSongs) is what matters and playedIds stay valid.
            if (!shuffleEnabled) originalOrder = queueSongs
        }
        syncFromPlayer()
        saveState()
    }

    /**
     * Rebuilds the saved queue (ids/index/position/shuffle/repeat/speed) from
     * SharedPreferences, prepared but paused. No-op when nothing was saved or
     * none of the saved songs still exist in [songs].
     */
    fun restore(songs: List<Song>) {
        if (songs.isEmpty()) return
        val savedIds = prefs.getString(KEY_QUEUE_IDS, null)
            ?.split(",")
            ?.mapNotNull { it.trim().toLongOrNull() }
            .orEmpty()
        if (savedIds.isEmpty()) return

        val byId = songs.associateBy { it.id }
        val restored = savedIds.mapNotNull { byId[it] }
        if (restored.isEmpty()) return

        val savedOriginalIds = prefs.getString(KEY_ORIGINAL_IDS, null)
            ?.split(",")
            ?.mapNotNull { it.trim().toLongOrNull() }
            .orEmpty()
        val savedCurrentId = prefs.getLong(KEY_CURRENT_ID, -1L)
        val savedIndex = prefs.getInt(KEY_QUEUE_INDEX, 0)
        // Prefer the saved index when it still points at the saved song:
        // with duplicate songs in the queue, indexOfFirst would jump to
        // the first copy instead of the one that was actually playing.
        val index = if (savedIndex in restored.indices &&
            restored[savedIndex].id == savedCurrentId
        ) {
            savedIndex
        } else {
            val indexFromId = restored.indexOfFirst { it.id == savedCurrentId }
            if (indexFromId >= 0) indexFromId
            else savedIndex.coerceIn(0, restored.lastIndex)
        }
        val position = prefs.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L)
        val shuffle = prefs.getBoolean(KEY_SHUFFLE, false)
        val repeat = prefs.getInt(KEY_REPEAT_MODE, Player.REPEAT_MODE_OFF)
        val speed = prefs.getFloat(KEY_SPEED, 1f).coerceIn(0.25f, 3f)

        val action: (MediaController) -> Unit = { c ->
            queueSongs = restored
            originalOrder = savedOriginalIds.mapNotNull { byId[it] }
                .ifEmpty { restored }
            shuffleEnabled = shuffle
            playedIds.clear()
            playedIds += restored.take(index + 1).map { it.id }
            _state.update { it.copy(shuffle = shuffle, repeatMode = repeat, speed = speed) }
            c.shuffleModeEnabled = false
            c.repeatMode = repeat
            c.setPlaybackSpeed(speed)
            expectStart = false
            val exactPosition = restored.getOrNull(index)
                ?.let { savedPositionFor(it) }
                ?.takeIf { it > position } ?: position
            // Guard the saved position until the player reflects the seek:
            // transition/pause saves in between would write position 0.
            restoreGuardSongId = restored.getOrNull(index)?.id
            restoreGuardPositionMs = exactPosition
            c.setMediaItems(restored.map { it.toMediaItem() }, index, exactPosition)
            c.prepare()
            // Deliberately not playing: resume is the user's tap.
            syncFromPlayer()
            _state.update {
                it.copy(positionMs = exactPosition, isPlaying = false, playWhenReady = false)
            }
        }
        val c = controller
        if (c == null) {
            // A pending explicit play request wins over restore.
            if (pendingAction == null) pendingAction = action
            connect()
        } else if (c.mediaItemCount == 0) {
            try {
                action(c)
            } catch (e: Exception) {
                Log.e(TAG, "Queue restore failed", e)
            }
        }
    }

    // --- Internals ----------------------------------------------------------------

    private fun startPolling() {
        mainHandler.removeCallbacks(pollRunnable)
        pollCount = 0
        mainHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS)
    }

    private fun syncFromPlayer() {
        val c = controller ?: return
        val previous = _state.value
        val item = c.currentMediaItem
        val metadata = item?.mediaMetadata
        val queueIds = List(c.mediaItemCount) { i ->
            c.getMediaItemAt(i).mediaId.toLongOrNull() ?: -1L
        }
        val duration = c.duration.coerceAtLeast(0L)
        val updated = previous.copy(
            currentSongId = item?.mediaId?.toLongOrNull(),
            title = metadata?.title?.toString() ?: "",
            artist = metadata?.artist?.toString() ?: "",
            album = metadata?.albumTitle?.toString() ?: "",
            artworkUri = metadata?.artworkUri?.toString(),
            isPlaying = c.isPlaying,
            playWhenReady = c.playWhenReady,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = if (duration > 0L) duration else previous.durationMs,
            shuffle = shuffleEnabled,
            repeatMode = c.repeatMode,
            speed = c.playbackParameters.speed,
            queueIds = queueIds,
            queueIndex = if (c.mediaItemCount == 0) -1 else c.currentMediaItemIndex
        )
        _state.value = updated
        if (updated.currentSongId != previous.currentSongId ||
            updated.isPlaying != previous.isPlaying ||
            updated.title != previous.title
        ) {
            WidgetUpdater.update(
                context = appContext,
                title = updated.title,
                artist = updated.artist,
                isPlaying = updated.isPlaying,
                artworkUri = updated.artworkUri
            )
        }
    }

    private fun saveState(commit: Boolean = false) {
        val c = controller
        val s = _state.value
        // Read fresh values from the player instead of the possibly stale
        // UI state, so the saved position is the exact current one.
        val queueIds = if (c != null && c.mediaItemCount > 0 &&
            queueSongs.size == c.mediaItemCount
        ) {
            queueSongs.map { it.id }
        } else if (c != null && c.mediaItemCount > 0) {
            List(c.mediaItemCount) { i -> c.getMediaItemAt(i).mediaId.toLongOrNull() ?: -1L }
        } else s.queueIds
        val currentId = c?.currentMediaItem?.mediaId?.toLongOrNull() ?: s.currentSongId
        if (queueIds.isEmpty() && currentId == null) return
        val position = c?.currentPosition?.coerceAtLeast(0L) ?: s.positionMs
        val duration = c?.duration?.coerceAtLeast(0L) ?: s.durationMs
        // Restore guard: never overwrite a restored exact position with 0
        // while the player is still settling; clear once it reports the
        // real position, starts playing, or moves to another song.
        val guardId = restoreGuardSongId
        if (guardId != null) {
            if (currentId == guardId && position == 0L &&
                restoreGuardPositionMs > 0L && c?.isPlaying != true
            ) return
            if (currentId != guardId || position > 0L || c?.isPlaying == true) {
                restoreGuardSongId = null
            }
        }
        val editor = prefs.edit()
        // The 1 s periodic save must not rebuild/rewrite the whole queue
        // strings on the main thread; only write them when they changed.
        if (queueIds != lastSavedQueueIds) {
            editor.putString(KEY_QUEUE_IDS, queueIds.joinToString(","))
            lastSavedQueueIds = queueIds
        }
        val originalIds = originalOrder.map { it.id }
        if (originalIds != lastSavedOriginalIds) {
            editor.putString(KEY_ORIGINAL_IDS, originalIds.joinToString(","))
            lastSavedOriginalIds = originalIds
        }
        editor
            .putInt(KEY_QUEUE_INDEX, c?.currentMediaItemIndex ?: s.queueIndex)
            .putLong(KEY_CURRENT_ID, currentId ?: -1L)
            .putLong(KEY_POSITION_MS, position)
            .putBoolean(KEY_SHUFFLE, shuffleEnabled)
            .putInt(KEY_REPEAT_MODE, c?.repeatMode ?: s.repeatMode)
            .putFloat(KEY_SPEED, c?.playbackParameters?.speed ?: s.speed)
        if (currentId != null) {
            songPositionEditorValue(currentId, position, duration)?.let { (key, value) ->
                if (value == null) editor.remove(key) else editor.putLong(key, value)
            }
        }
        if (commit) editor.commit() else editor.apply()
    }

    /**
     * Per-song resume position for long audio (mahfil / Quran / podcast,
     * >= 10 minutes): returns the prefs key and value to store, or a null
     * value to clear it when the song is finished / barely started. Normal
     * songs are not affected, so they still start from the beginning.
     */
    private fun songPositionEditorValue(
        songId: Long,
        positionMs: Long,
        durationMs: Long
    ): Pair<String, Long?>? {
        if (durationMs < LONG_AUDIO_MS) return null
        val key = KEY_SONG_POSITION_PREFIX + songId
        return if (positionMs in MIN_RESUME_MS until (durationMs - END_CLEAR_MS)) {
            key to positionMs
        } else {
            key to null
        }
    }

    private fun saveSongPosition(songId: Long, positionMs: Long, durationMs: Long) {
        val (key, value) = songPositionEditorValue(songId, positionMs, durationMs) ?: return
        val editor = prefs.edit()
        if (value == null) editor.remove(key) else editor.putLong(key, value)
        editor.apply()
    }

    private fun clearSavedPosition(songId: Long) {
        prefs.edit().remove(KEY_SONG_POSITION_PREFIX + songId).apply()
    }

    /** Saved exact resume position for a long-audio [song], or null. */
    private fun savedPositionFor(song: Song): Long? {
        if (song.durationMs < LONG_AUDIO_MS) return null
        val saved = prefs.getLong(KEY_SONG_POSITION_PREFIX + song.id, -1L)
        return saved.takeIf { it in MIN_RESUME_MS until (song.durationMs - END_CLEAR_MS) }
    }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(uri))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setDisplayTitle(title)
                    .setArtist(artist)
                    .setAlbumArtist(artist)
                    .setAlbumTitle(album)
                    .setSubtitle(artist)
                    .setDescription(
                        listOf(artist, album).filter { it.isNotBlank() }
                            .joinToString(" • ")
                    )
                    .setGenre(genre.ifBlank { null })
                    .setRecordingYear(year.takeIf { it > 0 })
                    .setTrackNumber(track.takeIf { it > 0 })
                    .setIsPlayable(true)
                    .apply {
                        // Lock screen / notification artwork (Settings toggle).
                        if (lockScreenArtwork) setArtworkUri(Uri.parse(artworkUri))
                    }
                    .build()
            )
            .build()

    companion object {
        private const val TAG = "TotoPlayer"
        private const val PREFS_NAME = "player_state"
        private const val KEY_QUEUE_IDS = "queue_ids"
        private const val KEY_ORIGINAL_IDS = "original_ids"
        private const val KEY_SONG_POSITION_PREFIX = "song_pos_"
        private const val KEY_QUEUE_INDEX = "queue_index"
        private const val KEY_CURRENT_ID = "current_id"
        private const val KEY_POSITION_MS = "position_ms"
        private const val KEY_SHUFFLE = "shuffle"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_SPEED = "speed"

        private const val POLL_INTERVAL_MS = 250L
        private const val BACKGROUND_POLL_INTERVAL_MS = 1_000L
        private const val LONG_AUDIO_MS = 600_000L
        private const val MIN_RESUME_MS = 5_000L
        private const val END_CLEAR_MS = 10_000L
        private const val RESTART_THRESHOLD_MS = 3_000L
    }
}
