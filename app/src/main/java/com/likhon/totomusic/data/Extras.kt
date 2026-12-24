package com.likhon.totomusic.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.likhon.totomusic.MainActivity
import com.likhon.totomusic.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Calendar

const val VEXON_RELEASES_URL = "https://github.com/saha-likhon/VEXON-MUSIC/releases"
const val DEVELOPER_PORTFOLIO_URL = "https://sahalikhon.is-a.dev"
const val DEVELOPER_FACEBOOK_URL = "https://www.facebook.com/rakesh.saha.likhon"

fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("vexon-lock:$pin".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

/** Deterministic Song of the Day: same song all day, changes daily. */
fun songOfTheDay(songs: List<Song>, epochDay: Long = System.currentTimeMillis() / 86_400_000L): Song? {
    if (songs.isEmpty()) return null
    val sorted = songs.sortedBy { it.id }
    var h = epochDay * 2654435761L
    h = h xor (h ushr 16)
    val idx = ((h % sorted.size) + sorted.size) % sorted.size
    return sorted[idx.toInt()]
}

/** Copies a picked profile photo into internal storage so it survives restarts. */
fun saveProfilePhoto(context: Context, uri: Uri): String? {
    return runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        val bmp = BitmapFactory.decodeStream(input)
        input.close()
        if (bmp == null) return@runCatching null
        val max = 512
        val scale = minOf(1f, max.toFloat() / maxOf(bmp.width, bmp.height))
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(
            bmp, (bmp.width * scale).toInt().coerceAtLeast(1),
            (bmp.height * scale).toInt().coerceAtLeast(1), true
        ) else bmp
        val file = File(context.filesDir, "profile_photo.jpg")
        FileOutputStream(file).use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        file.absolutePath
    }.getOrNull()
}

/** Schedules the daily 8 AM Song of the Day notification (inexact, no special permission). */
fun scheduleSongOfDay(context: Context) {
    val settings = runCatching {
        runBlocking { SettingsStore(context).settings.first() }
    }.getOrNull() ?: return
    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pi = PendingIntent.getBroadcast(
        context, 4201,
        Intent(context, SongOfDayReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    if (!settings.songOfDayNotify) {
        am.cancel(pi); return
    }
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
    }
    runCatching {
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }
}

class SongOfDayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        scheduleSongOfDay(context) // re-arm for tomorrow
        Thread {
            runCatching {
                val songs = runBlocking { MusicRepository(context).scan() }
                val song = songOfTheDay(songs) ?: return@Thread
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    nm.createNotificationChannel(
                        NotificationChannel("song_of_day", "Song of the Day",
                            NotificationManager.IMPORTANCE_DEFAULT)
                    )
                }
                val open = PendingIntent.getActivity(
                    context, 4202,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra("shortcut_action", "song_of_day")
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, "song_of_day")
                    .setSmallIcon(R.drawable.toto_icon)
                    .setContentTitle("👻 Song of the Day")
                    .setContentText("${song.title} — ${song.artist}")
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build()
                nm.notify(4203, notif)
            }
        }.start()
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        scheduleSongOfDay(context)
        GhostWakeScheduler.scheduleAll(context)
    }
}
