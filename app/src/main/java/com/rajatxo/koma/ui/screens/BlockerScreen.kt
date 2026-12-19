package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import com.rajatxo.koma.ui.komaDesignWidth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Blocker tab page. The "Blocker" title top-left and bottom nav are owned by HomeScreen.
 *
 * Step 1: the glass orb only. Hourglass, chains and lock come in later steps.
 *
 * Orb spec:
 *  - uiW      = komaDesignWidth(maxWidth, maxHeight)   (min(width, height * 0.60))
 *  - diameter = 0.72 * uiW   (radius = 0.36 * uiW)
 *  - centre   = 50% of screen width, 33% of screen height
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val uiWPx = with(density) { komaDesignWidth(maxWidth, maxHeight).toPx() }
        val screenWPx = with(density) { maxWidth.toPx() }
        val screenHPx = with(density) { maxHeight.toPx() }

        Canvas(Modifier.fillMaxSize()) {
            val radius = 0.36f * uiWPx
            val center = Offset(screenWPx * 0.50f, screenHPx * 0.33f)
            drawGlassOrb(center, radius)
        }
    }
}

// ---------------------------------------------------------------------------
// Glass orb
// ---------------------------------------------------------------------------

private val GlassWhite = Color(0xFFFFFFFF)
private val GlassCool = Color(0xFFCFE3F5)

private fun white(alpha: Float) = GlassWhite.copy(alpha = alpha)
private fun cool(alpha: Float) = GlassCool.copy(alpha = alpha)

private fun polar(c: Offset, radius: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + radius * cos(a).toFloat(), c.y + radius * sin(a).toFloat())
}

private fun DrawScope.drawGlassOrb(c: Offset, r: Float) {

    // 1. Faint light spill around the orb.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.76f to cool(0f),
                0.90f to cool(0.045f),
                1.00f to cool(0f),
            ),
            center = c,
            radius = r * 1.32f,
        ),
        radius = r * 1.32f,
        center = c,
    )

    // 2. Body: almost perfectly clear. Only the last few percent near the edge
    //    gets a hint of milkiness (fresnel), so the inside stays see-through.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Black.copy(alpha = 0.22f),
                0.80f to Color.Black.copy(alpha = 0.10f),
                0.93f to cool(0.035f),
                0.985f to cool(0.12f),
                1.00f to white(0.20f),
            ),
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )

    // 3. Refracted far wall: faint, off-centre echoes of the rim seen through the glass.
    val far = c + Offset(r * 0.018f, r * 0.030f)
    highlight(far, r, 28f, 152f, outerFrac = 0.915f, widthFrac = 0.060f, peak = 0.16f, power = 1.4f)
    highlight(far, r, 212f, 338f, outerFrac = 0.925f, widthFrac = 0.040f, peak = 0.10f, power = 1.4f)

    // 4. Rim: a thin edge. Brightness swells smoothly around the circle and is
    //    strongest where the big reflections sit, so rim and highlights read as one object.
    val rimWidth = r * 0.010f
    drawCircle(
        brush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.000f to white(0.30f),
                0.083f to white(0.46f),
                0.167f to white(0.56f),
                0.278f to white(0.26f),
                0.347f to white(0.72f),
                0.417f to white(0.86f),
                0.486f to white(0.46f),
                0.556f to white(0.62f),
                0.653f to white(0.86f),
                0.736f to white(0.50f),
                0.806f to white(0.56f),
                0.889f to white(0.86f),
                0.958f to white(0.55f),
                1.000f to white(0.30f),
            ),
            center = c,
        ),
        radius = r - rimWidth / 2f,
        center = c,
        style = Stroke(width = rimWidth),
    )
    drawCircle(
        color = white(0.07f),
        radius = r + r * 0.003f,
        center = c,
        style = Stroke(width = r * 0.005f),
    )

    // 5. Main reflections. Every one tapers to nothing at both ends, in width and
    //    in brightness, so there is no visible start or stop.
    // Upper right: broad "window" reflection.
    highlight(c, r, 282f, 358f, outerFrac = 0.982f, widthFrac = 0.125f, peak = 0.80f, power = 1.1f)
    // Lower left: broad "window" reflection.
    highlight(c, r, 112f, 178f, outerFrac = 0.982f, widthFrac = 0.110f, peak = 0.85f, power = 1.1f)
    // Upper left: long and slim, follows the curve of the top edge.
    highlight(c, r, 196f, 272f, outerFrac = 0.978f, widthFrac = 0.045f, peak = 0.62f, power = 0.9f)
    // Lower right: slim, cooler.
    highlight(c, r, 14f, 100f, outerFrac = 0.978f, widthFrac = 0.036f, peak = 0.42f, power = 0.9f)

    // 6. Tiny sparkles at the heart of the two big reflections.
    sparkle(polar(c, r * 0.885f, 322f), r * 0.030f, 0.95f)
    sparkle(polar(c, r * 0.885f, 148f), r * 0.026f, 0.80f)
}

/**
 * A reflection hugging the inside of a circle of radius r * outerFrac, between two angles.
 * Width follows sin(pi * t)^power, so both tips close smoothly to zero thickness, and the
 * brightness follows sin^2, so the tips are also invisible. Many stacked layers of
 * decreasing width give a soft, feathered cross-section instead of a hard edge.
 */
private fun DrawScope.highlight(
    c: Offset,
    r: Float,
    startDeg: Float,
    endDeg: Float,
    outerFrac: Float,
    widthFrac: Float,
    peak: Float,
    power: Float,
) {
    val outer = r * outerFrac
    val maxWidth = r * widthFrac
    val steps = 120

    fun band(widthScale: Float): Path = Path().apply {
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val p = polar(c, outer, startDeg + (endDeg - startDeg) * t)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        for (i in steps downTo 0) {
            val t = i / steps.toFloat()
            val w = maxWidth * widthScale * sin(PI * t).toFloat().pow(power)
            val p = polar(c, outer - w, startDeg + (endDeg - startDeg) * t)
            lineTo(p.x, p.y)
        }
        close()
    }

    // Many thin, nearly invisible layers instead of a few strong ones: each layer only adds
    // a sliver of light, so brightness builds up gradually from the inner edge towards the
    // rim and no step between layers can be seen. Alpha per layer is chosen so that the
    // layers stacked together reach `peak` at the rim.
    val layers = 18
    val layerAlpha = 1f - (1f - peak.coerceIn(0f, 0.95f)).pow(1f / layers)

    val stops = ArrayList<Pair<Float, Color>>()
    stops.add(0f to white(0f))
    val n = 16
    for (k in 0..n) {
        val t = k / n.toFloat()
        // smooth bell along the arc: 0 at both tips, 1 in the middle
        val bell = sin(PI * t).toFloat().pow(2)
        stops.add(((startDeg + (endDeg - startDeg) * t) / 360f) to white(layerAlpha * bell))
    }
    stops.add(1f to white(0f))
    val brush = Brush.sweepGradient(colorStops = stops.toTypedArray(), center = c)

    for (i in 0 until layers) {
        // widths shrink evenly from full width down to 1/layers of it
        val widthScale = 1f - i / layers.toFloat()
        drawPath(band(widthScale), brush)
    }
}

private fun DrawScope.sparkle(at: Offset, radius: Float, strength: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(white(0.55f * strength), white(0f)),
            center = at,
            radius = radius,
        ),
        radius = radius,
        center = at,
    )
    drawCircle(color = white(strength), radius = radius * 0.16f, center = at)
}
