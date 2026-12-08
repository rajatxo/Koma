package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.rajatxo.koma.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Intro — the mark and the wordmark sit in the middle, then the wordmark blurs
 * out while the mark flies up to the gem slot and the question fades in.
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
        val density = LocalDensity.current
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

        // The wordmark: stays where it was, blurs and fades away.
        Text(
            text = "Koma",
            color = Color.White,
            fontSize = with(density) { (width * 0.105f).toSp() },
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = splashTop + splashLogo + splashGap)
                .graphicsLayer { alpha = (1f - fade.value * 1.25f).coerceIn(0f, 1f) }
                .blur(radius = (22f * fade.value).dp),
        )

        // The question fades in behind the flight.
        val show = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = width * 0.07f)
                .offset(y = height * 0.40f + (1f - show) * height * 0.025f)
                .graphicsLayer { alpha = show },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "I'll keep your focus safe.",
                color = IntroDim,
                fontSize = with(density) { (width * 0.052f).toSp() },
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(height * 0.035f))
            Text(
                text = "Quick check — have we met before?",
                color = Color.White,
                fontSize = with(density) { (width * 0.062f).toSp() },
                lineHeight = with(density) { (width * 0.075f).toSp() },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(height * 0.045f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(width * 0.03f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IntroAction("Yes, sign in", width, onFinished)
                IntroAction("I'm new to Koma", width, onFinished)
            }
        }
    }
}

/** Dark pill used for the two answers. */
@Composable
private fun IntroAction(label: String, screenWidth: Dp, onClick: () -> Unit) {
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
        Text(
            text = label,
            color = Color.White,
            fontSize = with(LocalDensity.current) { (screenWidth * 0.043f).toSp() },
            maxLines = 1,
            softWrap = false,
        )
    }
}
