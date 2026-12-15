package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.delay

/*
 * The first screen of every launch. This is the plain version: the wordmark on black, the same
 * top glow as every other page, a fade up, a held breath, a fade out. Everything behind it is
 * already composing while it is up, so the fog, the chains and a restored session are warm by
 * the time it leaves. The polish pass is the artwork (a logotype in place of the text), its own
 * mark motion, and a real exit transition instead of a plain alpha fade.
 */

private const val MarkInMillis = 420        // the wordmark fades up
private const val MarkHoldMillis = 460L     // it sits still while the page behind it warms
private const val MarkOutMillis = 300       // the whole screen melts into the page
private const val MarkSize = 0.14f          // wordmark size, fraction of the shorter screen side

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(MarkInMillis, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        delay(MarkHoldMillis)
        appear.animateTo(0f, tween(MarkOutMillis, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
        onDone()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = appear.value }
            .background(KomaColors.Canvas)
            .glowBackground()
            // the page behind is already alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        val size = with(LocalDensity.current) { (minOf(maxWidth, maxHeight) * MarkSize).toSp() }
        Text(
            text = "Koma",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = size,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val s = 0.97f + 0.03f * appear.value
                    scaleX = s
                    scaleY = s
                },
        )
    }
}
