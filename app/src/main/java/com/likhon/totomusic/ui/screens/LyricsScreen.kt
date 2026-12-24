package com.likhon.totomusic.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.ui.TotoViewModel

data class LyricLineEntry(val timeMs: Long?, val text: String)

fun parseLyricLines(raw: String): List<LyricLineEntry> {
    val regex = Regex("""\[(\d+):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    return raw.lines().mapNotNull { line ->
        val match = regex.find(line)
        val text = line.replace(regex, "").trim()
        if (text.isEmpty() && match == null) null
        else {
            val ms = match?.let {
                val m = it.groupValues[1].toLongOrNull() ?: 0L
                val s = it.groupValues[2].toLongOrNull() ?: 0L
                val frac = it.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
                (m * 60 + s) * 1000 + frac
            }
            LyricLineEntry(ms, text.ifEmpty { "♪" })
        }
    }
}

/** Basic lyrics display: embedded lyrics / local .lrc beside the song. */
@Composable
fun LyricsScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val state by viewModel.playerState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val song = songs.firstOrNull { it.id == state.currentSongId }
    var raw by remember(state.currentSongId) { mutableStateOf<String?>(null) }
    var loading by remember(state.currentSongId) { mutableStateOf(true) }

    LaunchedEffect(song?.id) {
        loading = true
        raw = song?.let { viewModel.lyricsFor(it) }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        BackHeader("Lyrics", song?.let { "${it.title} • ${it.artist}" } ?: "Play a song first", onBack)
        if (song == null) {
            Text(
                "No song is playing. Play something, then come back for lyrics.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Offset ${settings.lyricsOffsetMs} ms", style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = {
                viewModel.updateSettings { it.copy(lyricsOffsetMs = it.lyricsOffsetMs - 250) }
            }) { Icon(Icons.Filled.Remove, contentDescription = "Lyrics earlier") }
            IconButton(onClick = {
                viewModel.updateSettings { it.copy(lyricsOffsetMs = it.lyricsOffsetMs + 250) }
            }) { Icon(Icons.Filled.Add, contentDescription = "Lyrics later") }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = {
                viewModel.updateSettings {
                    it.copy(lyricsFontSize = if (it.lyricsFontSize >= 26) 16 else it.lyricsFontSize + 2)
                }
            }) { Text("Font ${settings.lyricsFontSize}") }
        }
        Spacer(Modifier.height(14.dp))
        when {
            loading -> Text("Loading lyrics…")
            raw.isNullOrBlank() -> Column {
                Text(
                    "No lyrics found for this song.",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Vexon checks embedded lyrics and a .lrc file beside the song.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                val lines = remember(raw) { parseLyricLines(raw!!) }
                val position = state.positionMs + settings.lyricsOffsetMs
                val currentIndex = lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= position }
                val listState = rememberLazyListState()
                LaunchedEffect(currentIndex) {
                    if (currentIndex >= 0) {
                        listState.animateScrollToItem(maxOf(0, currentIndex - 2))
                    }
                }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(lines) { index, line ->
                        val active = index == currentIndex && line.timeMs != null
                        Text(
                            text = line.text,
                            fontSize = settings.lyricsFontSize.sp,
                            lineHeight = (settings.lyricsFontSize * 1.45f).sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
