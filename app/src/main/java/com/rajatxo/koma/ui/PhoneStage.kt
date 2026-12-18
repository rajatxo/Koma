package com.rajatxo.koma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// TEMPORARY: hidden wide-screen preview — remove after checking.
object WidePreview {
    var on by mutableStateOf(false)
    var mode by mutableStateOf(0)
}

private val PreviewSizes = listOf(
    "Tablet" to (800.dp to 1280.dp),
    "Foldable" to (700.dp to 900.dp),
    "Landscape" to (1280.dp to 800.dp),
)

/** Wide landscape windows (tablets/foldables, not phones) get a two-pane timer. */
fun komaIsLandscape(w: Dp, h: Dp) = w >= 600.dp && w > h * 1.2f

/**
 * Width used for Koma's proportional sizing. On phones it is the screen width
 * (unchanged); on short/wide windows it is capped by height so art and type
 * scale with the shorter side instead of blowing out to the full width.
 * In landscape it is sized to the left pane so the watch fills that pane.
 */
fun komaDesignWidth(w: Dp, h: Dp): Dp =
    if (komaIsLandscape(w, h)) minOf(w * 0.52f, h * 0.86f) else minOf(w, h * 0.60f)

@Composable
fun PhoneStage(content: @Composable () -> Unit) {
    if (WidePreview.on) {
        val (stageW, stageH) = PreviewSizes[WidePreview.mode.coerceIn(0, PreviewSizes.lastIndex)].second
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
            val base = LocalDensity.current
            val scale = minOf(maxWidth / stageW, maxHeight / stageH)
            // Simulated device window: scale the density, not a bitmap layer, so the
            // content really lays out at the simulated dp size without allocating
            // oversized buffers at phone density.
            CompositionLocalProvider(
                LocalDensity provides Density(base.density * scale, base.fontScale),
            ) {
                Box(Modifier.requiredSize(stageW, stageH).clipToBounds()) { content() }
            }
            Box(Modifier.size(stageW * scale, stageH * scale).border(2.dp, Color.White.copy(alpha = 0.7f)))
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PreviewSizes.forEachIndexed { i, (label, _) ->
                    val selected = WidePreview.mode == i
                    Text(
                        text = label,
                        color = if (selected) Color.Black else Color.White,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White else Color(0xFF3A3A3A))
                            .clickable { WidePreview.mode = i }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "Exit",
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF3A3A3A))
                        .clickable { WidePreview.on = false }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        return
    }
    content()
}
