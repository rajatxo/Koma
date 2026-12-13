package com.rajatxo.koma.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

// ───────────────────────── sizes (all in dp, so they look the same everywhere) ─────────────────────────

private val ChipH = 38.dp
private val ChipGap = 12.dp
private val PillH = 64.dp          // default capsule thickness
private val CardH = 112.dp         // expanded card: time on bottom, ruler above it
private val TickSpacing = 13.dp

/**
 * Height of the whole picker. It is fixed: the card and the chips live in the space
 * above the capsule, so opening them can never move the Start button below.
 */
internal val PickerHeight = ChipH + ChipGap + CardH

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
private val RulerLabels = mapOf(60 to "1h", 120 to "2h", 240 to "4h", 480 to "8h", 720 to "12h", 1440 to "24h", 0 to "∞")

// ───────────────────────── picker ─────────────────────────

/**
 * [−] [ 30m ] [+] capsule. Tap the time and a card grows out of the top of the capsule
 * with a scrubbable ruler and the preset chips (∞ 15m 30m 1h) above it. Tap the time
 * again to close.
 *
 * The whole block is always [PickerHeight] tall and the capsule is pinned to its
 * bottom, so whatever is composed under this never moves while it opens.
 * [index] is a position in [TimerSteps]; [onIndex] is called whenever it changes.
 */
@Composable
fun TimerPicker(
    index: Int,
    onIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    thickness: Dp = PillH,   // matches the onboarding continue capsule
) {
    val last = TimerSteps.lastIndex
    val scope = rememberCoroutineScope()
    val start = index.coerceIn(0, last)

    // `pos` is the one source of truth: a float so the ruler can slide smoothly between values.
    val pos = remember { Animatable(start.toFloat()).apply { updateBounds(0f, last.toFloat()) } }
    val goal = remember { mutableIntStateOf(start) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    val current by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, last) } }
    val report by rememberUpdatedState(onIndex)
    LaunchedEffect(Unit) { snapshotFlow { current }.collect { report(it) } }

    fun glideTo(i: Int) {
        val target = i.coerceIn(0, last)
        goal.intValue = target
        scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.85f, stiffness = 300f)) }
    }
    fun step(d: Int) = glideTo(goal.intValue + d)

    val transition = updateTransition(expanded, label = "picker")
    val open by transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.86f, stiffness = 360f) },
        label = "open",
    ) { if (it) 1f else 0f }
    val o = open.coerceIn(0f, 1f)

    val shape = RoundedCornerShape(thickness / 2f)
    val sideAlpha = (1f - o * 1.7f).coerceIn(0f, 1f)
    val stepSize = thickness * 0.70f

    BoxWithConstraints(modifier.height(PickerHeight)) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(thickness + (CardH - thickness) * o)
                .glass(shape),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (open > 0.02f) {
                Ruler(
                    pos = pos, goal = goal,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height((CardH - thickness).coerceAtLeast(1.dp))
                        .graphicsLayer { alpha = ((o - 0.35f) / 0.65f).coerceIn(0f, 1f) },
                )
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(thickness)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { expanded = !expanded }
                    .padding(horizontal = thickness * 0.15f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StepButton(
                    plus = false, diameter = stepSize,
                    enabled = !expanded && current > 0, onStep = { step(-1) },
                    modifier = Modifier.graphicsLayer { alpha = sideAlpha },
                )
                TimeText(current)
                StepButton(
                    plus = true, diameter = stepSize,
                    enabled = !expanded && current < last, onStep = { step(1) },
                    modifier = Modifier.graphicsLayer { alpha = sideAlpha },
                )
            }
        }

        // preset chips, only while expanded
        if (open > 0.02f) {
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .height(ChipH)
                    .then(if (o < 0.98f) Modifier.blur(((1f - o) * 8f).dp, BlurredEdgeTreatment.Unbounded) else Modifier)
                    .graphicsLayer {
                        alpha = ((o - 0.2f) / 0.8f).coerceIn(0f, 1f)
                        translationY = 14.dp.toPx() * (1f - o)
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for ((label, minutes) in Presets) {
                    Chip(label, selected = TimerSteps[current] == minutes) {
                        glideTo(TimerSteps.indexOf(minutes))
                    }
                }
            }
        }
    }
}

/**
 * Frosted surface: the same recipe Lutea uses for its glass (white tint over the
 * backdrop, brighter along the top) plus a hairline rim that catches the light.
 */
private fun Modifier.glass(shape: Shape, top: Float = 0.20f, bottom: Float = 0.05f): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = top),
            0.45f to Color.White.copy(alpha = top * 0.42f),
            1f to Color.White.copy(alpha = bottom),
        ),
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.55f),
            0.45f to Color.White.copy(alpha = 0.14f),
            1f to Color.White.copy(alpha = 0.12f),
        ),
        shape,
    )

// ───────────────────────── pieces ─────────────────────────

/** The time. Old text blurs out and slides away, new text blurs in from the other side. */
@Composable
private fun TimeText(index: Int) {
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (fadeIn(tween(200, delayMillis = 70)) + slideInVertically(tween(260)) { dir * it / 2 }) togetherWith
                (fadeOut(tween(120)) + slideOutVertically(tween(220)) { -dir * it / 2 }) using
                SizeTransform(clip = false)
        },
        label = "time",
    ) { i ->
        val blur by transition.animateDp(transitionSpec = { tween(220) }, label = "blur") {
            if (it == EnterExitState.Visible) 0.dp else 7.dp
        }
        BasicText(
            stepLabel(TimerSteps[i]),
            modifier = if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier,
            style = TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(ChipH)
            .glass(CircleShape, top = if (selected) 0.26f else 0.14f)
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

/** Round − / + button. Press and hold to keep stepping. */
@Composable
private fun StepButton(
    plus: Boolean,
    diameter: Dp,   // not `size`: the Canvas draw scope owns that name
    enabled: Boolean,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val stepNow by rememberUpdatedState(onStep)
    var pressed by remember { mutableStateOf(false) }
    val fill by animateFloatAsState(if (pressed) 0.30f else 0.08f, tween(120), label = "fill")

    Box(
        modifier
            .size(diameter)
            .background(Color.White.copy(alpha = fill), CircleShape)
            .glass(CircleShape, top = 0.16f)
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
        Canvas(Modifier.size(diameter * 0.34f)) {
            val c = Color.White.copy(alpha = if (enabled) 0.95f else 0.30f)
            val s = 2.dp.toPx()
            drawLine(c, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), s, StrokeCap.Round)
            if (plus) drawLine(c, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), s, StrokeCap.Round)
        }
    }
}

/**
 * Scrubbable timeline. Drag it sideways: ticks slide under the white marker, and it keeps
 * gliding after you let go, then settles on a value. Steps get coarser further along
 * (5m → 15m → 30m → 1h → ∞), like the video.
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
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
    }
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
        val baseY = 34.dp.toPx()
        val tickW = 1.6f.dp.toPx()
        val half = (cx / spacing).toInt() + 2
        val from = (p.roundToInt() - half).coerceAtLeast(0)
        val to = (p.roundToInt() + half).coerceAtMost(last)
        paint.textSize = 11.sp.toPx()
        val nativeCanvas = drawContext.canvas.nativeCanvas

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
            RulerLabels[v]?.let { tag ->
                paint.color = android.graphics.Color.argb((edge * 0.5f * 255f).toInt(), 255, 255, 255)
                nativeCanvas.drawText(tag, x, baseY + 18.dp.toPx(), paint)
            }
        }
        // the marker you read the value from
        drawLine(
            Color.White,
            Offset(cx, baseY - 24.dp.toPx()), Offset(cx, baseY + 2.dp.toPx()),
            2.6f.dp.toPx(), StrokeCap.Round,
        )
    }
}

// ───────────────────────── start button ─────────────────────────

/** Plain white capsule. Does nothing yet. */
@Composable
fun StartButton(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    onClick: () -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = 600f), label = "press")
    val ink = Color(0xFF0B0C0E)

    Row(
        modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(height * 0.25f)) {
            val play = Path().apply {
                moveTo(0f, 0f); lineTo(size.width, size.height / 2f); lineTo(0f, size.height); close()
            }
            drawPath(play, ink)
            drawPath(play, ink, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
        }
        Spacer(Modifier.width(height * 0.18f))
        BasicText("Start", style = TextStyle(color = ink, fontSize = (height.value * 0.29f).sp, fontWeight = FontWeight.SemiBold))
    }
}
