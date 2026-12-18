package com.rajatxo.koma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// TEMPORARY: hidden wide-screen preview — remove after checking.
object WidePreview {
    var on by mutableStateOf(false)
}

/**
 * Keeps Koma on a phone-proportioned stage centred on black when the window is
 * wider than a phone (unfolded foldables, tablets, landscape). Phones stay untouched.
 */
@Composable
fun PhoneStage(content: @Composable () -> Unit) {
    if (WidePreview.on) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
            val stageW = 800.dp
            val stageH = 1280.dp
            val scale = minOf(maxWidth / stageW, maxHeight / stageH)
            // Same stage logic a real tablet hits, inside a simulated 800x1280 dp window.
            Box(Modifier.requiredSize(stageW, stageH).graphicsLayer(scaleX = scale, scaleY = scale)) {
                StageWindow(content)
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
    StageWindow(content)
}

@Composable
private fun StageWindow(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        if (maxWidth < 600.dp) {
            content()
        } else {
            val stageWidth = minOf(maxWidth, maxHeight * 0.47f)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(stageWidth).fillMaxHeight().clipToBounds()) { content() }
            }
        }
    }
}
