package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.app.Activity
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.likhon.totomusic.R
import com.likhon.totomusic.data.DEVELOPER_FACEBOOK_URL
import com.likhon.totomusic.data.DEVELOPER_PORTFOLIO_URL
import com.likhon.totomusic.data.Settings
import com.likhon.totomusic.data.VEXON_RELEASES_URL
import com.likhon.totomusic.data.hashPin
import com.likhon.totomusic.data.saveProfilePhoto
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.SectionTitle
import com.likhon.totomusic.ui.components.formatBytes
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Facebook-style blue verified badge. */
@Composable
fun VerifiedBadge(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        // scalloped seal
        val path = Path()
        val points = 12
        for (i in 0 until points * 2) {
            val angle = Math.PI * i / points
            val rad = if (i % 2 == 0) r else r * 0.86f
            val x = c.x + (rad * kotlin.math.cos(angle)).toFloat()
            val y = c.y + (rad * kotlin.math.sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, Color(0xFF1877F2))
        // white check
        val check = Path().apply {
            moveTo(c.x - r * 0.45f, c.y + r * 0.02f)
            lineTo(c.x - r * 0.12f, c.y + r * 0.36f)
            lineTo(c.x + r * 0.5f, c.y - r * 0.36f)
        }
        drawPath(check, Color.White, style = Stroke(width = r * 0.26f, cap = StrokeCap.Round))
    }
}

@Composable
fun ProfileAvatar(settings: Settings, size: Dp = 56.dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Box(
        modifier = modifier.size(size).clip(CircleShape)
            .background(TotoColors.Violet),
        contentAlignment = Alignment.Center
    ) {
        if (settings.profilePhotoPath.isNotBlank() && File(settings.profilePhotoPath).exists()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(File(settings.profilePhotoPath)).size(256).build(),
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (settings.profileName.isNotBlank()) {
            Text(
                settings.profileName.trim().first().uppercase(),
                color = Color.White, fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )
        } else {
            Image(
                painter = painterResource(R.drawable.toto_icon),
                contentDescription = "Vexon ghost",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun Settings.hasVerifiedProfile(): Boolean =
    profileName.isNotBlank() && profilePhotoPath.isNotBlank()

@Composable
fun EditProfileDialog(
    viewModel: TotoViewModel,
    onDismiss: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    var name by remember { mutableStateOf(settings.profileName) }
    var photoPath by remember { mutableStateOf(settings.profilePhotoPath) }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            saving = true
            Thread {
                val saved = saveProfilePhoto(context, uri)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (saved != null) photoPath = saved
                    saving = false
                }
            }.start()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (settings.profileName.isBlank()) "Create your profile" else "Edit profile") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    ProfileAvatar(
                        settings.copy(profileName = name, profilePhotoPath = photoPath),
                        size = 96.dp
                    )
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape)
                            .background(TotoColors.Violet)
                            .clickable { picker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoCamera, null, tint = Color.White,
                            modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { picker.launch("image/*") }) {
                    Text(if (saving) "Saving photo…" else "Choose profile picture")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(40) },
                    label = { Text(tr("Your name")) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VerifiedBadge(18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("Add your name + picture and get the blue verified badge — just like Facebook."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && !saving,
                onClick = {
                    viewModel.updateSettings {
                        it.copy(profileName = name.trim(), profilePhotoPath = photoPath)
                    }
                    onDismiss()
                }
            ) { Text(tr("Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } }
    )
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

/** Orbit-style About card, VEXON red. */
@Composable
fun AboutCard() {
    val context = LocalContext.current
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "3.0.4"
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("ABOUT"), fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(8.dp).clip(CircleShape).background(TotoColors.Violet))
        }
        Spacer(Modifier.height(10.dp))
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17171A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.toto_icon),
                        contentDescription = "VEXON MUSIC",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("VEXON MUSIC"), color = Color.White, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium)
                        Text(tr("Made for offline listening."), color = Color(0xFFA1A1AA),
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Version $version", color = Color(0xFFA1A1AA),
                        style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider(color = Color(0xFF2A2A2E))
                AboutActionRow(
                    icon = { Icon(Icons.Filled.Download, null, tint = Color.White) },
                    title = tr("Check for updates"), subtitle = "Version $version"
                ) { openUrl(context, VEXON_RELEASES_URL) }
                HorizontalDivider(color = Color(0xFF2A2A2E))
                AboutActionRow(
                    icon = { Icon(Icons.Filled.Campaign, null, tint = Color.White) },
                    title = tr("Announcements"), subtitle = tr("Community updates & notices")
                ) { openUrl(context, DEVELOPER_FACEBOOK_URL) }
                HorizontalDivider(color = Color(0xFF2A2A2E))
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { openUrl(context, DEVELOPER_PORTFOLIO_URL) }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Person, null, tint = Color.White,
                        modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("About Developer"), color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge)
                        Text(tr("Developed by: Rakesh Saha Likhon"),
                            color = Color(0xFFA1A1AA),
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Box(
                        Modifier.size(42.dp).clip(CircleShape)
                            .background(Color(0xFF2A2A2E))
                            .clickable { openUrl(context, DEVELOPER_FACEBOOK_URL) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("f", color = Color.White, fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.size(42.dp).clip(CircleShape)
                            .background(Color(0xFF2A2A2E))
                            .clickable { openUrl(context, DEVELOPER_PORTFOLIO_URL) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("↗", color = Color.White, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onCheck: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, color = Color(0xFFA1A1AA),
                style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = onCheck,
            colors = ButtonDefaults.buttonColors(containerColor = TotoColors.Violet),
            shape = RoundedCornerShape(50)
        ) { Text(tr("Check"), color = Color.White, fontWeight = FontWeight.Bold) }
    }
}

/** Storage Manager — view-only sizes + cache clear. Never deletes songs. */
@Composable
fun StorageManagerScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val songs by viewModel.allSongs.collectAsState()
    val context = LocalContext.current
    var cacheBytes by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) { dirSize(context.cacheDir) }
    }
    val total = remember(songs) { songs.sumOf { it.sizeBytes } }
    val folders = remember(songs) {
        songs.groupBy { it.folderName.ifBlank { "Unknown folder" } }
            .map { (name, list) -> Triple(name, list.size, list.sumOf { it.sizeBytes }) }
            .sortedByDescending { it.third }
    }
    val largest = remember(songs) { songs.sortedByDescending { it.sizeBytes }.take(15) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
            Column {
                Text(tr("Storage Manager"), fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold)
                Text(tr("Your music on this phone"), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(tr("TOTAL MUSIC"), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatBytes(total), fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text("${songs.size} songs • ${folders.size} folders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("App cache"), fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyLarge)
                                Text(formatBytes(cacheBytes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = {
                                Thread {
                                    clearDir(context.cacheDir)
                                    val size = dirSize(context.cacheDir)
                                    android.os.Handler(android.os.Looper.getMainLooper())
                                        .post { cacheBytes = size }
                                }.start()
                            }) {
                                Icon(Icons.Filled.Delete, null)
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Clear cache"))
                            }
                        }
                    }
                }
            }
            item { SectionTitle("BY FOLDER") }
            items(folders, key = { it.first }) { (name, count, bytes) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Folder, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge)
                        Text("$count songs", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(formatBytes(bytes), fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold)
                }
            }
            item { SectionTitle("LARGEST SONGS") }
            items(largest, key = { it.id }) { song ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(song.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyLarge)
                        Text("${song.artist} • ${song.folderName}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(formatBytes(song.sizeBytes), fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            item {
                Text(
                    tr("Storage Manager never deletes your songs — it only shows sizes and can clear the app cache."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun dirSize(dir: File?): Long =
    dir?.walkBottomUp()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

private fun clearDir(dir: File?) {
    dir?.listFiles()?.forEach { if (it.isDirectory) clearDir(it); it.delete() }
}

/** PIN pad used for app-lock unlock and PIN setup. */
@Composable
fun PinPad(
    title: String,
    subtitle: String,
    onComplete: (String) -> Unit,
    error: String = ""
) {
    var pin by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (title.isNotBlank()) {
        Image(
            painter = painterResource(R.drawable.toto_icon),
            contentDescription = "Vexon ghost",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(96.dp).clip(CircleShape)
        )
        Spacer(Modifier.height(18.dp))
        }
        Text(title, fontFamily = OutfitFontFamily,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { i ->
                Box(
                    Modifier.size(16.dp).clip(CircleShape)
                        .background(
                            if (i < pin.length) TotoColors.Violet
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(26.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    Box(
                        Modifier.size(72.dp).clip(CircleShape)
                            .background(
                                if (key.isEmpty()) Color.Transparent
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable(enabled = key.isNotEmpty()) {
                                when (key) {
                                    "⌫" -> pin = pin.dropLast(1)
                                    else -> if (pin.length < 4) {
                                        pin += key
                                        if (pin.length == 4) {
                                            val done = pin; pin = ""
                                            onComplete(done)
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(key, fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/** Full-screen lock gate. PIN always works; biometric is a shortcut. */
@Composable
fun AppLockGate(settings: Settings, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    var error by remember { mutableStateOf("") }
    var triedBiometric by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (settings.biometricEnabled && !triedBiometric &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        ) {
            triedBiometric = true
            val activity = context as? Activity ?: return@LaunchedEffect
            runCatching {
                val manager = activity.getSystemService(BiometricManager::class.java)
                val can = manager?.canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
                ) == BiometricManager.BIOMETRIC_SUCCESS
                if (!can) return@LaunchedEffect
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle("Unlock VEXON MUSIC")
                    .setSubtitle("Use fingerprint or face")
                    .setNegativeButton("Use PIN", activity.mainExecutor) { _, _ -> }
                    .build()
                prompt.authenticate(
                    CancellationSignal(), activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(
                            result: BiometricPrompt.AuthenticationResult?
                        ) { onUnlocked() }
                    }
                )
            }
        }
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        PinPad(
            title = tr("VEXON MUSIC is locked"),
            subtitle = tr("Enter your 4-digit PIN"),
            error = error,
            onComplete = { pin ->
                if (hashPin(pin) == settings.appLockPinHash) onUnlocked()
                else error = "Wrong PIN — try again"
            }
        )
        Icon(
            Icons.Filled.Lock, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp)
        )
    }
}
