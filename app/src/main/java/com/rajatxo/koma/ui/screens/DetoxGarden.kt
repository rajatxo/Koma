package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.ColorMatrixColorFilter
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/*
 * The "Garden" detox: flowers behind frosted glass, moving in a light breeze.
 *
 * No images and no AGSL. Every flower is painted once in the background, petal by petal, and kept as
 * three pictures: sharp, soft and very soft, plus a relief map (how close each point is to the glass).
 * While it runs, only these pictures are drawn. What touches the glass is sharp, the rest is blurred,
 * and because the flowers sway towards the glass and away from it, that border keeps moving.
 */

// ---------- timing: change these to taste ----------

private const val PreviewHold = 6.5f  // after a tap: seconds until the garden returns to the real time of day
private const val MoodChange = 1.9f   // seconds it takes to melt into another time of day
private const val WindSpeed = 1f
private const val WindReach = 1f

/** Which garden belongs to which hour, on the phone's own clock and time zone. Hours may have decimals: 18.5 = 18:30. */
private fun moodAt(hour: Float): Int = when {
    hour < 5f -> Night
    hour < 11f -> Morning
    hour < 16f -> Afternoon
    hour < 18.5f -> GoldenHour
    hour < 20f -> Dusk
    else -> Night
}

private const val Morning = 0
private const val Afternoon = 1
private const val GoldenHour = 2
private const val Dusk = 3
private const val Night = 4

/** Asks for the time zone every time, so travelling or changing the clock is noticed. */
private fun moodNow(): Int {
    val now = Calendar.getInstance(TimeZone.getDefault())
    return moodAt(now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60f)
}

// ---------- small maths ----------

private fun clamp01(x: Float) = x.coerceIn(0f, 1f)
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun smooth(a: Float, b: Float, x: Float): Float { val t = clamp01((x - a) / (b - a)); return t * t * (3f - 2f * t) }

private fun hash(x: Int, y: Int, s: Int): Float {
    var h = x * 374761393 + y * 668265263 + s * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
}

private fun noise(x: Float, y: Float, s: Int): Float {
    val xi = floor(x).toInt(); val yi = floor(y).toInt()
    val fx = x - xi; val fy = y - yi
    val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy)
    return lerp(lerp(hash(xi, yi, s), hash(xi + 1, yi, s), u), lerp(hash(xi, yi + 1, s), hash(xi + 1, yi + 1, s), u), v) * 2f - 1f
}

private class GardenRgb(val r: Float, val g: Float, val b: Float) {
    constructor(hex: Int) : this((hex shr 16 and 255) / 255f, (hex shr 8 and 255) / 255f, (hex and 255) / 255f)
}

// ---------- flowers ----------

private class GardenSpecies(
    val petals: Int, val seed: Int,
    val width: Float,             // half width of a petal, flower radius = 1
    val point: Float,             // 0 = round petals, 1 = star-like
    val throat: GardenRgb, val body: GardenRgb, val edge: GardenRgb, val vein: GardenRgb,
    val veins: Float, val ragged: Float, val fused: Float, val stamens: Int,
    val tiltX: Float = 0f, val tiltY: Float = 0f,
)

private val Species5 = listOf(
    // 0: white, five broad petals, turned a little
    GardenSpecies(5, 11, 0.47f, 0.35f, GardenRgb(0xB4B79A), GardenRgb(0xF6F4EE), GardenRgb(0xFFFEFB), GardenRgb(0xB9B8A4), 0.55f, 1f, 0f, 6, 0.24f, 0.05f),
    // 1: white, six petals, facing us
    GardenSpecies(6, 29, 0.41f, 0.30f, GardenRgb(0xB8B89C), GardenRgb(0xF6F5F0), GardenRgb(0xFFFEFC), GardenRgb(0xBAB8A6), 0.50f, 1f, 0f, 6, -0.10f, 0.12f),
    // 2: small lilac
    GardenSpecies(5, 47, 0.45f, 0.10f, GardenRgb(0xB680C8), GardenRgb(0xD4B2E8), GardenRgb(0xE9D2F4), GardenRgb(0x9A62B8), 0.75f, 0.7f, 0.1f, 3, 0.10f, 0.16f),
    // 3: blue-violet bell
    GardenSpecies(5, 63, 0.47f, 1f, GardenRgb(0x5C58A8), GardenRgb(0x9A98DC), GardenRgb(0xC4BEF2), GardenRgb(0x6E68BC), 0.90f, 0.45f, 1f, 5, -0.16f, 0.06f),
    // 4: many narrow petals, only used far away
    GardenSpecies(13, 81, 0.17f, 0f, GardenRgb(0xD0BE92), GardenRgb(0xECE8DF), GardenRgb(0xF8F6F0), GardenRgb(0xC0BAA6), 0.3f, 0.5f, 0f, 0),
)

/** One painted flower. The pictures reach further out than the flower itself, by these factors. */
private const val SharpReach = 1.16f
private const val SoftReach = 1.75f

private class GardenBloom(val sharp: Bitmap, val relief: Bitmap, val soft: Bitmap, val far: Bitmap)

private class GardenPetal(val angle: Float, val length: Float, val width: Float, val bend: Float, val lift: Float, val order: Int)

private fun halfWidth(u: Float, s: GardenSpecies, w: Float): Float {
    if (u <= 0f || u >= 1.06f) return 0f
    val round = u.pow(0.72f) * max(0f, 1f - (u / 1.0f).pow(6f)).pow(0.55f)
    val tip = 0.30f * max(0f, 1.06f - u).pow(1.25f) * smooth(0.55f, 0.9f, u)   // the little point at the end
    val broad = max(round * 1.12f, tip)
    // star: wide and joined at the bottom, then two curved sides that meet in a point
    val star = if (u < 0.50f) 0.40f + 1.10f * u else 0.95f * max(0f, 1f - ((u - 0.50f) / 0.56f).pow(1.35f)).pow(0.92f)
    return w * lerp(broad, star, max(s.point * s.point, s.fused))
}

private fun paintBloom(s: GardenSpecies, n: Int): GardenBloom {
    val m = n * 2                                   // painted at double size, then halved for clean edges
    val petals = List(s.petals) { i ->
        val j = { k: Int -> hash(i, k, s.seed) * 2f - 1f }
        GardenPetal(
            angle = (2 * PI * i / s.petals).toFloat() + 0.10f * j(1), length = 0.95f + 0.07f * j(2), width = s.width * (1f + 0.10f * j(3)),
            bend = 0.16f * j(4), lift = 0.09f * j(5), order = (i * 2) % s.petals * 2 + (if (i * 2 >= s.petals) 1 else 0),
        )
    }
    val height = FloatArray(m * m); val id = IntArray(m * m) { -1 }
    val uu = FloatArray(m * m); val vv = FloatArray(m * m); val shade = FloatArray(m * m)
    val step = 2f * SharpReach / m

    for (row in 0 until m) for (col in 0 until m) {
        // tilt: the flower is looked at slightly from the side
        val x = ((col + 0.5f) * step - SharpReach) * (1f + abs(s.tiltX) * 0.5f)
        val y = ((row + 0.5f) * step - SharpReach) * (1f + abs(s.tiltY) * 0.5f)
        val persp = 1f + 0.25f * (x * s.tiltX + y * s.tiltY)
        val px = x * persp - s.tiltX * 0.12f; val py = y * persp - s.tiltY * 0.12f
        val r = hypot(px, py)
        if (r > 1.14f) continue
        val phi = atan2(py, px)
        val k = row * m + col
        var best = -1; var dark = 0f; var bu = 0f; var bv = 0f; var bz = 0f
        for (i in petals.indices) {
            val p = petals[i]
            var d = phi - p.angle - p.bend * r * r
            d -= (2 * PI).toFloat() * floor((d + PI.toFloat()) / (2 * PI).toFloat())
            if (abs(d) > 1.45f) continue
            val a = r * cos(d) / p.length; val b = r * sin(d)
            if (a <= 0f || a > 1.12f) continue
            val rough = s.ragged * (0.030f * noise(a * 5f + i * 9f, if (b > 0) 3f else 8f, s.seed) + 0.016f * noise(a * 15f, i * 7f + (if (b > 0) 1f else 5f), s.seed + 3))
            val w = halfWidth(a + 0.022f * s.ragged * noise(b * 9f, i * 5f, s.seed + 9), s, p.width) * (1f + rough * 1.6f)
            val out = abs(b) - w
            if (out < 0f && w > 0f) {
                if (best < 0 || p.order > petals[best].order) {
                    // the new petal lies on top: the old shadow does not fall on it
                    if (best >= 0) dark = 0f
                    val v = b / w
                    var z = 0.10f + 0.80f * smooth(0f, 0.80f, a) - 0.45f * max(0f, a - 0.78f).pow(2f) * 4f + p.lift * a
                    z += 0.10f * v * v * (1f - 0.4f * a)                                                  // cupped sides
                    z -= 0.060f * exp(-(v / 0.085f).pow(2)) * smooth(0.02f, 0.25f, a) * (1f - 0.6f * a)   // groove in the middle
                    z += 0.034f * noise(a * 2.6f + i * 4f, v * 1.5f + 7f, s.seed + 5) + 0.009f * noise(a * 6f, v * 4f + i * 3f, s.seed + 6)
                    z += 0.024f * sin(a * 8f + i) * v * v * smooth(0.4f, 1f, a)                           // wavy rim
                    best = i; bu = a; bv = v; bz = z
                    // petals above this one shade it near their edge
                    for (q in petals.indices) if (petals[q].order > p.order) {
                        val o = petals[q]
                        var e = phi - o.angle - o.bend * r * r
                        e -= (2 * PI).toFloat() * floor((e + PI.toFloat()) / (2 * PI).toFloat())
                        if (abs(e) > 1.5f) continue
                        val oa = r * cos(e) / o.length
                        if (oa <= 0f || oa > 1.05f) continue
                        val gap = abs(r * sin(e)) - halfWidth(oa, s, o.width)
                        if (gap > 0f) dark = max(dark, exp(-gap / 0.050f) * 0.55f)
                    }
                }
            }
        }
        if (best >= 0) { id[k] = best; height[k] = bz; uu[k] = bu; vv[k] = bv; shade[k] = if (s.petals > 8) dark * 0.25f else dark }
    }

    // stamens: short curved tubes around the middle, and the pistil
    class Tube(val ax: Float, val ay: Float, val bx: Float, val by: Float, val r0: Float, val r1: Float, val c: GardenRgb)
    val tubes = ArrayList<Tube>()
    val cx = s.tiltX * 0.12f; val cy = s.tiltY * 0.12f
    val ring = if (s.petals == 5 && s.fused > 0.5f) 0.17f else 0.19f
    for (i in 0 until s.stamens) {
        val a = (2 * PI * i / s.stamens).toFloat() + 0.45f * (hash(i, 40, s.seed) - 0.5f) + 0.4f
        val rr = ring * (0.85f + 0.35f * hash(i, 41, s.seed))
        val ex = cx + cos(a) * rr; val ey = cy + sin(a) * rr
        tubes += Tube(cx + cos(a) * 0.03f, cy + sin(a) * 0.03f, ex, ey, 0.009f, 0.007f, GardenRgb(0xD9D8AE))
        val turn = a + 1.25f + 0.7f * (hash(i, 42, s.seed) - 0.5f)
        val half = 0.050f + 0.018f * hash(i, 43, s.seed)
        val mx = cos(turn) * half; val my = sin(turn) * half
        val bow = 0.012f
        val c = if (i % 3 == 0) GardenRgb(0xC9641C) else GardenRgb(0xE88A2A)
        tubes += Tube(ex - mx, ey - my, ex + cos(a) * bow, ey + sin(a) * bow, 0.015f, 0.021f, c)
        tubes += Tube(ex + cos(a) * bow, ey + sin(a) * bow, ex + mx, ey + my, 0.021f, 0.013f, c)
    }
    if (s.stamens > 0) for (i in 0..2) {
        val a = i * 2.1f + 0.5f
        tubes += Tube(cx, cy, cx + cos(a) * 0.032f, cy + sin(a) * 0.032f, 0.020f, 0.017f, GardenRgb(0xD8DA62))
    }

    // light it
    val out = FloatArray(m * m * 4)                 // premultiplied colour
    val lx = -0.42f; val ly = -0.58f; val lz = 0.70f
    val slope = 0.62f / step
    for (row in 0 until m) for (col in 0 until m) {
        val k = row * m + col; val o = k * 4
        val x = (col + 0.5f) * step - SharpReach; val y = (row + 0.5f) * step - SharpReach
        if (id[k] >= 0) {
            fun h(c: Int, r: Int, fallback: Float): Float { val q = r.coerceIn(0, m - 1) * m + c.coerceIn(0, m - 1); return if (id[q] == id[k]) height[q] else fallback }
            val z = height[k]
            val dx = (h(col + 2, row, z) - h(col - 2, row, z)) * 0.25f * slope
            val dy = (h(col, row + 2, z) - h(col, row - 2, z)) * 0.25f * slope
            val len = sqrt(dx * dx + dy * dy + 1f)
            val lit = clamp01((-dx * lx - dy * ly + lz) / len)
            val u = uu[k]; val v = vv[k]; val i = id[k]
            // veins fan out from the base and fade before the rim
            val fan = v * (5.2f + 1.6f * u) + 0.35f * noise(u * 5f, v * 3f + i * 5f, s.seed + 21)
            val line = abs(fan - floor(fan + 0.5f))
            val side = u * 16f - abs(v) * 7f
            val cross = abs(side - floor(side + 0.5f))
            val vein = s.veins * (exp(-(line / 0.085f).pow(2)) * 0.55f + exp(-(cross / 0.10f).pow(2)) * 0.16f + exp(-(v / 0.045f).pow(2)) * 0.7f) *
                smooth(0.06f, 0.30f, u) * (1f - 0.75f * smooth(0.55f, 1f, u))
            val deep = 1f - smooth(0.06f, 0.52f, u + 0.05f * noise(u * 4f, v * 4f + i, s.seed + 31))
            val rim = smooth(0.55f, 1f, max(abs(v), u))
            val light = 0.66f + 0.44f * lit + 0.05f * rim                      // thin petals let some light through
            val ao = (1f - 0.24f * deep * deep) * (1f - shade[k])
            val grain = 1f + 0.018f * (hash(col, row, 5) - 0.5f) + 0.03f * noise(u * 22f, v * 13f + i * 3f, s.seed + 51)
            fun ch(t: Float, b: Float, e: Float, w: Float): Float {
                var c = lerp(lerp(b, e, rim * 0.8f), t, deep * 0.62f)
                c = lerp(c, w, clamp01(vein) * 0.42f)
                return clamp01(c * light * lerp(1f, ao, 0.85f) * grain)
            }
            out[o] = ch(s.throat.r, s.body.r, s.edge.r, s.vein.r)
            out[o + 1] = ch(s.throat.g, s.body.g, s.edge.g, s.vein.g)
            out[o + 2] = ch(s.throat.b, s.body.b, s.edge.b, s.vein.b)
            out[o + 3] = 1f
        }
        if (s.stamens == 0) {                       // a daisy has a yellow button instead
            val d = hypot(x, y) / 0.27f
            if (d < 1f) { val l = 0.80f + 0.25f * sqrt(1f - d * d) + 0.10f * (hash(col / 5, row / 5, 8) - 0.5f); out[o] = clamp01(0.93f * l); out[o + 1] = clamp01(0.78f * l); out[o + 2] = clamp01(0.42f * l); out[o + 3] = 1f }
        }
        if (hypot(x - cx, y - cy) < 0.36f) for (t in tubes) {
            val ex = t.bx - t.ax; val ey = t.by - t.ay
            val q = clamp01(((x - t.ax) * ex + (y - t.ay) * ey) / (ex * ex + ey * ey))
            val nx = x - t.ax - ex * q; val ny = y - t.ay - ey * q
            val rad = lerp(t.r0, t.r1, q); val d = hypot(nx, ny)
            // shadow on the petal, down and right
            val sd = hypot(nx - 0.016f, ny - 0.022f)
            if (out[o + 3] > 0f && d >= rad && sd < rad * 1.9f) { val f = 1f - 0.30f * (1f - sd / (rad * 1.9f)); out[o] *= f; out[o + 1] *= f; out[o + 2] *= f }
            if (d < rad) {
                val e = d / rad; val nz = sqrt(1f - e * e)
                val l = clamp01((nx / rad) * lx + (ny / rad) * ly + nz * lz)
                val spec = l.pow(14f) * 0.45f
                val f = 0.42f + 0.72f * l
                out[o] = clamp01(t.c.r * f + spec); out[o + 1] = clamp01(t.c.g * f + spec); out[o + 2] = clamp01(t.c.b * f + spec * 0.8f); out[o + 3] = 1f
                height[k] = 0.70f
            }
        }
    }

    // halve it
    val small = FloatArray(n * n * 4); val near = IntArray(n * n); val px = IntArray(n * n)
    for (row in 0 until n) for (col in 0 until n) {
        val d = (row * n + col) * 4
        var z = 0f
        for (a in 0..1) for (b in 0..1) {
            val q = (row * 2 + a) * m + col * 2 + b
            for (c in 0..3) small[d + c] += out[q * 4 + c] * 0.25f
            z += height[q] * 0.25f
        }
        px[row * n + col] = pack(small, d)
        val cloud = 0.05f * noise(col * 7f / n, row * 7f / n, s.seed + 71)
        val x = col * 2f / n - 1f; val y = row * 2f / n - 1f
        val lean = if (s.fused > 0.5f) -0.30f * x + 0.10f * y else 0.26f * x + 0.14f * y
        near[row * n + col] = (clamp01(z * 0.86f + cloud + lean) * 255f).roundToInt() shl 24
    }
    val sharp = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)
    val relief = Bitmap.createBitmap(near, n, n, Bitmap.Config.ARGB_8888)
    return GardenBloom(sharp, relief, blurred(small, n, 112, 0.075f), blurred(small, n, 80, 0.150f))
}

private fun pack(f: FloatArray, d: Int): Int {
    val a = f[d + 3]
    if (a <= 0.002f) return 0
    fun c(v: Float) = (clamp01(v / a) * 255f).roundToInt()
    return ((clamp01(a) * 255f).roundToInt() shl 24) or (c(f[d]) shl 16) or (c(f[d + 1]) shl 8) or c(f[d + 2])
}

/** A small blurred copy with room for the blur around it. [sigma] in flower radii. */
private fun blurred(src: FloatArray, n: Int, size: Int, sigma: Float): Bitmap {
    var a = FloatArray(size * size * 4)
    val ratio = SoftReach / SharpReach * n / size    // source pixels per target pixel
    val taps = max(1, ratio.roundToInt())
    for (row in 0 until size) for (col in 0 until size) {
        val d = (row * size + col) * 4
        for (i in 0 until taps) for (j in 0 until taps) {
            val sx = ((col + (i + 0.5f) / taps - size / 2f) * ratio + n / 2f).toInt(); val sy = ((row + (j + 0.5f) / taps - size / 2f) * ratio + n / 2f).toInt()
            if (sx !in 0 until n || sy !in 0 until n) continue
            for (c in 0..3) a[d + c] += src[(sy * n + sx) * 4 + c] / (taps * taps)
        }
    }
    val sg = sigma * size / (2f * SoftReach)
    val rad = (sg * 3f).roundToInt()
    val g = FloatArray(rad + 1) { exp(-it * it / (2f * sg * sg)) }
    val sum = g[0] + 2f * g.drop(1).sum()
    for (pass in 0..1) {
        val b = FloatArray(a.size)
        for (row in 0 until size) for (col in 0 until size) for (c in 0..3) {
            var v = 0f
            for (i in -rad..rad) {
                val x = if (pass == 0) col + i else col; val y = if (pass == 0) row else row + i
                if (x in 0 until size && y in 0 until size) v += a[(y * size + x) * 4 + c] * g[abs(i)]
            }
            b[(row * size + col) * 4 + c] = v / sum
        }
        a = b
    }
    return Bitmap.createBitmap(IntArray(size * size) { pack(a, it * 4) }, size, size, Bitmap.Config.ARGB_8888)
}

// ---------- grass ----------

/** One blade, growing up from the bottom middle; the lower part melts away like in tall grass. */
private fun paintBlade(seed: Int, lean: Float): Bitmap {
    val w = 96; val h = 200
    val px = IntArray(w * h)
    for (row in 0 until h) for (col in 0 until w) {
        var a = 0f; var lum = 0f
        for (q in 0..3) {
            val x = (col + 0.25f + 0.5f * (q and 1)) / w - 0.5f; val t = 1f - (row + 0.25f + 0.5f * (q shr 1)) / h
            val mid = lean * t * t * 0.42f + 0.02f * sin(t * 5f + seed)
            val half = 0.050f * (1f - t).pow(0.62f) * (0.55f + 0.45f * smooth(0f, 0.35f, t))
            val v = (x - mid) / max(half, 0.0005f)
            if (abs(v) < 1f) { a += 0.25f; lum += 0.25f * (0.62f + 0.38f * smooth(-0.9f, 0.5f, -v) + (if (abs(v) < 0.14f) -0.10f else 0f) + 0.25f * t) }
        }
        if (a > 0f) {
            val t = 1f - row / h.toFloat(); val l = lum / a
            val alpha = a * smooth(0.10f, 0.62f, t)
            px[row * w + col] = ((alpha * 255).roundToInt() shl 24) or ((clamp01(0.60f * l) * 255).roundToInt() shl 16) or ((clamp01(0.74f * l) * 255).roundToInt() shl 8) or (clamp01(0.24f * l) * 255).roundToInt()
        }
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

// ---------- the five times of day ----------

/** [sky]: 4 columns x 6 rows. [left] / [right]: the light on flowers at each side. */
private class GardenMood(val sky: List<Int>, val left: GardenRgb, val right: GardenRgb, val leaf: GardenRgb, val rays: Float, val ray: Int, val haze: Float, val motes: Float)

private val Moods = listOf(
    GardenMood( // morning
        listOf(
            0x7CA7D6, 0x7FAADA, 0x86AEDD, 0x77A2D6, 0x94BAE2, 0xA6C6E6, 0xA2C0E4, 0x9BBDE4, 0xAACAE9, 0xC4D9EC, 0xB9D0EA, 0xA9C4E4,
            0xC2D4E8, 0xD3E0EE, 0xC0D0E0, 0xCADAEA, 0xCEDBE7, 0xC5D6DC, 0xB7C9CC, 0xCBD7E7, 0x9FB5A8, 0x8FA79A, 0x93AB98, 0xA9BDB4,
        ), GardenRgb(1f, 1f, 1f), GardenRgb(0.97f, 0.98f, 1f), GardenRgb(0.86f, 1f, 0.95f), 0.42f, 0xFFFFFF, 0.90f, 0.7f,
    ),
    GardenMood( // afternoon: high sun, clear sky, fresh green below
        listOf(
            0x4F93DA, 0x5C9DE0, 0x6BA8E6, 0x5597DC, 0x6FAEE6, 0x8CC0EC, 0x93C4EE, 0x78B2E6, 0x93C6EC, 0xBBDCF2, 0xB4D8F0, 0x97C5EA,
            0xB5D8E8, 0xD6EAEC, 0xC4E0E0, 0xB0D3E0, 0xA8CCAE, 0xAFD0A0, 0x9CC596, 0x9AC2A6, 0x6FA254, 0x7BAA55, 0x6DA04E, 0x639A56,
        ), GardenRgb(1f, 0.995f, 0.96f), GardenRgb(1f, 1f, 0.98f), GardenRgb(1f, 1f, 0.85f), 0.34f, 0xFFFBE8, 1f, 0.5f,
    ),
    GardenMood( // golden hour
        listOf(
            0xF6E6B4, 0xD9B27E, 0xA69A95, 0x6B7B8E, 0xEBC588, 0xCFB08A, 0xA9A59C, 0x7F93A2, 0xEBC384, 0xD3B683, 0xA3A890, 0x778D98,
            0xDDB478, 0xB0A577, 0x869C80, 0x6F9088, 0x8A8A50, 0x7F8F58, 0x5F8258, 0x4E6B45, 0x45601F, 0x54681F, 0x4E6A22, 0x2F5020,
        ), GardenRgb(1f, 0.95f, 0.72f), GardenRgb(0.97f, 0.92f, 0.88f), GardenRgb(1f, 1f, 0.75f), 0.55f, 0xFFE9B0, 1f, 1f,
    ),
    GardenMood( // dusk
        listOf(
            0xC4938F, 0xA97787, 0x6B5A85, 0x575587, 0xD28F8D, 0xB5829A, 0x7F70A0, 0x68659A, 0xDB9592, 0xB489A4, 0x8E7CA8, 0x767095,
            0xD29A9C, 0xA585A0, 0x8F7FA3, 0x857AA0, 0x8F7290, 0x8A7490, 0x7F7092, 0x766884, 0x54504F, 0x5C5648, 0x5A5245, 0x565058,
        ), GardenRgb(1f, 0.90f, 0.85f), GardenRgb(0.87f, 0.82f, 0.92f), GardenRgb(0.80f, 0.78f, 0.62f), 0.26f, 0xFFC0B0, 1f, 0.6f,
    ),
    GardenMood( // night
        listOf(
            0x262C46, 0x1A1D34, 0x0E1020, 0x080811, 0x232841, 0x161A30, 0x101226, 0x0B0A19, 0x1D2036, 0x14172A, 0x0D0F22, 0x0A0A18,
            0x161A2E, 0x121424, 0x0E1020, 0x0A0B18, 0x10121F, 0x0D0F1A, 0x0A0C14, 0x07070F, 0x07080A, 0x090F0E, 0x0A0F0C, 0x05070B,
        ), GardenRgb(0.76f, 0.77f, 0.84f), GardenRgb(0.60f, 0.62f, 0.72f), GardenRgb(0.36f, 0.50f, 0.36f), 0.07f, 0xA8B8FF, 1f, 0.9f,
    ),
)

private fun paintSky(m: GardenMood): Bitmap {
    val w = 108; val h = 144
    val colors = m.sky.map { GardenRgb(it) }
    val px = IntArray(w * h)
    for (row in 0 until h) for (col in 0 until w) {
        val gx = col / (w - 1f) * 3f; val gy = row / (h - 1f) * 5f
        // a soft weight for every colour of the grid, so no grid lines show
        var r = 0f; var g = 0f; var b = 0f; var t = 0f
        for (i in 0..5) for (j in 0..3) {
            val k = exp(-((gx - j).pow(2) + (gy - i).pow(2)) / 0.62f); val c = colors[i * 4 + j]
            r += c.r * k; g += c.g * k; b += c.b * k; t += k
        }
        val dither = (hash(col, row, 3) - 0.5f) / 255f
        fun c(v: Float) = (clamp01(v / t + dither) * 255f).roundToInt()
        px[row * w + col] = (255 shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
    return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
}

/** White picture whose opacity is [f] (x and y from -1 to 1). */
private fun paintLight(w: Int, h: Int, f: (Float, Float) -> Float): Bitmap = Bitmap.createBitmap(
    IntArray(w * h) { i -> (((clamp01(f(((i % w) + 0.5f) / w * 2f - 1f, ((i / w) + 0.5f) / h * 2f - 1f)) * 255f).roundToInt()) shl 24) or 0xFFFFFF },
    w, h, Bitmap.Config.ARGB_8888,
)

// ---------- everything painted, once per app start ----------

private class GardenArt(val blooms: List<GardenBloom>, val blades: List<Bitmap>, val skies: List<Bitmap>, val ray: Bitmap, val mote: Bitmap)

private object GardenStudio {
    private var job: CompletableDeferred<GardenArt>? = null
    @Volatile var ready: GardenArt? = null

    @Synchronized
    fun start(): CompletableDeferred<GardenArt> = job ?: CompletableDeferred<GardenArt>().also { d ->
        job = d
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            runCatching {
                val blooms = Species5.mapIndexed { i, s -> async { paintBloom(s, intArrayOf(380, 360, 180, 400, 160)[i]) } }
                val blades = listOf(0.9f, -0.7f, 0.35f).mapIndexed { i, l -> async { paintBlade(i + 1, l) } }
                val skies = Moods.map { async { paintSky(it) } }
                val ray = paintLight(64, 96) { x, y -> exp(-(x / 0.36f).pow(2)) * (1f - smooth(-0.9f, 1f, y)) * smooth(1f, 0.5f, abs(x)) * smooth(-1f, -0.8f, y) }
                val mote = paintLight(32, 32) { x, y -> val r = hypot(x, y); (exp(-(r / 0.16f).pow(2)) + 0.30f * exp(-(r / 0.42f).pow(2))) * smooth(1f, 0.7f, r) }
                GardenArt(blooms.awaitAll(), blades.awaitAll(), skies.awaitAll(), ray, mote)
            }.onSuccess { ready = it; d.complete(it) }.onFailure { d.completeExceptionally(it) }
        }
    }
}

/** Paint the garden ahead of time, e.g. during the splash. Returns at once. */
internal fun warmDetoxGarden() { GardenStudio.start() }

// ---------- where everything stands ----------

/**
 * [x], [y]: place on the cover (0..1); [r]: radius as part of the width; [turn] in degrees.
 * [touch]: how much of the flower touches the glass (0 = none, all blurred; 1 = almost all sharp).
 */
private class GardenPlant(val kind: Int, val x: Float, val y: Float, val r: Float, val turn: Float, val touch: Float, val far: Boolean = false, val alpha: Float = 1f)

private val Plants = listOf(
    // far away
    GardenPlant(2, 0.36f, 0.46f, 0.095f, 10f, 0f, true, 0.60f), GardenPlant(2, 0.55f, 0.58f, 0.120f, 60f, 0f, true, 0.55f),
    GardenPlant(4, 0.44f, 0.12f, 0.080f, 0f, 0f, true, 0.45f), GardenPlant(2, 0.96f, 0.30f, 0.110f, 20f, 0f, true, 0.80f),
    GardenPlant(4, 0.90f, 0.57f, 0.130f, 30f, 0f, true, 0.55f), GardenPlant(2, 0.47f, 0.76f, 0.130f, 45f, 0f, true, 0.60f),
    GardenPlant(4, 0.08f, 0.62f, 0.110f, 30f, 0f, true, 0.55f), GardenPlant(3, 0.62f, 0.80f, 0.130f, 45f, 0f, true, 0.50f),
    // behind the glass
    GardenPlant(4, 0.575f, 0.375f, 0.115f, 12f, 0.02f), GardenPlant(1, 0.835f, 0.420f, 0.185f, 170f, 0.26f),
    GardenPlant(2, 0.900f, 0.190f, 0.080f, 30f, 0.34f), GardenPlant(4, 0.80f, 0.085f, 0.055f, 0f, 0.05f),
    GardenPlant(3, 0.80f, 0.665f, 0.215f, 0f, 0.30f), GardenPlant(3, 0.175f, 0.750f, 0.165f, 172f, 0.34f),
    // close to it
    GardenPlant(0, 0.725f, 0.215f, 0.150f, 118f, 0.38f), GardenPlant(0, 0.350f, 0.230f, 0.175f, 40f, 0.46f),
    GardenPlant(0, 0.105f, 0.405f, 0.195f, -8f, 0.50f), GardenPlant(1, 0.300f, 0.540f, 0.160f, 14f, 0.50f),
    GardenPlant(2, 0.690f, 0.520f, 0.062f, 80f, 0.56f), GardenPlant(2, 0.335f, 0.705f, 0.066f, 15f, 0.60f),
)

private class GardenBlade(val kind: Int, val x: Float, val y: Float, val size: Float, val turn: Float, val glow: Float)

private val Grass = List(30) { i ->
    GardenBlade(i % 3, (i + 0.8f * hash(i, 1, 9)) / 30f, 0.90f + 0.10f * hash(i, 2, 9), 0.13f + 0.13f * hash(i, 3, 9), -20f + 40f * hash(i, 4, 9), 0.7f + 0.45f * hash(i, 5, 9))
}

// ---------- drawing ----------

private class GardenPainter(private val art: GardenArt) {
    private val soft = Paint(Paint.FILTER_BITMAP_FLAG); private val sharp = Paint(Paint.FILTER_BITMAP_FLAG)
    private val mask = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val layer = Paint(); private val light = Paint(Paint.FILTER_BITMAP_FLAG)
    private val box = RectF(); private val wide = RectF();
    private val matrix = FloatArray(20)
    private var tintedFor = -1f
    private val tints = arrayOfNulls<LightingColorFilter>(Plants.size)
    private val leafTints = arrayOfNulls<LightingColorFilter>(Grass.size)

    private fun wind(t: Float, x: Float, y: Float): Float {
        val p = t - x * 1.5f - y * 0.5f                        // the breeze comes from the left
        val gust = 0.62f + 0.38f * sin(p * 0.37f + 1f)
        return gust * (0.72f * sin(p * 1.30f) + 0.28f * sin(p * 2.45f + 1.3f))
    }

    private fun light(r: Float, g: Float, b: Float): LightingColorFilter {
        fun c(v: Float) = (clamp01(v) * 255f).roundToInt()
        return LightingColorFilter((c(r) shl 16) or (c(g) shl 8) or c(b), 0)
    }

    /** [f]: 0 = the light of [from], 1 = the light of [to]. */
    fun draw(c: android.graphics.Canvas, w: Float, h: Float, t: Float, from: Int, to: Int, f: Float, bloom: Float) {
        val a = Moods[from]; val b = Moods[to]
        val key = from * 100f + to * 10f + f
        if (tintedFor != key) {
            tintedFor = key
            Plants.forEachIndexed { k, p ->
                val x = smooth(0.05f, 0.85f, p.x)
                fun m(s: (GardenRgb) -> Float) = lerp(lerp(s(a.left), s(a.right), x), lerp(s(b.left), s(b.right), x), f)
                tints[k] = light(m { it.r }, m { it.g }, m { it.b })
            }
            Grass.forEachIndexed { k, g -> leafTints[k] = light(lerp(a.leaf.r, b.leaf.r, f) * g.glow, lerp(a.leaf.g, b.leaf.g, f) * g.glow, lerp(a.leaf.b, b.leaf.b, f) * g.glow) }
        }

        // sky
        box.set(0f, 0f, w, h)
        light.colorFilter = null; light.alpha = 255
        c.drawBitmap(art.skies[from], null, box, light)
        if (f > 0f) { light.alpha = (f * 255f).roundToInt(); c.drawBitmap(art.skies[to], null, box, light) }

        // sun rays from the top left
        val rays = lerp(a.rays, b.rays, f)
        light.colorFilter = LightingColorFilter(if (f < 0.5f) a.ray else b.ray, 0)
        for (k in 0..3) {
            val s = 0.5f + 0.5f * sin(t * (0.23f + 0.07f * k) + k * 1.9f)
            light.alpha = (clamp01(rays * (0.22f + 0.45f * s)) * 255f).roundToInt()
            c.save(); c.translate(w * (-0.14f + 0.23f * k), -h * 0.14f); c.rotate(-33f + 5f * k + 1.5f * sin(t * 0.17f + k))
            val rw = w * (0.17f + 0.09f * (k % 2)); box.set(-rw, 0f, rw, h * (0.95f - 0.08f * k)); c.drawBitmap(art.ray, null, box, light); c.restore()
        }

        val haze = lerp(a.haze, b.haze, f)
        Plants.forEachIndexed { k, p ->
            val open = smooth(k * 0.030f, k * 0.030f + 0.42f, bloom)
            if (open <= 0f) return@forEachIndexed
            val art = art.blooms[p.kind]
            val swing = wind(t * WindSpeed, p.x, p.y) * WindReach
            val reach = if (p.far) 0.010f else 0.018f
            val near = sin(t * WindSpeed * 0.62f + k * 1.7f)     // slowly to the glass and back
            val r = p.r * w * (1f + 0.022f * near) * lerp(0.86f, 1f, open)
            c.save()
            c.translate(p.x * w + swing * reach * w, p.y * h + (abs(swing) * 0.004f + 0.005f * sin(t * 0.9f + k)) * w)
            c.rotate(p.turn + swing * (if (p.far) 2f else 4.2f))
            c.scale(1f - 0.030f * swing, 1f + 0.012f * swing)
            val tint = tints[k]
            soft.colorFilter = tint
            soft.alpha = (p.alpha * open * haze * 255f).roundToInt()
            wide.set(-r * SoftReach, -r * SoftReach, r * SoftReach, r * SoftReach)
            c.drawBitmap(if (p.far || p.touch < 0.1f) art.far else art.soft, null, wide, soft)
            if (p.touch >= 0.1f) {
                val touch = p.touch + 0.13f * near + 0.06f * swing
                val gain = 6.5f
                matrix.fill(0f); matrix[18] = gain; matrix[19] = 255f * (0.5f - gain * (1f - touch))
                mask.colorFilter = ColorMatrixColorFilter(matrix)
                sharp.colorFilter = tint
                box.set(-r * SharpReach, -r * SharpReach, r * SharpReach, r * SharpReach)
                layer.alpha = (open * 255f).roundToInt()
                c.saveLayer(box, layer)
                c.drawBitmap(art.sharp, null, box, sharp)
                c.drawBitmap(art.relief, null, box, mask)
                c.restore()
            }
            c.restore()
        }

        soft.alpha = 255
        Grass.forEachIndexed { k, g ->
            val s = wind(t * WindSpeed * 1.15f, g.x, 1f) * WindReach
            val bh = g.size * w * smooth(0f, 0.7f, bloom); val bw = bh * 0.48f
            c.save(); c.translate(g.x * w, g.y * h); c.rotate(g.turn + s * 7f)
            box.set(-bw / 2f, -bh, bw / 2f, 0f)
            soft.colorFilter = leafTints[k]
            c.drawBitmap(art.blades[g.kind], null, box, soft)
            c.restore()
        }

        // pollen in the light
        val motes = lerp(a.motes, b.motes, f) * bloom
        light.colorFilter = LightingColorFilter(if (f < 0.5f) a.ray else b.ray, 0)
        for (k in 0 until 16) {
            val u = hash(k, 1, 77); val v = hash(k, 2, 77)
            val p = t * (0.012f + 0.014f * hash(k, 3, 77)) + u * 5f
            val x = (p - floor(p)) * 1.1f - 0.05f
            val y = v * 0.85f + 0.03f * sin(t * 0.5f + k * 2f)
            val glow = (0.5f + 0.5f * sin(t * (0.6f + 0.5f * u) + k * 2.4f)) * motes
            light.alpha = (clamp01(glow * 0.75f) * 255f).roundToInt()
            val r = w * (0.009f + 0.012f * v)
            box.set(x * w - r, y * h - r, x * w + r, y * h + r)
            c.drawBitmap(art.mote, null, box, light)
        }
    }
}

/**
 * The living garden. It shows the user's own time of day (morning, afternoon, golden hour, dusk, night)
 * and melts into the next one when that hour comes. A tap previews the next; then it returns by itself.
 *
 * [active] is read on every frame: return false while it cannot be seen, and it rests.
 */
@Composable
fun DetoxGarden(modifier: Modifier = Modifier, active: () -> Boolean = { true }) {
    val view = LocalView.current
    val art by produceState(GardenStudio.ready) { if (value == null) value = runCatching { GardenStudio.start().await() }.getOrNull() }
    val painter = remember(art) { art?.let { GardenPainter(it) } }
    val time = remember { mutableFloatStateOf(0f) }
    val bloom = remember { mutableFloatStateOf(0f) }
    val light = remember { GardenClock(moodNow()) }
    val run by rememberUpdatedState(active)

    LaunchedEffect(painter) {
        if (painter == null) return@LaunchedEffect
        snapshotFlow { run() }.collectLatest { on ->
            if (!on) return@collectLatest
            light.check()                               // back on screen: is it still the same time of day?
            var last = withFrameNanos { it }
            while (isActive) withFrameNanos { now ->
                val gap = (now - last) / 1e9f; last = now
                if (gap > 1f) light.check()             // the app was in the background
                val dt = gap.coerceIn(0f, 0.05f)
                time.floatValue += dt
                if (bloom.floatValue < 1f) bloom.floatValue = min(1f, bloom.floatValue + dt / 1.6f)
                light.step(dt)
            }
        }
    }

    Spacer(
        modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures { if (light.preview()) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
            }
            .graphicsLayer { }          // its own layer: only this picture is redrawn, not the page
            .drawBehind {
                val t = time.floatValue; val b = bloom.floatValue; val f = light.blend.floatValue
                val p = painter ?: return@drawBehind
                drawIntoCanvas { p.draw(it.nativeCanvas, size.width, size.height, t, light.from, light.to, smooth(0f, 1f, f), b) }
            },
    )
}

/** Decides which light the garden is in, and melts from one to the other. */
private class GardenClock(start: Int) {
    var from = start; private set
    var to = start; private set
    val blend = mutableFloatStateOf(0f)
    private var real = start
    private var previewLeft = 0f
    private var sinceCheck = 0f

    fun check() { sinceCheck = 0f; real = moodNow() }

    /** Shows the next time of day for a moment. False while it is still changing. */
    fun preview(): Boolean {
        if (from != to) return false
        to = (from + 1) % Moods.size
        previewLeft = PreviewHold
        return true
    }

    fun step(dt: Float) {
        sinceCheck += dt
        if (sinceCheck > 5f) check()
        if (from != to) {
            val next = blend.floatValue + dt / MoodChange
            if (next >= 1f) { from = to; blend.floatValue = 0f } else blend.floatValue = next
        } else if (previewLeft > 0f) {
            previewLeft -= dt
        } else if (from != real) {
            to = real
        }
    }
}
