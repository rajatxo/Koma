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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Opal-style page:
 *  - [scene]  the watch, fog and chains (they stay still while you scroll)
 *  - black floor that fades in from the bottom and scrolls up OVER the scene
 *  - a black fade pinned to the top that gets stronger as you scroll, so
 *    everything slides away behind it
 *  - [overlay] sits above all of that with the kyant backdrop of the page, so
 *    glass controls can blur what is behind them
 *  - [title] stays on top of everything
 *
 * Put buttons / cards inside [floor] or, for glass, in [overlay].
 */
@Composable
fun FadeScrollPage(
    modifier: Modifier = Modifier,
    floorStart: Float = 0.48f,     // where the bottom fade begins (fraction of screen height)
    floorFade: Float = 0.17f,      // how tall the fade is before it turns solid black
    parallax: Float = 0f,          // 0f = watch and chains stay still, only the floor moves
    topFadeExtra: Dp = 130.dp,     // top fade height below the status bar
    topFadeRamp: Dp = 200.dp,      // scroll distance over which the top fade comes in
    bottomSpace: Dp = 120.dp,      // room under the floor content for the bottom nav bar
    title: @Composable BoxScope.() -> Unit = {},
    overlay: @Composable BoxScope.(scroll: Float, backdrop: LayerBackdrop) -> Unit = { _, _ -> },
    scene: @Composable BoxScope.() -> Unit,
    floor: @Composable ColumnScope.() -> Unit = {},
) {
    val scroll = rememberScrollState()

    // The page is captured once, so glass on top can blur the real pixels behind it.
    val graphics = rememberGraphicsLayer()
    val backdrop = rememberLayerBackdrop(graphicsLayer = graphics) { drawContent() }

    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val screen = maxHeight
        val topFade = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + topFadeExtra

        // ── everything behind the glass ─────────────────────────────────────
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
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
                        // slow start, then it closes in: first two links clear, third dim, rest black
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.30f to Color(0x4D000000),
                            0.55f to Color(0xA6000000),
                            0.80f to Color(0xEB000000),
                            1f to Color.Black,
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
        }

        // ── glass layer: above the page, scrolls with it, blurs it ──────────
        Box(Modifier.fillMaxSize()) { overlay(scroll.value.toFloat(), backdrop) }

        // ── title above everything ──────────────────────────────────────────
        Box(Modifier.fillMaxSize(), content = title)
    }
}
