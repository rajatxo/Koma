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
import com.rajatxo.koma.ui.theme.CakraFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.roundToInt

/*
 * Splash, 1.95 s total, with a short 250 ms beat on the finished lockup:
 *   0.0 – 0.45 s  the mark alone, centred
 *   0.45 – 0.9 s  the mark turns one step (120 deg counter-clockwise: the top comma swings
 *                 down to the bottom-left; the mark is 3-fold symmetric, so it lands looking identical)
 *   0.9 – 1.7 s   "Koma" opens out beside it while the mark slides left as the lockup re-centres
 *   1.7 – 1.95 s  short hold on the finished lockup, then onDone()
 *
 * The page behind is already composing while it plays.
 */

private const val SplashMillis = 1950L

// Animation windows, in ms from the start.
private const val SpinStartMs = 450f
private const val SpinEndMs = 900f
private const val TextStartMs = 900f
private const val TextEndMs = 1700f

private const val MarkSize = 0.17f      // mark width, fraction of the shorter screen side (a little smaller)
private const val TextScale = 0.73f     // text size relative to mark size (keeps the wordmark size)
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
    fun phase(startMs: Float, endMs: Float): Float {
        val ms = progress.value * SplashMillis
        return FastOutSlowInEasing.transform(((ms - startMs) / (endMs - startMs)).coerceIn(0f, 1f))
    }
    val spin: () -> Float = { phase(SpinStartMs, SpinEndMs) }
    val reveal: () -> Float = { phase(TextStartMs, TextEndMs) }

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
                    .graphicsLayer { rotationZ = -120f * spin() },   // negative = counter-clockwise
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
                    fontFamily = CakraFamily,
                    fontWeight = FontWeight.Normal,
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
