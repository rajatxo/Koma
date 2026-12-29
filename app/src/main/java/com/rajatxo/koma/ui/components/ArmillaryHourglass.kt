package com.rajatxo.koma.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Aged-bronze armillary globe with a sand hourglass inside. No base, transparent background.
 *
 *     ArmillaryHourglass(globeSize = maxWidth * 0.89f)
 *
 * Drawn with standard Compose Canvas so it works on every supported Android version.
 *
 * @param globeSize width and height
 */
@Composable
fun ArmillaryHourglass(
    modifier: Modifier = Modifier,
    globeSize: Dp,
) {
    Canvas(modifier.size(globeSize)) {
        val w = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val c = Offset(cx, cy)

        val bronzeDark = Color(0xFF2A1B0E)
        val bronze = Color(0xFF7A4E1E)
        val bronzeMid = Color(0xFFB0782F)
        val bronzeLight = Color(0xFFD9A85A)
        val paleGold = Color(0xFFFFE3A8)
        val ringPalette = listOf(bronzeDark, bronze, bronzeLight, bronzeMid, bronzeDark)

        // Soft warm glow behind the metal.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(bronzeMid.copy(alpha = 0.18f), Color.Transparent),
                center = c,
                radius = w * 0.48f,
            ),
            radius = w * 0.48f,
            center = c,
        )

        val outerR = w * 0.455f

        // Outer graduated rim and tick marks.
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(bronzeDark, bronzeMid, paleGold, bronze, bronzeDark, bronzeMid, bronzeDark),
                center = c,
            ),
            radius = outerR,
            center = c,
            style = Stroke(width = w * 0.014f),
        )
        for (i in 0 until 72) {
            val a = Math.toRadians(i * 5.0)
            val ca = cos(a).toFloat()
            val sa = sin(a).toFloat()
            val major = i % 9 == 0
            val r1 = outerR - w * if (major) 0.028f else 0.018f
            val r2 = outerR - w * 0.006f
            drawLine(
                color = if (major) bronzeLight else bronzeMid.copy(alpha = 0.65f),
                start = Offset(cx + ca * r1, cy + sa * r1),
                end = Offset(cx + ca * r2, cy + sa * r2),
                strokeWidth = w * if (major) 0.007f else 0.003f,
                cap = StrokeCap.Round,
            )
        }

        // Armillary rings, back to front.
        armillaryRing(cx, cy, w * 0.455f, w * 0.175f, -24f, w * 0.032f, ringPalette)
        armillaryRing(cx, cy, w * 0.175f, w * 0.455f, 18f, w * 0.026f, ringPalette)
        armillaryRing(cx, cy, w * 0.440f, w * 0.130f, 62f, w * 0.022f, ringPalette)

        // Inner armillary wireframe sphere.
        val sphereR = w * 0.315f
        val sphere = Path().apply {
            addOval(Rect(Offset(cx - sphereR, cy - sphereR), Size(sphereR * 2f, sphereR * 2f)))
        }
        clipPath(sphere) {
            for (f in listOf(0.22f, 0.46f, 0.72f, 1f)) {
                drawOval(
                    color = bronzeLight.copy(alpha = 0.32f),
                    topLeft = Offset(cx - sphereR * f, cy - sphereR),
                    size = Size(sphereR * f * 2f, sphereR * 2f),
                    style = Stroke(width = w * 0.0035f),
                )
            }
            for (f in listOf(-0.58f, 0f, 0.58f)) {
                val y = cy + sphereR * f
                val rx = sphereR * sqrt(1f - f * f)
                drawOval(
                    color = bronzeLight.copy(alpha = 0.30f),
                    topLeft = Offset(cx - rx, y - rx * 0.18f),
                    size = Size(rx * 2f, rx * 0.36f),
                    style = Stroke(width = w * 0.0035f),
                )
            }
        }
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(bronzeDark, bronzeMid, bronzeLight, bronze),
                start = Offset(cx - sphereR, cy - sphereR),
                end = Offset(cx + sphereR, cy + sphereR),
            ),
            radius = sphereR,
            center = c,
            style = Stroke(width = w * 0.008f),
        )

        // Central axis rod and pole finials.
        drawLine(
            color = bronzeDark.copy(alpha = 0.85f),
            start = Offset(cx, cy - outerR),
            end = Offset(cx, cy + outerR),
            strokeWidth = w * 0.019f,
            cap = StrokeCap.Round,
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(bronzeDark, paleGold, bronzeMid),
                start = Offset(cx - w * 0.009f, cy),
                end = Offset(cx + w * 0.009f, cy),
            ),
            start = Offset(cx, cy - outerR),
            end = Offset(cx, cy + outerR),
            strokeWidth = w * 0.008f,
            cap = StrokeCap.Round,
        )
        for (sy in listOf(-1f, 1f)) {
            val y = cy + sy * outerR
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = w * 0.032f,
                center = Offset(cx + w * 0.003f, y + w * 0.005f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(paleGold, bronzeMid, bronzeDark),
                    center = Offset(cx - w * 0.008f, y - w * 0.010f),
                    radius = w * 0.036f,
                ),
                radius = w * 0.030f,
                center = Offset(cx, y),
            )
            drawCircle(
                color = bronzeDark.copy(alpha = 0.55f),
                radius = w * 0.014f,
                center = Offset(cx, y),
                style = Stroke(width = w * 0.004f),
            )
        }

        // Hourglass glass silhouette.
        val bulbW = w * 0.090f
        val neckW = w * 0.015f
        val halfH = w * 0.185f
        val glass = Path().apply {
            moveTo(cx - bulbW, cy - halfH)
            cubicTo(cx - bulbW * 1.05f, cy - w * 0.085f, cx - neckW * 2.0f, cy - w * 0.035f, cx - neckW, cy)
            cubicTo(cx - neckW * 2.0f, cy + w * 0.035f, cx - bulbW * 1.05f, cy + w * 0.085f, cx - bulbW, cy + halfH)
            lineTo(cx + bulbW, cy + halfH)
            cubicTo(cx + bulbW * 1.05f, cy + w * 0.085f, cx + neckW * 2.0f, cy + w * 0.035f, cx + neckW, cy)
            cubicTo(cx + neckW * 2.0f, cy - w * 0.035f, cx + bulbW * 1.05f, cy - w * 0.085f, cx + bulbW, cy - halfH)
            close()
        }
        drawPath(
            path = glass,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF9FD5DF).copy(alpha = 0.26f),
                    Color(0xFFEAF8FA).copy(alpha = 0.09f),
                    Color(0xFF78B4C1).copy(alpha = 0.22f),
                ),
                start = Offset(cx - bulbW, cy - halfH),
                end = Offset(cx + bulbW, cy + halfH),
            ),
        )

        // Sand and glass highlights clipped inside the glass.
        clipPath(glass) {
            // Sand remaining in the upper bulb.
            val topSand = Path().apply {
                moveTo(cx - bulbW * 1.25f, cy - w * 0.105f)
                cubicTo(
                    cx - bulbW * 0.4f, cy - w * 0.095f,
                    cx + bulbW * 0.4f, cy - w * 0.095f,
                    cx + bulbW * 1.25f, cy - w * 0.105f,
                )
                lineTo(cx + bulbW * 1.25f, cy + w * 0.012f)
                lineTo(cx - bulbW * 1.25f, cy + w * 0.012f)
                close()
            }
            drawPath(
                path = topSand,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF2D48C), Color(0xFFC99542), Color(0xFF8E6126)),
                    startY = cy - w * 0.105f,
                    endY = cy + w * 0.012f,
                ),
            )

            // Sand heap in the lower bulb.
            val heap = Path().apply {
                moveTo(cx - bulbW * 1.25f, cy + w * 0.20f)
                lineTo(cx - bulbW * 1.25f, cy + w * 0.125f)
                cubicTo(
                    cx - bulbW * 0.55f, cy + w * 0.115f,
                    cx - bulbW * 0.18f, cy + w * 0.085f,
                    cx, cy + w * 0.070f,
                )
                cubicTo(
                    cx + bulbW * 0.18f, cy + w * 0.085f,
                    cx + bulbW * 0.55f, cy + w * 0.115f,
                    cx + bulbW * 1.25f, cy + w * 0.125f,
                )
                lineTo(cx + bulbW * 1.25f, cy + w * 0.20f)
                close()
            }
            drawPath(
                path = heap,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF2D48C), Color(0xFFD3A24E), Color(0xFF916327)),
                    startY = cy + w * 0.070f,
                    endY = cy + w * 0.20f,
                ),
            )

            // Falling stream.
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF5DA98), Color(0xFFC7933F)),
                    startY = cy,
                    endY = cy + w * 0.075f,
                ),
                start = Offset(cx, cy),
                end = Offset(cx, cy + w * 0.075f),
                strokeWidth = w * 0.008f,
                cap = StrokeCap.Round,
            )

            // Glass reflections.
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = 195f,
                sweepAngle = 65f,
                useCenter = false,
                topLeft = Offset(cx - bulbW * 0.72f, cy - w * 0.165f),
                size = Size(bulbW * 1.44f, w * 0.12f),
                style = Stroke(width = w * 0.009f, cap = StrokeCap.Round),
            )
            drawArc(
                color = Color.White.copy(alpha = 0.40f),
                startAngle = 200f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(cx - bulbW * 0.78f, cy + w * 0.045f),
                size = Size(bulbW * 1.56f, w * 0.13f),
                style = Stroke(width = w * 0.007f, cap = StrokeCap.Round),
            )
        }
        drawPath(
            path = glass,
            color = Color(0xFF8DC5D1).copy(alpha = 0.55f),
            style = Stroke(width = w * 0.006f),
        )

        // Hourglass pillars with beads.
        val pillarX = bulbW * 1.28f
        for (side in listOf(-1f, 1f)) {
            val x = cx + side * pillarX
            drawLine(
                color = bronzeDark.copy(alpha = 0.90f),
                start = Offset(x, cy - w * 0.195f),
                end = Offset(x, cy + w * 0.195f),
                strokeWidth = w * 0.016f,
                cap = StrokeCap.Round,
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(bronzeDark, paleGold, bronzeMid, bronzeDark),
                    start = Offset(x - w * 0.008f, cy),
                    end = Offset(x + w * 0.008f, cy),
                ),
                start = Offset(x, cy - w * 0.190f),
                end = Offset(x, cy + w * 0.190f),
                strokeWidth = w * 0.008f,
                cap = StrokeCap.Round,
            )
            for (offset in listOf(-0.11f, 0f, 0.11f)) {
                val by = cy + w * offset
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(paleGold, bronzeMid, bronzeDark),
                        center = Offset(x - w * 0.004f, by - w * 0.004f),
                        radius = w * 0.012f,
                    ),
                    radius = w * 0.009f,
                    center = Offset(x, by),
                )
            }
        }

        // Hourglass top and bottom plates.
        for (side in listOf(-1f, 1f)) {
            val py = cy + side * w * 0.205f
            val plateSize = Size(w * 0.252f, w * 0.030f)
            val topLeft = Offset(cx - plateSize.width * 0.5f, py - plateSize.height * 0.5f)
            val corner = CornerRadius(w * 0.013f, w * 0.013f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(topLeft.x + w * 0.004f, topLeft.y + w * 0.006f),
                size = plateSize,
                cornerRadius = corner,
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(paleGold, bronzeMid, bronze, bronzeDark),
                    start = topLeft,
                    end = Offset(topLeft.x + plateSize.width, topLeft.y + plateSize.height),
                ),
                topLeft = topLeft,
                size = plateSize,
                cornerRadius = corner,
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(topLeft.x + w * 0.010f, topLeft.y + w * 0.004f),
                size = Size(plateSize.width - w * 0.020f, w * 0.006f),
                cornerRadius = CornerRadius(w * 0.003f, w * 0.003f),
            )
        }

        // Tiny crown knobs on the plates.
        for (side in listOf(-1f, 1f)) {
            val ky = cy + side * w * 0.232f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(paleGold, bronzeMid, bronzeDark),
                    center = Offset(cx - w * 0.006f, ky - w * 0.006f),
                    radius = w * 0.024f,
                ),
                radius = w * 0.019f,
                center = Offset(cx, ky),
            )
        }
    }
}

private fun DrawScope.armillaryRing(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    angle: Float,
    width: Float,
    palette: List<Color>,
) {
    val topLeft = Offset(cx - rx, cy - ry)
    val ringSize = Size(rx * 2f, ry * 2f)
    rotate(angle, Offset(cx, cy)) {
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(topLeft.x + width * 0.20f, topLeft.y + width * 0.40f),
            size = ringSize,
            style = Stroke(width * 1.15f),
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = palette,
                start = Offset(cx - rx, cy - ry),
                end = Offset(cx + rx, cy + ry),
            ),
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(width),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.36f),
            startAngle = 200f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(width * 0.22f, cap = StrokeCap.Round),
        )
        drawArc(
            color = Color.Black.copy(alpha = 0.25f),
            startAngle = 20f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = ringSize,
            style = Stroke(width * 0.22f, cap = StrokeCap.Round),
        )
    }
}
