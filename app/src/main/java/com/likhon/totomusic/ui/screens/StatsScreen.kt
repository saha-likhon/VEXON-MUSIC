package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.DotDivider
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.components.SongRow
import com.likhon.totomusic.ui.theme.TotoFontFamily

@Composable
fun StatsScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val songs by viewModel.songs.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val mostPlayed by viewModel.mostPlayed.collectAsState()

    val totalPlays = remember(stats) { stats.values.sumOf { it.playCount } }
    val byId = remember(songs) { songs.associateBy { it.id } }
    val listeningMs = remember(stats, byId) {
        stats.values.sumOf { st -> (byId[st.songId]?.durationMs ?: 0L) * st.playCount }
    }
    val topArtists = remember(stats, byId) {
        stats.values.groupBy { byId[it.songId]?.artist ?: "Unknown" }
            .mapValues { (_, rows) -> rows.sumOf { it.playCount } }
            .entries.filter { it.value > 0 }
            .sortedByDescending { it.value }.take(5)
    }
    val hours = listeningMs / 3_600_000L
    val minutes = (listeningMs % 3_600_000L) / 60_000L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(tr("YOUR STATS"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            GlyphVisualizer(isPlaying = playerState.isPlaying, columns = 28, rows = 5,
                modifier = Modifier.fillMaxWidth().height(34.dp))
            Spacer(Modifier.height(6.dp))
            DotDivider()
        }
        if (totalPlays == 0) {
            item {
                EmptyState(
                    icon = Icons.Filled.BarChart,
                    title = tr("No plays yet"),
                    subtitle = tr("Play some songs and Vexon will count your listening here.")
                )
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("TOTAL PLAYS", totalPlays.toString(), Modifier.weight(1f))
                    StatCard("LISTENING", "${hours}H ${minutes}M", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("SONGS", songs.size.toString(), Modifier.weight(1f))
                    StatCard("FAVOURITES", favoriteIds.size.toString(), Modifier.weight(1f))
                }
            }
            if (topArtists.isNotEmpty()) {
                item { SectionTitle("TOP ARTISTS") }
                itemsIndexed(topArtists, key = { _, e -> e.key }) { index, entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            String.format(java.util.Locale.US, "%02d", index + 1),
                            fontFamily = TotoFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(width = 40.dp, height = 24.dp)
                        )
                        Text(entry.key, style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${entry.value} plays", fontFamily = TotoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (mostPlayed.isNotEmpty()) {
                item { SectionTitle("TOP SONGS") }
                itemsIndexed(mostPlayed.take(10), key = { _, s -> s.id }) { index, song ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SongRow(
                            song = song, settings = settings,
                            isCurrent = playerState.currentSongId == song.id,
                            isPlaying = playerState.isPlaying,
                            isFavorite = song.id in favoriteIds,
                            playCount = stats[song.id]?.playCount ?: 0,
                            onClick = { viewModel.play(mostPlayed, index) },
                            onFavorite = { viewModel.toggleFavorite(song) },
                            index = index
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, fontFamily = TotoFontFamily, style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(value, fontFamily = TotoFontFamily, style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary)
        }
    }
}
