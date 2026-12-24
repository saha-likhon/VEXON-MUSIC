package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.R
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import java.util.Locale

private data class ProfileMenuItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

private val profileMenu = listOf(
    ProfileMenuItem(
        "PLAYLISTS", "Playlists",
        "Your own collections", Icons.Filled.QueueMusic
    ),
    ProfileMenuItem(
        "FAVORITES", "Favourites",
        "Songs you marked with a heart", Icons.Filled.Favorite
    ),
    ProfileMenuItem(
        "SETTINGS", "Settings",
        "Theme, playback and library options", Icons.Filled.Settings
    )
)

@Composable
fun ProfileScreen(viewModel: TotoViewModel, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val songs by viewModel.songs.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val events by viewModel.events.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var showEditProfile by remember { mutableStateOf(false) }
    if (showEditProfile) {
        EditProfileDialog(viewModel) { showEditProfile = false }
    }

    val albumCount = remember(songs) {
        songs.map { it.albumId }.filter { it != 0L }.toSet().size
            .takeIf { it > 0 }
            ?: songs.map { it.album }.filter { it.isNotBlank() }.toSet().size
    }
    val artistCount = remember(songs) {
        songs.map { it.artist }.filter { it.isNotBlank() }.toSet().size
    }
    val totalPlays = remember(stats, events) {
        maxOf(stats.values.sumOf { it.playCount }, events.size)
    }
    val listenedMs = remember(events) { events.sumOf { it.listenedMs } }
    val listenedMinutes = listenedMs / 60_000L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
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
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(settings, size = 84.dp)
                    Spacer(Modifier.width(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                settings.profileName.ifBlank { "VEXON MUSIC" },
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (settings.hasVerifiedProfile()) {
                                Spacer(Modifier.width(8.dp))
                                VerifiedBadge(24.dp)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (settings.hasVerifiedProfile())
                                "Verified Vexon listener 👻"
                            else if (settings.profileName.isNotBlank())
                                "Add a profile picture to get your blue badge"
                            else "Your Music. Your Universe.",
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(10.dp))
                        androidx.compose.material3.Button(
                            onClick = { showEditProfile = true },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = TotoColors.Violet
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Filled.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (settings.profileName.isBlank())
                                    "Create profile" else "Edit profile",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionTitle("YOUR LIBRARY")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileCountCard(
                    Icons.Filled.MusicNote, songs.size, "Songs",
                    Modifier.weight(1f)
                )
                ProfileCountCard(
                    Icons.Filled.Album, albumCount, "Albums",
                    Modifier.weight(1f)
                )
                ProfileCountCard(
                    Icons.Filled.Person, artistCount, "Artists",
                    Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileCountCard(
                    Icons.Filled.PlaylistPlay, playlists.size, "Playlists",
                    Modifier.weight(1f)
                )
                ProfileCountCard(
                    Icons.Filled.Favorite, favorites.size, "Favourites",
                    Modifier.weight(1f)
                )
                ProfileCountCard(
                    Icons.Filled.LibraryMusic, totalPlays, "Plays",
                    Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        tr("LISTENING SUMMARY"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (events.isEmpty() && totalPlays == 0) {
                        Text(
                            tr("No plays recorded yet. Press play and Vexon ") +
                                "will start counting here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            if (events.isEmpty()) {
                                "$totalPlays plays so far"
                            } else {
                                "$listenedMinutes minutes listened • " +
                                    "$totalPlays plays • " +
                                    "${events.map { it.songId }.toSet().size} songs"
                            },
                            fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (events.isEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr("Detailed listening time starts counting ") +
                                    "from your next play.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { VexonCoinShop(viewModel) }

        item { SectionTitle("YOUR MUSIC") }
        items(profileMenu, key = { it.key }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpen(item.key) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                        item.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        tr("About VEXON MUSIC"),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        tr("Version 3.0.4 • Developed by Rakesh Saha Likhon"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProfileCountCard(
    icon: ImageVector,
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                String.format(Locale.US, "%,d", count),
                fontFamily = OutfitFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


// ---------------------------------------------------------------------------
// Vexon Coin (v2.6.0, feature 399): earn 1 coin per minute played,
// spend on cosmetic accents / widget styles. No real money, no ads.
// ---------------------------------------------------------------------------

private data class CoinItem(
    val id: String,
    val title: String,
    val cost: Long,
    val swatch: Color,
    val apply: (com.likhon.totomusic.data.Settings) -> com.likhon.totomusic.data.Settings
)

private val coinItems = listOf(
    CoinItem("accent_violet", "Violet accent", 30, Color(0xFF8B5CF6)) {
        it.copy(accentColor = 0xFF8B5CF6)
    },
    CoinItem("accent_teal", "Teal accent", 30, Color(0xFF0F766E)) {
        it.copy(accentColor = 0xFF0F766E)
    },
    CoinItem("accent_amber", "Amber accent", 50, Color(0xFFD97706)) {
        it.copy(accentColor = 0xFFD97706)
    },
    CoinItem("accent_pink", "Pookie pink accent", 50, Color(0xFFEC4899)) {
        it.copy(accentColor = 0xFFEC4899)
    },
    CoinItem("widget_ghost", "Ghost Red widget", 80, Color(0xFFD0021A)) {
        it.copy(widgetStyle = com.likhon.totomusic.data.WidgetStyle.GHOST_RED)
    },
    CoinItem("widget_minimal", "Minimal widget", 80, Color(0xFF3F3F46)) {
        it.copy(widgetStyle = com.likhon.totomusic.data.WidgetStyle.MINIMAL)
    },
    CoinItem("accent_gold", "Gold accent", 150, Color(0xFFB8860B)) {
        it.copy(accentColor = 0xFFB8860B)
    }
)

@Composable
private fun VexonCoinShop(viewModel: TotoViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val unlocked = remember(settings.unlockedCosmetics) {
        settings.unlockedCosmetics.split(",").map { it.trim() }
            .filter { it.isNotEmpty() }.toSet()
    }
    var message by remember { mutableStateOf("") }

    Column {
        SectionTitle("VEXON COIN")
        Spacer(Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "🪙 ${settings.vexonCoins} coins",
                    fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Earn 1 coin for every minute you listen. " +
                        "Spend coins on theme accents and widget styles. " +
                        "No real money, no ads.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        coinItems.forEach { item ->
            val owned = item.id in unlocked
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.swatch)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (owned) "Unlocked" else "🪙 ${item.cost} coins",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        if (owned) {
                            viewModel.updateSettings { item.apply(it) }
                            if (item.id.startsWith("widget_")) {
                                com.likhon.totomusic.widget.WidgetUpdater.setStyle(
                                    context,
                                    if (item.id == "widget_ghost") "GHOST_RED" else "MINIMAL"
                                )
                            }
                            message = "${item.title} applied."
                        } else if (settings.vexonCoins >= item.cost) {
                            viewModel.updateSettings { current ->
                                item.apply(
                                    current.copy(
                                        vexonCoins = current.vexonCoins - item.cost,
                                        unlockedCosmetics = (
                                            unlocked + item.id
                                        ).joinToString(",")
                                    )
                                )
                            }
                            if (item.id.startsWith("widget_")) {
                                com.likhon.totomusic.widget.WidgetUpdater.setStyle(
                                    context,
                                    if (item.id == "widget_ghost") "GHOST_RED" else "MINIMAL"
                                )
                            }
                            message = "${item.title} unlocked and applied!"
                        } else {
                            message = "Need ${item.cost - settings.vexonCoins} more coins — keep listening!"
                        }
                    }
                ) {
                    Text(if (owned) "Apply" else "Unlock")
                }
            }
        }
        if (message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
