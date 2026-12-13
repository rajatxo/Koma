package com.rajatxo.koma.ui.screens

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur as backdropBlur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private val ChipH = 38.dp
private val TickSpacing = 13.dp

// ───────────────────────── values ─────────────────────────

/** Every value the picker can land on, in minutes. 0 at the end means ∞ (no limit). */
internal val TimerSteps: List<Int> = buildList {
    addAll(5..120 step 5)       // 5m … 2h
    addAll(135..240 step 15)    // 2h15 … 4h
    addAll(270..480 step 30)    // 4h30 … 8h
    addAll(540..1440 step 60)   // 9h … 24h
    add(0)                      // ∞
}

internal fun stepLabel(minutes: Int): String = when {
    minutes == 0 -> "∞"
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

private val Presets = listOf("∞" to 0, "15m" to 15, "30m" to 30, "1h" to 60)

// ───────────────────────── controls ─────────────────────────

/**
 * The whole bottom block, top to bottom: preset chips, the time capsule (which turns
 * into the timeline when tapped) with − and + either side, and the Start pill.
 *
 * While the timeline is open the chosen value is shown on Start instead of in the
 * capsule, and a tap anywhere else closes it again.
 *
 * [scrollPx] moves the block with the page; [anchor] is the top of the chip row.
 */
@Composable
fun TimerControls(
    index: Int,
    onIndex: (Int) -> Unit,
    thickness: Dp,
    inset: Dp,
    anchor: Dp,
    scrollPx: Float,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    onStart: () -> Unit = {},
) {
    val last = TimerSteps.lastIndex
    val scope = rememberCoroutineScope()
    val start = index.coerceIn(0, last)

    // `pos` is the one source of truth: a float so the ruler can slide smoothly between values.
    val pos = remember { Animatable(start.toFloat()).apply { updateBounds(0f, last.toFloat()) } }
    val goal = remember { mutableIntStateOf(start) }
    var scrubbing by rememberSaveable { mutableStateOf(false) }

    val current by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, last) } }
    val report by rememberUpdatedState(onIndex)
    LaunchedEffect(Unit) { snapshotFlow { current }.collect { report(it) } }

    fun glideTo(i: Int) {
        val target = i.coerceIn(0, last)
        goal.intValue = target
        scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 300f)) }
    }
    fun step(d: Int) = glideTo(goal.intValue + d)

    // one tick per notch, never more than one every 24 ms
    val tick = rememberTicker()
    var tickedAt by remember { mutableIntStateOf(current) }
    LaunchedEffect(current) {
        if (current != tickedAt) {
            tickedAt = current
            tick()
        }
    }

    val anchorPx = with(LocalDensity.current) { anchor.toPx() }
    val shape = RoundedCornerShape(thickness / 2f)
    val stepSize = thickness * 0.78f
    val gap = thickness * 0.30f

    Box(modifier.fillMaxSize()) {
        // tap anywhere else to leave the timeline
        if (scrubbing) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures {
                        scrubbing = false
                        tick()
                    }
                },
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, (anchorPx - scrollPx).roundToInt()) }
                .padding(horizontal = inset),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.height(ChipH),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((label, minutes) in Presets) {
                    Chip(label, selected = TimerSteps[current] == minutes, backdrop = backdrop) {
                        glideTo(TimerSteps.indexOf(minutes))
                    }
                }
            }

            Spacer(Modifier.height(gap))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StepButton(false, stepSize, backdrop, enabled = current > 0, onStep = { step(-1) })
                Spacer(Modifier.width(thickness * 0.16f))
                Box(
                    Modifier
                        .weight(1f)
                        .height(thickness)
                        .then(glass(backdrop, shape))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            scrubbing = !scrubbing
                            tick()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (scrubbing) {
                        Ruler(pos, goal, Modifier.fillMaxSize())
                    } else {
                        PopText(
                            text = stepLabel(TimerSteps[current]),
                            size = (thickness.value * 0.42f).sp,
                            color = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(thickness * 0.16f))
                StepButton(true, stepSize, backdrop, enabled = current < last, onStep = { step(1) })
            }

            Spacer(Modifier.height(gap))

            StartButton(
                height = thickness,
                number = if (scrubbing) stepLabel(TimerSteps[current]) else null,
                onClick = {
                    scrubbing = false
                    onStart()
                },
            )
        }
    }
}

// ───────────────────────── glass ─────────────────────────

/**
 * Real glass: the kyant backdrop blurs the page behind it, then a dark tint and a
 * hairline rim sit on top — the same recipe Lutea's playlist menu uses.
 */
@Composable
private fun glass(backdrop: LayerBackdrop, shape: Shape, tint: Float = 0.42f): Modifier = Modifier
    .clip(shape)
    .drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            colorControls(brightness = 0.05f, contrast = 1f, saturation = 1.2f)
            backdropBlur(20.dp.toPx())
        },
        onDrawSurface = { drawRect(Color.Black.copy(alpha = tint)) },
    )
    .border(1.dp, Color.White.copy(alpha = 0.15f), shape)

// ───────────────────────── pieces ─────────────────────────

@Composable
private fun Chip(text: String, selected: Boolean, backdrop: LayerBackdrop, onClick: () -> Unit) {
    Box(
        Modifier
            .height(ChipH)
            .then(glass(backdrop, CircleShape, tint = if (selected) 0.22f else 0.44f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = TextStyle(
                color = Color.White.copy(alpha = if (selected) 1f else 0.8f),
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

/** Round − / + button, glass, sitting outside the capsule. Press and hold to keep stepping. */
@Composable
private fun StepButton(
    plus: Boolean,
    diameter: Dp,   // not `size`: the Canvas draw scope owns that name
    backdrop: LayerBackdrop,
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val stepNow by rememberUpdatedState(onStep)
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier
            .size(diameter)
            .then(glass(backdrop, CircleShape))
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        stepNow()
                        val repeat = scope.launch {
                            delay(380)
                            while (true) { stepNow(); delay(110) }
                        }
                        tryAwaitRelease()
                        repeat.cancel()
                        pressed = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(diameter * 0.36f)) {
            val c = Color.White.copy(alpha = 0.95f)
            val s = 2.dp.toPx()
            drawLine(c, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), s, StrokeCap.Round)
            if (plus) drawLine(c, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), s, StrokeCap.Round)
        }
    }
}

// ───────────────────────── timeline ─────────────────────────

/**
 * Scrubbable timeline, drawn inside the capsule. Drag it sideways: ticks slide under
 * the white marker, and it keeps gliding after you let go, then settles on a value.
 * Steps get coarser further along (5m → 15m → 30m → 1h → ∞).
 */
@Composable
private fun Ruler(
    pos: Animatable<Float, AnimationVector1D>,
    goal: MutableIntState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val last = TimerSteps.lastIndex
    val spacing = with(LocalDensity.current) { TickSpacing.toPx() }
    val drag = rememberDraggableState { dx ->
        scope.launch(start = CoroutineStart.UNDISPATCHED) { pos.snapTo(pos.value - dx / spacing) }
    }

    Canvas(
        modifier.draggable(
            state = drag,
            orientation = Orientation.Horizontal,
            onDragStarted = { pos.stop() },
            onDragStopped = { velocity ->
                pos.animateDecay(-velocity / spacing, exponentialDecay(frictionMultiplier = 1.8f))
                val settle = pos.value.roundToInt().coerceIn(0, last)
                goal.intValue = settle
                pos.animateTo(settle.toFloat(), spring(dampingRatio = 0.85f, stiffness = 300f))
            },
        ),
    ) {
        val p = pos.value
        val cx = size.width / 2f
        val baseY = size.height * 0.62f
        val tickW = 1.6f.dp.toPx()
        val half = (cx / spacing).toInt() + 2
        val from = (p.roundToInt() - half).coerceAtLeast(0)
        val to = (p.roundToInt() + half).coerceAtMost(last)

        for (i in from..to) {
            val x = cx + (i - p) * spacing
            val edge = (1f - (abs(x - cx) / cx).pow(2f)).coerceIn(0f, 1f)   // fades out toward the sides
            val v = TimerSteps[i]
            val big = v == 0 || v % 60 == 0
            val len = (if (big) 18.dp else if (v % 30 == 0) 13.dp else 9.dp).toPx()
            drawLine(
                Color.White.copy(alpha = edge * if (big) 0.6f else 0.3f),
                Offset(x, baseY - len), Offset(x, baseY), tickW, StrokeCap.Round,
            )
        }
        // the marker you read the value from
        drawLine(
            Color.White,
            Offset(cx, baseY - 24.dp.toPx()), Offset(cx, baseY + 2.dp.toPx()),
            2.6f.dp.toPx(), StrokeCap.Round,
        )
    }
}

// ───────────────────────── digit pop-in ─────────────────────────

/*
 * Transitions.dev "Number pop-in", sampled at the CSS keyframes:
 * a changed digit rises from below with a blur, overshoots its size once and
 * settles; the digit it replaces leaves upward. Each slot is 40 ms behind the
 * previous one, and characters the two numbers share stay still.
 */
private const val DIGIT_MS = 600
private const val DIGIT_STAGGER = 40
private const val DIGIT_OUT_FRACTION = 0.26f   // 155 / 600

private val InY = floatArrayOf(
    0.52f, 0.516f, 0.474f, 0.369f, 0.206f, 0.070f, 0.004f, -0.024f, -0.034f, -0.030f,
    -0.018f, -0.006f, 0.002f, 0.006f, 0.006f, 0.004f, 0.002f, 0.0003f, -0.0005f, -0.0004f, 0f,
)
private val InScale = floatArrayOf(
    0.70f, 0.70f, 0.70f, 0.70f, 0.762f, 0.882f, 0.990f, 1.021f, 1.030f, 1.026f,
    1.016f, 1.006f, 0.998f, 0.994f, 0.994f, 0.996f, 0.998f, 1f, 1f, 1f, 1f,
)
private val InAlpha = floatArrayOf(
    0f, 0.059f, 0.245f, 0.525f, 0.794f, 0.959f, 1f, 1f, 1f, 1f,
    1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f,
)
private val InBlur = floatArrayOf(
    1f, 1f, 1f, 1f, 0.9f, 0.75f, 0.6f, 0.45f, 0.3f, 0.15f,
    0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
)
private val OutY = floatArrayOf(0f, -0.005f, -0.022f, -0.058f, -0.131f, -0.26f, -0.389f, -0.462f, -0.498f, -0.515f, -0.52f)
private val OutScale = floatArrayOf(1f, 0.997f, 0.987f, 0.966f, 0.924f, 0.85f, 0.776f, 0.734f, 0.713f, 0.703f, 0.70f)
private val OutAlpha = floatArrayOf(1f, 1f, 1f, 1f, 1f, 0.833f, 0.42f, 0.187f, 0.069f, 0.015f, 0f)
private val OutBlur = floatArrayOf(0f, 0.009f, 0.042f, 0.112f, 0.252f, 0.5f, 0.748f, 0.888f, 0.958f, 0.991f, 1f)

private fun sample(v: FloatArray, t: Float): Float {
    val x = t.coerceIn(0f, 1f) * (v.size - 1)
    val i = x.toInt().coerceAtMost(v.size - 2)
    return v[i] + (v[i + 1] - v[i]) * (x - i)
}

/** A number whose digits pop in one after another when they change. */
@Composable
private fun PopText(text: String, size: TextUnit, color: Color) {
    Row {
        text.forEachIndexed { i, c -> PopChar(c, i, size, color) }
    }
}

@Composable
private fun PopChar(c: Char, index: Int, size: TextUnit, color: Color) {
    var shown by remember { mutableStateOf(c) }
    var leaving by remember { mutableStateOf<Char?>(null) }
    val clock = remember { Animatable(1f) }

    LaunchedEffect(c) {
        if (c == shown) return@LaunchedEffect
        leaving = shown
        shown = c
        clock.snapTo(0f)
        if (index > 0) delay(index * DIGIT_STAGGER.toLong())
        clock.animateTo(1f, tween(DIGIT_MS, easing = LinearEasing))
        leaving = null
    }

    Box {
        leaving?.let { old -> Glyph(old, size, color, clock.value, incoming = false) }
        Glyph(shown, size, color, clock.value, incoming = true)
    }
}

@Composable
private fun Glyph(c: Char, size: TextUnit, color: Color, t: Float, incoming: Boolean) {
    val density = LocalDensity.current
    val em = with(density) { size.toPx() }
    val blurMax = em * 0.09f

    val y: Float
    val scale: Float
    val alpha: Float
    val blurPx: Float
    if (incoming) {
        y = sample(InY, t) * em
        scale = sample(InScale, t)
        alpha = sample(InAlpha, t)
        blurPx = sample(InBlur, t) * blurMax
    } else {
        val u = (t / DIGIT_OUT_FRACTION).coerceIn(0f, 1f)
        y = sample(OutY, u) * em
        scale = sample(OutScale, u)
        alpha = sample(OutAlpha, u)
        blurPx = sample(OutBlur, u) * blurMax
    }
    val blurDp = with(density) { blurPx.toDp() }

    BasicText(
        c.toString(),
        modifier = Modifier
            .graphicsLayer {
                translationY = y
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .then(if (blurPx > 0.4f) Modifier.blur(blurDp, BlurredEdgeTreatment.Unbounded) else Modifier),
        style = TextStyle(color = color, fontSize = size, fontWeight = FontWeight.SemiBold),
    )
}

// ───────────────────────── start button ─────────────────────────

/** White capsule: the Start pill, or the value while the timeline is open. */
@Composable
fun StartButton(
    height: Dp = 56.dp,
    number: String? = null,
    onClick: () -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = 600f), label = "press")
    val ink = Color(0xFF0B0C0E)

    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number == null) {
            Canvas(Modifier.size(height * 0.25f)) {
                val play = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, 0f); lineTo(size.width, size.height / 2f); lineTo(0f, size.height); close()
                }
                drawPath(play, ink)
                drawPath(play, ink, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
            }
            Spacer(Modifier.width(height * 0.18f))
            BasicText("Start", style = TextStyle(color = ink, fontSize = (height.value * 0.29f).sp, fontWeight = FontWeight.SemiBold))
        } else {
            PopText(number, size = (height.value * 0.46f).sp, color = ink)
        }
    }
}

// ───────────────────────── haptics ─────────────────────────

/** One short tick per notch, throttled so a fast scrub does not queue vibrations. */
@Composable
private fun rememberTicker(): () -> Unit {
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    return remember(vibrator) {
        var last = 0L
        {
            val now = SystemClock.uptimeMillis()
            if (now - last >= 24L) {
                last = now
                if (vibrator?.hasVibrator() == true) {
                    runCatching { vibrator.vibrate(VibrationEffect.createOneShot(10L, 180)) }
                }
            }
            Unit
        }
    }
}
