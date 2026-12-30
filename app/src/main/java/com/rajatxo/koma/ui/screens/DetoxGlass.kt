package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/*
 * The Card Balance look (smoky glass, lit edges, silver glow underneath) for boxes of any size.
 *
 * The light is painted once on a small board. Each box then stretches only the middle of it, like a
 * nine-patch, so the edges keep their softness on a small square as well as on a very tall card.
 */

private val Smoke = arrayOf(
    0f to Color(0xFF26252B), 0.17f to Color(0xFF222128), 0.29f to Color(0xFF1E1D24), 0.40f to Color(0xFF19181F), 0.52f to Color(0xFF17161B),
    0.63f to Color(0xFF131215), 0.75f to Color(0xFF0E0D10), 0.86f to Color(0xFF0A090C), 1f to Color(0xFF0A090C),
)
private val Rim = arrayOf(0f to Color(0x40FFFFFF), 0.3f to Color(0x18FFFFFF), 0.7f to Color(0x1CFFFFFF), 1f to Color(0x50FFFFFF))

private fun Path.softCorners(size: Size, radius: Float) {
    val r = radius.coerceAtMost(size.minDimension / 2f)
    fun corner(cx: Float, cy: Float, from: Double) {
        for (i in 0..24) {
            val a = from + PI / 2 * i / 24
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            val x = cx + r * sign(c) * abs(c).pow(2f / 2.3f); val y = cy + r * sign(s) * abs(s).pow(2f / 2.3f)
            if (isEmpty) moveTo(x, y) else lineTo(x, y)
        }
    }
    corner(r, r, PI); corner(size.width - r, r, 1.5 * PI); corner(size.width - r, size.height - r, 0.0); corner(r, size.height - r, 0.5 * PI)
    close()
}

/** The outline of a glass box. */
internal fun glassShape(radius: Dp): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply { softCorners(size, with(density) { radius.toPx() }) })
}

// ---------- the light, painted once ----------

private const val Corner = 72f        // board: corner radius
private const val Slice = 112f        // board: the part next to an edge that is never stretched
private const val Board = 260f
private const val Around = 72f        // board: room for the glow
private const val Scale = 0.5f        // light has no detail, half size is plenty

private class GlassLight(val color: Long, val y: Float, val sigma: Float)

private val InnerLight = listOf(GlassLight(0xAEE8E8F0, 14f, 16f), GlassLight(0x38E8E8EE, -1f, 5f), GlassLight(0x24FFFFFF, 0f, 4f))
private val OuterLight = listOf(GlassLight(0x78E6E6EE, 7f, 8f), GlassLight(0x1EE6E6EE, 30f, 24f), GlassLight(0x12FFFFFF, 0f, 4f))

private fun board(x: Float, y: Float, w: Float, h: Float, r: Float) = Path().apply { softCorners(Size(w, h), r); translate(Offset(x, y)) }.asAndroidPath()
private fun blur(sigma: Float) = BlurMaskFilter(max(0.1f, (sigma * Scale - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL)

private val innerArt: ImageBitmap by lazy {
    val n = (Board * Scale).roundToInt()
    val bitmap = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bitmap)
    c.scale(Scale, Scale)
    InnerLight.forEach { l ->
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = l.color.toInt(); p.maskFilter = blur(l.sigma)
        val wide = if (l.y != 0f) l.sigma * 1.1f else 0f
        val frame = android.graphics.Path()
        frame.addRect(-90f, -90f, Board + 90f, Board + 90f, android.graphics.Path.Direction.CW)
        frame.addPath(board(-wide, l.y, Board + 2 * wide, Board, Corner + wide * 0.6f))
        frame.fillType = android.graphics.Path.FillType.EVEN_ODD
        c.drawPath(frame, p)
    }
    bitmap.asImageBitmap()
}

private val outerArt: ImageBitmap by lazy {
    val n = ((Board + 2 * Around) * Scale).roundToInt()
    val bitmap = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bitmap)
    c.scale(Scale, Scale); c.translate(Around, Around)
    OuterLight.forEach { l ->
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = l.color.toInt(); p.maskFilter = blur(l.sigma)
        val slim = if (l.y > 0f) l.sigma * 1.15f else 0f       // lower lights are narrower, so they shine down
        c.drawPath(board(slim, l.y, Board - 2 * slim, Board, Corner), p)
    }
    // nothing shines through the box itself
    val cut = Paint(Paint.ANTI_ALIAS_FLAG); cut.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    c.drawPath(board(1f, 1f, Board - 2f, Board - 2f, Corner), cut)
    bitmap.asImageBitmap()
}

/** Paint the light ahead of time, e.g. during the splash. */
internal fun warmDetoxGlass() { innerArt; outerArt }

private fun DrawScope.nine(art: ImageBitmap, to: Rect, slice: Float, edge: Float) {
    val s = (slice * Scale).roundToInt()
    val e = edge.coerceAtMost(minOf(to.width, to.height) / 2f)
    val sx = intArrayOf(0, s, art.width - s, art.width); val sy = intArrayOf(0, s, art.height - s, art.height)
    val dx = intArrayOf(to.left.roundToInt(), (to.left + e).roundToInt(), (to.right - e).roundToInt(), to.right.roundToInt())
    val dy = intArrayOf(to.top.roundToInt(), (to.top + e).roundToInt(), (to.bottom - e).roundToInt(), to.bottom.roundToInt())
    for (j in 0..2) for (i in 0..2) {
        val w = dx[i + 1] - dx[i]; val h = dy[j + 1] - dy[j]
        if (w <= 0 || h <= 0) continue
        drawImage(
            art, srcOffset = IntOffset(sx[i], sy[j]), srcSize = IntSize(sx[i + 1] - sx[i], sy[j + 1] - sy[j]),
            dstOffset = IntOffset(dx[i], dy[j]), dstSize = IntSize(w, h), filterQuality = FilterQuality.Low,
        )
    }
}

/** The glass background with its glow. The glow reaches outside the box, so put this before any clip. */
internal fun Modifier.glassBox(radius: Dp): Modifier = drawWithCache {
    val r = radius.toPx()
    val k = r / Corner
    val outline = Path().apply { softCorners(size, r) }
    val fill = Brush.verticalGradient(*Smoke)
    val rim = Brush.verticalGradient(*Rim)
    val m = Around * k
    onDrawBehind {
        nine(outerArt, Rect(-m, -m, size.width + m, size.height + m), Slice + Around, (Slice + Around) * k)
        clipPath(outline) {
            drawRect(fill)
            nine(innerArt, Rect(0f, 0f, size.width, size.height), Slice, Slice * k)
        }
        drawPath(outline, rim, style = Stroke(max(1f, 1.2f * density)))
    }
}

// ---------- haptics ----------

internal fun View.detoxTap() { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

internal fun View.detoxToggle(on: Boolean) {
    performHapticFeedback(
        if (android.os.Build.VERSION.SDK_INT >= 34) (if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF)
        else HapticFeedbackConstants.CONTEXT_CLICK,
    )
}
