package com.rajatxo.koma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// TEMPORARY: hidden wide-screen preview (tap "Koma" 5 times) — remove after checking.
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
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            val stageW = 800.dp
            val stageH = 1280.dp
            val scale = minOf(maxWidth / stageW, maxHeight / stageH)
            Box(Modifier.requiredSize(stageW, stageH).graphicsLayer(scaleX = scale, scaleY = scale)) {
                content()
            }
            // tap anywhere to leave the preview
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { WidePreview.on = false },
            )
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        if (maxWidth < 600.dp) {
            content()
        } else {
            val stageWidth = minOf(maxWidth, maxHeight * 0.47f)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(Modifier.width(stageWidth).fillMaxHeight()) { content() }
            }
        }
    }
}
