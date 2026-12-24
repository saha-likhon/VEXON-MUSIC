package com.likhon.totomusic.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import kotlin.math.abs

/**
 * Pocket Mode: when enabled and the proximity sensor is covered (phone in
 * pocket), show a lock screen that swallows touches while music keeps
 * playing. Removing the phone from the pocket unlocks automatically;
 * long-press is the deliberate manual unlock.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PocketModeOverlay(enabled: Boolean) {
    val context = LocalContext.current
    var covered by remember { mutableStateOf(false) }
    var manualUnlock by remember { mutableStateOf(false) }

    DisposableEffect(enabled) {
        if (!enabled) {
            covered = false
            manualUnlock = false
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val value = event.values.firstOrNull() ?: return
                    val max = sensor?.maximumRange ?: 5f
                    val near = value < minOf(max, 5f)
                    if (!near) manualUnlock = false
                    covered = near
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (sensor != null) {
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            }
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    if (enabled && covered && !manualUnlock) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .combinedClickable(
                    onClick = { /* swallow touches */ },
                    onLongClick = { manualUnlock = true }
                )
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👻", fontSize = 56.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Pocket Mode",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Music keeps playing. Touches are locked.\nTake the phone out of your pocket to unlock,\nor long-press here.",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Clap to Play: listens ONLY while enabled (and RECORD_AUDIO granted).
 * A sharp loud peak after quiet, with 1.2s debounce, toggles play/pause.
 * Audio is analysed on-device in memory and never stored or sent.
 */
@Composable
fun ClapToPlayEffect(enabled: Boolean, onClap: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled || ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            onDispose { }
        } else {
            val sampleRate = 44100
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            var recorder: AudioRecord? = null
            var running = true
            val thread = Thread {
                runCatching {
                    @Suppress("MissingPermission")
                    val rec = AudioRecord(
                        MediaRecorder.AudioSource.MIC, sampleRate,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                        maxOf(minBuffer, sampleRate / 2)
                    )
                    recorder = rec
                    if (rec.state != AudioRecord.STATE_INITIALIZED) return@Thread
                    rec.startRecording()
                    val buffer = ShortArray(1024)
                    var prevPeak = 0
                    var lastClapAt = 0L
                    while (running) {
                        val read = rec.read(buffer, 0, buffer.size)
                        if (read <= 0) continue
                        var peak = 0
                        for (i in 0 until read) {
                            val v = abs(buffer[i].toInt())
                            if (v > peak) peak = v
                        }
                        val now = System.currentTimeMillis()
                        // Clap = sudden very loud peak after relative quiet.
                        if (peak > 22000 && prevPeak < 9000 && now - lastClapAt > 1200L) {
                            lastClapAt = now
                            onClap()
                        }
                        prevPeak = peak
                    }
                }
            }.apply { isDaemon = true; start() }
            onDispose {
                running = false
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                recorder = null
            }
        }
    }
}
