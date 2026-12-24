package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawOutline
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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

// One fixed card colour pair, same grey as before, whatever cover is showing.
private val CardDark = Color(0xFF0C0C0E)
private val CardLight = Color(0xFF92929D)

/** Smooth "squircle" outline of the card. */
val DetoxCardShape = GenericShape { size, _ -> squircle(size) }

/** Card outline as a [Shape], so children can be clipped to the same shape. */
fun detoxCardShape(cornerRadiusPx: Float? = null): Shape = GenericShape { size, _ ->
    squircle(size, cornerRadiusPx)
}

/** Glossy glass rim matching the bottom nav capsule: lit top/bottom edge plus a top specular. */
fun Modifier.glossyRim(shape: Shape, strength: Float = 1f): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val stroke = 0.85.dp.toPx()
    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.16f * strength),
            0.45f to Color.White.copy(alpha = 0.04f * strength),
            0.78f to Color.White.copy(alpha = 0.04f * strength),
            1f to Color.White.copy(alpha = 0.20f * strength),
            startY = 0f,
            endY = size.height,
        ),
        style = Stroke(width = stroke),
    )
    clipRect(bottom = size.height * 0.34f) {
        drawOutline(
            outline = outline,
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = 0.24f * strength),
                1f to Color.Transparent,
                startX = 0f,
                endX = size.width,
            ),
            style = Stroke(width = stroke),
        )
    }
}

/** Dark card lit by the soft white light mask, tinted with one fixed grey. */
fun Modifier.detoxCard(cornerRadiusPx: Float? = null): Modifier = drawWithCache {
    val width = size.width.roundToInt().coerceAtLeast(1)
    val height = size.height.roundToInt().coerceAtLeast(1)
    val outline = Path().apply { squircle(size, cornerRadiusPx) }
    val dstSize = IntSize(width, height)
    onDrawBehind {
        clipPath(outline) {
            drawRect(CardDark)
            drawImage(
                image = sharedMask,
                dstOffset = IntOffset.Zero,
                dstSize = dstSize,
                colorFilter = ColorFilter.tint(CardLight),
            )
        }
    }
}

private fun Path.squircle(size: Size, cornerRadiusPx: Float? = null) {
    val r = (cornerRadiusPx ?: (size.minDimension * CORNER))
        .coerceAtMost(size.minDimension * 0.5f)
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

// The mask is smooth, so one small bitmap stretched to any card size looks identical.
private const val MASK_WIDTH = 256
private const val MASK_HEIGHT = 251 // 1.02 card aspect

private val sharedMask: ImageBitmap by lazy {
    lightMask(MASK_WIDTH, MASK_HEIGHT).asImageBitmap()
}

/** Build the card light mask ahead of time (e.g. during the splash). */
internal fun warmDetoxCardLight() {
    sharedMask
}

/** White pixels whose opacity is the amount of light on the card. */
private fun lightMask(width: Int, height: Int): Bitmap {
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

            // A little extra light in both upper corners.
            val corner = 0.16f *
                exp(-((fromCentre - 0.31f) / 0.13f).pow(2) - ((v - 0.20f) / 0.12f).pow(2))

            val amount = 1f - (1f - top) * (1f - side) * (1f - corner)
            val alpha = (amount * 255f + noise.nextFloat() - 0.5f)
                .roundToInt()
                .coerceIn(0, 255)
            pixels[row * width + col] = android.graphics.Color.argb(alpha, 255, 255, 255)
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun ramp(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
