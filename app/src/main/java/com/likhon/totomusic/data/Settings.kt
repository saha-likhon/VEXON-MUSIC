package com.likhon.totomusic.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { SYSTEM, LIGHT, DARK, TOTO }
enum class DockStyle { FLOATING, DOCKED }
enum class MiniArtStyle { VINYL, ALBUM_ART }
enum class NowPlayingStyle { CIRCLE, BOXY, VINYL_RING }
enum class WidgetShowcase { QUEUE, FAVORITES, RECENT, TOP, CUSTOM }
enum class EqPreset { NORMAL, BASS, TREBLE, VOCAL, ROCK, POP, CUSTOM }
enum class WidgetStyle { CLASSIC, GHOST_RED, MINIMAL }
enum class FontStyleChoice { HIND_SILIGURI, OUTFIT, SYSTEM, SERIF, MONOSPACE }

/**
 * All user settings. [accentColor] is an ARGB value packed in a Long
 * (convert with Color(settings.accentColor) in Compose).
 * [eqBands] holds 5 band levels in millibels, each in -1500..1500,
 * for roughly 60 / 230 / 910 / 3600 / 14000 Hz.
 */
data class Settings(
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentColor: Long = 0xFFD0021A,
    val gapless: Boolean = true,
    val resumeLast: Boolean = true,
    val defaultSpeed: Float = 1f,
    val eqPreset: EqPreset = EqPreset.NORMAL,
    val eqBands: List<Int> = listOf(0, 0, 0, 0, 0),
    val dockStyle: DockStyle = DockStyle.FLOATING,
    val snappySwipe: Boolean = true,
    val haptics: Boolean = true,
    val miniArtStyle: MiniArtStyle = MiniArtStyle.ALBUM_ART,
    val nowPlayingStyle: NowPlayingStyle = NowPlayingStyle.CIRCLE,
    val showAudioSpecs: Boolean = true,
    val showHdBadge: Boolean = true,
    val showDuration: Boolean = true,
    val showPlayCount: Boolean = false,
    val favoritesEndlessScroll: Boolean = true,
    val nowPlayingSpecs: Boolean = true,
    val widgetShowcase: WidgetShowcase = WidgetShowcase.QUEUE,
    val widgetCustomPlaylistId: Long = -1L,
    val minDurationSeconds: Int = 30,
    val excludedFolders: Set<String> = emptySet(),
    val hideCallRecordings: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val dynamicArtTheme: Boolean = true,
    val reducedMotion: Boolean = false,
    val visualizerSensitivity: Float = 1f,
    val lyricsFontSize: Int = 18,
    val lyricsOffsetMs: Long = 0L,
    val aiDjEnabled: Boolean = true,
    val moodSyncEnabled: Boolean = true,
    val analyticsEnabled: Boolean = true,
    val libraryGridView: Boolean = false,
    val profileName: String = "",
    val profilePhotoPath: String = "",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val biometricEnabled: Boolean = true,
    val songOfDayNotify: Boolean = true,
    val twsMode: Boolean = true,
    // v2.4.0
    val fontStyle: FontStyleChoice = FontStyleChoice.OUTFIT,
    val shakeToNext: Boolean = false,
    val introSkip: Boolean = false,
    /** Encoded per-device EQ profiles, one per line: key|name|preset|b1,b2,b3,b4,b5 */
    val eqProfiles: String = "",
    val pomodoroFocusMin: Int = 25,
    val pomodoroBreakMin: Int = 5,
    // v2.5.0
    val widgetStyle: WidgetStyle = WidgetStyle.CLASSIC,
    val lastUpdateCheckMs: Long = 0L,
    val dismissedUpdateVersion: String = "",
    val dismissedUpdateAtMs: Long = 0L,
    val pocketMode: Boolean = false,
    val clapToPlay: Boolean = false,
    val cassetteMode: Boolean = false,
    val pookieMode: Boolean = false,
    val spiderMode: Boolean = false,
    val ghostWakeAlarms: String = "",
    // v2.6.0
    val lockScreenPlayer: Boolean = true,
    val headphoneUnplugPause: Boolean = true,
    val headphonePlugPlay: Boolean = false,
    val batterySaver: Boolean = false,
    val offlinePackPinned: Boolean = false,
    /** Comma list of pack sources: FAV, RECENT, playlist ids as PL:<id> */
    val offlinePackSources: String = "FAV,RECENT",
    // v3.0.3: keep playing when another app (Facebook/YouTube/...) plays audio
    val keepPlayingWithOtherApps: Boolean = true,
    val vexonCoins: Long = 0L,
    /** Comma list of unlocked cosmetic ids from the coin shop. */
    val unlockedCosmetics: String = "",
    // v3.0.4 features
    /** Double-tap / button seek step in seconds: 5, 10 or 15. */
    val seekStepSeconds: Int = 10,
    /** Long-press volume up/down = next/previous (app in foreground). */
    val volumeLongPressSkip: Boolean = false
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "toto_settings"
)

/** DataStore-backed settings. Enums are stored by name; parsing never throws. */
class SettingsStore(context: Context) {

    private val dataStore: DataStore<Preferences> =
        context.applicationContext.settingsDataStore

    val settings: Flow<Settings> = dataStore.data
        .catch { e ->
            // Corrupted/old-format stored settings must never crash startup:
            // fall back to defaults instead of rethrowing.
            if (e is IOException || e is ClassCastException ||
                e is IllegalArgumentException
            ) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else throw e
        }
        .map { prefs ->
            runCatching { prefs.toSettings() }.getOrDefault(Settings())
        }

    /** Atomically applies [transform] to the current settings and persists. */
    suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toSettings()).sanitized()
            prefs.write(updated)
        }
    }

    private fun Settings.sanitized(): Settings = copy(
        visualizerSensitivity = visualizerSensitivity.coerceIn(0.2f, 3f),
        lyricsFontSize = lyricsFontSize.coerceIn(12, 32),
        lyricsOffsetMs = lyricsOffsetMs.coerceIn(-10000L, 10000L),
        defaultSpeed = defaultSpeed.coerceIn(0.25f, 3f),
        eqBands = List(EQ_BAND_COUNT) { i ->
            (eqBands.getOrElse(i) { 0 }).coerceIn(-1500, 1500)
        },
        minDurationSeconds = minDurationSeconds.coerceAtLeast(0),
        seekStepSeconds = if (seekStepSeconds in listOf(5, 10, 15)) seekStepSeconds else 10,
        recentSearches = recentSearches
            .map { it.replace("\n", " ").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_RECENT_SEARCHES)
    )

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            onboardingDone = this[Keys.ONBOARDING_DONE] ?: defaults.onboardingDone,
            themeMode = enumOr(this[Keys.THEME_MODE], defaults.themeMode),
            accentColor = this[Keys.ACCENT_COLOR] ?: defaults.accentColor,
            gapless = this[Keys.GAPLESS] ?: defaults.gapless,
            resumeLast = this[Keys.RESUME_LAST] ?: defaults.resumeLast,
            defaultSpeed = this[Keys.DEFAULT_SPEED] ?: defaults.defaultSpeed,
            eqPreset = enumOr(this[Keys.EQ_PRESET], defaults.eqPreset),
            eqBands = parseEqBands(this[Keys.EQ_BANDS]),
            dockStyle = enumOr(this[Keys.DOCK_STYLE], defaults.dockStyle),
            snappySwipe = this[Keys.SNAPPY_SWIPE] ?: defaults.snappySwipe,
            haptics = this[Keys.HAPTICS] ?: defaults.haptics,
            miniArtStyle = enumOr(this[Keys.MINI_ART_STYLE], defaults.miniArtStyle),
            nowPlayingStyle = enumOr(this[Keys.NOW_PLAYING_STYLE], defaults.nowPlayingStyle),
            showAudioSpecs = this[Keys.SHOW_AUDIO_SPECS] ?: defaults.showAudioSpecs,
            showHdBadge = this[Keys.SHOW_HD_BADGE] ?: defaults.showHdBadge,
            showDuration = this[Keys.SHOW_DURATION] ?: defaults.showDuration,
            showPlayCount = this[Keys.SHOW_PLAY_COUNT] ?: defaults.showPlayCount,
            favoritesEndlessScroll = this[Keys.FAVORITES_ENDLESS_SCROLL]
                ?: defaults.favoritesEndlessScroll,
            nowPlayingSpecs = this[Keys.NOW_PLAYING_SPECS] ?: defaults.nowPlayingSpecs,
            widgetShowcase = enumOr(this[Keys.WIDGET_SHOWCASE], defaults.widgetShowcase),
            widgetCustomPlaylistId = this[Keys.WIDGET_CUSTOM_PLAYLIST_ID]
                ?: defaults.widgetCustomPlaylistId,
            minDurationSeconds = this[Keys.MIN_DURATION_SECONDS]
                ?: defaults.minDurationSeconds,
            excludedFolders = this[Keys.EXCLUDED_FOLDERS] ?: defaults.excludedFolders,
            hideCallRecordings = this[Keys.HIDE_CALL_RECORDINGS] ?: defaults.hideCallRecordings,
            recentSearches = this[Keys.RECENT_SEARCHES]
                ?.split("\n")
                ?.filter { it.isNotEmpty() }
                ?: defaults.recentSearches,
            dynamicArtTheme = this[Keys.DYNAMIC_ART] ?: defaults.dynamicArtTheme,
            reducedMotion = this[Keys.REDUCED_MOTION] ?: defaults.reducedMotion,
            visualizerSensitivity = this[Keys.VIZ_SENSITIVITY] ?: defaults.visualizerSensitivity,
            lyricsFontSize = this[Keys.LYRICS_FONT] ?: defaults.lyricsFontSize,
            lyricsOffsetMs = this[Keys.LYRICS_OFFSET] ?: defaults.lyricsOffsetMs,
            aiDjEnabled = this[Keys.AI_DJ] ?: defaults.aiDjEnabled,
            moodSyncEnabled = this[Keys.MOOD_SYNC] ?: defaults.moodSyncEnabled,
            analyticsEnabled = this[Keys.ANALYTICS] ?: defaults.analyticsEnabled,
            libraryGridView = this[Keys.LIBRARY_GRID] ?: defaults.libraryGridView,
            profileName = this[Keys.PROFILE_NAME] ?: defaults.profileName,
            profilePhotoPath = this[Keys.PROFILE_PHOTO] ?: defaults.profilePhotoPath,
            appLockEnabled = this[Keys.APP_LOCK] ?: defaults.appLockEnabled,
            appLockPinHash = this[Keys.APP_LOCK_PIN] ?: defaults.appLockPinHash,
            biometricEnabled = this[Keys.BIOMETRIC] ?: defaults.biometricEnabled,
            songOfDayNotify = this[Keys.SONG_DAY_NOTIFY] ?: defaults.songOfDayNotify,
            twsMode = this[Keys.TWS_MODE] ?: defaults.twsMode,
            fontStyle = enumOr(this[Keys.FONT_STYLE], defaults.fontStyle),
            shakeToNext = this[Keys.SHAKE_NEXT] ?: defaults.shakeToNext,
            introSkip = this[Keys.INTRO_SKIP] ?: defaults.introSkip,
            eqProfiles = this[Keys.EQ_PROFILES] ?: defaults.eqProfiles,
            pomodoroFocusMin = this[Keys.POMO_FOCUS] ?: defaults.pomodoroFocusMin,
            pomodoroBreakMin = this[Keys.POMO_BREAK] ?: defaults.pomodoroBreakMin,
            widgetStyle = enumOr(this[Keys.WIDGET_STYLE], defaults.widgetStyle),
            lastUpdateCheckMs = this[Keys.LAST_UPDATE_CHECK] ?: defaults.lastUpdateCheckMs,
            dismissedUpdateVersion = this[Keys.DISMISSED_UPDATE_VERSION] ?: defaults.dismissedUpdateVersion,
            dismissedUpdateAtMs = this[Keys.DISMISSED_UPDATE_AT] ?: defaults.dismissedUpdateAtMs,
            pocketMode = this[Keys.POCKET_MODE] ?: defaults.pocketMode,
            clapToPlay = this[Keys.CLAP_TO_PLAY] ?: defaults.clapToPlay,
            cassetteMode = this[Keys.CASSETTE_MODE] ?: defaults.cassetteMode,
            pookieMode = this[Keys.POOKIE_MODE] ?: defaults.pookieMode,
            spiderMode = this[Keys.SPIDER_MODE] ?: defaults.spiderMode,
            ghostWakeAlarms = this[Keys.GHOST_WAKE_ALARMS] ?: defaults.ghostWakeAlarms,
            lockScreenPlayer = this[Keys.LOCK_SCREEN_PLAYER] ?: defaults.lockScreenPlayer,
            headphoneUnplugPause = this[Keys.HEADPHONE_UNPLUG_PAUSE] ?: defaults.headphoneUnplugPause,
            headphonePlugPlay = this[Keys.HEADPHONE_PLUG_PLAY] ?: defaults.headphonePlugPlay,
            batterySaver = this[Keys.BATTERY_SAVER] ?: defaults.batterySaver,
            offlinePackPinned = this[Keys.OFFLINE_PACK_PINNED] ?: defaults.offlinePackPinned,
            offlinePackSources = this[Keys.OFFLINE_PACK_SOURCES] ?: defaults.offlinePackSources,
            keepPlayingWithOtherApps = this[Keys.KEEP_PLAYING_OTHER_APPS] ?: defaults.keepPlayingWithOtherApps,
            vexonCoins = this[Keys.VEXON_COINS] ?: defaults.vexonCoins,
            unlockedCosmetics = this[Keys.UNLOCKED_COSMETICS] ?: defaults.unlockedCosmetics,
            seekStepSeconds = this[Keys.SEEK_STEP_SECONDS] ?: defaults.seekStepSeconds,
            volumeLongPressSkip = this[Keys.VOLUME_LONG_PRESS] ?: defaults.volumeLongPressSkip
        )
    }

    private fun MutablePreferences.write(s: Settings) {
        this[Keys.ONBOARDING_DONE] = s.onboardingDone
        this[Keys.THEME_MODE] = s.themeMode.name
        this[Keys.ACCENT_COLOR] = s.accentColor
        this[Keys.GAPLESS] = s.gapless
        this[Keys.RESUME_LAST] = s.resumeLast
        this[Keys.DEFAULT_SPEED] = s.defaultSpeed
        this[Keys.EQ_PRESET] = s.eqPreset.name
        this[Keys.EQ_BANDS] = s.eqBands.joinToString(",")
        this[Keys.DOCK_STYLE] = s.dockStyle.name
        this[Keys.SNAPPY_SWIPE] = s.snappySwipe
        this[Keys.HAPTICS] = s.haptics
        this[Keys.MINI_ART_STYLE] = s.miniArtStyle.name
        this[Keys.NOW_PLAYING_STYLE] = s.nowPlayingStyle.name
        this[Keys.SHOW_AUDIO_SPECS] = s.showAudioSpecs
        this[Keys.SHOW_HD_BADGE] = s.showHdBadge
        this[Keys.SHOW_DURATION] = s.showDuration
        this[Keys.SHOW_PLAY_COUNT] = s.showPlayCount
        this[Keys.FAVORITES_ENDLESS_SCROLL] = s.favoritesEndlessScroll
        this[Keys.NOW_PLAYING_SPECS] = s.nowPlayingSpecs
        this[Keys.WIDGET_SHOWCASE] = s.widgetShowcase.name
        this[Keys.WIDGET_CUSTOM_PLAYLIST_ID] = s.widgetCustomPlaylistId
        this[Keys.MIN_DURATION_SECONDS] = s.minDurationSeconds
        this[Keys.EXCLUDED_FOLDERS] = s.excludedFolders
        this[Keys.HIDE_CALL_RECORDINGS] = s.hideCallRecordings
        this[Keys.RECENT_SEARCHES] = s.recentSearches.joinToString("\n")
        this[Keys.DYNAMIC_ART] = s.dynamicArtTheme
        this[Keys.REDUCED_MOTION] = s.reducedMotion
        this[Keys.VIZ_SENSITIVITY] = s.visualizerSensitivity
        this[Keys.LYRICS_FONT] = s.lyricsFontSize
        this[Keys.LYRICS_OFFSET] = s.lyricsOffsetMs
        this[Keys.AI_DJ] = s.aiDjEnabled
        this[Keys.MOOD_SYNC] = s.moodSyncEnabled
        this[Keys.ANALYTICS] = s.analyticsEnabled
        this[Keys.LIBRARY_GRID] = s.libraryGridView
        this[Keys.PROFILE_NAME] = s.profileName
        this[Keys.PROFILE_PHOTO] = s.profilePhotoPath
        this[Keys.APP_LOCK] = s.appLockEnabled
        this[Keys.APP_LOCK_PIN] = s.appLockPinHash
        this[Keys.BIOMETRIC] = s.biometricEnabled
        this[Keys.SONG_DAY_NOTIFY] = s.songOfDayNotify
        this[Keys.TWS_MODE] = s.twsMode
        this[Keys.FONT_STYLE] = s.fontStyle.name
        this[Keys.SHAKE_NEXT] = s.shakeToNext
        this[Keys.INTRO_SKIP] = s.introSkip
        this[Keys.EQ_PROFILES] = s.eqProfiles
        this[Keys.POMO_FOCUS] = s.pomodoroFocusMin.coerceIn(5, 90)
        this[Keys.POMO_BREAK] = s.pomodoroBreakMin.coerceIn(1, 30)
        this[Keys.WIDGET_STYLE] = s.widgetStyle.name
        this[Keys.LAST_UPDATE_CHECK] = s.lastUpdateCheckMs
        this[Keys.DISMISSED_UPDATE_VERSION] = s.dismissedUpdateVersion
        this[Keys.DISMISSED_UPDATE_AT] = s.dismissedUpdateAtMs
        this[Keys.POCKET_MODE] = s.pocketMode
        this[Keys.CLAP_TO_PLAY] = s.clapToPlay
        this[Keys.CASSETTE_MODE] = s.cassetteMode
        this[Keys.POOKIE_MODE] = s.pookieMode
        this[Keys.SPIDER_MODE] = s.spiderMode
        this[Keys.GHOST_WAKE_ALARMS] = s.ghostWakeAlarms
        this[Keys.LOCK_SCREEN_PLAYER] = s.lockScreenPlayer
        this[Keys.HEADPHONE_UNPLUG_PAUSE] = s.headphoneUnplugPause
        this[Keys.HEADPHONE_PLUG_PLAY] = s.headphonePlugPlay
        this[Keys.BATTERY_SAVER] = s.batterySaver
        this[Keys.OFFLINE_PACK_PINNED] = s.offlinePackPinned
        this[Keys.OFFLINE_PACK_SOURCES] = s.offlinePackSources
        this[Keys.KEEP_PLAYING_OTHER_APPS] = s.keepPlayingWithOtherApps
        this[Keys.VEXON_COINS] = s.vexonCoins.coerceAtLeast(0L)
        this[Keys.UNLOCKED_COSMETICS] = s.unlockedCosmetics
        this[Keys.SEEK_STEP_SECONDS] = s.seekStepSeconds
        this[Keys.VOLUME_LONG_PRESS] = s.volumeLongPressSkip
    }

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val GAPLESS = booleanPreferencesKey("gapless")
        val RESUME_LAST = booleanPreferencesKey("resume_last")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val SNAPPY_SWIPE = booleanPreferencesKey("snappy_swipe")
        val HAPTICS = booleanPreferencesKey("haptics")
        val MINI_ART_STYLE = stringPreferencesKey("mini_art_style")
        val NOW_PLAYING_STYLE = stringPreferencesKey("now_playing_style")
        val SHOW_AUDIO_SPECS = booleanPreferencesKey("show_audio_specs")
        val SHOW_HD_BADGE = booleanPreferencesKey("show_hd_badge")
        val SHOW_DURATION = booleanPreferencesKey("show_duration")
        val SHOW_PLAY_COUNT = booleanPreferencesKey("show_play_count")
        val FAVORITES_ENDLESS_SCROLL = booleanPreferencesKey("favorites_endless_scroll")
        val NOW_PLAYING_SPECS = booleanPreferencesKey("now_playing_specs")
        val WIDGET_SHOWCASE = stringPreferencesKey("widget_showcase")
        val WIDGET_CUSTOM_PLAYLIST_ID = longPreferencesKey("widget_custom_playlist_id")
        val MIN_DURATION_SECONDS = intPreferencesKey("min_duration_seconds")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val HIDE_CALL_RECORDINGS = booleanPreferencesKey("hide_call_recordings")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val DYNAMIC_ART = booleanPreferencesKey("dynamic_art_theme")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val VIZ_SENSITIVITY = floatPreferencesKey("viz_sensitivity")
        val LYRICS_FONT = intPreferencesKey("lyrics_font_size")
        val LYRICS_OFFSET = longPreferencesKey("lyrics_offset_ms")
        val AI_DJ = booleanPreferencesKey("ai_dj_enabled")
        val MOOD_SYNC = booleanPreferencesKey("mood_sync_enabled")
        val ANALYTICS = booleanPreferencesKey("analytics_enabled")
        val LIBRARY_GRID = booleanPreferencesKey("library_grid_view")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo_path")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin_hash")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val SONG_DAY_NOTIFY = booleanPreferencesKey("song_of_day_notify")
        val TWS_MODE = booleanPreferencesKey("tws_mode")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val SHAKE_NEXT = booleanPreferencesKey("shake_to_next")
        val INTRO_SKIP = booleanPreferencesKey("intro_skip")
        val EQ_PROFILES = stringPreferencesKey("eq_profiles")
        val POMO_FOCUS = intPreferencesKey("pomodoro_focus_min")
        val POMO_BREAK = intPreferencesKey("pomodoro_break_min")
        val WIDGET_STYLE = stringPreferencesKey("widget_style")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_ms")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
        val DISMISSED_UPDATE_AT = longPreferencesKey("dismissed_update_at_ms")
        val POCKET_MODE = booleanPreferencesKey("pocket_mode")
        val CLAP_TO_PLAY = booleanPreferencesKey("clap_to_play")
        val CASSETTE_MODE = booleanPreferencesKey("cassette_mode")
        val POOKIE_MODE = booleanPreferencesKey("pookie_mode")
        val SPIDER_MODE = booleanPreferencesKey("spider_mode")
        val GHOST_WAKE_ALARMS = stringPreferencesKey("ghost_wake_alarms")
        val LOCK_SCREEN_PLAYER = booleanPreferencesKey("lock_screen_player")
        val HEADPHONE_UNPLUG_PAUSE = booleanPreferencesKey("headphone_unplug_pause")
        val HEADPHONE_PLUG_PLAY = booleanPreferencesKey("headphone_plug_play")
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val OFFLINE_PACK_PINNED = booleanPreferencesKey("offline_pack_pinned")
        val OFFLINE_PACK_SOURCES = stringPreferencesKey("offline_pack_sources")
        val KEEP_PLAYING_OTHER_APPS = booleanPreferencesKey("keep_playing_with_other_apps")
        val VEXON_COINS = longPreferencesKey("vexon_coins")
        val UNLOCKED_COSMETICS = stringPreferencesKey("unlocked_cosmetics")
        val SEEK_STEP_SECONDS = intPreferencesKey("seek_step_seconds")
        val VOLUME_LONG_PRESS = booleanPreferencesKey("volume_long_press_skip")
    }

    companion object {
        const val EQ_BAND_COUNT = 5
        private const val MAX_RECENT_SEARCHES = 20

        private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
            if (name == null) fallback
            else try {
                enumValueOf<T>(name)
            } catch (e: IllegalArgumentException) {
                fallback
            }

        private fun parseEqBands(raw: String?): List<Int> {
            if (raw.isNullOrBlank()) return List(EQ_BAND_COUNT) { 0 }
            val parsed = raw.split(",").map { it.trim().toIntOrNull() ?: 0 }
            return List(EQ_BAND_COUNT) { i ->
                (parsed.getOrElse(i) { 0 }).coerceIn(-1500, 1500)
            }
        }
    }
}
