package com.likhon.totomusic.ui.screens

import com.likhon.totomusic.ui.tr

import android.Manifest
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.likhon.totomusic.ui.TotoViewModel
import com.likhon.totomusic.ui.components.ArtworkImage
import com.likhon.totomusic.ui.components.formatDuration
import com.likhon.totomusic.ui.components.rememberArtPalette
import com.likhon.totomusic.ui.theme.TotoColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

private enum class VizMode(val label: String) {
    SPECTRUM_BARS("Spectrum Bars"),
    CIRCULAR_SPECTRUM("Circular Spectrum"),
    WAVEFORM("Waveform"),
    PARTICLE_FLOW("Particle Flow"),
    NEON_WAVES("Neon Waves"),
    PULSE_RINGS("Pulse Rings"),
    GALAXY("Galaxy"),
    MINIMALIZER("Minimalizer")
}

private enum class VizColorChoice(val label: String) {
    VIOLET("Vexon Red"), PINK("Pink"), DYNAMIC("Dynamic artwork")
}

private const val BAND_COUNT = 48
private const val WAVE_POINTS = 256

/**
 * Holds the latest REAL captured audio data. Arrays are pre-allocated and
 * mutated in place by the Visualizer listener (which may run off the main
 * thread); the draw phase reads them. [frame] is read inside the Canvas draw
 * lambda so a new capture only invalidates drawing, not the whole screen.
 * Nothing here is synthesised: silence produces flat/zero data.
 */
private class VizData {
    val bands = FloatArray(BAND_COUNT)          // 0..1 log-scaled FFT magnitudes
    val wave = FloatArray(WAVE_POINTS)          // -1..1 waveform samples
    val frame = mutableLongStateOf(0L)

    @Volatile var level = 0f                    // RMS of waveform, 0..1
    @Volatile var bass = 0f
    @Volatile var mid = 0f
    @Volatile var treble = 0f

    fun onWaveform(bytes: ByteArray) {
        if (bytes.isEmpty()) return
        var sumSq = 0f
        val n = minOf(bytes.size, WAVE_POINTS)
        for (i in 0 until WAVE_POINTS) {
            // Unsigned 8-bit PCM centred on 128.
            val sample = (bytes[i * bytes.size / WAVE_POINTS].toInt() and 0xFF) - 128
            val v = sample / 128f
            wave[i] += (v - wave[i]) * 0.7f
            if (i < n) sumSq += v * v
        }
        level = sqrt(sumSq / maxOf(1, n)).coerceIn(0f, 1f)
        frame.longValue++
    }

    fun onFft(bytes: ByteArray) {
        // FFT layout: [0]=DC real, [1]=Nyquist real, then (real, imag) pairs
        // for bins 1..n/2-1. Magnitude = hypot(real, imag), each in -128..127.
        val binCount = bytes.size / 2
        if (binCount < 4) return
        val maxBin = minOf(binCount - 1, 220)
        for (band in 0 until BAND_COUNT) {
            // Log-spaced bands so bass gets more resolution than treble.
            val startFrac = band.toFloat() / BAND_COUNT
            val endFrac = (band + 1).toFloat() / BAND_COUNT
            val startBin = (1.0 * Math.pow(maxBin.toDouble(), startFrac.toDouble()))
                .toInt().coerceIn(1, maxBin)
            val endBin = (1.0 * Math.pow(maxBin.toDouble(), endFrac.toDouble()))
                .toInt().coerceIn(startBin + 1, maxBin + 1)
            var peak = 0f
            for (bin in startBin until endBin) {
                val re = bytes[bin * 2].toFloat()
                val im = bytes[bin * 2 + 1].toFloat()
                val mag = hypot(re, im)
                if (mag > peak) peak = mag
            }
            val target = (ln(1f + peak) / ln(1f + 128f)).coerceIn(0f, 1f)
            val current = bands[band]
            // Fast attack, slower release.
            bands[band] = if (target > current) current + (target - current) * 0.65f
            else current + (target - current) * 0.22f
        }
        bass = avgBands(0, 8)
        mid = avgBands(8, 28)
        treble = avgBands(28, BAND_COUNT)
        frame.longValue++
    }

    private fun avgBands(from: Int, until: Int): Float {
        var sum = 0f
        for (i in from until until) sum += bands[i]
        return sum / (until - from)
    }

    fun clear() {
        bands.fill(0f); wave.fill(0f)
        level = 0f; bass = 0f; mid = 0f; treble = 0f
        frame.longValue++
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualizerScreen(viewModel: TotoViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val playerState by viewModel.playerState.collectAsState()
    val palette = rememberArtPalette(playerState.artworkUri, settings.dynamicArtTheme && !settings.batterySaver)

    var mode by remember { mutableStateOf(VizMode.SPECTRUM_BARS) }
    var colorChoice by remember {
        mutableStateOf(if (settings.dynamicArtTheme) VizColorChoice.DYNAMIC else VizColorChoice.VIOLET)
    }
    var fullscreen by remember { mutableStateOf(false) }
    var sensitivity by remember(settings.visualizerSensitivity) {
        mutableFloatStateOf(settings.visualizerSensitivity)
    }

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    var permissionGranted by remember { mutableStateOf(hasRecordPermission()) }
    var permissionDenied by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }
    var resumed by remember { mutableStateOf(true) }

    // Permission is requested only from this screen, only after the user taps
    // the explanatory button below.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        permissionDenied = !granted
        if (granted) captureError = null
    }

    // Stop capturing when the app/screen is paused or hidden; resume after.
    val lifecycleOwner = remember(context) { context as? LifecycleOwner }
    DisposableEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        resumed = true
                        permissionGranted = hasRecordPermission()
                    }
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                    else -> Unit
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    val data = remember { VizData() }
    // Deterministic particle seeds (positions only; motion is audio-driven).
    val particleSeeds = remember {
        FloatArray(140 * 3) { i ->
            val v = ((i * 2654435761L) ushr 8) % 10000L
            v / 10000f
        }
    }
    val drawPath = remember { Path() }

    // Real capture: Visualizer on audio session 0 = global output mix.
    // Note: session 0 capture needs RECORD_AUDIO on most devices and some
    // OEMs block/zero it; both cases are surfaced honestly below.
    DisposableEffect(permissionGranted, resumed, retryTick, settings.batterySaver) {
        if (!permissionGranted || !resumed || settings.batterySaver) {
            // Battery Saver: no audio capture / heavy visualizer effects.
            if (settings.batterySaver) data.clear()
            onDispose { }
        } else {
            var visualizer: Visualizer? = null
            try {
                val viz = Visualizer(0)
                visualizer = viz
                viz.enabled = false
                val range = Visualizer.getCaptureSizeRange()
                val captureSize = 512.coerceIn(range[0], range[1])
                viz.captureSize = captureSize
                runCatching { viz.scalingMode = Visualizer.SCALING_MODE_NORMALIZED }
                val maxRate = Visualizer.getMaxCaptureRate() // milliHz
                val rate = minOf(maxRate, 30_000).coerceAtLeast(1_000)
                viz.setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?, waveform: ByteArray?, samplingRate: Int
                        ) {
                            if (waveform != null) data.onWaveform(waveform)
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?, fft: ByteArray?, samplingRate: Int
                        ) {
                            if (fft != null) data.onFft(fft)
                        }
                    },
                    rate,
                    true,  // waveform
                    true   // fft
                )
                viz.enabled = true
                captureError = null
            } catch (e: Exception) {
                // RuntimeException / UnsupportedOperationException on devices
                // that refuse session-0 capture.
                captureError = e.message ?: e.javaClass.simpleName
                runCatching { visualizer?.release() }
                visualizer = null
            }
            onDispose {
                runCatching { visualizer?.enabled = false }
                runCatching { visualizer?.release() }
                data.clear()
            }
        }
    }

    val (colorA, colorB) = when (colorChoice) {
        VizColorChoice.VIOLET -> TotoColors.Violet to TotoColors.ElectricPurple
        VizColorChoice.PINK -> TotoColors.Pink to TotoColors.AuraPink
        VizColorChoice.DYNAMIC -> palette.vibrant to palette.muted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TotoColors.NearBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!fullscreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Icon(
                        Icons.Filled.GraphicEq, contentDescription = null,
                        tint = colorA, modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr("VISUALIZER"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { fullscreen = true }) {
                        Icon(
                            Icons.Filled.Fullscreen, contentDescription = "Fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }

            // ---- Canvas area / honest states ------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    !permissionGranted -> PermissionCard(
                        denied = permissionDenied,
                        onRequest = {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                    captureError != null -> CaptureErrorCard(
                        error = captureError.orEmpty(),
                        onRetry = { captureError = null; retryTick++ },
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Read in draw phase: new captures redraw only.
                            @Suppress("UNUSED_EXPRESSION")
                            data.frame.longValue
                            drawVisualizer(
                                mode = mode,
                                data = data,
                                colorA = colorA,
                                colorB = colorB,
                                sensitivity = sensitivity,
                                reducedMotion = (settings.reducedMotion || settings.batterySaver),
                                particleSeeds = particleSeeds,
                                path = drawPath
                            )
                        }
                        if (!playerState.isPlaying) {
                            Text(
                                tr("Nothing is playing — the visualizer shows the real ") +
                                    "device output, so it stays flat while silent.",
                                color = TotoColors.MutedOnDark,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(16.dp)
                            )
                        }
                    }
                }

                if (fullscreen) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (playerState.title.isNotBlank()) {
                            Text(
                                playerState.title,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(180.dp)
                            )
                        }
                        IconButton(onClick = { fullscreen = false }) {
                            Icon(
                                Icons.Filled.FullscreenExit,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            if (!fullscreen) {
                // ---- Mode chips -------------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VizMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(m.label) }
                        )
                    }
                }
                // ---- Colour + sensitivity ---------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VizColorChoice.entries.forEach { choice ->
                        FilterChip(
                            selected = colorChoice == choice,
                            onClick = { colorChoice = choice },
                            label = { Text(choice.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        tr("Sensitivity"),
                        color = TotoColors.MutedOnDark,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = sensitivity,
                        onValueChange = { sensitivity = it },
                        onValueChangeFinished = {
                            val value = sensitivity
                            viewModel.updateSettings { it.copy(visualizerSensitivity = value) }
                        },
                        valueRange = 0.2f..3f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )
                    Text(
                        String.format("%.1f×", sensitivity),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // ---- Current song + transport ------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(uri = playerState.artworkUri, size = 52.dp, corner = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            playerState.title.ifBlank { "Nothing playing" },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            buildString {
                                append(playerState.artist.ifBlank { "Pick a song to see it move" })
                                if (playerState.durationMs > 0) {
                                    append("  •  ")
                                    append(formatDuration(playerState.positionMs))
                                    append(" / ")
                                    append(formatDuration(playerState.durationMs))
                                }
                            },
                            color = TotoColors.MutedOnDark,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { viewModel.previous() }) {
                        Icon(
                            Icons.Filled.SkipPrevious, contentDescription = "Previous",
                            tint = Color.White, modifier = Modifier.size(30.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(colorA, colorB))),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = { viewModel.togglePlayPause() }) {
                            Icon(
                                if (playerState.playWhenReady) Icons.Filled.Pause
                                else Icons.Filled.PlayArrow,
                                contentDescription = if (playerState.playWhenReady) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.next() }) {
                        Icon(
                            Icons.Filled.SkipNext, contentDescription = "Next",
                            tint = Color.White, modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PermissionCard(denied: Boolean, onRequest: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TotoColors.DeepSurface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Icon(
                Icons.Filled.GraphicEq, contentDescription = null,
                tint = TotoColors.Violet, modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                tr("Real audio needs one permission"),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Android only lets an app read the playing audio's waveform/FFT ") +
                    "(for a true visualizer) with the microphone permission. VEXON MUSIC " +
                    "uses it solely to draw these visuals from the music output — " +
                    "nothing is recorded, saved or sent anywhere, and the app has " +
                    "no internet access.",
                color = TotoColors.MutedOnDark,
                style = MaterialTheme.typography.bodyMedium
            )
            if (denied) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Permission was denied, so the visualizer can't read the audio. ") +
                        "You can try again, or allow Microphone for VEXON MUSIC in system Settings.",
                    color = TotoColors.AuraPink,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRequest, modifier = Modifier.fillMaxWidth()) {
                Text(if (denied) "Try again" else "Allow microphone for visualizer")
            }
        }
    }
}

@Composable
private fun CaptureErrorCard(error: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = TotoColors.DeepSurface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                tr("Visualizer unavailable on this device"),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Android refused to start audio capture for the output mix") +
                    if (error.isNotBlank()) " ($error)." else "." +
                    " Some devices block this. Rather than fake it with random " +
                    "animation, VEXON MUSIC shows nothing until real audio data " +
                    "is available.",
                color = TotoColors.MutedOnDark,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr("Retry"))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Drawing. Every mode reads only VizData (real FFT/waveform) + sensitivity.
// ---------------------------------------------------------------------------

private fun DrawScope.drawVisualizer(
    mode: VizMode,
    data: VizData,
    colorA: Color,
    colorB: Color,
    sensitivity: Float,
    reducedMotion: Boolean,
    particleSeeds: FloatArray,
    path: Path
) {
    // Soft backdrop glow scaled by real bass energy.
    val glow = (data.bass * sensitivity).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(colorA.copy(alpha = 0.10f + 0.22f * glow), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.75f
        ),
        radius = size.minDimension * 0.75f,
        center = center
    )
    when (mode) {
        VizMode.SPECTRUM_BARS -> drawSpectrumBars(data, colorA, colorB, sensitivity)
        VizMode.CIRCULAR_SPECTRUM -> drawCircularSpectrum(data, colorA, colorB, sensitivity)
        VizMode.WAVEFORM -> drawWaveform(data, colorA, colorB, sensitivity, path, layers = 1)
        VizMode.PARTICLE_FLOW ->
            drawParticleFlow(data, colorA, colorB, sensitivity, reducedMotion, particleSeeds)
        VizMode.NEON_WAVES -> drawWaveform(data, colorA, colorB, sensitivity, path, layers = 3)
        VizMode.PULSE_RINGS -> drawPulseRings(data, colorA, colorB, sensitivity)
        VizMode.GALAXY -> drawGalaxy(data, colorA, colorB, sensitivity, particleSeeds)
        VizMode.MINIMALIZER -> drawMinimalizer(data, colorA, colorB, sensitivity)
    }
}

private fun bandValue(data: VizData, index: Int, sensitivity: Float): Float =
    (data.bands[index % BAND_COUNT] * sensitivity).coerceIn(0f, 1f)

private fun DrawScope.drawSpectrumBars(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float
) {
    val bars = 40
    val gap = size.width * 0.008f
    val barWidth = (size.width - gap * (bars + 1)) / bars
    val baseY = size.height * 0.88f
    val maxHeight = size.height * 0.72f
    for (i in 0 until bars) {
        val band = i * BAND_COUNT / bars
        val v = bandValue(data, band, sensitivity)
        val h = maxOf(4f, v * maxHeight)
        val x = gap + i * (barWidth + gap)
        val color = lerp(colorA, colorB, i.toFloat() / (bars - 1))
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(color, color.copy(alpha = 0.35f)),
                startY = baseY - h, endY = baseY
            ),
            topLeft = Offset(x, baseY - h),
            size = Size(barWidth, h),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        )
        // Peak cap.
        drawCircle(color.copy(alpha = 0.9f), radius = barWidth * 0.28f,
            center = Offset(x + barWidth / 2f, baseY - h - barWidth * 0.5f))
    }
    drawLine(
        colorA.copy(alpha = 0.35f), Offset(0f, baseY), Offset(size.width, baseY),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawCircularSpectrum(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float
) {
    val bars = 72
    val innerRadius = size.minDimension * 0.24f
    val maxLength = size.minDimension * 0.26f
    // Centre disc pulses with bass.
    val pulse = (data.bass * sensitivity).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(colorB.copy(alpha = 0.55f), colorA.copy(alpha = 0.12f)),
            center = center, radius = innerRadius
        ),
        radius = innerRadius * (0.82f + 0.18f * pulse),
        center = center
    )
    for (i in 0 until bars) {
        val band = (i % (BAND_COUNT / 2)) * 2
        val v = bandValue(data, band, sensitivity)
        val angle = (i.toFloat() / bars) * 2f * PI.toFloat() - PI.toFloat() / 2f
        val dir = Offset(cos(angle), sin(angle))
        val start = center + dir * innerRadius
        val end = center + dir * (innerRadius + 6f + v * maxLength)
        drawLine(
            color = lerp(colorA, colorB, i.toFloat() / bars),
            start = start, end = end,
            strokeWidth = size.minDimension * 0.011f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawWaveform(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float,
    path: Path, layers: Int
) {
    val points = 128
    val amplitude = size.height * 0.34f * sensitivity
    val midY = size.height / 2f
    for (layer in 0 until layers) {
        val layerScale = 1f - layer * 0.28f
        val yOffset = (layer - (layers - 1) / 2f) * size.height * 0.045f
        val color = when (layer) {
            0 -> colorA
            1 -> colorB
            else -> lerp(colorA, colorB, 0.5f)
        }
        path.reset()
        for (i in 0 until points) {
            val x = size.width * i / (points - 1)
            val sample = data.wave[i * WAVE_POINTS / points]
            val y = midY + yOffset + sample * amplitude * layerScale
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        // Glow pass then core pass.
        drawPath(path, color.copy(alpha = 0.22f), style = Stroke(width = 10f, cap = StrokeCap.Round))
        drawPath(path, color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
    drawLine(
        Color.White.copy(alpha = 0.10f),
        Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.5f
    )
}

private fun DrawScope.drawParticleFlow(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float,
    reducedMotion: Boolean, seeds: FloatArray
) {
    val count = seeds.size / 3
    val energy = (data.level * sensitivity * 2.2f).coerceIn(0f, 1f)
    val motionScale = if (reducedMotion) 0.25f else 1f
    // Phase advances with captures; speed also grows with real energy, so a
    // silent track barely drifts instead of dancing on its own.
    val phase = data.frame.longValue * 0.004f * motionScale * (0.25f + energy)
    for (i in 0 until count) {
        val seedX = seeds[i * 3]
        val seedY = seeds[i * 3 + 1]
        val seedSize = seeds[i * 3 + 2]
        val band = bandValue(data, i % BAND_COUNT, sensitivity)
        val drift = (seedX + phase * (0.4f + seedSize)) % 1f
        val x = drift * size.width
        val sway = sin((drift * 6.28f + seedY * 12.56f)) * size.height * 0.05f * (0.3f + band)
        val y = size.height * (0.12f + 0.76f * seedY) + sway
        val radius = 2f + seedSize * 5f + band * 9f
        val color = lerp(colorA, colorB, seedY)
        drawCircle(color.copy(alpha = 0.16f + 0.5f * band), radius = radius * 2.1f,
            center = Offset(x, y))
        drawCircle(color.copy(alpha = 0.45f + 0.55f * band), radius = radius,
            center = Offset(x, y))
    }
}

private fun DrawScope.drawPulseRings(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float
) {
    val rings = 7
    val maxRadius = size.minDimension * 0.48f
    for (i in 0 until rings) {
        val bandIndex = i * BAND_COUNT / rings
        val v = bandValue(data, bandIndex, sensitivity)
        val baseRadius = maxRadius * (i + 1) / (rings + 1)
        val radius = baseRadius * (0.82f + 0.38f * v)
        val color = lerp(colorA, colorB, i.toFloat() / (rings - 1))
        drawCircle(
            color = color.copy(alpha = 0.14f + 0.62f * v),
            radius = radius,
            center = center,
            style = Stroke(width = 3f + 11f * v)
        )
    }
    val core = (data.bass * sensitivity).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.9f), colorB.copy(alpha = 0.25f)),
            center = center, radius = maxRadius * 0.22f
        ),
        radius = maxRadius * (0.10f + 0.12f * core),
        center = center
    )
}

private fun DrawScope.drawGalaxy(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float, seeds: FloatArray
) {
    val count = seeds.size / 3
    val maxRadius = size.minDimension * 0.47f
    val rotation = data.frame.longValue * 0.0016f * (0.3f + (data.level * sensitivity).coerceIn(0f, 1f))
    for (i in 0 until count) {
        val t = i.toFloat() / count
        val arm = (i % 3) * (2f * PI.toFloat() / 3f)
        val band = bandValue(data, i % BAND_COUNT, sensitivity)
        val radius = (0.06f + 0.94f * t) * maxRadius * (0.92f + 0.22f * band)
        val angle = arm + t * 4.4f + rotation + (seeds[i * 3] - 0.5f) * 0.35f
        val pos = center + Offset(cos(angle) * radius, sin(angle) * radius * 0.82f)
        val starRadius = 1.6f + seeds[i * 3 + 2] * 3.4f + band * 5f
        val color = lerp(colorA, colorB, t)
        drawCircle(color.copy(alpha = 0.18f + 0.55f * band), radius = starRadius * 2.2f, center = pos)
        drawCircle(
            if (band > 0.55f) Color.White else color,
            radius = starRadius, center = pos
        )
    }
    val core = (data.bass * sensitivity).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, colorA.copy(alpha = 0.0f)),
            center = center, radius = maxRadius * 0.30f
        ),
        radius = maxRadius * (0.12f + 0.14f * core),
        center = center
    )
}

private fun DrawScope.drawMinimalizer(
    data: VizData, colorA: Color, colorB: Color, sensitivity: Float
) {
    val dots = 24
    val midY = size.height / 2f
    val spacing = size.width * 0.8f / dots
    val startX = size.width * 0.1f
    for (i in 0 until dots) {
        val v = bandValue(data, i * BAND_COUNT / dots, sensitivity)
        val x = startX + spacing * (i + 0.5f)
        val half = 3f + v * size.height * 0.20f
        drawLine(
            color = lerp(colorA, colorB, i.toFloat() / (dots - 1)),
            start = Offset(x, midY - half),
            end = Offset(x, midY + half),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}
