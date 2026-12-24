package com.likhon.totomusic.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.GlyphVisualizer
import com.likhon.totomusic.ui.theme.OutfitFontFamily

private data class ExploreFeature(
    val key: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val start: Color,
    val end: Color
)

/**
 * Explore (v2.5.0 redesign): tidy equal-size cards in a 2-column grid.
 * Card colours are fully saturated deep gradients (not pastel tints), so
 * white titles/descriptions stay readable in BOTH light and dark mode.
 * Descriptions are short, max 2 lines, never clipped.
 */
@Composable
fun ExploreScreen(viewModel: TotoViewModel, onOpen: (String) -> Unit) {
    val songs by viewModel.songs.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val events by viewModel.events.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val features = listOf(
        ExploreFeature(
            "AIDJ", "AI DJ",
            "An offline queue from your plays and favourites.",
            Icons.Filled.AutoAwesome, Color(0xFFB00020), Color(0xFFE63A1E)
        ),
        ExploreFeature(
            "MOOD", "MoodSync",
            "Playlists that match how your day feels.",
            Icons.Filled.Mood, Color(0xFFB45309), Color(0xFFD97706)
        ),
        ExploreFeature(
            "DNA", "Music DNA",
            "The artists and habits that make your taste yours.",
            Icons.Filled.Fingerprint, Color(0xFF6D28D9), Color(0xFF4338CA)
        ),
        ExploreFeature(
            "VISUALIZER", "Visualizer",
            "Dot visuals that dance with the current track.",
            Icons.Filled.GraphicEq, Color(0xFF0F766E), Color(0xFF0369A1)
        ),
        ExploreFeature(
            "DYNAMIC", "Dynamic Art Theme",
            "Colours pulled from the album art you play.",
            Icons.Filled.Palette, Color(0xFFBE185D), Color(0xFF9D174D)
        ),
        ExploreFeature(
            "POMODORO", "Pomodoro Focus",
            "25 minutes of focus with music, then a break.",
            Icons.Filled.Timer, Color(0xFF991B1B), Color(0xFFC2410C)
        ),
        ExploreFeature(
            "QRSHARE", "QR Playlist Share",
            "Share a playlist as a QR code image.",
            Icons.Filled.QrCode2, Color(0xFF0F766E), Color(0xFF065F46)
        ),
        ExploreFeature(
            "OFFLINEPACK", "Offline Pack",
            "Travel pack: favourites and playlists in one place.",
            Icons.Filled.Luggage, Color(0xFF9A3412), Color(0xFFB45309)
        ),
        ExploreFeature(
            "GHOSTWAKE", "Ghost Wake",
            "Wake up to a song, fading in gently.",
            Icons.Filled.Alarm, Color(0xFF1E3A8A), Color(0xFF6D28D9)
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Explore",
                style = MaterialTheme.typography.displaySmall,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            if (settings.batterySaver) {
                Text(
                    text = "🔋 Battery Saver ON — effects reduced",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                text = "New ways to hear the music already on your phone.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            GlyphVisualizer(
                isPlaying = playerState.isPlaying,
                columns = 28,
                rows = 5,
                modifier = Modifier.fillMaxWidth().height(30.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${songs.size} songs  •  ${favorites.size} favourites  •  ${events.size} listening sessions recorded",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }

        val rows = features.chunked(2)
        items(rows.size) { rowIndex ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                rows[rowIndex].forEach { feature ->
                    ExploreCard(
                        feature = feature,
                        modifier = Modifier.weight(1f)
                    ) { onOpen(feature.key) }
                }
                if (rows[rowIndex].size == 1) Spacer(Modifier.weight(1f))
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun ExploreCard(
    feature: ExploreFeature,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .height(168.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(feature.start, feature.end)))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = feature.title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 23.sp,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = feature.description,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
