package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Detox tab page. The "Detox" title top-left and bottom nav are owned by HomeScreen.
 *
 * A scrolling row of detox presets, Opal-style: big rounded cards, name, note and the
 * length of the reset. Cards are not tappable yet — the block engine comes next, so no
 * button is drawn that would do nothing.
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = komaDesignWidth(maxWidth, maxHeight)
        val cardW = w * 0.62f
        val cardH = cardW * 1.25f
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + maxHeight * 0.085f
        val edge = w * 0.065f

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = top)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(w * 0.035f),
        ) {
            Spacer(Modifier.width(edge))
            Presets.forEach { DetoxCard(it, cardW, cardH) }
            Spacer(Modifier.width(edge))
        }
    }
}

private class DetoxPreset(
    val name: String,
    val note: String,
    val duration: String,
    val top: Color,
    val bottom: Color,
)

private val Presets = listOf(
    DetoxPreset("Deep work", "No distracting apps", "2 hours", Color(0xFF1B3A42), Color(0xFF050809)),
    DetoxPreset("Quiet hours", "No distracting apps", "8 hours", Color(0xFF2C3B2C), Color(0xFF070907)),
    DetoxPreset("Day off", "No distracting apps", "1 day", Color(0xFF3B3122), Color(0xFF090705)),
)

@Composable
private fun DetoxCard(preset: DetoxPreset, width: Dp, height: Dp) {
    Box(
        Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(width * 0.10f))
            .background(Brush.linearGradient(listOf(preset.top, preset.bottom)))
            .background(
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.10f),
                    0.55f to Color.Transparent,
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(width * 0.075f),
        ) {
            Text(
                text = preset.name,
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.085f).sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(width * 0.012f))
            Text(
                text = preset.note,
                color = KomaColors.Cream.copy(alpha = 0.62f),
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.052f).sp,
            )
            Spacer(Modifier.height(width * 0.06f))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.13f))
                    .padding(horizontal = width * 0.05f, vertical = width * 0.022f),
            ) {
                Text(
                    text = preset.duration,
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = (width.value * 0.048f).sp,
                )
            }
        }
    }
}
