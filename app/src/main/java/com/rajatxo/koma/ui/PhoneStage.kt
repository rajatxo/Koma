package com.rajatxo.koma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// TEMPORARY: hidden wide-screen preview — remove after checking.
object WidePreview {
    var on by mutableStateOf(false)
}

/**
 * Width used for Koma's proportional sizing. On phones it is the screen width
 * (unchanged); on short/wide windows it is capped by height so art and type
 * scale with the shorter side instead of blowing out to the full width.
 */
fun komaDesignWidth(w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) =
    minOf(w, h * 0.60f)

@Composable
fun PhoneStage(content: @Composable () -> Unit) {
    if (WidePreview.on) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
            val stageW = 800.dp
            val stageH = 1280.dp
            val base = LocalDensity.current
            val scale = minOf(maxWidth / stageW, maxHeight / stageH)
            // Simulated tablet window: scale the density, not a bitmap layer, so the
            // content really lays out at 800x1280 dp without allocating tablet-sized
            // buffers at phone density.
            CompositionLocalProvider(
                LocalDensity provides Density(base.density * scale, base.fontScale),
            ) {
                Box(Modifier.requiredSize(stageW, stageH)) { content() }
            }
            Box(Modifier.size(stageW * scale, stageH * scale).border(2.dp, Color.White.copy(alpha = 0.7f)))
            Text(
                text = "800×1280 preview · Exit",
                color = Color.White,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3A3A3A))
                    .clickable { WidePreview.on = false }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        return
    }
    content()
}
