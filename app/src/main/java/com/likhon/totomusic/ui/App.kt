package com.likhon.totomusic.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import com.likhon.totomusic.R
import com.likhon.totomusic.data.DockStyle
import com.likhon.totomusic.data.MiniArtStyle
import com.likhon.totomusic.player.PlayerState
import com.likhon.totomusic.ui.components.EqualizerBars
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.screens.AlbumsScreen
import com.likhon.totomusic.ui.screens.ArtistsScreen
import com.likhon.totomusic.ui.screens.FavoritesScreen
import com.likhon.totomusic.ui.screens.FoldersScreen
import com.likhon.totomusic.ui.screens.HomeScreen
import com.likhon.totomusic.ui.screens.NowPlayingScreen
import com.likhon.totomusic.ui.screens.OnboardingScreen
import com.likhon.totomusic.ui.screens.PlaylistsScreen
import com.likhon.totomusic.ui.screens.SearchScreen
import com.likhon.totomusic.ui.screens.SettingsScreen
import com.likhon.totomusic.ui.screens.StatsScreen
import com.likhon.totomusic.ui.screens.SongsScreen
import com.likhon.totomusic.ui.screens.ExploreScreen
import com.likhon.totomusic.ui.screens.AiDjScreen
import com.likhon.totomusic.ui.screens.MoodSyncScreen
import com.likhon.totomusic.ui.screens.MusicDnaScreen
import com.likhon.totomusic.ui.screens.ProfileScreen
import com.likhon.totomusic.ui.screens.VisualizerScreen
import com.likhon.totomusic.ui.screens.LyricsScreen
import com.likhon.totomusic.ui.screens.DynamicArtScreen
import com.likhon.totomusic.ui.screens.AppLockGate
import com.likhon.totomusic.ui.screens.StorageManagerScreen
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AutoAwesome
import com.likhon.totomusic.ui.theme.TotoFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import kotlinx.coroutines.delay

enum class TotoRoute {
    HOME, SONGS, ALBUMS, PLAYLISTS, ARTISTS, FOLDERS, SEARCH, SETTINGS, FAVORITES, STATS,
    EXPLORE, PROFILE, AIDJ, MOOD, DNA,
    VISUALIZER, LYRICS, DYNAMIC, STORAGE, POMODORO, GHOSTWAKE, QRSHARE, OFFLINEPACK
}

fun routeForKey(key: String): TotoRoute = when (key) {
    "AIDJ" -> TotoRoute.AIDJ
    "MOOD" -> TotoRoute.MOOD
    "DNA" -> TotoRoute.DNA
    "VISUALIZER" -> TotoRoute.VISUALIZER
    "LYRICS" -> TotoRoute.LYRICS
    "DYNAMIC" -> TotoRoute.DYNAMIC
    "STATS" -> TotoRoute.STATS
    "SETTINGS" -> TotoRoute.SETTINGS
    "FAVORITES" -> TotoRoute.FAVORITES
    "PLAYLISTS" -> TotoRoute.PLAYLISTS
    "STORAGE" -> TotoRoute.STORAGE
    "POMODORO" -> TotoRoute.POMODORO
    "GHOSTWAKE" -> TotoRoute.GHOSTWAKE
    "QRSHARE" -> TotoRoute.QRSHARE
    "OFFLINEPACK" -> TotoRoute.OFFLINEPACK
    else -> TotoRoute.EXPLORE
}

@Composable
fun TotoAppRoot(viewModel: TotoViewModel) {
    val settings by viewModel.settings.collectAsState()
    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()

    var splashDone by remember { mutableStateOf(false) }
    var unlocked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(900L)
        splashDone = true
    }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onPermissionGranted()
    }

    // Media notification needs POST_NOTIFICATIONS on Android 13+.
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(hasPermission) {
        if (hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            !splashDone || !settingsLoaded -> SplashScreen()

            !hasPermission -> PermissionScreen(
                onGrant = { permissionLauncher.launch(permission) }
            )

            settings.appLockEnabled && settings.appLockPinHash.isNotBlank() && !unlocked ->
                AppLockGate(settings = settings, onUnlocked = { unlocked = true })

            !settings.onboardingDone -> OnboardingScreen(
                onFinish = {
                    viewModel.updateSettings { it.copy(onboardingDone = true) }
                }
            )

            else -> MainScaffold(viewModel = viewModel)
        }
    }
}

@Composable
private fun SplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.72f,
        animationSpec = tween(durationMillis = 650),
        label = "splashScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splashAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        TotoColors.NearBlack,
                        TotoColors.Violet.copy(alpha = 0.35f),
                        TotoColors.Pink.copy(alpha = 0.25f),
                        TotoColors.NearBlack
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale)
                .alpha(alpha)
        ) {
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                TotoColors.Pink.copy(alpha = 0.55f),
                                TotoColors.Violet.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.toto_icon),
                    contentDescription = "Vexon",
                    modifier = Modifier
                        .size(150.dp)
                        .clip(CircleShape)
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = tr("VEXON MUSIC"),
                fontFamily = TotoFontFamily,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = TotoColors.SoftWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr("Boo! Your Music. Your Universe."),
                style = MaterialTheme.typography.bodyLarge,
                color = TotoColors.MutedOnDark
            )
        }
    }
}

@Composable
private fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.toto_icon),
            contentDescription = "Vexon",
            modifier = Modifier
                .size(150.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = tr("Vexon needs your music"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr("Allow access to audio files so VEXON MUSIC can find and play ") +
                "the songs already on your phone. Nothing is uploaded anywhere.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onGrant,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                text = tr("Allow music access"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MainScaffold(viewModel: TotoViewModel) {
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()

    var route by remember { mutableStateOf(TotoRoute.HOME) }
    val appContext = LocalContext.current
    var updateInfo by remember { mutableStateOf<com.likhon.totomusic.data.UpdateInfo?>(null) }
    // Update check on open, throttled to once per 6 hours, silent offline.
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val current = viewModel.settings.value
        if (now - current.lastUpdateCheckMs >= 6 * 60 * 60 * 1000L) {
            viewModel.updateSettings { it.copy(lastUpdateCheckMs = now) }
            val info = com.likhon.totomusic.data.UpdateChecker.check(appContext)
            if (info != null) {
                val dismissedRecently = current.dismissedUpdateVersion == info.version &&
                    now - current.dismissedUpdateAtMs < 24 * 60 * 60 * 1000L
                if (!dismissedRecently) {
                    updateInfo = info
                    com.likhon.totomusic.data.UpdateChecker.notifyUpdate(appContext, info)
                }
            }
        }
    }
    ClapToPlayEffect(enabled = settings.clapToPlay) { viewModel.togglePlayPause() }
    var showNowPlaying by remember { mutableStateOf(false) }
    var pendingArtist by remember { mutableStateOf<String?>(null) }
    val shortcutAction by viewModel.shortcutAction.collectAsState()
    val songsForShortcut by viewModel.songs.collectAsState()
    LaunchedEffect(shortcutAction, songsForShortcut.isNotEmpty()) {
        val action = shortcutAction ?: return@LaunchedEffect
        when (action) {
            "search" -> { route = TotoRoute.SEARCH; viewModel.consumeShortcutAction() }
            "song_of_day" -> if (songsForShortcut.isNotEmpty()) {
                viewModel.playSongOfTheDay(); viewModel.consumeShortcutAction()
            }
            "shuffle" -> if (songsForShortcut.isNotEmpty()) {
                viewModel.smartShuffleAll(); viewModel.consumeShortcutAction()
            }
            "favourites" -> if (songsForShortcut.isNotEmpty()) {
                viewModel.playFavorites(); route = TotoRoute.FAVORITES
                viewModel.consumeShortcutAction()
            }
            else -> viewModel.consumeShortcutAction()
        }
    }

    BackHandler(enabled = showNowPlaying) {
        showNowPlaying = false
    }
    BackHandler(enabled = !showNowPlaying && route != TotoRoute.HOME) {
        route = TotoRoute.HOME
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    AnimatedVisibility(
                        visible = playerState.currentSongId != null,
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + slideOutVertically { it / 2 }
                    ) {
                        MiniPlayer(
                            playerState = playerState,
                            dockStyle = settings.dockStyle,
                            miniArtStyle = settings.miniArtStyle,
                            snappySwipe = settings.snappySwipe,
                            haptics = settings.haptics,
                            onOpen = { showNowPlaying = true },
                            onToggle = { viewModel.togglePlayPause() },
                            onNext = { viewModel.next() },
                            onPrevious = { viewModel.previous() },
                            onClose = { viewModel.stop() }
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = route == TotoRoute.HOME,
                            onClick = { route = TotoRoute.HOME },
                            icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                            label = { Text(tr("Home")) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                indicatorColor = TotoColors.Violet
                            )
                        )
                        NavigationBarItem(
                            selected = route == TotoRoute.SONGS,
                            onClick = { route = TotoRoute.SONGS },
                            icon = {
                                Icon(Icons.Filled.LibraryMusic, contentDescription = "Songs")
                            },
                            label = { Text(tr("Library")) }
                        )
                        NavigationBarItem(
                            selected = route == TotoRoute.EXPLORE,
                            onClick = { route = TotoRoute.EXPLORE },
                            icon = { Icon(Icons.Filled.Explore, contentDescription = "Explore") },
                            label = { Text(tr("Explore")) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                indicatorColor = TotoColors.ElectricPurple
                            )
                        )
                        NavigationBarItem(
                            selected = route == TotoRoute.FAVORITES,
                            onClick = { route = TotoRoute.FAVORITES },
                            icon = { Icon(Icons.Filled.Favorite, contentDescription = "Favourites") },
                            label = { Text(tr("Favourites")) },
                            colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = TotoColors.Pink,
                                indicatorColor = TotoColors.Pink
                            )
                        )
                        NavigationBarItem(
                            selected = route == TotoRoute.PROFILE,
                            onClick = { route = TotoRoute.PROFILE },
                            icon = { Icon(Icons.Filled.Person, contentDescription = "Profile") },
                            label = { Text(tr("Profile")) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "routeTransition"
                ) { currentRoute ->
                when (currentRoute) {
                    TotoRoute.HOME -> HomeScreen(
                        viewModel = viewModel,
                        onOpenSearch = { route = TotoRoute.SEARCH },
                        onOpenSettings = { route = TotoRoute.SETTINGS },
                        onOpenFavorites = { route = TotoRoute.FAVORITES },
                        onOpenArtists = { pendingArtist = null; route = TotoRoute.ARTISTS },
                        onOpenFolders = { route = TotoRoute.FOLDERS },
                        onOpenPlaylists = { route = TotoRoute.PLAYLISTS },
                        onOpenSongs = { route = TotoRoute.SONGS },
                        onOpenAlbums = { route = TotoRoute.ALBUMS },
                        onOpenStats = { route = TotoRoute.STATS },
                        onOpenExplore = { route = TotoRoute.EXPLORE },
                        onOpenProfile = { route = TotoRoute.PROFILE },
                        onOpenPomodoro = { route = TotoRoute.POMODORO }
                    )
                    TotoRoute.SONGS -> SongsScreen(viewModel = viewModel)
                    TotoRoute.ALBUMS -> AlbumsScreen(viewModel = viewModel)
                    TotoRoute.PLAYLISTS -> PlaylistsScreen(
                        viewModel = viewModel,
                        onOpenFavorites = { route = TotoRoute.FAVORITES }
                    )
                    TotoRoute.ARTISTS -> ArtistsScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.HOME },
                        initialArtist = pendingArtist
                    )
                    TotoRoute.FOLDERS -> FoldersScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.HOME }
                    )
                    TotoRoute.SEARCH -> SearchScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.HOME },
                        onOpenArtist = { artist ->
                            pendingArtist = artist
                            route = TotoRoute.ARTISTS
                        }
                    )
                    TotoRoute.SETTINGS -> SettingsScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.HOME },
                        onOpenStorage = { route = TotoRoute.STORAGE },
                        onOpenPomodoro = { route = TotoRoute.POMODORO }
                    )
                    TotoRoute.STATS -> StatsScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.HOME }
                    )
                    TotoRoute.FAVORITES -> FavoritesScreen(
                        viewModel = viewModel,
                        onBack = { route = TotoRoute.PLAYLISTS }
                    )
                    TotoRoute.EXPLORE -> ExploreScreen(
                        viewModel = viewModel,
                        onOpen = { key -> route = routeForKey(key) }
                    )
                    TotoRoute.PROFILE -> ProfileScreen(
                        viewModel = viewModel,
                        onOpen = { key -> route = routeForKey(key) }
                    )
                    TotoRoute.AIDJ -> AiDjScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.MOOD -> MoodSyncScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.DNA -> MusicDnaScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.VISUALIZER -> VisualizerScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.LYRICS -> LyricsScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.DYNAMIC -> DynamicArtScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.STORAGE -> StorageManagerScreen(viewModel, onBack = { route = TotoRoute.HOME })
                    TotoRoute.POMODORO -> com.likhon.totomusic.ui.screens.PomodoroScreen(viewModel, onBack = { route = TotoRoute.HOME })
                    TotoRoute.GHOSTWAKE -> com.likhon.totomusic.ui.screens.GhostWakeScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.QRSHARE -> com.likhon.totomusic.ui.screens.QrShareScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                    TotoRoute.OFFLINEPACK -> com.likhon.totomusic.ui.screens.OfflinePackScreen(viewModel, onBack = { route = TotoRoute.EXPLORE })
                }
                }
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    NowPlayingScreen(
                        viewModel = viewModel,
                        onBack = { showNowPlaying = false },
                        onOpenVisualizer = { showNowPlaying = false; route = TotoRoute.VISUALIZER },
                        onOpenLyrics = { showNowPlaying = false; route = TotoRoute.LYRICS },
                        onOpenArtist = { artist ->
                            pendingArtist = artist
                            showNowPlaying = false
                            route = TotoRoute.ARTISTS
                        }
                    )
                }
            }
        }

        updateInfo?.let { info ->
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TotoColors.Violet)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "New update available v${info.version}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Tap Update to download the latest VEXON MUSIC.",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            com.likhon.totomusic.data.UpdateChecker.openUpdate(appContext, info)
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = TotoColors.Violet
                        )
                    ) { Text("Update", fontWeight = FontWeight.Bold) }
                    IconButton(onClick = {
                        viewModel.updateSettings {
                            it.copy(
                                dismissedUpdateVersion = info.version,
                                dismissedUpdateAtMs = System.currentTimeMillis()
                            )
                        }
                        updateInfo = null
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remind me later", tint = Color.White)
                    }
                }
            }
        }

        PocketModeOverlay(enabled = settings.pocketMode)
    }
}

@Composable
private fun MiniPlayer(
    playerState: PlayerState,
    dockStyle: DockStyle,
    miniArtStyle: MiniArtStyle,
    snappySwipe: Boolean,
    haptics: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    var dragTotal by remember { mutableFloatStateOf(0f) }

    val swipeModifier = if (snappySwipe) {
        Modifier.draggable(
            orientation = Orientation.Horizontal,
            state = rememberDraggableState { delta -> dragTotal += delta },
            onDragStarted = { dragTotal = 0f },
            onDragStopped = {
                when {
                    dragTotal < -90f -> {
                        if (haptics) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.LongPress
                            )
                        }
                        onNext()
                    }
                    dragTotal > 90f -> {
                        if (haptics) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.LongPress
                            )
                        }
                        onPrevious()
                    }
                }
                dragTotal = 0f
            }
        )
    } else {
        Modifier
    }

    val containerModifier = when (dockStyle) {
        DockStyle.FLOATING -> Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
        DockStyle.DOCKED -> Modifier.fillMaxWidth()
    }
    val shape = when (dockStyle) {
        DockStyle.FLOATING -> RoundedCornerShape(28.dp)
        DockStyle.DOCKED -> RoundedCornerShape(0.dp)
    }

    Card(
        onClick = onOpen,
        modifier = containerModifier.then(swipeModifier),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (dockStyle == DockStyle.FLOATING) 8.dp else 0.dp
        )
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniArtwork(
                    artworkUri = playerState.artworkUri,
                    style = miniArtStyle,
                    isPlaying = playerState.isPlaying
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerState.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = playerState.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlyphVisualizer(
                    isPlaying = playerState.isPlaying, columns = 5, rows = 4,
                    modifier = Modifier.size(width = 34.dp, height = 24.dp)
                )
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        if (haptics) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.TextHandleMove
                            )
                        }
                        onToggle()
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                    val ringProgress = if (playerState.durationMs > 0L) {
                        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    CircularProgressIndicator(
                        progress = ringProgress,
                        modifier = Modifier.size(50.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        strokeWidth = 3.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(TotoColors.Violet, TotoColors.Pink)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (playerState.playWhenReady) {
                                Icons.Filled.Pause
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = if (playerState.playWhenReady) {
                                "Pause"
                            } else {
                                "Play"
                            },
                            tint = Color.White
                        )
                    }
                    }
                }
                IconButton(
                    onClick = {
                        if (haptics) {
                            hapticFeedback.performHapticFeedback(
                                HapticFeedbackType.LongPress
                            )
                        }
                        onNext()
                    }
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next")
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Stop and close player",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val progress = if (playerState.durationMs > 0L) {
                (playerState.positionMs.toFloat() / playerState.durationMs.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        }
    }
}

@Composable
private fun MiniArtwork(
    artworkUri: String?,
    style: MiniArtStyle,
    isPlaying: Boolean
) {
    when (style) {
        MiniArtStyle.ALBUM_ART -> {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(TotoColors.Violet, TotoColors.Pink)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f)
                )
                if (!artworkUri.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(artworkUri).size(160).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        MiniArtStyle.VINYL -> {
            var rotation by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(isPlaying) {
                if (!isPlaying) return@LaunchedEffect
                var lastFrame = withFrameMillis { it }
                while (true) {
                    val frame = withFrameMillis { it }
                    val delta = frame - lastFrame
                    lastFrame = frame
                    rotation = (rotation + delta * 360f / 8_000f) % 360f
                }
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF17171F))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(rotation)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(TotoColors.Violet, TotoColors.Pink)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                    if (!artworkUri.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current).data(artworkUri).size(160).build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
    }
}
