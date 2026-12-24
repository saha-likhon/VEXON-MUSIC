package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.data.FeatureLogic
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.DragHandleIcon
import com.likhon.totomusic.ui.components.dragReorderRow
import com.likhon.totomusic.ui.components.rememberDragReorderState
import com.likhon.totomusic.ui.components.CreatePlaylistDialog
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.PlayShuffleButtons
import com.likhon.totomusic.ui.components.SongList
import com.likhon.totomusic.ui.components.SongRow
import com.likhon.totomusic.ui.theme.TotoColors

@Composable
fun PlaylistsScreen(
    viewModel: TotoViewModel,
    onOpenFavorites: () -> Unit
) {
    val playlists by viewModel.playlists.collectAsState()
    val playlistSongs by viewModel.playlistSongs.collectAsState()
    val favorites by viewModel.favorites.collectAsState()

    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val selected = playlists.firstOrNull { it.id == selectedPlaylistId }
    if (selected != null) {
        BackHandler { selectedPlaylistId = null }
        PlaylistDetail(
            viewModel = viewModel,
            playlistId = selected.id,
            playlistName = selected.name,
            onBack = { selectedPlaylistId = null }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = tr("Playlists"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${playlists.size} playlists",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            item(key = "favorites") {
                Card(
                    onClick = onOpenFavorites,
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(TotoColors.Pink, TotoColors.Violet)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = tr("Favourites"),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${favorites.size} songs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (playlists.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Filled.QueueMusic,
                        title = tr("No playlists yet"),
                        subtitle = tr("Tap + to make your first playlist.")
                    )
                }
            }

            items(playlists, key = { it.id }) { playlist ->
                val songs = playlistSongs[playlist.id].orEmpty()
                Card(
                    onClick = { selectedPlaylistId = playlist.id },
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
                            uri = songs.firstOrNull()?.artworkUri,
                            size = 56.dp,
                            corner = 16.dp
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${songs.size} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Filled.QueueMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create playlist")
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                viewModel.createPlaylist(name)
                showCreate = false
            }
        )
    }
}

@Composable
private fun PlaylistDetail(
    viewModel: TotoViewModel,
    playlistId: Long,
    playlistName: String,
    onBack: () -> Unit
) {
    val playlistSongs by viewModel.playlistSongs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val stats by viewModel.stats.collectAsState()

    val songs = playlistSongs[playlistId].orEmpty()
    var ordered by remember(playlistId) { mutableStateOf(songs) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    val dragState = rememberDragReorderState(
        onMove = { from, to -> ordered = FeatureLogic.moved(ordered, from, to) },
        onDrop = { viewModel.setPlaylistOrder(playlistId, ordered) }
    )
    LaunchedEffect(songs) {
        if (dragState.draggingIndex < 0) ordered = songs
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                    ArtworkImage(
                        uri = songs.firstOrNull()?.artworkUri,
                        size = 64.dp,
                        corner = 18.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlistName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${songs.size} songs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showRename = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Rename playlist")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete playlist",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (songs.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    PlayShuffleButtons(
                        onPlayAll = { viewModel.play(songs, 0) },
                        onShuffle = { viewModel.play(songs, 0, shuffle = true) }
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        if (songs.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Filled.QueueMusic,
                    title = tr("This playlist is empty"),
                    subtitle = tr("Use a song's ⋮ menu to add it here.")
                )
            }
        }

        itemsIndexed(ordered, key = { _, song -> song.id }) { index, song ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.background,
                        RoundedCornerShape(16.dp)
                    )
                    .dragReorderRow(dragState, index)
            ) {
                DragHandleIcon(
                    state = dragState,
                    index = index,
                    itemCount = ordered.size
                )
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
                        } else {
                            viewModel.play(ordered, index)
                        }
                    },
                    onFavorite = { viewModel.toggleFavorite(song) },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.removeFromPlaylist(playlistId, song) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove from playlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showRename) {
        CreatePlaylistDialog(
            title = tr("Rename playlist"),
            confirmLabel = "Save",
            initialName = playlistName,
            onDismiss = { showRename = false },
            onCreate = { name ->
                viewModel.renamePlaylist(playlistId, name)
                showRename = false
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(tr("Delete playlist?")) },
            text = {
                Text("\"$playlistName\" will be deleted. Your songs stay on your phone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDelete = false
                        viewModel.deletePlaylist(playlistId)
                        onBack()
                    }
                ) { Text(tr("Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(tr("Cancel")) }
            }
        )
    }
}

@Composable
fun FavoritesScreen(
    viewModel: TotoViewModel,
    onBack: () -> Unit
) {
    val favorites by viewModel.favorites.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val stats by viewModel.stats.collectAsState()
    var ordered by remember { mutableStateOf(favorites) }
    val dragState = rememberDragReorderState(
        onMove = { from, to -> ordered = FeatureLogic.moved(ordered, from, to) },
        onDrop = { viewModel.reorderFavorites(ordered) }
    )
    LaunchedEffect(favorites) {
        if (dragState.draggingIndex < 0) ordered = favorites
    }

    fun playFavorites(shuffle: Boolean) {
        if (favorites.isEmpty()) return
        viewModel.play(favorites, 0, shuffle = shuffle)
        if (settings.favoritesEndlessScroll) {
            // Repeat-all is Media3 mode 2; cycle from the current mode to it
            // so favourites keep looping endlessly.
            val steps = (2 - playerState.repeatMode + 3) % 3
            repeat(steps) { viewModel.cycleRepeat() }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader(
            title = tr("Favourites"),
            subtitle = "${favorites.size} songs",
            onBack = onBack
        )
        if (favorites.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Favorite,
                title = tr("Boo! No favourites yet"),
                subtitle = tr("Tap the heart on any song and Vexon will haunt it here for you.")
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "favHeader") {
                    Column {
                        PlayShuffleButtons(
                            onPlayAll = { playFavorites(shuffle = false) },
                            onShuffle = { playFavorites(shuffle = true) },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        )
                        Text(
                            tr("Long-press the handle and drag to arrange your favourites"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                itemsIndexed(ordered, key = { _, song -> song.id }) { index, song ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.background,
                                RoundedCornerShape(16.dp)
                            )
                            .dragReorderRow(dragState, index)
                    ) {
                        DragHandleIcon(
                            state = dragState,
                            index = index,
                            itemCount = ordered.size
                        )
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
                                } else {
                                    viewModel.play(ordered, index)
                                }
                            },
                            onFavorite = { viewModel.toggleFavorite(song) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
