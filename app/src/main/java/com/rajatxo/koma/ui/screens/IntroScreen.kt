package com.rajatxo.koma.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.components.BlurRevealText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Intro — the mark and the wordmark sit in the middle, then the wordmark blurs
 * out while the mark flies up to the gem slot and the question blur-reveals.
 *
 * Every text uses Lutea's per-character blur-reveal ([BlurRevealText]):
 *
 *   t≈0.25s   the wordmark "Koma" blur-reveals per char
 *   t≈1.6s    the mark flies to the gem slot; the wordmark blurs away
 *   mid-flight the question mounts — the dim line, then the two question
 *             lines, each blur-revealing per char
 *   +1.8s     the answer pills rise in; their labels blur-reveal
 */

private val IntroBg = Color(0xFF0C0C0C)
private val IntroDim = Color(0xFF8A8A8A)
private val IntroButton = Color(0xFF262626)

/** How long the splash stays still before it moves. */
private const val INTRO_HOLD_MS = 1600L

@Composable
fun IntroScreen(onFinished: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IntroBg),
    ) {
        val width = maxWidth
        val height = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // move = the mark's flight, fade = the wordmark's blur-out.
        val move = remember { Animatable(0f) }
        val fade = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            delay(INTRO_HOLD_MS)
            coroutineScope {
                launch {
                    move.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 90f),
                    )
                }
                launch {
                    fade.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                    )
                }
            }
        }

        // The question block mounts once the flight is halfway — from there
        // each line blur-reveals per character, Lutea-style.
        var questionStarted by remember { mutableStateOf(false) }
        var buttonsShown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            snapshotFlow { move.value }.first { it >= 0.45f }
            questionStarted = true
            delay(1800)
            buttonsShown = true
        }

        val p = move.value

        // Where the pair sits on the splash.
        val splashTop = height * 0.33f
        val splashLogo = width * 0.36f
        val splashGap = height * 0.018f

        // The mark: mid-screen -> gem slot at the top.
        val logoSize = lerp(splashLogo, width * 0.30f, p)
        val logoTop = lerp(splashTop, statusTop + height * 0.05f, p)
        Image(
            painter = painterResource(R.drawable.koma_mark),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = logoTop)
                .size(logoSize),
        )

        // The wordmark: blur-reveals per character, then blurs and fades away
        // while the mark flies up.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = splashTop + splashLogo + splashGap)
                .graphicsLayer { alpha = (1f - fade.value * 1.25f).coerceIn(0f, 1f) }
                .blur(radius = (22f * fade.value).dp),
        ) {
            BlurRevealText(
                text = "Koma",
                color = Color.White,
                fontSize = (width.value * 0.105f).toInt(),
                fontWeight = FontWeight.SemiBold,
                delayMillis = 250,
                perCharDurationMillis = 900,
                staggerMillis = 160,
                maxBlurDp = 14.dp,
                fillWidth = false,
            )
        }

        // The question, blur-revealing behind the flight.
        if (questionStarted) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = width * 0.07f)
                    .offset(y = height * 0.40f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BlurRevealText(
                    text = "I'll keep your focus safe.",
                    color = IntroDim,
                    fontSize = (width.value * 0.052f).toInt(),
                    delayMillis = 150,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                Spacer(modifier = Modifier.height(height * 0.035f))
                BlurRevealText(
                    text = "Quick check —",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.SemiBold,
                    delayMillis = 900,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                BlurRevealText(
                    text = "have we met before?",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.SemiBold,
                    delayMillis = 1250,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                Spacer(modifier = Modifier.height(height * 0.045f))
                AnimatedVisibility(
                    visible = buttonsShown,
                    enter = fadeIn(tween(500)) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(500),
                    ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(width * 0.03f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IntroAction("Yes, sign in", width, textDelayMillis = 250, onFinished)
                        IntroAction("I'm new to Koma", width, textDelayMillis = 400, onFinished)
                    }
                }
            }
        }
    }
}

/** Dark pill used for the two answers. */
@Composable
private fun IntroAction(
    label: String,
    screenWidth: Dp,
    textDelayMillis: Int = 0,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(IntroButton)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(
                horizontal = screenWidth * 0.055f,
                vertical = screenWidth * 0.032f,
            ),
    ) {
        BlurRevealText(
            text = label,
            color = Color.White,
            fontSize = (screenWidth.value * 0.043f).toInt(),
            delayMillis = textDelayMillis,
            perCharDurationMillis = 300,
            staggerMillis = 30,
            maxBlurDp = 8.dp,
            fillWidth = false,
        )
    }
}
