package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Opal-style page:
 *  - [scene]  the watch, fog and chains (moves slower than the floor)
 *  - black floor that fades in from the bottom and scrolls up OVER the scene
 *  - a black fade pinned to the top that gets stronger as you scroll, so
 *    everything slides away behind it
 *  - [title] stays on top of everything
 *
 * Put buttons / cards inside [floor]; they sit on the black fade and scroll with it.
 */
@Composable
fun FadeScrollPage(
    modifier: Modifier = Modifier,
    floorStart: Float = 0.55f,     // where the bottom fade begins (fraction of screen height)
    floorFade: Float = 0.20f,      // how tall the fade is before it turns solid black
    parallax: Float = 0.5f,        // scene speed vs floor speed (1f = move together)
    topFadeExtra: Dp = 130.dp,     // top fade height below the status bar
    bottomSpace: Dp = 120.dp,      // room under the floor content for the bottom nav bar
    title: @Composable BoxScope.() -> Unit = {},
    scene: @Composable BoxScope.() -> Unit,
    floor: @Composable ColumnScope.() -> Unit = {},
) {
    val scroll = rememberScrollState()

    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val screen = maxHeight
        val topFade = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + topFadeExtra
        // the fade reaches full strength exactly when the floor reaches the clock
        val topFadeRamp = screen * floorStart

        // 1. watch + chains + fog
        Box(
            Modifier.fillMaxSize().graphicsLayer { translationY = -scroll.value * parallax },
            content = scene,
        )

        // 2. scrolling black floor
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.height(screen * floorStart))
            Box(
                Modifier.fillMaxWidth().height(screen * floorFade).background(
                    Brush.verticalGradient(
                        0f to Color.Transparent, 0.5f to Color(0xA6000000), 1f to Color.Black,
                    ),
                ),
            )
            Column(
                Modifier.fillMaxWidth().background(Color.Black)
                    .heightIn(min = screen - topFade)   // enough room to scroll the fade under the top
                    .padding(bottom = bottomSpace),
                content = floor,
            )
        }

        // 3. top black fade, stronger the further you scroll
        Box(
            Modifier.align(Alignment.TopStart).fillMaxWidth().height(topFade)
                .graphicsLayer { alpha = (scroll.value / topFadeRamp.toPx()).coerceIn(0f, 1f) }
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black, 0.6f to Color(0xE6000000), 1f to Color.Transparent,
                    ),
                ),
        )

        // 4. title above the fade
        Box(Modifier.fillMaxSize(), content = title)
    }
}
