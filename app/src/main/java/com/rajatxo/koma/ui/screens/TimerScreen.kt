package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Where the clock sits: its centre is [DialCenterFraction] of the screen height
 * from the top edge (the Opal layout, roughly mid-screen). Move this one number
 * to move the whole clock.
 */
private const val DialCenterFraction = 0.48f

/** Dial width as a fraction of the screen width. */
private const val DialWidthFraction = 0.68f

/**
 * Timer page — a stub for the pocket-watch clock.
 *
 * Right now the "dial" is just a frosted circle with a placeholder time in it.
 * Everything else on this page is deliberately empty: the clock is the page.
 * Layout follows the Koma laws — BoxWithConstraints, every size a fraction of
 * maxWidth / maxHeight, no fixed dp apart from hairlines.
 */
@Composable
fun TimerScreen() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        val dial = width * DialWidthFraction

        // The dial's centre lands on DialCenterFraction of the screen height.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = height * DialCenterFraction - dial / 2)
                .size(dial)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0f to Color(0xFF2A2E31),
                        0.65f to Color(0xFF141718),
                        1f to Color(0xFF0A0B0C),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.22f),
                        0.5f to Color.White.copy(alpha = 0.04f),
                        1f to Color.White.copy(alpha = 0.10f),
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "00:00",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (width.value * 0.115f).sp,
                )
                Text(
                    text = "timer dial",
                    color = KomaColors.Muted,
                    fontFamily = CalSansFamily,
                    fontSize = (width.value * 0.035f).sp,
                )
            }
        }
    }
}
