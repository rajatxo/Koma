package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import com.rajatxo.koma.ui.komaDesignWidth
import kotlin.math.cos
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

private val GlassCool = Color(0xFFBFD8EE)   // faint blue tint of the reflections
private val GlassWhite = Color(0xFFFFFFFF)

private fun circlePath(center: Offset, radius: Float): Path =
    Path().apply { addOval(Rect(center, radius)) }

/** Thin moon-shaped sliver: a circle minus a shifted copy of itself. */
private fun crescentPath(center: Offset, radius: Float, shift: Offset, innerScale: Float = 1f): Path =
    Path.combine(
        PathOperation.Difference,
        circlePath(center, radius),
        circlePath(center + shift, radius * innerScale),
    )

private fun DrawScope.drawGlassOrb(c: Offset, r: Float) {
    // 1. Ambient halo: the orb scatters a little light into the dark around it.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.80f to Color.Transparent,
                0.93f to GlassCool.copy(alpha = 0.05f),
                1.00f to Color.Transparent,
            ),
            center = c,
            radius = r * 1.30f,
        ),
        radius = r * 1.30f,
        center = c,
    )

    // 2. Body: clear in the middle, slightly milky towards the edge (fresnel).
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Black.copy(alpha = 0.34f),
                0.62f to Color.Black.copy(alpha = 0.20f),
                0.86f to GlassCool.copy(alpha = 0.05f),
                0.96f to GlassCool.copy(alpha = 0.14f),
                1.00f to GlassWhite.copy(alpha = 0.22f),
            ),
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )

    // 3. Soft bounce light collecting at the bottom inside the glass.
    val bounceCenter = c + Offset(r * 0.06f, r * 0.74f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassCool.copy(alpha = 0.16f), Color.Transparent),
            center = bounceCenter,
            radius = r * 0.55f,
        ),
        radius = r * 0.55f,
        center = bounceCenter,
    )

    // 4. Second (inner) edge: the far wall of the glass, offset a little so it reads as thickness.
    val innerEdgeCenter = c + Offset(r * 0.010f, r * 0.020f)
    drawCircle(
        brush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.000f to GlassWhite.copy(alpha = 0.10f),
                0.125f to GlassWhite.copy(alpha = 0.38f),
                0.250f to GlassWhite.copy(alpha = 0.10f),
                0.500f to GlassWhite.copy(alpha = 0.30f),
                0.625f to GlassWhite.copy(alpha = 0.06f),
                0.875f to GlassWhite.copy(alpha = 0.18f),
                1.000f to GlassWhite.copy(alpha = 0.10f),
            ),
            center = innerEdgeCenter,
        ),
        radius = r * 0.955f,
        center = innerEdgeCenter,
        style = Stroke(width = r * 0.012f),
    )

    // 5. Crescent reflections hugging the inside of the rim.
    // Left (main) crescent, brightest at the upper left.
    drawPath(
        path = crescentPath(c, r * 0.945f, Offset(r * 0.115f, r * 0.020f)),
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to GlassWhite.copy(alpha = 0.00f),
                0.18f to GlassWhite.copy(alpha = 0.55f),
                0.50f to GlassCool.copy(alpha = 0.28f),
                0.80f to GlassWhite.copy(alpha = 0.34f),
                1.00f to GlassWhite.copy(alpha = 0.00f),
            ),
            start = Offset(c.x - r * 0.5f, c.y - r),
            end = Offset(c.x - r * 0.5f, c.y + r),
        ),
    )

    // Right crescent, thinner and cooler, strongest in the upper right.
    drawPath(
        path = crescentPath(c, r * 0.945f, Offset(-r * 0.085f, -r * 0.010f)),
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to GlassWhite.copy(alpha = 0.00f),
                0.22f to GlassCool.copy(alpha = 0.42f),
                0.55f to GlassWhite.copy(alpha = 0.22f),
                0.85f to GlassWhite.copy(alpha = 0.40f),
                1.00f to GlassWhite.copy(alpha = 0.00f),
            ),
            start = Offset(c.x + r * 0.5f, c.y - r),
            end = Offset(c.x + r * 0.5f, c.y + r),
        ),
    )

    // 6. Lower inner reflection: the curved caustic band along the bottom.
    drawPath(
        path = crescentPath(c, r * 0.86f, Offset(0f, -r * 0.075f)),
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.60f to Color.Transparent,
                0.85f to GlassWhite.copy(alpha = 0.16f),
                1.00f to GlassWhite.copy(alpha = 0.04f),
            ),
            start = Offset(c.x, c.y - r * 0.2f),
            end = Offset(c.x, c.y + r * 0.9f),
        ),
    )

    // 7. Rim: thin bright edge whose brightness changes around the circle,
    //    strongest at the upper left and lower right where the light grazes it.
    val rimWidth = r * 0.026f
    drawCircle(
        brush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.000f to GlassWhite.copy(alpha = 0.50f),   // right
                0.125f to GlassWhite.copy(alpha = 0.88f),   // lower right
                0.250f to GlassWhite.copy(alpha = 0.28f),   // bottom
                0.375f to GlassWhite.copy(alpha = 0.50f),   // lower left
                0.500f to GlassWhite.copy(alpha = 0.82f),   // left
                0.625f to GlassWhite.copy(alpha = 1.00f),   // upper left
                0.750f to GlassWhite.copy(alpha = 0.42f),   // top
                0.875f to GlassWhite.copy(alpha = 0.58f),   // upper right
                1.000f to GlassWhite.copy(alpha = 0.50f),
            ),
            center = c,
        ),
        radius = r - rimWidth / 2f,
        center = c,
        style = Stroke(width = rimWidth),
    )

    // Hairline just outside the rim to crisp the silhouette against the background.
    drawCircle(
        color = GlassWhite.copy(alpha = 0.10f),
        radius = r + r * 0.004f,
        center = c,
        style = Stroke(width = r * 0.006f),
    )

    // 8. Specular highlights, drawn as a few stacked strokes so the ends feel soft.
    drawSoftArc(c, r * 0.905f, startAngle = 203f, sweep = 52f, baseWidth = r * 0.022f, peakAlpha = 0.95f)
    drawSoftArc(c, r * 0.905f, startAngle = 52f, sweep = 34f, baseWidth = r * 0.016f, peakAlpha = 0.60f)
    drawSoftArc(c, r * 0.905f, startAngle = 150f, sweep = 22f, baseWidth = r * 0.012f, peakAlpha = 0.45f)

    // Small hot spot on the upper-left shoulder.
    val spot = c + Offset(cos(Math.toRadians(228.0)).toFloat(), sin(Math.toRadians(228.0)).toFloat()) * (r * 0.70f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GlassWhite.copy(alpha = 0.40f), Color.Transparent),
            center = spot,
            radius = r * 0.12f,
        ),
        radius = r * 0.12f,
        center = spot,
    )
}

private operator fun Offset.times(f: Float) = Offset(x * f, y * f)

/** Arc highlight that feels feathered: wide faint stroke under a narrow bright one. */
private fun DrawScope.drawSoftArc(
    c: Offset,
    radius: Float,
    startAngle: Float,
    sweep: Float,
    baseWidth: Float,
    peakAlpha: Float,
) {
    val topLeft = Offset(c.x - radius, c.y - radius)
    val size = Size(radius * 2f, radius * 2f)
    val passes = listOf(
        3.2f to 0.12f,
        2.0f to 0.28f,
        1.0f to 0.60f,
        0.45f to 1.00f,
    )
    for ((widthScale, alphaScale) in passes) {
        drawArc(
            color = GlassWhite.copy(alpha = peakAlpha * alphaScale),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = size,
            style = Stroke(width = baseWidth * widthScale, cap = StrokeCap.Round),
        )
    }
}
