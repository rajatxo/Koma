package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val CardDark = Color(0xFF150F16)
private val FallbackAccent = Color(0xFF8E8E9A)
private const val GLOW_STEPS = 32

/** Dark card with a soft inner glow. Only the edge colour changes. */
fun Modifier.detoxGlow(accent: () -> Color): Modifier = drawWithCache {
    val bounds = size.toRect()
    val radius = CornerRadius(size.minDimension * 0.24f)
    val outer = RoundRect(bounds, radius)
    val shape = Path().apply { addRoundRect(outer) }

    // The glow is drawn once in white, then only tinted on each frame.
    val glow = ImageBitmap(
        size.width.toInt().coerceAtLeast(1),
        size.height.toInt().coerceAtLeast(1),
    )
    CanvasDrawScope().draw(this, layoutDirection, Canvas(glow), size) {
        // Stronger light from the top.
        drawPath(
            shape,
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.85f),
                0.42f to Color.White.copy(alpha = 0f),
            ),
        )
        // Stacked faint rings: brightest at the edge, fading inwards.
        for (i in 1..GLOW_STEPS) {
            val inset = size.minDimension * 0.19f * (i / GLOW_STEPS.toFloat()).pow(1.7f)
            val ring = Path().apply {
                fillType = PathFillType.EvenOdd
                addRoundRect(outer)
                addRoundRect(RoundRect(bounds.deflate(inset), radius))
            }
            drawPath(ring, Color.White.copy(alpha = 0.05f))
        }
    }

    onDrawBehind {
        drawPath(shape, CardDark)
        drawImage(glow, colorFilter = ColorFilter.tint(accent()))
    }
}

/** Card colour that follows the cover swipe, blending between two covers. */
@Composable
fun rememberDetoxAccent(pagerState: PagerState, covers: List<Int>): () -> Color {
    val context = LocalContext.current
    val accents by produceState(List(covers.size) { FallbackAccent }, covers) {
        value = withContext(Dispatchers.Default) {
            covers.map { res ->
                val options = BitmapFactory.Options().apply { inSampleSize = 8 }
                accentOf(BitmapFactory.decodeResource(context.resources, res, options))
            }
        }
    }
    return remember(pagerState, covers) {
        {
            val page = pagerState.currentPage
            val offset = pagerState.currentPageOffsetFraction
            val next = if (offset >= 0f) page + 1 else page - 1
            lerp(
                accents[page.mod(accents.size)],
                accents[next.mod(accents.size)],
                abs(offset),
            )
        }
    }
}

/** Most used colour of an image, ignoring black, white and grey. */
fun accentOf(bitmap: Bitmap?): Color {
    if (bitmap == null) return FallbackAccent
    val side = 64
    val pixels = IntArray(side * side)
    Bitmap.createScaledBitmap(bitmap, side, side, true)
        .getPixels(pixels, 0, side, 0, 0, side, side)

    val count = IntArray(24)
    val hue = FloatArray(24)
    val saturation = FloatArray(24)
    val hsv = FloatArray(3)
    for (pixel in pixels) {
        android.graphics.Color.colorToHSV(pixel, hsv)
        if (hsv[1] < 0.2f || hsv[2] < 0.15f) continue
        val bin = (hsv[0] / 15f).toInt() % 24
        count[bin]++
        hue[bin] += hsv[0]
        saturation[bin] += hsv[1]
    }

    val best = count.indices.maxBy { count[it] }
    if (count[best] < pixels.size / 50) return FallbackAccent
    return Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(
                hue[best] / count[best],
                (saturation[best] / count[best]).coerceIn(0.5f, 0.8f),
                0.85f,
            ),
        ),
    )
}

/** For gallery images (custom detox, later). Call from a background thread. */
fun accentOf(context: Context, uri: Uri): Color {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
    options.inSampleSize = max(1, min(options.outWidth, options.outHeight) / 128)
    options.inJustDecodeBounds = false
    val bitmap = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
    return accentOf(bitmap)
}
