package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Shared parts of the glass cards on the Tasks page: the card itself, text, switches, haptics.
 *
 * Every card is laid out on a 372 x 452 board. Inside a card 1.dp is one board unit, whatever the
 * screen size, so all numbers scale with the page width.
 */

internal const val CardW = 372f
internal const val CardH = 452f

// ---------- fonts ----------

@OptIn(ExperimentalTextApi::class)
private fun family(id: Int, extra: Int = 0) = FontFamily(
    listOf(400, 500, 600).map {
        Font(id, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it + extra)))
    },
)

/** Text on the cards. Swap for CalSansFamily to use Koma's own font. */
internal val CardFont = family(R.font.wix_madefor_display, extra = 60)

/** The speed dial: big numbers, and the small wide captions. */
internal val DialFont = family(R.font.orbitron)
internal val DialSmallFont = FontFamily(Font(R.font.michroma))

// ---------- motion ----------

internal val SoftOut: Easing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f)
internal val Glide: Easing = CubicBezierEasing(0.45f, 0f, 0.12f, 1f)

/** 0..1 while [t] moves from [from] to [to]. */
internal fun part(t: Float, from: Float, to: Float, easing: Easing? = null): Float {
    val p = ((t - from) / (to - from)).coerceIn(0f, 1f)
    return easing?.transform(p) ?: p
}

internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Fades with a blur (Android 12+; a plain fade below). [p]: 0 = gone, 1 = sharp. */
internal fun GraphicsLayerScope.appear(p: Float, blur: Float = 8f, rise: Float = 0f) {
    alpha = p
    translationY = rise.dp.toPx() * (1f - p)
    val r = blur.dp.toPx() * (1f - p)
    renderEffect = if (Build.VERSION.SDK_INT >= 31 && r > 0.4f && p > 0.01f) BlurEffect(r, r, TileMode.Decal) else null
}

// ---------- haptics ----------

/** Uses the system's touch feedback, so it needs no permission and follows the user's setting. */
@Stable
internal class CardHaptics(private val view: View) {
    private var last = 0L

    /** Very light; for scrubbing and scrolling. Never faster than the motor can follow. */
    fun tick() {
        val now = System.currentTimeMillis()
        if (now - last < 28) return
        last = now
        play(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tap() = play(HapticFeedbackConstants.KEYBOARD_TAP)

    fun toggle(on: Boolean) = play(
        if (Build.VERSION.SDK_INT >= 34) {
            if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
    )

    /** Something arrived or finished. */
    fun done() = play(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK)

    private fun play(kind: Int) { view.performHapticFeedback(kind) }
}

@Composable
internal fun rememberCardHaptics(): CardHaptics {
    val view = LocalView.current
    return remember(view) { CardHaptics(view) }
}

internal fun Modifier.press(label: String, role: Role = Role.Button, enabled: Boolean = true, onClick: () -> Unit) =
    clickable(MutableInteractionSource(), indication = null, enabled = enabled, onClickLabel = label, role = role, onClick = onClick)

// ---------- the card ----------

/** The soft watch-like outline: corners that melt into the sides. */
internal fun squircle(x: Float, y: Float, w: Float, h: Float, topR: Float, bottomR: Float = topR, power: Float = 2.3f): Path {
    val path = Path()
    val steps = 24
    fun corner(cx: Float, cy: Float, r: Float, from: Double) {
        for (i in 0..steps) {
            val a = from + PI / 2 * i / steps
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            val px = cx + r * sign(c) * abs(c).pow(2f / power)
            val py = cy + r * sign(s) * abs(s).pow(2f / power)
            if (path.isEmpty) path.moveTo(px, py) else path.lineTo(px, py)
        }
    }
    corner(x + topR, y + topR, topR, PI)
    corner(x + w - topR, y + topR, topR, 1.5 * PI)
    corner(x + w - bottomR, y + h - bottomR, bottomR, 0.0)
    corner(x + bottomR, y + h - bottomR, bottomR, 0.5 * PI)
    path.close()
    return path
}

internal class SquircleShape(private val topR: Dp, private val bottomR: Dp = topR) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val limit = minOf(size.width, size.height) / 2f
        val a = with(density) { topR.toPx() }.coerceAtMost(limit)
        val b = with(density) { bottomR.toPx() }.coerceAtMost(limit)
        return Outline.Generic(squircle(0f, 0f, size.width, size.height, a, b))
    }
}

internal val CardShape = SquircleShape(90.dp)

/** A blurred light: [y] offset, [sigma] softness, both in board units. */
internal class Light(val color: Long, val y: Float, val sigma: Float)

internal class CardLook(
    val fill: List<Pair<Float, Long>>,   // top to bottom
    val inner: List<Light>,              // light falling in from the edge; y > 0 from the top, y < 0 from the bottom
    val outer: List<Light>,              // light around the card
    val rim: List<Pair<Float, Long>>,    // thin edge line, top to bottom
    val sheen: Long = 0x00FFFFFF,        // extra light in the middle of the top edge
    val key: String,
)

private const val GlowMargin = 80f

private class CardArt(val glow: ImageBitmap, val body: ImageBitmap)

/** Paints a card once, off the main thread. After that it is only two pictures. */
private fun paintCard(look: CardLook, k: Float): CardArt {
    fun sigma(s: Float) = max(0.1f, (s - 0.5f) / 0.57735f)
    fun gradient(stops: List<Pair<Float, Long>>, h: Float) = LinearGradient(
        0f, 0f, 0f, h, stops.map { it.second.toInt() }.toIntArray(), stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
    )

    // the glow has no detail, so a small picture is enough
    val g = k * 0.3f
    val gw = ((CardW + 2 * GlowMargin) * g).roundToInt(); val gh = ((CardH + 2 * GlowMargin) * g).roundToInt()
    val glow = Bitmap.createBitmap(gw, gh, Bitmap.Config.ARGB_8888)
    val gc = android.graphics.Canvas(glow)
    look.outer.forEach { l ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = l.color.toInt()
        paint.maskFilter = BlurMaskFilter(sigma(l.sigma * g), BlurMaskFilter.Blur.NORMAL)
        // lower lights are narrower, so they shine down and not sideways
        val slim = if (l.y > 0f) l.sigma * 1.15f else 0f
        gc.drawPath(squircle((GlowMargin + slim) * g, (GlowMargin + l.y) * g, (CardW - 2 * slim) * g, CardH * g, 90f * g).asAndroidPath(), paint)
    }

    val w = (CardW * k).roundToInt(); val h = (CardH * k).roundToInt()
    val body = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(body)
    val outline = squircle(0f, 0f, w.toFloat(), h.toFloat(), 90f * k).asAndroidPath()
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    fill.shader = gradient(look.fill, h.toFloat())
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), fill)
    if (look.sheen ushr 24 != 0L) {
        val p = Paint()
        p.shader = RadialGradient(0f, 0f, 1f, look.sheen.toInt(), look.sheen.toInt() and 0xFFFFFF, Shader.TileMode.CLAMP)
        c.save(); c.translate(w / 2f, 0f); c.scale(150f * k, 46f * k); c.drawCircle(0f, 0f, 1f, p); c.restore()
    }
    look.inner.forEach { l ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = l.color.toInt()
        paint.maskFilter = BlurMaskFilter(sigma(l.sigma * k), BlurMaskFilter.Blur.NORMAL)
        val m = 90f * k
        val frame = android.graphics.Path()
        frame.addRect(-m, -m, w + m, h + m, android.graphics.Path.Direction.CW)
        // light from above or below barely touches the straight sides
        val wide = if (l.y != 0f) l.sigma * 1.1f * k else 0f
        frame.addPath(squircle(-wide, l.y * k, w + 2 * wide, h.toFloat(), 90f * k + wide * 0.6f).asAndroidPath())
        frame.fillType = android.graphics.Path.FillType.EVEN_ODD
        c.drawPath(frame, paint)
    }
    val rim = Paint(Paint.ANTI_ALIAS_FLAG)
    rim.style = Paint.Style.STROKE
    rim.strokeWidth = 1.5f * k
    rim.shader = gradient(look.rim, h.toFloat())
    c.drawPath(outline, rim)
    // cut to the outline with a smooth edge
    val cut = Paint(Paint.ANTI_ALIAS_FLAG)
    cut.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    val outside = android.graphics.Path(outline)
    outside.fillType = android.graphics.Path.FillType.INVERSE_WINDING
    c.drawPath(outside, cut)
    return CardArt(glow.asImageBitmap(), body.asImageBitmap())
}

/** A card of the given width. [glow] is read while drawing: 1 = normal, use it to let the light breathe. */
@Composable
internal fun GlassCard(
    look: CardLook, width: Dp, modifier: Modifier = Modifier, glow: () -> Float = { 1f }, content: @Composable BoxScope.() -> Unit,
) {
    val real = LocalDensity.current
    val k = with(real) { width.toPx() } / CardW
    val art by produceState<CardArt?>(null, look.key, k) {
        value = withContext(Dispatchers.Default) { paintCard(look, k) }
    }
    CompositionLocalProvider(LocalDensity provides Density(k, 1f)) {
        Box(
            modifier.size(CardW.dp, CardH.dp).drawBehind {
                val a = art ?: return@drawBehind
                val m = GlowMargin * k
                drawImage(
                    a.glow, dstOffset = IntOffset(-m.roundToInt(), -m.roundToInt()),
                    dstSize = IntSize((size.width + 2 * m).roundToInt(), (size.height + 2 * m).roundToInt()),
                    alpha = glow().coerceIn(0f, 1f), filterQuality = FilterQuality.Medium,
                )
                drawImage(a.body, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
            },
        ) {
            Box(Modifier.fillMaxSize().clip(CardShape), content = content)
        }
    }
}

// ---------- text ----------

/**
 * One line of text at an exact place: [x] is its left, middle or right depending on [align]
 * (0, 0.5, 1), [cy] the middle of its capital letters.
 */
@Composable
internal fun Label(
    text: String, x: Float, cy: Float, size: Float, color: Color, modifier: Modifier = Modifier,
    align: Float = 0f, weight: Int = 400, font: FontFamily = CardFont, spacing: Float = 0f, glow: Float = 0f,
) {
    val measurer = rememberTextMeasurer(cacheSize = 2)
    val density = LocalDensity.current
    val line = remember(text, size, weight, font, density, spacing, glow) {
        measurer.measure(
            AnnotatedString(text),
            TextStyle(
                fontFamily = font, fontWeight = FontWeight(weight), fontSize = size.sp, letterSpacing = spacing.em,
                fontFeatureSettings = if (font === DialFont) "tnum" else null,
                shadow = if (glow > 0f) Shadow(Color.White.copy(alpha = glow), blurRadius = 9f * density.density) else null,
            ),
            maxLines = 1, softWrap = false,
        )
    }
    val k = density.density
    Spacer(
        modifier
            .offset {
                IntOffset(
                    (x * k - line.size.width * align).roundToInt(),
                    (cy * k + 0.355f * size * k - line.firstBaseline).roundToInt(),
                )
            }
            .size((line.size.width / k).dp, (line.size.height / k).dp)
            .semantics { this.text = AnnotatedString(text) }
            .drawBehind { drawText(line, color) },
    )
}

// ---------- small parts ----------

internal val Accent = Color(0xFFFF8A3A)

@Composable
internal fun CardSwitch(on: Boolean, label: String, x: Float, cy: Float, w: Float, h: Float, haptics: CardHaptics, onChange: (Boolean) -> Unit) {
    val p by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.78f, stiffness = 520f), label = "switch")
    Spacer(
        Modifier
            .offset((x - 10f).dp, (cy - h / 2f - 10f).dp)
            .size((w + 20f).dp, (h + 20f).dp)
            .semantics { contentDescription = label; stateDescription = if (on) "On" else "Off" }
            .press(label, Role.Switch) { haptics.toggle(!on); onChange(!on) }
            .drawBehind {
                val u = density
                val track = Size(w * u, h * u)
                val at = Offset(10f * u, 10f * u)
                drawRoundRect(lerp(Color(0xFF444347), Accent, p.coerceIn(0f, 1f)), at, track, CornerRadius(track.height / 2f))
                val r = (h / 2f - 2.6f) * u
                val c = Offset(at.x + track.height / 2f + (track.width - track.height) * p, at.y + track.height / 2f)
                drawCircle(Color.Black.copy(alpha = 0.10f), r * 1.12f, c + Offset(0f, 1.2f * u))
                drawCircle(Color.White, r, c)
            },
    )
}

/** The band of light that runs over the grey placeholders. [t] in seconds. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.placeholder(
    x: Float, y: Float, w: Float, h: Float, r: Float, t: Float, alpha: Float, base: Float = 0.085f,
) {
    val u = density
    val at = Offset(x * u, y * u)
    val size = Size(w * u, h * u)
    val corner = CornerRadius(r * u)
    drawRoundRect(Color.White.copy(alpha = base * alpha), at, size, corner)
    val sweep = (t % 1f) / 0.55f                       // half a second of light, then a pause
    if (sweep >= 1f) return
    val mid = (x - 40f + (w + 80f) * sweep) * u
    drawRoundRect(
        androidx.compose.ui.graphics.Brush.horizontalGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.24f * alpha), Color.Transparent), mid - 30f * u, mid + 30f * u,
        ),
        at, size, corner,
    )
}
