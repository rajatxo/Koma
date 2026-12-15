package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.delay

/*
 * A plain splash overlay: the mark and the wordmark on black, a fade up, a short hold, a fade
 * out. It does not move or connect to any screen. The page behind it is already composing, so
 * the fog, chains and a restored session are warm by the time it leaves.
 */

private const val MarkInMillis = 360
private const val MarkHoldMillis = 420L
private const val MarkOutMillis = 260
private const val MarkSize = 0.14f          // wordmark size, fraction of the shorter screen side
private const val MarkIcon = 0.22f          // mark size, fraction of the shorter screen side
private const val MarkGap = 0.045f          // space between the mark and the wordmark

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
            // the page behind is already alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        val shortSide = minOf(maxWidth, maxHeight)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.koma_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(shortSide * MarkIcon),
            )
            Spacer(Modifier.height(shortSide * MarkGap))
            Text(
                text = "Koma",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (shortSide * MarkSize).toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
