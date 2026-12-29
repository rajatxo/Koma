package com.rajatxo.koma.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Hand angles in degrees, clockwise from 12 o'clock. */
@Immutable
data class WatchHandAngles(val hour: Float, val minute: Float, val second: Float) {
    companion object {
        fun of(hour: Int, minute: Int, second: Int) = WatchHandAngles(
            hour = (hour % 12) * 30f + minute * 0.5f + second / 120f,
            minute = minute * 6f + second * 0.1f,
            second = second * 6f,
        )
    }
}

/** The current local time as hand angles, updated once a second. */
@Composable
fun rememberCurrentHandAngles(): State<WatchHandAngles> {
    fun now(): WatchHandAngles = Calendar.getInstance().run {
        WatchHandAngles.of(get(Calendar.HOUR_OF_DAY), get(Calendar.MINUTE), get(Calendar.SECOND))
    }
    return produceState(initialValue = now()) {
        while (true) {
            delay(1000L - System.currentTimeMillis() % 1000L)
            value = now()
        }
    }
}

/**
 * Silver pocket watch with a teal-lit dial and live hands, transparent background.
 * Drawn with standard Compose Canvas so it works on every supported Android version.
 *
 * @param handAngles read while drawing, so changing it never recomposes the watch
 * @param watchWidth overall width; height follows (width x 1.4)
 * @param metallicIntensity contrast of the metal highlights: 0 = satin, 1 = default, about 1.5 = hard chrome
 * @param dialIllumination brightness of the dial grid: 0 = off, 1 = default
 * @param tealAccent teal in the dial and rim: 0 = plain silver, 1 = default
 */
@Composable
fun MetallicPocketWatch(
    handAngles: () -> WatchHandAngles,
    watchWidth: Dp,
    modifier: Modifier = Modifier,
    metallicIntensity: Float = 1f,
    dialIllumination: Float = 1f,
    tealAccent: Float = 1f,
) {
    Canvas(modifier.width(watchWidth).aspectRatio(WATCH_ASPECT)) {
        val metal = metallicIntensity.coerceIn(0f, 2f)
        val glow = dialIllumination.coerceIn(0f, 2f)
        val tealK = tealAccent.coerceIn(0f, 2f)
        val w = size.width
        val cx = w * 0.5f
        val cy = w * 0.895f
        val r = w * 0.469f
        val dialR = r * 0.82f

        val teal = Color(0xFF58C9CB)
        val tealDeep = Color(0xFF0A3B41)
        val copper = Color(0xFFB8513E)
        val silverLight = Color(0xFFF3F7F9)
        val silverMid = Color(0xFFB6C3CC)
        val silverDark = Color(0xFF4C5660)
        val graphite = Color(0xFF252B31)

        val silverH = Brush.linearGradient(
            colors = listOf(silverLight, Color(0xFF8E9DA8), silverMid, Color(0xFF354049), silverLight),
            start = Offset(cx - w * 0.11f, 0f),
            end = Offset(cx + w * 0.11f, 0f),
        )
        val silverD = Brush.linearGradient(
            colors = listOf(
                Color(0xFFE9EFF3),
                Color(0xFF9BA8B3),
                Color(0xFF3D4851),
                Color(0xFFB4C1CB),
                Color(0xFF2A323A),
                Color(0xFFDDE6EC),
            ),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r),
        )

        // Hoop, crown and stem above the case.
        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = w * 0.121f,
            center = Offset(cx, w * 0.152f),
            style = Stroke(width = w * 0.034f),
        )
        drawCircle(
            brush = silverH,
            radius = w * 0.115f,
            center = Offset(cx, w * 0.145f),
            style = Stroke(width = w * 0.032f),
        )
        drawRoundRect(
            brush = silverH,
            topLeft = Offset(cx - w * 0.05f, w * 0.375f),
            size = Size(w * 0.10f, w * 0.065f),
            cornerRadius = CornerRadius(w * 0.012f, w * 0.012f),
        )
        drawRoundRect(
            brush = silverH,
            topLeft = Offset(cx - w * 0.10f, w * 0.326f),
            size = Size(w * 0.20f, w * 0.058f),
            cornerRadius = CornerRadius(w * 0.022f, w * 0.022f),
        )
        drawRoundRect(
            brush = silverH,
            topLeft = Offset(cx - w * 0.072f, w * 0.262f),
            size = Size(w * 0.144f, w * 0.082f),
            cornerRadius = CornerRadius(w * 0.020f, w * 0.020f),
        )
        for (i in -4..4) {
            val x = cx + i * w * 0.014f
            drawLine(
                color = silverDark.copy(alpha = 0.65f),
                start = Offset(x, w * 0.272f),
                end = Offset(x, w * 0.334f),
                strokeWidth = w * 0.004f,
            )
        }

        // Case.
        drawCircle(
            color = Color.Black.copy(alpha = 0.50f),
            radius = r * 1.045f,
            center = Offset(cx, cy + w * 0.018f),
        )
        drawCircle(brush = silverD, radius = r, center = Offset(cx, cy))
        drawCircle(
            color = Color(0xFF283038),
            radius = r * 0.955f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.030f),
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(silverLight, silverMid, Color(0xFF6D7A84), silverLight),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r),
            ),
            radius = r * 0.975f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.012f, cap = StrokeCap.Round),
        )
        drawCircle(
            color = Color.White.copy(alpha = (0.10f + 0.12f * metal).coerceIn(0f, 0.4f)),
            radius = r * 0.915f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.007f),
        )
        drawCircle(
            color = Color(0xFF090D10),
            radius = r * 0.855f,
            center = Offset(cx, cy),
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF7E8B95), Color(0xFFDCE5EA), Color(0xFF48535C)),
                start = Offset(cx - r * 0.9f, cy - r * 0.9f),
                end = Offset(cx + r * 0.9f, cy + r * 0.9f),
            ),
            radius = r * 0.855f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.012f),
        )

        // Dial.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF114449),
                    Color(0xFF061B1E),
                    Color(0xFF020A0C),
                    Color(0xFF010506),
                ),
                center = Offset(cx, cy),
                radius = dialR,
            ),
            radius = dialR,
            center = Offset(cx, cy),
        )

        val dialClip = Path().apply {
            addOval(Rect(Offset(cx - dialR, cy - dialR), Size(dialR * 2f, dialR * 2f)))
        }
        clipPath(dialClip) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        teal.copy(alpha = (0.30f * glow * tealK).coerceIn(0f, 0.55f)),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = dialR * 0.6f,
                ),
                radius = dialR * 0.6f,
                center = Offset(cx, cy),
            )
            for (f in listOf(0.18f, 0.30f, 0.43f, 0.56f, 0.69f, 0.82f, 0.92f)) {
                drawCircle(
                    color = teal.copy(alpha = (0.22f * glow * tealK).coerceIn(0f, 0.45f)),
                    radius = dialR * f,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (f == 0.69f || f == 0.92f) w * 0.0055f else w * 0.0035f),
                )
            }
            for (i in 0 until 24) {
                val a = Math.toRadians(i * 15.0 - 90.0)
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                val inner = dialR * 0.20f
                val outer = dialR * 0.79f
                drawLine(
                    color = teal.copy(alpha = (if (i % 3 == 0) 0.28f else 0.15f) * glow * tealK),
                    start = Offset(cx + ca * inner, cy + sa * inner),
                    end = Offset(cx + ca * outer, cy + sa * outer),
                    strokeWidth = if (i % 3 == 0) w * 0.0045f else w * 0.003f,
                )
            }
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0 - 90.0)
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                val major = i % 5 == 0
                val inner = dialR * if (major) 0.845f else 0.885f
                val outer = dialR * 0.955f
                drawLine(
                    color = if (major) Color(0xFFB7ECEC).copy(alpha = 0.80f * glow)
                    else teal.copy(alpha = 0.45f * glow * tealK),
                    start = Offset(cx + ca * inner, cy + sa * inner),
                    end = Offset(cx + ca * outer, cy + sa * outer),
                    strokeWidth = if (major) w * 0.0075f else w * 0.0035f,
                    cap = StrokeCap.Round,
                )
            }
            // Teal light caught along the inner rim.
            for ((start, sweep) in listOf(205f to 52f, 22f to 34f, 118f to 24f)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            teal.copy(alpha = 0.35f * tealK),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                    ),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(cx - dialR * 0.985f, cy - dialR * 0.985f),
                    size = Size(dialR * 1.97f, dialR * 1.97f),
                    style = Stroke(width = w * 0.010f, cap = StrokeCap.Round),
                )
            }

            // Hands.
            val angles = handAngles()
            val hourLen = dialR * 0.58f
            val minuteLen = dialR * 0.87f
            val secondLen = dialR * 0.93f
            val shadow = Color.Black.copy(alpha = 0.45f)

            rotate(angles.hour, Offset(cx, cy)) {
                drawPath(
                    handPath(cx + w * 0.005f, cy + w * 0.008f, hourLen, dialR * 0.15f, w * 0.030f),
                    shadow,
                )
                drawPath(handPath(cx, cy, hourLen, dialR * 0.15f, w * 0.030f), graphite)
                drawPath(
                    handPath(cx, cy, hourLen, dialR * 0.15f, w * 0.030f),
                    Color(0xFFB9C5CE).copy(alpha = 0.40f),
                    style = Stroke(width = w * 0.004f),
                )
            }
            rotate(angles.minute, Offset(cx, cy)) {
                drawPath(
                    handPath(cx + w * 0.006f, cy + w * 0.009f, minuteLen, dialR * 0.18f, w * 0.022f),
                    shadow,
                )
                drawPath(handPath(cx, cy, minuteLen, dialR * 0.18f, w * 0.022f), graphite)
                drawPath(
                    handPath(cx, cy, minuteLen, dialR * 0.18f, w * 0.022f),
                    Color(0xFFB9C5CE).copy(alpha = 0.45f),
                    style = Stroke(width = w * 0.0035f),
                )
            }
            rotate(angles.second, Offset(cx, cy)) {
                val dx = w * 0.007f
                val dy = w * 0.010f
                drawLine(
                    color = shadow,
                    start = Offset(cx + dx, cy + dialR * 0.18f + dy),
                    end = Offset(cx + dx, cy - secondLen + dy),
                    strokeWidth = w * 0.009f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = copper,
                    start = Offset(cx, cy + dialR * 0.18f),
                    end = Offset(cx, cy - secondLen),
                    strokeWidth = w * 0.007f,
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = copper,
                    radius = w * 0.018f,
                    center = Offset(cx, cy + dialR * 0.11f),
                )
            }

            // Centre pivot.
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = w * 0.052f,
                center = Offset(cx + w * 0.004f, cy + w * 0.006f),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(silverLight, silverMid, Color(0xFF4B5660), silverLight),
                    start = Offset(cx - w * 0.045f, cy - w * 0.045f),
                    end = Offset(cx + w * 0.045f, cy + w * 0.045f),
                ),
                radius = w * 0.048f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color(0xFF0B1114),
                radius = w * 0.020f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = w * 0.006f,
                center = Offset(cx - w * 0.006f, cy - w * 0.007f),
            )

            // Glassy highlight.
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 205f,
                sweepAngle = 65f,
                useCenter = false,
                topLeft = Offset(cx - dialR * 0.88f, cy - dialR * 0.88f),
                size = Size(dialR * 1.76f, dialR * 1.76f),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round),
            )
        }

        // Outer glass edge.
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.White.copy(alpha = 0.08f)),
                start = Offset(cx - dialR, cy - dialR),
                end = Offset(cx + dialR, cy + dialR),
            ),
            radius = dialR,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.006f),
        )
    }
}

private const val WATCH_ASPECT = 1f / 1.4f

private fun handPath(cx: Float, cy: Float, length: Float, tail: Float, halfWidth: Float): Path = Path().apply {
    moveTo(cx - halfWidth, cy + tail)
    lineTo(cx + halfWidth, cy + tail)
    lineTo(cx + halfWidth * 0.62f, cy - length * 0.68f)
    lineTo(cx, cy - length)
    lineTo(cx - halfWidth * 0.62f, cy - length * 0.68f)
    close()
}

@Suppress("unused")
private fun DrawScope.watchStroke(color: Color, width: Float) = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
