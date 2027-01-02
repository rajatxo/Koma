package com.rajatxo.koma.ui.screens

import androidx.compose.runtime.rememberUpdatedState
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/** 1 = the approved speed. Lower is slower. */
private const val FogSpeed = 0.6f

/** The fog ends this far down the screen, below the watch. */
private const val FogEnd = 0.68f

/** The fade only starts here, so the watch never sits on a fading background. */
private const val FogFadeFrom = 0.56f

/** Fog is soft, so it is rendered small and stretched to the screen. */
private const val FrameWidth = 120
private const val FrameHeight = 267
private const val Tile = 256

/** Dense drifting fog, soft glows breaking through and slow shadows. While [hold] is true it stands still and costs nothing. */
@Composable
fun TimerBackground(animated: Boolean = true, visible: Boolean = true, hold: () -> Boolean = { false }) {
    val held by rememberUpdatedState(hold)
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(animated) {
        val fog = withContext(Dispatchers.Default) { fogTiles }
        val pixels = IntArray(FrameWidth * FrameHeight)
        if (!animated) {
            // Reduce motion: one still frame, then no more fog redraws.
            withContext(Dispatchers.Default) { fog.render(0f, pixels) }
            val bitmap = Bitmap.createBitmap(FrameWidth, FrameHeight, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, FrameWidth, 0, 0, FrameWidth, FrameHeight)
            frame = bitmap.asImageBitmap()
            return@LaunchedEffect
        }
        // Two buffers: one is on screen while the other is being filled.
        val buffers = List(2) { Bitmap.createBitmap(FrameWidth, FrameHeight, Bitmap.Config.ARGB_8888) }
        val images = buffers.map { it.asImageBitmap() }
        var back = 0
        var gone = 0f       // seconds of drift, without the times it was held
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            // First frame right away; then about 15 a second (the fog drifts slowly).
            if (last != 0L && held()) { last = now; continue }
            if (last != 0L && now - last < 64_000_000L) continue
            if (last != 0L) gone += ((now - last) / 1_000_000_000f).coerceAtMost(0.2f)
            last = now
            val seconds = gone * FogSpeed
            withContext(Dispatchers.Default) { fog.render(seconds, pixels) }
            buffers[back].setPixels(pixels, 0, FrameWidth, 0, 0, FrameWidth, FrameHeight)
            frame = images[back]
            back = 1 - back
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        drawRect(Page)
        if (!visible) return@Canvas
        val fogHeight = size.height * FogEnd
        frame?.let {
            drawImage(
                image = it,
                dstSize = IntSize(size.width.toInt(), fogHeight.toInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
        // Melt the fog's lower edge into the page, below the watch.
        val fadeFrom = size.height * FogFadeFrom
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                1f to Page,
                startY = fadeFrom,
                endY = fogHeight,
            ),
            topLeft = Offset(0f, fadeFrom),
            size = Size(size.width, fogHeight - fadeFrom),
        )
    }
}

private val Page = Color(0xFF080E10)

/** Built once, on a background thread, so the tab opens with the tiles ready. */
private val fogTiles by lazy { Fog() }

/** Call early (e.g. from Home) to pay the fog's setup cost before it is shown. */
fun warmTimerBackground() {
    fogTiles
}

private class Fog {
    private val first = noise(1, 4, 4)
    private val second = noise(2, 4, 4)
    private val warp = noise(3, 8, 3)
    private val dither = Random(9).let { r -> FloatArray(FrameWidth * FrameHeight) { r.nextFloat() } }

    fun render(t: Float, out: IntArray) {
        val breatheA = 1f + 0.10f * sin(t * 0.9f)
        val breatheB = 1f + 0.18f * sin(t * 0.7f + 2f)
        for (j in 0 until FrameHeight) {
            val v = (j + 0.5f) / FrameHeight
            val y = v * 1200f
            // background gradient, top to bottom
            val k = if (v < 0.5f) v * 2f else (v - 0.5f) * 2f
            val baseR = if (v < 0.5f) mix(17f, 9f, k) else mix(9f, 2f, k)
            val baseG = if (v < 0.5f) mix(27f, 16f, k) else mix(16f, 4f, k)
            val baseB = if (v < 0.5f) mix(29f, 18f, k) else mix(18f, 5f, k)
            val floorFade = 1f - 0.55f * smooth(0.55f, 1f, v)

            for (i in 0 until FrameWidth) {
                val u = (i + 0.5f) / FrameWidth
                val x = u * 540f
                val wx = sample(warp, x * 0.22f + t * 5f, y * 0.22f + t * 3f) - 0.5f
                val wy = sample(warp, x * 0.22f + 80f, y * 0.22f - t * 4f) - 0.5f
                val a = sample(first, x * 0.30f - t * 11f + wx * 60f, y * 0.30f + t * 6f + wy * 60f)
                val b = sample(second, x * 0.52f + t * 15f + wy * 50f, y * 0.52f + t * 9f + wx * 50f)
                val dense = smooth(0.30f, 0.74f, a * 0.62f + b * 0.38f)
                val shadow = smooth(0.40f, 0.68f, sample(second, x * 0.16f + t * 9f + 40f, y * 0.16f + t * 2f))

                val glow = glow(u, v, 0.82f, 0.10f, 0.55f, 0.20f) * breatheA +
                    glow(u, v, 0.12f, 0.42f, 0.36f, 0.13f) * 0.34f * breatheB +
                    glow(u, v, 0.72f, 0.66f, 0.45f, 0.10f) * 0.16f * breatheA
                val through = glow * (1.25f - 0.85f * dense) * (1f - 0.55f * shadow) * 0.55f
                val core = glow(u, v, 0.84f, 0.08f, 0.16f, 0.06f) * breatheA * (1f - 0.6f * dense) * 0.8f
                val body = dense * (0.11f + 0.55f * glow) * (1f - 0.6f * shadow) * floorFade

                val index = j * FrameWidth + i
                val d = dither[index]
                val red = channel(baseR, body * 147f, through * 134f + core * 230f, d)
                val green = channel(baseG, body * 172f, through * 179f + core * 255f, d)
                val blue = channel(baseB, body * 169f, through * 166f + core * 245f, d)
                out[index] = (255 shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }
    }

    /** Adds the fog, then screens the light on top. Values are 0..255. */
    private fun channel(base: Float, fog: Float, light: Float, dither: Float): Int {
        val under = (base + fog).coerceIn(0f, 255f)
        val top = light.coerceIn(0f, 255f)
        return (255f - (255f - under) * (255f - top) / 255f + dither).toInt().coerceIn(0, 255)
    }

    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun smooth(from: Float, to: Float, x: Float): Float {
        val q = ((x - from) / (to - from)).coerceIn(0f, 1f)
        return q * q * (3f - 2f * q)
    }

    private fun glow(u: Float, v: Float, cx: Float, cy: Float, rx: Float, ry: Float): Float {
        val dx = (u - cx) / rx
        val dy = (v - cy) / ry
        return exp(-dx * dx - dy * dy)
    }

    /** Smooth lookup in a seamless tile. */
    private fun sample(tile: FloatArray, x: Float, y: Float): Float {
        val xf = floor(x)
        val yf = floor(y)
        val fx = x - xf
        val fy = y - yf
        val x0 = xf.toInt() and (Tile - 1)
        val y0 = yf.toInt() and (Tile - 1)
        val x1 = (x0 + 1) and (Tile - 1)
        val y1 = (y0 + 1) and (Tile - 1)
        val top = mix(tile[y0 * Tile + x0], tile[y0 * Tile + x1], fx)
        val bottom = mix(tile[y1 * Tile + x0], tile[y1 * Tile + x1], fx)
        return mix(top, bottom, fy)
    }

    private fun noise(seed: Int, startPeriod: Int, octaves: Int): FloatArray {
        val random = Random(seed)
        val grid = FloatArray(64 * 64) { random.nextFloat() }
        fun fade(f: Float) = f * f * f * (f * (f * 6f - 15f) + 10f)
        return FloatArray(Tile * Tile) { index ->
            val u = (index % Tile) / Tile.toFloat()
            val v = (index / Tile) / Tile.toFloat()
            var sum = 0f
            var total = 0f
            var amplitude = 0.5f
            var period = startPeriod
            repeat(octaves) {
                val x = u * period
                val y = v * period
                val xi = x.toInt()
                val yi = y.toInt()
                val fx = fade(x - xi)
                val fy = fade(y - yi)
                fun at(a: Int, b: Int) = grid[(b % period) * 64 + (a % period)]
                val top = mix(at(xi, yi), at(xi + 1, yi), fx)
                val bottom = mix(at(xi, yi + 1), at(xi + 1, yi + 1), fx)
                sum += amplitude * mix(top, bottom, fy)
                total += amplitude
                amplitude *= 0.5f
                period *= 2
            }
            sum / total
        }
    }
}
