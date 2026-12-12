package com.rajatxo.koma.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import kotlin.math.roundToInt

private const val CenterY = 0.31f      // watch centre, fraction of screen height
private const val WidthF = 0.68f       // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius

/**
 * Timer page. The case, bezel and dial are a pre-rendered PNG
 * (res/drawable-nodpi/watch_silver.png), so the page draws instantly and the
 * metal stays crisp at any density. Only the hands are drawn per frame.
 *
 * The watch is composited straight onto the page, so the shared glow background
 * shows through around it. `CenterY` / `WidthF` place it.
 */
@Composable
fun TimerScreen(seconds: Int = 10 * 3600 + 10 * 60 + 35) {
    val resources = LocalContext.current.resources
    val watch = remember {
        BitmapFactory.decodeResource(resources, R.drawable.watch_silver).asImageBitmap()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val r = w * WidthF / 2f

        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(w / 2f, h * CenterY)

            // The page's glow: a soft white halo around the watch, in place of the
            // top-of-screen gradient the other tabs use.
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color.White.copy(alpha = 0.10f),
                    0.35f to Color.White.copy(alpha = 0.05f),
                    1f to Color.Transparent,
                    center = c,
                    radius = r * 1.95f,
                ),
                radius = r * 1.95f,
                center = c,
            )

            // Bitmap geometry: case diameter is 2r, ring adds 0.75r above the centre.
            drawImage(
                image = watch,
                dstOffset = IntOffset(
                    (c.x - r * 1.05f).roundToInt(),
                    (c.y - r * 1.75f).roundToInt(),
                ),
                dstSize = IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()),
            )

            val s = seconds % 60
            val m = seconds / 60f % 60f
            val hr = seconds / 3600f % 12f
            val dark = Color(0xFF12151A)
            val shine = Color(0xFFAEB6C2)
            hand(c, r * Dial, hr * 30f, 0.52f, 0.040f, dark, shine, true)
            hand(c, r * Dial, m * 6f, 0.84f, 0.028f, dark, shine, true)
            hand(c, r * Dial, s * 6f, 0.86f, 0.010f, Color(0xFF0E1C45), Color(0xFF7D9BE8), false)
            drawCircle(dark, r * 0.05f, c)
            drawCircle(shine, r * 0.022f, c)
            glass(c, r * Dial)
            flare(c + Offset(r * 0.70f, -r * 0.68f), r * 0.16f, 0.85f)
            flare(c + Offset(-r * 0.69f, r * 0.66f), r * 0.10f, 0.55f)
        }
    }
}

private fun DrawScope.hand(
    c: Offset, d: Float, angle: Float, len: Float, width: Float,
    dark: Color, shine: Color, ornate: Boolean,
) {
    fun body(color: Color, scale: Float) {
        val w = d * width * scale
        val shaft = Path().apply {
            moveTo(c.x - w / 2, c.y + d * 0.14f)
            lineTo(c.x - w * 0.3f, c.y - d * len * 0.72f)
            lineTo(c.x, c.y - d * len)
            lineTo(c.x + w * 0.3f, c.y - d * len * 0.72f)
            lineTo(c.x + w / 2, c.y + d * 0.14f)
            close()
        }
        drawPath(shaft, color)
        if (!ornate) {
            drawCircle(color, d * 0.022f * scale, Offset(c.x, c.y + d * 0.19f))
            return
        }
        for (side in floatArrayOf(-1f, 1f)) {
            for ((at, k, up) in listOf(Triple(-len * 0.45f, 1f, 1f), Triple(0.12f, 0.55f, -1f))) {
                fun x(v: Float) = c.x + side * v * k * d
                fun y(v: Float) = c.y + (at + up * v * k) * d
                val curl = Path().apply {
                    moveTo(x(0f), y(0f))
                    cubicTo(x(0.015f), y(-0.085f), x(0.115f), y(-0.095f), x(0.108f), y(-0.02f))
                    cubicTo(x(0.105f), y(0.025f), x(0.045f), y(0.022f), x(0.048f), y(-0.018f))
                    cubicTo(x(0.052f), y(-0.043f), x(0.085f), y(-0.035f), x(0.080f), y(-0.016f))
                }
                drawPath(curl, color, style = Stroke(d * 0.018f * k * scale, cap = StrokeCap.Round))
            }
        }
        val by = c.y - d * len * 0.68f
        val bud = Path().apply {
            moveTo(c.x, by - d * 0.055f)
            lineTo(c.x + d * 0.030f * scale, by)
            lineTo(c.x, by + d * 0.055f)
            lineTo(c.x - d * 0.030f * scale, by)
            close()
        }
        drawPath(bud, color)
    }
    translate(-d * 0.022f, d * 0.035f) { rotate(angle, c) { body(Color.Black.copy(alpha = 0.28f), 1.1f) } }
    rotate(angle, c) {
        body(dark, 1f)
        drawLine(shine.copy(alpha = 0.7f), c, Offset(c.x, c.y - d * len * 0.9f), d * width * 0.16f)
    }
}

private fun DrawScope.glass(c: Offset, d: Float) {
    drawCircle(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.26f),
            0.32f to Color.White.copy(alpha = 0.04f),
            0.75f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.10f),
            start = c + Offset(-d * 0.7f, -d * 0.7f),
            end = c + Offset(d * 0.7f, d * 0.7f),
        ),
        d, c,
    )
    val box = androidx.compose.ui.geometry.Rect(c, d * 0.91f)
    drawArc(
        Color.White.copy(alpha = 0.55f), 198f, 62f, false, box.topLeft, box.size,
        style = Stroke(d * 0.018f, cap = StrokeCap.Round),
    )
    drawCircle(Color.Black.copy(alpha = 0.18f), d * 0.975f, c, style = Stroke(d * 0.05f))
}

private fun DrawScope.flare(at: Offset, size: Float, strength: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = strength),
            0.18f to Color.White.copy(alpha = strength * 0.3f),
            1f to Color.Transparent,
            center = at, radius = size,
        ),
        size, at, blendMode = BlendMode.Screen,
    )
}
