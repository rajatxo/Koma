package com.rajatxo.koma.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos

/** Colours of one hold variant. [Start] is the lime → aqua one used on the good-news page. */
data class HoldColors(
    val glow: Color,
    val bodyA: Color,
    val bodyB: Color,
    val baseMix: Float,
    val vignette: Color,
    val onFill: Color,
    val surface: Color,
    val onSurface: Color,
    val finishBg: Color,
    val finishText: Color,
) {
    companion object {
        val Start = HoldColors(
            glow = Color(0xFFD4FF9C),
            bodyA = Color(0xFF9EF9FF),
            bodyB = Color(0xFFB8A6FF),
            baseMix = 0.5f,
            vignette = Color(0xFF0C0E10),
            onFill = Color(0xFF0F2412),
            surface = Color(0xFF1C1C1E),
            onSurface = Color.White,
            finishBg = Color.White,
            finishText = Color(0xFF5A5A5F),
        )

        /** Bluish grey and black, for the timer's hold to focus. */
        val Focus = HoldColors(
            glow = Color(0xFFD6E2EE),
            bodyA = Color(0xFF93A7BC),
            bodyB = Color(0xFF0A0E13),
            baseMix = 0.22f,
            vignette = Color(0xFF080B0F),
            onFill = Color(0xFF0A1017),
            surface = Color(0xFF14181E),
            onSurface = Color.White,
            finishBg = Color.White,
            finishText = Color(0xFF3A4550),
        )
    }
}

/**
 * Press and hold to commit.
 *
 * 0–280 ms the mesh retracts to the left and the button shrinks a little; then the
 * fill sweeps left to right over [holdMs] with a soft slanted edge, easing in and out.
 * The phone vibrates non-stop from finger-down until Done, then stops. Lifting early
 * cancels both and the fill slides back in.
 *
 * Ported from docs/hold-button/hold-to-start-button.html. Give the button a size with
 * [modifier]; everything inside follows it.
 */
@Composable
fun HoldButton(
    modifier: Modifier = Modifier,
    fontSize: TextUnit,
    idleLabel: String = "Hold to Commit",
    holdLabel: String = "Keep holding…",
    doneLabel: String = "Let's goo",
    colors: HoldColors = HoldColors.Start,
    holdMs: Int = 1700,
    onHoldChange: (Boolean) -> Unit = {},
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = remember(context) { HoldHaptics(context) }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(HoldState.Idle) }
    val progress = remember { Animatable(1f) }

    // One clock for the drifting blobs. Read in the draw phase, so it never recomposes.
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) withFrameMillis { seconds = it / 1000f }
    }

    // A hold that never finishes (page dismissed mid-press) must not leave it buzzing.
    DisposableEffect(Unit) { onDispose { haptics.stop() } }

    val pressed = state == HoldState.Pressing || state == HoldState.Holding
    val widthScale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(300, easing = SpringEase), label = "holdX")
    val heightScale by animateFloatAsState(if (pressed) 0.91f else 1f, tween(300, easing = SpringEase), label = "holdY")
    val rim by animateFloatAsState(if (pressed) 0.45f else 1f, tween(300), label = "holdRim")
    val done by animateFloatAsState(if (state == HoldState.Done) 1f else 0f, tween(420), label = "holdDone")
    val holdOn by animateFloatAsState(
        if (pressed) 1f else 0f, tween(360, easing = FastOutSlowInEasing), label = "holdLabel",
    )

    Box(
        modifier
            .graphicsLayer {
                scaleX = widthScale
                scaleY = heightScale
            }
            .clip(CircleShape)
            .background(colors.surface)
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f * rim),
                        Color.White.copy(alpha = 0.14f * rim),
                        Color.White.copy(alpha = 0.10f * rim),
                    )
                ),
                CircleShape,
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (state != HoldState.Idle) return@detectTapGestures
                        state = HoldState.Pressing
                        onHoldChange(true)
                        haptics.start()
                        val job = scope.launch {
                            progress.animateTo(0f, tween(RETRACT_MS, easing = EaseOutCubic))
                            state = HoldState.Holding
                            progress.animateTo(1f, tween(holdMs, easing = FillEase))
                            state = HoldState.Done
                            haptics.stop()
                            onHoldChange(false)
                            delay(650) // let the white layer and "Done" land before leaving
                            onComplete()
                        }
                        val released = tryAwaitRelease()
                        if (state != HoldState.Done) {
                            job.cancel()
                            haptics.stop()
                            onHoldChange(false)
                            state = HoldState.Idle
                            scope.launch { progress.animateTo(1f, tween(340, easing = EaseOutCubic)) }
                        }
                    },
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = idleLabel
            },
    ) {
        // White copy on the dark surface.
        LabelSwap(idleLabel, holdLabel, { holdOn }, colors.onSurface, fontSize)

        // The lit part: mesh, vignette and a second copy of the label in the dark ink,
        // all cut by the travelling soft edge.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawFillEdge(progress.value)
                },
        ) {
            Canvas(Modifier.fillMaxSize()) { drawMesh(seconds, colors) }
            LabelSwap(idleLabel, holdLabel, { holdOn }, colors.onFill, fontSize)
        }

        if (done > 0.001f) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = done }.background(colors.finishBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = doneLabel,
                    color = colors.finishText,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Medium,
                    fontFamily = LocalTextStyle.current.fontFamily,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private enum class HoldState { Idle, Pressing, Holding, Done }

private const val RETRACT_MS = 280
/**
 * Ramp-up length, and a ceiling far above any real hold (the fill lands in ~2 s).
 * Only [HoldHaptics.stop] is meant to end the buzz; the ceiling is just a backstop
 * so a dropped process can never leave the motor running.
 */
private const val RAMP_MS = 2200L
private const val LONGEST_HOLD_MS = 8_000L

private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
private val SpringEase = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1.12f)

/** The reference fill curve: slow start, fast middle, soft landing. */
private val FillEase = Easing { k -> 0.55f * k + 0.45f * (k * k * (3f - 2f * k)) }

/** Idle and hold labels stacked in one cell, swapped with a blur + scale cross-fade. */
@Composable
private fun LabelSwap(
    idle: String,
    hold: String,
    swap: () -> Float,
    color: Color,
    fontSize: TextUnit,
) {
    val family = LocalTextStyle.current.fontFamily
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Each label carries its own blur inside the layer, so nothing recomposes per
        // frame. The old one blurs away in the first half, the new one sharpens in the
        // second: they are never both at full strength, so the swap reads as one move.
        Text(
            text = idle,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            fontFamily = family,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                val k = smoothstep(0f, 0.55f, swap())
                alpha = 1f - k
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val r = (6f * k).dp.toPx()
                    renderEffect = if (k > 0.01f) BlurEffect(r, r, TileMode.Decal) else null
                }
            },
        )
        Text(
            text = hold,
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            fontFamily = family,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                val k = smoothstep(0.45f, 1f, swap())
                alpha = k
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val r = (6f * (1f - k)).dp.toPx()
                    renderEffect = if (k < 0.995f) BlurEffect(r, r, TileMode.Decal) else null
                }
            },
        )
    }
}

/** 0 below [edge0], 1 above [edge1], an S-curve in between. */
private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * The fill is kept where x is left of a slanted, feathered edge that travels from just
 * off the left to just past the right as [p] goes 0 → 1. The bottom of the edge leads.
 */
private fun DrawScope.drawFillEdge(p: Float) {
    val w = size.width
    val h = size.height
    val feather = w * 0.3f
    val edge = p * (w + feather) - feather
    drawRect(
        brush = Brush.linearGradient(
            0f to Color.Black,
            0.5f to Color.Black,
            1f to Color.Transparent,
            start = Offset(edge - feather, -h * 0.15f),
            end = Offset(edge + feather, h * 0.75f),
        ),
        blendMode = BlendMode.DstIn,
    )
}

private fun DrawScope.drawMesh(t: Float, c: HoldColors) {
    drawRect(lerp(c.bodyA, c.bodyB, c.baseMix))
    for (b in BLOBS) {
        val cycle = (t / b.dur).toDouble()
        val k = (0.5 - 0.5 * cos(PI * cycle)).toFloat()
        val x = (b.cx + b.dx * k) * size.width
        val y = (b.cy + b.dy * k) * size.height
        val grow = 1f + (b.grow - 1f) * k
        val rx = b.rx * size.width * grow
        val ry = b.ry * size.height * grow
        val color = when (b.ink) {
            1 -> c.bodyA
            2 -> c.bodyB
            else -> c.glow
        }
        withTransform({
            translate(x, y)
            scale(rx, ry, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color.copy(alpha = b.alpha),
                    1f to Color.Transparent,
                    center = Offset.Zero,
                    radius = 1f,
                ),
                radius = 1f,
            )
        }
    }
    // Top vignette: the pill looks open at the top.
    drawRect(
        Brush.verticalGradient(
            0f to c.vignette.copy(alpha = 0.96f),
            0.17f to c.vignette.copy(alpha = 0.55f),
            0.36f to c.vignette.copy(alpha = 0.12f),
            0.48f to Color.Transparent,
        )
    )
}

/** One drift blob: centre, half-extents and travel as fractions of the button, CSS-style. */
private class Blob(
    val dur: Float,
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val dx: Float,
    val dy: Float,
    val grow: Float,
    val alpha: Float,
    val ink: Int, // 0 glow, 1 body A, 2 body B
)

private val BLOBS = listOf(
    Blob(9f, 0.35f, 0.47f, 0.39f, 0.85f, 0.218f, 0.136f, 1.10f, 1f, 1),   // body A
    Blob(11f, 0.80f, 0.55f, 0.32f, 0.85f, -0.218f, 0.102f, 0.92f, 1f, 2),  // body B
    Blob(6.5f, 0.50f, 1.03f, 0.29f, 0.75f, -0.186f, -0.12f, 1.12f, 1f, 0), // bottom glow, centre
    Blob(8f, 0.12f, 1.02f, 0.22f, 0.60f, 0.308f, -0.072f, 1.15f, 0.8f, 0),
    Blob(7.5f, 0.88f, 1.02f, 0.22f, 0.60f, -0.308f, -0.072f, 1.15f, 0.8f, 0),
    Blob(10f, 0.29f, 0.37f, 0.15f, 0.55f, 0.18f, 0.198f, 1.20f, 0.5f, 0),  // wings
    Blob(12f, 0.73f, 0.37f, 0.15f, 0.55f, -0.18f, 0.242f, 1.15f, 0.5f, 0),
)

/**
 * One continuous vibration for the whole hold — a call in silent, not a click.
 * The amplitude ramps up and never hits zero, so there is no gap between steps.
 *
 * The waveform is deliberately longer than any hold: [stop] is what ends it. A
 * duration guessed from the animation clock ran out early whenever the page was
 * still busy revealing (frames drop, the fill stretches), which read as the buzz
 * dying halfway through the press.
 */
internal class HoldHaptics(context: Context) {
    private val vibrator: Vibrator? = if (android.os.Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun start() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = if (v.hasAmplitudeControl()) {
            val steps = (LONGEST_HOLD_MS / 20L).toInt().coerceAtLeast(1)
            val ramp = (RAMP_MS / 20L).toInt().coerceAtLeast(1)
            VibrationEffect.createWaveform(
                LongArray(steps) { 20L },
                IntArray(steps) { i -> (40 + 215 * (i.toFloat() / ramp).coerceAtMost(1f)).toInt().coerceIn(1, 255) },
                -1,
            )
        } else {
            VibrationEffect.createOneShot(LONGEST_HOLD_MS, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        runCatching { v.vibrate(effect) }
    }

    fun stop() {
        runCatching { vibrator?.cancel() }
    }
}
