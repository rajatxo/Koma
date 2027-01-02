package com.rajatxo.koma.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.sqrt
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

// KOMA glass: liquid glass in one file.
//
//   val scene = rememberGlassScene()
//   Box {
//       Page(Modifier.glassScene(scene))                 // what is seen through the glass
//       LiquidGlassBar(scene, tabs, selected, { selected = it }, Modifier.align(Alignment.BottomCenter))
//   }
//
// The glass must lie NEXT TO the page (on top of it), never inside the thing that has glassScene.
// Cost of one glass: one blur of a half size picture (again only when the page behind moves) and one shader.
// Android 13+: full glass. Android 12: blur without bending. Older: a smoky plate.

/** How strong the blur is. */
private val FROST = 5.dp
/** How far from the edge the glass bends, and how much. */
private val BAND = 15.dp
private val BEND = 15.dp
/** Free room around the glass for the shadow and for the drop when it swells. */
private val ROOM = 26.dp
/** The blurred picture is this much smaller than the screen. 0.5 = a quarter of the pixels. */
private const val SMALL = 0.5f

@Stable
class GlassScene internal constructor(internal val layer: GraphicsLayer) {
    internal var origin by mutableStateOf(Offset.Zero)
    /** Goes up when a moving 3D picture behind the glass has changed, so that the glass looks again. */
    internal var beat by mutableIntStateOf(0)
    /** No blur at all, only a smoky plate: for very slow phones. */
    var simple by mutableStateOf(false)
}

@Composable
fun rememberGlassScene(): GlassScene { val layer = rememberGraphicsLayer(); return remember(layer) { GlassScene(layer) } }

/** Put this on the page which lies behind the glass. */
fun Modifier.glassScene(scene: GlassScene): Modifier = onGloballyPositioned { scene.origin = it.positionInRoot() }
    .drawWithContent { scene.layer.record { this@drawWithContent.drawContent() }; drawLayer(scene.layer) }

/** The moving drop, in pixels from the top left of the glass. */
private class Drop(val x: Float, val y: Float, val halfW: Float, val halfH: Float, val lift: Float)

private data class Sight(val scene: GlassScene, val at: Offset, val size: Size, val density: Float, val dark: Boolean, val beat: Int)

private class GlassPane(private val small: GraphicsLayer, private val lens: GraphicsLayer, private val soft: Dp) {
    var origin by mutableStateOf(Offset.Zero)
    private val optics: Optics? = if (Build.VERSION.SDK_INT >= 33) Optics() else null
    private val path = Path(); private var frost = -1f; private var seen: Sight? = null

    fun draw(d: DrawScope, scene: GlassScene, radius: Float, dark: Boolean, swell: Float, touch: Offset, glow: Float, drop: Drop?, face: (DrawScope.() -> Unit)?) = with(d) {
        val tint = if (dark) Color(0xFF17171A).copy(alpha = 0.46f) else Color.White.copy(alpha = 0.50f)
        if (scene.simple) { plate(radius, tint.copy(alpha = 0.62f), dark, drop) { }; face?.invoke(this); return@with }
        if (Build.VERSION.SDK_INT < 31 || scene.layer.size == IntSize.Zero) {
            plate(radius, tint.copy(alpha = 0.90f), dark, drop) { }; face?.invoke(this); return@with
        }
        val plain = Density(density, fontScale); val room = ROOM.toPx(); val at = scene.origin - origin
        val w = size.width + 2f * room; val h = size.height + 2f * room
        if (frost != soft.toPx()) { frost = soft.toPx(); small.renderEffect = frosted(frost * SMALL).asComposeRenderEffect() }
        // the blurred picture is drawn again only if the glass moves; changes of the page itself go through by themselves
        val key = Sight(scene, at, size, density, dark, scene.beat)
        if (key != seen) { seen = key; small.record(plain, layoutDirection, IntSize(ceil(w * SMALL).toInt(), ceil(h * SMALL).toInt())) {
            drawRect(if (dark) Color.Black else Color.White)
            scale(SMALL, SMALL, Offset.Zero) { translate(room + at.x, room + at.y) { drawLayer(scene.layer) } }
        } }
        if (Build.VERSION.SDK_INT >= 33 && optics != null) {
            lens.record(plain, layoutDirection, IntSize(ceil(w).toInt(), ceil(h).toInt())) {
                scale(1f / SMALL, 1f / SMALL, Offset.Zero) { drawLayer(small) }
                drawRect(tint)
                if (face != null) { val whole = size; translate(room, room) { inside(Size(whole.width - 2f * room, whole.height - 2f * room), face) } }
            }
            lens.renderEffect = optics.effect(size, room, radius, density, dark, swell, touch, glow, drop).asComposeRenderEffect()
            translate(-room, -room) { drawLayer(lens) }
        } else {
            plate(radius, tint, dark, drop) { translate(-room, -room) { scale(1f / SMALL, 1f / SMALL, Offset.Zero) { drawLayer(small) } } }
            face?.invoke(this)
        }
    }

    private fun DrawScope.inside(part: Size, block: DrawScope.() -> Unit) { val old = drawContext.size; drawContext.size = part; try { block() } finally { drawContext.size = old } }

    /** Glass for old phones: no bending. */
    private fun DrawScope.plate(radius: Float, tint: Color, dark: Boolean, drop: Drop?, behind: DrawScope.() -> Unit) {
        path.reset(); path.addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
        clipPath(path) { behind(); drawRect(tint)
            if (drop != null) drawRoundRect(if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f), Offset(drop.x - drop.halfW, drop.y - drop.halfH), Size(drop.halfW * 2f, drop.halfH * 2f), CornerRadius(drop.halfH)) }
        drawRoundRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.30f))), cornerRadius = CornerRadius(radius), style = Stroke(1.dp.toPx()))
    }
}

@RequiresApi(31)
private fun frosted(radius: Float): RenderEffect = RenderEffect.createBlurEffect(radius, radius,
    RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.5f) })), Shader.TileMode.CLAMP)

@RequiresApi(33)
private class Optics {
    private val s = RuntimeShader(GLASS)
    fun effect(size: Size, room: Float, radius: Float, density: Float, dark: Boolean, swell: Float, touch: Offset, glow: Float, drop: Drop?): RenderEffect {
        val r = minOf(radius, size.minDimension / 2f)
        s.setFloatUniform("half0", size.width / 2f, size.height / 2f); s.setFloatUniform("room", room); s.setFloatUniform("radius", r)
        s.setFloatUniform("dp", density); s.setFloatUniform("dark", if (dark) 1f else 0f); s.setFloatUniform("swell", swell)
        s.setFloatUniform("band", minOf(BAND.value * density, r)); s.setFloatUniform("bend", BEND.value * density)
        s.setFloatUniform("touch", touch.x, touch.y, glow)
        s.setFloatUniform("drop", drop?.x ?: 0f, drop?.y ?: 0f, drop?.halfW ?: 0f, drop?.halfH ?: 0f); s.setFloatUniform("lift", drop?.lift ?: 0f)
        return RenderEffect.createRuntimeShaderEffect(s, "content")
    }
}

private const val GLASS = """
uniform shader content;
uniform float2 half0; uniform float room; uniform float radius; uniform float dp; uniform float dark; uniform float swell;
uniform float band; uniform float bend; uniform float3 touch; uniform float4 drop; uniform float lift;
float box(float2 p, float2 b, float r) { float2 q = abs(p) - b + r; return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r; }
float2 away(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + r; float2 s = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
  if (q.x > 0.0 && q.y > 0.0) return s * normalize(q); return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
}
// the side of a round glass edge: flat in the middle, steep at the rim
float curve(float t) { return 1.0 - sqrt(max(0.0, 1.0 - t * t)); }
// light from the top left, and the same light leaving at the bottom right
float lit(float2 n) { float a = dot(n, float2(-0.55, -0.835)); return a > 0.0 ? pow(a, 1.6) : 0.62 * pow(-a, 2.2); }
half4 main(float2 xy) {
  float2 p = xy - room - half0; float2 b = half0 + swell; float r = radius + swell;
  float sd = box(p, b, r); float2 dp0 = p - (drop.xy - half0); float sdd = drop.z > 0.0 ? box(dp0, drop.zw, min(drop.z, drop.w)) : 10000.0;
  float shape = sd;
  if (lift > 0.0 && drop.z > 0.0) { float k = 9.0 * dp * lift + 0.01; float m = max(k - abs(sd - sdd), 0.0) / k; shape = min(sd, mix(sd, min(sd, sdd) - m * m * k * 0.25, min(1.0, lift * 3.0))); }
  float aa = clamp(0.5 - shape, 0.0, 1.0);
  float low = max(box(p - float2(0.0, 5.0 * dp), b, r), 0.0) / (11.0 * dp); float shadow = exp(-low * low) * mix(0.16, 0.30, dark) * smoothstep(room, room * 0.55, max(sd, 0.0));
  if (aa <= 0.0) return half4(0.0, 0.0, 0.0, half(shadow));
  float2 q = xy; float2 split = float2(0.0); float t = clamp(1.0 + sd / band, 0.0, 1.0); float2 n = away(p, b, r);
  float inDrop = drop.z > 0.0 ? clamp(0.5 - sdd, 0.0, 1.0) : 0.0; float up = inDrop * lift;
  float2 push = -n * curve(t) * bend * (1.0 - up); float2 nd = float2(0.0); float td = 0.0;
  if (inDrop > 0.0) {
    nd = away(dp0, drop.zw, min(drop.z, drop.w)); td = clamp(1.0 + sdd / (13.0 * dp), 0.0, 1.0);
    push += (-dp0 * 0.13 - nd * curve(td) * 17.0 * dp) * up;
  }
  split = push * 0.045 * max(t * (1.0 - up), td * up); q += push;
  half4 c = content.eval(q);
  if (dot(split, split) > 0.06) { half4 c1 = content.eval(q + split); half4 c2 = content.eval(q - split); c.r = c1.r; c.b = c2.b; }
  float3 o = float3(c.rgb);
  // the drop at rest is a soft plate, lifted it is clear glass
  float3 plate = mix(o * 0.91, o + 0.105, dark); o = mix(o, plate, inDrop * (1.0 - lift * 0.65));
  // rim of the glass: a thin bright line, and a wider soft one inside
  float line = smoothstep(1.5 * dp, 0.0, abs(sd + 0.7 * dp)); float soft = exp(min(sd, 0.0) / (5.0 * dp)) * step(sd, 0.0); float l = lit(n); float keep = 1.0 - up;
  o += (line * (0.10 + 0.62 * l) + soft * 0.13 * l) * keep * mix(1.15, 0.92, dark);
  o *= 1.0 - soft * 0.13 * (1.0 - l) * keep;
  if (inDrop > 0.0) {
    float l2 = lit(nd); float e2 = smoothstep(1.5 * dp, 0.0, abs(sdd + 0.7 * dp)); float s2 = exp(min(sdd, 0.0) / (5.0 * dp));
    o += (e2 * (0.10 + 0.70 * l2) * mix(0.16, 1.0, lift) + s2 * 0.20 * l2 * lift) * inDrop; o *= 1.0 - s2 * 0.20 * (1.0 - l2) * lift * inDrop;
  }
  float2 f = (p - (touch.xy - half0)) / (46.0 * dp); o += touch.z * 0.20 * exp(-dot(f, f));
  o = clamp(o, 0.0, 1.0); return half4(half3(o * aa), half(aa + shadow * (1.0 - aa)));
}
"""

@Composable
private fun rememberPane(soft: Dp = FROST): GlassPane { val a = rememberGraphicsLayer(); val b = rememberGraphicsLayer(); return remember(a, b, soft) { GlassPane(a, b, soft) } }

/** Glass for anything: cards, chips, buttons. With [react] it swells and lights up under the finger. [frost] = strength of the blur. */
fun Modifier.liquidGlass(scene: GlassScene, radius: Dp = 28.dp, dark: Boolean = true, react: Boolean = false, frost: Dp = FROST): Modifier = composed {
    val pane = rememberPane(frost); val press = remember { Animatable(0f) }; var touch by remember { mutableStateOf(Offset.Zero) }; val go = rememberCoroutineScope()
    val finger = if (!react) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            touch = awaitFirstDown(requireUnconsumed = false).position; go.launch { press.animateTo(1f, spring(0.62f, 700f)) }
            do { val e = awaitPointerEvent(PointerEventPass.Final); e.changes.firstOrNull()?.let { touch = it.position } } while (e.changes.any { it.pressed })
            go.launch { press.animateTo(0f, spring(0.38f, 320f)) }
        }
    }
    onGloballyPositioned { pane.origin = it.positionInRoot() }.then(finger)
        .drawBehind { val k = press.value; pane.draw(this, scene, radius.toPx(), dark, k * 3.dp.toPx(), touch, k.coerceIn(0f, 1f), null, null) }
}

@Composable
fun LiquidGlassButton(scene: GlassScene, onClick: () -> Unit, modifier: Modifier = Modifier, radius: Dp = 28.dp, dark: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.liquidGlass(scene, radius, dark, react = true).clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = onClick), Alignment.Center, content = content)
}

/** Moves the drop. One loop that never restarts: a new finger position only changes the goal, so the speed is kept. */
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

/** The bottom bar. Tap a tab, or hold the drop and slide it. */
@Composable
fun LiquidGlassBar(scene: GlassScene, tabs: List<GlassTab>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, height: Dp = 64.dp, dark: Boolean = true,
                   accent: Color = if (dark) Color(0xFF6FB7FF) else Color(0xFF0A7AFF), quiet: Color = if (dark) Color(0xFFF2F2F5) else Color(0xFF1C1C1E)) {
    if (tabs.isEmpty()) return
    val pane = rememberPane(); val go = rememberCoroutineScope(); val buzz = LocalHapticFeedback.current; val last = tabs.size - 1
    val pos = remember { Slider(selected.toFloat()) }; val lift = remember { Animatable(0f) }; var aim by remember { mutableStateOf(selected) }; var held by remember { mutableStateOf(false) }
    val now by rememberUpdatedState(selected); val pick by rememberUpdatedState(onSelect); val jobs = remember { arrayOfNulls<Job>(2) }
    val write = rememberTextMeasurer(); val words = remember(tabs) { tabs.map { write.measure(it.label, TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium), maxLines = 1) } }

    LaunchedEffect(pos) { pos.run() }
    fun slide(to: Float) = pos.go(to, 0.68f, 330f)
    fun follow(to: Float) = pos.go(to, 0.95f, 4200f)
    fun raise() { jobs[1]?.cancel(); jobs[1] = go.launch { lift.animateTo(1f, spring(0.70f, 620f)) } }
    fun rest(wait: Long) { jobs[1]?.cancel(); jobs[1] = go.launch { if (lift.value < 0.9f) lift.animateTo(1f, spring(0.80f, 900f)); delay(wait); lift.animateTo(0f, spring(0.72f, 260f)) } }
    LaunchedEffect(selected) { if (!held && pos.target != selected.toFloat()) { aim = selected; slide(selected.toFloat()); rest(60) } }

    Box(modifier.height(height).onGloballyPositioned { pane.origin = it.positionInRoot() }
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
            val edge = 4.dp.toPx(); val each = (size.width - 2f * edge) / (last + 1); val up = lift.value; val run = (pos.velocity * 0.030f).coerceIn(-0.24f, 0.24f); val pull = abs(run)
            val drop = Drop(edge + each * (pos.value + 0.5f), size.height / 2f, (each / 2f + 5.dp.toPx() * up) * (1f + pull), (size.height / 2f - edge + 9.dp.toPx() * up) * (1f - pull * 0.55f), up.coerceIn(0f, 1f))
            pane.draw(this, scene, size.height / 2f, dark, 1.5.dp.toPx() * up, Offset(drop.x, drop.y), 0f, drop) {
                val side = 23.dp.toPx()
                for (i in tabs.indices) {
                    val x = edge + each * (i + 0.5f); val c = lerp(quiet, accent, (1f - abs(i - pos.value)).coerceIn(0f, 1f)); val t = words[i]; val top = (size.height - side - 2.dp.toPx() - t.size.height) / 2f
                    translate(x - side / 2f, top) { with(tabs[i].icon) { draw(Size(side, side), colorFilter = ColorFilter.tint(c)) } }
                    drawText(t, c, Offset(x - t.size.width / 2f, top + side + 2.dp.toPx()))
                }
            }
        }) {
        // nothing to see here: these are for TalkBack
        Row(Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
            tabs.forEachIndexed { i, t -> Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = t.label; role = Role.Tab; this.selected = i == selected; onClick { pick(i); true } }) }
        }
    }
}
