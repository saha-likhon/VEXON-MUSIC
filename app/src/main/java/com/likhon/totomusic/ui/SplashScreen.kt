package com.likhon.totomusic.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.likhon.totomusic.R
import com.likhon.totomusic.ui.theme.OutfitFontFamily
import com.likhon.totomusic.ui.theme.TotoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val VexonRed = Color(0xFFD0021A)
private val VexonBright = Color(0xFFFF1E35)
private val SplashBlack = Color(0xFF0A0A0C)

/**
 * VEXON entrance: pulsing red glow, expanding rings, spring ghost,
 * staggered letters, equalizer bars. Tap to skip. Calls [onFinished]
 * after the exit fade so the caller can remove it from composition.
 */
@Composable
fun VexonSplash(onFinished: () -> Unit) {
    var exiting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val ghostScale = remember { Animatable(0f) }
    val ghostAlpha = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    val infinite = rememberInfiniteTransition(label = "splash")
    val pulse by infinite.animateFloat(
        initialValue = 0.82f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val floatY by infinite.animateFloat(
        initialValue = -7f, targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val ringSpin by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )
    val eqPhase by infinite.animateFloat(
        initialValue = 0f, targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "eq"
    )
    val ringExpand = remember { Animatable(0f) }

    fun finish() {
        if (exiting) return
        exiting = true
        scope.launch {
            launch { exitScale.animateTo(1.14f, tween(380, easing = FastOutSlowInEasing)) }
            exitAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch { ghostAlpha.animateTo(1f, tween(320)) }
        launch {
            ghostScale.animateTo(
                1f,
                spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch { ringExpand.animateTo(1f, tween(1500, easing = FastOutSlowInEasing)) }
        delay(780)
        taglineAlpha.animateTo(1f, tween(450))
        delay(1250)
        finish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBlack)
            .alpha(exitAlpha.value)
            .scale(exitScale.value)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finish() },
        contentAlignment = Alignment.Center
    ) {
        // Glow, expanding rings, twinkling particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.40f)
            val glowR = size.width * 0.78f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        VexonRed.copy(alpha = 0.50f),
                        VexonRed.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center, radius = glowR
                ),
                radius = glowR, center = center
            )
            // bottom glow
            val bottom = Offset(size.width / 2f, size.height * 1.02f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(VexonRed.copy(alpha = 0.28f), Color.Transparent),
                    center = bottom, radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f, center = bottom
            )
            // expanding shockwave rings
            for (i in 0..2) {
                val p = ((ringExpand.value + i * 0.22f) % 1f)
                drawCircle(
                    color = VexonBright.copy(alpha = (1f - p) * 0.35f),
                    radius = 90f + p * size.width * 0.52f,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
            }
            // particles
            val particles = listOf(
                0.12f to 0.16f, 0.84f to 0.13f, 0.22f to 0.66f, 0.90f to 0.58f,
                0.08f to 0.42f, 0.74f to 0.78f, 0.34f to 0.09f, 0.62f to 0.20f,
                0.16f to 0.84f, 0.93f to 0.34f, 0.45f to 0.74f, 0.68f to 0.06f
            )
            particles.forEachIndexed { idx, (fx, fy) ->
                val tw = 0.35f + 0.65f * kotlin.math.abs(sin(eqPhase + idx * 1.7f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f * tw),
                    radius = 2.2f + (idx % 3),
                    center = Offset(size.width * fx, size.height * fy)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 56.dp)
        ) {
            // Ghost with rotating arc ring
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(228.dp)) {
                    val stroke = 5f
                    drawArc(
                        color = VexonBright.copy(alpha = 0.9f),
                        startAngle = ringSpin, sweepAngle = 105f, useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.35f),
                        startAngle = ringSpin + 180f, sweepAngle = 70f, useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Image(
                    painter = painterResource(R.drawable.toto_icon),
                    contentDescription = "VEXON MUSIC",
                    modifier = Modifier
                        .size(168.dp)
                        .offset(y = floatY.dp)
                        .scale(ghostScale.value)
                        .alpha(ghostAlpha.value)
                        .shadow(36.dp, RoundedCornerShape(42.dp), clip = false)
                        .clip(RoundedCornerShape(42.dp))
                )
            }

            Spacer(Modifier.height(38.dp))

            // Staggered letters: VEXON white, MUSIC red
            Row(horizontalArrangement = Arrangement.Center) {
                val word = "VEXON MUSIC"
                word.forEachIndexed { index, ch ->
                    if (ch == ' ') {
                        Spacer(Modifier.width(16.dp))
                    } else {
                        val letter = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(360L + index * 62L)
                            letter.animateTo(
                                1f,
                                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                        Text(
                            text = ch.toString(),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            color = if (index < 5) Color.White else VexonBright,
                            modifier = Modifier.graphicsLayer {
                                alpha = letter.value.coerceIn(0f, 1f)
                                translationY = (1f - letter.value) * 46f
                                scaleX = 0.7f + 0.3f * letter.value
                                scaleY = 0.7f + 0.3f * letter.value
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Red accent line growing
            Box(
                modifier = Modifier
                    .width((92 * taglineAlpha.value).dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Brush.horizontalGradient(listOf(VexonRed, VexonBright)))
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Boo! Your music, your way",
                fontFamily = TotoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = Color(0xFFC9C9D4),
                modifier = Modifier.alpha(taglineAlpha.value)
            )
        }

        // Equalizer bars
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp)
                .alpha(taglineAlpha.value),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(17) { i ->
                val h = 10f + 30f * kotlin.math.abs(sin(eqPhase + i * 0.62f)) *
                    (0.55f + 0.45f * sin(i * PI / 16).toFloat())
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(listOf(VexonBright, VexonRed))
                        )
                )
            }
        }

        Text(
            text = "v3.0.4",
            fontFamily = OutfitFontFamily,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.38f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 30.dp)
                .alpha(taglineAlpha.value)
        )
    }
}
