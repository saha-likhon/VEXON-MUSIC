package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.AddToPlaylistDialog
import com.likhon.totomusic.ui.components.ArtworkFill
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.CreatePlaylistDialog
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.components.HdBadge
import com.likhon.totomusic.ui.components.PlayShuffleButtons
import com.likhon.totomusic.ui.components.NowPlayingJumpButton
import com.likhon.totomusic.ui.components.SongList
import com.likhon.totomusic.ui.components.SongOptionsDialog
import com.likhon.totomusic.ui.components.formatDuration
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Library (SongsScreen): tabbed Songs / Albums / Artists / Playlists /
// Folders / Favourites / Recent. The standalone Albums/Artists/Folders
// screens below keep working on their own; tabs reuse them directly.
// ---------------------------------------------------------------------------

private enum class LibraryTab(val label: String, val icon: ImageVector) {
    SONGS("Songs", Icons.Filled.MusicNote),
    ALBUMS("Albums", Icons.Filled.Album),
    ARTISTS("Artists", Icons.Filled.Person),
    PLAYLISTS("Playlists", Icons.Filled.QueueMusic),
    FOLDERS("Folders", Icons.Filled.Folder),
    FAVOURITES("Favourites", Icons.Filled.Favorite),
    RECENT("Recent", Icons.Filled.History)
}

private enum class SongSort(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Date added"),
    DURATION("Duration")
}

@Composable
fun SongsScreen(viewModel: TotoViewModel) {
    val songs by viewModel.songs.collectAsState()
    var tab by remember { mutableStateOf(LibraryTab.SONGS) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = tr("Library"),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${songs.size} songs in your universe",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTab.entries.forEach { option ->
                FilterChip(
                    selected = tab == option,
                    onClick = { tab = option },
                    label = { Text(option.label) },
                    leadingIcon = {
                        Icon(
                            option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                LibraryTab.SONGS -> SongsTab(viewModel)
                LibraryTab.ALBUMS -> AlbumsScreen(viewModel)
                LibraryTab.ARTISTS -> ArtistsScreen(
                    viewModel = viewModel,
                    onBack = { tab = LibraryTab.SONGS }
                )
                LibraryTab.PLAYLISTS -> PlaylistsScreen(
                    viewModel = viewModel,
                    onOpenFavorites = { tab = LibraryTab.FAVOURITES }
                )
                LibraryTab.FOLDERS -> FoldersScreen(
                    viewModel = viewModel,
                    onBack = { tab = LibraryTab.SONGS }
                )
                LibraryTab.FAVOURITES -> FavoritesScreen(
                    viewModel = viewModel,
                    onBack = { tab = LibraryTab.SONGS }
                )
                LibraryTab.RECENT -> RecentTab(viewModel)
            }
        }
    }
}

@Composable
private fun RecentTab(viewModel: TotoViewModel) {
    val recentSongs by viewModel.recentSongs.collectAsState()
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = tr("Recent"), subtitle = "${recentSongs.size} recently played")
        if (recentSongs.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.History,
                title = tr("Nothing played yet"),
                subtitle = tr("Songs you listen to will line up here.")
            )
        } else {
            SongList(songs = recentSongs, viewModel = viewModel) {
                PlayShuffleButtons(
                    onPlayAll = { viewModel.play(recentSongs, 0) },
                    onShuffle = { viewModel.play(recentSongs, 0, shuffle = true) },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongsTab(viewModel: TotoViewModel) {
    val songs by viewModel.songs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SongSort.TITLE) }
    var ascending by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var optionsSong by remember { mutableStateOf<Song?>(null) }
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }
    var showCreateFromSelection by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    val selectionMode = selectedIds.isNotEmpty()
    BackHandler(enabled = selectionMode) { selectedIds = emptySet() }

    val visible = remember(songs, query, sort, ascending) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            songs
        } else {
            songs.filter { song ->
                song.title.lowercase().contains(q) ||
                    song.artist.lowercase().contains(q) ||
                    song.album.lowercase().contains(q) ||
                    song.genre.lowercase().contains(q)
            }
        }
        val comparator: Comparator<Song> = when (sort) {
            SongSort.TITLE -> compareBy { it.title.lowercase() }
            SongSort.ARTIST -> compareBy<Song> { it.artist.lowercase() }
                .thenBy { it.title.lowercase() }
            SongSort.ALBUM -> compareBy<Song> { it.album.lowercase() }
                .thenBy { it.track }
                .thenBy { it.title.lowercase() }
            SongSort.DATE_ADDED -> compareBy { it.dateAdded }
            SongSort.DURATION -> compareBy { it.durationMs }
        }
        val ordered = filtered.sortedWith(comparator)
        if (ascending) ordered else ordered.reversed()
    }
    // Selection kept in on-screen order for play/queue/playlist actions.
    val selectedSongs = remember(visible, selectedIds) {
        visible.filter { it.id in selectedIds }
    }

    fun toggleSelected(song: Song) {
        selectedIds = if (song.id in selectedIds) {
            selectedIds - song.id
        } else {
            selectedIds + song.id
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search + sort + grid/list controls.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("Search title, artist, album…")) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.Sort, contentDescription = "Sort songs")
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false }
                    ) {
                        SongSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                leadingIcon = {
                                    if (option == sort) {
                                        Icon(Icons.Filled.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    sort = option
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = { ascending = !ascending }) {
                    Icon(
                        imageVector = if (ascending) {
                            Icons.Filled.ArrowUpward
                        } else {
                            Icons.Filled.ArrowDownward
                        },
                        contentDescription = if (ascending) {
                            "Ascending, tap for descending"
                        } else {
                            "Descending, tap for ascending"
                        }
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.updateSettings {
                            it.copy(libraryGridView = !it.libraryGridView)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (settings.libraryGridView) {
                            Icons.Filled.ViewList
                        } else {
                            Icons.Filled.GridView
                        },
                        contentDescription = if (settings.libraryGridView) {
                            "Switch to list view"
                        } else {
                            "Switch to grid view"
                        }
                    )
                }
            }
            Text(
                text = "${visible.size} songs • ${sort.label}" +
                    (if (ascending) " ↑" else " ↓") +
                    if (selectionMode) "" else " • long-press to select",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )

            when {
                songs.isEmpty() -> EmptyState(
                    icon = Icons.Filled.LibraryMusic,
                    title = if (isScanning) "Scanning…" else "No songs yet",
                    subtitle = tr("Songs on your phone will show up here.")
                )

                visible.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Search,
                    title = tr("No matches"),
                    subtitle = "Nothing in your library matches “$query”."
                )

                settings.libraryGridView -> LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 8.dp,
                        bottom = if (selectionMode) 96.dp else 16.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "playShuffle") {
                        PlayShuffleButtons(
                            onPlayAll = { viewModel.play(visible, 0) },
                            onShuffle = { viewModel.play(visible, 0, shuffle = true) }
                        )
                    }
                    items(visible.withIndex().toList(), key = { it.value.id }) { (index, song) ->
                        val selected = song.id in selectedIds
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            2.dp,
                                            Brush.linearGradient(
                                                listOf(TotoColors.Violet, TotoColors.Pink)
                                            ),
                                            RoundedCornerShape(20.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) toggleSelected(song)
                                        else if (playerState.currentSongId == song.id) {
                                            viewModel.togglePlayPause()
                                        } else {
                                            viewModel.play(visible, index)
                                        }
                                    },
                                    onLongClick = { toggleSelected(song) }
                                )
                                .padding(6.dp)
                        ) {
                            Box {
                                ArtworkFill(
                                    uri = song.artworkUri,
                                    corner = 18.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                )
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(TotoColors.Violet, TotoColors.Pink)
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (playerState.currentSongId == song.id) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        if (playerState.isPlaying) {
                                            GlyphVisualizer(
                                                isPlaying = true,
                                                columns = 4,
                                                rows = 4,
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
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (playerState.currentSongId == song.id) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 12.dp, end = 12.dp, top = 8.dp,
                        bottom = if (selectionMode) 96.dp else 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "playShuffle") {
                        PlayShuffleButtons(
                            onPlayAll = { viewModel.play(visible, 0) },
                            onShuffle = { viewModel.play(visible, 0, shuffle = true) },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                    }
                    itemsIndexed(visible, key = { _, song -> song.id }) { index, song ->
                        SelectableSongRow(
                            song = song,
                            index = index,
                            isCurrent = playerState.currentSongId == song.id,
                            isPlaying = playerState.isPlaying,
                            isFavorite = song.id in favoriteIds,
                            selected = song.id in selectedIds,
                            selectionMode = selectionMode,
                            showHd = settings.showHdBadge,
                            showDuration = settings.showDuration,
                            onClick = {
                                if (selectionMode) toggleSelected(song)
                                else if (playerState.currentSongId == song.id) {
                                    viewModel.togglePlayPause()
                                } else {
                                    viewModel.play(visible, index)
                                }
                            },
                            onLongClick = { toggleSelected(song) },
                            onFavorite = { viewModel.toggleFavorite(song) },
                            onMore = { optionsSong = song }
                        )
                    }
                }
            }
        }

        // Jump to the currently playing song (long lists).
        val currentVisibleIndex = visible.indexOfFirst {
            it.id == playerState.currentSongId
        }
        if (currentVisibleIndex >= 0 && !selectionMode) {
            NowPlayingJumpButton(
                onClick = {
                    scope.launch {
                        // +1 for the Play/Shuffle header item.
                        if (settings.libraryGridView) {
                            gridState.animateScrollToItem(currentVisibleIndex + 1)
                        } else {
                            listState.animateScrollToItem(currentVisibleIndex + 1)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            )
        }

        // Multi-select action bar.
        if (selectionMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(TotoColors.DeepViolet, TotoColors.Pink)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "${selectedIds.size}",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                SelectionAction(Icons.Filled.PlayArrow, "Play") {
                    if (selectedSongs.isNotEmpty()) viewModel.play(selectedSongs, 0)
                    selectedIds = emptySet()
                }
                SelectionAction(Icons.Filled.QueueMusic, "Queue") {
                    selectedSongs.forEach { viewModel.addToQueue(it) }
                    selectedIds = emptySet()
                }
                SelectionAction(Icons.Filled.PlaylistAdd, "Playlist") {
                    showCreateFromSelection = true
                }
                SelectionAction(Icons.Filled.Favorite, "Favourite") {
                    selectedSongs
                        .filter { it.id !in favoriteIds }
                        .forEach { viewModel.toggleFavorite(it) }
                    selectedIds = emptySet()
                }
                SelectionAction(Icons.Filled.Close, "Clear") {
                    selectedIds = emptySet()
                }
            }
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
    if (showCreateFromSelection) {
        CreatePlaylistDialog(
            onDismiss = { showCreateFromSelection = false },
            onCreate = { name ->
                viewModel.createPlaylistWithSongs(name, selectedSongs)
                showCreateFromSelection = false
                selectedIds = emptySet()
            },
            title = "New playlist from ${selectedSongs.size} songs"
        )
    }
}

@Composable
private fun SelectionAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SelectableSongRow(
    song: Song,
    index: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    selected: Boolean,
    selectionMode: Boolean,
    showHd: Boolean,
    showDuration: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorite: () -> Unit,
    onMore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (isCurrent && !selected) {
                    Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (selected) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Filled.RadioButtonUnchecked
                },
                contentDescription = if (selected) "Selected" else "Tap to select",
                tint = if (selected) {
                    TotoColors.Pink
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.width(30.dp)
            )
        } else {
            Text(
                text = String.format(java.util.Locale.US, "%02d", index + 1),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                },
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
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showHd && song.isLossless) {
                    Spacer(Modifier.width(6.dp))
                    HdBadge()
                }
            }
            Text(
                text = buildString {
                    append(song.artist)
                    if (song.genre.isNotBlank()) append("  •  ${song.genre}")
                    if (song.year > 0) append("  •  ${song.year}")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    GlyphVisualizer(
                        isPlaying = true,
                        columns = 4,
                        rows = 4,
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
        if (showDuration) {
            Text(
                text = formatDuration(song.durationMs),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!selectionMode) {
            IconButton(onClick = onFavorite) {
                Icon(
                    imageVector = if (isFavorite) {
                        Icons.Filled.Favorite
                    } else {
                        Icons.Filled.FavoriteBorder
                    },
                    contentDescription = if (isFavorite) {
                        "Remove from favourites"
                    } else {
                        "Add to favourites"
                    },
                    tint = if (isFavorite) {
                        TotoColors.Pink
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            IconButton(onClick = onMore) {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "Song options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Albums
// ---------------------------------------------------------------------------

private data class AlbumGroup(
    val albumId: Long,
    val name: String,
    val artist: String,
    val artworkUri: String,
    val songs: List<Song>
)

@Composable
fun AlbumsScreen(viewModel: TotoViewModel) {
    val songs by viewModel.songs.collectAsState()
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }

    val albums = remember(songs) {
        songs.groupBy { it.albumId }
            .map { (albumId, albumSongs) ->
                val ordered = albumSongs.sortedWith(
                    compareBy<Song> { if (it.track > 0) it.track else Int.MAX_VALUE }
                        .thenBy { it.title.lowercase() }
                )
                AlbumGroup(
                    albumId = albumId,
                    name = ordered.first().album,
                    artist = ordered.first().artist,
                    artworkUri = ordered.first().artworkUri,
                    songs = ordered
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    val selected = albums.firstOrNull { it.albumId == selectedAlbumId }
    if (selected != null) {
        BackHandler { selectedAlbumId = null }
        SongList(songs = selected.songs, viewModel = viewModel) {
            DetailHeader(
                title = selected.name,
                subtitle = "${selected.artist} • ${selected.songs.size} songs",
                artworkUri = selected.artworkUri,
                onBack = { selectedAlbumId = null },
                onPlayAll = { viewModel.play(selected.songs, 0) },
                onShuffle = { viewModel.play(selected.songs, 0, shuffle = true) }
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = tr("Albums"), subtitle = "${albums.size} albums")
        if (albums.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Album,
                title = tr("No albums yet"),
                subtitle = tr("Albums from your library will appear here.")
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(albums, key = { it.albumId }) { album ->
                    Column(
                        modifier = Modifier.clickable { selectedAlbumId = album.albumId }
                    ) {
                        ArtworkFill(
                            uri = album.artworkUri,
                            corner = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${album.artist} • ${album.songs.size} songs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Artists
// ---------------------------------------------------------------------------

@Composable
fun ArtistsScreen(
    viewModel: TotoViewModel,
    onBack: () -> Unit,
    initialArtist: String? = null
) {
    val songs by viewModel.songs.collectAsState()
    var selectedArtist by remember(initialArtist) { mutableStateOf(initialArtist) }

    val artists = remember(songs) {
        songs.groupBy { it.artist }
            .mapValues { (_, artistSongs) ->
                artistSongs.sortedBy { it.title.lowercase() }
            }
            .toList()
            .sortedBy { it.first.lowercase() }
    }

    val selectedSongs = selectedArtist?.let { artist ->
        artists.firstOrNull { it.first == artist }?.second
    }
    if (selectedArtist != null && selectedSongs != null) {
        BackHandler { selectedArtist = null }
        SongList(songs = selectedSongs, viewModel = viewModel) {
            DetailHeader(
                title = selectedArtist ?: "",
                subtitle = "${selectedSongs.size} songs • " +
                    "${selectedSongs.map { it.albumId }.distinct().size} albums",
                artworkUri = selectedSongs.firstOrNull()?.artworkUri,
                onBack = { selectedArtist = null },
                onPlayAll = { viewModel.play(selectedSongs, 0) },
                onShuffle = { viewModel.play(selectedSongs, 0, shuffle = true) }
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader(title = tr("Artists"), subtitle = "${artists.size} artists", onBack = onBack)
        if (artists.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Person,
                title = tr("No artists yet"),
                subtitle = tr("Artists from your library will appear here.")
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(artists, key = { it.first }) { (artist, artistSongs) ->
                    Card(
                        onClick = { selectedArtist = artist },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                uri = artistSongs.firstOrNull()?.artworkUri,
                                size = 52.dp,
                                corner = 26.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${artistSongs.size} songs • " +
                                        "${artistSongs.map { it.albumId }.distinct().size} albums",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Folders
// ---------------------------------------------------------------------------

@Composable
fun FoldersScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val songs by viewModel.songs.collectAsState()
    var selectedFolder by remember { mutableStateOf<String?>(null) }

    val folders = remember(songs) {
        songs.groupBy { it.folder }
            .mapValues { (_, folderSongs) ->
                folderSongs.sortedBy { it.title.lowercase() }
            }
            .toList()
            .sortedBy { it.second.firstOrNull()?.folderName?.lowercase() ?: it.first.lowercase() }
    }

    val selectedSongs = selectedFolder?.let { folder ->
        folders.firstOrNull { it.first == folder }?.second
    }
    if (selectedFolder != null && selectedSongs != null) {
        BackHandler { selectedFolder = null }
        SongList(songs = selectedSongs, viewModel = viewModel) {
            DetailHeader(
                title = selectedSongs.firstOrNull()?.folderName ?: selectedFolder ?: "",
                subtitle = "${selectedSongs.size} songs • $selectedFolder",
                artworkUri = selectedSongs.firstOrNull()?.artworkUri,
                onBack = { selectedFolder = null },
                onPlayAll = { viewModel.play(selectedSongs, 0) },
                onShuffle = { viewModel.play(selectedSongs, 0, shuffle = true) }
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader(title = tr("Folders"), subtitle = "${folders.size} folders", onBack = onBack)
        if (folders.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Folder,
                title = tr("No folders yet"),
                subtitle = tr("Folders containing your music will appear here.")
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(folders, key = { it.first }) { (folder, folderSongs) ->
                    Card(
                        onClick = { selectedFolder = folder },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folderSongs.firstOrNull()?.folderName
                                        ?: folder.ifEmpty { "Unknown folder" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folderSongs.size} songs • " +
                                        formatDuration(folderSongs.sumOf { it.durationMs }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (folder.isNotBlank()) {
                                    Text(
                                        text = folder,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                            .copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared headers
// ---------------------------------------------------------------------------

@Composable
fun ScreenHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun BackHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
        }
        Column {
            Text(
                text = tr(title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String,
    artworkUri: String?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            ArtworkImage(uri = artworkUri, size = 64.dp, corner = 18.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        PlayShuffleButtons(onPlayAll = onPlayAll, onShuffle = onShuffle)
        Spacer(Modifier.height(6.dp))
    }
}
