package com.likhon.totomusic.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.likhon.totomusic.GhostWakeActivity
import com.likhon.totomusic.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/** Ghost Wake — wake up to a song from your library. */
data class GhostWakeAlarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    /** Calendar.DAY_OF_WEEK values; empty = one-time (next occurrence). */
    val days: Set<Int> = emptySet(),
    val snoozeMinutes: Int = 5,
    val enabled: Boolean = true,
    val songId: Long = -1L,
    val songTitle: String = "",
    val songArtist: String = "",
    val songUri: String = ""
) {
    fun encode(): String = listOf(
        id.toString(), hour.toString(), minute.toString(),
        days.sorted().joinToString(","),
        snoozeMinutes.toString(), if (enabled) "1" else "0",
        songId.toString(),
        Uri.encode(songTitle), Uri.encode(songArtist), Uri.encode(songUri)
    ).joinToString("|")

    companion object {
        fun decode(line: String): GhostWakeAlarm? = runCatching {
            val p = line.split("|")
            GhostWakeAlarm(
                id = p[0].toLong(), hour = p[1].toInt(), minute = p[2].toInt(),
                days = p[3].split(",").mapNotNull { it.toIntOrNull() }.toSet(),
                snoozeMinutes = p[4].toIntOrNull() ?: 5,
                enabled = p[5] == "1",
                songId = p[6].toLongOrNull() ?: -1L,
                songTitle = Uri.decode(p.getOrElse(7) { "" }),
                songArtist = Uri.decode(p.getOrElse(8) { "" }),
                songUri = Uri.decode(p.getOrElse(9) { "" })
            )
        }.getOrNull()
    }
}

fun parseGhostWakeAlarms(raw: String): List<GhostWakeAlarm> =
    raw.lines().mapNotNull { GhostWakeAlarm.decode(it.trim()) }

fun encodeGhostWakeAlarms(alarms: List<GhostWakeAlarm>): String =
    alarms.joinToString("\n") { it.encode() }

/** Next trigger time (ms) strictly after [fromMs]. */
fun ghostWakeNextTrigger(alarm: GhostWakeAlarm, fromMs: Long = System.currentTimeMillis()): Long {
    for (addDays in 0..7) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = fromMs
            add(Calendar.DAY_OF_YEAR, addDays)
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= fromMs) continue
        if (alarm.days.isEmpty() || cal.get(Calendar.DAY_OF_WEEK) in alarm.days) {
            return cal.timeInMillis
        }
    }
    return fromMs + 24 * 60 * 60 * 1000L
}

object GhostWakeScheduler {
    fun canExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    private fun pendingIntent(context: Context, alarm: GhostWakeAlarm): PendingIntent {
        val intent = Intent(context, GhostWakeReceiver::class.java).apply {
            putExtra("alarm_id", alarm.id)
            putExtra("song_title", alarm.songTitle)
            putExtra("song_artist", alarm.songArtist)
            putExtra("song_uri", alarm.songUri)
            putExtra("snooze_minutes", alarm.snoozeMinutes)
        }
        return PendingIntent.getBroadcast(
            context, (alarm.id % 100000).toInt() + 7000, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, alarm: GhostWakeAlarm) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, alarm)
        if (!alarm.enabled) {
            am.cancel(pi)
            return
        }
        val trigger = ghostWakeNextTrigger(alarm)
        scheduleAt(context, am, trigger, pi)
    }

    fun scheduleSnooze(context: Context, alarm: GhostWakeAlarm, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduleAt(
            context, am,
            System.currentTimeMillis() + minutes * 60_000L,
            pendingIntent(context, alarm)
        )
    }

    private fun scheduleAt(context: Context, am: AlarmManager, trigger: Long, pi: PendingIntent) {
        runCatching {
            if (canExact(context)) {
                val show = PendingIntent.getActivity(
                    context, 7001,
                    Intent(context, GhostWakeActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, show), pi)
            } else {
                // Fallback without exact-alarm permission (may fire a bit late).
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            }
        }
    }

    fun scheduleAll(context: Context) {
        val alarms = runCatching {
            runBlocking {
                parseGhostWakeAlarms(SettingsStore(context).settings.first().ghostWakeAlarms)
            }
        }.getOrNull() ?: return
        alarms.forEach { schedule(context, it) }
    }

    fun cancel(context: Context, alarm: GhostWakeAlarm) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, alarm))
    }
}

class GhostWakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val title = intent?.getStringExtra("song_title") ?: ""
        val artist = intent?.getStringExtra("song_artist") ?: ""
        val uri = intent?.getStringExtra("song_uri") ?: ""
        val snooze = intent?.getIntExtra("snooze_minutes", 5) ?: 5
        val alarmId = intent?.getLongExtra("alarm_id", -1L) ?: -1L

        // Reschedule repeat / disable one-time alarms.
        Thread {
            runCatching {
                runBlocking {
                    val store = SettingsStore(context)
                    val alarms = parseGhostWakeAlarms(store.settings.first().ghostWakeAlarms)
                    val updated = alarms.map { a ->
                        if (a.id == alarmId && a.days.isEmpty()) a.copy(enabled = false) else a
                    }
                    store.update { it.copy(ghostWakeAlarms = encodeGhostWakeAlarms(updated)) }
                    updated.firstOrNull { it.id == alarmId && it.enabled }
                        ?.let { GhostWakeScheduler.schedule(context, it) }
                }
            }
        }.start()

        val activityIntent = Intent(context, GhostWakeActivity::class.java).apply {
            putExtra("alarm_id", alarmId)
            putExtra("song_title", title)
            putExtra("song_artist", artist)
            putExtra("song_uri", uri)
            putExtra("snooze_minutes", snooze)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        // Full-screen notification (proper way to wake the screen) + direct start fallback.
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        "ghost_wake", "Ghost Wake",
                        NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
            val fullScreen = PendingIntent.getActivity(
                context, 7101, activityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, "ghost_wake")
                .setSmallIcon(R.drawable.toto_icon)
                .setContentTitle("👻 Ghost Wake")
                .setContentText(if (title.isNotBlank()) "$title — $artist" else "Time to wake up!")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setFullScreenIntent(fullScreen, true)
                .setAutoCancel(true)
                .build()
            nm.notify(7102, notif)
        }
        runCatching { context.startActivity(activityIntent) }
    }
}
