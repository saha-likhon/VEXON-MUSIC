package com.likhon.totomusic.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.likhon.totomusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val version: String, val url: String)

/**
 * Update check against GitHub Releases — the app's ONLY network use.
 * No tracking/analytics. Fails silently offline.
 */
object UpdateChecker {
    private const val API_URL =
        "https://api.github.com/repos/saha-likhon/VEXON-MUSIC/releases/latest"
    const val RELEASES_URL = "https://github.com/saha-likhon/VEXON-MUSIC/releases"

    fun currentVersion(context: Context): String =
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "0.0.0"

    /** Returns UpdateInfo if a newer release exists, null if up to date or on any failure. */
    suspend fun check(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "VEXON-MUSIC-update-check")
            }
            try {
                if (conn.responseCode != 200) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name").removePrefix("v").trim()
                if (tag.isBlank()) return@withContext null
                if (!isNewer(tag, currentVersion(context))) return@withContext null
                // Prefer the APK asset download URL, else the release page.
                var url = json.optString("html_url").ifBlank { RELEASES_URL }
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                            url = a.optString("browser_download_url").ifBlank { url }
                            break
                        }
                    }
                }
                UpdateInfo(tag, url)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun isNewer(latest: String, current: String): Boolean {
        fun parts(v: String) = v.split(".").map { it.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(latest); val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun openUpdate(context: Context, info: UpdateInfo) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(info.url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun notifyUpdate(context: Context, info: UpdateInfo) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        "app_updates", "App updates",
                        NotificationManager.IMPORTANCE_DEFAULT
                    )
                )
            }
            val open = PendingIntent.getActivity(
                context, 2501,
                Intent(Intent.ACTION_VIEW, Uri.parse(info.url)),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, "app_updates")
                .setSmallIcon(R.drawable.toto_icon)
                .setContentTitle("New update available v${info.version}")
                .setContentText("Tap to download the latest VEXON MUSIC.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            nm.notify(2502, notif)
        }
    }
}
