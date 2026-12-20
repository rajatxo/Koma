package com.rajatxo.koma.ui.screens

import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.roundToInt

/*
 * Splash, 2.5 s total:
 *   0.00 – 0.40 s  the mark alone, centred
 *   0.40 – 1.30 s  the mark spins one full turn while "Koma" opens out beside it;
 *                  the mark slides left as the lockup re-centres
 *   1.30 – 2.50 s  hold on the finished lockup, then onDone()
 *
 * The page behind is already composing while it holds.
 */

private const val SplashMillis = 2500L

// Animation window, as fractions of SplashMillis.
private const val RevealStart = 0.16f   // 400 ms
private const val RevealEnd = 0.52f     // 1300 ms

private const val MarkSize = 0.20f      // mark width, fraction of the shorter screen side
private const val TextScale = 0.62f     // text size relative to the mark size
private const val GapScale = 0.14f      // gap between mark and text, relative to the mark size

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val finish by rememberUpdatedState(onDone)

    // Main-looper timer instead of a composition coroutine, so dismissal can't stall with frames.
    // The animation below is purely visual; it never decides when the splash ends.
    DisposableEffect(Unit) {
        val handler = Handler(Looper.getMainLooper())
        val runnable = Runnable { finish() }
        handler.postDelayed(runnable, SplashMillis)
        onDispose { handler.removeCallbacks(runnable) }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = SplashMillis.toInt(), easing = LinearEasing))
    }
    // Read only inside layout / graphicsLayer lambdas, so frames re-layout or redraw
    // without recomposing the screen.
    val reveal: () -> Float = {
        FastOutSlowInEasing.transform(
            ((progress.value - RevealStart) / (RevealEnd - RevealStart)).coerceIn(0f, 1f)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas)
            // the page behind is alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        val markSize = minOf(maxWidth, maxHeight) * MarkSize
        val fontSize = with(LocalDensity.current) { (markSize * TextScale).toSp() }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.koma_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(markSize)
                    .graphicsLayer { rotationZ = 360f * reveal() },
            )

            // Text is laid out at full size but reports a growing width, so the Row (and the mark
            // with it) re-centres as it opens. Clipped + faded so it wipes in from the mark's edge.
            BasicText(
                text = "Koma",
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    color = Color.White,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                ),
                modifier = Modifier
                    .graphicsLayer { alpha = reveal() }
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
                        )
                        val width = (placeable.width * reveal()).roundToInt()
                        layout(width, placeable.height) { placeable.placeRelative(0, 0) }
                    }
                    .padding(start = markSize * GapScale),
            )
        }
    }
}
