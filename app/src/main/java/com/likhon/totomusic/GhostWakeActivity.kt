package com.likhon.totomusic

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.data.GhostWakeAlarm
import com.likhon.totomusic.data.GhostWakeScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Full-screen Ghost Wake alarm: plays the chosen song with fade-in. */
class GhostWakeActivity : ComponentActivity() {
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var volume = 0.05f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        val title = intent.getStringExtra("song_title") ?: ""
        val artist = intent.getStringExtra("song_artist") ?: ""
        val uri = intent.getStringExtra("song_uri") ?: ""
        val snooze = intent.getIntExtra("snooze_minutes", 5)
        val alarmId = intent.getLongExtra("alarm_id", -1L)

        startPlayback(uri)
        setContent {
            GhostWakeUi(
                title = title,
                artist = artist,
                snoozeMinutes = snooze,
                onSnooze = { minutes ->
                    stopPlayback()
                    GhostWakeScheduler.scheduleSnooze(
                        this,
                        GhostWakeAlarm(
                            id = alarmId, hour = 0, minute = 0,
                            snoozeMinutes = snooze,
                            songTitle = title, songArtist = artist, songUri = uri
                        ),
                        minutes
                    )
                    finish()
                },
                onDismiss = {
                    stopPlayback()
                    finish()
                }
            )
        }
    }

    private fun startPlayback(uri: String) {
        if (uri.isBlank()) return
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(this@GhostWakeActivity, Uri.parse(uri))
                isLooping = true
                setVolume(volume, volume)
                prepare()
                start()
            }
            // Fade in over ~30 seconds.
            val fade = object : Runnable {
                override fun run() {
                    volume = (volume + 0.03f).coerceAtMost(1f)
                    runCatching { player?.setVolume(volume, volume) }
                    if (volume < 1f) handler.postDelayed(this, 1000L)
                }
            }
            handler.postDelayed(fade, 1000L)
        }
    }

    private fun stopPlayback() {
        handler.removeCallbacksAndMessages(null)
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }
}

@Composable
private fun GhostWakeUi(
    title: String,
    artist: String,
    snoozeMinutes: Int,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val time = SimpleDateFormat("h:mm a", Locale.US).format(Date())
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A0C), Color(0xFF3D0A10), Color(0xFFD0021A))
                )
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("👻", fontSize = 84.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                "Ghost Wake",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp
            )
            Text(time, color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp)
            Spacer(Modifier.height(18.dp))
            Text(
                title.ifBlank { "Your alarm song" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                textAlign = TextAlign.Center
            )
            if (artist.isNotBlank()) {
                Text(artist, color = Color(0xFFFFC9C2), fontSize = 16.sp)
            }
            Spacer(Modifier.height(36.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onSnooze(5) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(50)
                ) { Text("Snooze 5 min", color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onSnooze(10) },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(50)
                ) { Text("Snooze 10 min", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFFD0021A)
                )
            ) { Text("Dismiss", fontWeight = FontWeight.Bold, fontSize = 19.sp) }
            Spacer(Modifier.height(10.dp))
            Text(
                "Default snooze: $snoozeMinutes min",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp
            )
        }
    }
}
