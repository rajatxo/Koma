package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val Smoke = listOf(
    0f to 0xFF26252B, 0.17f to 0xFF222128, 0.29f to 0xFF1E1D24, 0.40f to 0xFF19181F, 0.52f to 0xFF17161B,
    0.63f to 0xFF131215, 0.75f to 0xFF0E0D10, 0.86f to 0xFF0A090C, 1f to 0xFF0A090C,
)

private val SilverLook = CardLook(
    key = "silver", fill = Smoke,
    inner = listOf(Light(0xAEE8E8F0, 14f, 16f), Light(0x70E8E8EE, -4f, 13f), Light(0x26FFFFFF, 0f, 4f)),
    outer = listOf(Light(0x78E6E6EE, 7f, 8f), Light(0x1EE6E6EE, 30f, 24f), Light(0x12FFFFFF, 0f, 4f)),
    rim = listOf(0f to 0x40FFFFFF, 0.3f to 0x18FFFFFF, 0.7f to 0x1CFFFFFF, 1f to 0x50FFFFFF),
)

private val BalanceLook = CardLook(
    key = "balance", fill = Smoke,
    inner = listOf(Light(0xAEE8E8F0, 14f, 16f), Light(0x38E8E8EE, -1f, 5f), Light(0x24FFFFFF, 0f, 4f)),
    outer = SilverLook.outer, rim = SilverLook.rim,
)

private val TealLook = CardLook(
    key = "teal",
    fill = listOf(
        0f to 0xFF1C1B1E, 0.14f to 0xFF111013, 0.40f to 0xFF0D0C0F, 0.60f to 0xFF0B0A0D, 0.70f to 0xFF0A1012, 0.77f to 0xFF091616,
        0.806f to 0xFF072425, 0.841f to 0xFF063F37, 0.876f to 0xFF03604F, 0.912f to 0xFF058A73, 0.929f to 0xFF14A88B,
        0.947f to 0xFF29C9A5, 0.965f to 0xFF3FE7C1, 0.982f to 0xFF7FF0D3, 1f to 0xFFBFF6E6,
    ),
    inner = listOf(Light(0x78E8E8EE, 2f, 9f), Light(0x2632E6BC, 0f, 5f)),
    outer = listOf(Light(0xB01FC49A, 13f, 13f), Light(0x3A1FC49A, 24f, 24f), Light(0x2A1FC49A, 0f, 8f)),
    rim = listOf(0f to 0x50FFFFFF, 0.22f to 0x28FFFFFF, 0.5f to 0x5040E0BC, 0.8f to 0x90A8F5E0, 1f to 0xE0E8FFF8),
)

private val GreenLook = CardLook(
    key = "green",
    fill = listOf(
        0f to 0xFF232227, 0.14f to 0xFF19181D, 0.40f to 0xFF151419, 0.55f to 0xFF111014, 0.64f to 0xFF0E1416, 0.72f to 0xFF0D1C16,
        0.79f to 0xFF0E2A1D, 0.85f to 0xFF10351F, 0.90f to 0xFF1E6A40, 0.95f to 0xFF2E8F55, 1f to 0xFF46B873,
    ),
    inner = listOf(Light(0x70E8E8EE, 4f, 11f), Light(0x1C40E080, 0f, 5f)),
    outer = listOf(Light(0xA0209A50, 13f, 13f), Light(0x34209A50, 24f, 24f), Light(0x26209A50, 0f, 7f)),
    rim = listOf(0f to 0x50FFFFFF, 0.3f to 0x20FFFFFF, 0.6f to 0x3450D890, 0.85f to 0x7090F0B8, 1f to 0xC8D8FFE4),
)

private val DialLook = CardLook(
    key = "dial",
    fill = listOf(
        0f to 0xFF302F34, 0.17f to 0xFF27262B, 0.29f to 0xFF1F1E23, 0.40f to 0xFF1A191E, 0.52f to 0xFF15161B, 0.63f to 0xFF131215,
        0.75f to 0xFF0F0E11, 0.86f to 0xFF0B0A0D, 1f to 0xFF09080B,
    ),
    inner = listOf(Light(0x6CF0F0F6, 16f, 13f), Light(0x40FFFFFF, 0f, 4f)),
    // the clip shows this one on white with a dark shadow; on black it gets a faint light instead
    outer = listOf(Light(0x38E6E6EE, 7f, 9f), Light(0x14E6E6EE, 28f, 24f)),
    rim = listOf(0f to 0x40FFFFFF, 0.4f to 0x22FFFFFF, 1f to 0x26FFFFFF), sheen = 0x60FFFFFF,
)

private val Dim = Color(0xFF77767C)
private val Soft = Color(0xFF9A999F)
private val Teal = Color(0xFF2FE0BD)
private val Mint = Color(0xFFB9FFEE)

/** Seconds since this card came on screen; rests while it is off screen. */
@Composable
private fun rememberCardClock(running: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            time.floatValue += ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
        }
    }
    return time
}

/** A blurred shape painted once into a picture; [x], [y], [w], [h] in board units. */
private class SoftShape(val image: ImageBitmap, val x: Float, val y: Float, val w: Float, val h: Float)

private fun softShape(x: Float, y: Float, w: Float, h: Float, sigma: Float, k: Float, color: Color = Color.White, draw: (android.graphics.Canvas, Paint, Float) -> Unit): SoftShape {
    val b = Bitmap.createBitmap(max(1, (w * k).roundToInt()), max(1, (h * k).roundToInt()), Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(b)
    c.translate(-x * k, -y * k)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.argb((color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt())
    p.maskFilter = BlurMaskFilter(max(0.1f, sigma * k / 0.57735f), BlurMaskFilter.Blur.NORMAL)
    draw(c, p, k)
    return SoftShape(b.asImageBitmap(), x, y, w, h)
}

private fun DrawScope.soft(s: SoftShape, dx: Float = 0f, dy: Float = 0f, alpha: Float = 1f) {
    val u = density
    drawImage(
        s.image, dstOffset = IntOffset(((s.x + dx) * u).roundToInt(), ((s.y + dy) * u).roundToInt()),
        dstSize = IntSize((s.w * u).roundToInt(), (s.h * u).roundToInt()), alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium,
    )
}

private fun DrawScope.at(x: Float, y: Float) = Offset(x * density, y * density)

// ====================================================================================
// 1. Alarms
// ====================================================================================

private class Alarm(val id: Int, val label: String, val time: String, val half: String) {
    var on by mutableStateOf(false)
    var vibration by mutableStateOf(true)
    var snooze by mutableStateOf(true)
    var skip by mutableStateOf(false)
}

private const val AlarmH = 127.5f
private const val AlarmOpenH = 315.5f
private const val AlarmGap = 14f
private const val AlarmTop = 93.5f

@Composable
internal fun AlarmsCard(width: Dp) {
    val haptics = rememberCardHaptics()
    val alarms = remember { mutableStateListOf(Alarm(0, "Walk the dog", "8:15", "AM"), Alarm(1, "Wake up", "7:30", "AM")) }
    val opened = remember { mutableIntStateOf(-1) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    GlassCard(SilverLook, width) {
        val u = androidx.compose.ui.platform.LocalDensity.current.density
        // one value per alarm: 0 closed, 1 open
        val open = alarms.map { a ->
            key(a.id) {
                animateFloatAsState(if (opened.intValue == a.id) 1f else 0f, tween(680, if (opened.intValue == a.id) 140 else 160, Glide), label = "open")
            }
        }
        fun top(i: Int): Float = AlarmTop + (0 until i).sumOf { (mix(AlarmH, AlarmOpenH, open[it].value) + AlarmGap).toDouble() }.toFloat()

        fun slide(id: Int) {
            opened.intValue = id
            scope.launch {
                val from = scroll.value / u
                val index = alarms.indexOfFirst { it.id == id }
                val target = if (index < 0) 0f else AlarmTop + index * (AlarmH + AlarmGap) - 68.5f
                delay(140)
                Animatable(0f).animateTo(1f, tween(680, 0, Glide)) {
                    scope.launch { scroll.scrollTo((mix(from, target, value) * u).roundToInt()) }
                }
            }
        }

        val total by remember { derivedStateOf { top(alarms.size) - AlarmGap + 90f } }
        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(total.dp)) {
                Spacer(
                    Modifier.offset(34.dp, 44.5.dp).size(19.dp).drawBehind {
                        val c = center; val s = Stroke(1.8f * u, cap = StrokeCap.Round)
                        drawCircle(Color.White, 7f * u, c, style = s)
                        drawLine(Color.White, c, c + at(0f, -3.8f), 1.7f * u, StrokeCap.Round)
                        drawLine(Color.White, c, c + at(2.8f, 1.4f), 1.7f * u, StrokeCap.Round)
                    },
                )
                Label("Alarms", 61f, 54f, 17f, Color.White, weight = 500)
                Label("${alarms.size}", 124f, 54f, 17f, Dim)
                RoundButton(319f, 53.5f, "Add alarm", {
                    haptics.tap()
                    val hour = 9 + alarms.size - 2
                    val id = (alarms.maxOfOrNull { it.id } ?: 0) + 1
                    alarms += Alarm(id, "New alarm", "${(hour - 1) % 12 + 1}:00", if (hour % 24 < 12) "AM" else "PM")
                    scope.launch {
                        delay(60)
                        scroll.animateScrollTo(scroll.maxValue, tween(600, easing = Glide))
                    }
                }) {
                    drawLine(Color.White, center - at(7f, 0f), center + at(7f, 0f), 1.8f * u, StrokeCap.Round)
                    drawLine(Color.White, center - at(0f, 7f), center + at(0f, 7f), 1.8f * u, StrokeCap.Round)
                }

                alarms.forEachIndexed { i, alarm ->
                    key(alarm.id) {
                        AlarmRow(alarm, { open[i].value }, Modifier.offset { IntOffset((34f * u).roundToInt(), (top(i) * u).roundToInt()) }, haptics) { on ->
                            alarm.on = on
                            slide(if (on) alarm.id else alarms.firstOrNull { it.on }?.id ?: -1)
                        }
                    }
                }

                val quiet by animateFloatAsState(if (alarms.none { it.on }) 1f else 0f, tween(if (alarms.none { it.on }) 350 else 180, if (alarms.none { it.on }) 700 else 0), label = "quiet")
                Box(Modifier.offset { IntOffset(0, ((total - 49f) * u).roundToInt()) }.graphicsLayer { appear(quiet, 6f, 6f) }) {
                    Spacer(Modifier.offset(128.5.dp, (-2.5).dp).size(5.dp).background(Dim, CircleShape))
                    Label("All alarms are off", 141f, 0f, 13.5f, Soft)
                }
            }
        }
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, open: () -> Float, modifier: Modifier, haptics: CardHaptics, onSwitch: (Boolean) -> Unit) {
    val u = androidx.compose.ui.platform.LocalDensity.current.density
    val lit by animateFloatAsState(if (alarm.on) 1f else 0f, tween(220), label = "lit")
    val shape = SquircleShape(38.dp)
    val height by remember { derivedStateOf { mix(AlarmH, AlarmOpenH, open()) } }
    // the options come in one after another, and leave together
    val details by animateFloatAsState(if (alarm.on && open() > 0.2f) 1f else 0f, tween(if (alarm.on) 620 else 190, easing = LinearEasing), label = "details")
    Box(
        modifier.size(304.dp, height.dp).clip(shape).drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.055f))))
            drawPath(squircle(0f, 0f, size.width, size.height, 38f * u), Color.White.copy(alpha = 0.075f), style = Stroke(2f * u))
        },
    ) {
        Label(alarm.label, 22f, 31.5f, 14.5f, Soft)
        Label(alarm.time, 21.5f, 75f, 51f, lerp(Color(0xFF77767A), Color.White, lit), weight = 500, spacing = -0.02f)
        val after = when (alarm.time.length) { 4 -> if (alarm.time.contains('1')) 123f else 129f; else -> 152f }
        Label(alarm.half, after, 85.5f, 18.5f, lerp(Color(0xFF6B6A6F), Soft, lit))
        CardSwitch(alarm.on, alarm.label, 229f, 63.5f, 53f, 32f, haptics, onSwitch)

        if (details > 0f) {
            fun step(i: Int) = if (alarm.on) part(details, 0.17f * i, 0.17f * i + 0.5f, SoftOut) else details
            Box(Modifier.fillMaxSize().graphicsLayer { appear(step(0), 7f, 14f) }) {
                Spacer(Modifier.offset(22.dp, 118.5.dp).size(260.dp, 1.dp).background(Color.White.copy(alpha = 0.06f)))
                Box(
                    Modifier.offset(22.dp, 133.dp).size(260.dp, 45.dp).clip(RoundedCornerShape(14.dp))
                        .background(Accent.copy(alpha = if (alarm.skip) 0.26f else 0.14f))
                        .press("Skip once") { haptics.tap(); alarm.skip = !alarm.skip },
                ) { Label(if (alarm.skip) "Skipping tomorrow" else "Skip once tomorrow", 130f, 22.5f, 16f, Accent, align = 0.5f) }
            }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(step(1), 7f, 14f) }) {
                Label("Vibration", 22f, 210f, 16.5f, Color.White)
                Label(if (alarm.vibration) "On" else "Off", 22f, 232.5f, 13.5f, if (alarm.vibration) Accent else Dim)
                CardSwitch(alarm.vibration, "Vibration", 234f, 219.5f, 48f, 29f, haptics) { alarm.vibration = it }
            }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(step(2), 7f, 14f) }) {
                Label("Snooze", 22f, 264f, 16.5f, Color.White)
                Label(if (alarm.snooze) "On" else "Off", 22f, 286.5f, 13.5f, if (alarm.snooze) Accent else Dim)
                if (alarm.snooze) Label("· 9 min, 3 times", 44f, 286.5f, 13.5f, Dim)
                CardSwitch(alarm.snooze, "Snooze", 234f, 273.5f, 48f, 29f, haptics) { alarm.snooze = it }
            }
        }
    }
}

@Composable
private fun RoundButton(x: Float, y: Float, label: String, onClick: () -> Unit, icon: DrawScope.() -> Unit) {
    val touch = remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (touch.value) 0.88f else 1f, spring(0.5f, 700f), label = "press")
    LaunchedEffect(touch.value) { if (touch.value) { delay(90); touch.value = false } }
    Box(
        Modifier.offset((x - 24f).dp, (y - 24f).dp).size(48.dp).press(label) { touch.value = true; onClick() }
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.085f), 18.5f * density)
                drawCircle(Color.White.copy(alpha = 0.09f), 18.2f * density, style = Stroke(density))
                icon()
            },
    )
}

// ====================================================================================
// 2. Revenue graph
// ====================================================================================

private const val RunLength = 6.35f       // the whole entrance, in seconds
private const val LoadPeriod = 374f
private const val FinalAt = 748f          // where the final part of the line starts on the long strip

private val finalLine = listOf(
    0f to 326f, 30f to 322f, 62f to 318f, 96f to 316.5f, 128f to 321f, 156f to 323.5f, 176f to 316f, 191f to 301f, 201f to 276f,
    212f to 235f, 220f to 213f, 230f to 206f, 241f to 213f, 256f to 256f, 266f to 278f, 278f to 295f, 296f to 307f, 331f to 313.5f, 372f to 307f, 420f to 300f,
)

private fun lineY(world: Float): Float {
    fun load(x: Float): Float {
        fun bump(c: Float, w: Float, h: Float): Float { val d = (x - c) / w; return h * exp(-d * d) }
        var y = 324f
        for (n in -1..2) y -= bump(82f + n * LoadPeriod, 45f, 46f) + bump(274f + n * LoadPeriod, 48f, 80f)
        return y
    }
    fun final(x: Float): Float {
        if (x <= 0f) return finalLine[0].second
        val i = finalLine.indexOfFirst { it.first > x }.let { if (it < 0) finalLine.lastIndex else it }
        val a = finalLine[max(0, i - 2)]; val b = finalLine[i - 1]; val c = finalLine[i]; val d = finalLine[min(finalLine.lastIndex, i + 1)]
        val h = c.first - b.first
        val t = ((x - b.first) / h).coerceIn(0f, 1f)
        val m0 = (c.second - a.second) / (c.first - a.first) * h
        val m1 = (d.second - b.second) / (d.first - b.first) * h
        val t2 = t * t; val t3 = t2 * t
        return (2 * t3 - 3 * t2 + 1) * b.second + (t3 - 2 * t2 + t) * m0 + (-2 * t3 + 3 * t2) * c.second + (t3 - t2) * m1
    }
    val x = world - FinalAt
    val join = part(x, -50f, 10f)
    val s = join * join * (3f - 2f * join)
    return if (s <= 0f) load(world) else if (s >= 1f) final(x) else mix(load(world), final(x), s)
}

@Composable
internal fun RevenueCard(width: Dp, visible: Boolean) {
    val haptics = rememberCardHaptics()
    val clock = rememberCardClock(visible)
    val run = remember { Animatable(0f) }
    val gone = remember { Animatable(0f) }            // the exit before a replay
    var round by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    val finger = remember { Animatable(230f) }        // the point; it can be dragged along the line
    var held by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (visible && !started) started = true

    LaunchedEffect(started, round) {
        if (!started) return@LaunchedEffect
        if (round > 0) gone.animateTo(1f, tween(950, easing = LinearEasing))
        run.snapTo(0f); finger.snapTo(230f); gone.snapTo(0f)
        run.animateTo(RunLength, tween((RunLength * 1000).toInt(), easing = LinearEasing))
        haptics.done()
    }

    GlassCard(TealLook, width, glow = { 0.86f + 0.14f * sin(clock.floatValue * 2.2f) }) {
        val settled by remember { derivedStateOf { run.value >= RunLength && gone.value == 0f } }
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val u = density
                val line = Path()
                val halo = softShape(0f, 0f, 150f, 150f, 0.1f, 1f) { c, p, _ ->
                    p.maskFilter = null
                    p.shader = android.graphics.RadialGradient(75f, 75f, 75f, intArrayOf(0xD020D8AC.toInt(), 0x7014A888, 0x260C705C, 0), floatArrayOf(0f, 0.28f, 0.62f, 1f), android.graphics.Shader.TileMode.CLAMP)
                    c.drawCircle(75f, 75f, 75f, p)
                }
                onDrawBehind {
                    val t = run.value; val g = gone.value
                    // the light at the bottom breathes
                    val breath = 0.5f + 0.5f * sin(clock.floatValue * 2.2f)
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF046B57).copy(alpha = 0.26f * (1f - breath))), 380f * u, 452f * u),
                    )
                    val grey = part(t, 2.35f, 2.6f) * (1f - part(t, 4.8f, 5.05f))
                    if (grey > 0f) {
                        val s = clock.floatValue
                        placeholder(39.5f, 50f, 69f, 10.5f, 4f, s, grey)
                        placeholder(39.5f, 84f, 100f, 41f, 9f, s, grey)
                        placeholder(39.5f, 143f, 115f, 8.5f, 4f, s, grey)
                    }

                    val move = part(t, 3.35f, 5.95f, androidx.compose.animation.core.CubicBezierEasing(0.36f, 0f, 0.36f, 1f))
                    val shift = FinalAt * move
                    val drawn = 372f * part(t, 2.5f, 3.1f) + if (t >= 3.1f) 4f else 0f
                    val wiped = 376f * part(g, 0.40f, 1f)

                    // thin lines under the graph, once it has settled
                    val grid = part(t, 5.9f, RunLength) * (1f - part(g, 0.1f, 0.4f))
                    if (grid > 0f) for (i in 0..8) {
                        val x = 34.5f + 39.4f * i
                        val y = lineY(x + shift)
                        drawLine(
                            Brush.verticalGradient(listOf(Color(0xFF9FE8D8).copy(alpha = 0.20f * grid), Color(0xFF9FE8D8).copy(alpha = 0f)), y * u, 412f * u),
                            at(x, y + 3f), at(x, 412f), 1.6f * u,
                        )
                    }

                    if (drawn > 4f && wiped < 372f) {
                        line.rewind()
                        var x = wiped
                        line.moveTo(x * u, lineY(x + shift) * u)
                        while (x < drawn) { x = min(x + 2.5f, drawn); line.lineTo(x * u, lineY(x + shift) * u) }
                        // brighter on the way to the final peak
                        val peak = FinalAt + 230f - shift
                        fun stops(low: Color, high: Color) = Brush.horizontalGradient(
                            0f to low, 0.36f to lerp(low, high, 0.45f), 0.5f to high, 0.62f to lerp(low, high, 0.5f), 1f to low,
                            startX = (peak - 230f) * u, endX = (peak + 230f) * u,
                        )
                        fun stroke(w: Float) = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        drawPath(line, stops(Color(0x0F19C9A0), Color(0x1C2FF0C8)), style = stroke(17f))
                        drawPath(line, stops(Color(0x1E19C9A0), Color(0x302FF0C8)), style = stroke(11f))
                        drawPath(line, stops(Color(0x5010A886), Color(0x6820DDB4)), style = stroke(6.5f))
                        drawPath(line, stops(Color(0xFF109E80), Color(0xFFA6FFEC)), style = stroke(2.9f))
                    }

                    val show = part(t, 3.15f, 3.4f) * (1f - part(g, 0.25f, 0.42f))
                    if (show > 0f) {
                        val x = if (t < RunLength) mix(26f, 230f, move) else finger.value
                        val y = lineY(x + shift)
                        val swell = if (held) 1.18f else 1f + 0.05f * sin(clock.floatValue * 3f)
                        soft(SoftShape(halo.image, -75f * swell, -75f * swell, 150f * swell, 150f * swell), x, y, show * 0.95f)
                        drawLine(
                            Brush.verticalGradient(0f to Teal.copy(alpha = 0.95f * show), 0.7f to Teal.copy(alpha = 0.75f * show), 1f to Teal.copy(alpha = 0f), startY = y * u, endY = 432f * u),
                            at(x, y), at(x, 432f), 1.9f * u,
                        )
                        drawCircle(Color(0xFFE4FFF8).copy(alpha = show), 8.8f * u, at(x, y))
                        drawCircle(Color.White.copy(alpha = show), 6f * u, at(x, y))
                    }
                }
            },
        )

        // "Syncing revenue", letter by letter
        val writing by remember { derivedStateOf { run.value < 2.45f && gone.value == 0f } }
        if (writing) Syncing { run.value }

        val step by remember { derivedStateOf { floor(run.value * 14f).toInt() } }
        if (step > 4.75f * 14) {
            val t = step / 14f
            Box(Modifier.fillMaxSize().graphicsLayer { appear(1f - part(gone.value, 0f, 0.32f), 5f, -5f) }) {
                val value = if (!settled) 48 else shownValue(finger.value)
                Label(if (settled) "REVENUE" else scramble("REVENUE", t, 4.75f, step, "ABCDEFGHJKNRSUVWX"), 39.5f, 55.5f, 14f, Color.White, spacing = 0.02f)
                Label(if (settled) "$value%" else scramble("48%", t, 4.8f, step, "0123456789"), 40f, 106.5f, 56f, Color.White, weight = 500, spacing = -0.01f)
                Label(if (settled) "growth vs last quarter" else scramble("growth vs last quarter", t, 4.95f, step, "abdghjkmnrtuxyz"), 39.5f, 148f, 12.8f, Dim)
            }
        }

        // tap: play again. Drag sideways: read the line.
        Spacer(
            Modifier.fillMaxSize()
                .press("Play again") { if (settled) { haptics.tap(); round++ } }
                .pointerInput(Unit) {
                    val u = density
                    fun back() { held = false; scope.launch { finger.animateTo(230f, spring(0.8f, 160f)) } }
                    detectHorizontalDragGestures(
                        onDragStart = { if (settled) { held = true; haptics.tap() } }, onDragEnd = ::back, onDragCancel = ::back,
                    ) { change, by ->
                        if (!settled) return@detectHorizontalDragGestures
                        change.consume()
                        val old = finger.value
                        val new = (old + by / u).coerceIn(14f, 358f)
                        if (floor((old + 4.9f) / 39.4f) != floor((new + 4.9f) / 39.4f)) haptics.tick()
                        scope.launch { finger.snapTo(new) }
                    }
                },
        )
    }
}

/** The number for a place on the line: 48 at the peak. */
private fun shownValue(x: Float): Int = ((330f - lineY(x + FinalAt)) / (330f - 206f) * 48f).roundToInt()

@Composable
private fun BoxScope.Syncing(time: () -> Float) {
    val text = "Syncing revenue"
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val style = androidx.compose.ui.text.TextStyle(fontFamily = CardFont, fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp))
    val line = remember(density) { measurer.measure(text, style) }
    val out = { part(time(), 2.05f, 2.4f) }
    Box(Modifier.fillMaxSize().graphicsLayer { appear(1f - out(), 6f, -4f) }) {
        text.forEachIndexed { i, ch ->
            if (ch != ' ') {
                val x = 186f + (line.getHorizontalPosition(i, true) - line.size.width / 2f) / density.density
                Label(ch.toString(), x, 231f, 22f, Color.White, Modifier.graphicsLayer { appear(part(time(), 0.12f + i * 0.052f, 0.34f + i * 0.052f, SoftOut), 5f, 9f) })
            }
        }
    }
}

private fun scramble(text: String, t: Float, from: Float, seed: Int, letters: String): String {
    val shown = ((t - from) * 26f).toInt().coerceIn(0, text.length)
    val fixed = ((t - from - 0.42f) * 24f).toInt().coerceIn(0, text.length)
    val random = Random(seed * 31 + text.length)
    return buildString {
        for (i in 0 until shown) append(if (i < fixed || text[i] == ' ') text[i] else letters[random.nextInt(letters.length)])
    }
}

// ====================================================================================
// 3. Walk
// ====================================================================================

private val steps = listOf(25.5f, 41.5f, 32f, 60f, 80f, 49.5f, 25.5f, 69.5f, 88.5f)
private const val BarCount = 13
private const val WalkLength = 2.95f

@Composable
internal fun WalkCard(width: Dp, visible: Boolean) {
    val haptics = rememberCardHaptics()
    val clock = rememberCardClock(visible)
    val run = remember { Animatable(0f) }
    val gone = remember { Animatable(0f) }
    var round by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    val picked = remember { mutableIntStateOf(steps.lastIndex) }
    if (visible && !started) started = true

    LaunchedEffect(started, round) {
        if (!started) return@LaunchedEffect
        if (round > 0) gone.animateTo(1f, tween(480, easing = LinearEasing))
        run.snapTo(0f); gone.snapTo(0f); picked.intValue = steps.lastIndex
        run.animateTo(WalkLength, tween((WalkLength * 1000).toInt(), easing = LinearEasing))
        haptics.done()
    }

    GlassCard(GreenLook, width, glow = { 0.88f + 0.12f * sin(clock.floatValue * 1.6f) }) {
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val u = density
                // soft hills that wander along the bottom
                fun hill(w: Float, h: Float, color: Color, sigma: Float) = softShape(-w / 2 - 20f, -h - 20f, w + 40f, h + 130f, sigma, 0.6f, color) { c, p, k ->
                    val path = Path()
                    path.moveTo(-w / 2 * k, 120f * k)
                    for (i in 0..40) {
                        val x = -w / 2 + w * i / 40f
                        val d = x / (w * 0.21f)
                        path.lineTo(x * k, -h * exp(-d * d) * k)
                    }
                    path.lineTo(w / 2 * k, 120f * k); path.close()
                    c.drawPath(path.asAndroidPath(), p)
                }
                val dark = hill(420f, 62f, Color(0xFF1F7A45).copy(alpha = 0.72f), 9f)
                val mid = hill(360f, 46f, Color(0xFF38B36C).copy(alpha = 0.62f), 7f)
                val pale = hill(560f, 30f, Color(0xFF9BF5BC).copy(alpha = 0.92f), 10f)
                val glow = softShape(-20f, -110f, 40f, 130f, 5.5f, 1f, Color(0xFF2BE078).copy(alpha = 0.62f)) { c, p, k ->
                    c.drawRoundRect(-7.5f * k, -88.5f * k, 7.5f * k, 0f, 7.5f * k, 7.5f * k, p)
                }
                onDrawBehind {
                    val s = clock.floatValue
                    soft(dark, 40f + 70f * sin(s * 0.55f), 394f + 5f * sin(s * 0.8f))
                    soft(dark, 330f + 60f * sin(s * 0.42f + 1.3f), 398f + 6f * sin(s * 0.7f + 2f))
                    soft(mid, 270f - 120f * sin(s * 0.38f + 0.6f), 412f + 5f * sin(s * 0.9f))
                    soft(pale, 186f + 46f * sin(s * 0.5f + 0.4f), 440f + 4f * sin(s * 0.75f))
                    soft(pale, 170f + 60f * sin(s * 0.33f + 2.2f), 452f)

                    val t = run.value; val g = gone.value
                    val grey = part(t, 0f, 0.2f) * (1f - part(t, 1.55f, 1.8f))
                    if (grey > 0f) {
                        placeholder(34f, 35f, 42.5f, 42.5f, 21f, s, grey)
                        placeholder(90f, 43f, 64f, 14.5f, 7f, s, grey)
                        placeholder(90f, 64f, 80f, 9.5f, 4.7f, s, grey)
                        placeholder(289f, 51.5f, 49f, 12f, 6f, s, grey)
                        placeholder(34f, 135.5f, 133f, 35f, 11f, s, grey)
                        placeholder(181f, 161f, 86f, 9f, 4.5f, s, grey)
                        for (i in 0 until BarCount) placeholder(34f + 24f * i, 297.5f, 15f, 19f, 7.5f, s - i * 0.03f, grey)
                        for (x in listOf(34f, 158f, 276f)) {
                            placeholder(x, 374f, 15f, 15f, 7.5f, s, grey)
                            placeholder(x + 21f, 375f, 34f, 14f, 7f, s, grey)
                            placeholder(x + 21f, 395f, 20f, 8f, 4f, s, grey)
                        }
                    }

                    // the bars grow one after another, a little too far, then settle
                    val out = 1f - part(g, 0f, 0.8f)
                    val stay = part(t, 1.7f, 1.95f) * out
                    if (stay > 0f) for (i in 0 until BarCount) {
                        val x = 34f + 24f * i
                        if (i >= steps.size) {
                            val a = part(t, 2.35f + 0.05f * (i - steps.size), 2.6f + 0.05f * (i - steps.size)) * out
                            drawRoundRect(Color.White.copy(alpha = 0.10f * a), at(x, 297.5f), Size(15f * u, 19f * u), CornerRadius(7.5f * u))
                            continue
                        }
                        val p = part(t, 1.82f + 0.055f * i, 2.40f + 0.055f * i)
                        if (p <= 0f) continue
                        val grow = 1f + 1.9f * (p - 1f) * (p - 1f) * (p - 1f) + 0.9f * (p - 1f) * (p - 1f)
                        val h = max(15f, steps[i] * grow * mix(0.55f, 1f, out))
                        if (i == picked.intValue) {
                            val a = part(t, 2.5f, 2.9f) * out * (0.85f + 0.15f * sin(s * 3f))
                            val k = h / 88.5f
                            soft(SoftShape(glow.image, -20f, -110f * k, 40f, 130f * k), x + 7.5f, 316.5f, a)
                        }
                        drawRoundRect(
                            Brush.verticalGradient(
                                0f to Color(0xFFC6FBD3), 0.16f to Color(0xFF8DF2AD), 0.5f to Color(0xFF35DA79), 1f to Color(0xFF15803F),
                                startY = (316.5f - h) * u, endY = 316.5f * u,
                            ),
                            at(x, 316.5f - h), Size(15f * u, h * u), CornerRadius(7.5f * u), alpha = out,
                        )
                    }
                }
            },
        )

        val on by remember { derivedStateOf { run.value > 1.6f } }
        if (on) {
            val leave = { 1f - part(gone.value, 0f, 0.7f) }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(run.value, 1.65f, 1.95f, SoftOut) * leave(), 6f, 5f) }) {
                Spacer(
                    Modifier.offset(34.dp, 34.5.dp).size(45.dp).drawBehind {
                        val u = density
                        drawCircle(Brush.verticalGradient(listOf(Color(0xFF55545A), Color(0xFF26252A))))
                        drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))), style = Stroke(1.2f * u), radius = 22f * u)
                        walker(center, 1f)
                    },
                )
                Label("Walk", 90.5f, 48f, 21f, Color.White, weight = 600)
                Label("Day 12 streak", 90f, 70.5f, 12.8f, Dim)
                Label("7:42 AM", 337.5f, 57.5f, 16f, Soft, align = 1f)
                val number by remember { derivedStateOf { shownSteps(run.value, picked.intValue) } }
                Label(number, 34.5f, 153.5f, 53f, Color.White, weight = 500, spacing = -0.02f)
                Label("/ 10,000 steps", 181.5f + (if (number.length < 5) -26f else 0f), 166f, 16.5f, Dim)
            }
            val low = { part(run.value, 2.15f, 2.6f, SoftOut) * leave() }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(low(), 6f, 7f) }) {
                Spacer(
                    Modifier.fillMaxSize().drawBehind {
                        val u = density
                        val green = Color(0xFF35DE7C)
                        val s = Stroke(2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        val route = Path().apply {
                            moveTo(37f * u, 387.5f * u); cubicTo(46f * u, 388f * u, 41f * u, 377f * u, 46.5f * u, 376.5f * u)
                        }
                        drawPath(route, green, style = s)
                        drawCircle(green, 2.6f * u, at(36.5f, 387.5f)); drawCircle(green, 2.6f * u, at(47f, 376.5f))
                        drawCircle(green, 6.6f * u, at(166.5f, 382f), style = s)
                        drawLine(green, at(166.5f, 382f), at(166.5f, 378.3f), 1.7f * u, StrokeCap.Round)
                        drawLine(green, at(166.5f, 382f), at(169f, 383.4f), 1.7f * u, StrokeCap.Round)
                        val flame = Path().apply {
                            moveTo(285f * u, 373.5f * u)
                            cubicTo(286f * u, 378f * u, 290.5f * u, 379f * u, 290.5f * u, 384f * u)
                            cubicTo(290.5f * u, 391f * u, 278f * u, 391f * u, 278f * u, 384f * u)
                            cubicTo(278f * u, 381.5f * u, 279.3f * u, 380f * u, 280.5f * u, 379f * u)
                            cubicTo(281f * u, 381f * u, 282f * u, 381.5f * u, 282.8f * u, 381.3f * u)
                            cubicTo(283f * u, 378.5f * u, 283f * u, 376f * u, 285f * u, 373.5f * u); close()
                        }
                        drawPath(flame, green)
                    },
                )
                val unit = Color(0xFFBDEBCB).copy(alpha = 0.62f)
                Label("6.2", 55f, 382.5f, 24f, Color.White, weight = 500); Label("km", 55.5f, 403.5f, 14f, unit)
                Label("74", 180f, 382.5f, 24f, Color.White, weight = 500); Label("min", 180f, 403.5f, 14f, unit)
                Label("412", 337.5f, 382.5f, 24f, Color.White, weight = 500, align = 1f); Label("kcal", 297.5f, 403.5f, 14f, unit)
            }
        }

        // tap: play again. Drag over the bars: read them.
        Spacer(
            Modifier.fillMaxSize()
                .press("Play again") { if (run.value >= WalkLength && gone.value == 0f) { haptics.tap(); round++ } }
                .pointerInput(Unit) {
                    val u = density
                    fun pick(x: Float) {
                        val i = ((x / u - 30f) / 24f).toInt().coerceIn(0, steps.lastIndex)
                        if (run.value >= WalkLength && i != picked.intValue) { picked.intValue = i; haptics.tick() }
                    }
                    detectHorizontalDragGestures(
                        onDragStart = { haptics.tap(); pick(it.x) },
                        onDragEnd = { picked.intValue = steps.lastIndex }, onDragCancel = { picked.intValue = steps.lastIndex },
                    ) { change, _ -> change.consume(); pick(change.position.x) }
                },
        )
    }
}

/** Counts up on arrival; while dragging, the steps up to the chosen bar. */
private fun shownSteps(t: Float, picked: Int): String {
    val value = if (picked == steps.lastIndex) {
        (8240 * part(t, 1.6f, 2.2f, SoftOut)).roundToInt()
    } else {
        (8240 * steps.take(picked + 1).sum() / steps.sum()).roundToInt()
    }
    return if (value < 1000) "$value" else "${value / 1000},${(value % 1000).toString().padStart(3, '0')}"
}

private fun DrawScope.walker(c: Offset, s: Float) {
    val u = density * s
    fun o(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
    fun limb(p: List<Offset>) = drawPath(
        Path().apply { moveTo(p[0].x, p[0].y); p.drop(1).forEach { lineTo(it.x, it.y) } }, Color.White,
        style = Stroke(2.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawCircle(Color.White, 2.5f * u, o(1f, -9.2f))
    drawLine(Color.White, o(0.2f, -3.6f), o(-0.8f, 2f), 4.2f * u, StrokeCap.Round)
    limb(listOf(o(0f, -4.4f), o(-4f, -2f), o(-4.6f, 1.2f)))
    limb(listOf(o(0.8f, -4f), o(2.8f, -0.8f), o(5.6f, 0.2f)))
    limb(listOf(o(-0.6f, 2f), o(2.2f, 5f), o(3.2f, 10f)))
    limb(listOf(o(-1f, 2.4f), o(-2.2f, 6.6f), o(-5.2f, 10f)))
}

// ====================================================================================
// 4. Speed dial
// ====================================================================================

private val drive = listOf(
    0f to 0f, 1.2f to 0f, 2.1f to 63f, 2.8f to 104f, 3.5f to 115f, 4.2f to 145f, 4.9f to 156f, 5.6f to 165f, 6.3f to 178f, 7.0f to 185f,
    7.7f to 199f, 8.5f to 216f, 9.1f to 220f, 9.7f to 220f, 10.5f to 120f, 11.2f to 8f, 11.5f to 0f, 11.9f to 0f,
)
private const val DriveEnd = 11.9f

private fun speedAt(t: Float): Float {
    val i = drive.indexOfFirst { it.first > t }
    if (i <= 0) return if (i == 0) 0f else 0f
    val a = drive[i - 1]; val b = drive[i]
    val p = (t - a.first) / (b.first - a.first)
    val s = p * p * (3f - 2f * p)
    return mix(a.second, b.second, mix(p, s, 0.45f))
}

@Composable
internal fun DialCard(width: Dp, visible: Boolean) {
    val haptics = rememberCardHaptics()
    val clock = rememberCardClock(visible)
    val scope = rememberCoroutineScope()
    var driving by remember { mutableStateOf(false) }
    val mode = remember { Animatable(0f) }          // 0 = ready, 1 = dial
    val speed = remember { mutableFloatStateOf(0f) }
    val travelled = remember { mutableFloatStateOf(0f) }
    val job = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }

    fun stop() {
        job[0]?.cancel()
        job[0] = scope.launch {
            val from = speed.floatValue
            Animatable(from).animateTo(0f, tween((300 + from * 5).toInt(), easing = Glide)) { speed.floatValue = value }
            mode.animateTo(0f, tween(900, easing = LinearEasing))
            travelled.floatValue = 0f
            driving = false
            haptics.done()
        }
    }

    fun start() {
        driving = true
        job[0]?.cancel()
        job[0] = scope.launch {
            launch { mode.animateTo(1f, tween(1100, easing = LinearEasing)) }
            var notch = 0
            val run = Animatable(0f)
            run.animateTo(9.7f, tween(9700, easing = LinearEasing)) {
                speed.floatValue = speedAt(value)
                travelled.floatValue = value / DriveEnd
                val now = (speed.floatValue / 20f).toInt()
                if (now != notch) { notch = now; haptics.tick() }
            }
            stop()
        }
    }
    LaunchedEffect(visible) { if (!visible && driving) stop() }

    GlassCard(DialLook, width) {
        // the ring
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val u = density
                onDrawBehind {
                    val m = part(mode.value, 0.16f, 0.62f, Glide)
                    val c = at(186f, mix(213f, 205f, m))
                    val r = mix(113.5f, 99f, m) * u
                    val beam = 1f - part(mode.value, 0f, 0.3f)
                    if (beam > 0f) {
                        for (side in listOf(-1f, 1f)) {
                            for (n in 0 until 6) {
                                val w = (3f + n * 4.6f) * u
                                val p = Path().apply {
                                    moveTo(c.x + side * r, c.y - 0.8f * u); lineTo(c.x + side * r, c.y + 0.8f * u)
                                    lineTo(c.x + side * 188f * u, c.y + w); lineTo(c.x + side * 188f * u, c.y - w); close()
                                }
                                drawPath(
                                    p,
                                    Brush.horizontalGradient(
                                        0f to Teal.copy(alpha = 0.50f * beam), 0.35f to Teal.copy(alpha = 0.13f * beam), 1f to Teal.copy(alpha = 0.035f * beam),
                                        startX = c.x + side * r, endX = c.x + side * mix(r / u, 188f, beam) * u,
                                    ),
                                )
                            }
                        }
                    }
                    for (n in 1..5) drawCircle(Teal.copy(alpha = 0.012f), r + n * 3.2f * u, c, style = Stroke((7f + n * 3f) * u))
                    drawCircle(Color(0xFF101116), r, c)
                    val pale = lerp(Color(0xFF1C6E60), Color(0xFF27B89B), m)
                    drawCircle(Brush.sweepGradient(listOf(Teal, lerp(Teal, pale, 0.6f), pale, lerp(Teal, pale, 0.6f), Teal, lerp(Teal, pale, 0.6f), pale, lerp(Teal, pale, 0.6f), Teal), c), r, c, style = Stroke(6.6f * u))
                    if (m > 0f) drawCircle(Color(0xFF4FF5D3).copy(alpha = m), r - 3.2f * u, c, style = Stroke(1.6f * u))
                }
            },
        )
        // the light that follows the speed, cut to its angle with soft ends
        Spacer(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
                val u = density
                val band = softShape(46f, 65f, 280f, 280f, 2.6f, min(u, 2f), Color(0xFFA0F5E1).copy(alpha = 0.86f)) { c, p, k ->
                    p.style = Paint.Style.STROKE; p.strokeWidth = 17f * k
                    c.drawCircle(186f * k, 205f * k, 114.5f * k, p)
                }
                onDrawBehind {
                    val f = speed.floatValue * 270f / 220f / 360f
                    if (f <= 0.002f) return@onDrawBehind
                    val c = at(186f, 205f)
                    soft(band)
                    drawCircle(Brush.radialGradient(0f to Teal.copy(alpha = 0f), 0.35f to Teal.copy(alpha = 0.03f), 1f to Teal.copy(alpha = 0.40f), center = c, radius = 95f * u), 95f * u, c)
                    val e = min(0.012f, f * 0.5f)
                    rotate(90f, c) {
                        drawRect(
                            Brush.sweepGradient(0f to Color.Transparent, e to Color.White, f - e to Color.White, f to Color.Transparent, 1f to Color.Transparent, center = c),
                            Offset(-200f * u, -200f * u), Size(900f * u, 900f * u), blendMode = BlendMode.DstIn,
                        )
                    }
                }
            },
        )
        // scale
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val u = density
                val c = at(186f, 205f)
                for (i in 0..36) {
                    val big = i % 6 == 0
                    val p = part(mode.value, 0.40f + i * 0.009f, 0.52f + i * 0.009f)
                    if (p <= 0f) continue
                    val a = (135f + 7.5f * i) * PI.toFloat() / 180f
                    val d = Offset(cos(a), sin(a))
                    drawLine(
                        if (big) Color.White.copy(alpha = 0.9f * p) else Color(0xFF3FC9AE).copy(alpha = 0.62f * p),
                        c + d * ((if (big) 111f else 113f) * u), c + d * ((if (big) 125f else 120.5f) * u), (if (big) 1.8f else 1.1f) * u, StrokeCap.Round,
                    )
                }
            },
        )

        val ready by remember { derivedStateOf { mode.value < 0.35f } }
        if (ready) Box(Modifier.fillMaxSize().graphicsLayer { appear(1f - part(mode.value, 0f, 0.26f), 6f) }) {
            Label("08:27", 186f, 49f, 12.5f, Soft, align = 0.5f, font = DialSmallFont)
            Label("Ready", 186f, 197f, 38f, Color.White, align = 0.5f, font = DialFont, glow = 0.55f)
            Label("284 km range", 186f, 238f, 11.5f, Color(0xFF8FC9BC), align = 0.5f, font = DialSmallFont, spacing = 0.03f)
            Label("Good morning", 186f, 379.5f, 17.5f, Color.White, align = 0.5f, font = DialFont)
            Label("21°C  ·  CLEAR SKY", 186f, 406.5f, 10f, Dim, align = 0.5f, font = DialSmallFont, spacing = 0.06f)
        }
        val moving by remember { derivedStateOf { mode.value > 0.38f } }
        if (moving) {
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(mode.value, 0.42f, 0.66f), 6f) }) {
                val shown by remember { derivedStateOf { speed.floatValue.roundToInt() } }
                Label("08:27", 34f, 49f, 12.5f, Soft, font = DialSmallFont)
                Label("SPORT", 337.5f, 49f, 12.5f, Soft, align = 1f, font = DialSmallFont)
                Label("D${1 + shown / 34}", 186f, 161.5f, 11f, Soft, align = 0.5f, font = DialSmallFont)
                Label("$shown", 186f, 202f, 54f, Color.White, align = 0.5f, font = DialFont, spacing = 0.03f, glow = 0.5f)
                Label("km/h", 186f, 249.5f, 10.5f, Soft, align = 0.5f, font = DialSmallFont)
            }
            val charge by remember { derivedStateOf { 78 - (travelled.floatValue * 2.4f).toInt() } }
            val range by remember { derivedStateOf { 284 + (travelled.floatValue * 12f).toInt() } }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(mode.value, 0.42f, 0.66f), 6f, 5f) }) {
                Meter(34f, 130.5f, { charge / 100f })
                Spacer(
                    Modifier.offset(36.5.dp, 371.dp).size(10.dp, 16.dp).drawBehind {
                        val u = density
                        drawRoundRect(Teal, at(0.8f, 2.4f), Size(8.4f * u, 12.6f * u), CornerRadius(2.4f * u), style = Stroke(1.3f * u))
                        drawRoundRect(Teal, at(3.2f, 0f), Size(3.6f * u, 1.6f * u), CornerRadius(0.8f * u))
                        drawRoundRect(Teal, at(2.8f, 6.4f), Size(4.4f * u, 6.8f * u), CornerRadius(1f * u))
                    },
                )
                Label("$charge", 53f, 379f, 17f, Color.White, font = DialFont)
                Label("%", 84f, 379.5f, 13f, Dim, font = DialFont)
            }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(mode.value, 0.52f, 0.76f), 6f, 5f) }) {
                Meter(204f, 130.5f, { 0.64f + (range - 284) * 0.018f })
                Spacer(
                    Modifier.offset(206.dp, 373.dp).size(12.dp).drawBehind {
                        val u = density
                        drawPath(Path().apply { moveTo(11.5f * u, 0.5f * u); lineTo(6.6f * u, 11.5f * u); lineTo(5f * u, 7f * u); lineTo(0.5f * u, 5.4f * u); close() }, Teal)
                    },
                )
                Label("$range", 223f, 379f, 17f, Color.White, font = DialFont)
                Label("km", 268.5f, 379.5f, 14f, Dim, font = DialFont)
            }
        }
        Spacer(Modifier.fillMaxSize().press(if (driving) "Stop" else "Start") {
            haptics.tap()
            if (!driving) start() else if (mode.value >= 1f && job[0]?.isActive == true && speed.floatValue > 2f) stop()
        })
    }
}

@Composable
private fun Meter(x: Float, w: Float, value: () -> Float) {
    val v by animateFloatAsState(value().coerceIn(0f, 1f), tween(500), label = "meter")
    Spacer(
        Modifier.offset(x.dp, 401.dp).size(w.dp, 11.dp).drawBehind {
            val u = density
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF1D5F54), Color(0xFF12302C))), at(0f, 1f), Size(size.width, 1.5f * u))
            val end = size.width * v
            drawRect(Brush.horizontalGradient(0f to Teal.copy(alpha = 0f), 0.45f to Teal.copy(alpha = 0.42f), 1f to Teal, endX = end), at(0f, 1f), Size(end, 9.5f * u))
            drawRect(Brush.horizontalGradient(0f to Teal.copy(alpha = 0.55f), 1f to Teal, endX = end), at(0f, 1f), Size(end, 1.8f * u))
        },
    )
}

// ====================================================================================
// 5. Card balance
// ====================================================================================

private class Payment(val name: String, val time: String, val amount: String, val color: Color)

private class BankCard(
    val number: String, val kind: String, val available: String, val until: String,
    val base: Color, val shade: Color, val light: Color, val ink: Color, val payments: List<Payment>,
)

private val Amber = Color(0xFFFFC765)
private val Coral = Color(0xFFF58A66)
private val Aqua = Color(0xFF63DCC2)
private val Sea = Color(0xFF25B89A)

private val bankCards = listOf(
    BankCard(
        "5432", "Debit", "$3,172.72", "04/28", Color(0xFF14CEBD), Color(0xFF075A53), Color(0xFF3BE6D3), Color.White,
        listOf(
            Payment("Rent", "Today · 8:00", "−$950.00", Coral), Payment("Transfer", "Yesterday · 12:40", "+$300.00", Aqua),
            Payment("Pharmacy", "Nov 26 · 17:21", "−$18.90", Sea), Payment("Phone plan", "Nov 24 · 09:00", "−$25.00", Amber),
            Payment("Cinema", "Nov 23 · 20:15", "−$22.50", Coral), Payment("Market", "Nov 21 · 11:05", "−$41.32", Aqua),
            Payment("Gym", "Nov 20 · 07:30", "−$35.00", Sea),
        ),
    ),
    BankCard(
        "8774", "Credit", "$5,240.18", "09/29", Color(0xFFF7DDBC), Color(0xFF7A5220), Color(0xFFFCE9D0), Color(0xFF1C1712),
        listOf(
            Payment("Coffee & croissant", "Today · 9:14", "−$6.40", Amber), Payment("Airport taxi", "Yesterday · 18:02", "−$38.20", Coral),
            Payment("Salary", "Nov 25", "+$2,400.00", Aqua), Payment("Groceries", "Nov 24 · 19:30", "−$84.15", Sea),
            Payment("Flight booking", "Nov 22 · 08:10", "−$412.00", Amber), Payment("Refund", "Nov 21", "+$24.90", Coral),
            Payment("Bookstore", "Nov 20 · 16:45", "−$19.80", Aqua),
        ),
    ),
)

private const val Shrink = 117f            // how much the big card folds while the list scrolls
private const val RowPitch = 42.5f

@Composable
internal fun BalanceCard(width: Dp, visible: Boolean) {
    val haptics = rememberCardHaptics()
    val clock = rememberCardClock(visible)
    val run = remember { Animatable(0f) }
    var started by remember { mutableStateOf(false) }
    val chosen = remember { mutableIntStateOf(1) }
    var opened by remember { mutableStateOf(false) }
    val open = remember { Animatable(0f) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    if (visible && !started) started = true

    LaunchedEffect(started) {
        if (!started) return@LaunchedEffect
        launch { delay(1800); haptics.tick(); delay(210); haptics.tap() }      // the two cards landing
        run.animateTo(2.6f, tween(2600, easing = LinearEasing))
    }
    fun show(index: Int) {
        if (opened || run.value < 2.4f || open.isRunning) return
        haptics.tap()
        chosen.intValue = index; opened = true
        scope.launch { scroll.scrollTo(0); open.animateTo(1f, tween(860, easing = LinearEasing)); haptics.done() }
    }
    fun close() {
        if (!opened || open.isRunning) return
        haptics.tap()
        scope.launch {
            if (scroll.value > 0) scroll.animateScrollTo(0, tween(260))
            open.animateTo(0f, tween(860, easing = LinearEasing)); opened = false; haptics.tick()
        }
    }
    androidx.activity.compose.BackHandler(enabled = opened && visible) { close() }

    GlassCard(BalanceLook, width) {
        val u = androidx.compose.ui.platform.LocalDensity.current.density
        // a tick for every row that passes, and never stop half folded
        LaunchedEffect(scroll) {
            var row = 0
            snapshotFlow { scroll.value }.collect { v ->
                val now = (v / u / RowPitch).toInt()
                if (now != row) { row = now; if (opened && !open.isRunning) haptics.tick() }
            }
        }
        LaunchedEffect(scroll) {
            snapshotFlow { scroll.isScrollInProgress }.collect { busy ->
                val s = scroll.value / u
                if (!busy && opened && !open.isRunning && s > 0f && s < Shrink) {
                    scroll.animateScrollTo(((if (s > Shrink * 0.4f) Shrink else 0f) * u).roundToInt(), tween(260))
                }
            }
        }

        // overview
        Box(Modifier.fillMaxSize().graphicsLayer { appear(1f - part(open.value, 0f, 0.24f), 5f, -10f) }) {
            Label("Card Balance", 186f, 47f, 18.5f, Color.White, align = 0.5f)
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val t = run.value; val s = clock.floatValue
                    val big = part(t, 0.1f, 0.3f) * (1f - part(t, 0.42f, 0.55f))
                    if (big > 0f) placeholder(37f, 105f, 200f, 42f, 12f, s, big)
                    val rest = part(t, 0.1f, 0.3f)
                    val lines = rest * (1f - part(t, 1.05f, 1.25f))
                    if (rest > 0f) placeholder(34f, 194.5f, 304f, 6.5f, 3.2f, 0.9f, rest * (1f - part(t, 0.5f, 1.2f)), 0.05f)
                    if (lines > 0f) {
                        placeholder(34f, 214.5f, 113f, 13f, 6f, s, lines); placeholder(285f, 214.5f, 53f, 13f, 6f, s, lines)
                    }
                    // spending, one colour after the other
                    var x = 34f
                    listOf(86.5f to Amber, 63.5f to Coral, 52f to Aqua, 52f to Sea, 34.5f to Color(0xFF17806F)).forEachIndexed { i, (w, color) ->
                        val p = part(t, 0.5f + 0.11f * i, 0.85f + 0.11f * i, SoftOut)
                        if (p > 0f) drawRoundRect(color, at(x, 194.7f), Size(max(6.5f, w * p) * u, 6.5f * u), CornerRadius(3.25f * u))
                        x += w + 3.9f
                    }
                },
            )
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(run.value, 0.42f, 0.62f), 5f) }) {
                val cents by remember { derivedStateOf { (841290 * part(run.value, 0.42f, 1.8f, androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.5f, 0.2f, 1f))).roundToInt() } }
                val whole = "$" + if (cents >= 100000) "${cents / 100000},${(cents / 100 % 1000).toString().padStart(3, '0')}" else "${cents / 100}"
                Amount(whole, "." + (cents % 100).toString().padStart(2, '0'))
            }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(run.value, 1.12f, 1.35f), 4f) }) {
                Label("Spent this week", 34f, 224.5f, 14.8f, Dim)
                Label("$612.30", 337.5f, 224.5f, 14.8f, Color.White, align = 1f)
            }
        }

        // grey stand-ins for the two cards
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val t = run.value
                val a = part(t, 0.1f, 0.3f) * (1f - part(t, 1.9f, 2.15f))
                if (a <= 0f) return@drawBehind
                val s = (clock.floatValue % 1.1f) / 0.6f
                val x = (-60f + 480f * s) * u
                for ((top, tone) in listOf(276f to 0.085f, 342.5f to 0.075f)) {
                    val p = squircle(16f * u, top * u, 340.5f * u, (435.5f - top) * u, 16f * u, 76f * u)
                    drawPath(p, if (top < 300f) Color(0xFF212025).copy(alpha = a) else Color(0xFF2B2A2F).copy(alpha = a))
                    if (s < 1f) drawPath(
                        p, Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.13f * a), Color.Transparent), Offset(x, 300f * u), Offset(x + 90f * u, 325f * u)),
                    )
                }
            },
        )

        // the two bank cards; the chosen one grows into the detail view
        bankCards.forEachIndexed { i, card ->
            val marble = rememberMarble(card, visible, 13f * i)
            val rect = {
                val p = part(open.value, 0.10f, 0.78f, Glide)
                val fold = min(scroll.value / u, Shrink)
                val land = part(run.value, 1.55f + 0.2f * i, 2.05f + 0.2f * i).let { q -> 1f + 2.2f * (q - 1f) * (q - 1f) * (q - 1f) + 1.2f * (q - 1f) * (q - 1f) }
                val top = if (i == 0) 276f else 342.5f
                val y = mix(460f, top, land)
                if (i == chosen.intValue) Rect(mix(16f, 34f, p), mix(y, 92f, p), mix(356.5f, 338f, p), mix(435.5f, 265f - fold, p))
                else Rect(16f, y + 26f * part(open.value, 0f, 0.3f), 356.5f, 435.5f)
            }
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = if (i == chosen.intValue) 1f else 1f - part(open.value, 0.06f, 0.30f) }
                    .drawBehind {
                        if (run.value < 1.55f + 0.2f * i) return@drawBehind
                        val r = rect()
                        val p = if (i == chosen.intValue) part(open.value, 0.10f, 0.5f) else 0f
                        val h = max(r.height, 1f)
                        val outline = squircle(r.left * u, r.top * u, r.width * u, h * u, min(16f, h / 2) * u, min(mix(76f, 16f, p), h * 0.8f) * u)
                        // a soft shadow on whatever is behind
                        if (i == 1) for (n in 1..5) drawPath(outline, Color.Black.copy(alpha = 0.055f * (1f - part(open.value, 0f, 0.2f))), style = Stroke(n * 4f * u))
                        drawContext.canvas.save()
                        drawContext.canvas.clipPath(outline)
                        marble.draw(this, 16f, r.top, 340.5f, 176f)
                        drawContext.canvas.restore()
                        drawPath(outline, Color.White.copy(alpha = 0.22f), style = Stroke(1.2f * u))
                    },
            )
            val shownCard by remember { derivedStateOf { run.value > 1.55f + 0.2f * i } }
            if (shownCard) {
                val fade = { if (i == chosen.intValue) 1f else 1f - part(open.value, 0.06f, 0.30f) }
                fun place() = Modifier.graphicsLayer {
                    val r = rect(); val p = if (i == chosen.intValue) part(open.value, 0.10f, 0.78f, Glide) else 0f
                    translationY = (r.top + mix(35.5f, 29f, p)) * u; alpha = fade()
                }
                Box(Modifier.fillMaxSize().then(place())) {
                    Box(Modifier.graphicsLayer { translationX = rect().left * u }) {
                        Dots(card, { mix(27f, 16.5f, if (i == chosen.intValue) part(open.value, 0.1f, 0.78f) else 0f) })
                    }
                    Box(Modifier.graphicsLayer { translationX = (rect().right - mix(27f, 16.5f, if (i == chosen.intValue) part(open.value, 0.1f, 0.78f) else 0f)) * u }) {
                        Label(card.kind, 0f, 0f, 15f, if (i == 0) card.ink else card.ink.copy(alpha = 0.68f), align = 1f, weight = 500)
                    }
                }
                if (i == chosen.intValue && opened) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        val fold = min(scroll.value / u, Shrink)
                        appear(part(open.value, 0.55f, 0.80f) * (1f - part(fold, 0f, 55f)), 3f)
                        translationY = (rect().bottom - 265f) * u
                    }) {
                        Label("Available", 50.5f, 200f, 13.5f, card.ink.copy(alpha = 0.62f))
                        Label(card.available, 51f, 230f, 27f, card.ink, weight = 600, spacing = -0.02f)
                        Label(card.until, 321.5f, 234.5f, 14.5f, card.ink.copy(alpha = 0.68f), align = 1f, weight = 500)
                    }
                }
            }
        }

        if (!opened) {
            Spacer(Modifier.offset(16.dp, 276.dp).size(340.dp, 66.dp).press("Open debit card") { show(0) })
            Spacer(Modifier.offset(16.dp, 342.dp).size(340.dp, 94.dp).press("Open credit card") { show(1) })
        } else {
            val card = bankCards[chosen.intValue]
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(open.value, 0.70f, 0.95f), 4f, 10f) }) {
                val fold = { min(scroll.value / u, Shrink) }
                Label("Recent", 34f, 0f, 14.8f, Soft, Modifier.graphicsLayer { translationY = (296.5f - fold()) * u })
                Box(
                    Modifier.fillMaxSize().graphicsLayer { clip = true; shape = BelowShape((310f - min(scroll.value / u, Shrink)) * u) },
                ) {
                    card.payments.forEachIndexed { n, pay -> PaymentRow(pay) { 329.5f + RowPitch * n - scroll.value / u } }
                }
            }
            // an empty layer that only collects the scrolling
            Box(Modifier.offset(0.dp, 80.dp).size(372.dp, 372.dp).verticalScroll(scroll)) {
                Spacer(Modifier.fillMaxWidth().height((372f + Shrink + RowPitch * (card.payments.size - 6) + 60f).dp))
            }
            Box(Modifier.fillMaxSize().graphicsLayer { appear(part(open.value, 0.42f, 0.66f), 5f, 6f) }) {
                Label(card.kind, 186f, 53.5f, 18f, Color.White, align = 0.5f)
                RoundButton(52.5f, 53f, "Back", ::close) {
                    drawPath(
                        Path().apply { moveTo(center.x + 3f * u, center.y - 6.5f * u); lineTo(center.x - 3.5f * u, center.y); lineTo(center.x + 3f * u, center.y + 6.5f * u) },
                        Color.White, style = Stroke(1.9f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                RoundButton(319f, 53f, "More", { haptics.tap() }) { for (d in -1..1) drawCircle(Color.White, 1.9f * u, center + at(6.5f * d, 0f)) }
            }
        }
    }
}

private class BelowShape(val top: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density) =
        androidx.compose.ui.graphics.Outline.Rectangle(Rect(0f, top, size.width, size.height))
}

@Composable
private fun Amount(whole: String, cents: String) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(4)
    val u = androidx.compose.ui.platform.LocalDensity.current.density
    val style = androidx.compose.ui.text.TextStyle(
        fontFamily = CardFont, fontSize = androidx.compose.ui.unit.TextUnit(63f, androidx.compose.ui.unit.TextUnitType.Sp),
        letterSpacing = androidx.compose.ui.unit.TextUnit(-0.025f, androidx.compose.ui.unit.TextUnitType.Em),
    )
    val w = measurer.measure(whole, style).size.width / u
    Label(whole, 37f, 127f, 63f, Color.White, spacing = -0.025f)
    Label(cents, 37f + w, 127f, 63f, Color(0xFF6C6B73), spacing = -0.025f)
}

@Composable
private fun Dots(card: BankCard, pad: () -> Float) {
    Box(Modifier.graphicsLayer { translationX = pad() * density }) {
        Spacer(Modifier.size(26.dp, 1.dp).drawBehind { for (d in 0..3) drawCircle(card.ink, 2.4f * density, at(2.6f + 7f * d, 1.2f)) })
        Label(card.number, 30.5f, 0f, 19f, card.ink, weight = 500)
    }
}

@Composable
private fun PaymentRow(pay: Payment, y: () -> Float) {
    Box(
        Modifier.size(372.dp, 42.dp).graphicsLayer {
            val at = y()
            translationY = (at - 21f) * density
            // out of focus at the lower edge
            val p = 1f - part(at, 378f, 425f)
            alpha = if (at < 285f - Shrink || at > 470f) 0f else mix(0.42f, 1f, p)
            val r = 7f * density * (1f - p)
            renderEffect = if (android.os.Build.VERSION.SDK_INT >= 31 && r > 0.4f && alpha > 0f) {
                androidx.compose.ui.graphics.BlurEffect(r, r, androidx.compose.ui.graphics.TileMode.Decal)
            } else null
        },
    ) {
        Spacer(Modifier.offset(34.dp, 5.dp).size(32.dp).background(pay.color.copy(alpha = 0.20f), CircleShape))
        Label(if (pay.name.startsWith("Airport")) "T" else pay.name.take(1), 50f, 21f, 13f, pay.color, align = 0.5f, weight = 600)
        Label(pay.name, 77f, 14.5f, 16.5f, Color.White)
        Label(pay.time, 77f, 31f, 12.5f, Dim)
        Label(pay.amount, 337.5f, 21f, 16.5f, if (pay.amount.startsWith("+")) Aqua else Color.White, align = 1f)
    }
}

// ---------- the moving pattern on the bank cards ----------

/** Folded silk: slow layered noise in a tiny picture, scaled up smoothly. Works on every Android version. */
private class Marble(private val card: BankCard) {
    private val w = 128
    private val h = 66
    private val pixels = IntArray(w * h)
    private val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    private val image = bitmap.asImageBitmap()
    private val frame = mutableIntStateOf(0)

    fun update(t: Float) {
        for (y in 0 until h) for (x in 0 until w) {
            val px = x / 40f; val py = y / 40f
            val wx = wave(px * 0.8f + 3f, py * 0.8f, t * 0.10f); val wy = wave(px * 0.8f, py * 0.8f + 7f, t * 0.12f + 4f)
            val n = wave(px + 2.2f * wx, py + 2.2f * wy, t * 0.09f + 9f)
            // folds: one side falls off quickly, the other slowly
            val f = n * 2.4f
            val fold = f - floor(f)
            val edge = if (fold < 0.84f) fold / 0.84f else (1f - fold) / 0.16f
            val where = part(wave(px * 0.9f + 11f, py * 0.9f, t * 0.08f), 0.38f, 0.72f)
            val spot = part(wave(px * 0.7f - 5f, py * 0.7f + 2f, t * 0.13f), 0.55f, 0.88f)
            val dark = (0.40f * edge * edge * edge * where + 0.80f * spot * spot).coerceIn(0f, 0.86f)
            val pale = part(n, 0.34f, 0.10f) * 0.6f
            fun ch(b: Float, s: Float, l: Float) = (mix(mix(b, l, pale), s, dark) * 255f).toInt().coerceIn(0, 255)
            pixels[y * w + x] = (255 shl 24) or
                (ch(card.base.red, card.shade.red, card.light.red) shl 16) or
                (ch(card.base.green, card.shade.green, card.light.green) shl 8) or
                ch(card.base.blue, card.shade.blue, card.light.blue)
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
        frame.intValue++
    }

    fun draw(scope: DrawScope, x: Float, y: Float, width: Float, height: Float) = with(scope) {
        frame.intValue
        drawImage(
            image, dstOffset = IntOffset((x * density).roundToInt(), (y * density).roundToInt()),
            dstSize = IntSize((width * density).roundToInt(), (height * density).roundToInt()), filterQuality = FilterQuality.High,
        )
    }

    private fun wave(x: Float, y: Float, z: Float): Float {
        val ix = floor(x).toInt(); val iy = floor(y).toInt(); val iz = floor(z).toInt()
        var fx = x - ix; var fy = y - iy; var fz = z - iz
        fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy); fz = fz * fz * (3f - 2f * fz)
        fun row(j: Int, k: Int) = mix(dice(ix, iy + j, iz + k), dice(ix + 1, iy + j, iz + k), fx)
        return mix(mix(row(0, 0), row(1, 0), fy), mix(row(0, 1), row(1, 1), fy), fz)
    }

    private fun dice(x: Int, y: Int, z: Int): Float {
        var n = x * 374761393 + y * 668265263 + z * 1274126177
        n = (n xor (n ushr 13)) * 1103515245
        return ((n xor (n ushr 16)) and 0xFFFF) / 65535f
    }
}

@Composable
private fun rememberMarble(card: BankCard, running: Boolean, seed: Float): Marble {
    val marble = remember(card) { Marble(card).also { it.update(seed) } }
    LaunchedEffect(marble, running) {
        if (!running) return@LaunchedEffect
        var t = seed
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            if (now - last < 32_000_000L) continue        // 30 pictures a second are plenty
            t += ((now - last) / 1e9f).coerceAtMost(0.1f) * 1.6f
            last = now
            marble.update(t)
        }
    }
    return marble
}
