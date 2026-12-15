package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

/*
 * Koma's three comma forms assemble independently, settle into the mark, then the wordmark
 * arrives. The already-composed screen underneath is revealed by fading this overlay away.
 */

private const val SplashDurationMs = 1_030
private const val MarkWidthFraction = 0.28f
private const val WordmarkSizeFraction = 0.115f
private const val MarkGapFraction = 0.045f

// A restrained back-out curve gives each comma a tiny, premium overshoot as it locks in.
private val CommaBackOut = CubicBezierEasing(0.24f, 1.38f, 0.42f, 1f)

private fun linearProgress(timeMs: Float, startMs: Float, durationMs: Float): Float =
    ((timeMs - startMs) / durationMs).coerceIn(0f, 1f)

private fun backOutProgress(timeMs: Float, startMs: Float, durationMs: Float): Float {
    val progress = linearProgress(timeMs, startMs, durationMs)
    return if (progress == 0f || progress == 1f) progress else CommaBackOut.transform(progress)
}

private fun mix(from: Float, to: Float, progress: Float): Float =
    from + (to - from) * progress

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val clock = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        clock.animateTo(
            targetValue = SplashDurationMs.toFloat(),
            animationSpec = tween(durationMillis = SplashDurationMs, easing = LinearEasing),
        )
        onDone()
    }

    val time = clock.value
    val exitProgress = FastOutLinearInEasing.transform(
        linearProgress(time, startMs = 835f, durationMs = 195f),
    )
    val overlayAlpha = 1f - exitProgress

    // Three staggered arrivals; each comma keeps its original silhouette and proportions.
    val topProgress = backOutProgress(time, startMs = 0f, durationMs = 370f)
    val leftProgress = backOutProgress(time, startMs = 34f, durationMs = 370f)
    val rightProgress = backOutProgress(time, startMs = 68f, durationMs = 370f)

    val topAlpha = FastOutSlowInEasing.transform(linearProgress(time, 0f, 250f))
    val leftAlpha = FastOutSlowInEasing.transform(linearProgress(time, 34f, 250f))
    val rightAlpha = FastOutSlowInEasing.transform(linearProgress(time, 68f, 250f))

    // One quiet pulse after assembly makes the mark feel alive without distracting from it.
    val pulse = when {
        time < 455f -> 1f
        time < 550f -> mix(1f, 1.028f, FastOutSlowInEasing.transform(linearProgress(time, 455f, 95f)))
        time < 665f -> mix(1.028f, 1f, FastOutSlowInEasing.transform(linearProgress(time, 550f, 130f)))
        else -> 1f
    }

    val wordProgress = FastOutSlowInEasing.transform(
        linearProgress(time, startMs = 245f, durationMs = 245f),
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(KomaColors.Canvas)
            // Keep the underlying screen from receiving touches until the splash is gone.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
        contentAlignment = Alignment.Center,
    ) {
        val shortSide = minOf(maxWidth, maxHeight)
        val markWidth = shortSide * MarkWidthFraction
        val density = LocalDensity.current

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(markWidth)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    },
            ) {
                // Each drawable is the full 1024 canvas, so all three share one origin and the
                // animation pivots on the comma's own centre instead of the canvas centre.
                CommaPiece(
                    drawable = R.drawable.koma_comma_1,
                    originX = 0.5005f,
                    originY = 0.3013f,
                    entryProgress = topProgress,
                    alpha = topAlpha,
                    startX = 0f,
                    startY = -24f,
                    startRotation = -11f,
                )
                CommaPiece(
                    drawable = R.drawable.koma_comma_3,
                    originX = 0.2632f,
                    originY = 0.7632f,
                    entryProgress = leftProgress,
                    alpha = leftAlpha,
                    startX = -25f,
                    startY = 16f,
                    startRotation = 9f,
                )
                CommaPiece(
                    drawable = R.drawable.koma_comma_2,
                    originX = 0.7778f,
                    originY = 0.7358f,
                    entryProgress = rightProgress,
                    alpha = rightAlpha,
                    startX = 25f,
                    startY = 16f,
                    startRotation = -9f,
                )
            }

            Spacer(Modifier.height(shortSide * MarkGapFraction))

            Text(
                text = "Koma",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(density) { (shortSide * WordmarkSizeFraction).toSp() },
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                modifier = Modifier
                    .offset(y = (10f * (1f - wordProgress)).dp)
                    .graphicsLayer {
                        alpha = wordProgress
                        val wordScale = mix(0.96f, 1f, wordProgress)
                        scaleX = wordScale
                        scaleY = wordScale
                    },
            )
        }
    }
}

@Composable
private fun CommaPiece(
    drawable: Int,
    originX: Float,
    originY: Float,
    entryProgress: Float,
    alpha: Float,
    startX: Float,
    startY: Float,
    startRotation: Float,
) {
    val scale = mix(0.78f, 1f, entryProgress)
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .fillMaxSize()
            // dp on purpose: these are screen-relative nudges, not canvas fractions.
            .offset(
                x = (startX * (1f - entryProgress)).dp,
                y = (startY * (1f - entryProgress)).dp,
            )
            .graphicsLayer {
                this.alpha = alpha
                transformOrigin = TransformOrigin(originX, originY)
                scaleX = scale
                scaleY = scale
                rotationZ = startRotation * (1f - entryProgress)
            },
    )
}
