package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.db.PlaybackEventEntity
import com.likhon.totomusic.data.db.SongStatsEntity
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.components.formatDuration
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import kotlin.math.ln
import kotlin.random.Random

private enum class DjMode(val label: String, val icon: ImageVector, val blurb: String) {
    CHILL("Chill", Icons.Filled.Spa, "Slow, soft and easy-going picks."),
    PARTY("Party", Icons.Filled.Celebration, "Upbeat, familiar, crowd-pleasing tracks."),
    FOCUS("Focus", Icons.Filled.CenterFocusStrong, "Longer, calmer songs that stay out of the way."),
    ROMANTIC("Romantic", Icons.Filled.Favorite, "Love songs and slow favourites."),
    ENERGY("Energy", Icons.Filled.Bolt, "Fast, loud and driving."),
    DISCOVERY("Discovery", Icons.Filled.Explore, "Songs you rarely or never play, from artists you like.")
}

private data class DjPick(val song: Song, val score: Double, val reasons: List<String>)

@Composable
fun AiDjScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val songs by viewModel.songs.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val events by viewModel.events.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()

    var mode by remember { mutableStateOf(DjMode.CHILL) }
    var seed by remember { mutableStateOf(1L) }
    var removedIds by remember(mode, seed) { mutableStateOf<Set<Long>>(emptySet()) }

    val hasHistory = remember(stats, events) {
        events.isNotEmpty() || stats.values.any { it.playCount > 0 }
    }

    val picks = remember(songs, stats, events, favoriteIds, mode, seed) {
        buildDjQueue(songs, stats, events, favoriteIds, mode, seed)
    }
    val queue = picks.filter { it.song.id !in removedIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        tr("AI DJ"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("Offline DJ — scored on this device from your own listening."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            GlyphVisualizer(
                isPlaying = playerState.isPlaying,
                columns = 28,
                rows = 5,
                modifier = Modifier.fillMaxWidth().height(30.dp)
            )
        }

        if (!settings.aiDjEnabled) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    TotoColors.Violet.copy(alpha = 0.30f),
                                    TotoColors.Pink.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .border(1.dp, TotoColors.Violet.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        tr("AI DJ is turned off"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("Turn it on to build queues from your play counts, favourites, ") +
                            "skips and recent listening. Everything stays on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { viewModel.updateSettings { it.copy(aiDjEnabled = true) } }) {
                        Text(tr("Enable AI DJ"))
                    }
                }
            }
        } else if (songs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.AutoAwesome,
                    title = tr("No songs to DJ yet"),
                    subtitle = tr("Add music to your library and the DJ will build a queue from it.")
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DjMode.entries.forEach { djMode ->
                        DjModeChip(
                            mode = djMode,
                            selected = djMode == mode,
                            onClick = { mode = djMode }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    mode.blurb,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!hasHistory) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("No listening history yet — this queue is built from your ") +
                            "favourites and library only. It gets smarter as you listen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TotoColors.ElectricPurple
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            if (queue.isNotEmpty()) {
                                viewModel.playSource = "AI DJ ${mode.label}"
                                viewModel.play(queue.map { it.song }, 0)
                            }
                        },
                        enabled = queue.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Accept & Play (${queue.size})")
                    }
                    OutlinedButton(onClick = { seed += 1L }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Regenerate"))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Tap a song to play the queue from there. Use × to remove a pick."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (queue.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.AutoAwesome,
                        title = tr("Queue is empty"),
                        subtitle = tr("You removed every pick. Regenerate to build a fresh queue.")
                    )
                }
            } else {
                itemsIndexed(queue, key = { _, pick -> pick.song.id }) { index, pick ->
                    DjPickRow(
                        pick = pick,
                        index = index,
                        isCurrent = playerState.currentSongId == pick.song.id,
                        isPlaying = playerState.isPlaying,
                        onClick = {
                            viewModel.playSource = "AI DJ ${mode.label}"
                            viewModel.play(queue.map { it.song }, index)
                        },
                        onRemove = { removedIds = removedIds + pick.song.id }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun DjModeChip(mode: DjMode, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Brush.linearGradient(listOf(TotoColors.Violet, TotoColors.Pink))
                else Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .border(
                1.dp,
                if (selected) Color.Transparent else MaterialTheme.colorScheme.outline,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            mode.icon,
            contentDescription = null,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            mode.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DjPickRow(
    pick: DjPick,
    index: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tr("%02d").format(index + 1),
            fontFamily = OutfitFontFamily,
            style = MaterialTheme.typography.labelLarge,
            color = if (isCurrent) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(30.dp)
        )
        ArtworkImage(uri = pick.song.artworkUri, size = 50.dp, corner = 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                pick.song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${pick.song.artist}  •  ${formatDuration(pick.song.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (pick.reasons.isNotEmpty()) {
                Text(
                    pick.reasons.joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TotoColors.ElectricPurple,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isCurrent && isPlaying) {
            GlyphVisualizer(
                isPlaying = true,
                columns = 4,
                rows = 4,
                modifier = Modifier.size(width = 26.dp, height = 20.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(TotoColors.Violet.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = pick.score.toInt().coerceAtLeast(0).toString(),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove from queue",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Scores every library song for [mode] from real on-device data only:
 * play counts, favourites, artist/genre affinity, recency, the last 10
 * playback events (repetition avoidance) and skip history. Mode heuristics
 * use genre/title keywords, duration and year. [seed] only breaks ties, so
 * Regenerate reshuffles near-equal picks without ignoring your taste.
 */
private fun buildDjQueue(
    songs: List<Song>,
    stats: Map<Long, SongStatsEntity>,
    events: List<PlaybackEventEntity>,
    favoriteIds: Set<Long>,
    mode: DjMode,
    seed: Long
): List<DjPick> {
    if (songs.isEmpty()) return emptyList()
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L

    val byId = songs.associateBy { it.id }
    val artistPlays = HashMap<String, Int>()
    val genrePlays = HashMap<String, Int>()
    stats.values.forEach { st ->
        if (st.playCount <= 0) return@forEach
        val song = byId[st.songId] ?: return@forEach
        artistPlays[song.artist] = (artistPlays[song.artist] ?: 0) + st.playCount
        if (song.genre.isNotBlank()) {
            genrePlays[song.genre.lowercase()] =
                (genrePlays[song.genre.lowercase()] ?: 0) + st.playCount
        }
    }
    val maxArtistPlays = artistPlays.values.maxOrNull()?.toDouble() ?: 0.0
    val maxGenrePlays = genrePlays.values.maxOrNull()?.toDouble() ?: 0.0
    val topArtist = artistPlays.maxByOrNull { it.value }?.key

    val sortedEvents = events.sortedByDescending { it.startedAt }
    val recentIds = sortedEvents.take(10).map { it.songId }
    val skipsBySong = events.filter { it.skipped }.groupingBy { it.songId }.eachCount()
    val eventsBySong = events.groupBy { it.songId }

    val scored = songs.map { song ->
        val st = stats[song.id]
        val playCount = st?.playCount ?: 0
        val reasons = mutableListOf<Pair<Double, String>>()
        var score = 0.0

        // Play count (Discovery inverts it: unplayed songs win).
        if (mode == DjMode.DISCOVERY) {
            if (playCount == 0) {
                score += 26.0; reasons += 26.0 to "Never played"
            } else {
                score -= ln(1.0 + playCount) * 10.0
                if (playCount <= 2) reasons += 6.0 to "Rarely played"
            }
            val addedDaysAgo = (now / 1000L - song.dateAdded) / 86_400L
            if (song.dateAdded > 0 && addedDaysAgo in 0..30) {
                score += 10.0; reasons += 10.0 to "Recently added"
            }
        } else {
            val pts = ln(1.0 + playCount) * 16.0
            score += pts
            if (playCount >= 5) reasons += pts to "Played $playCount times"
        }

        // Favourite.
        if (song.id in favoriteIds) {
            val pts = if (mode == DjMode.DISCOVERY) 8.0 else 20.0
            score += pts; reasons += pts to "Favourite"
        }

        // Artist affinity.
        val aPlays = artistPlays[song.artist] ?: 0
        if (maxArtistPlays > 0 && aPlays > 0) {
            val pts = (aPlays / maxArtistPlays) * 24.0
            score += pts
            if (song.artist == topArtist) reasons += pts to "Top artist"
            else if (pts >= 12.0) reasons += pts to "Artist you play a lot"
        }

        // Genre affinity.
        if (song.genre.isNotBlank() && maxGenrePlays > 0) {
            val gPlays = genrePlays[song.genre.lowercase()] ?: 0
            if (gPlays > 0) {
                val pts = (gPlays / maxGenrePlays) * 14.0
                score += pts
                if (pts >= 9.0) reasons += pts to "Genre you love"
            }
        }

        // Recency from stats, falling back to the newest event for the song.
        val lastPlayed = maxOf(
            st?.lastPlayedAt ?: 0L,
            eventsBySong[song.id]?.maxOfOrNull { it.startedAt } ?: 0L
        )
        if (lastPlayed <= 0L) {
            if (mode != DjMode.DISCOVERY) {
                score += 8.0; reasons += 8.0 to "Not played yet"
            }
        } else {
            val daysAgo = (now - lastPlayed).toDouble() / dayMs
            when {
                daysAgo < 1.0 -> score -= 16.0
                daysAgo < 7.0 -> score += 3.0
                daysAgo > 30.0 -> {
                    score += 13.0; reasons += 13.0 to "Not played recently"
                }
                else -> score += 7.0
            }
        }

        // Repetition avoidance: penalise the last 10 played, newest hardest.
        val recentIndex = recentIds.indexOf(song.id)
        if (recentIndex >= 0) score -= (30 - recentIndex * 3).toDouble()

        // Skip penalty + completion reward from real events.
        val skips = skipsBySong[song.id] ?: 0
        if (skips > 0) score -= minOf(skips * 8, 32).toDouble()
        val songEvents = eventsBySong[song.id].orEmpty()
        if (songEvents.isNotEmpty()) {
            val avgCompletion = songEvents.map { it.completionPercent }.average()
            if (avgCompletion >= 80.0) {
                score += 8.0; reasons += 8.0 to "You usually finish it"
            } else if (avgCompletion < 35.0) {
                score -= 8.0
            }
        }

        // Mode heuristics: keywords, duration, year.
        val haystack = "${song.genre} ${song.title} ${song.album}".lowercase()
        val minutes = song.durationMs / 60_000.0
        fun keywordPts(points: Double, label: String, vararg words: String) {
            if (words.any { haystack.contains(it) }) {
                score += points; reasons += points to label
            }
        }
        when (mode) {
            DjMode.CHILL -> {
                keywordPts(14.0, "Chill sound", "lofi", "lo-fi", "acoustic", "jazz", "ambient", "chill", "soft", "unplugged")
                if (minutes in 3.0..6.0) score += 5.0
                if (minutes < 2.0) score -= 6.0
            }
            DjMode.PARTY -> {
                keywordPts(16.0, "Party sound", "dance", "edm", "pop", "remix", "dj", "party", "club", "hip hop", "hip-hop")
                if (minutes in 2.0..4.5) score += 6.0
                if (playCount >= 3) { score += 6.0; reasons += 6.0 to "Crowd favourite" }
            }
            DjMode.FOCUS -> {
                keywordPts(14.0, "Focus-friendly", "instrumental", "ambient", "classical", "piano", "lofi", "lo-fi", "study", "soundtrack")
                if (minutes >= 4.0) { score += 7.0; reasons += 7.0 to "Long and steady" }
                if (skips == 0 && playCount > 0) score += 4.0
            }
            DjMode.ROMANTIC -> {
                keywordPts(16.0, "Romantic pick", "love", "romantic", "ballad", "bhalobasha", "ভালোবাসা", "prem", "প্রেম", "heart")
                if (minutes in 3.5..7.0) score += 5.0
                if (song.year in 1970..2005) { score += 5.0; reasons += 5.0 to "Old favourite era" }
            }
            DjMode.ENERGY -> {
                keywordPts(16.0, "High energy", "rock", "metal", "dance", "edm", "workout", "power", "bass", "remix")
                if (minutes in 2.0..4.0) score += 6.0
                if (minutes > 7.0) score -= 7.0
            }
            DjMode.DISCOVERY -> {
                if (aPlays > 0 && playCount == 0) {
                    score += 10.0; reasons += 10.0 to "New song, familiar artist"
                }
                if (song.genre.isNotBlank() && (genrePlays[song.genre.lowercase()] ?: 0) > 0 && playCount == 0) {
                    score += 6.0; reasons += 6.0 to "Genre you like, song you missed"
                }
            }
        }

        // Deterministic tie-break jitter; Regenerate changes the seed.
        score += Random(seed * 1_000_003L + song.id).nextDouble() * 6.0

        val topReasons = reasons.sortedByDescending { it.first }
            .map { it.second }.distinct().take(3)
        DjPick(song, score, topReasons)
    }.sortedByDescending { it.score }

    // Greedy diversity pass: at most 4 per artist, 3 per album, and never
    // two versions of the same song (remix/lofi/slowed duplicates used to
    // fill the queue). Caps relax on backfill; version duplicates never do.
    val queue = mutableListOf<DjPick>()
    val perArtist = HashMap<String, Int>()
    val perAlbum = HashMap<Long, Int>()
    val titleKeys = HashSet<String>()
    fun tryAdd(pick: DjPick, enforceCaps: Boolean): Boolean {
        if (queue.size >= 25) return false
        val titleKey = com.likhon.totomusic.data.SuggestionLogic
            .normalizedTitleKey(pick.song.title)
        if (titleKey in titleKeys) return false
        if (enforceCaps) {
            if ((perArtist[pick.song.artist.lowercase()] ?: 0) >= 4) return false
            if (pick.song.albumId != 0L &&
                (perAlbum[pick.song.albumId] ?: 0) >= 3
            ) return false
        }
        queue += pick
        titleKeys += titleKey
        perArtist[pick.song.artist.lowercase()] =
            (perArtist[pick.song.artist.lowercase()] ?: 0) + 1
        if (pick.song.albumId != 0L) {
            perAlbum[pick.song.albumId] = (perAlbum[pick.song.albumId] ?: 0) + 1
        }
        return true
    }
    for (pick in scored) tryAdd(pick, enforceCaps = true)
    if (queue.size < 25) {
        val chosen = queue.map { it.song.id }.toSet()
        for (pick in scored) {
            if (pick.song.id !in chosen) tryAdd(pick, enforceCaps = false)
        }
    }
    return queue
}
