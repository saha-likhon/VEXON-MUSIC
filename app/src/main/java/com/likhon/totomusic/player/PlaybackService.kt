package com.likhon.totomusic.player

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.media.audiofx.Equalizer
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceCallback
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.likhon.totomusic.data.EqPreset
import com.likhon.totomusic.data.SettingsStore
import com.likhon.totomusic.data.db.TotoDatabase
import com.likhon.totomusic.widget.WidgetUpdater
import com.likhon.totomusic.data.currentAudioOutput
import com.likhon.totomusic.data.parseEqProfiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ln

/**
 * Background playback service (Media3 MediaSessionService).
 *
 * - Audio focus (v3.0.3): by default ExoPlayer does NOT handle audio focus
 *   (Settings.keepPlayingWithOtherApps, default ON), so music keeps playing
 *   when another app (Facebook/YouTube/...) plays audio. Turning the setting
 *   OFF restores normal audio-focus pausing/ducking. Applied live.
 *   becoming-noisy (headphones unplugged) and a local wake lock.
 * - Gapless playback is native to ExoPlayer for consecutive local files.
 *   player instance with volume ramps, which is deliberately not done here.
 * - The equalizer is driven by SettingsStore: preset or custom 5-band levels
 *   are mapped onto whatever bands the device actually exposes.
 * - Widget buttons arrive as custom start actions (ACTION_TOGGLE etc.).
 */
class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var equalizer: Equalizer? = null
    @Volatile private var shakeEnabled = false
    @Volatile private var introSkipEnabled = false
    // v2.6.0 headphone behaviour
    @Volatile private var unplugPauseEnabled = true
    @Volatile private var plugPlayEnabled = false
    @Volatile private var pausedByUnplug = false
    // v3.0.3 keep-playing-with-other-apps (default ON = ignore audio focus)
    @Volatile private var keepPlayingWithOtherApps = true
    private var audioAttributes: AudioAttributes? = null
    private var noisyReceiver: BroadcastReceiver? = null
    private var sensorManager: SensorManager? = null
    private var shakeRegistered = false
    private var lastShakeAt = 0L
    private var audioCallback: AudioDeviceCallback? = null
    private var lastEqDeviceKey: String? = null
    private val introCache = mutableMapOf<String, Long>()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()
        this.audioAttributes = audioAttributes

        val exoPlayer = ExoPlayer.Builder(this)
            // Default ON: don't take/handle audio focus, so other apps'
            // audio (Facebook Reels, YouTube, ...) won't pause/duck us.
            // observeEqualizerSettings() re-applies this live from Settings.
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ false)
            .setHandleAudioBecomingNoisy(false) // handled manually (v2.6.0 toggle)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player = exoPlayer
        // Shuffle is managed by PlayerController's own no-repeat bag (the
        // queue itself is in shuffled order). ExoPlayer's shuffle must stay
        // off, or playback double-shuffles. Enforce it here on the real
        // player too, so a notification/Bluetooth/Assistant controller
        // cannot turn it on while the UI controller is disconnected.
        exoPlayer.shuffleModeEnabled = false
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "ExoPlayer error", error)
            }
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                if (shuffleModeEnabled) exoPlayer.shuffleModeEnabled = false
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateShakeRegistration(exoPlayer)
            }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                if (introSkipEnabled && mediaItem != null) maybeSkipIntro(exoPlayer, mediaItem)
            }
        })
        registerAudioDeviceWatcher(exoPlayer)
        registerNoisyReceiver(exoPlayer)
        // Lock screen / notification controls come from this MediaSession;
        // rich metadata (art, title, artist, album) is set per MediaItem
        // in PlayerController.toMediaItem().
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(
                android.app.PendingIntent.getActivity(
                    this, 0,
                    Intent(this, com.likhon.totomusic.MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_IMMUTABLE
                )
            )
            .build()

        observeEqualizerSettings(exoPlayer)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> {
                pausedByUnplug = false
                player?.let { if (it.isPlaying) it.pause() else it.play() }
                return START_STICKY
            }
            ACTION_NEXT -> {
                player?.seekToNextMediaItem()
                return START_STICKY
            }
            ACTION_PREV -> {
                player?.seekToPreviousMediaItem()
                return START_STICKY
            }
            ACTION_FAVORITE -> {
                toggleCurrentFavorite()
                return START_STICKY
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val exoPlayer = player
        if (exoPlayer == null || !exoPlayer.isPlaying) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        noisyReceiver?.let { runCatching { unregisterReceiver(it) } }
        noisyReceiver = null
        unregisterShake()
        audioCallback?.let { cb ->
            runCatching {
                (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
                    ?.unregisterAudioDeviceCallback(cb)
            }
        }
        serviceScope.cancel()
        try {
            equalizer?.release()
        } catch (e: Exception) {
            // Already released / audio server gone; nothing to do.
        }
        equalizer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    // --- Equalizer --------------------------------------------------------------

    private fun observeEqualizerSettings(exoPlayer: ExoPlayer) {
        val store = SettingsStore(this)
        serviceScope.launch {
            store.settings
                .map { it.eqPreset to it.eqBands }
                .distinctUntilChanged()
                .collect { (preset, bands) ->
                    applyEqualizer(exoPlayer, preset, bands)
                }
        }
        serviceScope.launch {
            store.settings.collect { value ->
                shakeEnabled = value.shakeToNext
                introSkipEnabled = value.introSkip
                unplugPauseEnabled = value.headphoneUnplugPause
                plugPlayEnabled = value.headphonePlugPlay
                if (value.keepPlayingWithOtherApps != keepPlayingWithOtherApps) {
                    keepPlayingWithOtherApps = value.keepPlayingWithOtherApps
                    audioAttributes?.let { attrs ->
                        exoPlayer.setAudioAttributes(
                            attrs,
                            /* handleAudioFocus= */ !keepPlayingWithOtherApps
                        )
                    }
                    Log.i(TAG, "keepPlayingWithOtherApps=$keepPlayingWithOtherApps")
                }
                updateShakeRegistration(exoPlayer)
            }
        }
    }

    private fun applyEqualizer(exoPlayer: ExoPlayer, preset: EqPreset, customBands: List<Int>) {
        // Flat/normal: never touch the audio session. Creating an Equalizer
        // effect up-front breaks audio on some OEM builds for no benefit.
        if (preset == EqPreset.NORMAL && customBands.all { it == 0 }) {
            try {
                equalizer?.enabled = false
                equalizer?.release()
            } catch (ignored: Exception) {
            }
            equalizer = null
            return
        }
        try {
            val sessionId = exoPlayer.audioSessionId
            if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
            val eq = equalizer ?: Equalizer(0, sessionId).also { equalizer = it }

            val levels = presetLevels(preset, customBands)
            val range = eq.bandLevelRange // [min, max] in millibels
            val minLevel = range[0].toInt()
            val maxLevel = range[1].toInt()

            for (band in 0 until eq.numberOfBands.toInt()) {
                val centerHz = eq.getCenterFreq(band.toShort()) / 1000.0
                val level = levels[nearestBandIndex(centerHz)]
                    .coerceIn(minLevel, maxLevel)
                eq.setBandLevel(band.toShort(), level.toShort())
            }
            eq.enabled = true
        } catch (e: Exception) {
            // Some devices have no usable equalizer effect; playback continues flat.
            try {
                equalizer?.release()
            } catch (ignored: Exception) {
            }
            equalizer = null
        }
    }

    /** Index into the 5 logical bands whose centre frequency is closest (log scale). */
    private fun nearestBandIndex(centerHz: Double): Int {
        if (centerHz <= 0.0) return 0
        var best = 0
        var bestDistance = Double.MAX_VALUE
        for (i in BAND_CENTER_HZ.indices) {
            val distance = abs(ln(centerHz) - ln(BAND_CENTER_HZ[i]))
            if (distance < bestDistance) {
                bestDistance = distance
                best = i
            }
        }
        return best
    }

    /** 5 band levels in millibels for [preset]; CUSTOM uses the user's bands. */
    private fun presetLevels(preset: EqPreset, customBands: List<Int>): List<Int> =
        when (preset) {
            EqPreset.NORMAL -> listOf(0, 0, 0, 0, 0)
            EqPreset.BASS -> listOf(700, 450, 100, -150, -250)
            EqPreset.TREBLE -> listOf(-250, -150, 100, 450, 700)
            EqPreset.VOCAL -> listOf(-300, -100, 500, 400, -100)
            EqPreset.ROCK -> listOf(550, 250, -150, 300, 550)
            EqPreset.POP -> listOf(-100, 350, 550, 350, -100)
            EqPreset.CUSTOM -> List(5) { i ->
                (customBands.getOrElse(i) { 0 }).coerceIn(-1500, 1500)
            }
        }


    // --- Shake to next ------------------------------------------------------
    private val shakeListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val v = event?.values ?: return
            if (v.size < 3) return
            val g = kotlin.math.sqrt(
                (v[0] / 9.81f) * (v[0] / 9.81f) +
                    (v[1] / 9.81f) * (v[1] / 9.81f) +
                    (v[2] / 9.81f) * (v[2] / 9.81f)
            )
            val now = System.currentTimeMillis()
            if (g > 2.7f && now - lastShakeAt > 1500L) {
                lastShakeAt = now
                val p = player
                if (p != null && p.isPlaying) p.seekToNextMediaItem()
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun updateShakeRegistration(exoPlayer: ExoPlayer) {
        val shouldRun = shakeEnabled && exoPlayer.isPlaying
        if (shouldRun && !shakeRegistered) {
            val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
            val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
            sensorManager = sm
            shakeRegistered = sm.registerListener(
                shakeListener, accel, SensorManager.SENSOR_DELAY_UI
            )
        } else if (!shouldRun) {
            unregisterShake()
        }
    }

    private fun unregisterShake() {
        if (shakeRegistered) {
            runCatching { sensorManager?.unregisterListener(shakeListener) }
            shakeRegistered = false
        }
    }

    // --- Headphone EQ profile auto-apply ------------------------------------
    private fun registerAudioDeviceWatcher(exoPlayer: ExoPlayer) {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out android.media.AudioDeviceInfo>?) {
                applyEqProfileForCurrentDevice()
                maybeResumeOnPlug(added)
            }
            override fun onAudioDevicesRemoved(removed: Array<out android.media.AudioDeviceInfo>?) {
                applyEqProfileForCurrentDevice()
            }
        }
        audioCallback = cb
        runCatching { am.registerAudioDeviceCallback(cb, Handler(Looper.getMainLooper())) }
        applyEqProfileForCurrentDevice()
    }

    private fun applyEqProfileForCurrentDevice() {
        val output = currentAudioOutput(this)
        if (output.key == lastEqDeviceKey) return
        lastEqDeviceKey = output.key
        val store = SettingsStore(this)
        serviceScope.launch {
            var applied = false
            store.update { settings ->
                val profile = parseEqProfiles(settings.eqProfiles)
                    .firstOrNull { it.key == output.key }
                if (profile != null &&
                    (settings.eqPreset != profile.preset || settings.eqBands != profile.bands)
                ) {
                    applied = true
                    settings.copy(eqPreset = profile.preset, eqBands = profile.bands)
                } else settings
            }
            if (applied) Log.i(TAG, "Applied EQ profile for ${output.name}")
        }
    }

    // --- Headphone unplug pause / plug play (v2.6.0) -------------------------
    private fun registerNoisyReceiver(exoPlayer: ExoPlayer) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action != AudioManager.ACTION_AUDIO_BECOMING_NOISY) return
                if (unplugPauseEnabled && exoPlayer.isPlaying) {
                    pausedByUnplug = true
                    exoPlayer.pause()
                    Log.i(TAG, "Paused: audio output disconnected")
                }
            }
        }
        noisyReceiver = receiver
        runCatching {
            registerReceiver(
                receiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
        }
    }

    private fun maybeResumeOnPlug(added: Array<out android.media.AudioDeviceInfo>?) {
        if (!plugPlayEnabled || !pausedByUnplug) return
        val isHeadset = added?.any { device ->
            device.isSink && device.type in HEADSET_TYPES
        } == true
        if (!isHeadset) return
        pausedByUnplug = false
        player?.let { if (!it.isPlaying && it.mediaItemCount > 0) it.play() }
        Log.i(TAG, "Resumed: headset connected")
    }

    /** Widget favourite button: toggle current song in Room, refresh widget. */
    private fun toggleCurrentFavorite() {
        val songId = player?.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        serviceScope.launch(Dispatchers.IO) {
            val dao = TotoDatabase.get(this@PlaybackService).dao
            var nowFavorite = false
            dao.observeStats().let { flow ->
                // one-shot read of current flag via first emission
                val rows = flow.first()
                nowFavorite = rows.firstOrNull { it.songId == songId }?.isFavorite != true
            }
            dao.setFavorite(songId, nowFavorite)
            launch(Dispatchers.Main) {
                val p = player ?: return@launch
                WidgetUpdater.update(
                    context = this@PlaybackService,
                    title = p.currentMediaItem?.mediaMetadata?.title?.toString() ?: "",
                    artist = p.currentMediaItem?.mediaMetadata?.artist?.toString() ?: "",
                    isPlaying = p.isPlaying,
                    artworkUri = p.currentMediaItem?.mediaMetadata?.artworkUri?.toString(),
                    isFavorite = nowFavorite
                )
            }
        }
    }

    // --- Intro skip (async, cached) ------------------------------------------
    private fun maybeSkipIntro(exoPlayer: ExoPlayer, mediaItem: androidx.media3.common.MediaItem) {
        val uri = mediaItem.localConfiguration?.uri ?: return
        val mediaId = mediaItem.mediaId
        val cached = synchronized(introCache) { introCache[mediaId] }
            ?: getSharedPreferences("intro_skip_cache", Context.MODE_PRIVATE)
                .getLong(mediaId, -1L).takeIf { it >= 0L }
        if (cached != null) {
            if (cached > 800L && exoPlayer.currentPosition < cached - 400L) {
                exoPlayer.seekTo(cached)
            }
            return
        }
        serviceScope.launch(Dispatchers.IO) {
            val skipMs = analyzeIntroSilence(uri)
            synchronized(introCache) { introCache[mediaId] = skipMs }
            runCatching {
                getSharedPreferences("intro_skip_cache", Context.MODE_PRIVATE)
                    .edit().putLong(mediaId, skipMs).apply()
            }
            if (skipMs > 800L) {
                launch(Dispatchers.Main) {
                    val p = player ?: return@launch
                    if (p.currentMediaItem?.mediaId == mediaId &&
                        p.currentPosition < skipMs - 400L &&
                        p.currentPosition < 15000L
                    ) p.seekTo(skipMs)
                }
            }
        }
    }

    /** Decode up to 15s, return ms where real audio starts (0 = no skip). */
    private fun analyzeIntroSilence(uri: Uri): Long {
        var extractor: android.media.MediaExtractor? = null
        var codec: android.media.MediaCodec? = null
        return try {
            extractor = android.media.MediaExtractor()
            extractor.setDataSource(this, uri, null)
            var track = -1
            var format: android.media.MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(android.media.MediaFormat.KEY_MIME)?.startsWith("audio/") == true) {
                    track = i; format = f; break
                }
            }
            if (track < 0 || format == null) return 0L
            extractor.selectTrack(track)
            val mime = format.getString(android.media.MediaFormat.KEY_MIME) ?: return 0L
            codec = android.media.MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()
            val info = android.media.MediaCodec.BufferInfo()
            var inputDone = false
            var windowStartUs = 0L
            var windowSumSq = 0.0
            var windowSamples = 0L
            val windowUs = 100_000L // 100ms windows
            var result = 0L
            var guard = 0
            while (guard++ < 4000) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000)
                    if (inIndex >= 0) {
                        val buffer = codec.getInputBuffer(inIndex)
                        val size = if (buffer != null) extractor.readSampleData(buffer, 0) else -1
                        if (size < 0 || extractor.sampleTime > 15_000_000L) {
                            codec.queueInputBuffer(
                                inIndex, 0, 0, 0,
                                android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIndex, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIndex = codec.dequeueOutputBuffer(info, 10_000)
                if (outIndex >= 0) {
                    val out = codec.getOutputBuffer(outIndex)
                    if (out != null && info.size > 0) {
                        out.position(info.offset)
                        out.limit(info.offset + info.size)
                        val shorts = out.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer()
                        while (shorts.hasRemaining()) {
                            val sample = shorts.get() / 32768.0
                            windowSumSq += sample * sample
                            windowSamples++
                        }
                        if (info.presentationTimeUs - windowStartUs >= windowUs && windowSamples > 0) {
                            val rms = kotlin.math.sqrt(windowSumSq / windowSamples)
                            if (rms > 0.02) {
                                result = windowStartUs / 1000L
                                codec.releaseOutputBuffer(outIndex, false)
                                break
                            }
                            windowStartUs = info.presentationTimeUs
                            windowSumSq = 0.0; windowSamples = 0L
                        }
                        if (info.presentationTimeUs > 15_000_000L) {
                            codec.releaseOutputBuffer(outIndex, false)
                            break
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if (info.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (inputDone && outIndex == android.media.MediaCodec.INFO_TRY_AGAIN_LATER) {
                    break
                }
            }
            result
        } catch (e: Exception) {
            Log.w(TAG, "Intro analysis failed", e)
            0L
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor?.release() }
        }
    }

    companion object {
        private const val TAG = "TotoPlayback"
        const val ACTION_TOGGLE = "com.likhon.totomusic.TOGGLE"
        const val ACTION_NEXT = "com.likhon.totomusic.NEXT"
        const val ACTION_PREV = "com.likhon.totomusic.PREV"
        const val ACTION_FAVORITE = "com.likhon.totomusic.FAVORITE"

        private val HEADSET_TYPES = setOf(
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
            android.media.AudioDeviceInfo.TYPE_BLE_HEADSET
        )

        /** Logical EQ band centres in Hz, matching Settings.eqBands order. */
        private val BAND_CENTER_HZ = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
    }
}

