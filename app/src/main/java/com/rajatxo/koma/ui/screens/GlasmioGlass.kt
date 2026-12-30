package com.rajatxo.koma.ui.screens

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max

/*
 * Small local port of glasmio's navigation glass face and key/fill rim.
 * Keeps the frosted tint, the bright top-left highlight, the soft bottom lift and the
 * outer shadow, without pulling glasmio's newer compose/native toolchain into Koma.
 */
internal enum class GlasmioGlassTone { Light, Dark }

internal fun Modifier.glasmioGlass(
    shape: Shape,
    tone: GlasmioGlassTone = GlasmioGlassTone.Dark,
    elevation: Dp = 6.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.34f else 0.24f),
        spotColor = Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.44f else 0.30f),
    )
    .clip(shape)
    .drawWithCache {
        val path = shape.toGlassPath(size, layoutDirection, this)
        val stroke = max(1f, 1.1f * density)
        val w = size.width
        val h = size.height
        val minDim = size.minDimension

        val rim = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.78f else 0.62f),
            0.34f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.20f else 0.15f),
            0.72f to Color.White.copy(alpha = 0.07f),
            1f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.32f else 0.24f),
        )
        val keyHighlight = Brush.linearGradient(
            0f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.62f else 0.54f),
            0.20f to Color.White.copy(alpha = 0.18f),
            0.52f to Color.Transparent,
            0.84f to Color.White.copy(alpha = 0.02f),
            1f to Color.White.copy(alpha = 0.18f),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )
        val sheen = Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.32f to Color.White.copy(alpha = 0.03f),
            0.56f to Color.Transparent,
            0.82f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.05f),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )

        onDrawBehind {
            clipPath(path) {
                if (tone == GlasmioGlassTone.Light) {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.30f),
                            0.45f to Color.White.copy(alpha = 0.18f),
                            1f to Color.White.copy(alpha = 0.11f),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.38f),
                            0.45f to Color.White.copy(alpha = 0.10f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.30f, -h * 0.22f),
                            radius = max(w, h) * 0.85f,
                        ),
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0.66f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.10f),
                        ),
                    )
                } else {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color(0xFF33333A).copy(alpha = 0.62f),
                            0.38f to Color(0xFF1D1D21).copy(alpha = 0.72f),
                            1f to Color(0xFF0B0B0E).copy(alpha = 0.84f),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.20f),
                            0.45f to Color.White.copy(alpha = 0.04f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.32f, -h * 0.26f),
                            radius = max(w, h) * 0.82f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.08f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.50f, h * 1.08f),
                            radius = max(w * 0.72f, h * 0.82f),
                        ),
                    )
                }
                drawRect(sheen)
                // Soft inner thickness, like the dark ring under glasmio's frosted face.
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.52f to Color.Black.copy(alpha = 0.05f),
                        1f to Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.28f else 0.13f),
                    ),
                    style = Stroke(width = stroke * 2.2f),
                )
            }
            drawPath(path, rim, style = Stroke(width = stroke))
            clipPath(path) {
                drawPath(path, keyHighlight, style = Stroke(width = stroke * 1.25f))
            }
            // A short bright glint at the top edge keeps tiny circles from reading flat.
            if (minDim > 0f) {
                val glintY = stroke * 0.75f
                drawLine(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.24f else 0.34f),
                        1f to Color.Transparent,
                        startX = w * 0.16f,
                        endX = w * 0.84f,
                    ),
                    start = Offset(w * 0.16f, glintY),
                    end = Offset(w * 0.84f, glintY),
                    strokeWidth = stroke * 0.9f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }

private fun Shape.toGlassPath(size: Size, layoutDirection: LayoutDirection, density: Density): Path =
    when (val outline = createOutline(size, layoutDirection, density)) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
