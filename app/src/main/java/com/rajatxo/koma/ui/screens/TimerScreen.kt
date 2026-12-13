package com.rajatxo.koma.ui.screens

import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val CenterY = 0.33f      // watch centre, fraction of screen height
private const val WidthF = 0.72f       // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius

/**
 * Timer page. The case, bezel and dial are a pre-rendered PNG
 * (res/drawable-nodpi/watch_silver.png), so the page draws instantly and the
 * metal stays crisp at any density. The number face and hands are drawn in code, over the PNG dial.
 *
 * The backdrop is TimerBackground (its own file). `CenterY` / `WidthF` place the
 * watch; `WidthF` zooms the whole clock.
 */
@Composable
fun TimerScreen() {
    val resources = LocalContext.current.resources
    val watch = remember {
        BitmapFactory.decodeResource(resources, R.drawable.watch_silver).asImageBitmap()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val r = w * WidthF / 2f
        val c = Offset(w / 2f, h * CenterY)

        TimerBackground()

        // The real time, re-read once a second. Hands follow it.
        val now by produceState(LocalTime.now()) {
            while (true) {
                value = LocalTime.now()
                delay(1000)
            }
        }
        val second = now.second
        val minute = now.minute + second / 60f
        val hour = (now.hour % 12) + minute / 60f

        Canvas(Modifier.fillMaxSize()) {
            // Bitmap geometry: case diameter is 2r, ring adds 0.75r above the centre.
            drawImage(
                image = watch,
                dstOffset = IntOffset(
                    (c.x - r * 1.05f).roundToInt(),
                    (c.y - r * 1.75f).roundToInt(),
                ),
                dstSize = IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()),
            )

            val d = r * Dial
            face(c, d)
            hand(c, d, hour * 30f, 0.52f, HourShape)
            hand(c, d, minute * 6f, 0.73f, MinuteShape)
            rotate(second * 6f, c) {
                val blue = Color(0xFF7D9BE8)
                drawLine(blue, c + Offset(0f, d * 0.18f), c - Offset(0f, d * 0.72f), d * 0.008f, StrokeCap.Round)
            }
            drawCircle(Color(0xFF8C9096), d * 0.045f, c)
            drawCircle(Color(0xFF111214), d * 0.018f, c)
            glass(c, r * Dial)
            flare(c + Offset(r * 0.70f, -r * 0.68f), r * 0.16f, 0.85f)
            flare(c + Offset(-r * 0.69f, r * 0.66f), r * 0.10f, 0.55f)
        }
    }
}

/** Timer face: ∞ at the top, then 5…55 running anticlockwise. */
private fun DrawScope.face(c: Offset, d: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF1C1D20), Color(0xFF070708)),
            center = c - Offset(0f, d * 0.25f), radius = d * 1.3f,
        ),
        d, c,
    )

    fun at(minute: Int, radius: Float): Offset {
        val a = Math.toRadians(minute * 6.0)
        return c - Offset(sin(a).toFloat(), cos(a).toFloat()) * (d * radius)
    }

    for (m in 0 until 60) {
        val major = m % 5 == 0
        drawLine(
            if (major) Color(0xFFD9DCE0) else Color(0xFF5E6167),
            at(m, if (major) 0.64f else 0.67f), at(m, 0.71f),
            d * if (major) 0.014f else 0.006f, StrokeCap.Round,
        )
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = -0.03f
    }
    val bounds = android.graphics.Rect()
    for (m in 0 until 60 step 5) {
        val label = if (m == 0) "∞" else m.toString()
        val size = d * if (m == 0) 0.23f else 0.135f
        paint.textSize = size
        paint.getTextBounds(label, 0, label.length, bounds)
        val p = at(m, 0.845f)
        val y = p.y - bounds.exactCenterY()
        val canvas = drawContext.canvas.nativeCanvas

        // drop shadow, top highlight, then the silver gradient
        paint.shader = null
        paint.color = android.graphics.Color.BLACK
        canvas.drawText(label, p.x, y + size * 0.07f, paint)
        paint.color = android.graphics.Color.WHITE
        canvas.drawText(label, p.x, y - size * 0.015f, paint)
        paint.shader = LinearGradient(
            0f, y + bounds.top, 0f, y + bounds.bottom,
            intArrayOf(0xFFF7F7F7.toInt(), 0xFFD2D2D2.toInt(), 0xFF777777.toInt()),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawText(label, p.x, y, paint)
    }
}

// Hand outlines traced from the reference art, as (position, half-width) pairs.
// Position 0 is the pivot and 1 is the tip; negative values are the tail.
private val MinuteShape = floatArrayOf(
    -0.341f, 0.017f, -0.334f, 0.029f, -0.320f, 0.043f, -0.303f, 0.051f,
    -0.289f, 0.052f, -0.275f, 0.051f, -0.256f, 0.044f, -0.242f, 0.033f,
    -0.233f, 0.021f, -0.221f, 0.016f, -0.211f, 0.016f, -0.200f, 0.019f,
    -0.190f, 0.029f, -0.185f, 0.028f, -0.176f, 0.017f, -0.162f, 0.011f,
    -0.079f, 0.009f, -0.070f, 0.010f, -0.058f, 0.015f, -0.049f, 0.027f,
    -0.032f, 0.042f, -0.023f, 0.047f, -0.004f, 0.051f, 0.020f, 0.047f,
    0.027f, 0.043f, 0.074f, 0.030f, 0.140f, 0.018f, 0.199f, 0.011f,
    0.261f, 0.010f, 0.296f, 0.011f, 0.357f, 0.018f, 0.438f, 0.036f,
    0.447f, 0.025f, 0.454f, 0.021f, 0.471f, 0.019f, 0.480f, 0.024f,
    0.492f, 0.039f, 0.499f, 0.045f, 0.513f, 0.052f, 0.525f, 0.055f,
    0.546f, 0.051f, 0.600f, 0.029f, 0.659f, 0.014f, 0.688f, 0.010f,
    0.773f, 0.007f, 0.992f, 0.008f, 0.999f, 0.004f,
)
private val HourShape = floatArrayOf(
    -0.481f, 0.018f, -0.471f, 0.041f, -0.454f, 0.058f, -0.434f, 0.069f,
    -0.401f, 0.075f, -0.384f, 0.073f, -0.364f, 0.065f, -0.347f, 0.054f,
    -0.327f, 0.031f, -0.314f, 0.024f, -0.290f, 0.023f, -0.280f, 0.027f,
    -0.270f, 0.039f, -0.264f, 0.042f, -0.244f, 0.023f, -0.223f, 0.014f,
    -0.120f, 0.013f, -0.100f, 0.018f, -0.067f, 0.061f, -0.050f, 0.074f,
    -0.020f, 0.085f, 0.000f, 0.087f, 0.014f, 0.086f, 0.044f, 0.076f,
    0.090f, 0.045f, 0.137f, 0.025f, 0.191f, 0.014f, 0.241f, 0.015f,
    0.291f, 0.024f, 0.334f, 0.041f, 0.341f, 0.040f, 0.358f, 0.027f,
    0.378f, 0.027f, 0.391f, 0.034f, 0.414f, 0.070f, 0.434f, 0.082f,
    0.468f, 0.088f, 0.488f, 0.083f, 0.565f, 0.041f, 0.618f, 0.024f,
    0.652f, 0.017f, 0.735f, 0.009f, 0.992f, 0.010f, 0.999f, 0.006f,
)

private fun DrawScope.hand(c: Offset, d: Float, angle: Float, len: Float, shape: FloatArray) {
    val l = d * len
    val path = Path().apply {
        moveTo(c.x, c.y - shape[0] * l)
        for (i in shape.indices step 2) lineTo(c.x + shape[i + 1] * l, c.y - shape[i] * l)
        for (i in shape.size - 2 downTo 0 step 2) lineTo(c.x - shape[i + 1] * l, c.y - shape[i] * l)
        close()
    }
    translate(-d * 0.018f, d * 0.03f) {
        rotate(angle, c) { drawPath(path, Color.Black.copy(alpha = 0.55f)) }
    }
    rotate(angle, c) {
        drawPath(
            path,
            Brush.horizontalGradient(
                listOf(Color.White, Color(0xFFD5D8DD), Color(0xFF8D929A)),
                startX = c.x - l * 0.08f, endX = c.x + l * 0.08f,
            ),
        )
    }
}

private fun DrawScope.glass(c: Offset, d: Float) {
    drawCircle(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.32f to Color.White.copy(alpha = 0.02f),
            0.75f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.04f),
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
