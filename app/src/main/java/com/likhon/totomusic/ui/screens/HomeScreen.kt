package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.R
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.SuggestionLogic
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.ArtworkFill
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.DotDivider
import com.likhon.totomusic.ui.components.EmptyState
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.components.SongRow
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import com.likhon.totomusic.ui.theme.TotoFontFamily
import com.likhon.totomusic.data.songOfTheDay
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * VEXON MUSIC v2 home dashboard: greeting header, continue-listening hero,
 * personalised mix, quick-mix shuffle, carousels, favourite artists,
 * feature promos and library shortcuts. All data comes from [TotoViewModel]
 * flows; navigation uses only the callbacks passed in (plus the optional
 * [onOpenExplore] for the feature promo cards).
 */
@Composable
fun HomeScreen(
    viewModel: TotoViewModel,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenStats: () -> Unit = {},
    onOpenExplore: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {}
) {
    val songs by viewModel.songs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val recentSongs by viewModel.recentSongs.collectAsState()
    val mostPlayed by viewModel.mostPlayed.collectAsState()
    val recentlyAdded by viewModel.recentlyAdded.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    var clock by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            hour = cal.get(Calendar.HOUR_OF_DAY)
            clock = String.format(
                Locale.US, "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)
            )
            delay(10_000L)
        }
    }
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Late night vibes"
    }

    // Made For You: taste-scored mix that rotates daily (the old list was
    // always favourites + most played + recently added in the same order,
    // so suggestions never changed). Version duplicates are excluded.
    // Computed off the main thread: scoring + title normalisation over the
    // whole library must never stall (or ANR) startup on low-end phones.
    val madeForYou by produceState<List<Song>>(
        initialValue = emptyList(),
        songs, stats, favoriteIds, recentSongs
    ) {
        value = withContext(Dispatchers.Default) {
            val daySeed = System.currentTimeMillis() / 86_400_000L
            runCatching {
                SuggestionLogic.madeForYou(
                    library = songs,
                    playCounts = stats.mapValues { it.value.playCount },
                    favoriteIds = favoriteIds,
                    recentIds = recentSongs.map { it.id },
                    seed = daySeed,
                    limit = 20
                )
            }.getOrDefault(emptyList())
        }
    }
    // Favourite artists ranked by total plays (falls back to song count).
    val favouriteArtists = remember(songs, stats) {
        songs.groupBy { it.artist }
            .map { (artist, artistSongs) ->
                Triple(
                    artist,
                    artistSongs,
                    artistSongs.sumOf { stats[it.id]?.playCount ?: 0 }
                )
            }
            .sortedWith(
                compareByDescending<Triple<String, List<Song>, Int>> { it.third }
                    .thenByDescending { it.second.size }
            )
            .take(10)
    }
    val totalPlays = remember(stats) { stats.values.sumOf { it.playCount } }
    val sotd = remember(songs) { songOfTheDay(songs) }
    val continueSong = recentSongs.firstOrNull()
        ?: songs.firstOrNull { it.id == playerState.currentSongId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // ---- Header: logo + mascot, greeting, tagline, actions ----
        item(key = "header") {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier.clickable { onOpenProfile() }
                    ) {
                        if (settings.profileName.isNotBlank() || settings.profilePhotoPath.isNotBlank()) {
                            ProfileAvatar(settings, size = 56.dp)
                        } else {
                        Image(
                            painter = painterResource(R.drawable.toto_icon),
                            contentDescription = "Vexon ghost mascot",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(
                                    2.dp,
                                    Brush.linearGradient(
                                        listOf(TotoColors.Violet, TotoColors.Pink)
                                    ),
                                    CircleShape
                                )
                        )
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (playerState.isPlaying) TotoColors.Pink
                                    else TotoColors.Violet
                                )
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = tr("VEXON MUSIC"),
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    HeaderIconButton(Icons.Filled.Search, "Search", onOpenSearch)
                    Spacer(Modifier.width(8.dp))
                    HeaderIconButton(Icons.Filled.Settings, "Settings", onOpenSettings)
                }
                Spacer(Modifier.height(12.dp))
                // Greeting gets the full width (it used to share the row with
                // the avatar and two icon buttons, leaving ~146dp, so names
                // ellipsised to "Saha Likh..."). Font auto-shrinks to fit
                // one line; very long names wrap instead of truncating.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GreetingText(
                        text = if (settings.profileName.isNotBlank())
                            "$greeting, ${settings.profileName}" else greeting,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (settings.hasVerifiedProfile()) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(20.dp)
                    }
                }
                Text(
                    text = tr("Your Music. Your Universe."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatChip(clock.ifBlank { "--:--" }, "now")
                    StatChip("${songs.size}", "songs")
                    StatChip("$totalPlays", "plays")
                    StatChip("${favorites.size}", "favourites")
                }
                if (isScanning) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("Scanning your library…"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }


        item(key = "pomodoroCard") {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(TotoColors.Violet, TotoColors.Pink)))
                    .clickable { onOpenPomodoro() }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Pomodoro Focus"), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(tr("25 minutes of focus with music, then a break. Focus, then rest."), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (isScanning && songs.isEmpty()) {
            item(key = "skeleton") {
                HomeSkeleton(reducedMotion = settings.reducedMotion)
            }
        }

        if (songs.isEmpty() && !isScanning) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Filled.LibraryMusic,
                    title = tr("No music found"),
                    subtitle = tr("Add some songs to your phone and Vexon will find them here.")
                )
            }
        }

        // ---- Song of the Day ----
        if (sotd != null) {
            item(key = "sotdTitle") {
                SectionTitle(
                    title = tr("Song of the Day"),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            item(key = "sotdCard") {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.playSongOfTheDay() }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(uri = sotd.artworkUri, size = 64.dp, corner = 16.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tr("👻 TODAY'S PICK FOR YOU"),
                            fontFamily = OutfitFontFamily, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(sotd.title, style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        Text(sotd.artist, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(Brush.linearGradient(
                                listOf(TotoColors.Violet, TotoColors.Pink))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, "Play Song of the Day",
                            tint = Color.White)
                    }
                }
            }
        }

        // ---- Continue Listening ----
        if (continueSong != null) {
            item(key = "continueTitle") {
                SectionTitle(
                    title = tr("Continue Listening"),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            item(key = "continueCard") {
                val isCurrent = playerState.currentSongId == continueSong.id
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    TotoColors.DeepViolet,
                                    TotoColors.Violet,
                                    TotoColors.Pink
                                )
                            )
                        )
                        .clickable {
                            if (isCurrent) viewModel.togglePlayPause()
                            else if (recentSongs.isNotEmpty()) viewModel.play(recentSongs, 0)
                            else viewModel.play(listOf(continueSong), 0)
                        }
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ArtworkImage(uri = continueSong.artworkUri, size = 76.dp, corner = 20.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCurrent && playerState.isPlaying) {
                                    "NOW PLAYING"
                                } else {
                                    "PICK UP WHERE YOU LEFT OFF"
                                },
                                fontFamily = OutfitFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = continueSong.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = continueSong.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCurrent && playerState.playWhenReady) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = "Resume",
                                tint = TotoColors.DeepViolet,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        // ---- Quick Mix (smart shuffle hero) ----
        if (songs.isNotEmpty()) {
            item(key = "quickMix") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(TotoColors.Pink, TotoColors.ElectricPurple)
                            )
                        )
                        .clickable { viewModel.smartShuffleAll() }
                        .padding(22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("QUICK MIX"),
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = tr("Smart shuffle — fresh songs first, repeats skipped"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${songs.size} songs ready",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Shuffle,
                                contentDescription = "Quick mix shuffle",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "dots") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                GlyphVisualizer(
                    isPlaying = playerState.isPlaying,
                    columns = 28,
                    rows = 5,
                    modifier = Modifier.fillMaxWidth().height(34.dp)
                )
                Spacer(Modifier.height(6.dp))
                DotDivider()
            }
        }

        // ---- Made For You ----
        if (madeForYou.isNotEmpty()) {
            item(key = "madeTitle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Made For You"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr("Favourites, most played & fresh finds"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(TotoColors.Violet, TotoColors.Pink)
                                )
                            )
                            .clickable { viewModel.play(madeForYou, 0, shuffle = true) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("Play"),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            itemsIndexed(
                madeForYou.take(6),
                key = { _, song -> "made-${song.id}" }
            ) { index, song ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SongRow(
                        song = song,
                        settings = settings,
                        isCurrent = playerState.currentSongId == song.id,
                        isPlaying = playerState.isPlaying,
                        isFavorite = song.id in favoriteIds,
                        playCount = stats[song.id]?.playCount ?: 0,
                        onClick = { viewModel.play(madeForYou, index) },
                        onFavorite = { viewModel.toggleFavorite(song) },
                        index = index
                    )
                }
            }
        }

        // ---- Feature promo cards ----
        item(key = "promoTitle") {
            SectionTitle(
                title = tr("Explore Vexon"),
                modifier = Modifier.padding(horizontal = 20.dp),
                actionLabel = "See all",
                onAction = onOpenExplore
            )
        }
        item(key = "promoRow") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "promo-dj") {
                    PromoCard(
                        icon = Icons.Filled.AutoAwesome,
                        title = tr("AI DJ"),
                        subtitle = tr("A set built around your taste"),
                        colors = listOf(TotoColors.DeepViolet, TotoColors.ElectricPurple),
                        onClick = onOpenExplore
                    )
                }
                item(key = "promo-mood") {
                    PromoCard(
                        icon = Icons.Filled.Tune,
                        title = tr("MoodSync"),
                        subtitle = tr("Music that matches the moment"),
                        colors = listOf(TotoColors.Pink, TotoColors.AuraPink),
                        onClick = onOpenExplore
                    )
                }

                item(key = "promo-dna") {
                    PromoCard(
                        icon = Icons.Filled.Palette,
                        title = tr("Music DNA"),
                        subtitle = tr("Genres, eras & your sound"),
                        colors = listOf(TotoColors.ElectricPurple, TotoColors.DeepViolet),
                        onClick = onOpenExplore
                    )
                }
                item(key = "promo-viz") {
                    PromoCard(
                        icon = Icons.Filled.GraphicEq,
                        title = tr("Visualizer"),
                        subtitle = tr("See your music move"),
                        colors = listOf(TotoColors.Pink, TotoColors.Violet),
                        onClick = onOpenExplore
                    )
                }
            }
        }

        // ---- Recently Played carousel ----
        if (recentSongs.isNotEmpty()) {
            item(key = "recentTitle") {
                SectionTitle(
                    title = tr("Recently Played"),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            item(key = "recentRow") {
                SongCardRow(
                    songs = recentSongs.take(12),
                    onSongClick = { song ->
                        viewModel.play(recentSongs, recentSongs.indexOf(song))
                    }
                )
            }
        }

        // ---- Favourite Artists (by plays) ----
        if (favouriteArtists.isNotEmpty()) {
            item(key = "artistsTitle") {
                SectionTitle(
                    title = tr("Favourite Artists"),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    actionLabel = "See all",
                    onAction = onOpenArtists
                )
            }
            item(key = "artistsRow") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(favouriteArtists, key = { it.first }) { (artist, artistSongs, plays) ->
                        Column(
                            modifier = Modifier
                                .width(96.dp)
                                .clickable {
                                    viewModel.play(artistSongs, 0, shuffle = true)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkImage(
                                uri = artistSongs.firstOrNull()?.artworkUri,
                                size = 84.dp,
                                corner = 42.dp
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (plays > 0) "$plays plays" else "${artistSongs.size} songs",
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ---- Most played ----
        if (mostPlayed.isNotEmpty()) {
            item(key = "topTitle") {
                SectionTitle(
                    title = tr("Most Played"),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    actionLabel = "Stats",
                    onAction = onOpenStats
                )
            }
            itemsIndexed(
                mostPlayed.take(5),
                key = { _, song -> "top-${song.id}" }
            ) { index, song ->
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SongRow(
                        song = song,
                        settings = settings,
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

        // ---- Recently Added ----
        if (recentlyAdded.isNotEmpty()) {
            item(key = "addedTitle") {
                SectionTitle(
                    title = tr("Recently Added"),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    actionLabel = "See all",
                    onAction = onOpenSongs
                )
            }
            item(key = "addedRow") {
                SongCardRow(
                    songs = recentlyAdded.take(12),
                    onSongClick = { song ->
                        viewModel.play(recentlyAdded, recentlyAdded.indexOf(song))
                    }
                )
            }
        }

        // ---- Library shortcuts ----
        item(key = "shortcutsTitle") {
            SectionTitle(
                title = tr("Your Library"),
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
        item(key = "shortcuts") {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShortcutCard(
                        icon = Icons.Filled.Favorite,
                        label = "Favourites",
                        count = favorites.size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFavorites
                    )
                    ShortcutCard(
                        icon = Icons.Filled.QueueMusic,
                        label = "Playlists",
                        count = playlists.size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenPlaylists
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShortcutCard(
                        icon = Icons.Filled.Person,
                        label = "Artists",
                        count = songs.map { it.artist }.distinct().size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenArtists
                    )
                    ShortcutCard(
                        icon = Icons.Filled.Folder,
                        label = "Folders",
                        count = songs.map { it.folder }.distinct().size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFolders
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShortcutCard(
                        icon = Icons.Filled.MusicNote,
                        label = "All Songs",
                        count = songs.size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSongs
                    )
                    ShortcutCard(
                        icon = Icons.Filled.Album,
                        label = "Albums",
                        count = songs.map { it.albumId }.distinct().size,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAlbums
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShortcutCard(
                        icon = Icons.Filled.BarChart,
                        label = "Your Stats",
                        count = totalPlays,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStats
                    )
                    ShortcutCard(
                        icon = Icons.Filled.AutoAwesome,
                        label = "Explore",
                        count = 5,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenExplore
                    )
                }
            }
        }

        if (songs.isNotEmpty() && recentSongs.isEmpty() && mostPlayed.isEmpty()) {
            item(key = "freshEmpty") {
                EmptyState(
                    icon = Icons.Filled.History,
                    title = tr("Your story starts here"),
                    subtitle = tr("Play a few songs and Vexon will build your dashboard around them.")
                )
            }
        }

        if (songs.isNotEmpty()) {
            item(key = "footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Made for your library — nothing leaves your phone"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = label)
        }
    }
}

@Composable
private fun StatChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = tr(label),
            fontFamily = TotoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PromoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    colors: List<Color>,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(168.dp)
            .height(128.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Pulsing placeholder blocks shown while the first library scan runs. */
@Composable
private fun HomeSkeleton(reducedMotion: Boolean) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val animated by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    val alpha = if (reducedMotion) 0.35f else animated
    val block = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha + 0.25f)
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(block)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) {
                Column(modifier = Modifier.width(120.dp)) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(block)
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(block)
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(block)
                    )
                }
            }
        }
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(block)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(block)
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(block)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutCard(
    icon: ImageVector,
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = count.toString(),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SongCardRow(
    songs: List<Song>,
    onSongClick: (Song) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(songs, key = { it.id }) { song ->
            Column(
                modifier = Modifier
                    .width(140.dp)
                    .clickable { onSongClick(song) }
            ) {
                ArtworkFill(
                    uri = song.artworkUri,
                    corner = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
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
}


/**
 * Largest greeting font size (sp) whose measured one-line width fits
 * [availableWidthPx]; null when even the minimum size does not fit, in
 * which case the caller wraps to multiple lines at a readable size.
 * Pure function so the shrink behaviour is unit-testable.
 */
internal fun greetingFontSizeSp(
    availableWidthPx: Int,
    maxSp: Float = 28f,
    minSp: Float = 19f,
    measureWidthPx: (Float) -> Int
): Float? {
    var size = maxSp
    while (size >= minSp) {
        if (measureWidthPx(size) <= availableWidthPx) return size
        size -= 1f
    }
    return null
}

@Composable
private fun GreetingText(text: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val availablePx = with(density) { maxWidth.roundToPx() }
        val baseStyle = TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold
        )
        val fittedSp = remember(text, availablePx) {
            greetingFontSizeSp(availablePx) { sizeSp ->
                measurer.measure(
                    text = AnnotatedString(text),
                    style = baseStyle.copy(fontSize = sizeSp.sp),
                    maxLines = 1,
                    constraints = Constraints(maxWidth = Int.MAX_VALUE)
                ).size.width
            }
        }
        Text(
            text = text,
            fontFamily = OutfitFontFamily,
            // Fits one line: use the shrunk size. Too long even at the
            // minimum: wrap at a readable size. Never ellipsis — the
            // full name always shows.
            fontSize = (fittedSp ?: 21f).sp,
            fontWeight = FontWeight.Bold,
            maxLines = if (fittedSp != null) 1 else 3,
            overflow = TextOverflow.Clip,
            lineHeight = ((fittedSp ?: 21f) * 1.15f).sp
        )
    }
}
