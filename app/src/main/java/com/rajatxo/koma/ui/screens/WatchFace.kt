package com.rajatxo.koma.ui.screens

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The watch of the Focus page: the case from watch_silver and a blue LCD with black digits. It shows the time and nothing else.
 *
 * Everything that never changes (case, screen, reflections) is painted ONCE into one sharp picture, on a
 * background thread, and kept while the app lives. Every digit is a small ready picture too. So one frame is only a few
 * pictures, and coming back to the page costs nothing.
 */

private const val DialF = 0.835f               // dial radius, fraction of case radius
private const val Bigger = 1.08f               // the watch grows this much in full screen, so it is painted that big
private const val INK = 0xFF05090B.toInt()     // the digits
private const val Ghost = 0.085f               // how visible the bars are which are off

internal class WatchArt(val radius: Float, val silver: ImageBitmap, val digits: List<ImageBitmap>, val colon: ImageBitmap, val endless: ImageBitmap) {
    /** The same watch in gold. It arrives a moment later; a session needs it, the page does not. */
    @Volatile var gold: ImageBitmap? = null
}

/** What the session is doing. The face shows only the time, TimerScreen still tells it the rest. */
internal enum class FaceWord { Ready, Minutes, Hours, Endless, Break, Done }

internal object WatchStore {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    @Volatile private var ready: WatchArt? = null
    private var job: Pair<Float, Deferred<WatchArt>>? = null

    fun now(radius: Float): WatchArt? = ready?.takeIf { abs(it.radius - radius) < 1f }

    /** One build per size; the warm-up and the page wait for the same job. */
    @Synchronized fun request(resources: Resources, radius: Float): Deferred<WatchArt> {
        job?.let { (r, d) -> if (abs(r - radius) < 1f && !d.isCancelled) return d }
        return scope.async { build(resources, radius).also { ready = it } }.also { job = radius to it }
    }

    private fun build(resources: Resources, radius: Float): WatchArt {
        val r = radius * Bigger; val d = r * DialF
        val w = (r * 2.1f).roundToInt().coerceAtLeast(2); val h = (r * 2.8f).roundToInt().coerceAtLeast(2)
        val source = BitmapFactory.decodeResource(resources, R.drawable.watch_silver, BitmapFactory.Options().apply { inScaled = false })
        val case = Bitmap.createScaledBitmap(source, w, h, true); if (case !== source) source.recycle()
        val art = WatchArt(radius, finish(case, r, d), List(11) { digit(it, d) }, colon(d), endless(d))
        scope.async { art.gold = finish(goldCopy(case).asAndroidBitmap(), r, d) }
        return art
    }

    private fun finish(case: Bitmap, r: Float, d: Float): ImageBitmap {
        val out = case.copy(Bitmap.Config.ARGB_8888, true); face(Canvas(out), r * 1.05f, r * 1.75f, r, d); out.prepareToDraw(); return out.asImageBitmap()
    }
}

/** Call early, so the first look at the page finds the watch ready. */
fun warmWatch(context: Context, radius: Float) { if (radius > 0f) WatchStore.request(context.resources, radius) }

// ---------------------------------------------------------------- painted once

private fun ink(color: Int, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.alpha = (alpha * 255).toInt() }

/** Draws [block] like an LCD: the black shape, and its soft shadow on the plate a little below. */
private fun lcd(canvas: Canvas, d: Float, block: (Paint) -> Unit) {
    canvas.save(); canvas.translate(d * 0.008f, d * 0.014f)
    block(ink(INK, 0.26f).apply { maskFilter = BlurMaskFilter(d * 0.012f, BlurMaskFilter.Blur.NORMAL) })
    canvas.restore()
    block(ink(INK))
}

private fun face(canvas: Canvas, cx: Float, cy: Float, r: Float, d: Float) {
    val disc = Paint(Paint.ANTI_ALIAS_FLAG)
    // the blue plate: grey blue in the middle, deeper blue at the bottom
    disc.shader = LinearGradient(cx, cy - d, cx, cy + d, intArrayOf(0xFF47666F.toInt(), 0xFF5B7B84.toInt(), 0xFF628089.toInt(), 0xFF4F7284.toInt(), 0xFF345A74.toInt()), floatArrayOf(0f, 0.28f, 0.52f, 0.76f, 1f), Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, d, disc)
    // a soft light in the middle, and darker towards the rim because the plate lies deep in the case
    disc.shader = RadialGradient(cx - d * 0.1f, cy - d * 0.05f, d * 0.95f, intArrayOf(0x20D5ECF0, 0x00D5ECF0), null, Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, d, disc)
    disc.shader = RadialGradient(cx, cy + d * 0.03f, d * 1.03f, intArrayOf(0x00000000, 0x00000000, 0x38020A10, 0xB0010508.toInt()), floatArrayOf(0f, 0.66f, 0.90f, 1f), Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, d, disc)
    // reflections on the glass
    disc.shader = LinearGradient(cx - d * 0.7f, cy - d * 0.7f, cx + d * 0.5f, cy + d * 0.5f, intArrayOf(0x22FFFFFF, 0x0AFFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.36f, 0.62f), Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, d, disc)
    crescent(canvas, cx, cy, d * 0.945f, 198f, 74f, d * 0.030f, 0.24f)
    crescent(canvas, cx, cy, d * 0.945f, 28f, 46f, d * 0.014f, 0.14f)
    canvas.drawCircle(cx, cy, d * 0.980f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = d * 0.04f; color = 0x73000000 })
    // polished edge of the case catching the light
    crescent(canvas, cx, cy, r * 0.965f, 288f, 58f, r * 0.040f, 0.12f)
    crescent(canvas, cx, cy, r * 0.972f, 294f, 46f, r * 0.014f, 0.65f)
    crescent(canvas, cx, cy, r * 0.972f, 118f, 36f, r * 0.011f, 0.35f)
}

/** A streak of light that gets thin at both ends. Angles in degrees. */
private fun crescent(canvas: Canvas, cx: Float, cy: Float, radius: Float, from: Float, sweep: Float, width: Float, alpha: Float) {
    val p = Path(); val n = 60
    for (i in 0..2 * n + 1) {
        val out = i <= n; val k = (if (out) i else 2 * n + 1 - i) / n.toFloat(); val a = (from + sweep * k) * PI.toFloat() / 180f
        val rr = radius + (if (out) 1 else -1) * width / 2f * sin(PI.toFloat() * k).coerceAtLeast(0f)
        if (i == 0) p.moveTo(cx + rr * cos(a), cy + rr * sin(a)) else p.lineTo(cx + rr * cos(a), cy + rr * sin(a))
    }
    p.close(); canvas.drawPath(p, ink(0xFFFFFFFF.toInt(), alpha))
}

private fun sheet(w: Float, h: Float, paint: (Canvas) -> Unit): ImageBitmap =
    Bitmap.createBitmap(ceil(w).toInt().coerceAtLeast(1), ceil(h).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888).also { paint(Canvas(it)); it.prepareToDraw() }.asImageBitmap()

// Sizes of a digit as parts of the dial radius. Around each one is room for its shadow.
private const val DigitW = 0.275f
private const val DigitH = 0.540f
private const val Room = 0.05f

//                                     A     B     C     D     E     F     G     one bit each
private val Segments = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F, 0x40)

/** Seven bars with slanted ends. The ones which are off stay just visible, like on a real display. 10 is a dash. */
private fun digit(n: Int, d: Float) = sheet(d * (DigitW + 2 * Room), d * (DigitH + 2 * Room)) { canvas ->
    val w = d * DigitW; val h = d * DigitH; val t = d * 0.056f; val g = d * 0.007f; val m = h / 2f; val a = t / 2f
    canvas.translate(d * Room, d * Room)
    fun shape(vararg v: Float) = Path().apply { moveTo(v[0], v[1]); for (i in 2 until v.size step 2) lineTo(v[i], v[i + 1]); close() }
    val top = shape(g, 0f, w - g, 0f, w - t - g, t, t + g, t)
    val low = shape(t + g, h - t, w - t - g, h - t, w - g, h, g, h)
    val middle = shape(a + g, m, t + g, m - a, w - t - g, m - a, w - a - g, m, w - t - g, m + a, t + g, m + a)
    // an upright bar: x0 is its outer side, x1 its inner side
    fun upper(x0: Float, x1: Float) = shape(x0, g, x1, t + g, x1, m - a - g, (x0 + x1) / 2f, m - g, x0, m - g)
    fun lower(x0: Float, x1: Float) = shape(x0, m + g, (x0 + x1) / 2f, m + g, x1, m + a + g, x1, h - t - g, x0, h - g)
    val bars = listOf(top, upper(w, w - t), lower(w, w - t), low, lower(0f, t), upper(0f, t), middle)
    val on = Segments[n]; val whole = Path()
    bars.forEachIndexed { i, p -> if (on shr i and 1 == 1) whole.addPath(p) else canvas.drawPath(p, ink(INK, Ghost)) }
    lcd(canvas, d) { canvas.drawPath(whole, it) }
}

private fun colon(d: Float) = sheet(d * (0.066f + 2 * Room), d * (DigitH + 2 * Room)) { canvas ->
    val x = d * (0.033f + Room); val a = d * 0.033f
    lcd(canvas, d) { for (k in floatArrayOf(0.36f, 0.64f)) { val y = d * (Room + DigitH * k); canvas.drawRect(x - a, y - a, x + a, y + a, it) } }
}

private fun endless(d: Float) = sheet(d * (0.62f + 2 * Room), d * (DigitH + 2 * Room)) { canvas ->
    val cx = d * (0.31f + Room); val cy = d * (DigitH / 2f + Room); val a = d * 0.285f; val p = Path()
    for (i in 0..120) { val s = i / 120f * 2f * PI.toFloat(); val k = 1f / (1f + sin(s) * sin(s)); val x = cx + a * cos(s) * k; val y = cy + a * 1.25f * sin(s) * cos(s) * k; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
    p.close(); lcd(canvas, d) { it.style = Paint.Style.STROKE; it.strokeWidth = d * 0.056f; canvas.drawPath(p, it) }
}

// ---------------------------------------------------------------- drawn every frame

/** [seconds] = the number on the face, -1 draws the endless sign. */
internal class FaceState(val seconds: Float, val word: FaceWord, val done: Boolean, val running: Boolean, val music: Boolean)

/** The watch round [c] with radius [r]: one picture, then the digits. */
internal fun DrawScope.watch(art: WatchArt, c: Offset, r: Float, gold: Float, face: FaceState) {
    goldReveal(art.silver, art.gold, gold, IntOffset((c.x - r * 1.05f).roundToInt(), (c.y - r * 1.75f).roundToInt()), IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()))
    val d = r * DialF; val k = r / (art.radius * Bigger)
    // centre x and y in dial radii
    fun put(image: ImageBitmap, x: Float, y: Float, scale: Float = 1f, alpha: Float = 1f) {
        val w = image.width * k * scale; val h = image.height * k * scale
        drawImage(image, dstOffset = IntOffset((c.x + x * d - w / 2f).roundToInt(), (c.y + y * d - h / 2f).roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()), alpha = alpha)
    }
    val line = 0f; val step = DigitW + 0.088f
    if (face.seconds < 0f) put(art.endless, 0f, line)
    else {
        val s = ceil(face.seconds - 0.001f).toInt().coerceAtLeast(0)
        val long = s >= 3600; val left = if (long) s / 3600 else s / 60; val right = if (long) s % 3600 / 60 else s % 60
        // hours need room for the small seconds beside them
        val big = if (long) 0.78f else 1f; val shift = if (long) -0.135f else 0f; val gap = 0.062f * big; val one = step * big
        put(art.digits[left / 10 % 10], shift - gap - one * 1.5f, line, big); put(art.digits[left % 10], shift - gap - one * 0.5f, line, big)
        put(art.colon, shift, line, big)
        put(art.digits[right / 10], shift + gap + one * 0.5f, line, big); put(art.digits[right % 10], shift + gap + one * 1.5f, line, big)
        if (long) { val small = 0.44f; val low = line + DigitH * (big - small) / 2f; val x = shift + gap + one * 2f + 0.085f; put(art.digits[s % 60 / 10], x, low, small); put(art.digits[s % 10], x + step * small, low, small) }
    }
}
