package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.rememberArtPalette
import com.likhon.totomusic.ui.theme.TotoColors

/** Dynamic Album Art & Theme settings + live preview from the current song. */
@Composable
fun DynamicArtScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val state by viewModel.playerState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val song = songs.firstOrNull { it.id == state.currentSongId } ?: songs.firstOrNull()
    val palette = rememberArtPalette(song?.artworkUri, settings.dynamicArtTheme)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        BackHeader("Dynamic Album Art", "Colours drawn from your artwork", onBack)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Dynamic theme"), fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium)
                Text(tr("Now Playing adapts to each song's artwork. Signature Vexon red stays."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = settings.dynamicArtTheme,
                onCheckedChange = { on ->
                    viewModel.updateSettings { it.copy(dynamicArtTheme = on) }
                }
            )
        }
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(palette.vibrant.copy(alpha = 0.85f),
                            palette.dominant.copy(alpha = 0.7f), TotoColors.NearBlack)
                    )
                ).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (song != null) {
                    ArtworkImage(uri = song.artworkUri, size = 170.dp, corner = 24.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(song.title, color = Color.White, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(song.artist, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                } else {
                    Text(tr("Play a song to preview its colours"), color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(tr("Extracted palette"), fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row {
            listOf("Dominant" to palette.dominant, "Vibrant" to palette.vibrant,
                "Muted" to palette.muted).forEach { (label, color) ->
                Column(
                    Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.height(6.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            tr("Palettes are extracted on-device from album artwork and cached. ") +
                "Text stays white-on-dark for readability in every theme.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
