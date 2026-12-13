package com.rajatxo.koma.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import kotlin.math.*
import kotlinx.coroutines.delay

private const val CenterY = 0.33f      // watch centre, fraction of screen height
internal const val WidthF = 0.72f      // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius
private const val ColorRadius = 0.73f  // colour ends where the minute hand tip reaches
private const val Speed = 1f           // testing: 60f makes one minute pass each second

private val Green = Color(0xFFE3EF26)
private val Red = Color(0xFFDC0000)
private val Yellow = Color(0xFFF9D65C)
private val Orange = Color(0xFFF59B45)
private val Layers = listOf(Red, Yellow, Orange) // 1st, 2nd, 3rd hour

private val Tick = Color(0xFF2E3136)
private val Ink = Color(0xFF0B0C0E)

/** Watch radius for a screen width, shared with the chain warm-up. */
fun watchRadius(screenWidth: Float): Float = screenWidth * WidthF / 2f

@Composable
fun TimerScreen() {
    val resources = LocalContext.current.resources
    val watch = remember {
        BitmapFactory.decodeResource(resources, R.drawable.watch_silver).asImageBitmap()
    }

    // The wheel's position is the only source of truth; a float so it can glide.
    val scope = rememberCoroutineScope()
    val lastStop = TimerStops.lastIndex
    val pos = remember {
        Animatable(TimerStops.indexOf(30).toFloat()).apply { updateBounds(0f, lastStop.toFloat()) }
    }
    val stop by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, lastStop) } }
    val minutes = TimerStops[stop]
    val total = if (minutes < 0) 1440 * 60f else minutes * 60f   // ∞ runs the full dial

    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var done by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val running = startedAt > 0L
    val elapsed = if (running) ((now - startedAt) / 1000f * Speed).coerceIn(0f, total) else 0f

    LaunchedEffect(startedAt) {
        while (startedAt > 0L) {
            now = SystemClock.elapsedRealtime()
            if ((now - startedAt) * Speed >= total * 1000f) {
                done = true
                startedAt = 0L
            }
            delay(50)
        }
    }

    // One haptic per notch, and a new duration always resets the run.
    var tickedAt by remember { mutableIntStateOf(stop) }
    val tick = rememberTicker()
    LaunchedEffect(stop) {
        if (stop == tickedAt) return@LaunchedEffect
        tickedAt = stop
        startedAt = 0L
        done = false
        tick()
    }

    val startOrStop = {
        if (startedAt > 0L) {
            startedAt = 0L
        } else if (total > 0f) {
            done = false
            now = SystemClock.elapsedRealtime()
            startedAt = now
        }
    }

    // Seconds left, as shown on the dial. It glides when a time is picked.
    val shown by animateFloatAsState(
        targetValue = if (done) 0f else total - elapsed,
        animationSpec = if (running) snap<Float>() else tween<Float>(700),
        label = "remaining",
    )
    val hourAngle by animateFloatAsState(-floor((shown + 0.5f) / 3600f) * 30f, label = "hour")

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val r = constraints.maxWidth * WidthF / 2f
        val c = Offset(constraints.maxWidth / 2f, constraints.maxHeight * CenterY)

        TimerBackground()

        val chains by rememberChainScene(r)
        val chainTime = rememberChainTime(chains != null)

        Canvas(Modifier.fillMaxSize()) {
            val t = chainTime.floatValue
            chainsBehind(chains, t, c, r)
            watchMotion(t, c) {
                drawImage(
                    image = watch,
                    dstOffset = IntOffset((c.x - r * 1.05f).roundToInt(), (c.y - r * 1.75f).roundToInt()),
                    dstSize = IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()),
                )
                val d = r * Dial

                // Colour arcs are parked for now — plain ticks.
                dial(c, d)
                ticks(c, d) { null }
                numbers(c, d)

                hand(c, d, hourAngle, 0.52f, HourShape)
                hand(c, d, -shown / 10f, 0.73f, MinuteShape)
                rotate(if (running) -shown * 6f else 0f, c) {
                    drawLine(Color(0xFF7D9BE8), c + Offset(0f, d * 0.18f), c - Offset(0f, d * 0.72f), d * 0.008f, StrokeCap.Round)
                }
                drawCircle(Color(0xFF5A5E64), d * 0.045f, c)
                drawCircle(Ink, d * 0.018f, c)
                glass(c, r * Dial)
                // polished edge of the case catching the light
                crescent(c, r * 0.965f, 288f, 58f, r * 0.040f, 0.12f)
                crescent(c, r * 0.972f, 294f, 46f, r * 0.014f, 0.65f)
                crescent(c, r * 0.972f, 118f, 36f, r * 0.011f, 0.35f)
            }
            chainsFront(chains, t, c, r)
        }

        // Fixed black fade at the bottom: by the red-line height (55% down) the
        // chain is still 15% visible, and it is solid black from 65%.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.55f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,      // 45% down
                        0.09f to Color(0x33000000),  // 50% down
                        0.18f to Color(0xD9000000),  // 55% down — 15% chain left
                        0.36f to Color.Black,        // 65% down
                        1f to Color.Black,
                    ),
                ),
        )

        // Block apps, the presets, the wheel and Start — top to bottom, as drawn.
        val gap = maxHeight * 0.018f
        val blockH = maxHeight * 0.058f
        val presetH = maxHeight * 0.045f
        val wheelH = maxHeight * 0.13f
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = maxWidth * 0.065f,
                    end = maxWidth * 0.065f,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        maxHeight * 0.125f,
                ),
        ) {
            BlockAppsRow(height = blockH)
            Spacer(Modifier.height(gap))
            PresetRow(
                height = presetH,
                active = minutes,
                onPick = { m ->
                    scope.launch {
                        pos.animateTo(
                            TimerStops.indexOf(m).toFloat(),
                            spring(dampingRatio = 0.9f, stiffness = 380f),
                        )
                    }
                },
            )
            Spacer(Modifier.height(gap))
            TimerWheel(pos = pos, height = wheelH)
            Spacer(Modifier.height(gap))
            StartPill(
                height = blockH,
                running = running,
                enabled = total > 0f,
                onClick = startOrStop,
            )
        }
    }
}

// ───────────────────────── controls ─────────────────────────

/** Every stop the wheel can land on, in minutes. -1 is ∞. */
private val TimerStops: List<Int> = buildList {
    add(0)
    addAll(listOf(5, 15, 30, 45))
    addAll(60..720 step 30)
    add(-1)
}

private fun stopLabel(minutes: Int): String = when {
    minutes < 0 -> "∞"
    minutes == 0 -> "0"
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

/** The shield row. Not a control yet. */
@Composable
private fun BlockAppsRow(height: Dp) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height * 0.30f))
            .background(Color(0xFF1B1E22))
            .padding(horizontal = height * 0.32f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_block_apps),
            contentDescription = null,
            tint = KomaColors.Cream,
            modifier = Modifier.size(height * 0.40f),
        )
        Spacer(Modifier.width(height * 0.26f))
        Text(
            text = "Block apps",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = (height.value * 0.32f).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** Flat dark grey chips with black text — no glass. */
@Composable
private fun PresetRow(height: Dp, active: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(height * 0.30f),
    ) {
        for (m in listOf(15, 30, 60, 120)) {
            val selected = active == m
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2f))
                    .background(if (selected) Color(0xFFCFD3D8) else Color(0xFF5A5D63))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onPick(m) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stopLabel(m),
                    color = Color.Black,
                    fontFamily = CalSansFamily,
                    fontSize = (height.value * 0.40f).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Vertical wheel: drag it, it snaps to a stop and ticks. */
@Composable
private fun TimerWheel(pos: Animatable<Float, AnimationVector1D>, height: Dp) {
    val scope = rememberCoroutineScope()
    val last = TimerStops.lastIndex
    val rowH = height / 3
    val rowPx = with(LocalDensity.current) { rowH.toPx() }
    val drag = rememberDraggableState { dy ->
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            pos.snapTo((pos.value - dy / rowPx).coerceIn(0f, last.toFloat()))
        }
    }
    val p = pos.value

    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .draggable(
                state = drag,
                orientation = Orientation.Vertical,
                onDragStarted = { pos.stop() },
                onDragStopped = { v ->
                    pos.animateDecay(-v / rowPx, exponentialDecay(frictionMultiplier = 1.6f))
                    pos.animateTo(
                        pos.value.roundToInt().coerceIn(0, last).toFloat(),
                        spring(dampingRatio = 0.9f, stiffness = 400f),
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // the band the chosen value sits in
        Box(
            Modifier
                .fillMaxWidth()
                .height(rowH)
                .background(Color(0xFF101215), RoundedCornerShape(rowH * 0.34f)),
        )
        for (i in 0..last) {
            val d = i - p
            if (abs(d) > 2.2f) continue
            val f = 1f - abs(d) / 2.4f
            Text(
                text = stopLabel(TimerStops[i]),
                color = KomaColors.Cream.copy(alpha = 0.22f + 0.78f * f),
                fontFamily = CalSansFamily,
                fontSize = (rowH.value * 0.60f).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier
                    .offset { IntOffset(0, (d * rowPx).roundToInt()) }
                    .graphicsLayer {
                        val s = 0.82f + 0.18f * f
                        scaleX = s
                        scaleY = s
                    },
            )
        }
    }
}

@Composable
private fun StartPill(height: Dp, running: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = 600f), label = "press")
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.35f
            }
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (running) "Stop" else "Start",
            color = Ink,
            fontFamily = CalSansFamily,
            fontSize = (height.value * 0.38f).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** One short tick per notch, throttled so a fast drag does not queue vibrations. */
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
            if (now - last >= 30L) {
                last = now
                runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(8L, 160)) }
            }
            Unit
        }
    }
}


/** Grey dial, over the PNG dial, so the watch stands off the dark page. */
private fun DrawScope.dial(c: Offset, d: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF9DA1A7), Color(0xFF6E7278)),
            center = c - Offset(0f, d * 0.25f), radius = d * 1.3f,
        ),
        d, c,
    )
}

/** Sector from `from` to `to` seconds, anticlockwise from ∞. One turn is one hour. */
private fun DrawScope.sector(c: Offset, d: Float, from: Float, to: Float, color: Color) {
    if (to <= from) return
    val radius = d * ColorRadius
    drawArc(
        color = color,
        startAngle = -90f - from / 10f,
        sweepAngle = -(to - from) / 10f,
        useCenter = true,
        topLeft = c - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
    )
}

/** Minute marks, inked dark on a light colour and light on a dark one. */
private fun DrawScope.ticks(c: Offset, d: Float, under: (Float) -> Color?) {
    for (m in 0 until 60) {
        val major = m % 5 == 0
        val a = Math.toRadians(m * 6.0)
        fun at(radius: Float) = c - Offset(sin(a).toFloat(), cos(a).toFloat()) * (d * radius)

        val color = when (val under = under(m * 60f)) {
            null -> Tick.copy(alpha = if (major) 1f else 0.5f)
            else -> {
                val luma = 0.3f * under.red + 0.59f * under.green + 0.11f * under.blue
                val ink = if (luma > 0.55f) Ink else Color(0xFFF4F6F8)
                ink.copy(alpha = if (major) 0.9f else 0.55f)
            }
        }
        drawLine(
            color,
            at(if (major) 0.64f else 0.67f), at(0.71f),
            d * if (major) 0.014f else 0.006f, StrokeCap.Round,
        )
    }
}

/** Dark labels: ∞ at the top, then 5…55 running anticlockwise. */
private fun DrawScope.numbers(c: Offset, d: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = -0.03f
        color = 0xFF121417.toInt()
    }
    val bounds = android.graphics.Rect()
    val canvas = drawContext.canvas.nativeCanvas
    for (m in 0 until 60 step 5) {
        val label = if (m == 0) "∞" else m.toString()
        paint.textSize = d * if (m == 0) 0.23f else 0.135f
        paint.getTextBounds(label, 0, label.length, bounds)
        val a = Math.toRadians(m * 6.0)
        canvas.drawText(
            label,
            c.x - sin(a).toFloat() * d * 0.845f,
            c.y - cos(a).toFloat() * d * 0.845f - bounds.exactCenterY(),
            paint,
        )
    }
}

// Hand outlines traced from the reference art, as (position, half-width) pairs.
// Position 0 is the pivot and 1 is the tip; negative values are the tail.
private val MinuteShape = floatArrayOf(
    -0.341f, 0.017f, -0.334f, 0.029f, -0.320f, 0.043f, -0.303f, 0.051f,
    -0.289f, 0.052f, -0.275f, 0.051f, -0.256f, 0.044f, -0.242f, 0.033f,
    -0.233f, 0.021f, -0.221f, 0.016f, -0.211f, 0.016f, -0.200f, 0.019f,
    -0.190f, 0.029f, -0.185f, 0.028f, -0.176f, 0.017f, -0.162f, 0.011f,
    -0.079f, 0.009f, -0.070f, 0.010f, -0.058f, 0.015f, -0.049f, 0.027f,
    -0.032f, 0.042f, -0.023f, 0.047f, -0.004f, 0.051f, 0.020f, 0.047f,
    0.027f, 0.043f, 0.074f, 0.030f, 0.140f, 0.018f, 0.199f, 0.011f,
    0.261f, 0.010f, 0.296f, 0.011f, 0.357f, 0.018f, 0.438f, 0.036f,
    0.447f, 0.025f, 0.454f, 0.021f, 0.471f, 0.019f, 0.480f, 0.024f,
    0.492f, 0.039f, 0.499f, 0.045f, 0.513f, 0.052f, 0.525f, 0.055f,
    0.546f, 0.051f, 0.600f, 0.029f, 0.659f, 0.014f, 0.688f, 0.010f,
    0.773f, 0.007f, 0.992f, 0.008f, 0.999f, 0.004f,
)
private val HourShape = floatArrayOf(
    -0.481f, 0.018f, -0.471f, 0.041f, -0.454f, 0.058f, -0.434f, 0.069f,
    -0.401f, 0.075f, -0.384f, 0.073f, -0.364f, 0.065f, -0.347f, 0.054f,
    -0.327f, 0.031f, -0.314f, 0.024f, -0.290f, 0.023f, -0.280f, 0.027f,
    -0.270f, 0.039f, -0.264f, 0.042f, -0.244f, 0.023f, -0.223f, 0.014f,
    -0.120f, 0.013f, -0.100f, 0.018f, -0.067f, 0.061f, -0.050f, 0.074f,
    -0.020f, 0.085f, 0.000f, 0.087f, 0.014f, 0.086f, 0.044f, 0.076f,
    0.090f, 0.045f, 0.137f, 0.025f, 0.191f, 0.014f, 0.241f, 0.015f,
    0.291f, 0.024f, 0.334f, 0.041f, 0.341f, 0.040f, 0.358f, 0.027f,
    0.378f, 0.027f, 0.391f, 0.034f, 0.414f, 0.070f, 0.434f, 0.082f,
    0.468f, 0.088f, 0.488f, 0.083f, 0.565f, 0.041f, 0.618f, 0.024f,
    0.652f, 0.017f, 0.735f, 0.009f, 0.992f, 0.010f, 0.999f, 0.006f,
)

private fun DrawScope.hand(c: Offset, d: Float, angle: Float, len: Float, shape: FloatArray) {
    val l = d * len
    val path = Path().apply {
        moveTo(c.x, c.y - shape[0] * l)
        for (i in shape.indices step 2) lineTo(c.x + shape[i + 1] * l, c.y - shape[i] * l)
        for (i in shape.size - 2 downTo 0 step 2) lineTo(c.x - shape[i + 1] * l, c.y - shape[i] * l)
        close()
    }
    translate(-d * 0.018f, d * 0.03f) {
        rotate(angle, c) { drawPath(path, Color.Black.copy(alpha = 0.22f)) }
    }
    rotate(angle, c) { drawPath(path, Ink) }
}

private fun DrawScope.glass(c: Offset, d: Float) {
    drawCircle(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.32f to Color.White.copy(alpha = 0.02f),
            0.75f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.04f),
            start = c + Offset(-d * 0.7f, -d * 0.7f),
            end = c + Offset(d * 0.7f, d * 0.7f),
        ),
        d, c,
    )
    // reflections on the domed crystal: thin at both ends, like real glass
    crescent(c, d * 0.90f, 196f, 78f, d * 0.070f, 0.08f)
    crescent(c, d * 0.915f, 200f, 70f, d * 0.026f, 0.42f)
    crescent(c, d * 0.915f, 28f, 46f, d * 0.014f, 0.18f)
    drawCircle(Color.Black.copy(alpha = 0.18f), d * 0.975f, c, style = Stroke(d * 0.05f))
}

/** A curved streak of light that tapers to a point at both ends. Angles are in degrees. */
private fun DrawScope.crescent(c: Offset, radius: Float, from: Float, sweep: Float, width: Float, alpha: Float) {
    val steps = 40
    fun point(i: Int, side: Float): Offset {
        val k = i / steps.toFloat()
        val a = (from + sweep * k) * PI.toFloat() / 180f
        val rr = radius + side * width / 2f * sin(PI.toFloat() * k).coerceAtLeast(0f)
        return Offset(c.x + rr * cos(a), c.y + rr * sin(a))
    }
    val shape = Path().apply {
        val first = point(0, 1f)
        moveTo(first.x, first.y)
        for (i in 1..steps) point(i, 1f).let { lineTo(it.x, it.y) }
        for (i in steps downTo 0) point(i, -1f).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(shape, Color.White.copy(alpha = alpha))
}

private fun DrawScope.flare(at: Offset, size: Float, strength: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = strength),
            0.18f to Color.White.copy(alpha = strength * 0.3f),
            1f to Color.Transparent,
            center = at, radius = size,
        ),
        size, at, blendMode = BlendMode.Screen,
    )
}
