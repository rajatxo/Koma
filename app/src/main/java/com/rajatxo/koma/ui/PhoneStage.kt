package com.rajatxo.koma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Keeps Koma on a phone-proportioned stage centred on black when the window is
 * wider than a phone (unfolded foldables, tablets, landscape). Phones stay untouched.
 */
@Composable
fun PhoneStage(content: @Composable () -> Unit) {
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
