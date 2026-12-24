package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DnaBar(
    val label: String,
    val value: Long,
    val detail: String,
    /** Share of the full distribution (before top-N truncation); -1 = derive. */
    val percent: Int = -1
)
private data class DnaAxis(val label: String, val fraction: Float, val explanation: String)

@Composable
fun MusicDnaScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val songs by viewModel.songs.collectAsState()
    val events by viewModel.events.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    var showResetConfirm by remember { mutableStateOf(false) }

    val byId = remember(songs) { songs.associateBy { it.id } }
    val hasEvents = events.isNotEmpty()
    val totalPlays = remember(stats) { stats.values.sumOf { it.playCount } }
    val usingFallback = !hasEvents && totalPlays > 0

    // ---- Genre distribution ---------------------------------------------
    // By real listened time when events exist; otherwise by how many songs
    // of each genre are in the library (labelled). Blank tags are "Unknown".
    val genreBars = remember(songs, events, byId, hasEvents) {
        val totals = mutableMapOf<String, Long>()
        if (hasEvents) {
            events.forEach { event ->
                val song = byId[event.songId] ?: return@forEach
                val genre = song.genre.ifBlank { "Unknown" }
                totals[genre] = (totals[genre] ?: 0L) + event.listenedMs
            }
            val total = totals.values.sum().coerceAtLeast(1L)
            totals.entries.sortedByDescending { it.value }.take(8).map { (genre, ms) ->
                DnaBar(genre, ms, dnaMinutesText(ms), (ms * 100 / total).toInt())
            }
        } else {
            songs.forEach { song ->
                val genre = song.genre.ifBlank { "Unknown" }
                totals[genre] = (totals[genre] ?: 0L) + 1L
            }
            val total = totals.values.sum().coerceAtLeast(1L)
            totals.entries.sortedByDescending { it.value }.take(8).map { (genre, count) ->
                DnaBar(
                    genre, count,
                    if (count == 1L) "1 song" else "$count songs",
                    (count * 100 / total).toInt()
                )
            }
        }
    }

    // ---- Top artists / albums -------------------------------------------
    val topArtists = remember(events, stats, byId, usingFallback) {
        dnaRank(events, stats, byId, usingFallback) { it.artist }
    }
    val topAlbums = remember(events, stats, byId, usingFallback) {
        dnaRank(events, stats, byId, usingFallback) { it.album }
    }

    // ---- Favourite listening hours --------------------------------------
    val hourCounts = remember(events) {
        val counts = IntArray(24)
        val cal = Calendar.getInstance()
        events.forEach { event ->
            cal.timeInMillis = event.startedAt
            counts[cal.get(Calendar.HOUR_OF_DAY)]++
        }
        counts.toList()
    }
    val peakHour = remember(hourCounts) {
        if (hourCounts.all { it == 0 }) -1
        else hourCounts.indices.maxByOrNull { hourCounts[it] } ?: -1
    }

    // ---- Decades ---------------------------------------------------------
    val decadeBars = remember(songs) {
        val totals = mutableMapOf<String, Long>()
        songs.forEach { song ->
            val label = if (song.year in 1900..2100) {
                "${(song.year / 10) * 10}s"
            } else {
                "Unknown year"
            }
            totals[label] = (totals[label] ?: 0L) + 1L
        }
        totals.entries
            .sortedWith(compareBy({ it.key == "Unknown year" }, { it.key }))
            .map { (label, count) ->
                DnaBar(label, count, if (count == 1L) "1 song" else "$count songs")
            }
    }

    // ---- Radar axes (descriptive measurements, not personality) ----------
    val axes = remember(songs, events, favoriteIds, stats) {
        dnaAxes(songs, events, favoriteIds, stats.values.sumOf { it.playCount })
    }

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
                Column {
                    Text(
                        tr("MUSIC DNA"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("What your library and listening actually look like"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (songs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Fingerprint,
                    title = tr("No music yet"),
                    subtitle = tr("Once your library loads, your Music DNA will appear here.")
                )
            }
        } else {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DnaRadarChart(axes)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (hasEvents) {
                                "Each axis is measured from your recorded listening."
                            } else {
                                "Listening-based axes stay at zero until Vexon " +
                                    "records some plays."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(axes, key = { it.label }) { axis ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            axis.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            axis.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${(axis.fraction * 100).roundToInt()}%",
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (genreBars.isNotEmpty()) {
                item {
                    SectionTitle("GENRES")
                    Text(
                        if (hasEvents) "Share of your listening time"
                        else "Share of songs in your library (no plays recorded yet)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(genreBars, key = { it.label }) { bar -> DnaBarRow(bar, genreBars) }
            }

            if (topArtists.isNotEmpty()) {
                item {
                    SectionTitle("TOP ARTISTS")
                    if (usingFallback) {
                        Text(
                            tr("Ranked by play count — detailed listening time ") +
                                "is not recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                itemsIndexed(topArtists, key = { _, bar -> bar.label }) { index, bar ->
                    DnaRankRow(index, bar)
                }
            }
            if (topAlbums.isNotEmpty()) {
                item { SectionTitle("TOP ALBUMS") }
                itemsIndexed(topAlbums, key = { _, bar -> bar.label }) { index, bar ->
                    DnaRankRow(index, bar)
                }
            }

            item {
                SectionTitle("WHEN YOU LISTEN")
                Spacer(Modifier.height(8.dp))
                if (!hasEvents) {
                    Text(
                        tr("No listening history yet — play some songs and ") +
                            "your favourite hours will show here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    DnaHourChart(hourCounts)
                    if (peakHour >= 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Busiest hour: ${dnaHourLabel(peakHour)} " +
                                "(${hourCounts[peakHour]} plays started)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (decadeBars.isNotEmpty()) {
                item {
                    SectionTitle("DECADES IN YOUR LIBRARY")
                    Text(
                        tr("From the year tag on your files"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(decadeBars, key = { it.label }) { bar -> DnaBarRow(bar, decadeBars) }
            }

            item {
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Reset listening profile"))
                }
                Text(
                    tr("Resetting clears play counts and listening history. ") +
                        "Favourites, playlists and your music files stay untouched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(tr("Reset listening profile?")) },
            text = {
                Text(
                    "This clears your play counts and listening history, so " +
                        "Music DNA and stats start again from " +
                        "zero. Favourites and playlists are kept."
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.resetAnalytics()
                    showResetConfirm = false
                    Toast.makeText(context, "Listening profile reset", Toast.LENGTH_SHORT)
                        .show()
                }) { Text(tr("Reset")) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(tr("Cancel")) }
            }
        )
    }
}

@Composable
private fun DnaBarRow(bar: DnaBar, all: List<DnaBar>) {
    val max = (all.maxOfOrNull { it.value } ?: 0L).coerceAtLeast(1L)
    val total = all.sumOf { it.value }.coerceAtLeast(1L)
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                bar.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${bar.detail} • ${if (bar.percent >= 0) bar.percent else (bar.value * 100 / total)}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((bar.value.toFloat() / max.toFloat()).coerceIn(0.02f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(TotoColors.Violet, TotoColors.Pink)
                        )
                    )
            )
        }
    }
}

@Composable
private fun DnaRankRow(index: Int, bar: DnaBar) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            String.format(Locale.US, "%02d", index + 1),
            fontFamily = OutfitFontFamily,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(38.dp)
        )
        Text(
            bar.label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            bar.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DnaHourChart(hourCounts: List<Int>) {
    val max = (hourCounts.maxOrNull() ?: 0).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    val peakColor = TotoColors.Pink
    Column {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / 24f
            val barWidth = slot * 0.6f
            hourCounts.forEachIndexed { hour, count ->
                val barHeight = size.height * (count.toFloat() / max.toFloat())
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = if (count == max) peakColor else barColor,
                        topLeft = Offset(
                            hour * slot + (slot - barWidth) / 2f,
                            size.height - barHeight
                        ),
                        size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            barWidth / 2f, barWidth / 2f
                        )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("12 AM", "6 AM", "12 PM", "6 PM", "11 PM").forEachIndexed { i, label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = when (i) {
                        0 -> androidx.compose.ui.text.style.TextAlign.Start
                        4 -> androidx.compose.ui.text.style.TextAlign.End
                        else -> androidx.compose.ui.text.style.TextAlign.Center
                    }
                )
            }
        }
    }
}

@Composable
private fun DnaRadarChart(axes: List<DnaAxis>) {
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val fillColor = TotoColors.Violet.copy(alpha = 0.35f)
    val strokeColor = TotoColors.Pink
    val labelColor = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = Modifier
            .size(300.dp)
            .padding(8.dp)
    ) {
        if (axes.isEmpty()) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 52f
        val count = axes.size

        fun point(index: Int, fraction: Float): Offset {
            val angle = -PI / 2 + 2 * PI * index / count
            return Offset(
                center.x + (cos(angle) * radius * fraction).toFloat(),
                center.y + (sin(angle) * radius * fraction).toFloat()
            )
        }

        // Grid rings + spokes.
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ring ->
            val path = Path()
            for (i in 0 until count) {
                val p = point(i, ring)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, color = gridColor, style = Stroke(width = 1.5f))
        }
        for (i in 0 until count) {
            drawLine(gridColor, center, point(i, 1f), strokeWidth = 1.5f)
        }

        // Data polygon.
        val dataPath = Path()
        axes.forEachIndexed { index, axis ->
            val p = point(index, axis.fraction.coerceIn(0f, 1f))
            if (index == 0) dataPath.moveTo(p.x, p.y) else dataPath.lineTo(p.x, p.y)
        }
        dataPath.close()
        drawPath(dataPath, color = fillColor)
        drawPath(dataPath, color = strokeColor, style = Stroke(width = 3f))
        axes.forEachIndexed { index, axis ->
            drawCircle(strokeColor, radius = 5f, center = point(index, axis.fraction))
        }

        // Axis labels just outside the outer ring.
        axes.forEachIndexed { index, axis ->
            val anchor = point(index, 1.22f)
            val layout = textMeasurer.measure(
                axis.label,
                style = TextStyle(color = labelColor, fontSize = 11.sp)
            )
            drawText(
                layout,
                topLeft = Offset(
                    (anchor.x - layout.size.width / 2f)
                        .coerceIn(0f, size.width - layout.size.width),
                    (anchor.y - layout.size.height / 2f)
                        .coerceIn(0f, size.height - layout.size.height)
                )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Measurements (descriptive only — every number comes from real data)
// ---------------------------------------------------------------------------

private fun dnaAxes(
    songs: List<Song>,
    events: List<com.likhon.totomusic.data.db.PlaybackEventEntity>,
    favoriteIds: Set<Long>,
    totalPlayCount: Int
): List<DnaAxis> {
    val librarySize = songs.size.coerceAtLeast(1)
    val uniquePlayed = events.map { it.songId }.toSet()
    val byId = songs.associateBy { it.id }

    val variety = (uniquePlayed.size.toFloat() / librarySize).coerceIn(0f, 1f)

    // Loyalty: share of plays that were repeats of an already-played song.
    val loyalty = if (events.size > 1) {
        ((events.size - uniquePlayed.size).toFloat() / events.size).coerceIn(0f, 1f)
    } else 0f

    // Discovery: of the songs you played, how many were added in the last 90 days.
    val ninetyDaysAgoSec = (System.currentTimeMillis() / 1000L) - 90L * 24L * 60L * 60L
    val discovery = if (uniquePlayed.isNotEmpty()) {
        val recent = uniquePlayed.count { id ->
            (byId[id]?.dateAdded ?: 0L) >= ninetyDaysAgoSec
        }
        (recent.toFloat() / uniquePlayed.size).coerceIn(0f, 1f)
    } else 0f

    val favouritesRatio = (favoriteIds.size.toFloat() / librarySize).coerceIn(0f, 1f)

    // Session length: average listened time per recorded play, capped at 5 min.
    val sessionLength = if (events.isNotEmpty()) {
        val avgMs = events.sumOf { it.listenedMs }.toFloat() / events.size
        (avgMs / 300_000f).coerceIn(0f, 1f)
    } else 0f

    val knownGenres = songs.map { it.genre.trim() }
        .filter { it.isNotEmpty() }.toSet().size
    val genreSpread = (knownGenres.toFloat() / 8f).coerceIn(0f, 1f)

    return listOf(
        DnaAxis(
            "Variety", variety,
            "${uniquePlayed.size} of ${songs.size} library songs played"
        ),
        DnaAxis(
            "Loyalty", loyalty,
            if (events.isEmpty()) "No plays recorded yet"
            else "Share of your ${events.size} plays that were repeats"
        ),
        DnaAxis(
            "Discovery", discovery,
            "Played songs added to your library in the last 90 days"
        ),
        DnaAxis(
            "Favourites", favouritesRatio,
            "${favoriteIds.size} favourites in your library" +
                if (totalPlayCount > 0) " • $totalPlayCount total plays" else ""
        ),
        DnaAxis(
            "Session length", sessionLength,
            if (events.isEmpty()) "No plays recorded yet"
            else "Average ${dnaMinutesText(events.sumOf { it.listenedMs } / events.size)} per play"
        ),
        DnaAxis(
            "Genre spread", genreSpread,
            "$knownGenres known genre${if (knownGenres == 1) "" else "s"} in your library"
        )
    )
}

private fun dnaRank(
    events: List<com.likhon.totomusic.data.db.PlaybackEventEntity>,
    stats: Map<Long, com.likhon.totomusic.data.db.SongStatsEntity>,
    byId: Map<Long, Song>,
    usingFallback: Boolean,
    keyOf: (Song) -> String
): List<DnaBar> {
    val totals = mutableMapOf<String, Long>()
    if (usingFallback) {
        stats.values.filter { it.playCount > 0 }.forEach { row ->
            val song = byId[row.songId] ?: return@forEach
            val key = keyOf(song).ifBlank { "Unknown" }
            totals[key] = (totals[key] ?: 0L) + row.playCount
        }
        return totals.entries.sortedByDescending { it.value }.take(5).map { (label, plays) ->
            DnaBar(label, plays, if (plays == 1L) "1 play" else "$plays plays")
        }
    }
    events.forEach { event ->
        val song = byId[event.songId] ?: return@forEach
        val key = keyOf(song).ifBlank { "Unknown" }
        totals[key] = (totals[key] ?: 0L) + event.listenedMs
    }
    return totals.entries.sortedByDescending { it.value }.take(5).map { (label, ms) ->
        DnaBar(label, ms, dnaMinutesText(ms))
    }
}

private fun dnaMinutesText(ms: Long): String {
    val minutes = ms / 60_000L
    return when {
        minutes < 1L -> "<1 min"
        minutes < 60L -> "$minutes min"
        else -> "${minutes / 60L}h ${minutes % 60L}m"
    }
}

private fun dnaHourLabel(hour: Int): String = when {
    hour == 0 -> "12 AM"
    hour < 12 -> "$hour AM"
    hour == 12 -> "12 PM"
    else -> "${hour - 12} PM"
}
