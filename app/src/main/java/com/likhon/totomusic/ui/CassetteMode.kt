package com.likhon.totomusic.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Cassette Mode player visual: tape window with two reels that rotate
 * while playing (and stop on pause), label with song title/artist.
 * Works on light and dark backgrounds.
 */
@Composable
fun CassetteArtwork(
    title: String,
    artist: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    positionLabel: String = ""
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val dt = (now - last).coerceIn(0L, 64L)
            last = now
            angle = (angle + dt * 0.09f) % 360f // ~ quarter turn per second
        }
    }
    val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
    val shell = if (dark) Color(0xFF232326) else Color(0xFF2A2A2E)
    val labelBg = if (dark) Color(0xFFF3E9D2) else Color(0xFFFFF7E0)

    Box(
        modifier = modifier
            .aspectRatio(1.45f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(shell, Color(0xFF141416))))
            .border(2.dp, TotoColors.Violet.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Label strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(labelBg)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Column {
                    Text(
                        title.ifBlank { "VEXON MUSIC" },
                        color = Color(0xFF1A1A1C),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        artist.ifBlank { "Side A" },
                        color = Color(0xFF5B4632),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            // Tape window with two reels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0D0D0F))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                    .padding(vertical = 14.dp, horizontal = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tape pack moves from left reel to right as the song plays.
                    Reel(
                        angle = angle,
                        tapeFraction = 1f - progress.coerceIn(0f, 1f) * 0.55f,
                        modifier = Modifier.size(74.dp)
                    )
                    // tape band between reels
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .padding(horizontal = 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF3A2418))
                    )
                    Reel(
                        angle = angle * 1.35f,
                        tapeFraction = 0.45f + progress.coerceIn(0f, 1f) * 0.55f,
                        modifier = Modifier.size(74.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (positionLabel.isNotBlank()) "▶  $positionLabel" else "◀◀  ▶  ❚❚  ▶▶",
                    color = Color.White.copy(alpha = 0.9f),
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "VEXON • CHROME 90",
                    color = TotoColors.Pink,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        // corner screws
        listOf(
            Alignment.TopStart, Alignment.TopEnd,
            Alignment.BottomStart, Alignment.BottomEnd
        ).forEach { align ->
            Box(
                modifier = Modifier
                    .align(align)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF6B6B72))
            )
        }
    }
}

@Composable
private fun Reel(angle: Float, modifier: Modifier = Modifier, tapeFraction: Float = 1f) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        drawCircle(color = Color(0xFF1F130C), radius = radius * tapeFraction.coerceIn(0.45f, 1f), center = center)
        drawCircle(
            color = Color(0xFF4A2E1B),
            radius = radius * tapeFraction.coerceIn(0.45f, 1f),
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
        drawCircle(color = Color(0xFFF7F7F8), radius = radius * 0.42f, center = center)
        // 6 spokes rotating with angle
        for (i in 0 until 6) {
            val a = Math.toRadians((angle + i * 60f).toDouble())
            val end = Offset(
                center.x + (cos(a) * radius * 0.38f).toFloat(),
                center.y + (sin(a) * radius * 0.38f).toFloat()
            )
            drawLine(
                color = Color(0xFF141416),
                start = center,
                end = end,
                strokeWidth = radius * 0.16f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = TotoColors.Violet, radius = radius * 0.14f, center = center)
    }
}

private fun Color.luminanceIsDark(): Boolean =
    (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

/** Pookie Mode player visual: soft pink, bubbly, cute ghost with blush/hearts. */
@Composable
fun PookieArtwork(title: String, artist: String, isPlaying: Boolean, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            t += (now - last).coerceIn(0L, 64L) / 1000f
            last = now
        }
    }
    val bob = if (isPlaying) (sin(t * 2.4f) * 6f) else 0f
    Box(
        modifier = modifier
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(36.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFD6E8), Color(0xFFFFF0F6), Color(0xFFE7DBFF))
                )
            )
            .border(2.dp, Color(0xFFFF8FAB), RoundedCornerShape(36.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♡  ✦  ♡", color = Color(0xFFE75480), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            // Cute ghost: white bubbly blob with blush
            Canvas(modifier = Modifier.size(120.dp).padding(top = bob.dp.coerceAtLeast(0.dp))) {
                val w = size.width; val h = size.height
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.18f, h * 0.08f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.78f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.32f, w * 0.32f)
                )
                // eyes
                drawCircle(Color(0xFF3A2430), radius = w * 0.045f, center = Offset(w * 0.40f, h * 0.42f))
                drawCircle(Color(0xFF3A2430), radius = w * 0.045f, center = Offset(w * 0.60f, h * 0.42f))
                // blush
                drawCircle(Color(0xFFFF9EBB), radius = w * 0.075f, center = Offset(w * 0.31f, h * 0.54f))
                drawCircle(Color(0xFFFF9EBB), radius = w * 0.075f, center = Offset(w * 0.69f, h * 0.54f))
                // mouth
                drawArc(
                    color = Color(0xFFE75480), startAngle = 15f, sweepAngle = 150f, useCenter = false,
                    topLeft = Offset(w * 0.44f, h * 0.46f),
                    size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.10f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.025f, cap = StrokeCap.Round)
                )
                // bow
                drawCircle(Color(0xFFFF5C8A), radius = w * 0.07f, center = Offset(w * 0.66f, h * 0.14f))
                drawCircle(Color(0xFFFF8FAB), radius = w * 0.055f, center = Offset(w * 0.76f, h * 0.18f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title.ifBlank { "VEXON MUSIC" },
                color = Color(0xFF6D214F),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                artist.ifBlank { "pookie vibes ♡" },
                color = Color(0xFF9D4E73),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text("♡ ♡ ♡", color = Color(0xFFE75480), fontSize = 15.sp)
        }
    }
}

/** Spider Mode player visual: red + deep blue, web lines, masked ghost, swing accent. Original art only. */
@Composable
fun SpiderArtwork(title: String, artist: String, isPlaying: Boolean, modifier: Modifier = Modifier) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            t += (now - last).coerceIn(0L, 64L) / 1000f
            last = now
        }
    }
    val swing = if (isPlaying) sin(t * 1.8f) * 14f else 0f
    Box(
        modifier = modifier
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(listOf(Color(0xFF0B1E4B), Color(0xFF7A0C14), Color(0xFFB00020)))
            )
            .border(2.dp, Color(0xFF3B82F6), RoundedCornerShape(26.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        // Web lines in corners
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            val web = Color.White.copy(alpha = 0.35f)
            for (corner in listOf(Offset(0f, 0f), Offset(size.width, 0f))) {
                for (i in 0..4) {
                    val a = Math.toRadians((i * 22.5).toDouble())
                    val dirX = if (corner.x == 0f) cos(a).toFloat() else -cos(a).toFloat()
                    drawLine(
                        web, corner,
                        Offset(corner.x + dirX * size.width * 0.42f, (sin(a) * size.height * 0.42f).toFloat()),
                        strokeWidth = 2f
                    )
                }
                for (r in 1..3) {
                    drawArc(
                        color = web, startAngle = if (corner.x == 0f) 0f else 90f,
                        sweepAngle = 90f, useCenter = false,
                        topLeft = Offset(corner.x - size.width * 0.14f * r, -size.height * 0.14f * r),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.28f * r, size.height * 0.28f * r),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(118.dp).padding(start = swing.dp.coerceAtLeast(0.dp))) {
                val w = size.width; val h = size.height
                // web string
                drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.16f), strokeWidth = 3f)
                // ghost body
                drawRoundRect(
                    color = Color(0xFFF7F7F8),
                    topLeft = Offset(w * 0.20f, h * 0.16f),
                    size = androidx.compose.ui.geometry.Size(w * 0.60f, h * 0.72f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.30f, w * 0.30f)
                )
                // red mask band (original design)
                drawRoundRect(
                    color = Color(0xFFD0021A),
                    topLeft = Offset(w * 0.20f, h * 0.30f),
                    size = androidx.compose.ui.geometry.Size(w * 0.60f, h * 0.24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.10f, w * 0.10f)
                )
                // mask web lines
                for (i in 0..3) {
                    drawLine(
                        Color(0xFF7A0C14),
                        Offset(w * (0.28f + i * 0.15f), h * 0.30f),
                        Offset(w * (0.28f + i * 0.15f), h * 0.54f),
                        strokeWidth = 2.5f
                    )
                }
                // white eyes on mask
                drawOval(Color.White, topLeft = Offset(w * 0.33f, h * 0.36f),
                    size = androidx.compose.ui.geometry.Size(w * 0.13f, h * 0.11f))
                drawOval(Color.White, topLeft = Offset(w * 0.55f, h * 0.36f),
                    size = androidx.compose.ui.geometry.Size(w * 0.13f, h * 0.11f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                title.ifBlank { "VEXON MUSIC" },
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                artist.ifBlank { "spider vibes" },
                color = Color(0xFFBFDBFE),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
