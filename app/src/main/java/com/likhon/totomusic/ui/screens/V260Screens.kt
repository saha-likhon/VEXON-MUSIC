package com.likhon.totomusic.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.ui.TotoViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

// ---------------------------------------------------------------------------
// QR playlist share (v2.6.0, feature 135)
// Payload is plain JSON text: playlist name + track titles/artists only.
// No audio, no copyrighted content. Import matches against the local library.
// ---------------------------------------------------------------------------

private const val QR_MAX_TRACKS = 60

fun playlistPayload(name: String, songs: List<Song>): String {
    val tracks = JSONArray()
    songs.take(QR_MAX_TRACKS).forEach { song ->
        tracks.put(JSONArray().put(song.title).put(song.artist))
    }
    return JSONObject()
        .put("app", "vexon")
        .put("type", "playlist")
        .put("name", name)
        .put("tracks", tracks)
        .toString()
}

fun qrBitmap(payload: String, size: Int = 720): Bitmap? = try {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) for (y in 0 until size) {
        bitmap.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
    }
    bitmap
} catch (e: Exception) {
    null
}

fun decodeQrBitmap(bitmap: Bitmap): String? = try {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source))).text
} catch (e: Exception) {
    null
}

/** Returns (matched, total) or null when payload is not a Vexon playlist. */
fun importPlaylistPayload(
    viewModel: TotoViewModel,
    payload: String,
    library: List<Song>
): Pair<Int, Int>? {
    val json = try {
        JSONObject(payload.trim())
    } catch (e: Exception) {
        return null
    }
    if (json.optString("app") != "vexon" || json.optString("type") != "playlist") return null
    val name = json.optString("name").ifBlank { "Imported playlist" }
    val tracks = json.optJSONArray("tracks") ?: return null
    val byKey = library.associateBy { "${it.title.lowercase()}|${it.artist.lowercase()}" }
    val byTitle = library.groupBy { it.title.lowercase() }
    val matched = mutableListOf<Song>()
    for (i in 0 until tracks.length()) {
        val pair = tracks.optJSONArray(i) ?: continue
        val title = pair.optString(0)
        val artist = pair.optString(1)
        val song = byKey["${title.lowercase()}|${artist.lowercase()}"]
            ?: byTitle[title.lowercase()]?.firstOrNull()
        if (song != null && matched.none { it.id == song.id }) matched.add(song)
    }
    if (matched.isNotEmpty()) viewModel.createPlaylistWithSongs(name, matched)
    return matched.size to tracks.length()
}

@Composable
fun QrShareScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val playlists by viewModel.playlists.collectAsState()
    val playlistSongs by viewModel.playlistSongs.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val library by viewModel.songs.collectAsState()
    var selectedId by remember { mutableStateOf<Long?>(null) } // null = Favourites
    var pasteText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }

    val selectedName: String
    val selectedSongs: List<Song>
    if (selectedId == null) {
        selectedName = "Favourites"
        selectedSongs = favorites
    } else {
        selectedName = playlists.firstOrNull { it.id == selectedId }?.name ?: "Playlist"
        selectedSongs = playlistSongs[selectedId] ?: emptyList()
    }
    val payload = remember(selectedName, selectedSongs) {
        if (selectedSongs.isEmpty()) "" else playlistPayload(selectedName, selectedSongs)
    }
    val qr = remember(payload) { if (payload.isEmpty()) null else qrBitmap(payload) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bitmap = try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
        val text = bitmap?.let { decodeQrBitmap(it) }
        status = when {
            text == null -> "No QR code found in that image."
            else -> {
                val result = importPlaylistPayload(viewModel, text, library)
                if (result == null) "That QR is not a Vexon playlist."
                else "Imported ${result.first} of ${result.second} songs into a new playlist."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Filled.QrCode2, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "QR Playlist Share",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "Share a playlist as a QR image. Only song names travel — " +
                    "the other phone matches them against its own library.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedId == null,
                    onClick = { selectedId = null },
                    label = { Text("Favourites (${favorites.size})") }
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { playlist ->
                    val count = playlistSongs[playlist.id]?.size ?: 0
                    FilterChip(
                        selected = selectedId == playlist.id,
                        onClick = { selectedId = playlist.id },
                        label = { Text("${playlist.name} ($count)") }
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        selectedName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${selectedSongs.size} songs" +
                            if (selectedSongs.size > QR_MAX_TRACKS)
                                " • QR carries first $QR_MAX_TRACKS" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    if (qr != null) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(16.dp))
                                .background(Color.White).padding(12.dp)
                        ) {
                            Image(
                                bitmap = qr.asImageBitmap(),
                                contentDescription = "Playlist QR code",
                                modifier = Modifier.size(240.dp)
                            )
                        }
                    } else {
                        Text("Add songs to this playlist first.")
                    }
                }
            }
        }
        if (qr != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { shareQrImage(context, qr, selectedName) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Share QR image")
                    }
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(
                                Context.CLIPBOARD_SERVICE
                            ) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Vexon playlist", payload)
                            )
                            status = "Payload copied. Paste it in Vexon on another phone."
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Copy payload")
                    }
                }
            }
        }
        item {
            Text(
                "Import a playlist",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pasteText,
                onValueChange = { pasteText = it },
                label = { Text("Paste playlist payload") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val result = importPlaylistPayload(viewModel, pasteText, library)
                        status = if (result == null) {
                            "That text is not a Vexon playlist payload."
                        } else {
                            "Imported ${result.first} of ${result.second} songs " +
                                "into a new playlist."
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Import pasted") }
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) { Text("Scan from image") }
            }
            if (status.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun shareQrImage(context: Context, bitmap: Bitmap, name: String) {
    try {
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val file = File(dir, "vexon-qr-${name.replace(Regex("[^A-Za-z0-9]+"), "-")}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My VEXON MUSIC playlist: $name")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share playlist QR"))
    } catch (e: Exception) {
        // Share target unavailable; nothing else to do.
    }
}

// ---------------------------------------------------------------------------
// Offline / Travel Pack (v2.6.0, feature 246)
// ---------------------------------------------------------------------------

@Composable
fun OfflinePackScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val playlists by viewModel.playlists.collectAsState()
    val playlistSongs by viewModel.playlistSongs.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val recent by viewModel.recentSongs.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val sources = remember(settings.offlinePackSources) {
        settings.offlinePackSources.split(",").map { it.trim() }
            .filter { it.isNotEmpty() }.toSet()
    }
    fun toggleSource(key: String, on: Boolean) {
        val next = if (on) sources + key else sources - key
        viewModel.updateSettings { it.copy(offlinePackSources = next.joinToString(",")) }
    }

    val packSongs = remember(sources, favorites, recent, playlistSongs) {
        val seen = mutableSetOf<Long>()
        val out = mutableListOf<Song>()
        fun addAll(songs: List<Song>) {
            songs.forEach { if (seen.add(it.id)) out.add(it) }
        }
        if ("FAV" in sources) addAll(favorites)
        if ("RECENT" in sources) addAll(recent)
        sources.filter { it.startsWith("PL:") }.forEach { key ->
            val id = key.removePrefix("PL:").toLongOrNull()
            if (id != null) addAll(playlistSongs[id] ?: emptyList())
        }
        out
    }
    val totalDurationMs = packSongs.sumOf { it.durationMs }
    val totalSizeBytes = packSongs.sumOf { it.sizeBytes }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Icon(Icons.Filled.Luggage, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Offline Pack",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (settings.offlinePackPinned) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                "Pack your trip songs in one place. " +
                    "Everything is already on your phone, so it plays fully offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "${packSongs.size} songs • ${formatDuration(totalDurationMs)} • " +
                            formatSize(totalSizeBytes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.play(packSongs, 0, shuffle = false) },
                            enabled = packSongs.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play pack")
                        }
                        OutlinedButton(
                            onClick = { viewModel.play(packSongs, 0, shuffle = true) },
                            enabled = packSongs.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(offlinePackPinned = !it.offlinePackPinned)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (settings.offlinePackPinned) "Pinned — tap to unpin"
                            else "Pin this pack"
                        )
                    }
                }
            }
        }
        item {
            Text(
                "Pack includes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            PackSourceRow(
                "Favourites", "${favorites.size} songs",
                checked = "FAV" in sources
            ) { toggleSource("FAV", it) }
            PackSourceRow(
                "Recently played", "${recent.size} songs",
                checked = "RECENT" in sources
            ) { toggleSource("RECENT", it) }
        }
        items(playlists, key = { it.id }) { playlist ->
            val count = playlistSongs[playlist.id]?.size ?: 0
            PackSourceRow(
                playlist.name, "$count songs",
                checked = "PL:${playlist.id}" in sources
            ) { toggleSource("PL:${playlist.id}", it) }
        }
        item {
            Text(
                "In the pack",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (packSongs.isEmpty()) {
            item {
                Text(
                    "Nothing yet — tick Favourites, Recently played or a playlist above.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(packSongs.take(100), key = { it.id }) { song ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        viewModel.play(packSongs, packSongs.indexOf(song).coerceAtLeast(0))
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Text(
                    formatDuration(song.durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun PackSourceRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0L -> "size unknown"
    bytes >= 1_000_000_000L -> String.format(Locale.US, "%.2f GB", bytes / 1e9)
    bytes >= 1_000_000L -> String.format(Locale.US, "%.0f MB", bytes / 1e6)
    else -> String.format(Locale.US, "%.0f KB", bytes / 1e3)
}
