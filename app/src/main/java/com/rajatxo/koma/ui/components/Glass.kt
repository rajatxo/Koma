package com.rajatxo.koma.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GlassBodyDark = 0.42f       // smoke over the art behind the panel
private const val GlassWashTop = 0.12f        // milky light at the top
private const val GlassWashBottom = 0.02f
private const val GlassRimTop = 0.40f         // hairline rim, brightest along the top edge
private const val GlassRimBottom = 0.24f
private const val GlassGlowAlpha = 0.14f

/**
 * Smoked glass face: a translucent dark body, a milky top wash, a soft bottom glow and a hairline rim.
 * In-repo replacement for the old opaque premium face — no Glasmio, minSdk stays 29.
 * [glowHeight] is the height of one capsule, so a tall card keeps a slim glow.
 */
fun Modifier.glassFace(corner: Dp, glowHeight: Dp, bodyDark: Float = GlassBodyDark): Modifier =
    this
        .clip(RoundedCornerShape(corner))
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind
            drawRect(Color.Black.copy(alpha = bodyDark))
            drawRect(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = GlassWashTop),
                    0.55f to Color.White.copy(alpha = (GlassWashTop + GlassWashBottom) / 2f),
                    1f to Color.White.copy(alpha = GlassWashBottom),
                    startY = 0f, endY = h,
                ),
            )
            // soft light rising from the bottom centre
            val rx = w * 0.5f
            val ry = glowHeight.toPx() * 0.6f
            val r = 100f
            withTransform({ scale(scaleX = rx / r, scaleY = ry / r, pivot = Offset(w / 2f, h)) }) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.White.copy(alpha = GlassGlowAlpha), 1f to Color.Transparent,
                        center = Offset(w / 2f, h), radius = r,
                    ),
                    radius = r, center = Offset(w / 2f, h),
                )
            }
            // hairline rim, brightest along the top edge
            val stroke = 0.9.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = GlassRimTop),
                    0.5f to Color.White.copy(alpha = 0.10f),
                    1f to Color.White.copy(alpha = GlassRimBottom),
                    startY = 0f, endY = h,
                ),
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(w - stroke, h - stroke),
                cornerRadius = CornerRadius(corner.toPx() - stroke / 2f),
                style = Stroke(width = stroke),
            )
        }
