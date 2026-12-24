package com.likhon.totomusic

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.likhon.totomusic.data.MusicRepository
import com.likhon.totomusic.data.SettingsStore
import com.likhon.totomusic.data.db.TotoDatabase

/** Application entry point; owns the app-wide singletons. */
class TotoApp : Application(), ImageLoaderFactory {

    val database: TotoDatabase by lazy { TotoDatabase.get(this) }

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }

    val repository: MusicRepository by lazy { MusicRepository(this) }

    override fun onCreate() {
        super.onCreate()
        // Save the stack trace of any crash so the next launch can show it
        // (test builds: the exact cause instead of "app closes on open").
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                java.io.File(filesDir, "last_crash.txt").writeText(
                    android.util.Log.getStackTraceString(error)
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Bounded artwork caches: smooth lists without eating all RAM. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()
}
