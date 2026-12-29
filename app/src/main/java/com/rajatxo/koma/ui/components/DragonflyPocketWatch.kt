package com.rajatxo.koma.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Antique pocket watch, seen from the front: petal cage over a gold dragonfly, clockwork and
 * teal jewels, with crown and bow. No chain, transparent background.
 *
 *     DragonflyPocketWatch(watchWidth = maxWidth * 0.72f)
 *
 * The relief is rendered by plain Kotlin on background threads and shown by Compose, so it
 * needs no GPU shader and works on every Android version Compose supports. The first time, a
 * rough preview appears and then sharpens. The result is saved in the app's cache.
 *
 * On Android 13+ a very small AGSL effect adds a light sweep. If it is missing or fails to
 * compile, the watch is simply shown without it.
 *
 * @param watchWidth overall width; the height follows (about 1.35 times the width)
 * @param polish the animated light sweep on Android 13+
 * @param maxPixels upper limit for the rendered width; lower = faster first render
 */
@Composable
fun DragonflyPocketWatch(
    modifier: Modifier = Modifier,
    watchWidth: Dp,
    polish: Boolean = true,
    maxPixels: Int = 900,
) {
    val context = LocalContext.current.applicationContext
    val pixels = with(LocalDensity.current) { watchWidth.roundToPx() }.coerceIn(64, max(64, maxPixels))
    val image by produceState<ImageBitmap?>(null, pixels) {
        DragonflyCache.load(context, pixels) { value = it }
    }
    val lit = if (polish && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Modifier.lightSweep()
    } else {
        Modifier
    }
    Spacer(
        modifier.width(watchWidth).aspectRatio(DragonflyRenderer.ASPECT).then(lit).drawBehind {
            image?.let {
                drawImage(
                    image = it,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.High,
                )
            }
        }
    )
}

// ---------- Optional AGSL polish ----------

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.lightSweep(): Modifier {
    val shader = remember { runCatching { RuntimeShader(SWEEP_AGSL) }.getOrNull() } ?: return this
    val time by rememberInfiniteTransition(label = "watch").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    return graphicsLayer {
        shader.setFloatUniform("uSize", size.width, size.height)
        shader.setFloatUniform("uTime", time)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

private const val SWEEP_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uTime;

half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a < 0.01) { return c; }
    float2 q = p / uSize;
    float at = (q.x * 0.8 + q.y * 0.6) - (uTime * 2.6 - 0.6);
    float band = exp(-at * at * 70.0);
    float lum = dot(float3(c.rgb), float3(0.3, 0.6, 0.1));
    float3 add = float3(1.0, 0.86, 0.62) * band * (0.10 * lum + 0.75 * lum * lum);
    return half4(min(c.rgb + half3(add), half3(c.a)), c.a);
}
"""

// ---------- Rendering once, then reusing ----------

private object DragonflyCache {
    private const val VERSION = 1   // raise this after changing the geometry or materials
    private var key = ""
    private var last: ImageBitmap? = null

    suspend fun load(context: Context, px: Int, show: (ImageBitmap) -> Unit) {
        val name = "dragonfly_v${VERSION}_$px.png"
        last?.takeIf { key == name }?.let { show(it); return }

        val file = File(context.cacheDir, name)
        val saved = withContext(Dispatchers.IO) {
            if (file.exists()) runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull() else null
        }
        if (saved != null) {
            keep(name, saved.asImageBitmap(), show)
            return
        }

        val small = max(48, px / 4)
        show(bitmap(DragonflyRenderer.render(small, smooth = false), small).asImageBitmap())
        val full = bitmap(DragonflyRenderer.render(px, smooth = true), px)
        keep(name, full.asImageBitmap(), show)
        withContext(Dispatchers.IO) {
            runCatching {
                val part = File(context.cacheDir, "$name.part")
                part.outputStream().use { full.compress(Bitmap.CompressFormat.PNG, 100, it) }
                part.renameTo(file)
            }
        }
    }

    private fun keep(name: String, image: ImageBitmap, show: (ImageBitmap) -> Unit) {
        key = name
        last = image
        show(image)
    }

    private fun bitmap(argb: IntArray, px: Int): Bitmap =
        Bitmap.createBitmap(argb, px, argb.size / px, Bitmap.Config.ARGB_8888)
}

// ---------- Software relief renderer (no Android or GPU dependencies) ----------

internal object DragonflyRenderer {
    private const val VIEW_W = 2.14f
    private const val VIEW_H = 2.90f
    const val ASPECT = VIEW_W / VIEW_H

    /** Returns px * height colours, ARGB, transparent outside the watch. */
    suspend fun render(px: Int, smooth: Boolean): IntArray = withContext(Dispatchers.Default) {
        val high = (px / ASPECT).roundToInt()
        val step = VIEW_W / px
        fun wx(x: Float) = x * step - VIEW_W / 2f
        fun wy(y: Float) = 0.375f + VIEW_H / 2f - y * step

        val first = FloatArray(px * high * 4)
        rows(high) { relief, y ->
            for (x in 0 until px) relief.sample(wx(x + 0.5f), wy(y + 0.5f), first, (y * px + x) * 4)
        }
        val out = IntArray(px * high)
        rows(high) { relief, y ->
            val c = FloatArray(4)
            for (x in 0 until px) {
                val i = (y * px + x) * 4
                if (smooth && isEdge(first, px, high, x, y)) {
                    // Extra samples only where neighbouring pixels differ.
                    var r = 0f; var g = 0f; var b = 0f; var a = 0f
                    for (k in 0 until 4) {
                        relief.sample(wx(x + (k + 0.5f) / 4f), wy(y + JITTER[k]), c, 0)
                        r += c[0]; g += c[1]; b += c[2]; a += c[3]
                    }
                    out[y * px + x] = pack(r / 4, g / 4, b / 4, a / 4)
                } else {
                    out[y * px + x] = pack(first[i], first[i + 1], first[i + 2], first[i + 3])
                }
            }
        }
        out
    }

    private val JITTER = floatArrayOf(0.375f, 0.875f, 0.125f, 0.625f)

    private suspend fun rows(count: Int, work: (Relief, Int) -> Unit) = coroutineScope {
        val next = AtomicInteger(0)
        repeat(Runtime.getRuntime().availableProcessors().coerceIn(1, 8)) {
            launch {
                val relief = Relief()
                while (true) {
                    val y = next.getAndIncrement()
                    if (y >= count) break
                    ensureActive()
                    work(relief, y)
                }
            }
        }
    }

    private fun isEdge(c: FloatArray, w: Int, h: Int, x: Int, y: Int): Boolean {
        val i = (y * w + x) * 4
        return (x > 0 && differs(c, i, i - 4)) || (x < w - 1 && differs(c, i, i + 4)) ||
            (y > 0 && differs(c, i, i - w * 4)) || (y < h - 1 && differs(c, i, i + w * 4))
    }

    private fun differs(c: FloatArray, i: Int, j: Int) =
        abs(c[i] - c[j]) + abs(c[i + 1] - c[j + 1]) + abs(c[i + 2] - c[j + 2]) + abs(c[i + 3] - c[j + 3]) > 0.18f

    private fun pack(r: Float, g: Float, b: Float, a: Float): Int {
        if (a <= 0.002f) return 0
        fun byte(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (byte(a) shl 24) or (byte(r / a) shl 16) or (byte(g / a) shl 8) or byte(b / a)
    }
}

private const val TAU = 6.2831855f
private const val NONE = -9f

private fun len(x: Float, y: Float) = sqrt(x * x + y * y)
private fun len(x: Float, y: Float, z: Float) = sqrt(x * x + y * y + z * z)
private fun clamp01(x: Float) = if (x < 0f) 0f else if (x > 1f) 1f else x
private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun smooth(a: Float, b: Float, x: Float): Float {
    val t = clamp01((x - a) / (b - a))
    return t * t * (3f - 2f * t)
}
/** Offset to the nearest of n evenly spaced angles. */
private fun wrap(x: Float, n: Float): Float {
    val t = x * n / TAU + 0.5f
    return (t - floor(t) - 0.5f) * TAU / n
}
private fun fract(x: Float) = x - floor(x)
/** Quarter-round: 0 at the edge, 1 once w inside it. */
private fun round(d: Float, w: Float): Float {
    val t = 1f - clamp01(d / w)
    return sqrt(max(1f - t * t, 0f))
}
/** A soft-walled groove or ridge of half width w around d = 0. */
private fun line(d: Float, w: Float) = smooth(w * 1.5f, w * 0.5f, abs(d))

private const val BRONZE = 1
private const val GOLD = 2
private const val BRASS = 3
private const val STEEL = 4
private const val JEWEL = 5
private const val PLATE = 6

private class Gear(
    val x: Float, val y: Float, val r: Float, val teeth: Int, val spokes: Int,
    val z: Float, val metal: Int, val turn: Float,
)

// The movement behind the dragonfly, back to front
private val GEARS = arrayOf(
    Gear(-0.27f, 0.33f, 0.210f, 40, 5, 0.040f, BRASS, 0.2f),
    Gear(-0.40f, 0.12f, 0.150f, 30, 4, 0.022f, STEEL, 0.5f),
    Gear(-0.12f, 0.52f, 0.120f, 24, 4, 0.024f, STEEL, 0.1f),
    Gear(0.27f, 0.47f, 0.140f, 26, 5, 0.050f, STEEL, 0.4f),
    Gear(0.33f, 0.29f, 0.115f, 22, 6, 0.070f, BRASS, 0.0f),
    Gear(0.12f, 0.24f, 0.160f, 34, 4, 0.026f, BRASS, 0.7f),
    Gear(0.17f, -0.24f, 0.170f, 36, 5, 0.044f, BRASS, 0.3f),
    Gear(0.36f, -0.36f, 0.150f, 28, 4, 0.028f, STEEL, 0.9f),
    Gear(-0.08f, -0.30f, 0.130f, 26, 6, 0.034f, STEEL, 0.6f),
    Gear(-0.29f, -0.28f, 0.200f, 44, 3, 0.030f, BRASS, 0.2f),
    Gear(0.62f, 0.05f, 0.150f, 30, 5, 0.036f, BRASS, 0.1f),
    Gear(-0.64f, -0.06f, 0.140f, 28, 5, 0.040f, BRASS, 0.8f),
    Gear(0.02f, -0.62f, 0.150f, 30, 5, 0.030f, STEEL, 0.4f),
    Gear(-0.30f, -0.63f, 0.170f, 34, 6, 0.036f, BRASS, 0.2f),
    Gear(0.30f, -0.66f, 0.150f, 30, 5, 0.044f, BRASS, 0.6f),
    Gear(-0.30f, 0.66f, 0.150f, 32, 4, 0.034f, BRASS, 0.4f),
    Gear(0.55f, 0.42f, 0.130f, 26, 4, 0.030f, BRASS, 0.3f),
    Gear(-0.55f, 0.46f, 0.140f, 28, 5, 0.028f, STEEL, 0.5f),
    Gear(-0.02f, 0.39f, 0.112f, 30, 0, 0.082f, GOLD, 0.0f),
)

// Screws: x, y, radius, slot angle
private val SCREWS = floatArrayOf(
    0.42f, 0.10f, 0.034f, 0.6f, -0.05f, -0.40f, 0.030f, 2.1f, 0.40f, -0.14f, 0.030f, 1.2f,
    -0.25f, -0.08f, 0.026f, 0.2f, 0.02f, 0.66f, 0.030f, 1.0f, -0.60f, 0.24f, 0.028f, 2.6f, 0.56f, -0.22f, 0.030f, 0.4f,
)

// Key light, upper left
private const val LX = -0.4983f
private const val LY = 0.5980f
private const val LZ = 0.6279f

/** The whole watch as a height above the back plate. Holds scratch values: one per thread. */
private class Relief {
    private var metal = 0     // material of the last height() call
    private var nx = 0f; private var ny = 0f; private var nz = 1f
    private var wr = 0f; private var wg = 0f; private var wb = 0f

    private fun spiral(x: Float, y: Float, size: Float): Float {
        val s = size / 10f
        val a = atan2(y, x)
        val q = len(x, y)
        val k = floor((q / s - a) / TAU + 0.5f).coerceIn(0f, 1f)
        return max(abs(q - s * (a + TAU * k)), q - size)
    }

    // ----- Case -----

    /** Engraved rim: spoked rosettes joined by scrolls, between two raised borders. */
    private fun rim(q: Float, a: Float): Float {
        val t = ((q - 0.900f) / 0.112f).coerceIn(-1f, 1f)
        var h = 0.185f + 0.115f * sqrt(1f - t * t * 0.96f)
        val across = q - 0.900f
        if (abs(across) < 0.062f) {
            var cut = 0f
            val u = wrap(a, 18f) * q
            val e = len(u, across)
            if (e < 0.062f) {
                val b = atan2(across, u)
                cut = max(line(e - 0.052f, 0.0045f), line(e - 0.020f, 0.0035f))
                if (e in 0.020f..0.052f) cut = max(cut, line(wrap(b, 12f) * e, 0.0034f))
                h += 0.007f * round(0.056f - e, 0.012f)
            } else {
                val v = wrap(a + TAU / 36f, 18f) * q
                val side = if (v < 0f) -1f else 1f
                val curl = spiral(abs(v) - 0.036f, across * side, 0.036f)
                cut = max(line(curl, 0.0042f), line(across * side + 0.032f - abs(v) * 0.5f, 0.0036f) * smooth(0.09f, 0.06f, abs(v)))
                cut = max(cut, line(len(v, across * side - 0.040f) - 0.010f, 0.0034f))
            }
            h -= 0.013f * cut
        }
        h += 0.012f * line(q - 0.826f, 0.009f) - 0.012f * line(q - 0.841f, 0.0045f)
        h -= 0.012f * line(q - 0.966f, 0.0045f)
        return h
    }

    /** Openwork cover: eight rounded petals around a central ring. */
    private fun cage(x: Float, y: Float, q: Float, a: Float): Float {
        val dome = 0.262f + 0.050f * (1f - q * q)
        val p = wrap(a + TAU / 16f, 8f)
        val u = q * sin(p); val v = q * cos(p)
        // Distance to the petal window: positive = metal
        val petal = max(len(u * 0.96f, v - 0.610f) - 0.196f, 0.556f - q)
        val inner = 0.500f - q
        if (petal < 0f || inner > 0f) return NONE
        val ring = min(q - 0.500f, 0.556f - q)
        var h = dome - 0.075f + 0.010f * round(petal, 0.02f) + 0.004f * line(fract((q - 0.6f) * 28f) - 0.5f, 0.25f)
        // Raised rounded wire following every window
        if (petal < 0.036f && q > 0.53f) h = max(h, dome + 0.026f * sqrt(max(1f - ((petal - 0.018f) / 0.018f).pow(2), 0f)) - 0.006f)
        if (ring > 0f) {
            h = max(h, dome + 0.034f * sqrt(max(1f - ((q - 0.528f) / 0.0285f).pow(2), 0f)))
            h -= 0.007f * line(q - 0.514f, 0.003f)
        }
        return h
    }

    /** Crown, collar, neck and bow. */
    private fun top(x: Float, y: Float): Float {
        var h = NONE
        // Bow: a flattened ring with a beaded outer edge
        val ex = x / 0.375f; val ey = (y - 1.455f) / 0.255f
        val e = len(ex, ey)
        val grad = len(ex / 0.375f, ey / 0.255f) / max(e, 1e-4f)
        val d = (e - 1f) / max(grad, 1e-4f)
        if (abs(d) < 0.075f) {
            val b = atan2(ey, ex)
            val t = d / 0.056f
            if (abs(t) < 1f) h = 0.060f + 0.056f * sqrt(1f - t * t) - 0.006f * line(d - 0.020f, 0.004f) - 0.006f * line(d + 0.024f, 0.004f)
            val bead = len(wrap(b, 44f) * 0.34f, d - 0.052f)
            if (bead < 0.020f) h = max(h, 0.066f + sqrt(0.0004f - bead * bead))
            if (abs(d) < 0.017f && h > 0f) h -= 0.006f * line(fract(b * 22f / TAU + d * 12f) - 0.5f, 0.12f)
        }
        val ax = abs(x)
        // Neck and foot
        val neck = 0.085f + 0.085f * smooth(1.075f, 1.00f, y) + 0.018f * line(y - 1.115f, 0.014f)
        if (y in 0.93f..1.22f && ax < neck) h = max(h, 0.09f + sqrt(neck * neck - x * x))
        // Domed collar with turned lines
        val c = (y - 1.262f) / 0.092f
        if (abs(c) < 1f) {
            val w = 0.215f * sqrt(1f - c * c * abs(c)) * (1f - 0.18f * c)
            if (ax < w) h = max(h, 0.10f + 0.9f * sqrt(w * w - x * x) - 0.007f * line(y - 1.285f, 0.005f) - 0.007f * line(y - 1.225f, 0.005f))
        }
        // Ribbed onion crown
        val k = (y - 1.415f) / 0.088f
        if (abs(k) < 1f) {
            val w = 0.112f * (1f - k * k * k * k).pow(0.6f)
            if (ax < w) {
                val phi = kotlin.math.asin((x / w).coerceIn(-1f, 1f))
                val rib = 0.5f + 0.5f * cos(phi * 18f)
                h = max(h, 0.12f + sqrt(w * w - x * x) + 0.014f * rib * smooth(1f, 0.75f, abs(k)))
            }
        }
        return h
    }

    // ----- Dragonfly -----

    private fun wing(x: Float, y: Float, rx: Float, ry: Float, tx: Float, ty: Float, wide: Float): Float {
        if (abs(y - mix(ry, ty, clamp01((x - rx) / (tx - rx)))) > wide * 1.35f) return NONE
        val lx = tx - rx; val ly = ty - ry
        val l = len(lx, ly)
        val px = x - rx; val py = y - ry
        val s = (px * lx + py * ly) / (l * l)
        if (s <= 0f || s >= 1f) return NONE
        var t = (py * lx - px * ly) / l
        t -= 0.030f * sin(s * 3.1f)                                   // gentle sweep
        val w = wide * (0.22f + 0.78f * smooth(0f, 0.62f, s)) * sqrt(1f - s.pow(7))
        val inside = w - abs(t)
        if (inside <= 0f) return NONE
        val v = t / w
        var h = 0.128f + 0.034f * s + 0.012f * (1f - v * v)
        // Veins: long ribs that fan out, joined by staggered cross veins
        val fan = v * 3.5f + 0.5f + 0.35f * sin(s * 5f)
        val row = floor(fan)
        val rib = line((fract(fan) - 0.5f) * 0f + min(fract(fan), 1f - fract(fan)) * w / 3.5f, 0.0036f)
        val cells = s * l * 31f + 0.37f * row + 0.9f * sin(row * 7f + s * 9f) + 1.1f * abs(v) + 0.5f * (fract(fan) - 0.5f) * sin(row * 3f + floor(s * 14f) * 2.4f)
        val cross = line(min(fract(cells), 1f - fract(cells)) / 31f, 0.0022f)
        h += 0.0085f * max(rib, 0.75f * cross)
        h += 0.010f * line(inside - 0.007f, 0.007f)
        if (s in 0.80f..0.88f && v > 0.62f) h += 0.008f                // the dark spot near each tip
        return h
    }

    private fun dragonfly(x: Float, y: Float): Float {
        val ax = abs(x)
        if (ax > 0.80f || y > 0.42f || y < -0.72f) return NONE
        var h = max(
            wing(ax, y, 0.020f, 0.095f, 0.785f, 0.245f, 0.118f),
            wing(ax, y, 0.020f, 0.035f, 0.715f, -0.235f, 0.130f) - 0.012f,
        )
        // Segmented tail
        if (y < 0f && y > -0.69f) {
            val s = -y / 0.69f
            val w = (0.036f - 0.012f * smooth(0f, 0.5f, s) + 0.010f * smooth(0.70f, 0.88f, s)) * sqrt(1f - s.pow(24))
            val seg = fract(s * 9f)
            val ww = w * (1f - 0.16f * line(min(seg, 1f - seg), 0.08f))
            if (ax < ww) h = max(h, 0.150f + 1.1f * sqrt(ww * ww - x * x) - 0.006f * line(min(seg, 1f - seg), 0.07f) + 0.003f * line(x, 0.004f))
        }
        // Thorax, with a ridge and side plates
        val tq = len(x / 0.074f, (y - 0.065f) / 0.115f)
        if (tq < 1f) h = max(h, 0.155f + 0.078f * sqrt(1f - tq * tq) - 0.008f * line(ax - 0.026f - 0.10f * abs(y - 0.07f), 0.0045f) - 0.006f * line(y - 0.115f + ax * 0.5f, 0.004f))
        // Head and eyes
        val hq = len(x / 0.050f, (y - 0.205f) / 0.040f)
        if (hq < 1f) h = max(h, 0.160f + 0.050f * sqrt(1f - hq * hq))
        val eye = len(ax - 0.040f, y - 0.222f) / 0.033f
        if (eye < 1f) h = max(h, 0.165f + 0.040f * sqrt(1f - eye * eye))
        return h
    }

    // ----- Movement -----

    private fun gear(g: Gear, x: Float, y: Float): Float {
        val px = x - g.x; val py = y - g.y
        val q = len(px, py)
        if (q > g.r * 1.06f) return NONE
        val a = atan2(py, px) + g.turn
        val tooth = g.r * (1f + 0.055f * (1.8f * cos(a * g.teeth)).coerceIn(-1f, 1f)) - 0.004f
        if (q > tooth) return NONE
        val band = g.r * 0.74f
        val hub = g.r * 0.26f
        val d: Float = if (q > band) {
            min(tooth - q, q - band)
        } else if (q < hub) {
            hub - q
        } else if (g.spokes > 0) {
            g.r * 0.075f - abs(wrap(a, g.spokes.toFloat())) * q
        } else {
            -1f
        }
        if (d < 0f) return NONE
        var h = g.z + 0.010f * round(d, 0.008f)
        if (q > band) h -= 0.004f * line(q - g.r * 0.85f, 0.004f)
        if (q < hub) h += 0.018f * sqrt(max(1f - (q / (hub * 0.55f)).pow(2), 0f))
        return h
    }

    private fun jewel(x: Float, y: Float, cx: Float, cy: Float, rad: Float, z: Float): Float {
        val px = x - cx; val py = y - cy
        val q = len(px, py)
        if (q > rad * 1.42f) return NONE
        if (q > rad) { metal = GOLD; return z + 0.022f * round(min(q - rad, rad * 1.42f - q), rad * 0.2f) }
        metal = JEWEL
        val a = atan2(py, px)
        val f = q * cos(wrap(a, 8f))
        val k = q * cos(wrap(a + TAU / 16f, 8f))
        return z + min(rad * 0.62f, min((rad - f) * 1.15f, (rad * 1.12f - k) * 0.80f))
    }

    private fun movement(x: Float, y: Float): Float {
        metal = PLATE
        // Plate with bridges cut at different levels
        val b1 = len(x - 0.55f, y + 0.55f) - 0.52f
        val b2 = len(x + 0.62f, y - 0.10f) - 0.40f
        // Fine striped finish
        var h = 0.0035f * abs(fract((x * 0.8f + y * 0.6f) * 13f) - 0.5f) * 2f
        if (b1 < 0f) h += 0.016f * round(-b1, 0.012f)
        if (b2 < 0f) h += 0.012f * round(-b2, 0.012f)
        for (g in GEARS) {
            if (abs(x - g.x) > g.r * 1.06f || abs(y - g.y) > g.r * 1.06f) continue
            val z = gear(g, x, y)
            if (z > h) { h = z; metal = g.metal }
        }
        var i = 0
        while (i < SCREWS.size) {
            val px = x - SCREWS[i]; val py = y - SCREWS[i + 1]; val rad = SCREWS[i + 2]
            val q = len(px, py)
            if (q < rad) {
                val slot = line(px * sin(SCREWS[i + 3]) - py * cos(SCREWS[i + 3]), 0.005f)
                val z = 0.060f + 0.014f * round(rad - q, 0.014f) - 0.014f * slot
                if (z > h) { h = z; metal = STEEL }
            }
            i += 4
        }
        // Coiled hairspring round the lower jewel
        val sx = x + 0.29f; val sy = y + 0.28f
        val sq = len(sx, sy)
        if (sq in 0.062f..0.140f) {
            val t = fract(sq / 0.0155f - atan2(sy, sx) / TAU)
            val z = 0.052f + 0.010f * line(t - 0.5f, 0.22f)
            if (abs(t - 0.5f) < 0.30f && z > h) { h = z; metal = STEEL }
        }
        val keep = metal
        val j = max(jewelAt(x, y, -0.02f, 0.39f, 0.046f, 0.092f), jewelAt(x, y, -0.29f, -0.28f, 0.044f, 0.062f))
        if (j > h) { h = j } else metal = keep
        return h
    }

    private fun jewelAt(x: Float, y: Float, cx: Float, cy: Float, rad: Float, z: Float): Float =
        if (abs(x - cx) > 0.07f || abs(y - cy) > 0.07f) NONE else jewel(x, y, cx, cy, rad, z)

    /** Topmost surface at a point, or NONE outside the watch; also sets [metal]. */
    private fun height(x: Float, y: Float): Float {
        metal = BRONZE
        val q = len(x, y)
        var h = NONE
        if (y > 0.92f) h = top(x, y)
        // Hinge knuckles at the bottom
        if (y < -0.97f && abs(x) < 0.17f) {
            val t = (y + 1.000f) / 0.040f
            if (abs(t) < 1f) h = 0.10f + 0.040f * sqrt(1f - t * t) - 0.012f * line(wrapFlat(x, 0.085f), 0.005f)
        }
        if (q > 1.03f) return h
        if (q > 0.812f) {
            val a = atan2(x, y)
            // Coin-edged back rim, then the engraved front rim
            val edge = 0.100f + 0.030f * sqrt(max(1f - ((q - 1.000f) / 0.030f).pow(2), 0f)) + 0.010f * cos(a * 150f)
            h = max(h, if (q > 0.970f) edge else NONE)
            if (q < 1.010f) h = max(h, rim(q, a))
            return h
        }
        if (q > 0.499f) {
            h = cage(x, y, q, atan2(x, y))
            if (h > 0f) return h
        }
        val fly = dragonfly(x, y)
        if (fly > 0f) { metal = GOLD; return fly }
        return movement(x, y)
    }

    private fun wrapFlat(x: Float, step: Float) = (fract(x / step) - 0.5f) * step

    // ----- Light -----

    private fun hash(x: Float, y: Float): Float {
        var a = x * 0.1031f; var b = y * 0.1030f; var c = x * 0.0973f
        a -= floor(a); b -= floor(b); c -= floor(c)
        val k = a * (b + 33.33f) + b * (c + 33.33f) + c * (a + 33.33f)
        a += k; b += k; c += k
        return fract((a + b) * c)
    }

    private fun noise(px: Float, py: Float): Float {
        val x = px + 300f; val y = py + 300f
        val ix = floor(x); val iy = floor(y)
        var fx = x - ix; var fy = y - iy
        fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy)
        return mix(mix(hash(ix, iy), hash(ix + 1f, iy), fx), mix(hash(ix, iy + 1f), hash(ix + 1f, iy + 1f), fx), fy)
    }

    /** Daylight room: large window upper left, pale wall, dark corners, small lamp on the right. */
    private fun world(x0: Float, y0: Float, z0: Float) {
        val l = len(x0, y0, z0)
        val x = x0 / l; val y = y0 / l; val z = z0 / l
        val up = smooth(-0.75f, 0.85f, y)
        var v = mix(0.05f, 0.46f, up)
        v += 0.16f * smooth(0.80f, 1.0f, z)
        v *= 1f - 0.62f * smooth(0.20f, 0.05f, abs(y - 0.30f * x + 0.22f)) * smooth(0.98f, 0.80f, z)
        val window = smooth(0.78f, 0.93f, x * -0.55f + y * 0.62f + z * 0.56f)
        val lamp = smooth(0.90f, 0.98f, x * 0.80f + y * 0.10f + z * 0.59f)
        val low = smooth(0.88f, 0.98f, x * 0.15f - y * 0.78f + z * 0.60f)
        wr = v * 1.04f + 2.7f * window + 1.0f * lamp + 0.55f * low
        wg = v * 1.00f + 2.7f * window + 0.9f * lamp + 0.50f * low
        wb = v * 0.92f + 2.6f * window + 0.7f * lamp + 0.40f * low
    }

    /** Writes display-ready r, g, b, a at a point of the watch. */
    fun sample(x: Float, y: Float, out: FloatArray, at: Int) {
        val h = height(x, y)
        if (h < -1f) {
            out[at] = 0f; out[at + 1] = 0f; out[at + 2] = 0f; out[at + 3] = 0f
            return
        }
        val m = metal

        // Slope, limited so that vertical walls stay readable
        val e = 0.0021f
        fun near(ax: Float, ay: Float) = height(ax, ay).let { if (it < -1f) h - 0.01f else it }
        var gx = (near(x + e, y) - near(x - e, y)) / (2f * e)
        var gy = (near(x, y + e) - near(x, y - e)) / (2f * e)
        val steep = len(gx, gy)
        if (steep > 2.4f) { gx *= 2.4f / steep; gy *= 2.4f / steep }

        // Hollows are darker: compare with the surroundings at three scales
        var fineOcc = 0f; var wideOcc = 0f; var crest = 0f
        for (i in 0 until 8) {
            val cx = CX[i]; val cy = CY[i]
            val a = near(x + cx * 0.009f, y + cy * 0.009f) - h
            fineOcc += clamp01(a / 0.012f)
            crest += clamp01(-a / 0.010f)
            val far = if (i % 2 == 0) 0.034f else 0.090f
            val b = near(x + cx * far, y + cy * far) - h
            wideOcc += 2f * clamp01(b / (far * 1.5f))
        }
        val ao = (1f - 0.050f * fineOcc) * (1f - 0.043f * wideOcc)
        val worn = clamp01(crest / 5f)

        // Shadow along the light ray
        var sh = 1f
        var s = 0.006f
        while (s < 0.42f) {
            val ray = h + 0.004f + s * (LZ / 0.7784f)
            if (ray > 0.42f) break
            val gap = ray - height(x + LX / 0.7784f * s, y + LY / 0.7784f * s)
            sh = min(sh, 0.5f + gap / (0.010f + 0.10f * s))
            if (sh <= 0f) break
            s *= 1.22f
        }
        sh = smooth(0f, 1f, sh)

        // Fine surface roughness
        val grain = noise(x * 210f, y * 210f)
        val blot = noise(x * 9f, y * 9f) * 0.6f + noise(x * 31f, y * 31f) * 0.4f
        val rough = if (m == PLATE) 0.05f else 0.09f
        gx += rough * (noise(x * 90f, y * 90f) - 0.5f) * 2f
        gy += rough * (noise(x * 90f + 40f, y * 90f + 17f) - 0.5f) * 2f
        val nl0 = len(gx, gy, 1f)
        nx = -gx / nl0; ny = -gy / nl0; nz = 1f / nl0

        // The eye is close, so flat parts still catch a changing reflection
        val el = len(x * 0.26f, (y - 0.2f) * 0.26f, 1f)
        val vx = -x * 0.26f / el; val vy = -(y - 0.2f) * 0.26f / el; val vz = 1f / el
        val nv = max(nx * vx + ny * vy + nz * vz, 0.02f)
        val rx = 2f * nv * nx - vx; val ry = 2f * nv * ny - vy; val rz = 2f * nv * nz - vz
        world(rx, ry, rz)
        var er = wr * 0.5f; var eg = wg * 0.5f; var eb = wb * 0.5f
        world(rx + 0.35f * nx, ry + 0.35f * ny, rz + 0.35f * nz + 0.1f)
        er += wr * 0.5f; eg += wg * 0.5f; eb += wb * 0.5f

        var fr: Float; var fg: Float; var fb: Float
        when (m) {
            BRONZE -> {
                val w = clamp01(0.10f + 0.42f * smooth(0.36f, 0.72f, blot) + 0.85f * worn - 0.11f * fineOcc - 0.05f * wideOcc)
                fr = mix(0.055f, 0.62f, w); fg = mix(0.045f, 0.50f, w); fb = mix(0.026f, 0.27f, w)
            }
            GOLD -> {
                val w = clamp01(0.55f + 0.35f * blot + 0.35f * worn - 0.11f * fineOcc)
                fr = mix(0.30f, 1.00f, w); fg = mix(0.155f, 0.68f, w); fb = mix(0.025f, 0.20f, w)
            }
            BRASS -> {
                val w = clamp01(0.35f + 0.5f * blot + 0.3f * worn)
                fr = mix(0.20f, 0.82f, w); fg = mix(0.115f, 0.54f, w); fb = mix(0.035f, 0.20f, w)
            }
            STEEL -> {
                val w = clamp01(0.35f + 0.5f * blot + 0.3f * worn)
                fr = mix(0.24f, 0.70f, w); fg = mix(0.22f, 0.66f, w); fb = mix(0.19f, 0.58f, w)
            }
            else -> {
                val w = 0.25f + 0.45f * blot
                fr = mix(0.13f, 0.62f, w); fg = mix(0.082f, 0.42f, w); fb = mix(0.034f, 0.19f, w)
            }
        }
        val k = 0.90f + 0.20f * grain
        fr *= k; fg *= k; fb *= k

        val nl = max(nx * LX + ny * LY + nz * LZ, 0f)
        val hx = LX + vx; val hy = LY + vy; val hz = LZ + vz
        val nh = max((nx * hx + ny * hy + nz * hz) / len(hx, hy, hz), 0f)
        val lit = nl * sh
        val spec = lit * (0.9f * nh.pow(18) + 3.2f * nh.pow(110))
        val open = ao * (0.42f + 0.58f * sh)
        val base = 0.26f * lit + 0.05f * ao
        var r = fr * (er * open * 1.05f + spec * 1.05f + base)
        var g = fg * (eg * open * 1.05f + spec * 1.00f + base)
        var b = fb * (eb * open * 1.05f + spec * 0.90f + base)

        if (m == JEWEL) {
            // Cut stone: each facet passes different amounts of light, brightest away from the lamp
            val facet = hash(floor(nx * 9f) + 20f, floor(ny * 9f) + 50f)
            val back = clamp01(0.5f - 0.9f * (nx * LX + ny * LY)) * (0.35f + 0.9f * facet)
            val glint = 0.10f + 0.90f * (1f - nv).pow(3)
            r = 0.010f + 0.05f * back + er * glint * 0.5f + spec * 1.2f
            g = 0.085f + 0.62f * back + eg * glint * 0.5f + spec * 1.2f
            b = 0.105f + 0.66f * back + eb * glint * 0.5f + spec * 1.2f
        }
        out[at] = tone(r); out[at + 1] = tone(g); out[at + 2] = tone(b); out[at + 3] = 1f
    }

    /** Filmic curve, then display gamma. */
    private fun tone(c: Float): Float {
        val v = max(c, 0f) * 0.95f
        return clamp01((v * (2.51f * v + 0.03f)) / (v * (2.43f * v + 0.59f) + 0.14f)).pow(1f / 2.2f)
    }

    private companion object {
        val CX = FloatArray(8) { cos((it + 0.5f) * TAU / 8f) }
        val CY = FloatArray(8) { sin((it + 0.5f) * TAU / 8f) }
    }
}
