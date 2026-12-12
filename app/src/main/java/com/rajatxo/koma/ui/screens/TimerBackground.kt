package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Timer page background — its own file so the rest of the page can change freely.
 *
 * Black page with a soft white halo sitting behind the watch. That halo replaces
 * the top-of-screen gradient the other tabs have (HomeScreen turns that one off
 * for Timer).
 *
 * [center] and [radius] come from TimerScreen, so the glow always follows the
 * clock; sizes are pixels of the page.
 */
@Composable
fun TimerBackground(center: Offset, radius: Float) {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.10f),
                0.35f to Color.White.copy(alpha = 0.05f),
                1f to Color.Transparent,
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}
