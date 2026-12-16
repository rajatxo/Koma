package com.rajatxo.koma.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay

/*
 * KOMA splash, "Split, Spin, Shrink", exactly 1500 ms. Logo only, no text.
 *
 *   0-110     the mark fades in, whole
 *   140-280   it tightens a touch (anticipation)
 *   280-1300  the three commas split apart along their own axes, spin on their own centres and
 *             orbit the mark's pivot clockwise (the way the commas point), with a soft bloom
 *   720-1320  they shrink toward the pivot, shrinking to a dot
 *   960-1260  they fade out before they ever become that final dot
 *   900-1500  the black canvas opens as a circular iris onto the page behind (already composed)
 *
 * One master clock (0..1 over TotalMillis) drives everything and is read in the draw phase only,
 * so nothing recomposes while it plays. All times are in ms.
 */

private const val TotalMillis = 1500

private const val FadeInDur = 110f
private const val AnticipateStart = 140f
private const val AnticipateDur = 140f
private const val AnticipateUnits = 28f      // commas pull this far toward the pivot first

private const val SplitStart = 280f
private const val SpreadDur = 480f
private const val SpreadUnits = 420f         // how far each comma travels outward
private const val SpinDur = 800f
private const val SpinDeg = 360f             // each comma's own rotation about its centre
private const val OrbitDur = 1020f
private const val OrbitDeg = 420f            // all three orbit the pivot together

private const val BloomDur = 320f
private const val BloomPeakAlpha = 0.14f

private const val ShrinkStart = 720f
private const val ShrinkDur = 600f
private const val ShrinkTo = 0.08f           // scale it would reach (a dot), but the fade wins first

private const val FadeOutStart = 960f        // fully gone at 1260, before the shrink finishes
private const val FadeOutDur = 300f

private const val IrisStart = 900f
private const val IrisDur = 600f             // ends exactly at TotalMillis

private const val HapticMillis = 280L
private const val HapticOn = true

// size of the mark's bounding box, fraction of the shorter screen side
private const val MarkWidth = 0.26f

private val MarkInk = Color.White
private val CanvasColor = KomaColors.Canvas

// geometry units: 1000 = width of the full mark, origin = rotation pivot, y down
private const val PivotBelowCenter = 92.2f   // pivot sits this far below the bbox centre
private const val CommaCx = 7.3f             // centroid of the traced comma (the spin centre)
private const val CommaCy = -346.2f

private val InOutEase = CubicBezierEasing(0.45f, 0f, 0.25f, 1f)
private val SpreadEase = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)
private val SpinEase = CubicBezierEasing(0.2f, 0.8f, 0.3f, 1f)
private val OutEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val AnticipateEase = CubicBezierEasing(0.4f, 0f, 0.4f, 1f)
private val ShrinkEase = CubicBezierEasing(0.5f, 0f, 0.2f, 1f)
private val IrisEase = CubicBezierEasing(0.55f, 0f, 0.25f, 1f)

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(1f, tween(TotalMillis, easing = LinearEasing))
        onDone()
    }
    if (HapticOn) SplashTick(HapticMillis)

    val comma = remember { buildComma() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // the page behind is already alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        val density = LocalDensity.current
        val shortSide = with(density) { min(maxWidth.toPx(), maxHeight.toPx()) }
        Canvas(Modifier.fillMaxSize()) {
            drawSplash(clock.value * TotalMillis, comma, shortSide)
        }
    }
}

/** One light tick as the commas let go. Direct Vibrator, not performHapticFeedback. */
@Composable
private fun SplashTick(delayMs: Long) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        delay(delayMs)
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return@LaunchedEffect
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createOneShot(18L, 120)
        } else {
            VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        runCatching { vibrator.vibrate(effect) }
    }
}

private fun DrawScope.drawSplash(t: Float, comma: Path, shortSide: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = shortSide * MarkWidth / 1000f                    // px per geometry unit
    val pivot = Offset(cx, cy + PivotBelowCenter * u)        // mark's bbox is centred on the screen

    // 1. the canvas: full, then a ring that leaves a growing circular hole (the iris)
    val iris = IrisEase.transform(seg(t, IrisStart, IrisDur))
    val bigR = hypot(size.width, size.height) / 2f * 1.02f
    val r = iris * bigR
    if (r < 0.5f) {
        drawRect(CanvasColor)
    } else if (r < bigR) {
        drawCircle(
            color = CanvasColor,
            radius = (r + bigR) / 2f,
            center = Offset(cx, cy),
            style = Stroke(width = bigR - r + 2f),
        )
    }

    val fadeOut = 1f - seg(t, FadeOutStart, FadeOutDur)
    val alpha = seg(t, 0f, FadeInDur) * fadeOut

    // 2. the bloom as the commas let go
    val b = seg(t, SplitStart, BloomDur)
    if (b > 0f && b < 1f) {
        val a = BloomPeakAlpha * sin(PI.toFloat() * b).pow(1.5f) * fadeOut
        val br = shortSide * MarkWidth * (0.5f + 0.8f * OutEase.transform(b))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MarkInk.copy(alpha = a), Color.Transparent),
                center = pivot,
                radius = br,
            ),
            radius = br,
            center = pivot,
        )
    }

    // 3. the three commas
    if (alpha <= 0f) return
    val shrink = 1f - (1f - ShrinkTo) * ShrinkEase.transform(seg(t, ShrinkStart, ShrinkDur))
    val orbit = OrbitDeg * InOutEase.transform(seg(t, SplitStart, OrbitDur))
    val spin = SpinDeg * SpinEase.transform(seg(t, SplitStart, SpinDur))
    val spread = if (t < SplitStart) {
        -AnticipateUnits * AnticipateEase.transform(seg(t, AnticipateStart, AnticipateDur))
    } else {
        -AnticipateUnits + (SpreadUnits + AnticipateUnits) * SpreadEase.transform(seg(t, SplitStart, SpreadDur))
    }
    for (k in 0 until 3) {
        withTransform({
            translate(pivot.x, pivot.y)
            scale(shrink * u, shrink * u, pivot = Offset.Zero)    // shrink + units -> px, about the pivot
            rotate(120f * k + orbit, pivot = Offset.Zero)          // which comma, plus the shared orbit
            translate(0f, -spread)                                 // outward along this comma's own axis
            translate(CommaCx, CommaCy)                            // spin about the comma's own centre
            rotate(spin, pivot = Offset.Zero)
            translate(-CommaCx, -CommaCy)
        }) {
            drawPath(comma, MarkInk.copy(alpha = alpha))
        }
    }
}

private fun seg(t: Float, start: Float, dur: Float): Float = ((t - start) / dur).coerceIn(0f, 1f)

/**
 * One comma, traced from the logo (three of these, rotated 0/120/240 degrees about the origin,
 * rebuild the mark to 99.8% overlap). y points down, like the canvas.
 */
private fun buildComma(): Path = Path().apply {
    moveTo(-88.4f, -41.8f)
    cubicTo(-45.1f, -50.6f, -5.9f, -66.8f, 31.5f, -91.4f)
    cubicTo(63.9f, -112.8f, 95.3f, -143.4f, 119.2f, -176.9f)
    cubicTo(140.4f, -206.7f, 157.9f, -243.8f, 168.4f, -281.0f)
    cubicTo(180.2f, -323.3f, 183.3f, -374.4f, 176.1f, -407.8f)
    cubicTo(170.8f, -432.5f, 159.3f, -457.6f, 144.0f, -477.9f)
    cubicTo(118.3f, -512.1f, 80.5f, -536.2f, 38.1f, -545.6f)
    cubicTo(18.5f, -549.9f, -5.3f, -550.7f, -25.5f, -547.8f)
    cubicTo(-84.3f, -539.2f, -135.6f, -502.0f, -161.3f, -449.1f)
    cubicTo(-167.6f, -436.2f, -171.2f, -426.7f, -174.4f, -414.2f)
    cubicTo(-178.7f, -397.3f, -179.5f, -389.9f, -179.5f, -368.7f)
    cubicTo(-179.4f, -351.7f, -179.2f, -348.7f, -177.5f, -339.1f)
    cubicTo(-170.5f, -300.1f, -153.3f, -267.8f, -125.0f, -240.2f)
    cubicTo(-101.2f, -217.0f, -73.1f, -201.6f, -40.7f, -194.0f)
    cubicTo(-25.3f, -190.5f, -19.7f, -189.9f, 0.3f, -189.9f)
    lineTo(19.5f, -189.9f)
    lineTo(19.0f, -179.5f)
    cubicTo(17.6f, -144.2f, 2.5f, -109.6f, -23.3f, -83.0f)
    cubicTo(-43.2f, -62.5f, -66.9f, -48.7f, -95.5f, -41.2f)
    cubicTo(-101.9f, -39.5f, -98.0f, -39.8f, -88.4f, -41.8f)
    close()
}
