package com.rajatxo.koma.ui.screens

import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import kotlin.math.*
import kotlinx.coroutines.delay

private const val CenterY = 0.33f      // watch centre, fraction of screen height
private const val WidthF = 0.72f       // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius
private const val ColorRadius = 0.73f  // colour ends where the minute hand tip reaches
private const val Speed = 1f           // testing: 60f makes one minute pass each second
private const val Dim = 0.85f          // the wedges sit back from full brightness
private const val Stops = 24           // samples in one turn's fade

private val Green = listOf(Color(0xFFE3EF26), Color(0xFFE2FBCE))
private val Red = listOf(Color(0xFFDC0000), Color(0xFFBD0000))
private val Yellow = listOf(Color(0xFFF9D65C), Color(0xFFE0A80B))
private val Orange = listOf(Color(0xFFF59B45), Color(0xFFD2681B))
private val Layers = listOf(Red, Yellow, Orange) // 1st, 2nd, 3rd hour
private val Tick = Color(0xFFD9DCE0)

@Composable
fun TimerScreen() {
    val resources = LocalContext.current.resources
    val watch = remember {
        BitmapFactory.decodeResource(resources, R.drawable.watch_silver).asImageBitmap()
    }

    var minutes by rememberSaveable { mutableIntStateOf(0) }   // your time picker will set this
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var done by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val running = startedAt > 0L
    val total = minutes * 60f
    val elapsed = if (running) ((now - startedAt) / 1000f * Speed).coerceIn(0f, total) else 0f

    LaunchedEffect(startedAt) {
        while (startedAt > 0L) {
            now = SystemClock.elapsedRealtime()
            if ((now - startedAt) * Speed >= minutes * 60_000f) {
                done = true
                startedAt = 0L
            }
            delay(50)
        }
    }

    // Seconds left, as shown on the dial. It glides when a time is picked.
    val shown by animateFloatAsState(
        targetValue = if (done) 0f else total - elapsed,
        animationSpec = if (running) snap<Float>() else tween<Float>(700),
        label = "remaining",
    )
    val hourAngle by animateFloatAsState(-floor((shown + 0.5f) / 3600f) * 30f, label = "hour")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val r = constraints.maxWidth * WidthF / 2f
        val c = Offset(constraints.maxWidth / 2f, constraints.maxHeight * CenterY)

        TimerBackground()

        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                // Temporary test controls until the time picker exists.
                detectTapGestures(
                    onTap = {
                        if (startedAt == 0L) {
                            done = false
                            minutes = when (minutes) { 0 -> 30; 30 -> 40; 40 -> 80; else -> 0 }
                        }
                    },
                    onLongPress = {
                        if (startedAt > 0L) {
                            startedAt = 0L
                        } else if (minutes > 0) {
                            done = false
                            now = SystemClock.elapsedRealtime()
                            startedAt = now
                        }
                    },
                )
            },
        ) {
            drawImage(
                image = watch,
                dstOffset = IntOffset((c.x - r * 1.05f).roundToInt(), (c.y - r * 1.75f).roundToInt()),
                dstSize = IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()),
            )
            val d = r * Dial

            // The hand is the boundary the colour ends at, and everything fades away from it.
            val layer = if (shown > 0f) ceil(shown / 3600f).toInt() - 1 else 0
            val mark = if (shown > 0f) shown - layer * 3600f else 0f
            val used = min(total - layer * 3600f, 3600f)
            val under = { p: Float ->
                when {
                    shown <= 0f -> null
                    p <= mark + 15f -> Layers[layer % Layers.size]
                    running && p <= used -> Green
                    layer > 0 -> Layers[(layer - 1) % Layers.size]
                    else -> null
                }
            }

            dial(c, d)
            if (done) {
                sector(c, d, 0f, min(total, 3600f), Green, 0f)
            } else if (shown > 0f) {
                if (layer > 0) sector(c, d, 0f, 3600f, Layers[(layer - 1) % Layers.size], mark)
                if (running) sector(c, d, mark, used, Green, mark)
                sector(c, d, 0f, mark, Layers[layer % Layers.size], mark)
            }
            ticks(c, d, mark) { p -> under(p) }
            numbers(c, d)

            hand(c, d, hourAngle, 0.52f, HourShape)
            hand(c, d, -shown / 10f, 0.73f, MinuteShape)
            rotate(if (running) -shown * 6f else 0f, c) {
                drawLine(Color(0xFF7D9BE8), c + Offset(0f, d * 0.18f), c - Offset(0f, d * 0.72f), d * 0.008f, StrokeCap.Round)
            }
            drawCircle(Color(0xFF8C9096), d * 0.045f, c)
            drawCircle(Color(0xFF111214), d * 0.018f, c)
            glass(c, r * Dial)
            flare(c + Offset(r * 0.70f, -r * 0.68f), r * 0.16f, 0.85f)
            flare(c + Offset(-r * 0.69f, r * 0.66f), r * 0.10f, 0.55f)
        }
    }
}

/** Dark dial, over the PNG dial. */
private fun DrawScope.dial(c: Offset, d: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF1C1D20), Color(0xFF070708)),
            center = c - Offset(0f, d * 0.25f), radius = d * 1.3f,
        ),
        d, c,
    )
}

/**
 * Sector from `from` to `to` seconds, anticlockwise from ∞. One turn is one hour.
 * Brightest at `anchor` (the hand) and fading out with distance from it.
 */
private fun DrawScope.sector(c: Offset, d: Float, from: Float, to: Float, colors: List<Color>, anchor: Float) {
    if (to <= from) return
    val at = ((-90f - anchor / 10f) / 360f).mod(1f)
    val stops = Array(Stops + 1) { i ->
        val x = i / Stops.toFloat()
        x to shade(colors, 1f - ((at - x).mod(1f)))
    }
    val radius = d * ColorRadius
    drawArc(
        brush = Brush.sweepGradient(*stops, center = c),
        startAngle = -90f - from / 10f,
        sweepAngle = -(to - from) / 10f,
        useCenter = true,
        topLeft = c - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
    )
}

/** t = 1 at the hand, 0 one full turn behind it. */
private fun shade(colors: List<Color>, t: Float): Color {
    val base = lerp(colors[1], colors[0], t)
    return Color(base.red * Dim, base.green * Dim, base.blue * Dim, 0.06f + 0.86f * t)
}

/** Minute marks, inked black where the colour under them is bright. */
private fun DrawScope.ticks(c: Offset, d: Float, anchor: Float, under: (Float) -> List<Color>?) {
    for (m in 0 until 60) {
        val major = m % 5 == 0
        val p = m * 60f
        val a = Math.toRadians(m * 6.0)
        fun at(radius: Float) = c - Offset(sin(a).toFloat(), cos(a).toFloat()) * (d * radius)

        val colors = under(p)
        val color = if (colors == null) {
            Tick.copy(alpha = if (major) 1f else 0.45f)
        } else {
            val t = 1f - ((p - anchor) / 3600f).mod(1f)
            val lit = shade(colors, t)
            val luma = (0.3f * lit.red + 0.59f * lit.green + 0.11f * lit.blue) * lit.alpha
            if (luma > 0.30f) Color.Black.copy(alpha = if (major) 0.75f else 0.4f)
            else Tick.copy(alpha = if (major) 1f else 0.45f)
        }
        drawLine(
            color,
            at(if (major) 0.64f else 0.67f), at(0.71f),
            d * if (major) 0.014f else 0.006f, StrokeCap.Round,
        )
    }
}

/** Silver labels: ∞ at the top, then 5…55 running anticlockwise. */
private fun DrawScope.numbers(c: Offset, d: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = -0.03f
    }
    val bounds = android.graphics.Rect()
    val canvas = drawContext.canvas.nativeCanvas
    for (m in 0 until 60 step 5) {
        val label = if (m == 0) "∞" else m.toString()
        val size = d * if (m == 0) 0.23f else 0.135f
        paint.textSize = size
        paint.getTextBounds(label, 0, label.length, bounds)
        val a = Math.toRadians(m * 6.0)
        val x = c.x - sin(a).toFloat() * d * 0.845f
        val y = c.y - cos(a).toFloat() * d * 0.845f - bounds.exactCenterY()

        // drop shadow, top highlight, then the silver gradient
        paint.shader = null
        paint.color = android.graphics.Color.BLACK
        canvas.drawText(label, x, y + size * 0.07f, paint)
        paint.color = android.graphics.Color.WHITE
        canvas.drawText(label, x, y - size * 0.015f, paint)
        paint.shader = LinearGradient(
            0f, y + bounds.top, 0f, y + bounds.bottom,
            intArrayOf(0xFFF7F7F7.toInt(), 0xFFD2D2D2.toInt(), 0xFF777777.toInt()),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawText(label, x, y, paint)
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
    val box = Rect(c, d * 0.91f)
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
