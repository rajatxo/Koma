package com.rajatxo.koma.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Black canvas with a wide, short white glow along the top edge, fading to black.
 *
 * Usage: `GlowBackground { /* screen content */ }`.
 */
@Composable
fun GlowBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black).glowBackground(), content = content)
}

/** Same glow as [GlowBackground], for screens that already own their root box. */
fun Modifier.glowBackground(): Modifier = drawBehind {
    val cx = size.width / 2f
    val rx = size.width * 0.62f
    // squash a circular gradient into a wide, short ellipse
    withTransform({
        scale(scaleX = 1f, scaleY = 0.38f, pivot = Offset(cx, 0f))
    }) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color.White.copy(alpha = 0.95f),
                    0.32f to Color.White.copy(alpha = 0.22f),
                    0.68f to Color(0xFF0E0E0E),
                    1.00f to Color.Black
                ),
                center = Offset(cx, 0f),
                radius = rx
            ),
            radius = rx,
            center = Offset(cx, 0f)
        )
    }
}
