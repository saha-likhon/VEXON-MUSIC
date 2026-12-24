package com.likhon.totomusic.ui.screens

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import com.likhon.totomusic.R
import com.likhon.totomusic.data.EqProfile
import com.likhon.totomusic.data.currentAudioOutput
import com.likhon.totomusic.data.encodeEqProfiles
import com.likhon.totomusic.data.parseEqProfiles
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.theme.TotoColors
import com.likhon.totomusic.ui.tr
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun PomodoroScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val context = LocalContext.current

    var isFocus by remember { mutableStateOf(true) }
    var running by remember { mutableStateOf(false) }
    var cycles by remember { mutableIntStateOf(0) }
    var secondsLeft by remember(settings.pomodoroFocusMin) {
        mutableIntStateOf(settings.pomodoroFocusMin * 60)
    }

    fun phaseSeconds(focus: Boolean) =
        (if (focus) settings.pomodoroFocusMin else settings.pomodoroBreakMin) * 60

    LaunchedEffect(running, isFocus) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (running && secondsLeft <= 0) {
            val nextFocus = !isFocus
            if (!nextFocus) cycles++
            isFocus = nextFocus
            secondsLeft = phaseSeconds(nextFocus)
            notifyPhase(context, nextFocus)
            if (nextFocus) {
                if (!playerState.isPlaying && playerState.currentSongId != null) viewModel.togglePlayPause()
            } else {
                if (playerState.isPlaying) viewModel.togglePlayPause()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader(
            title = tr("Pomodoro Focus"),
            subtitle = tr("Music + focus timer"),
            onBack = onBack
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.toto_icon),
                contentDescription = null,
                modifier = Modifier.size(96.dp).clip(CircleShape)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (isFocus) tr("Focus time") else tr("Break time"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (isFocus) TotoColors.Violet else Color(0xFF22C55E)
            )
            Text(
                "%02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                fontSize = 64.sp, fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = {
                    1f - secondsLeft.toFloat() / phaseSeconds(isFocus).coerceAtLeast(1)
                },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = TotoColors.Violet
            )
            Spacer(Modifier.height(10.dp))
            Text(
                tr("Cycles done: $cycles"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    if (!running && isFocus && !playerState.isPlaying) {
                        when {
                            playerState.currentSongId != null -> viewModel.togglePlayPause()
                            songs.isNotEmpty() -> viewModel.smartShuffleAll()
                        }
                    }
                    running = !running
                }) {
                    Icon(
                        if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) tr("Pause") else tr("Start"))
                }
                Button(onClick = {
                    running = false; isFocus = true; cycles = 0
                    secondsLeft = phaseSeconds(true)
                }) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Reset"))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(tr("Focus length"), fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45).forEach { min ->
                    FilterChip(
                        selected = settings.pomodoroFocusMin == min,
                        onClick = {
                            viewModel.updateSettings { it.copy(pomodoroFocusMin = min) }
                            if (!running && isFocus) secondsLeft = min * 60
                        },
                        label = { Text(tr("$min min")) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(tr("Break length"), fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10).forEach { min ->
                    FilterChip(
                        selected = settings.pomodoroBreakMin == min,
                        onClick = {
                            viewModel.updateSettings { it.copy(pomodoroBreakMin = min) }
                            if (!running && !isFocus) secondsLeft = min * 60
                        },
                        label = { Text(tr("$min min")) }
                    )
                }
            }
        }
    }
}

private fun notifyPhase(context: Context, focus: Boolean) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 120, 250), -1))
    }
    runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "pomodoro"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Pomodoro", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val title = "Pomodoro"
        val text = if (focus) "Break over — back to focus!" else "Focus done — take a break!"
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.toto_icon)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        nm.notify(2401, notification)
    }
}

// ------------------------------------------------------- Headphone EQ profiles

@Composable
fun EqProfilesSection(viewModel: TotoViewModel) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val output = remember(refreshTick) { currentAudioOutput(context) }
    val profiles = remember(settings.eqProfiles) { parseEqProfiles(settings.eqProfiles) }
    var renameTarget by remember { mutableStateOf<EqProfile?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Headphones, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                tr("Headphone EQ profiles"),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { refreshTick++ }) {
                Icon(Icons.Filled.Refresh, contentDescription = tr("Refresh device"))
            }
        }
        Text(
            tr("Now connected: ${output.name}"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            tr("Saved EQ auto-applies when this device connects."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val profile = EqProfile(
                key = output.key, name = output.name,
                preset = settings.eqPreset, bands = settings.eqBands
            )
            val updated = profiles.filter { it.key != output.key } + profile
            viewModel.updateSettings { it.copy(eqProfiles = encodeEqProfiles(updated)) }
        }) {
            Text(tr("Save current EQ for this device"))
        }
        profiles.forEach { profile ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        profile.name + if (profile.key == output.key) " ●" else "",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        profile.preset.name.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    viewModel.updateSettings {
                        it.copy(eqPreset = profile.preset, eqBands = profile.bands)
                    }
                }) { Text(tr("Apply")) }
                IconButton(onClick = { renameTarget = profile; renameDraft = profile.name }) {
                    Icon(Icons.Filled.Edit, contentDescription = tr("Rename"), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = {
                    val updated = profiles.filter { it.key != profile.key }
                    viewModel.updateSettings { it.copy(eqProfiles = encodeEqProfiles(updated)) }
                }) {
                    Icon(Icons.Filled.Delete, contentDescription = tr("Delete"), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(tr("Rename profile")) },
            text = {
                OutlinedTextField(
                    value = renameDraft, onValueChange = { renameDraft = it.take(40) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = profiles.map {
                        if (it.key == target.key) it.copy(name = renameDraft.trim().ifBlank { it.name }) else it
                    }
                    viewModel.updateSettings { it.copy(eqProfiles = encodeEqProfiles(updated)) }
                    renameTarget = null
                }) { Text(tr("Save")) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(tr("Cancel")) }
            }
        )
    }
}
