package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser

private val Ripple = CubicBezierEasing(0.25f, 0.6f, 0.35f, 1f)
private val Bob = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
private val Sweep = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

/** Skeuomorphic phone with a "blocked" symbol, on a 216 x 216 grid. */
@Composable
fun SocialMediaLogo(modifier: Modifier = Modifier, open: Boolean) {
    // Seconds of animation played. It pauses (no jump) when closed.
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(open) {
        if (open) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    time += (now - last) / 1_000_000_000f
                    last = now
                }
            }
        }
    }
    val red = animateFloatAsState(if (open) 1f else 0f, tween(700), label = "red")
    val art = remember { PhoneArt() }

    Canvas(modifier) {
        scale(size.width / 216f, pivot = Offset.Zero) {
            val t = time
            val on = red.value.coerceIn(0f, 1f)
            val half = (t / 2.4f) % 2f
            val lift = -4f * Bob.transform((if (half <= 1f) half else 2f - half).coerceIn(0f, 1f))
            translate(top = lift) {
                withTransform({
                    rotate(3f, Offset(108f, 109f))
                    translate(left = 18.53f)
                    transform(art.lean)
                }) {
                    phone(art, t, on)
                }
                symbol(art, t, on)
            }
        }
    }
}

/** Paths and brushes, built once. */
private class PhoneArt {
    val lean = Matrix().apply { values[4] = -0.17f } // x' = x - 0.17y
    val screenClip = Path().apply {
        addRoundRect(RoundRect(63.2f, 15.2f, 152.8f, 202.8f, CornerRadius(14.8f)))
    }
    val glare = svg("M60 14H128L60 146Z")
    val streak = svg("M142 14h9L82 208h-9Z")
    val bevelTop = svg("M82.5 87A30.5 30.5 0 0 1 107 62")
    val bevelLow = svg("M92 98A21 21 0 0 0 118 112")

    val side = grad(
        58f, 10f, 158f, 208f,
        0f to Color(0xFFF4F3F8), 0.08f to Color(0xFF8D8B98), 0.3f to Color(0xFF3A3943),
        0.48f to Color(0xFFC9C7D3), 0.56f to Color(0xFF55535F), 0.85f to Color(0xFF23222A),
        1f to Color(0xFFA5A2B2),
    )
    val titanium = grad(
        58f, 10f, 158f, 208f,
        0f to Color.White, 0.1f to Color(0xFFCFCDD8), 0.3f to Color(0xFF6F6D7A),
        0.5f to Color(0xFFB9B7C4), 0.68f to Color(0xFF4D4B57), 0.88f to Color(0xFF918E9D),
        1f to Color(0xFFE9E7F2),
    )
    val chamfer = grad(
        58f, 10f, 158f, 208f,
        0f to white(1f), 0.25f to white(0.25f), 0.55f to white(0.7f),
        0.75f to white(0.1f), 1f to white(0.9f),
    )
    val screen = grad(
        150f, 15f, 70f, 205f,
        0f to Color(0xFF2B2B37), 0.45f to Color(0xFF14141B), 1f to Color(0xFF050508),
    )
    val glass = grad(60f, 15f, 115f, 120f, 0f to white(0.16f), 0.5f to white(0.05f), 1f to white(0f))
    val silver = grad(
        92f, 62f, 132f, 122f,
        0f to Color.White, 0.35f to Color(0xFFD6D4DE), 0.65f to Color(0xFF9C99A9),
        1f to Color(0xFFC9C7D2),
    )
    val crimson = grad(
        92f, 62f, 132f, 122f,
        0f to Color(0xFFFFB0A8), 0.3f to Color(0xFFFF4D4D), 0.7f to Color(0xFFD3121F),
        1f to Color(0xFFFF5A52),
    )
    val ambient = Brush.radialGradient(
        listOf(Color(0x389D8CFF), Color(0x009D8CFF)), center = Offset(150f, 30f), radius = 90f,
    )
    val redGlow = Brush.radialGradient(
        0f to Color(0x8CFF2A35), 0.5f to Color(0x2EFF2A35), 1f to Color(0x00FF2A35),
        center = Offset(108f, 92f), radius = 72f,
    )
    val lens = Brush.radialGradient(
        0f to Color(0xFF5A7BD0), 0.45f to Color(0xFF1A2448), 1f to Color(0xFF020308),
        center = Offset(118.73f, 23.29f), radius = 3.2f,
    )
}

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

private fun white(alpha: Float) = Color.White.copy(alpha = alpha)

private fun grad(x1: Float, y1: Float, x2: Float, y2: Float, vararg stops: Pair<Float, Color>) =
    Brush.linearGradient(*stops, start = Offset(x1, y1), end = Offset(x2, y2))

/** The phone's rounded body, offset or inset. */
private fun DrawScope.body(
    brush: Brush,
    dx: Float = 0f,
    dy: Float = 0f,
    inset: Float = 0f,
    style: DrawStyle = Fill,
) = drawRoundRect(
    brush = brush,
    topLeft = Offset(58f + inset + dx, 10f + inset + dy),
    size = Size(100f - 2f * inset, 198f - 2f * inset),
    cornerRadius = CornerRadius(20f - inset),
    style = style,
)

private fun DrawScope.pill(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.phone(art: PhoneArt, t: Float, on: Float) {
    // soft cast shadow
    val shade = SolidColor(Color.Black.copy(alpha = 0.055f))
    for (k in 10 downTo 1) body(shade, -1.8f * k, 1.1f * k, -0.5f * k)

    // thin side wall
    for (k in 5 downTo 1) body(art.side, k.toFloat(), k * 0.2f)

    // side buttons
    listOf(
        Triple(162f, 58f, 30f), Triple(56.2f, 45f, 10f),
        Triple(56.2f, 63f, 19f), Triple(56.2f, 86f, 19f),
    ).forEach { (x, y, h) ->
        val at = Offset(x, y)
        val s = Size(2.8f, h)
        drawRoundRect(art.titanium, at, s, CornerRadius(1.4f))
        drawRoundRect(Color(0xFF2A2932), at, s, CornerRadius(1.4f), style = Stroke(0.4f))
    }

    // frame
    body(art.titanium)
    body(SolidColor(Color(0xFF2C2B35)), inset = 0.3f, style = Stroke(0.6f))
    body(art.chamfer, inset = 1.2f, style = Stroke(0.8f))
    for (y in listOf(34f, 184f)) {
        for (x in listOf(58f, 155f)) {
            drawLine(Color(0xFF4B4956), Offset(x, y), Offset(x + 3f, y), 1.1f)
        }
    }

    // bezel and screen
    body(SolidColor(Color(0xFF030304)), inset = 2.8f)
    body(art.screen, inset = 5.2f)
    body(SolidColor(white(0.09f)), inset = 5.2f, style = Stroke(0.5f))

    clipPath(art.screenClip) {
        drawCircle(art.ambient, 90f, Offset(150f, 30f))
        val breath = 0.82f + 0.18f * kotlin.math.sin(t * 2.6f)
        drawCircle(art.redGlow, 72f, Offset(108f, 92f), alpha = (on * breath).coerceIn(0f, 1f))
        drawPath(art.glare, art.glass)
        drawPath(art.streak, white(0.025f))

        val x = 230f * Sweep.transform(((t / 3.2f) % 1f).coerceIn(0f, 1f))
        for (i in 1..4) {
            drawLine(
                Color(0xFFFF5A60).copy(alpha = 0.035f * on),
                Offset(20f + x, 0f), Offset(-45f + x, 215f),
                strokeWidth = i * 5f,
            )
        }
    }

    // Dynamic Island and lens
    pill(Color.Black, 90f, 19f, 36f, 10.5f, 5.25f)
    drawRoundRect(
        Color(0xFF1B1B22), Offset(90f, 19f), Size(36f, 10.5f), CornerRadius(5.25f),
        style = Stroke(0.6f),
    )
    drawCircle(art.lens, 3.2f, Offset(119.5f, 24.25f))
    drawCircle(white(0.85f), 0.7f, Offset(118.5f, 23.2f))

    // signal, battery, home bar
    val ink = Color(0xFFE8E6F0).copy(alpha = 0.75f)
    pill(ink, 71f, 25f, 2f, 3f, 0f)
    pill(ink, 74f, 23.5f, 2f, 4.5f, 0f)
    pill(ink, 77f, 22f, 2f, 6f, 0f)
    pill(ink, 135f, 22.5f, 10f, 5.5f, 1.4f)
    pill(ink, 145.6f, 24f, 1.2f, 2.5f, 0f)
    pill(white(0.55f), 90f, 196f, 36f, 2.4f, 1.2f)
}

/** The "no entry" mark: a ring with a diagonal bar. */
private fun DrawScope.mark(brush: Brush, dx: Float, dy: Float, width: Float = 9f, alpha: Float = 1f) {
    translate(dx, dy) {
        drawCircle(brush, 27f, Offset(112f, 92f), alpha = alpha, style = Stroke(width))
        drawLine(brush, Offset(93f, 73f), Offset(131f, 111f), width, alpha = alpha)
    }
}

private fun DrawScope.symbol(art: PhoneArt, t: Float, on: Float) {
    // three staggered red ripples
    for (delay in listOf(0f, 0.8f, 1.6f)) {
        val q = ((t + delay) / 2.4f) % 1f
        val scale = 1f + 0.9f * Ripple.transform(q.coerceIn(0f, 1f))
        val fade = if (q < 0.2f) {
            Ripple.transform((q / 0.2f).coerceIn(0f, 1f))
        } else {
            1f - Ripple.transform(((q - 0.2f) / 0.8f).coerceIn(0f, 1f))
        }
        drawCircle(
            Color(0xFFFF2F3D).copy(alpha = (0.85f * fade * on).coerceIn(0f, 1f)),
            31f * scale, Offset(112f, 92f),
            style = Stroke(1.6f * scale),
        )
    }

    // contact shadow, thickness, silver face
    val black = SolidColor(Color.Black.copy(alpha = 0.09f))
    for (k in 5 downTo 1) mark(black, -1.1f * k, 1.4f * k, 9f + 0.8f * k)
    val edge = SolidColor(Color(0xFF4C4958))
    for (k in 4 downTo 1) mark(edge, 0.6f * k, 0.6f * k)
    mark(art.silver, 0f, 0f)

    // red version fades in while open
    if (on > 0f) {
        val redEdge = SolidColor(Color(0xFF6E0810))
        for (k in 4 downTo 1) mark(redEdge, 0.6f * k, 0.6f * k, alpha = on)
        mark(art.crimson, 0f, 0f, alpha = on)
    }

    drawPath(art.bevelTop, white(0.95f), style = Stroke(0.9f, cap = StrokeCap.Round))
    drawPath(art.bevelLow, white(0.6f), style = Stroke(0.9f, cap = StrokeCap.Round))
}
