package com.likhon.totomusic.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.data.GhostWakeAlarm
import com.likhon.totomusic.data.GhostWakeScheduler
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.encodeGhostWakeAlarms
import com.likhon.totomusic.data.parseGhostWakeAlarms
import com.likhon.totomusic.ui.TotoViewModel
import java.util.Calendar

private val DAY_LABELS = listOf(
    Calendar.SUNDAY to "Sun", Calendar.MONDAY to "Mon", Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed", Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri", Calendar.SATURDAY to "Sat"
)

fun formatAlarmTime(hour: Int, minute: Int): String {
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val ampm = if (hour < 12) "AM" else "PM"
    return "%d:%02d %s".format(h12, minute, ampm)
}

/** Ghost Wake — wake up to a song. Alarm list + add flow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhostWakeScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val context = LocalContext.current
    val alarms = remember(settings.ghostWakeAlarms) {
        parseGhostWakeAlarms(settings.ghostWakeAlarms)
    }
    var showAdd by remember { mutableStateOf(false) }

    fun save(updated: List<GhostWakeAlarm>) {
        viewModel.updateSettings { it.copy(ghostWakeAlarms = encodeGhostWakeAlarms(updated)) }
        updated.forEach { GhostWakeScheduler.schedule(context, it) }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        BackHeader("👻 Ghost Wake", "Wake up to a song you love", onBack)

        if (!GhostWakeScheduler.canExact(context)) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Exact alarm permission is off",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Ghost Wake still works, but Android may ring it a little late. " +
                            "Allow exact alarms for on-time wake-ups.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }
                    }) { Text("Allow exact alarms") }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Add Ghost Wake alarm")
        }
        Spacer(Modifier.height(14.dp))

        if (alarms.isEmpty()) {
            Text(
                "No alarms yet. Add one and pick any song from your library — " +
                    "Ghost Wake fades it in gently when it's time.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(alarms, key = { it.id }) { alarm ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                formatAlarmTime(alarm.hour, alarm.minute),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                alarm.songTitle.ifBlank { "No song picked" } +
                                    if (alarm.songArtist.isNotBlank()) " — ${alarm.songArtist}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                (if (alarm.days.isEmpty()) "One time"
                                else DAY_LABELS.filter { it.first in alarm.days }
                                    .joinToString(" ") { it.second }) +
                                    "  •  Snooze ${alarm.snoozeMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alarm.enabled,
                            onCheckedChange = { enabled ->
                                save(alarms.map {
                                    if (it.id == alarm.id) it.copy(enabled = enabled) else it
                                })
                            }
                        )
                        IconButton(onClick = {
                            GhostWakeScheduler.cancel(context, alarm)
                            save(alarms.filter { it.id != alarm.id })
                        }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete alarm")
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAdd) {
        AddGhostWakeDialog(
            songs = songs,
            onDismiss = { showAdd = false },
            onSave = { alarm ->
                save(alarms + alarm)
                showAdd = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGhostWakeDialog(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onSave: (GhostWakeAlarm) -> Unit
) {
    val timeState = rememberTimePickerState(initialHour = 7, initialMinute = 0, is24Hour = false)
    var days by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var snooze by remember { mutableStateOf(5) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Song?>(null) }
    val shown = remember(songs, query) {
        val q = query.trim().lowercase()
        (if (q.isEmpty()) songs else songs.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }).take(30)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("👻 New Ghost Wake") },
        text = {
            LazyColumn {
                item {
                    TimePicker(state = timeState)
                    Spacer(Modifier.height(8.dp))
                    Text("Repeat", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_LABELS.forEach { (day, label) ->
                            FilterChip(
                                selected = day in days,
                                onClick = {
                                    days = if (day in days) days - day else days + day
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Snooze", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10).forEach { mins ->
                            FilterChip(
                                selected = snooze == mins,
                                onClick = { snooze = mins },
                                label = { Text("$mins min") }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Alarm song", fontWeight = FontWeight.Bold)
                    if (picked != null) {
                        Text(
                            "♪ ${picked!!.title} — ${picked!!.artist}",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search songs") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                }
                items(shown, key = { it.id }) { song ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { picked = song }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            song.title,
                            fontWeight = if (picked?.id == song.id) FontWeight.Bold
                            else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = picked != null,
                onClick = {
                    val song = picked ?: return@Button
                    onSave(
                        GhostWakeAlarm(
                            id = System.currentTimeMillis(),
                            hour = timeState.hour,
                            minute = timeState.minute,
                            days = days,
                            snoozeMinutes = snooze,
                            enabled = true,
                            songId = song.id,
                            songTitle = song.title,
                            songArtist = song.artist,
                            songUri = song.uri
                        )
                    )
                }
            ) { Text("Set alarm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
