package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.likhon.totomusic.data.EqPreset
import com.likhon.totomusic.data.NowPlayingStyle
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.AbLoopSheet
import com.likhon.totomusic.ui.components.AddToPlaylistDialog
import com.likhon.totomusic.ui.components.BookmarksSheet
import com.likhon.totomusic.ui.components.DragHandleIcon
import com.likhon.totomusic.ui.components.VolumePanel
import com.likhon.totomusic.ui.components.dragReorderRow
import com.likhon.totomusic.ui.components.rememberDragReorderState
import com.likhon.totomusic.ui.components.DotDivider
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.components.HdBadge
import com.likhon.totomusic.ui.components.SongDetailsDialog
import com.likhon.totomusic.ui.components.SongRow
import com.likhon.totomusic.ui.components.formatDuration
import com.likhon.totomusic.ui.components.rememberArtPalette
import com.likhon.totomusic.ui.components.shareSong
import com.likhon.totomusic.ui.components.specsText
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Now Playing v2: dynamic artwork theme (palette-driven ambient glow and
 * gradient background), floating artwork, playing-from header, bottom
 * actions (Lyrics / Queue / Visualizer / EQ) and an inline karaoke
 * lyrics view with offset, font-size, edit and import. All previous
 * controls (seek, shuffle/repeat, speed, sleep, queue swipe-remove and
 * reorder, double-tap seek, swipe artwork) are kept.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    viewModel: TotoViewModel,
    onBack: () -> Unit,
    onOpenVisualizer: () -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    onOpenArtist: (String) -> Unit = {}
) {
    val playerState by viewModel.playerState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val lyricsOverrides by viewModel.lyricsOverrides.collectAsState()
    val allBookmarks by viewModel.bookmarks.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentSong = remember(playerState.currentSongId, allSongs, songs) {
        allSongs.firstOrNull { it.id == playerState.currentSongId }
            ?: songs.firstOrNull { it.id == playerState.currentSongId }
    }
    val artworkUri = playerState.artworkUri ?: currentSong?.artworkUri
    val palette = rememberArtPalette(artworkUri, enabled = settings.dynamicArtTheme && !settings.batterySaver)
    val dynamic = settings.dynamicArtTheme
    // Contrast-safe foregrounds: white family on the dark palette gradient.
    val fg = if (dynamic) TotoColors.SoftWhite else MaterialTheme.colorScheme.onSurface
    val fgMuted = if (dynamic) {
        Color.White.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val accent = if (dynamic) palette.vibrant else MaterialTheme.colorScheme.primary

    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showEq by remember { mutableStateOf(false) }
    var showEditLyrics by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var showAbLoop by remember { mutableStateOf(false) }
    var lyricsText by remember { mutableStateOf<String?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var artworkDrag by remember { mutableFloatStateOf(0f) }
    var dismissDrag by remember { mutableFloatStateOf(0f) }

    // Lyrics: user override wins, then sidecar .lrc, then embedded tag
    // (all resolved inside viewModel.lyricsFor). Reloads when the song or
    // its saved override changes.
    val overrideForSong = currentSong?.let { lyricsOverrides[it.id] }
    LaunchedEffect(showLyrics, currentSong?.id, overrideForSong) {
        val song = currentSong
        if (showLyrics && song != null) {
            lyricsLoading = true
            lyricsText = runCatching { viewModel.lyricsFor(song) }.getOrNull()
            lyricsLoading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Background: palette gradient (dynamic) or blurred artwork wash.
        if (dynamic) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.dominant.darken(0.42f),
                                palette.vibrant.darken(0.30f),
                                TotoColors.NearBlack
                            )
                        )
                    )
            )
        } else {
            if (!artworkUri.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(artworkUri).size(256).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(48.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                TotoColors.Violet.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
        }

        if (currentSong == null && playerState.currentSongId == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Close player",
                        tint = fg
                    )
                }
                EmptyState(
                    icon = Icons.Filled.MusicNote,
                    title = tr("Nothing playing"),
                    subtitle = tr("Pick a song and Vexon will spin it for you.")
                )
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: playing-from (playSource when set, else album).
            Row(
                modifier = Modifier.fillMaxWidth().draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta -> dismissDrag += delta },
                    onDragStopped = {
                        if (dismissDrag > 120f) onBack()
                        dismissDrag = 0f
                    }
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Close player",
                        tint = fg
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (viewModel.playSource.isNotBlank()) {
                            "PLAYING FROM"
                        } else {
                            "NOW PLAYING"
                        },
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        letterSpacing = 2.sp,
                        color = fgMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = viewModel.playSource.ifBlank {
                            playerState.album.ifBlank { currentSong?.album.orEmpty() }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "Queue", tint = fg)
                }
            }

            Spacer(Modifier.height(20.dp))

            // Floating artwork over an ambient palette glow, with
            // swipe-to-skip and double-tap seek zones.
            val floatTransition = rememberInfiniteTransition(label = "artworkFloat")
            val floatPhase by floatTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "floatPhase"
            )
            val floatOffset = if ((settings.reducedMotion || settings.batterySaver)) 0f else (floatPhase - 0.5f) * 14f
            val floatScale = if ((settings.reducedMotion || settings.batterySaver)) 1f else 1f + floatPhase * 0.015f
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
            ) {
                // Ambient glow behind the artwork.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                        }
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    palette.vibrant.copy(alpha = if (dynamic) 0.55f else 0.35f),
                                    palette.muted.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .offset(y = floatOffset.dp)
                        .graphicsLayer {
                            scaleX = floatScale
                            scaleY = floatScale
                        }
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta -> artworkDrag += delta },
                            onDragStopped = {
                                when {
                                    artworkDrag < -110f -> viewModel.next()
                                    artworkDrag > 110f -> viewModel.previous()
                                }
                                artworkDrag = 0f
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (settings.pookieMode) {
                        com.likhon.totomusic.ui.PookieArtwork(
                            title = playerState.title.ifBlank { currentSong?.title.orEmpty() },
                            artist = playerState.artist.ifBlank { currentSong?.artist.orEmpty() },
                            isPlaying = playerState.isPlaying,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (settings.spiderMode) {
                        com.likhon.totomusic.ui.SpiderArtwork(
                            title = playerState.title.ifBlank { currentSong?.title.orEmpty() },
                            artist = playerState.artist.ifBlank { currentSong?.artist.orEmpty() },
                            isPlaying = playerState.isPlaying,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (settings.cassetteMode) {
                        com.likhon.totomusic.ui.CassetteArtwork(
                            title = playerState.title.ifBlank { currentSong?.title.orEmpty() },
                            artist = playerState.artist.ifBlank { currentSong?.artist.orEmpty() },
                            isPlaying = playerState.isPlaying,
                            modifier = Modifier.fillMaxWidth(),
                            progress = if (playerState.durationMs > 0L) {
                                playerState.positionMs.toFloat() /
                                    playerState.durationMs.toFloat()
                            } else 0f,
                            positionLabel = formatDuration(playerState.positionMs) +
                                " / " + formatDuration(playerState.durationMs)
                        )
                    } else when (settings.nowPlayingStyle) {
                        NowPlayingStyle.CIRCLE -> VinylArtwork(
                            artworkUri = artworkUri,
                            isPlaying = playerState.isPlaying,
                            reducedMotion = (settings.reducedMotion || settings.batterySaver),
                            ringColors = listOf(palette.vibrant, palette.muted),
                            modifier = Modifier.fillMaxSize()
                        )
                        NowPlayingStyle.VINYL_RING -> VinylRingArtwork(
                            artworkUri = artworkUri,
                            isPlaying = playerState.isPlaying,
                            reducedMotion = (settings.reducedMotion || settings.batterySaver),
                            ringColor = accent,
                            progress = if (playerState.durationMs > 0L) {
                                playerState.positionMs.toFloat() /
                                    playerState.durationMs.toFloat()
                            } else 0f,
                            modifier = Modifier.fillMaxSize()
                        )
                        NowPlayingStyle.BOXY -> BoxyArtwork(
                            artworkUri = artworkUri,
                            gradientColors = listOf(palette.vibrant, palette.muted),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                // Keyed on the step: pointerInput(Unit) kept
                                // the first composition's step forever, so
                                // changing 5/10/15 s in Settings never
                                // reached double-tap seek.
                                .pointerInput(settings.seekStepSeconds) {
                                    detectTapGestures(
                                        onDoubleTap = { viewModel.seekBy(-settings.seekStepSeconds * 1000L) }
                                    )
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(settings.seekStepSeconds) {
                                    detectTapGestures(
                                        onDoubleTap = { viewModel.seekBy(settings.seekStepSeconds * 1000L) }
                                    )
                                }
                        )
                    }
                }
            }
            Text(
                text = tr("Swipe artwork for next / previous • double-tap sides seek ±${settings.seekStepSeconds}s • swipe up for queue"),
                style = MaterialTheme.typography.bodySmall,
                color = fgMuted,
                modifier = Modifier.padding(top = 10.dp)
            )

            Spacer(Modifier.height(14.dp))
            GlyphVisualizer(
                isPlaying = playerState.isPlaying,
                columns = 24,
                rows = 5,
                color = accent,
                modifier = Modifier.fillMaxWidth().height(36.dp)
            )
            Spacer(Modifier.height(10.dp))
            DotDivider(color = accent)
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = playerState.title.ifBlank { currentSong?.title.orEmpty() },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (settings.showHdBadge && currentSong?.isLossless == true) {
                            Spacer(Modifier.width(8.dp))
                            HdBadge()
                        }
                    }
                    val artistName = playerState.artist.ifBlank { currentSong?.artist.orEmpty() }
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (artistName.isNotBlank()) accent else fgMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = artistName.isNotBlank()) {
                                onOpenArtist(artistName)
                            }
                            .padding(vertical = 2.dp)
                    )
                    val genreYear = listOfNotNull(
                        currentSong?.genre?.takeIf { it.isNotBlank() },
                        currentSong?.year?.takeIf { it > 0 }?.toString()
                    ).joinToString("  •  ")
                    if (genreYear.isNotEmpty()) {
                        Text(
                            text = genreYear,
                            style = MaterialTheme.typography.bodySmall,
                            color = fgMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (currentSong != null) {
                    val isFavorite = currentSong.id in favoriteIds
                    IconButton(onClick = { viewModel.toggleFavorite(currentSong) }) {
                        Icon(
                            imageVector = if (isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Filled.FavoriteBorder
                            },
                            contentDescription = "Favourite",
                            tint = if (isFavorite) TotoColors.Pink else fgMuted,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            if (settings.nowPlayingSpecs && currentSong != null) {
                val specs = currentSong.specsText()
                if (specs.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (dynamic) {
                                    Color.White.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = specs,
                            fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = fgMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            SeekBar(
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                accent = accent,
                muted = fgMuted,
                onSeek = { viewModel.seekTo(it) }
            )

            if (playerState.abLoopEnabled) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.22f))
                        .clickable { showAbLoop = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "A–B loop  " +
                            formatDuration(playerState.abLoopStartMs) + " – " +
                            formatDuration(playerState.abLoopEndMs),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Transport controls.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { viewModel.setShuffle(!playerState.shuffle) }) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playerState.shuffle) accent else fgMuted
                    )
                }
                IconButton(onClick = { viewModel.previous() }) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = fg,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(palette.vibrant, palette.muted)
                            )
                        )
                        .clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playerState.playWhenReady) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = if (playerState.playWhenReady) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                IconButton(onClick = { viewModel.next() }) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = fg,
                        modifier = Modifier.size(40.dp)
                    )
                }
                IconButton(onClick = { viewModel.cycleRepeat() }) {
                    Icon(
                        imageVector = if (playerState.repeatMode == 1) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (playerState.repeatMode != 0) accent else fgMuted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Volume panel + seek-step buttons (one-handed friendly).
            VolumePanel(fg = fg, fgMuted = fgMuted, accent = accent)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    viewModel.seekBy(-settings.seekStepSeconds * 1000L)
                }) {
                    Text("−${settings.seekStepSeconds}s", color = fgMuted)
                }
                Text(
                    tr("Swipe up for queue"),
                    style = MaterialTheme.typography.bodySmall,
                    color = fgMuted
                )
                TextButton(onClick = {
                    viewModel.seekBy(settings.seekStepSeconds * 1000L)
                }) {
                    Text("+${settings.seekStepSeconds}s", color = fgMuted)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Speed chips.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                    FilterChip(
                        selected = playerState.speed == speed,
                        onClick = { viewModel.setSpeed(speed) },
                        label = {
                            Text(
                                if (speed == 1f) "1×"
                                else "${speed.toString().trimEnd('0').trimEnd('.')}×",
                                fontFamily = OutfitFontFamily
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Swipe-up handle: drag up anywhere on this bar to open the queue.
            var queueDrag by remember { mutableFloatStateOf(0f) }
            var queueOpenedThisDrag by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { queueDrag = 0f; queueOpenedThisDrag = false },
                            onDragEnd = { queueDrag = 0f; queueOpenedThisDrag = false },
                            onDragCancel = { queueDrag = 0f; queueOpenedThisDrag = false },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                queueDrag += dragAmount
                                // Latch: one opening per drag, however far
                                // the finger keeps travelling.
                                if (queueDrag < -70f && !queueOpenedThisDrag) {
                                    queueOpenedThisDrag = true
                                    showQueue = true
                                }
                            }
                        )
                    }
                    .clickable { showQueue = true },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(fgMuted.copy(alpha = 0.55f))
                )
            }

            // Bottom actions: Lyrics / Queue / Visualizer / EQ.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionButton(
                    icon = Icons.Filled.Lyrics,
                    label = "Lyrics",
                    active = showLyrics,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showLyrics = !showLyrics }
                ActionButton(
                    icon = Icons.Filled.QueueMusic,
                    label = "Queue",
                    active = false,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showQueue = true }
                ActionButton(
                    icon = Icons.Filled.GraphicEq,
                    label = "Visualizer",
                    active = false,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { onOpenVisualizer() }
                ActionButton(
                    icon = Icons.Filled.Tune,
                    label = "EQ",
                    active = settings.eqPreset != EqPreset.NORMAL,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showEq = true }

            }
            // Secondary actions kept from v1.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionButton(
                    icon = Icons.Filled.Timer,
                    label = sleepLabel(playerState.sleepTimerEndsAt),
                    active = playerState.sleepTimerEndsAt != null,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showSleepMenu = true }
                ActionButton(
                    icon = Icons.Filled.PlaylistAdd,
                    label = "Add",
                    active = false,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showAddToPlaylist = true }
                ActionButton(
                    icon = Icons.Filled.Info,
                    label = "Details",
                    active = false,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showDetails = true }
            }
            // Bookmarks / A–B loop / Artist (v3.0.4 features).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val songBookmarks = allBookmarks.count { it.songId == currentSong?.id }
                ActionButton(
                    icon = Icons.Filled.Bookmark,
                    label = if (songBookmarks > 0) "Bookmarks ($songBookmarks)" else "Bookmarks",
                    active = songBookmarks > 0,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showBookmarks = true }
                ActionButton(
                    icon = Icons.Filled.RepeatOn,
                    label = "A–B loop",
                    active = playerState.abLoopEnabled,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) { showAbLoop = true }
                ActionButton(
                    icon = Icons.Filled.Person,
                    label = "Artist",
                    active = false,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                ) {
                    val name = playerState.artist.ifBlank { currentSong?.artist.orEmpty() }
                    if (name.isNotBlank()) onOpenArtist(name)
                }
            }

            if (showLyrics) {
                Spacer(Modifier.height(16.dp))
                LyricsPanel(
                    lyricsText = lyricsText,
                    loading = lyricsLoading,
                    positionMs = playerState.positionMs,
                    offsetMs = settings.lyricsOffsetMs,
                    fontSizeSp = settings.lyricsFontSize,
                    reducedMotion = (settings.reducedMotion || settings.batterySaver),
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent,
                    container = if (dynamic) {
                        Color.Black.copy(alpha = 0.38f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    },
                    onOffsetChange = { delta ->
                        viewModel.updateSettings {
                            it.copy(
                                lyricsOffsetMs = (it.lyricsOffsetMs + delta)
                                    .coerceIn(-10_000L, 10_000L)
                            )
                        }
                    },
                    onFontSizeChange = { delta ->
                        viewModel.updateSettings {
                            it.copy(
                                lyricsFontSize = (it.lyricsFontSize + delta)
                                    .coerceIn(12, 32)
                            )
                        }
                    },
                    onEdit = { showEditLyrics = true },
                    onOpenFull = onOpenLyrics
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showQueue) {
        val queueSongs = remember(playerState.queueIds, allSongs) {
            val byId = allSongs.associateBy { it.id }
            playerState.queueIds.mapNotNull { byId[it] }
        }
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Up next • ${queueSongs.size} songs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                if (queueSongs.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.QueueMusic,
                        title = tr("Queue is empty"),
                        subtitle = tr("Songs you play will line up here.")
                    )
                } else {
                    Text(
                        tr("Long-press the handle and drag to reorder"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    val queueDragState = rememberDragReorderState(
                        onMove = { from, to -> viewModel.moveQueueItem(from, to) }
                    )
                    // Key = song id + occurrence among duplicates, NOT
                    // the index: an index key recreates the row (and its
                    // drag gesture) whenever it moves, while a bare song
                    // id crashes on duplicate queue entries.
                    val queueKeys = remember(queueSongs) {
                        val seen = HashMap<Long, Int>()
                        queueSongs.map { song ->
                            val occurrence = seen.getOrDefault(song.id, 0)
                            seen[song.id] = occurrence + 1
                            "${song.id}#$occurrence"
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 520.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        itemsIndexed(
                            queueSongs,
                            key = { index, _ -> queueKeys[index] }
                        ) { index, song ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value != SwipeToDismissBoxValue.Settled) {
                                        viewModel.removeFromQueue(index)
                                        true
                                    } else false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier.fillMaxSize()
                                            .background(MaterialTheme.colorScheme.errorContainer)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove")
                                    }
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.surface,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .dragReorderRow(queueDragState, index)
                                ) {
                                    DragHandleIcon(
                                        state = queueDragState,
                                        index = index,
                                        itemCount = queueSongs.size
                                    )
                                    SongRow(
                                        song = song,
                                        settings = settings,
                                        isCurrent = index == playerState.queueIndex,
                                        isPlaying = playerState.isPlaying,
                                        isFavorite = song.id in favoriteIds,
                                        playCount = 0,
                                        onClick = { viewModel.jumpToQueueIndex(index) },
                                        onFavorite = { viewModel.toggleFavorite(song) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.removeFromQueue(index) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove from queue",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarks && currentSong != null) {
        BookmarksSheet(
            song = currentSong,
            bookmarks = allBookmarks.filter { it.songId == currentSong.id },
            currentPositionMs = playerState.positionMs,
            onDismiss = { showBookmarks = false },
            onAdd = { positionMs, note ->
                viewModel.addBookmark(currentSong, positionMs, note)
            },
            onJump = { bookmark -> viewModel.jumpToBookmark(currentSong, bookmark) },
            onDelete = { bookmark -> viewModel.deleteBookmark(bookmark) }
        )
    }

    if (showAbLoop) {
        AbLoopSheet(
            positionMs = playerState.positionMs,
            durationMs = playerState.durationMs,
            loopStartMs = playerState.abLoopStartMs,
            loopEndMs = playerState.abLoopEndMs,
            loopEnabled = playerState.abLoopEnabled,
            onDismiss = { showAbLoop = false },
            onSetLoop = { startMs, endMs, enabled ->
                viewModel.setAbLoop(startMs, endMs, enabled)
            },
            onSetEnabled = { viewModel.setAbLoopEnabled(it) },
            onClear = { viewModel.clearAbLoop() },
            onSeek = { viewModel.seekTo(it) }
        )
    }

    if (showSleepMenu) {
        SleepTimerSheet(
            currentEndsAt = playerState.sleepTimerEndsAt,
            onDismiss = { showSleepMenu = false },
            onSelect = { minutes ->
                viewModel.setSleepTimer(minutes)
                showSleepMenu = false
            }
        )
    }

    if (showEq) {
        EqSheet(
            current = settings.eqPreset,
            onDismiss = { showEq = false },
            onSelect = { preset ->
                viewModel.updateSettings { it.copy(eqPreset = preset) }
            }
        )
    }

    if (showEditLyrics && currentSong != null) {
        EditLyricsDialog(
            song = currentSong,
            initialText = lyricsText.orEmpty(),
            onDismiss = { showEditLyrics = false },
            onSave = { text ->
                viewModel.saveLyrics(currentSong, text)
                lyricsText = text.ifBlank { null }
                showEditLyrics = false
            },
            onImportText = { uri ->
                scope.launch {
                    val imported = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                input.readBytes().toString(Charsets.UTF_8)
                            }
                        }.getOrNull()
                    }
                    if (!imported.isNullOrBlank()) {
                        viewModel.saveLyrics(currentSong, imported)
                        lyricsText = imported
                        showEditLyrics = false
                    }
                }
            }
        )
    }

    if (showAddToPlaylist && currentSong != null) {
        AddToPlaylistDialog(
            playlists = playlists,
            onDismiss = { showAddToPlaylist = false },
            onSelect = { playlist ->
                viewModel.addToPlaylist(playlist.id, currentSong)
                showAddToPlaylist = false
            },
            onCreate = { name ->
                viewModel.createPlaylistAndAdd(name, currentSong)
                showAddToPlaylist = false
            }
        )
    }

    if (showDetails && currentSong != null) {
        SongDetailsDialog(
            song = currentSong,
            onDismiss = { showDetails = false }
        )
    }
}

private fun Color.darken(factor: Float): Color = Color(
    red = red * factor,
    green = green * factor,
    blue = blue * factor,
    alpha = alpha
)

// ---------------------------------------------------------------------------
// Lyrics panel: karaoke highlight, auto-scroll, offset + font controls.
// ---------------------------------------------------------------------------

@Composable
private fun LyricsPanel(
    lyricsText: String?,
    loading: Boolean,
    positionMs: Long,
    offsetMs: Long,
    fontSizeSp: Int,
    reducedMotion: Boolean,
    fg: Color,
    fgMuted: Color,
    accent: Color,
    container: Color,
    onOffsetChange: (Long) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onEdit: () -> Unit,
    onOpenFull: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("Lyrics"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit or import lyrics",
                        tint = fgMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onOpenFull, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.OpenInNew,
                        contentDescription = "Open full lyrics",
                        tint = fgMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Offset + font-size controls (persisted in settings).
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onOffsetChange(-500L) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Lyrics earlier", tint = fgMuted)
                    }
                    Text(
                        text = String.format(Locale.US, "%+.1fs", offsetMs / 1000f),
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                    IconButton(
                        onClick = { onOffsetChange(500L) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Lyrics later", tint = fgMuted)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { onFontSizeChange(-1) }) {
                        Text(tr("A−"), color = fgMuted)
                    }
                    Text(
                        text = "$fontSizeSp",
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                    TextButton(onClick = { onFontSizeChange(1) }) {
                        Text(tr("A+"), color = fgMuted)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator(color = accent) }

                lyricsText.isNullOrBlank() -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tr("No lyrics found for this song."),
                        color = fgMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onEdit) { Text(tr("Add lyrics")) }
                }

                else -> KaraokeLyrics(
                    lyrics = lyricsText,
                    positionMs = positionMs + offsetMs,
                    fontSizeSp = fontSizeSp,
                    reducedMotion = reducedMotion,
                    fg = fg,
                    fgMuted = fgMuted,
                    accent = accent
                )
            }
        }
    }
}

private data class LyricLine(val timeMs: Long?, val text: String)

private fun parseLyrics(lyrics: String): List<LyricLine> {
    val stamp = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    return lyrics.lines().mapNotNull { raw ->
        val line = raw.trim()
        val matches = stamp.findAll(line).toList()
        val text = line.replace(stamp, "").trim()
        when {
            matches.isEmpty() -> LyricLine(null, raw)
            text.isEmpty() -> null // metadata / empty timed line
            else -> {
                val m = matches.first()
                val fraction = m.groupValues[3]
                val fractionMs = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.toLong()
                }
                LyricLine(
                    m.groupValues[1].toLong() * 60_000L +
                        m.groupValues[2].toLong() * 1_000L + fractionMs,
                    text
                )
            }
        }
    }
}

/** Karaoke lyrics: active line highlighted and auto-scrolled into view. */
@Composable
private fun KaraokeLyrics(
    lyrics: String,
    positionMs: Long,
    fontSizeSp: Int,
    reducedMotion: Boolean,
    fg: Color,
    fgMuted: Color,
    accent: Color
) {
    val lines = remember(lyrics) { parseLyrics(lyrics) }
    val hasTimestamps = lines.any { it.timeMs != null }
    val listState = rememberLazyListState()
    val activeIndex = if (hasTimestamps) {
        lines.indexOfLast { (it.timeMs ?: Long.MAX_VALUE) <= positionMs }
    } else {
        -1
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            if (reducedMotion) listState.scrollToItem(target)
            else listState.animateScrollToItem(target)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 340.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(lines) { index, line ->
            if (line.text.isBlank()) {
                Spacer(Modifier.height(10.dp))
            } else {
                val active = index == activeIndex
                Text(
                    text = line.text,
                    fontSize = if (active) (fontSizeSp + 3).sp else fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.45f).sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        active -> accent
                        hasTimestamps && index < activeIndex -> fgMuted.copy(alpha = 0.55f)
                        else -> fg
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/** Paste-to-save lyrics editor with .lrc/.txt import via the system picker. */
@Composable
private fun EditLyricsDialog(
    song: Song,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onImportText: (Uri) -> Unit
) {
    var draft by remember(song.id) { mutableStateOf(initialText) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportText(uri) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(tr("Lyrics"), fontWeight = FontWeight.Bold)
                Text(
                    text = "${song.title} — ${song.artist}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column {
                Text(
                    text = tr("Paste plain or synced [mm:ss] lyrics, or import a ") +
                        ".lrc / .txt file. Saved lyrics stay in Vexon — your " +
                        "audio file is never changed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(tr("[00:12] First line…")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                )
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        importLauncher.launch(
                            arrayOf("text/*", "application/octet-stream", "*/*")
                        )
                    }
                ) {
                    Text(tr("Import .lrc / .txt file"))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft.trim()) }) { Text(tr("Save")) }
        },
        dismissButton = {
            Row {
                if (initialText.isNotBlank()) {
                    TextButton(onClick = { onSave("") }) { Text(tr("Remove saved")) }
                }
                TextButton(onClick = onDismiss) { Text(tr("Cancel")) }
            }
        }
    )
}

// ---------------------------------------------------------------------------
// EQ preset sheet (fine band control lives in Settings).
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EqSheet(
    current: EqPreset,
    onDismiss: () -> Unit,
    onSelect: (EqPreset) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = tr("Equalizer"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr("Pick a preset here — fine-tune the five bands in Settings."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqPreset.entries.take(4).forEach { preset ->
                    FilterChip(
                        selected = current == preset,
                        onClick = { onSelect(preset) },
                        label = { Text(preset.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqPreset.entries.drop(4).forEach { preset ->
                    FilterChip(
                        selected = current == preset,
                        onClick = { onSelect(preset) },
                        label = { Text(preset.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sleep timer, action button, seek bar, artwork (kept from v1, restyled).
// ---------------------------------------------------------------------------

private fun sleepLabel(endsAt: Long?): String {
    if (endsAt == null) return "Sleep"
    val remainingMinutes = ((endsAt - System.currentTimeMillis()) / 60_000L)
        .coerceAtLeast(0L)
    return if (remainingMinutes > 0L) "${remainingMinutes}m" else "Sleep"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerSheet(
    currentEndsAt: Long?,
    onDismiss: () -> Unit,
    onSelect: (Int?) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = tr("Sleep timer"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (currentEndsAt != null) {
                val time = SimpleDateFormat("h:mm a", Locale.US)
                    .format(Date(currentEndsAt))
                Text(
                    text = "Music stops at $time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            listOf(5, 10, 15, 30, 45, 60).forEach { minutes ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(minutes) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "$minutes minutes",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (currentEndsAt != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(null) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = tr("Turn off timer"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    fg: Color,
    fgMuted: Color,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else fgMuted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) accent else fg
        )
    }
}

@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    muted: Color,
    onSeek: (Long) -> Unit
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    // After release, keep showing the seek target until the player's
    // position catches up (or a short timeout), so the 250 ms poll does
    // not snap the thumb back to the pre-seek position for a frame.
    var pendingSeekFraction by remember { mutableStateOf<Float?>(null) }
    val safeDuration = durationMs.coerceAtLeast(1L)
    LaunchedEffect(pendingSeekFraction) {
        if (pendingSeekFraction != null) {
            kotlinx.coroutines.delay(1_500L)
            pendingSeekFraction = null
        }
    }
    LaunchedEffect(positionMs, pendingSeekFraction) {
        val pending = pendingSeekFraction
        if (pending != null &&
            kotlin.math.abs(positionMs - (pending * safeDuration).toLong()) < 2_000L
        ) {
            pendingSeekFraction = null
        }
    }
    val fraction = when {
        dragging -> dragFraction
        pendingSeekFraction != null -> pendingSeekFraction!!
        else -> (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val shownPosition = if (dragging || pendingSeekFraction != null) {
        (fraction * safeDuration).toLong()
    } else {
        positionMs
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
            val dots = 36
            val gap = size.width / dots
            for (i in 0 until dots) {
                val filled = i.toFloat() / dots <= fraction
                drawCircle(
                    color = if (filled) accent else muted.copy(alpha = 0.35f),
                    radius = if (filled) 4.2f else 3f,
                    center = androidx.compose.ui.geometry.Offset(
                        gap * i + gap / 2, size.height / 2
                    )
                )
            }
        }
        Slider(
            value = fraction,
            onValueChange = { value ->
                dragging = true
                dragFraction = value
            },
            onValueChangeFinished = {
                pendingSeekFraction = dragFraction
                onSeek((dragFraction * safeDuration).toLong())
                dragging = false
            },
            valueRange = 0f..1f
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(shownPosition),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )
            Text(
                text = formatDuration(durationMs),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = muted
            )
        }
    }
}

@Composable
private fun VinylArtwork(
    artworkUri: String?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    ringColors: List<Color>,
    modifier: Modifier = Modifier
) {
    var rotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastFrame = withFrameMillis { it }
        while (true) {
            val frame = withFrameMillis { it }
            val delta = frame - lastFrame
            lastFrame = frame
            // One full turn every 12 seconds.
            rotation = (rotation + delta * 360f / 12_000f) % 360f
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF2A2A35), Color(0xFF0B0B10))
                )
            )
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotation }
                .clip(CircleShape)
                .background(Brush.linearGradient(ringColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(72.dp)
            )
            if (!artworkUri.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(artworkUri).size(720).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
        )
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(TotoColors.Violet)
        )
    }
}

@Composable
private fun BoxyArtwork(
    artworkUri: String?,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(88.dp)
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(artworkUri).size(720).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}


@Composable
private fun VinylRingArtwork(
    artworkUri: String?,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    ringColor: Color,
    progress: Float,
    modifier: Modifier = Modifier
) {
    var rotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastFrame = withFrameMillis { it }
        while (true) {
            val frame = withFrameMillis { it }
            val delta = frame - lastFrame
            lastFrame = frame
            // One full turn every 8 seconds, like a record.
            rotation = (rotation + delta * 360f / 8_000f) % 360f
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Progress ring around the disc.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10f
            drawArc(
                color = ringColor.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = stroke,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(22.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF2E2E3A), Color(0xFF08080D))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Grooves.
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }) {
                for (i in 1..7) {
                    val r = size.minDimension / 2f * (0.42f + i * 0.075f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f),
                        radius = r,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                }
                // Shine marker so the rotation is visible.
                drawCircle(
                    color = ringColor.copy(alpha = 0.9f),
                    radius = 7f,
                    center = androidx.compose.ui.geometry.Offset(
                        size.width / 2f,
                        size.height * 0.10f
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize(0.46f)
                    .graphicsLayer { rotationZ = rotation }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ringColor, ringColor.copy(alpha = 0.6f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(44.dp)
                )
                if (!artworkUri.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(artworkUri).size(720).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(ringColor)
            )
        }
    }
}
