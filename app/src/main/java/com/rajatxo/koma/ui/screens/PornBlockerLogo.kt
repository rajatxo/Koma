package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAU = (2 * PI).toFloat()
private const val RING_R = 82.5f   // middle of the ring
private const val RING_W = 7.5f    // half of the ring's width

/** Glossy 18+ "not allowed" badge on a 216 x 216 grid. Animates only while open. */
@Composable
fun PornBlockerLogo(modifier: Modifier = Modifier, open: Boolean) {
    val on = animateFloatAsState(if (open) 1f else 0f, tween(600, easing = LinearEasing), label = "on")
    var phase by remember { mutableFloatStateOf(0f) }
    val running by remember(open) { derivedStateOf { open || on.value > 0f } }
    LaunchedEffect(running) {
        if (running) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    phase = (phase + (now - last) / 2_600_000_000f) % 1f
                    last = now
                }
            }
        }
    }
    val art = remember { BadgeArt() }

    Canvas(modifier) {
        scale(size.width / 216f, pivot = Offset.Zero) {
            badge(art, phase, on.value.coerceIn(0f, 1f))
        }
    }
}

/** Ring lighting and lettering paths, built once. */
private class BadgeArt {
    val bands = 10
    val ring: List<Brush> = List(bands) { j ->
        val m = (-1f + (2f * j + 1f) / bands) * 0.96f
        val stops = Array(73) { i ->
            val t = i / 72f
            t to ringColor(cos(t * TAU), sin(t * TAU), m)
        }
        Brush.sweepGradient(*stops, center = Offset(112f, 106f))
    }
    val letters = Path().apply {
        moveTo(59f, 97f); lineTo(72f, 87f); lineTo(72f, 137f)          // 1
        addOval(Rect(92f, 85.5f, 116f, 108.5f))                        // 8 top
        addOval(Rect(89f, 109.5f, 119f, 136.5f))                       // 8 bottom
        moveTo(127f, 110f); lineTo(159f, 110f)                         // +
        moveTo(143f, 94f); lineTo(143f, 126f)
    }
}

private fun unit(x: Float, y: Float, z: Float): Triple<Float, Float, Float> {
    val l = sqrt(x * x + y * y + z * z)
    return Triple(x / l, y / l, z / l)
}

/** Glossy red at one point of the rounded ring. */
private fun ringColor(c: Float, s: Float, m: Float): Color {
    val nx = c * m
    val ny = s * m
    val nz = sqrt(1f - m * m)
    fun dot(v: Triple<Float, Float, Float>) = max(0f, nx * v.first + ny * v.second + nz * v.third)
    val diffuse = dot(unit(-0.5f, -0.7f, 0.6f))
    val spec = dot(unit(-0.45f, -0.65f, 1.6f)).pow(45f) * 235f +
        dot(unit(0.75f, 0.6f, 1.1f)).pow(30f) * 95f
    val rim = (1f - nz).pow(2f) * 60f * max(0f, c * 0.8f + s * 0.6f)
    fun ch(v: Float) = v.toInt().coerceIn(0, 255)
    return Color(
        ch(55f + 185f * diffuse + spec + rim),
        ch(3f + 14f * diffuse + spec * 0.85f + rim * 0.2f),
        ch(10f + 18f * diffuse + spec * 0.85f + rim * 0.2f),
    )
}

private fun line(x1: Float, y1: Float, x2: Float, y2: Float, vararg stops: Pair<Float, Color>) =
    Brush.linearGradient(*stops, start = Offset(x1, y1), end = Offset(x2, y2))

private fun DrawScope.glow(center: Offset, radius: Float, vararg stops: Pair<Float, Color>) =
    drawCircle(Brush.radialGradient(*stops, center = center, radius = radius), radius, center)

private fun DrawScope.badge(art: BadgeArt, p: Float, on: Float) {
    val cx = 112f
    val cy = 106f
    val c = Offset(cx, cy)
    val pulse = on * (0.5f - 0.5f * cos(p * TAU))

    // floor shadow and red halo
    translate(109f, 200f) {
        scale(1f, 0.14f, pivot = Offset.Zero) {
            glow(
                Offset.Zero, 92f,
                0.11f to Color.Black.copy(alpha = 0.75f), 1f to Color.Transparent,
            )
        }
    }
    val halo = Color(0xFFFF2332)
    glow(c, 108f, 0.65f to halo.copy(alpha = 0.22f + 0.4f * pulse), 1f to halo.copy(alpha = 0f))

    translate(top = -2.5f * on * sin(p * TAU)) {
        // slim side wall
        for (k in 6 downTo 1) {
            drawCircle(
                line(
                    20f, 30f, 120f, 200f,
                    0f to Color(0xFF8D1A22), 0.25f to Color(0xFF2A060A),
                    0.55f to if (k > 4) Color(0xFFC4303A) else Color(0xFF4A0A10),
                    1f to Color(0xFF140204),
                ),
                90f, Offset(cx - k, cy + k * 0.22f),
            )
        }

        // black glass face
        val face = Brush.radialGradient(
            0.04f to Color(0xFF3B3A42), 0.52f to Color(0xFF17161B), 1f to Color(0xFF050507),
            center = Offset(cx - 22f, cy - 28f), radius = 100f,
        )
        drawCircle(face, 77f, c)
        val inner = Brush.radialGradient(
            0.75f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f),
            center = Offset(cx + 5f, cy + 7f), radius = 79f,
        )
        drawCircle(inner, 77f, c)

        lettering(art)
        slash(cx, cy)

        // rounded red ring
        val band = 2f * RING_W / art.bands
        art.ring.forEachIndexed { j, brush ->
            val m = -1f + (2f * j + 1f) / art.bands
            drawCircle(brush, RING_R + m * RING_W, c, style = Stroke(band + 0.5f))
        }

        // glass reflection
        clipPath(Path().apply { addOval(Rect(c, 72f)) }) {
            val at = Offset(cx - 18f, cy - 44f)
            rotate(-28.6f, at) {
                drawOval(
                    line(
                        cx - 40f, cy - 70f, cx, cy - 8f,
                        0f to Color.White.copy(alpha = 0.2f), 1f to Color.Transparent,
                    ),
                    topLeft = at - Offset(66f, 34f),
                    size = Size(132f, 68f),
                )
            }
        }

        // light sweeping around the ring
        if (on > 0f) {
            val mid = (p * TAU - 2.4f) * 180f / PI.toFloat()
            for (i in 1..5) {
                val half = i * 5.16f
                drawArc(
                    Color(0xFFFFEBEB).copy(alpha = 0.2f * on),
                    startAngle = mid - half, sweepAngle = half * 2f, useCenter = false,
                    topLeft = c - Offset(83f, 83f), size = Size(166f, 166f),
                    style = Stroke(3f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/** Raised silver "18+". */
private fun DrawScope.lettering(art: BadgeArt) {
    val pen = Stroke(11.5f, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
    translate(4f, -2f) {
        rotate(-7.4f, Offset(108f, 110f)) {
            translate(2f, 4f) { drawPath(art.letters, Color.Black.copy(alpha = 0.55f), style = pen) }
            for (k in 3 downTo 1) {
                translate(-k * 0.55f, k * 0.45f) {
                    drawPath(art.letters, Color(if (k > 2) 0xFF3D3B44 else 0xFF6D6A75), style = pen)
                }
            }
            drawPath(
                art.letters,
                line(
                    70f, 80f, 140f, 142f,
                    0f to Color.White, 0.4f to Color(0xFFDCDAE2),
                    0.62f to Color(0xFFA5A2AE), 1f to Color(0xFFE9E7EE),
                ),
                style = pen,
            )
        }
    }
}

/** The diagonal bar, shaded like a tube. */
private fun DrawScope.slash(cx: Float, cy: Float) {
    fun bar(brush: Brush, dx: Float, dy: Float, width: Float = 12.5f) = drawLine(
        brush,
        Offset(cx - 55f + dx, cy - 55f + dy),
        Offset(cx + 55f + dx, cy + 55f + dy),
        strokeWidth = width,
    )
    fun flat(color: Color) = Brush.linearGradient(listOf(color, color))

    bar(flat(Color.Black.copy(alpha = 0.45f)), -1.5f, 5f)
    for (k in 3 downTo 1) bar(flat(Color(0xFF4D080E)), -k.toFloat(), k * 0.3f)
    bar(
        line(
            cx + 5f, cy - 5f, cx - 5f, cy + 5f,
            0f to Color(0xFFFF8A8D), 0.18f to Color(0xFFFF2B38),
            0.6f to Color(0xFFC80B19), 1f to Color(0xFF64030B),
        ),
        0f, 0f,
    )
    bar(flat(Color.White.copy(alpha = 0.55f)), 2.2f, -2.2f, 1.6f)
}
