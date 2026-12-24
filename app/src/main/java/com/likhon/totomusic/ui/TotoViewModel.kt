package com.likhon.totomusic.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.likhon.totomusic.data.MusicRepository
import com.likhon.totomusic.data.isCallRecording
import com.likhon.totomusic.data.Settings
import com.likhon.totomusic.data.SettingsStore
import com.likhon.totomusic.data.scheduleSongOfDay
import com.likhon.totomusic.data.songOfTheDay
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.FeatureLogic
import com.likhon.totomusic.data.SuggestionLogic
import com.likhon.totomusic.data.db.BookmarkEntity
import com.likhon.totomusic.data.db.PlaylistEntity
import com.likhon.totomusic.data.db.PlaylistSongEntity
import com.likhon.totomusic.data.db.SongStatsEntity
import com.likhon.totomusic.data.db.PlaybackEventEntity
import com.likhon.totomusic.data.db.MoodAssignmentEntity
import com.likhon.totomusic.data.db.LyricsOverrideEntity
import com.likhon.totomusic.data.db.TotoDatabase
import com.likhon.totomusic.player.PlayerController
import com.likhon.totomusic.player.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class TotoViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = MusicRepository(appContext)
    private val dao = TotoDatabase.get(appContext).dao
    private val settingsStore = SettingsStore(appContext)
    private val controller = PlayerController(appContext)

    // ---- Settings -------------------------------------------------------
    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    // ---- Library --------------------------------------------------------
    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    /** Every scanned song, before min-duration / excluded-folder filters. */
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    /** Songs after the user's min-duration and excluded-folder filters. */
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasPermission = MutableStateFlow(checkPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    // ---- Playlists / stats ----------------------------------------------
    private val _playlists = MutableStateFlow<List<PlaylistEntity>>(emptyList())
    val playlists: StateFlow<List<PlaylistEntity>> = _playlists.asStateFlow()

    private val _playlistSongs = MutableStateFlow<Map<Long, List<Song>>>(emptyMap())
    /** Playlist id -> its songs, resolved and in playlist order. */
    val playlistSongs: StateFlow<Map<Long, List<Song>>> = _playlistSongs.asStateFlow()

    private val _stats = MutableStateFlow<Map<Long, SongStatsEntity>>(emptyMap())
    val stats: StateFlow<Map<Long, SongStatsEntity>> = _stats.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
    val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    private val _favorites = MutableStateFlow<List<Song>>(emptyList())
    val favorites: StateFlow<List<Song>> = _favorites.asStateFlow()

    private val _recentSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentSongs: StateFlow<List<Song>> = _recentSongs.asStateFlow()

    private val _mostPlayed = MutableStateFlow<List<Song>>(emptyList())
    val mostPlayed: StateFlow<List<Song>> = _mostPlayed.asStateFlow()

    private val _recentlyAdded = MutableStateFlow<List<Song>>(emptyList())
    val recentlyAdded: StateFlow<List<Song>> = _recentlyAdded.asStateFlow()

    /** Pending app-shortcut action ("favourites" / "shuffle" / "search"). */
    private val _shortcutAction = MutableStateFlow<String?>(null)
    val shortcutAction: StateFlow<String?> = _shortcutAction.asStateFlow()
    fun setShortcutAction(action: String?) { _shortcutAction.value = action }
    fun consumeShortcutAction() { _shortcutAction.value = null }

    private val _events = MutableStateFlow<List<PlaybackEventEntity>>(emptyList())
    val events: StateFlow<List<PlaybackEventEntity>> = _events.asStateFlow()
    private val _moodAssignments = MutableStateFlow<Map<Long, String>>(emptyMap())
    val moodAssignments: StateFlow<Map<Long, String>> = _moodAssignments.asStateFlow()
    private val _lyricsOverrides = MutableStateFlow<Map<Long, String>>(emptyMap())
    val lyricsOverrides: StateFlow<Map<Long, String>> = _lyricsOverrides.asStateFlow()
    private val _bookmarks = MutableStateFlow<List<BookmarkEntity>>(emptyList())
    /** All bookmarks, grouped by song in the UI; sorted by position. */
    val bookmarks: StateFlow<List<BookmarkEntity>> = _bookmarks.asStateFlow()
    /** Where current queue came from, for analytics source. */
    @Volatile var playSource: String = ""

    // ---- Player ----------------------------------------------------------
    val playerState: StateFlow<PlayerState> = controller.state

    private var restoreAttempted = false

    init {
        controller.onSongStarted = { songId ->
            viewModelScope.launch {
                dao.recordPlay(songId, System.currentTimeMillis())
            }
        }
        controller.connect()

        viewModelScope.launch {
            settingsStore.settings.collect { value ->
                _settings.value = value
                _settingsLoaded.value = true
            }
        }

        // Apply library filters whenever songs or the relevant settings change.
        viewModelScope.launch {
            combine(_allSongs, _settings) { all, settings ->
                all.filter { song ->
                    song.durationMs >= settings.minDurationSeconds * 1000L &&
                        song.folder !in settings.excludedFolders &&
                        song.folderName !in settings.excludedFolders &&
                        !(settings.hideCallRecordings && song.isCallRecording)
                }
            }.flowOn(Dispatchers.Default).collect { filtered ->
                _songs.value = filtered
                _recentlyAdded.value = filtered.sortedByDescending { it.dateAdded }.take(20)
                maybeRestoreQueue()
            }
        }

        viewModelScope.launch {
            dao.observePlaylists().collect { _playlists.value = it }
        }

        viewModelScope.launch {
            combine(dao.observeAllPlaylistSongs(), _allSongs) { rows, all ->
                resolvePlaylistSongs(rows, all)
            }.flowOn(Dispatchers.Default).collect { _playlistSongs.value = it }
        }

        viewModelScope.launch {
            combine(dao.observeStats(), _allSongs) { rows, all ->
                rows to all
            }.flowOn(Dispatchers.Default).collect { (rows, all) ->
                val byId = all.associateBy { it.id }
                _stats.value = rows.associateBy { it.songId }
                _favoriteIds.value = rows.filter { it.isFavorite }.map { it.songId }.toSet()
                val favRows = rows.filter { it.isFavorite }
                val favPositions = favRows.associate { it.songId to it.favPosition }
                _favorites.value = FeatureLogic.orderFavorites(
                    favRows.mapNotNull { byId[it.songId] }
                ) { songId -> favPositions[songId] ?: -1 }
                _recentSongs.value = rows
                    .filter { it.lastPlayedAt > 0L }
                    .sortedByDescending { it.lastPlayedAt }
                    .mapNotNull { byId[it.songId] }
                    .take(30)
                _mostPlayed.value = rows
                    .filter { it.playCount > 0 }
                    .sortedWith(
                        compareByDescending<SongStatsEntity> { it.playCount }
                            .thenByDescending { it.lastPlayedAt }
                    )
                    .mapNotNull { byId[it.songId] }
                    .take(30)
            }
        }

        viewModelScope.launch { dao.observeEvents().collect { _events.value = it } }
        viewModelScope.launch {
            dao.observeMoods().collect { rows ->
                _moodAssignments.value = rows.associate { it.songId to it.mood }
            }
        }
        viewModelScope.launch {
            dao.observeLyricsOverrides().collect { rows ->
                _lyricsOverrides.value = rows.associate { it.songId to it.text }
            }
        }
        viewModelScope.launch {
            dao.observeBookmarks().collect { _bookmarks.value = it }
        }
        // Keep the widget heart in sync with the current song (v2.6.0).
        viewModelScope.launch {
            combine(controller.state, _favoriteIds) { state, favs ->
                Triple(state.currentSongId, state.title, state.currentSongId in favs)
            }.collect { (songId, title, isFav) ->
                if (songId != null && title.isNotEmpty()) {
                    com.likhon.totomusic.widget.WidgetUpdater.update(
                        context = appContext,
                        title = controller.state.value.title,
                        artist = controller.state.value.artist,
                        isPlaying = controller.state.value.isPlaying,
                        artworkUri = controller.state.value.artworkUri,
                        isFavorite = isFav
                    )
                }
            }
        }
        // Vexon Coin: 1 coin per minute of actual playback (v2.6.0).
        viewModelScope.launch {
            var playingSeconds = 0
            while (true) {
                kotlinx.coroutines.delay(1000L)
                if (controller.state.value.isPlaying) {
                    playingSeconds++
                    if (playingSeconds >= 60) {
                        playingSeconds = 0
                        settingsStore.update { it.copy(vexonCoins = it.vexonCoins + 1) }
                    }
                }
            }
        }
        trackAnalytics()
        registerTwsMode()
        scheduleSongOfDay(appContext)

        if (_hasPermission.value) {
            refresh()
        }
    }

    private fun resolvePlaylistSongs(
        rows: List<PlaylistSongEntity>,
        all: List<Song>
    ): Map<Long, List<Song>> {
        val byId = all.associateBy { it.id }
        return rows
            .groupBy { it.playlistId }
            .mapValues { (_, playlistRows) ->
                playlistRows
                    .sortedBy { it.position }
                    .mapNotNull { byId[it.songId] }
            }
    }

    private fun checkPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(
            appContext,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun maybeRestoreQueue() {
        if (restoreAttempted) return
        if (!_settingsLoaded.value) return
        val available = _songs.value
        if (available.isEmpty()) return
        restoreAttempted = true
        if (_settings.value.resumeLast && controller.state.value.currentSongId == null) {
            controller.restore(available)
        }
    }

    // ---- Library actions --------------------------------------------------

    fun onPermissionGranted() {
        if (!_hasPermission.value) {
            _hasPermission.value = true
            refresh()
        }
    }

    fun refresh() {
        if (!_hasPermission.value || _isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                _allSongs.value = repository.scan()
            } finally {
                _isScanning.value = false
            }
        }
    }

    suspend fun lyrics(song: Song): String? = repository.lyrics(song)

    // ---- Favourites / history ---------------------------------------------

    fun toggleFavorite(song: Song) {
        val nowFavorite = song.id !in _favoriteIds.value
        viewModelScope.launch {
            dao.setFavorite(song.id, nowFavorite)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.clearHistory() }
    }

    // ---- Playlists ----------------------------------------------------------

    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { dao.insertPlaylist(trimmed) }
    }

    fun createPlaylistAndAdd(name: String, song: Song) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val playlistId = dao.insertPlaylist(trimmed)
            dao.addSongToPlaylist(playlistId, song.id)
        }
    }

    fun renamePlaylist(playlistId: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { dao.renamePlaylist(playlistId, trimmed) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { dao.deletePlaylist(playlistId) }
    }

    fun addToPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch { dao.addSongToPlaylist(playlistId, song.id) }
    }

    fun removeFromPlaylist(playlistId: Long, song: Song) {
        viewModelScope.launch { dao.removeSongFromPlaylist(playlistId, song.id) }
    }

    fun reorderPlaylist(playlistId: Long, fromIndex: Int, toIndex: Int) {
        val current = _playlistSongs.value[playlistId].orEmpty().toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        // Reflect immediately; the DAO flow will confirm the same order.
        _playlistSongs.value = _playlistSongs.value + (playlistId to current.toList())
        viewModelScope.launch {
            dao.setPlaylistOrder(playlistId, current.map { it.id })
        }
    }

    /** Persists a drag-reordered favourites order. */
    fun reorderFavorites(ordered: List<Song>) {
        _favorites.value = ordered
        viewModelScope.launch { dao.setFavoritesOrder(ordered.map { it.id }) }
    }

    /** Persists a drag-reordered playlist order. */
    fun setPlaylistOrder(playlistId: Long, ordered: List<Song>) {
        _playlistSongs.value = _playlistSongs.value + (playlistId to ordered)
        viewModelScope.launch { dao.setPlaylistOrder(playlistId, ordered.map { it.id }) }
    }

    // ---- Bookmarks ----------------------------------------------------------

    fun addBookmark(song: Song, positionMs: Long, note: String) {
        // Capture the exact tap moment from the player when the pinned
        // song is the one playing; the sheet's position can be one poll
        // (250 ms) stale, and the song may have changed under the sheet.
        val moment = controller.currentMoment()
        val pinSongId = if (moment != null && moment.first == song.id) moment.first else song.id
        val pinPosition = if (moment != null && moment.first == song.id) {
            moment.second
        } else {
            positionMs
        }
        viewModelScope.launch {
            dao.insertBookmark(
                BookmarkEntity(
                    songId = pinSongId,
                    positionMs = pinPosition.coerceAtLeast(0L),
                    note = note.trim()
                )
            )
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch { dao.deleteBookmark(bookmark.id) }
    }

    /** Plays [song] (if needed) and jumps to the bookmarked moment. */
    fun jumpToBookmark(song: Song, bookmark: BookmarkEntity) {
        if (playerState.value.currentSongId == song.id) {
            controller.seekTo(bookmark.positionMs)
            controller.resumeIfLoaded()
        } else {
            controller.playQueue(listOf(song), 0, shuffle = false)
            // Seek once the item is loaded; the poll keeps state fresh.
            viewModelScope.launch {
                repeat(20) {
                    kotlinx.coroutines.delay(150L)
                    if (playerState.value.currentSongId == song.id &&
                        playerState.value.durationMs > 0L
                    ) {
                        controller.seekTo(bookmark.positionMs)
                        return@launch
                    }
                }
            }
        }
    }

    // ---- Settings -----------------------------------------------------------

    fun updateSettings(transform: (Settings) -> Settings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        updateSettings { settings ->
            settings.copy(
                recentSearches = (listOf(trimmed) + settings.recentSearches.filter {
                    !it.equals(trimmed, ignoreCase = true)
                }).take(10)
            )
        }
    }

    fun clearRecentSearches() {
        updateSettings { it.copy(recentSearches = emptyList()) }
    }

    // ---- Playback -----------------------------------------------------------

    fun play(songs: List<Song>, index: Int, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        controller.playQueue(
            songs,
            index.coerceIn(songs.indices),
            shuffle,
            recentIds = _recentSongs.value.map { it.id }
        )
    }

    /**
     * Plays [song] followed by a radio queue from the whole library
     * (same artist/genre/album, taste-aware, no other versions of the
     * same song). Used from search, where the old queue contained only
     * the search results — usually versions of the tapped song.
     */
    fun playRadio(song: Song) {
        // Scoring/sorting the whole library must not run on the main
        // thread (large libraries would jank the tap); play on Main after.
        val library = _songs.value.ifEmpty { listOf(song) }
        val playCounts = _stats.value.mapValues { it.value.playCount }
        val favoriteIds = _favoriteIds.value
        val recentIds = _recentSongs.value.map { it.id }
        viewModelScope.launch {
            val queue = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                SuggestionLogic.radioQueue(
                    seed = song,
                    library = library,
                    playCounts = playCounts,
                    favoriteIds = favoriteIds,
                    recentIds = recentIds
                )
            }
            controller.playQueue(queue, 0, shuffle = false)
        }
    }

    /** App returned to the foreground: sync position immediately. */
    fun onAppForeground() = controller.syncNow()

    /** App went to the background: save the exact position now. */
    fun onAppBackground() = controller.saveNow()

    fun togglePlayPause() = controller.toggle()

    fun next() = controller.next()

    fun previous() = controller.previous()

    fun seekTo(positionMs: Long) = controller.seekTo(positionMs)

    fun seekBy(deltaMs: Long) = controller.seekBy(deltaMs)

    fun setShuffle(enabled: Boolean) = controller.setShuffle(enabled)

    fun cycleRepeat() = controller.cycleRepeat()

    fun setSpeed(speed: Float) = controller.setSpeed(speed)

    fun setSleepTimer(minutes: Int?) = controller.setSleepTimer(minutes)

    fun stop() = controller.stop()

    fun jumpToQueueIndex(index: Int) = controller.jumpToQueueIndex(index)

    fun removeFromQueue(index: Int) = controller.removeFromQueue(index)

    fun moveQueueItem(fromIndex: Int, toIndex: Int) =
        controller.moveQueueItem(fromIndex, toIndex)

    fun playNext(song: Song) = controller.playNext(song)

    fun addToQueue(song: Song) = controller.addToQueue(song)

    fun setAbLoop(startMs: Long, endMs: Long, enabled: Boolean = true) =
        controller.setAbLoop(startMs, endMs, enabled)

    fun setAbLoopEnabled(enabled: Boolean) = controller.setAbLoopEnabled(enabled)

    fun clearAbLoop() = controller.clearAbLoop()

    fun smartShuffleAll() {
        controller.smartShuffle(_songs.value, _recentSongs.value.map { it.id })
    }

    fun playFavorites(shuffle: Boolean = true) {
        val favs = _favorites.value
        if (favs.isNotEmpty()) play(favs, 0, shuffle)
    }

    // ---- v2 helpers ---------------------------------------------------------
    fun createPlaylistWithSongs(name: String, songs: List<Song>) {
        val trimmed = name.trim(); if (trimmed.isEmpty() || songs.isEmpty()) return
        viewModelScope.launch {
            val id = dao.insertPlaylist(trimmed)
            dao.setPlaylistOrder(id, songs.map { it.id })
        }
    }
    fun setMood(song: Song, mood: String?) {
        viewModelScope.launch {
            if (mood == null) dao.deleteMood(song.id)
            else dao.upsertMood(MoodAssignmentEntity(song.id, mood))
        }
    }
    fun saveLyrics(song: Song, text: String) {
        viewModelScope.launch {
            if (text.isBlank()) dao.deleteLyrics(song.id)
            else dao.upsertLyrics(LyricsOverrideEntity(song.id, text))
        }
    }
    suspend fun lyricsFor(song: Song): String? =
        _lyricsOverrides.value[song.id] ?: repository.lyrics(song)
    fun resetAnalytics() {
        viewModelScope.launch { dao.clearEvents(); dao.clearHistory() }
    }

    /**
     * Records real listening sessions: accumulates only while playing,
     * flushes on song change/stop. Dedupes tiny accidental starts (<3s, not skip).
     */
    private fun trackAnalytics() {
        viewModelScope.launch {
            var songId: Long? = null
            var startedAt = 0L
            var listened = 0L
            var lastTick = 0L
            var lastPosition = 0L
            var duration = 0L
            fun flush(skipped: Boolean) {
                val id = songId ?: return
                if (listened >= 3000L && _settings.value.analyticsEnabled) {
                    val completion = if (duration > 0)
                        ((lastPosition * 100) / duration).toInt().coerceIn(0, 100) else 0
                    val event = PlaybackEventEntity(
                        songId = id, startedAt = startedAt,
                        endedAt = System.currentTimeMillis(), listenedMs = listened,
                        completionPercent = completion, skipped = skipped,
                        source = playSource
                    )
                    viewModelScope.launch { dao.insertEvent(event) }
                }
                songId = null; listened = 0L
            }
            controller.state.collect { state ->
                val now = System.currentTimeMillis()
                val current = state.currentSongId
                if (current != songId) {
                    // previous ended; skipped if it barely played relative to length
                    val wasSkip = duration > 0 && lastPosition < duration * 0.5 && listened in 3000..30000
                    flush(wasSkip)
                    songId = current; startedAt = now; listened = 0L
                    lastPosition = state.positionMs
                }
                if (state.isPlaying && songId != null && lastTick > 0L) {
                    val delta = now - lastTick
                    if (delta in 1..5000) listened += delta
                }
                lastTick = now
                if (state.durationMs > 0) duration = state.durationMs
                if (state.positionMs >= lastPosition) lastPosition = state.positionMs
                else if (state.positionMs < 2000) lastPosition = state.positionMs
            }
        }
    }

    // ---- TWS mode ---------------------------------------------------------
    private var audioDeviceCallback: android.media.AudioDeviceCallback? = null
    private fun registerTwsMode() {
        val am = appContext.getSystemService(android.content.Context.AUDIO_SERVICE)
            as? android.media.AudioManager ?: return
        val cb = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out android.media.AudioDeviceInfo>?) {
                if (!_settings.value.twsMode) return
                val bt = addedDevices?.any {
                    it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER
                } == true
                if (bt) controller.resumeIfLoaded()
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out android.media.AudioDeviceInfo>?) {
                if (!_settings.value.twsMode) return
                val bt = removedDevices?.any {
                    it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER
                } == true
                if (bt) controller.pausePlayback()
            }
        }
        audioDeviceCallback = cb
        runCatching {
            am.registerAudioDeviceCallback(cb, android.os.Handler(android.os.Looper.getMainLooper()))
        }
    }

    fun playSongOfTheDay() {
        val song = songOfTheDay(_songs.value) ?: return
        val list = _songs.value
        val idx = list.indexOfFirst { it.id == song.id }
        if (idx >= 0) play(list, idx)
    }

    override fun onCleared() {
        audioDeviceCallback?.let { cb ->
            runCatching {
                (appContext.getSystemService(android.content.Context.AUDIO_SERVICE)
                    as? android.media.AudioManager)?.unregisterAudioDeviceCallback(cb)
            }
        }
        controller.onSongStarted = null
        controller.release()
        super.onCleared()
    }
}
