package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur as backdropBlur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

// KOMA glass: the same Kyant backdrop recipe Lutea uses (blur + vibrancy + tint + rim).
//
//   val scene = rememberGlassScene()
//   Box {
//       Page(Modifier.glassScene(scene))                 // what is seen through the glass
//       LiquidGlassBar(scene, tabs, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
//   }
//
// Layering rule (same as Lutea): the layerBackdrop owner must be a sibling of the
// drawBackdrop glass, and never inside a scrollable container.

@Stable
class GlassScene internal constructor(internal val backdrop: LayerBackdrop)

@Composable
fun rememberGlassScene(): GlassScene {
    val layer: GraphicsLayer = rememberGraphicsLayer()
    val backdrop = rememberLayerBackdrop(graphicsLayer = layer) { drawContent() }
    return remember(backdrop) { GlassScene(backdrop) }
}

/** Put this on the page which lies behind the glass. */
fun Modifier.glassScene(scene: GlassScene): Modifier = layerBackdrop(scene.backdrop)

private val DarkGlassRim = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.52f),
    0.50f to Color.White.copy(alpha = 0.16f),
    1f to Color.White.copy(alpha = 0.08f),
)
private val LightGlassRim = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.95f),
    0.50f to Color.White.copy(alpha = 0.18f),
    1f to Color.White.copy(alpha = 0.55f),
)

private fun Modifier.glassSurface(scene: GlassScene, shape: Shape, dark: Boolean, frost: Dp): Modifier = this
    .clip(shape)
    .drawBackdrop(
        backdrop = scene.backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            colorControls(brightness = 0.05f, contrast = 1f, saturation = 1.35f)
            backdropBlur(frost.toPx())
        },
        onDrawSurface = {
            if (dark) {
                drawRect(Color.Black.copy(alpha = 0.34f))
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.13f),
                        0.48f to Color.White.copy(alpha = 0.035f),
                        1f to Color.Transparent,
                    ),
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.80f),
                            Color.White.copy(alpha = 0.64f),
                        ),
                    ),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.30f),
                        0.55f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                )
            }
        },
    )

/** Glass for anything: cards, chips, buttons. With [react] it presses in under the finger. [frost] = blur radius. */
fun Modifier.liquidGlass(
    scene: GlassScene,
    radius: Dp = 28.dp,
    dark: Boolean = true,
    react: Boolean = false,
    frost: Dp = 20.dp,
): Modifier = composed {
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val press = remember { Animatable(0f) }
    val go = rememberCoroutineScope()
    val respond = if (!react) Modifier else Modifier
        .graphicsLayer {
            val k = 1f + 0.025f * press.value
            scaleX = k
            scaleY = k
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                go.launch { press.animateTo(1f, spring(0.62f, 700f)) }
                do {
                    val e = awaitPointerEvent(PointerEventPass.Final)
                } while (e.changes.any { it.pressed })
                go.launch { press.animateTo(0f, spring(0.38f, 320f)) }
            }
        }
    this.then(respond)
        .glassSurface(scene, shape, dark, frost)
        .border(1.dp, if (dark) DarkGlassRim else LightGlassRim, shape)
}

/** Moves the selected pill. One loop that never restarts: a new finger position only changes the goal, so the speed is kept. */
private class Slider(start: Float) {
    var value by mutableFloatStateOf(start); var target by mutableFloatStateOf(start); var velocity = 0f; private var damp = 0.68f; private var stiff = 330f
    fun go(to: Float, d: Float, k: Float) { damp = d; stiff = k; target = to }
    suspend fun run() {
        while (true) {
            snapshotFlow { target }.first { it != value }; var last = 0L
            while (value != target || velocity != 0f) withFrameNanos { now ->
                // after a slow frame it glides on instead of jumping
                val dt = if (last == 0L) 1f / 120f else ((now - last) / 1e9f).coerceIn(0f, 0.034f); last = now
                val n = ceil(dt / 0.002f).toInt().coerceAtLeast(1); val h = dt / n; var x = value
                repeat(n) { velocity += ((target - x) * stiff - velocity * 2f * damp * sqrt(stiff)) * h; x += velocity * h }
                if (abs(target - x) < 0.0008f && abs(velocity) < 0.02f) { x = target; velocity = 0f }
                value = x
            }
        }
    }
}

class GlassTab(val icon: Painter, val label: String)

/** The bottom bar. Tap a tab, or hold the pill and slide it. */
@Composable
fun LiquidGlassBar(scene: GlassScene, tabs: List<GlassTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, height: Dp = 64.dp, dark: Boolean = true,
                   accent: Color = if (dark) Color(0xFF6FB7FF) else Color(0xFF0A7AFF), quiet: Color = if (dark) Color(0xFFF2F2F5) else Color(0xFF1C1C1E)) {
    if (tabs.isEmpty()) return
    val shape = RoundedCornerShape(50)
    val go = rememberCoroutineScope(); val buzz = LocalHapticFeedback.current; val last = tabs.size - 1
    val pos = remember { Slider(selected.toFloat()) }; val lift = remember { Animatable(0f) }; var aim by remember { mutableStateOf(selected) }; var held by remember { mutableStateOf(false) }
    val now by rememberUpdatedState(selected); val pick by rememberUpdatedState(onSelect); val jobs = remember { arrayOfNulls<Job>(2) }
    val write = rememberTextMeasurer(); val words = remember(tabs) { tabs.map { write.measure(it.label, TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium), maxLines = 1) } }

    LaunchedEffect(pos) { pos.run() }
    fun slide(to: Float) = pos.go(to, 0.68f, 330f)
    fun follow(to: Float) = pos.go(to, 0.95f, 4200f)
    fun raise() { jobs[1]?.cancel(); jobs[1] = go.launch { lift.animateTo(1f, spring(0.70f, 620f)) } }
    fun rest(wait: Long) { jobs[1]?.cancel(); jobs[1] = go.launch { if (lift.value < 0.9f) lift.animateTo(1f, spring(0.80f, 900f)); delay(wait); lift.animateTo(0f, spring(0.72f, 260f)) } }
    LaunchedEffect(selected) { if (!held && pos.target != selected.toFloat()) { aim = selected; slide(selected.toFloat()); rest(60) } }

    Box(modifier.height(height)
        .glassSurface(scene, shape, dark, 16.dp)
        .border(1.dp, if (dark) DarkGlassRim else LightGlassRim, shape)
        .pointerInput(tabs.size) {
            val edge = 4.dp.toPx(); fun spot(x: Float) = ((x - edge) / ((size.width - 2f * edge) / (last + 1)) - 0.5f).coerceIn(0f, last.toFloat())
            awaitEachGesture {
                val down = awaitFirstDown(); down.consume(); held = true; var x = down.position.x; var moved = false; raise(); aim = spot(x).roundToInt(); slide(aim.toFloat())
                while (true) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!c.pressed) { c.consume(); break }
                    if (c.positionChanged()) {
                        x = c.position.x; if (abs(x - down.position.x) > viewConfiguration.touchSlop) moved = true; c.consume()
                        if (moved) { follow(spot(x)); val a = spot(x).roundToInt(); if (a != aim) { aim = a; buzz.performHapticFeedback(HapticFeedbackType.TextHandleMove) } }
                    }
                }
                held = false; slide(aim.toFloat()); rest(70); if (aim != now) pick(aim)
            }
        }
        .drawBehind {
            val edge = 4.dp.toPx(); val each = (size.width - 2f * edge) / (last + 1); val up = lift.value.coerceIn(0f, 1f)
            val pillW = (each - 8.dp.toPx()) * (1f + 0.04f * up)
            val pillH = (size.height - 8.dp.toPx()) * (1f + 0.05f * up)
            val cx = edge + each * (pos.value + 0.5f)
            drawRoundRect(
                color = Color.White.copy(alpha = if (dark) 0.14f + 0.10f * up else 0.20f + 0.10f * up),
                topLeft = Offset(cx - pillW / 2f, (size.height - pillH) / 2f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f),
            )
            val side = 23.dp.toPx()
            for (i in tabs.indices) {
                val x = edge + each * (i + 0.5f)
                val c = lerp(quiet, accent, (1f - abs(i - pos.value)).coerceIn(0f, 1f))
                val t = words[i]
                val top = (size.height - side - 2.dp.toPx() - t.size.height) / 2f
                translate(x - side / 2f, top) {
                    with(tabs[i].icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(c)) }
                }
                drawText(t, c, Offset(x - t.size.width / 2f, top + side + 2.dp.toPx()))
            }
        }) {
        // nothing to see here: these are for TalkBack
        Row(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
            tabs.forEachIndexed { i, t -> Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = t.label; role = Role.Tab; this.selected = i == selected; onClick { pick(i); true } }) }
        }
    }
}
