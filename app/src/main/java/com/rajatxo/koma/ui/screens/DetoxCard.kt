package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

private const val CORNER = 0.31f
private const val CORNER_CURVE = 2.7f
private const val CORNER_STEPS = 24

/** Smooth "squircle" outline of the card. */
val DetoxCardShape = GenericShape { size, _ -> squircle(size) }

/** Plain dark card, no border, light gathered at the top centre. */
fun Modifier.detoxCard(): Modifier = drawWithCache {
    val light = cachedLight(
        size.width.roundToInt().coerceAtLeast(1),
        size.height.roundToInt().coerceAtLeast(1),
    )
    val brush = ShaderBrush(ImageShader(light.asImageBitmap()))
    val outline = Path().apply { squircle(size) }
    onDrawBehind { drawPath(outline, brush) }
}

private fun Path.squircle(size: Size) {
    val r = size.minDimension * CORNER
    // Corner centre x, y and start angle, going clockwise from top-left.
    val corners = listOf(
        Triple(r, r, 180f),
        Triple(size.width - r, r, 270f),
        Triple(size.width - r, size.height - r, 0f),
        Triple(r, size.height - r, 90f),
    )
    var first = true
    for ((cx, cy, start) in corners) {
        for (i in 0..CORNER_STEPS) {
            val angle = (start + 90f * i / CORNER_STEPS) * (PI.toFloat() / 180f)
            val x = cx + r * bend(cos(angle))
            val y = cy + r * bend(sin(angle))
            if (first) moveTo(x, y) else lineTo(x, y)
            first = false
        }
    }
    close()
}

private fun bend(value: Float): Float = sign(value) * abs(value).pow(2f / CORNER_CURVE)

// All cards are the same size, so they share one bitmap.
private var lightCache: Bitmap? = null

private fun cachedLight(width: Int, height: Int): Bitmap =
    lightCache?.takeIf { it.width == width && it.height == height }
        ?: cardLight(width, height).also { lightCache = it }

private fun cardLight(width: Int, height: Int): Bitmap {
    val pixels = IntArray(width * height)
    val noise = Random(1) // tiny dither, prevents colour banding
    for (row in 0 until height) {
        val v = (row + 0.5f) / height
        for (col in 0 until width) {
            val u = (col + 0.5f) / width
            val fromCentre = abs(u - 0.5f)

            // Arch where the top light ends: higher in the middle, lower at the sides.
            val arch = 0.31f + 0.23f * ramp(0.26f, 0.50f, fromCentre)
            val hotSpot = exp(-(fromCentre / 0.27f).pow(2))
            val top = (1f - ramp(-0.08f, 1.08f, v / arch)) * (0.46f + 0.50f * hotSpot)

            // Faint light running down both sides.
            val side = (1f - ramp(0f, 0.17f, min(u, 1f - u))) *
                ramp(0.02f, 0.24f, v) * (1f - ramp(0.22f, 0.60f, v)) * 0.34f

            val amount = 1f - (1f - top) * (1f - side)
            val dither = noise.nextFloat() * 1.2f - 0.6f
            fun channel(dark: Int, lit: Int) =
                (dark + (lit - dark) * amount + dither).roundToInt().coerceIn(0, 255)

            pixels[row * width + col] = android.graphics.Color.rgb(
                channel(12, 146),
                channel(12, 146),
                channel(14, 157),
            )
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun ramp(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
