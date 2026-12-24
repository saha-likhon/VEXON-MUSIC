package com.likhon.totomusic.ui.components

import com.likhon.totomusic.ui.tr

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.likhon.totomusic.data.Settings
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.db.PlaylistEntity
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.theme.TotoFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import java.util.Locale
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Formatting helpers
// ---------------------------------------------------------------------------

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return String.format(Locale.US, "%.1f %s", value, units[unitIndex])
}

fun Song.specsText(): String {
    val parts = mutableListOf<String>()
    if (format.isNotBlank()) parts += format.uppercase(Locale.US)
    if (bitrateKbps > 0) parts += "$bitrateKbps kbps"
    if (sizeBytes > 0L) parts += formatBytes(sizeBytes)
    return parts.joinToString("  •  ")
}

fun shareSong(context: Context, song: Song) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/*"
        putExtra(Intent.EXTRA_STREAM, Uri.parse(song.uri))
        putExtra(Intent.EXTRA_TITLE, song.title)
        putExtra(Intent.EXTRA_SUBJECT, "${song.title} — ${song.artist}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share song"))
}

// ---------------------------------------------------------------------------
// Artwork
// ---------------------------------------------------------------------------

@Composable
fun ArtworkImage(
    uri: String?,
    size: Dp,
    corner: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(TotoColors.Violet, TotoColors.Pink)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(size * 0.45f)
        )
        if (!uri.isNullOrBlank()) {
            val px = (size.value * 3).toInt().coerceIn(96, 512)
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(uri).size(px).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Full-bleed artwork for cards/headers, with the same gradient placeholder. */
@Composable
fun ArtworkFill(
    uri: String?,
    corner: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(
                Brush.linearGradient(
                    listOf(TotoColors.Violet, TotoColors.Pink)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(48.dp)
        )
        if (!uri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(uri).size(512).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Small building blocks
// ---------------------------------------------------------------------------

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = tr(title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(tr(actionLabel)) }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            TotoColors.Violet.copy(alpha = 0.25f),
                            TotoColors.Pink.copy(alpha = 0.25f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr(title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun HdBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.horizontalGradient(listOf(TotoColors.Violet, TotoColors.Pink)))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = tr("HD"),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Three bouncing bars shown on the currently playing row. */
@Composable
fun EqualizerBars(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    val phases = listOf(0, 180, 360)
    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        phases.forEachIndexed { index, delay ->
            val fraction by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480, delayMillis = delay, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "eqBar$index"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((18f * fraction).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/** Dotted divider line, Nothing-OS style. */
@Composable
fun DotDivider(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
        val r = 2.2f; val gap = 14f
        var x = r
        while (x < size.width) {
            drawCircle(color = color.copy(alpha = 0.55f), radius = r, center = androidx.compose.ui.geometry.Offset(x, size.height / 2))
            x += gap
        }
    }
}

/** Glyph-style dot visualizer: animated dot columns while playing. */
@Composable
fun GlyphVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    columns: Int = 12,
    rows: Int = 5,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "glyph")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "glyphPhase"
    )
    Canvas(modifier = modifier) {
        val cellW = size.width / columns
        val cellH = size.height / rows
        val r = minOf(cellW, cellH) * 0.28f
        for (c in 0 until columns) {
            val level = if (isPlaying) {
                val wave = kotlin.math.sin(phase + c * 0.9f) * 0.5f + 0.5f
                val wave2 = kotlin.math.sin(phase * 1.7f + c * 1.7f) * 0.5f + 0.5f
                ((wave * 0.65f + wave2 * 0.35f) * rows).toInt().coerceIn(1, rows)
            } else 1
            for (row in 0 until rows) {
                val lit = row < level
                drawCircle(
                    color = if (lit) color else color.copy(alpha = 0.16f),
                    radius = r,
                    center = androidx.compose.ui.geometry.Offset(
                        cellW * c + cellW / 2,
                        size.height - (cellH * row + cellH / 2)
                    )
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Song row + list
// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    settings: Settings,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playCount: Int,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onMore: (() -> Unit)? = null,
    index: Int = -1,
    modifier: Modifier = Modifier
) {
    val titleColor = if (isCurrent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    Color.Transparent
                }
            )
            .then(
                if (isCurrent) {
                    Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = { onClick() }, onLongClick = { onMore?.invoke() })
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index >= 0) {
            Text(
                text = String.format(Locale.US, "%02d", index + 1),
                fontFamily = TotoFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.width(30.dp)
            )
        }
        ArtworkImage(uri = song.artworkUri, size = 52.dp, corner = 14.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (settings.showHdBadge && song.isLossless) {
                    Spacer(Modifier.width(6.dp))
                    HdBadge()
                }
            }
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildList {
                if (settings.showAudioSpecs) {
                    val specs = song.specsText()
                    if (specs.isNotEmpty()) add(specs)
                }
                if (settings.showPlayCount && playCount > 0) {
                    add(if (playCount == 1) "1 play" else "$playCount plays")
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString("  •  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (isCurrent) {
            // Always visible now-playing indicator (playing or paused).
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    GlyphVisualizer(
                        isPlaying = true, columns = 4, rows = 4,
                        color = Color.White,
                        modifier = Modifier.size(width = 24.dp, height = 18.dp)
                    )
                } else {
                    Icon(
                        Icons.Filled.Pause,
                        contentDescription = "Now playing, paused",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        if (settings.showDuration) {
            Text(
                text = formatDuration(song.durationMs),
                fontFamily = TotoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove from favourites" else "Add to favourites",
                tint = if (isFavorite) {
                    TotoColors.Pink
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        if (onMore != null) {
            IconButton(onClick = onMore) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Song options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Floating "jump to the currently playing song" button for long lists.
 * Shown only when the current song is somewhere in the list.
 */
@Composable
fun NowPlayingJumpButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50)
    ) {
        Icon(
            Icons.Filled.MyLocation,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(tr("Now playing"))
    }
}

/**
 * A ready-made song list wired to the view model: tap to play the whole list
 * from that song, heart to favourite, overflow for options/add-to-playlist.
 * With [radioQueue] (search), tapping a song plays it followed by a radio
 * queue from the whole library instead of only the listed results.
 */
@Composable
fun SongList(
    songs: List<Song>,
    viewModel: TotoViewModel,
    modifier: Modifier = Modifier,
    radioQueue: Boolean = false,
    header: @Composable () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    var optionsSong by remember { mutableStateOf<Song?>(null) }
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentIndex = songs.indexOfFirst { it.id == playerState.currentSongId }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(key = "header") { header() }
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            SongRow(
                song = song,
                settings = settings,
                isCurrent = playerState.currentSongId == song.id,
                isPlaying = playerState.isPlaying,
                isFavorite = song.id in favoriteIds,
                playCount = stats[song.id]?.playCount ?: 0,
                onClick = {
                    if (playerState.currentSongId == song.id) {
                        viewModel.togglePlayPause()
                    } else if (radioQueue) {
                        viewModel.playRadio(song)
                    } else {
                        viewModel.play(songs, index)
                    }
                },
                onFavorite = { viewModel.toggleFavorite(song) },
                onMore = { optionsSong = song },
                index = index
            )
        }
    }
    if (currentIndex >= 0) {
        NowPlayingJumpButton(
            onClick = {
                scope.launch {
                    // +1 for the header item.
                    listState.animateScrollToItem(currentIndex + 1)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
        )
    }
    }

    optionsSong?.let { song ->
        SongOptionsDialog(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { optionsSong = null },
            onToggleFavorite = { viewModel.toggleFavorite(song) },
            onAddToPlaylist = { addToPlaylistSong = song },
            onPlayNext = { viewModel.playNext(song) },
            onAddToQueue = { viewModel.addToQueue(song) },
            profileName = settings.profileName
        )
    }

    addToPlaylistSong?.let { song ->
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { addToPlaylistSong = null },
            onSelect = { playlist ->
                viewModel.addToPlaylist(playlist.id, song)
                addToPlaylistSong = null
            },
            onCreate = { name ->
                viewModel.createPlaylistAndAdd(name, song)
                addToPlaylistSong = null
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    title: String = "New playlist",
    confirmLabel: String = "Create",
    initialName: String = ""
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Playlist name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onCreate(name.trim())
                },
                enabled = name.isNotBlank()
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel")) }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistEntity>,
    onDismiss: () -> Unit,
    onSelect: (PlaylistEntity) -> Unit,
    onCreate: (String) -> Unit
) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        CreatePlaylistDialog(
            onDismiss = onDismiss,
            onCreate = onCreate
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Add to playlist")) },
        text = {
            Column {
                if (playlists.isEmpty()) {
                    Text(
                        text = tr("No playlists yet. Create your first one."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                }
                playlists.forEach { playlist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(playlist) }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlaylistAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { creating = true }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = tr("New playlist"),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel")) }
        }
    )
}

@Composable
fun SongOptionsDialog(
    song: Song,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    profileName: String = ""
) {
    val context = LocalContext.current
    var showDetails by remember { mutableStateOf(false) }

    if (showDetails) {
        SongDetailsDialog(song = song, onDismiss = onDismiss)
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = song.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column {
                if (onPlayNext != null) {
                    OptionRow(icon = Icons.Filled.SkipNext, label = "Play next") {
                        onPlayNext(); onDismiss()
                    }
                }
                if (onAddToQueue != null) {
                    OptionRow(icon = Icons.Filled.QueueMusic, label = "Add to queue") {
                        onAddToQueue(); onDismiss()
                    }
                }
                OptionRow(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = if (isFavorite) "Remove from favourites" else "Add to favourites"
                ) {
                    onToggleFavorite()
                    onDismiss()
                }
                OptionRow(
                    icon = Icons.Filled.PlaylistAdd,
                    label = "Add to playlist"
                ) {
                    onAddToPlaylist()
                    onDismiss()
                }

                OptionRow(
                    icon = Icons.Filled.Share,
                    label = "Share song file"
                ) {
                    shareSong(context, song)
                    onDismiss()
                }
                OptionRow(
                    icon = Icons.Filled.Info,
                    label = "Details"
                ) {
                    showDetails = true
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Close")) }
        }
    )
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun SongDetailsDialog(
    song: Song,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Song details")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine("Title", song.title)
                DetailLine("Artist", song.artist)
                DetailLine("Album", song.album)
                DetailLine("Duration", formatDuration(song.durationMs))
                if (song.format.isNotBlank()) {
                    DetailLine("Format", song.format.uppercase(Locale.US))
                }
                if (song.bitrateKbps > 0) {
                    DetailLine("Bitrate", "${song.bitrateKbps} kbps")
                }
                if (song.sizeBytes > 0L) {
                    DetailLine("Size", formatBytes(song.sizeBytes))
                }
                if (song.folder.isNotBlank()) {
                    DetailLine("Folder", song.folder)
                }
                if (song.path.isNotBlank()) {
                    DetailLine("Path", song.path)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Done")) }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** Play-all / shuffle action row reused by detail screens. */
@Composable
fun PlayShuffleButtons(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(onClick = onPlayAll, modifier = Modifier.weight(1f)) {
            Text(tr("Play all"))
        }
        Card(
            onClick = onShuffle,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("Shuffle"),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
