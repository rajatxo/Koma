package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Second tab: Desk. Five glass cards under the page title.
 *
 * The cards hold sample content for now; each one is its own composable in TaskCards.kt.
 */
@Composable
fun TasksScreen(width: Dp) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenH = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // HomeScreen draws the title: 0.012 of the height down, 0.085 of the width tall.
        val titleBottom = statusTop + screenH * 0.012f + width * 0.115f
        val cardWidth = width * 0.86f

        Column(
            Modifier
                .fillMaxSize()
                // cards slide out of sight under the title
                .drawWithContent {
                    drawContent()
                    val solid = titleBottom.toPx()
                    val end = solid + screenH.toPx() * 0.035f
                    drawRect(
                        Brush.verticalGradient(
                            0f to KomaColors.Canvas, solid / end to KomaColors.Canvas, 1f to Color.Transparent, endY = end,
                        ),
                        size = Size(size.width, end),
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(top = titleBottom + screenH * 0.035f, bottom = navBottom + screenH * 0.17f))
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(width * 0.17f),
        ) {
            Seen { AlarmsCard(cardWidth) }
            Seen { visible -> RevenueCard(cardWidth, visible) }
            Seen { visible -> WalkCard(cardWidth, visible) }
            Seen { visible -> DialCard(cardWidth, visible) }
            Seen { visible -> BalanceCard(cardWidth, visible) }
        }
    }
}

/** Tells a card when it is really on screen, so animations start there and rest elsewhere. */
@Composable
private fun Seen(card: @Composable (visible: Boolean) -> Unit) {
    var visible by remember { mutableStateOf(false) }
    Box(
        Modifier.onGloballyPositioned { c ->
            val root = c.parentLayoutCoordinates?.let { generateSequence(it) { p -> p.parentLayoutCoordinates }.last() } ?: c
            val middle = c.positionInRoot().y + c.size.height / 2f
            visible = middle > 0f && middle < root.size.height
        },
    ) { card(visible) }
}
