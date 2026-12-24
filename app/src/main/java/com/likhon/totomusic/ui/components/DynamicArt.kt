package com.likhon.totomusic.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.likhon.totomusic.ui.theme.TotoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Artwork-derived palette (manual sampling; no extra dependency). */
data class ArtPalette(val dominant: Color, val vibrant: Color, val muted: Color) {
    companion object {
        val Default = ArtPalette(TotoColors.Violet, TotoColors.ElectricPurple, TotoColors.Pink)
    }
}

private val paletteCache = ConcurrentHashMap<String, ArtPalette>()

/** Extracts (and caches) dominant/vibrant/muted colours from album artwork. */
@Composable
fun rememberArtPalette(artworkUri: String?, enabled: Boolean = true): ArtPalette {
    val context = LocalContext.current
    var palette by remember(artworkUri, enabled) {
        mutableStateOf(
            if (enabled && artworkUri != null) paletteCache[artworkUri] ?: ArtPalette.Default
            else ArtPalette.Default
        )
    }
    LaunchedEffect(artworkUri, enabled) {
        if (!enabled || artworkUri.isNullOrEmpty()) {
            palette = ArtPalette.Default
            return@LaunchedEffect
        }
        paletteCache[artworkUri]?.let { palette = it; return@LaunchedEffect }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(artworkUri))?.use { input ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                    val bmp = BitmapFactory.decodeStream(input, null, opts) ?: return@use null
                    val buckets = HashMap<Int, IntArray>() // hue bucket -> [count, r, g, b, satSum]
                    var totalR = 0L; var totalG = 0L; var totalB = 0L; var total = 0L
                    val step = maxOf(1, bmp.width / 48)
                    var y = 0
                    while (y < bmp.height) {
                        var x = 0
                        while (x < bmp.width) {
                            val px = bmp.getPixel(x, y)
                            val r = (px shr 16) and 0xFF; val g = (px shr 8) and 0xFF; val b = px and 0xFF
                            totalR += r; totalG += g; totalB += b; total++
                            val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
                            val sat = if (mx == 0) 0 else (mx - mn) * 100 / mx
                            if (sat > 25 && mx in 40..240) {
                                val hue = when (mx) {
                                    r -> ((g - b) * 60 / maxOf(1, mx - mn) + 360) % 360
                                    g -> (b - r) * 60 / maxOf(1, mx - mn) + 120
                                    else -> (r - g) * 60 / maxOf(1, mx - mn) + 240
                                }
                                val bucket = buckets.getOrPut(hue / 30) { IntArray(5) }
                                bucket[0]++; bucket[1] += r; bucket[2] += g; bucket[3] += b; bucket[4] += sat
                            }
                            x += step
                        }
                        y += step
                    }
                    bmp.recycle()
                    if (total == 0L) return@use null
                    val dominant = Color(
                        (totalR / total).toInt(), (totalG / total).toInt(), (totalB / total).toInt()
                    )
                    val best = buckets.values.maxByOrNull { it[0] * 2 + it[4] / 10 }
                    val vibrant = if (best != null && best[0] > 0) Color(
                        best[1] / best[0], best[2] / best[0], best[3] / best[0]
                    ) else TotoColors.ElectricPurple
                    val second = buckets.values.sortedByDescending { it[0] }.getOrNull(1)
                    val muted = if (second != null && second[0] > 0) Color(
                        second[1] / second[0], second[2] / second[0], second[3] / second[0]
                    ) else TotoColors.Pink
                    ArtPalette(dominant, vibrant, muted)
                }
            }.getOrNull()
        }
        if (extracted != null) {
            if (paletteCache.size > 64) paletteCache.clear() // bounded cache
            paletteCache[artworkUri] = extracted
            palette = extracted
        }
    }
    return palette
}
