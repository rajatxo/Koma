package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Where the wordmark should land when the splash leaves. */
enum class SplashTarget { Home, Focus, Onboarding }

/*
 * The first screen of every launch: the mark and the wordmark on pure black. The mark fades as
 * the wordmark travels to the Home header's exact spot, so removing the overlay reveals the same
 * wordmark underneath with no jump. When the app opens into a full-screen focus session there is
 * no header to land on, so the wordmark lands there and fades away with the splash.
 */

private const val MarkInMillis = 380          // the mark and wordmark fade up
private const val MarkHoldMillis = 340L       // they sit still while the page behind warms
private const val MarkLandMillis = 620        // the wordmark travels to the top-left corner
private const val MarkFadeMillis = 160        // focus / onboarding: the landed wordmark leaves
private const val FocusHoldMillis = 80L
private const val MarkSize = 0.14f            // start wordmark size, fraction of the shorter side
private const val MarkIcon = 0.22f            // mark size, fraction of the shorter side
private const val MarkGap = 0.045f            // space between the mark and the wordmark

@Composable
fun SplashScreen(target: SplashTarget, onDone: () -> Unit) {
    val appear = remember { Animatable(0f) }
    val land = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(MarkInMillis, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        delay(MarkHoldMillis)
        land.animateTo(1f, tween(MarkLandMillis, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
        if (target != SplashTarget.Home) {
            delay(FocusHoldMillis)
            leave.animateTo(1f, tween(MarkFadeMillis, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)))
        }
        onDone()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas)
            // the page behind is already alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val shortSide = minOf(maxWidth, maxHeight)
        val startSize = with(density) { (shortSide * MarkSize).toSp() }
        val targetSize = with(density) { (maxWidth * 0.085f).toSp() }
        val startStyle = TextStyle(
            fontFamily = CalSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = startSize,
        )
        val targetStyle = startStyle.copy(fontSize = targetSize)
        val startText = remember(startStyle, density) { measurer.measure("Koma", startStyle) }
        val targetText = remember(targetStyle, density) { measurer.measure("Koma", targetStyle) }

        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val iconPx = with(density) { (shortSide * MarkIcon).toPx() }
        val gapPx = with(density) { (shortSide * MarkGap).toPx() }
        val iconSize = with(density) { iconPx.toDp() }

        // start: the mark and wordmark together, centred on the screen
        val startCenterX = screenW / 2f
        val startCenterY = screenH / 2f + (iconPx + gapPx) / 2f
        val startLeft = startCenterX - startText.size.width / 2f
        val startTop = startCenterY - startText.size.height / 2f
        val iconCenterY = screenH / 2f - (iconPx + gapPx) / 2f

        // end: the same place Home's header puts its wordmark
        val statusBarPx = with(density) {
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
        }
        val headerTop = statusBarPx + with(density) { (maxHeight * 0.012f).toPx() }
        val targetLeft = with(density) { (maxWidth * 0.065f).toPx() }
        val profilePx = with(density) { (maxWidth * 0.088f).toPx() }
        val rowHeight = maxOf(targetText.size.height.toFloat(), profilePx)
        val targetTop = headerTop + (rowHeight - targetText.size.height) / 2f
        val targetCenterX = targetLeft + targetText.size.width / 2f
        val targetCenterY = targetTop + targetText.size.height / 2f
        val targetScale = targetText.size.width.toFloat() / startText.size.width

        Image(
            painter = painterResource(R.drawable.koma_mark),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (screenW / 2f - iconPx / 2f).roundToInt(),
                        (iconCenterY - iconPx / 2f).roundToInt(),
                    )
                }
                .size(iconSize)
                .graphicsLayer {
                    alpha = (appear.value * (1f - land.value * 1.35f)).coerceIn(0f, 1f)
                    val s = 1f - 0.18f * land.value
                    scaleX = s
                    scaleY = s
                },
        )

        Text(
            text = "Koma",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = startSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .offset {
                    IntOffset(startLeft.roundToInt(), startTop.roundToInt())
                }
                .graphicsLayer {
                    val p = land.value
                    val s = 1f + (targetScale - 1f) * p
                    scaleX = s
                    scaleY = s
                    translationX = (targetCenterX - startCenterX) * p
                    translationY = (targetCenterY - startCenterY) * p
                    alpha = (appear.value * (1f - leave.value)).coerceIn(0f, 1f)
                },
        )
    }
}
