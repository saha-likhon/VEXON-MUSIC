package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.R
import com.likhon.totomusic.data.DockStyle
import com.likhon.totomusic.data.EqPreset
import com.likhon.totomusic.data.MiniArtStyle
import com.likhon.totomusic.data.NowPlayingStyle
import com.likhon.totomusic.data.Settings
import com.likhon.totomusic.data.ThemeMode
import com.likhon.totomusic.data.WidgetShowcase
import com.likhon.totomusic.data.WidgetStyle
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.formatBytes
import com.likhon.totomusic.data.hashPin
import com.likhon.totomusic.data.scheduleSongOfDay
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// NOTE: placeholder repository — update when the real VEXON MUSIC repo exists.
private const val VEXON_RELEASES_URL_LOCAL =
    "https://github.com/saha-likhon/VEXON-MUSIC/releases"

private val ACCENT_SWATCHES: List<Pair<String, Long>> = listOf(
    "Vexon Red" to 0xFFD0021A,
    "Violet" to 0xFF8B5CF6,
    "Pink" to 0xFFEC4899,
    "Rose" to 0xFFF43F5E,
    "Orange" to 0xFFF97316,
    "Amber" to 0xFFF59E0B,
    "Green" to 0xFF22C55E,
    "Teal" to 0xFF14B8A6,
    "Sky" to 0xFF0EA5E9,
    "Blue" to 0xFF3B82F6,
    "Indigo" to 0xFF6366F1
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: TotoViewModel,
    onBack: () -> Unit,
    onOpenStorage: () -> Unit = {},
    onOpenPomodoro: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsState()
    val songs by viewModel.songs.collectAsState()
    val allSongs by viewModel.allSongs.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val context = LocalContext.current

    fun update(transform: (Settings) -> Settings) = viewModel.updateSettings(transform)
    var expandedGroup by remember { mutableStateOf("Vexon Lab") }
    var showExcludedFolders by remember { mutableStateOf(false) }
    var pinSetupStep by remember { mutableStateOf(0) } // 0 off, 1 enter, 2 confirm
    var firstPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    val btPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    var cacheBytes by remember { mutableStateOf(directorySize(context.cacheDir)) }
    var updateStatus by remember { mutableStateOf("") }
    var checkingUpdate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val micPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) update { it.copy(clapToPlay = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        BackHeader(title = tr("Settings"), subtitle = tr("Make Vexon yours"), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            // ------------------------------------------------ Vexon Lab (v2.4.0)
            SettingsGroup(
                title = "Vexon Lab",
                icon = Icons.Filled.AutoAwesome,
                expanded = expandedGroup == "Vexon Lab",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Vexon Lab") "" else "Vexon Lab"
                }
            ) {

                Text(tr("Font style"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        com.likhon.totomusic.data.FontStyleChoice.HIND_SILIGURI to "Hind Siliguri",
                        com.likhon.totomusic.data.FontStyleChoice.OUTFIT to "Outfit",
                        com.likhon.totomusic.data.FontStyleChoice.SYSTEM to tr("System"),
                        com.likhon.totomusic.data.FontStyleChoice.SERIF to "Serif",
                        com.likhon.totomusic.data.FontStyleChoice.MONOSPACE to "Mono"
                    ).forEach { (choice, label) ->
                        FilterChip(
                            selected = settings.fontStyle == choice,
                            onClick = { update { it.copy(fontStyle = choice) } },
                            label = { Text(label) }
                        )
                    }
                }
                ToggleRow(
                    title = tr("Shake to next song"),
                    subtitle = tr("Shake phone while playing to skip"),
                    checked = settings.shakeToNext
                ) { value -> update { it.copy(shakeToNext = value) } }
                ToggleRow(
                    title = tr("Intro skip"),
                    subtitle = tr("Skip silence at the start of songs"),
                    checked = settings.introSkip
                ) { value -> update { it.copy(introSkip = value) } }
                Spacer(Modifier.height(10.dp))
                EqProfilesSection(viewModel)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onOpenPomodoro) {
                    Text(tr("Open Pomodoro Focus"))
                }
            }

            // ------------------------------------------------ Playback
            SettingsGroup(
                title = tr("Playback"),
                icon = Icons.Filled.PlayArrow,
                expanded = expandedGroup == "Playback",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Playback") "" else "Playback"
                }
            ) {
                ToggleRow(
                    title = tr("Gapless playback"),
                    subtitle = tr("No silence between tracks"),
                    checked = settings.gapless
                ) { value -> update { it.copy(gapless = value) } }





                ToggleRow(
                    title = tr("Resume last queue"),
                    subtitle = tr("Pick up where you left off"),
                    checked = settings.resumeLast
                ) { value -> update { it.copy(resumeLast = value) } }
                ToggleRow(
                    title = "Lock screen player",
                    subtitle = "Album art, title and controls on lock screen & notification",
                    checked = settings.lockScreenPlayer
                ) { value -> update { it.copy(lockScreenPlayer = value) } }
                ToggleRow(
                    title = "Headphone unplug auto-pause",
                    subtitle = "Pause when wired/Bluetooth headphones disconnect",
                    checked = settings.headphoneUnplugPause
                ) { value -> update { it.copy(headphoneUnplugPause = value) } }
                ToggleRow(
                    title = "Headphone plug auto-play",
                    subtitle = "Resume when headphones reconnect (only if unplug paused it)",
                    checked = settings.headphonePlugPlay
                ) { value -> update { it.copy(headphonePlugPlay = value) } }
                ToggleRow(
                    title = tr("Keep playing with other apps' sound"),
                    subtitle = tr("Music keeps playing when Facebook, YouTube or another player plays audio"),
                    checked = settings.keepPlayingWithOtherApps
                ) { value -> update { it.copy(keepPlayingWithOtherApps = value) } }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("Seek step"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr("Double-tap and ± buttons jump by this much"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15).forEach { seconds ->
                        FilterChip(
                            selected = settings.seekStepSeconds == seconds,
                            onClick = { update { it.copy(seekStepSeconds = seconds) } },
                            label = { Text("${seconds}s") }
                        )
                    }
                }
                ToggleRow(
                    title = tr("Volume button long-press skip"),
                    subtitle = tr("Hold volume up/down to skip next/previous while Vexon is open. Short taps still change volume."),
                    checked = settings.volumeLongPressSkip
                ) { value -> update { it.copy(volumeLongPressSkip = value) } }
                ToggleRow(
                    title = "Battery Saver Mode",
                    subtitle = if (settings.batterySaver)
                        "ON — animations, visualizer effects and artwork processing reduced"
                    else "Reduce animations and artwork processing to save battery",
                    checked = settings.batterySaver
                ) { value -> update { it.copy(batterySaver = value) } }
                if (settings.batterySaver) {
                    Text(
                        text = "🔋 Battery Saver is ON",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = tr("Default speed"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                        FilterChip(
                            selected = settings.defaultSpeed == speed,
                            onClick = { update { it.copy(defaultSpeed = speed) } },
                            label = {
                                Text(
                                    if (speed == 1f) "1×"
                                    else "${speed.toString().trimEnd('0').trimEnd('.')}×"
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("Equalizer"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.eqPreset == preset,
                            onClick = { update { it.copy(eqPreset = preset) } },
                            label = { Text(preset.name.lowercase(Locale.US).replaceFirstChar { c -> c.uppercase() }) }
                        )
                    }
                }

                val bandLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
                bandLabels.forEachIndexed { index, label ->
                    val bandValue = settings.eqBands.getOrElse(index) { 0 }
                    SliderRow(
                        title = label,
                        valueLabel = "${if (bandValue > 0) "+" else ""}${bandValue / 100} dB",
                        value = bandValue.toFloat(),
                        valueRange = -1500f..1500f,
                        steps = 29,
                        onValueChange = { value ->
                            update { current ->
                                val bands = current.eqBands.toMutableList()
                                while (bands.size < 5) bands.add(0)
                                bands[index] = (value / 100f).roundToInt() * 100
                                current.copy(
                                    eqBands = bands.take(5),
                                    eqPreset = EqPreset.CUSTOM
                                )
                            }
                        }
                    )
                }
            }

            // ------------------------------------------------ Controls & docking
            SettingsGroup(
                title = tr("Controls & docking"),
                icon = Icons.Filled.Tune,
                expanded = expandedGroup == "Controls",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Controls") "" else "Controls"
                }
            ) {
                Text(
                    text = tr("Mini player style"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.dockStyle == DockStyle.FLOATING,
                        onClick = { update { it.copy(dockStyle = DockStyle.FLOATING) } },
                        label = { Text(tr("Floating capsule")) }
                    )
                    FilterChip(
                        selected = settings.dockStyle == DockStyle.DOCKED,
                        onClick = { update { it.copy(dockStyle = DockStyle.DOCKED) } },
                        label = { Text(tr("Docked bar")) }
                    )
                }
                ToggleRow(
                    title = tr("Snappy swipe"),
                    subtitle = tr("Swipe the mini player to skip tracks"),
                    checked = settings.snappySwipe
                ) { value -> update { it.copy(snappySwipe = value) } }
                ToggleRow(
                    title = tr("Haptics"),
                    subtitle = tr("Tiny buzz on skips and taps"),
                    checked = settings.haptics
                ) { value -> update { it.copy(haptics = value) } }
                ToggleRow(
                    title = "Pocket Mode",
                    subtitle = "Phone in pocket locks touches while music keeps playing",
                    checked = settings.pocketMode
                ) { value -> update { it.copy(pocketMode = value) } }
            }

            // ------------------------------------------------ Appearance
            SettingsGroup(
                title = tr("Appearance"),
                icon = Icons.Filled.Palette,
                expanded = expandedGroup == "Appearance",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Appearance") "" else "Appearance"
                }
            ) {
                Text(
                    text = tr("Theme"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeMode.LIGHT to "Light (default)",
                        ThemeMode.DARK to "Dark"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { update { it.copy(themeMode = mode) } },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr("Accent colour"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ACCENT_SWATCHES.forEach { (name, argb) ->
                        val selected = settings.accentColor == argb
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { update { it.copy(accentColor = argb) } },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "$name selected",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr("Mini player artwork"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.miniArtStyle == MiniArtStyle.VINYL,
                        onClick = { update { it.copy(miniArtStyle = MiniArtStyle.VINYL) } },
                        label = { Text(tr("Spinning vinyl")) }
                    )
                    FilterChip(
                        selected = settings.miniArtStyle == MiniArtStyle.ALBUM_ART,
                        onClick = { update { it.copy(miniArtStyle = MiniArtStyle.ALBUM_ART) } },
                        label = { Text(tr("Album art")) }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr("Now playing style"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.nowPlayingStyle == NowPlayingStyle.CIRCLE,
                        onClick = {
                            update { it.copy(nowPlayingStyle = NowPlayingStyle.CIRCLE) }
                        },
                        label = { Text(tr("Circle vinyl")) }
                    )
                    FilterChip(
                        selected = settings.nowPlayingStyle == NowPlayingStyle.BOXY,
                        onClick = {
                            update { it.copy(nowPlayingStyle = NowPlayingStyle.BOXY) }
                        },
                        label = { Text(tr("Boxy card")) }
                    )
                    FilterChip(
                        selected = settings.nowPlayingStyle == NowPlayingStyle.VINYL_RING,
                        onClick = {
                            update {
                                it.copy(
                                    nowPlayingStyle = NowPlayingStyle.VINYL_RING,
                                    cassetteMode = false,
                                    pookieMode = false,
                                    spiderMode = false
                                )
                            }
                        },
                        label = { Text(tr("Vinyl ring")) }
                    )
                }
            }

            // ------------------------------------------------ Customization
            SettingsGroup(
                title = tr("Customization"),
                icon = Icons.Filled.Widgets,
                expanded = expandedGroup == "Customization",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Customization") "" else "Customization"
                }
            ) {
                ToggleRow(
                    title = "Cassette Mode",
                    subtitle = "Retro cassette player with spinning reels",
                    checked = settings.cassetteMode
                ) { value ->
                    update { it.copy(cassetteMode = value, pookieMode = if (value) false else it.pookieMode, spiderMode = if (value) false else it.spiderMode) }
                }
                ToggleRow(
                    title = "Pookie Mode ♡",
                    subtitle = "Soft pink cute theme with blush ghost and hearts",
                    checked = settings.pookieMode
                ) { value ->
                    update { it.copy(pookieMode = value, cassetteMode = if (value) false else it.cassetteMode, spiderMode = if (value) false else it.spiderMode) }
                }
                ToggleRow(
                    title = "Spider Mode",
                    subtitle = "Red and deep-blue web theme with masked ghost",
                    checked = settings.spiderMode
                ) { value ->
                    update { it.copy(spiderMode = value, cassetteMode = if (value) false else it.cassetteMode, pookieMode = if (value) false else it.pookieMode) }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Widget style",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                listOf(
                    Triple(WidgetStyle.CLASSIC, "Classic", Color(0xFF161618) to Color.White),
                    Triple(WidgetStyle.GHOST_RED, "Ghost Red", Color(0xFFB00020) to Color.White),
                    Triple(WidgetStyle.MINIMAL, "Minimal", Color.White to Color(0xFF141416))
                ).forEach { (style, label, colours) ->
                    val selected = settings.widgetStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colours.first)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                update { it.copy(widgetStyle = style) }
                                com.likhon.totomusic.widget.WidgetUpdater.setStyle(context, style.name)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.toto_icon),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "VEXON MUSIC",
                                color = colours.second,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                label,
                                color = colours.second.copy(alpha = 0.75f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("⏮  ▶  ⏭", color = colours.second, fontWeight = FontWeight.Bold)
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "$label selected",
                                tint = colours.second
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                ToggleRow(
                    title = tr("Audio specs in lists"),
                    subtitle = tr("Format, bitrate and size under each song"),
                    checked = settings.showAudioSpecs
                ) { value -> update { it.copy(showAudioSpecs = value) } }
                ToggleRow(
                    title = tr("HD badge"),
                    subtitle = tr("Mark lossless songs"),
                    checked = settings.showHdBadge
                ) { value -> update { it.copy(showHdBadge = value) } }
                ToggleRow(
                    title = tr("Song duration"),
                    subtitle = tr("Show track length in lists"),
                    checked = settings.showDuration
                ) { value -> update { it.copy(showDuration = value) } }
                ToggleRow(
                    title = tr("Play count"),
                    subtitle = tr("Show how often you played a song"),
                    checked = settings.showPlayCount
                ) { value -> update { it.copy(showPlayCount = value) } }
                ToggleRow(
                    title = tr("Favourites loop"),
                    subtitle = tr("Favourites keep playing endlessly"),
                    checked = settings.favoritesEndlessScroll
                ) { value -> update { it.copy(favoritesEndlessScroll = value) } }
                ToggleRow(
                    title = tr("Specs on Now Playing"),
                    subtitle = tr("Format and bitrate pill on the player"),
                    checked = settings.nowPlayingSpecs
                ) { value -> update { it.copy(nowPlayingSpecs = value) } }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = tr("Widget showcase"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        WidgetShowcase.QUEUE to "Queue",
                        WidgetShowcase.FAVORITES to "Favourites",
                        WidgetShowcase.RECENT to "Recent",
                        WidgetShowcase.TOP to "Top played",
                        WidgetShowcase.CUSTOM to "Custom playlist"
                    ).forEach { (showcase, label) ->
                        FilterChip(
                            selected = settings.widgetShowcase == showcase,
                            onClick = { update { it.copy(widgetShowcase = showcase) } },
                            label = { Text(label) }
                        )
                    }
                }

                if (settings.widgetShowcase == WidgetShowcase.CUSTOM) {
                    Spacer(Modifier.height(10.dp))
                    if (playlists.isEmpty()) {
                        Text(
                            text = tr("Create a playlist first, then pick it here."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            playlists.forEach { playlist ->
                                FilterChip(
                                    selected = settings.widgetCustomPlaylistId == playlist.id,
                                    onClick = {
                                        update {
                                            it.copy(widgetCustomPlaylistId = playlist.id)
                                        }
                                    },
                                    label = { Text(playlist.name) }
                                )
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------ Library
            SettingsGroup(
                title = tr("Library"),
                icon = Icons.Filled.LibraryMusic,
                expanded = expandedGroup == "Library",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Library") "" else "Library"
                }
            ) {
                SliderRow(
                    title = tr("Minimum song length"),
                    valueLabel = "${settings.minDurationSeconds}s",
                    value = settings.minDurationSeconds.toFloat(),
                    valueRange = 0f..120f,
                    steps = 23,
                    onValueChange = { value ->
                        update { it.copy(minDurationSeconds = value.roundToInt()) }
                    }
                )
                ToggleRow(
                    title = tr("Hide call recordings"),
                    subtitle = tr("Keep phone call recordings out of the library"),
                    checked = settings.hideCallRecordings
                ) { value -> update { it.copy(hideCallRecordings = value) } }
                Text(
                    text = "Showing ${songs.size} of ${allSongs.size} scanned songs. " +
                        "Short clips below the minimum are hidden.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showExcludedFolders = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (settings.excludedFolders.isEmpty()) {
                            "Excluded folders"
                        } else {
                            "Excluded folders (${settings.excludedFolders.size})"
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.refresh() },
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isScanning) "Scanning…" else "Rescan library")
                }
            }

            // ------------------------------------------------ Storage
            SettingsGroup(
                title = tr("Storage"),
                icon = Icons.Filled.Storage,
                expanded = expandedGroup == "Storage",
                onToggle = {
                    expandedGroup = if (expandedGroup == "Storage") "" else "Storage"
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Cache"),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = formatBytes(cacheBytes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clearDirectory(context.cacheDir)
                            cacheBytes = directorySize(context.cacheDir)
                        }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Clear cache"))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpenStorage, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Storage, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Open Storage Manager"))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { viewModel.clearHistory() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.History, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Clear play history"))
                }
            }

            // ------------------------------------------------ About
            SettingsGroup(
                title = tr("AI & personalization"),
                icon = Icons.Filled.AutoAwesome,
                expanded = expandedGroup == "AI",
                onToggle = { expandedGroup = if (expandedGroup == "AI") "" else "AI" }
            ) {
                ToggleRow("Vexon AI DJ", "Offline recommendations from your history",
                    settings.aiDjEnabled) { v -> update { it.copy(aiDjEnabled = v) } }
                ToggleRow("MoodSync", "Mood playlists you control",
                    settings.moodSyncEnabled) { v -> update { it.copy(moodSyncEnabled = v) } }
                ToggleRow("Listening analytics", "Powers Music DNA and listening stats (on-device only)",
                    settings.analyticsEnabled) { v -> update { it.copy(analyticsEnabled = v) } }
                ToggleRow("Dynamic artwork theme", "Now Playing colours from album art",
                    settings.dynamicArtTheme) { v -> update { it.copy(dynamicArtTheme = v) } }
                ToggleRow("Reduced motion", "Calmer animations",
                    settings.reducedMotion) { v -> update { it.copy(reducedMotion = v) } }
            }

            SettingsGroup(
                title = tr("Lyrics & visualizer"),
                icon = Icons.Filled.GraphicEq,
                expanded = expandedGroup == "LyricsViz",
                onToggle = { expandedGroup = if (expandedGroup == "LyricsViz") "" else "LyricsViz" }
            ) {
                SliderRow(
                    title = tr("Lyrics font size"),
                    valueLabel = "${settings.lyricsFontSize}sp",
                    value = settings.lyricsFontSize.toFloat(),
                    valueRange = 12f..32f, steps = 19,
                    onValueChange = { v -> update { it.copy(lyricsFontSize = v.roundToInt()) } }
                )
                SliderRow(
                    title = tr("Lyrics offset"),
                    valueLabel = "${settings.lyricsOffsetMs} ms",
                    value = settings.lyricsOffsetMs.toFloat(),
                    valueRange = -5000f..5000f, steps = 39,
                    onValueChange = { v -> update { it.copy(lyricsOffsetMs = v.roundToInt() / 250L * 250L) } }
                )
                SliderRow(
                    title = tr("Visualizer sensitivity"),
                    valueLabel = String.format(Locale.US, "%.1f×", settings.visualizerSensitivity),
                    value = settings.visualizerSensitivity,
                    valueRange = 0.2f..3f, steps = 27,
                    onValueChange = { v -> update { it.copy(visualizerSensitivity = v) } }
                )
                Text(
                    tr("Live Visualizer uses real audio data and asks for microphone ") +
                        "permission only when you open it. Nothing is recorded or uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }


            // ------------------------------------------------ Privacy, TWS, Song of Day
            SettingsGroup(
                title = tr("Privacy & smart features"),
                icon = Icons.Filled.Lock,
                expanded = expandedGroup == "Privacy",
                onToggle = { expandedGroup = if (expandedGroup == "Privacy") "" else "Privacy" }
            ) {
                ToggleRow(
                    title = tr("App Lock"),
                    subtitle = if (settings.appLockEnabled)
                        "PIN required when VEXON opens" else "Lock VEXON with a 4-digit PIN",
                    checked = settings.appLockEnabled
                ) { value ->
                    if (value) { pinSetupStep = 1; pinError = "" }
                    else update { it.copy(appLockEnabled = false) }
                }
                if (settings.appLockEnabled) {
                    ToggleRow(
                        title = tr("Fingerprint / face unlock"),
                        subtitle = tr("Biometric shortcut — PIN always works too"),
                        checked = settings.biometricEnabled
                    ) { v -> update { it.copy(biometricEnabled = v) } }
                    OutlinedButton(
                        onClick = { pinSetupStep = 1; pinError = "" },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(tr("Change PIN")) }
                    Spacer(Modifier.height(6.dp))
                }
                ToggleRow(
                    title = tr("TWS Mode"),
                    subtitle = tr("Earbuds connect → music plays • disconnect → pause"),
                    checked = settings.twsMode
                ) { value ->
                    update { it.copy(twsMode = value) }
                    if (value && android.os.Build.VERSION.SDK_INT >= 31) {
                        btPermissionLauncher.launch(android.Manifest.permission.BLUETOOTH_CONNECT)
                    }
                }
                ToggleRow(
                    title = tr("Song of the Day notification"),
                    subtitle = tr("A fresh pick every morning at 8 AM"),
                    checked = settings.songOfDayNotify
                ) { value ->
                    update { it.copy(songOfDayNotify = value) }
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
                        { scheduleSongOfDay(context) }, 600
                    )
                }
                ToggleRow(
                    title = "Clap to Play",
                    subtitle = "Clap to play/pause. Mic listens only while this is on; " +
                        "audio is analysed on-device and never stored or sent.",
                    checked = settings.clapToPlay
                ) { value ->
                    if (!value) {
                        update { it.copy(clapToPlay = false) }
                    } else if (androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.RECORD_AUDIO
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        update { it.copy(clapToPlay = true) }
                    } else {
                        micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            SettingsGroup(
                title = tr("About"),
                icon = Icons.Filled.Info,
                expanded = expandedGroup == "About",
                onToggle = {
                    expandedGroup = if (expandedGroup == "About") "" else "About"
                }
            ) {
                AboutCard()
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (!checkingUpdate) {
                            checkingUpdate = true
                            updateStatus = "Checking for updates…"
                            scope.launch {
                                val info = com.likhon.totomusic.data.UpdateChecker.check(context)
                                checkingUpdate = false
                                update {
                                    it.copy(lastUpdateCheckMs = System.currentTimeMillis())
                                }
                                if (info != null) {
                                    updateStatus = "New update available v${info.version}"
                                    com.likhon.totomusic.data.UpdateChecker.openUpdate(context, info)
                                } else {
                                    updateStatus = "You are up to date (v" +
                                        com.likhon.totomusic.data.UpdateChecker.currentVersion(context) + ")"
                                }
                            }
                        }
                    },
                    enabled = !checkingUpdate,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (checkingUpdate) "Checking…" else "Check for updates")
                }
                if (updateStatus.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        updateStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        val shareText = "VEXON MUSIC — Your Music. Your Universe. " +
                            "Get it here: $VEXON_RELEASES_URL_LOCAL"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            putExtra(Intent.EXTRA_SUBJECT, "VEXON MUSIC")
                        }
                        context.startActivity(
                            Intent.createChooser(intent, "Share VEXON MUSIC")
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Share app"))
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (pinSetupStep > 0) {
        AlertDialog(
            onDismissRequest = { pinSetupStep = 0 },
            title = { Text(if (pinSetupStep == 1) "Set your PIN" else "Confirm PIN") },
            text = {
                Column {
                    Text(
                        if (pinSetupStep == 1) "Choose a 4-digit PIN. You'll enter it when VEXON opens."
                        else "Enter the same PIN again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pinError.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(pinError, color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    PinPad(
                        title = "", subtitle = "",
                        onComplete = { pin ->
                            if (pinSetupStep == 1) {
                                firstPin = pin; pinError = ""; pinSetupStep = 2
                            } else if (pin == firstPin) {
                                update {
                                    it.copy(appLockEnabled = true, appLockPinHash = hashPin(pin))
                                }
                                pinSetupStep = 0
                            } else {
                                pinError = "PINs didn't match — start again"
                                pinSetupStep = 1
                            }
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pinSetupStep = 0 }) { Text(tr("Cancel")) }
            }
        )
    }

    if (showExcludedFolders) {
        ExcludedFoldersDialog(
            folders = remember(allSongs) {
                allSongs
                    .groupBy { it.folder }
                    .map { (folder, folderSongs) ->
                        folder to (folderSongs.firstOrNull()?.folderName ?: folder)
                    }
                    .sortedBy { it.second.lowercase() }
            },
            excluded = settings.excludedFolders,
            onDismiss = { showExcludedFolders = false },
            onToggleFolder = { folder, excluded ->
                update { current ->
                    current.copy(
                        excludedFolders = if (excluded) {
                            current.excludedFolders + folder
                        } else {
                            current.excludedFolders - folder
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun ExcludedFoldersDialog(
    folders: List<Pair<String, String>>,
    excluded: Set<String>,
    onDismiss: () -> Unit,
    onToggleFolder: (String, Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Excluded folders")) },
        text = {
            if (folders.isEmpty()) {
                Text(tr("No folders found yet. Rescan your library first."))
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = tr("Songs in ticked folders are hidden from Vexon."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    folders.forEach { (folder, folderName) ->
                        val isExcluded = folder in excluded
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleFolder(folder, !isExcluded) }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isExcluded,
                                onCheckedChange = { checked ->
                                    onToggleFolder(folder, checked)
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folderName.ifEmpty { "Unknown folder" },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (folder.isNotBlank()) {
                                    Text(
                                        text = folder,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr("Done")) }
        }
    )
}

@Composable
private fun SettingsGroup(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tr(title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = 18.dp,
                        bottom = 18.dp
                    )
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr(title),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = tr(subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = tr(title),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

private fun directorySize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return dir.walkTopDown()
        .filter { it.isFile }
        .sumOf { it.length() }
}

private fun clearDirectory(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { child ->
        runCatching { child.deleteRecursively() }
    }
}

private fun appVersion(context: android.content.Context): String {
    return runCatching {
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName ?: "1.0"
    }.getOrDefault("1.0")
}
