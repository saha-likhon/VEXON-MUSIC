package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SentimentVeryDissatisfied
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.SongRow
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors

private data class MoodDef(
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val keywords: List<String>
)

private val MOODS = listOf(
    MoodDef(
        "Happy", Icons.Filled.SentimentVerySatisfied, Color(0xFFF59E0B),
        listOf("happy", "joy", "smile", "sunshine", "party", "pop", "dance", "celebrat")
    ),
    MoodDef(
        "Sad", Icons.Filled.SentimentVeryDissatisfied, Color(0xFF60A5FA),
        listOf("sad", "alone", "tears", "cry", "broken", "miss you", "goodbye", "pain", "dukkho", "দুঃখ")
    ),
    MoodDef(
        "Chill", Icons.Filled.Spa, Color(0xFF2DD4BF),
        listOf("chill", "lofi", "lo-fi", "acoustic", "jazz", "ambient", "soft", "unplugged")
    ),
    MoodDef(
        "Romantic", Icons.Filled.Favorite, Color(0xFFFF5A3C),
        listOf("love", "romantic", "ballad", "heart", "prem", "প্রেম", "bhalobasha", "ভালোবাসা")
    ),
    MoodDef(
        "Energetic", Icons.Filled.Bolt, Color(0xFFF97316),
        listOf("rock", "metal", "dance", "edm", "power", "bass", "remix", "energy")
    ),
    MoodDef(
        "Focus", Icons.Filled.CenterFocusStrong, Color(0xFF818CF8),
        listOf("instrumental", "classical", "piano", "study", "soundtrack", "ambient", "lofi", "lo-fi")
    ),
    MoodDef(
        "Relax", Icons.Filled.SelfImprovement, Color(0xFFA78BFA),
        listOf("relax", "calm", "meditat", "sleep", "ambient", "slow", "peace")
    ),
    MoodDef(
        "Night Drive", Icons.Filled.DirectionsCar, Color(0xFF6366F1),
        listOf("night", "drive", "midnight", "city", "road", "neon", "synthwave", "rat", "রাত")
    ),
    MoodDef(
        "Workout", Icons.Filled.FitnessCenter, Color(0xFFEF4444),
        listOf("workout", "gym", "power", "beast", "run", "fight", "bass", "phonk")
    ),
    MoodDef(
        "Rainy Day", Icons.Filled.Umbrella, Color(0xFF38BDF8),
        listOf("rain", "brishti", "বৃষ্টি", "monsoon", "cloud", "storm", "wet")
    )
)

/** Heuristic suggestion only — keyword/duration/year match, never emotion detection. */
private fun moodSuggestionScore(song: Song, mood: MoodDef): Int {
    val haystack = "${song.genre} ${song.title} ${song.album}".lowercase()
    var score = mood.keywords.count { haystack.contains(it) } * 10
    val minutes = song.durationMs / 60_000.0
    when (mood.name) {
        "Chill", "Relax", "Rainy Day" -> if (minutes in 3.5..7.0) score += 3
        "Energetic", "Workout", "Happy" -> if (minutes in 2.0..4.0) score += 3
        "Focus" -> if (minutes >= 4.0) score += 3
        "Romantic" -> {
            if (minutes in 3.5..7.0) score += 3
            if (song.year in 1970..2005) score += 2
        }
        "Sad" -> if (minutes >= 4.0) score += 2
        "Night Drive" -> if (minutes in 3.0..6.0) score += 2
    }
    return score
}

@Composable
fun MoodSyncScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val songs by viewModel.songs.collectAsState()
    val moodAssignments by viewModel.moodAssignments.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()

    var selected by remember { mutableStateOf(MOODS.first()) }
    var pickerSong by remember { mutableStateOf<Song?>(null) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    val manual = remember(songs, moodAssignments, selected) {
        songs.filter { moodAssignments[it.id] == selected.name }
            .sortedBy { it.title.lowercase() }
    }
    val suggested = remember(songs, moodAssignments, selected, favoriteIds, stats) {
        val ranked = songs.filter { moodAssignments[it.id] != selected.name }
            .map { song ->
                // Mood match first; favourites / play history break ties so
                // the list follows the user's taste, not just keywords.
                val taste = (if (song.id in favoriteIds) 4 else 0) +
                    minOf(stats[song.id]?.playCount ?: 0, 10)
                song to (moodSuggestionScore(song, selected) * 10 + taste)
            }
            .filter { it.second >= 100 }
            .sortedByDescending { it.second }
            .map { it.first }
        // No two versions of the same song, and nothing the user already
        // assigned to this mood appears again as a suggestion.
        com.likhon.totomusic.data.SuggestionLogic.diversePick(
            ranked = ranked,
            limit = 30,
            maxPerArtist = 5,
            maxPerAlbum = 3,
            excludeTitleKeys = manual.map {
                com.likhon.totomusic.data.SuggestionLogic.normalizedTitleKey(it.title)
            }.toSet()
        )
    }
    val combined = manual + suggested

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
                        tr("MoodSync"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        tr("You control the moods — Vexon does not detect your emotions. ") +
                            "Assign songs yourself; suggestions come from titles and genres.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!settings.moodSyncEnabled) {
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
                        tr("MoodSync is turned off"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("Turn it on to group your songs by mood and save them as playlists. ") +
                            "Your existing assignments are kept either way.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { viewModel.updateSettings { it.copy(moodSyncEnabled = true) } }) {
                        Text(tr("Enable MoodSync"))
                    }
                }
            }
        } else {
            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = false
                ) {
                    items(MOODS, key = { it.name }) { mood ->
                        val isSelected = mood.name == selected.name
                        val count = moodAssignments.values.count { it == mood.name }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            mood.color.copy(alpha = if (isSelected) 0.85f else 0.28f),
                                            mood.color.copy(alpha = if (isSelected) 0.55f else 0.10f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) mood.color else mood.color.copy(alpha = 0.35f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable {
                                    selected = mood
                                    savedMessage = null
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                mood.icon,
                                contentDescription = mood.name,
                                tint = if (isSelected) Color.White else mood.color,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                mood.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (count == 1) "1 song" else "$count songs",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Color.White.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(selected.color),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            selected.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            selected.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${manual.size} assigned by you  •  ${suggested.size} suggested",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (combined.isNotEmpty()) {
                                viewModel.playSource = "MoodSync ${selected.name}"
                                viewModel.play(combined, 0)
                            }
                        },
                        enabled = combined.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Play All"))
                    }
                    OutlinedButton(
                        onClick = {
                            if (combined.isNotEmpty()) {
                                viewModel.playSource = "MoodSync ${selected.name}"
                                viewModel.play(combined, 0, shuffle = true)
                            }
                        },
                        enabled = combined.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Shuffle"))
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.createPlaylistWithSongs(
                            "MoodSync • ${selected.name}",
                            combined
                        )
                        savedMessage =
                            "Saved ${combined.size} songs as playlist “MoodSync • ${selected.name}”."
                    },
                    enabled = combined.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PlaylistAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Save as playlist"))
                }
                savedMessage?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = selected.color,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (songs.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Mood,
                        title = tr("No songs yet"),
                        subtitle = tr("Add music to your library, then assign moods to your songs here.")
                    )
                }
            } else if (combined.isEmpty()) {
                item {
                    EmptyState(
                        icon = selected.icon,
                        title = "Nothing for ${selected.name} yet",
                        subtitle = tr("No songs are assigned to this mood and none matched the ") +
                            "suggestion keywords. Long-press any song in your library lists " +
                            "here once it appears, or pick another mood."
                    )
                }
            } else {
                if (manual.isNotEmpty()) {
                    item { MoodSectionLabel("Assigned by you", selected.color) }
                    itemsIndexed(manual, key = { _, song -> "m-${song.id}" }) { index, song ->
                        MoodSongRow(
                            song = song,
                            badge = "Your pick",
                            badgeColor = selected.color,
                            isManual = true,
                            viewModel = viewModel,
                            isCurrent = playerState.currentSongId == song.id,
                            isPlaying = playerState.isPlaying,
                            isFavorite = song.id in favoriteIds,
                            playCount = stats[song.id]?.playCount ?: 0,
                            onPlay = {
                                viewModel.playSource = "MoodSync ${selected.name}"
                                viewModel.play(combined, index)
                            },
                            onAssignToggle = { viewModel.setMood(song, null) },
                            onMore = { pickerSong = song }
                        )
                    }
                }
                if (suggested.isNotEmpty()) {
                    item { MoodSectionLabel("Suggested for ${selected.name}", selected.color) }
                    itemsIndexed(suggested, key = { _, song -> "s-${song.id}" }) { index, song ->
                        MoodSongRow(
                            song = song,
                            badge = "Suggested",
                            badgeColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            isManual = false,
                            viewModel = viewModel,
                            isCurrent = playerState.currentSongId == song.id,
                            isPlaying = playerState.isPlaying,
                            isFavorite = song.id in favoriteIds,
                            playCount = stats[song.id]?.playCount ?: 0,
                            onPlay = {
                                viewModel.playSource = "MoodSync ${selected.name}"
                                viewModel.play(combined, manual.size + index)
                            },
                            onAssignToggle = { viewModel.setMood(song, selected.name) },
                            onMore = { pickerSong = song }
                        )
                    }
                }
                item {
                    Text(
                        "Tap the bookmark to assign a suggested song to ${selected.name}, " +
                            "or long-press a song to choose any mood.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    pickerSong?.let { song ->
        AlertDialog(
            onDismissRequest = { pickerSong = null },
            title = {
                Column {
                    Text(tr("Assign mood"), fontWeight = FontWeight.Bold)
                    Text(
                        "${song.title} — ${song.artist}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            text = {
                Column {
                    MOODS.forEach { mood ->
                        val current = moodAssignments[song.id] == mood.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (current) mood.color.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.setMood(song, mood.name)
                                    pickerSong = null
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                mood.icon,
                                contentDescription = null,
                                tint = mood.color,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                mood.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (current) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Current mood",
                                    tint = mood.color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (moodAssignments[song.id] != null) {
                        TextButton(onClick = {
                            viewModel.setMood(song, null)
                            pickerSong = null
                        }) {
                            Text(tr("Remove mood assignment"))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pickerSong = null }) { Text(tr("Cancel")) }
            }
        )
    }
}

@Composable
private fun MoodSectionLabel(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MoodSongRow(
    song: Song,
    badge: String,
    badgeColor: Color,
    isManual: Boolean,
    viewModel: TotoViewModel,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playCount: Int,
    onPlay: () -> Unit,
    onAssignToggle: () -> Unit,
    onMore: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f)) {
                SongRow(
                    song = song,
                    settings = settings,
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    playCount = playCount,
                    onClick = onPlay,
                    onFavorite = { viewModel.toggleFavorite(song) },
                    onMore = onMore
                )
            }
            IconButton(onClick = onAssignToggle) {
                Icon(
                    imageVector = if (isManual) Icons.Filled.BookmarkRemove
                    else Icons.Filled.BookmarkAdd,
                    contentDescription = if (isManual) "Remove from this mood"
                    else "Assign to this mood",
                    tint = if (isManual) badgeColor
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(start = 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor
            )
        }
    }
}
