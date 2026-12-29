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
import androidx.compose.foundation.layout.size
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
 * Aged-bronze armillary globe with a sand hourglass inside. No base, transparent background.
 *
 *     ArmillaryHourglass(globeSize = maxWidth * 0.89f)
 *
 * The globe is real 3D geometry, rendered by plain Kotlin on background threads and shown by
 * Compose. It needs no GPU shader, so it works on every Android version Compose supports.
 * The first time, a rough preview appears and then sharpens. The result is saved in the
 * app's cache, so later launches only load it.
 *
 * On Android 13+ a very small AGSL effect adds a light sweep over the metal. If that effect
 * is missing or fails to compile, the globe is simply shown without it.
 *
 * @param globeSize width and height
 * @param yaw turns the globe left or right, in degrees; small angles look best
 * @param pitch looks from higher (positive) or lower (negative), in degrees
 * @param polish the animated light sweep on Android 13+
 * @param maxPixels upper limit for the rendered width; lower = faster first render
 */
@Composable
fun ArmillaryHourglass(
    modifier: Modifier = Modifier,
    globeSize: Dp,
    yaw: Float = 0f,
    pitch: Float = 0f,
    polish: Boolean = true,
    maxPixels: Int = 900,
) {
    val context = LocalContext.current.applicationContext
    val pixels = with(LocalDensity.current) { globeSize.roundToPx() }.coerceIn(64, max(64, maxPixels))
    val image by produceState<ImageBitmap?>(null, pixels, yaw, pitch) {
        GlobeCache.load(context, pixels, yaw, pitch) { value = it }
    }
    val lit = if (polish && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Modifier.lightSweep()
    } else {
        Modifier
    }
    Spacer(
        modifier.size(globeSize).then(lit).drawBehind {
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
    val time by rememberInfiniteTransition(label = "globe").animateFloat(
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

private object GlobeCache {
    private const val VERSION = 1   // raise this after changing the geometry or materials
    private var key = ""
    private var last: ImageBitmap? = null

    suspend fun load(context: Context, px: Int, yaw: Float, pitch: Float, show: (ImageBitmap) -> Unit) {
        val name = "globe_v${VERSION}_${px}_${(yaw * 10).roundToInt()}_${(pitch * 10).roundToInt()}.png"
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
        show(bitmap(GlobeRenderer.render(small, yaw, pitch, smooth = false), small).asImageBitmap())
        val full = bitmap(GlobeRenderer.render(px, yaw, pitch, smooth = true), px)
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
        Bitmap.createBitmap(argb, px, px, Bitmap.Config.ARGB_8888)
}

// ---------- Software 3D renderer (no Android or GPU dependencies) ----------

internal object GlobeRenderer {
    /** Returns px * px colours, ARGB, transparent where nothing was hit. */
    suspend fun render(px: Int, yaw: Float, pitch: Float, smooth: Boolean): IntArray =
        withContext(Dispatchers.Default) {
            val first = FloatArray(px * px * 4)
            rows(px) { tracer, y ->
                tracer.view(yaw, pitch, px)
                for (x in 0 until px) tracer.sample(x + 0.5f, y + 0.5f, first, (y * px + x) * 4)
            }
            val out = IntArray(px * px)
            rows(px) { tracer, y ->
                tracer.view(yaw, pitch, px)
                val c = FloatArray(4)
                for (x in 0 until px) {
                    val i = (y * px + x) * 4
                    if (smooth && isEdge(first, px, x, y)) {
                        // Extra rays only where neighbouring pixels differ.
                        var r = 0f; var g = 0f; var b = 0f; var a = 0f
                        for (k in 0 until 4) {
                            tracer.sample(x + JX[k], y + JY[k], c, 0)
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

    private val JX = floatArrayOf(0.125f, 0.625f, 0.375f, 0.875f)
    private val JY = floatArrayOf(0.375f, 0.125f, 0.875f, 0.625f)

    private suspend fun rows(px: Int, work: (Tracer, Int) -> Unit) = coroutineScope {
        val next = AtomicInteger(0)
        repeat(Runtime.getRuntime().availableProcessors().coerceIn(1, 8)) {
            launch {
                val tracer = Tracer()
                while (true) {
                    val y = next.getAndIncrement()
                    if (y >= px) break
                    ensureActive()
                    work(tracer, y)
                }
            }
        }
    }

    private fun isEdge(c: FloatArray, px: Int, x: Int, y: Int): Boolean {
        val i = (y * px + x) * 4
        return (x > 0 && differs(c, i, i - 4)) || (x < px - 1 && differs(c, i, i + 4)) ||
            (y > 0 && differs(c, i, i - px * 4)) || (y < px - 1 && differs(c, i, i + px * 4))
    }

    private fun differs(c: FloatArray, i: Int, j: Int) =
        abs(c[i] - c[j]) + abs(c[i + 1] - c[j + 1]) + abs(c[i + 2] - c[j + 2]) + abs(c[i + 3] - c[j + 3]) > 0.16f

    private fun pack(r: Float, g: Float, b: Float, a: Float): Int {
        if (a <= 0.002f) return 0
        fun byte(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (byte(a) shl 24) or (byte(r / a) shl 16) or (byte(g / a) shl 8) or byte(b / a)
    }
}

private const val TAU = 6.2831855f

private fun len(x: Float, y: Float) = sqrt(x * x + y * y)
private fun len(x: Float, y: Float, z: Float) = sqrt(x * x + y * y + z * z)
private fun clamp01(x: Float) = if (x < 0f) 0f else if (x > 1f) 1f else x
private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun smooth(a: Float, b: Float, x: Float): Float {
    val t = clamp01((x - a) / (b - a))
    return t * t * (3f - 2f * t)
}
private fun box(x: Float, y: Float, w: Float, h: Float, r: Float): Float {
    val qx = abs(x) - w + r
    val qy = abs(y) - h + r
    return len(max(qx, 0f), max(qy, 0f)) + min(max(qx, qy), 0f) - r
}
/** Offset to the nearest of n evenly spaced angles. */
private fun wrap(x: Float, n: Float): Float {
    val t = x * n / TAU + 0.5f
    return (t - floor(t) - 0.5f) * TAU / n
}

/** A local frame on the sphere: n points outwards, u and v span the surface. */
private class Frame(nx: Float, ny: Float, nz: Float, ux: Float, uy: Float, uz: Float) {
    private val nl = len(nx, ny, nz)
    private val ul = len(ux, uy, uz)
    val nx = nx / nl; val ny = ny / nl; val nz = nz / nl
    val ux = ux / ul; val uy = uy / ul; val uz = uz / ul
    val vx = this.ny * this.uz - this.nz * this.uy
    val vy = this.nz * this.ux - this.nx * this.uz
    val vz = this.nx * this.uy - this.ny * this.ux

    companion object {
        fun facing(nx: Float, ny: Float, nz: Float) = Frame(nx, ny, nz, nz, 0f, -nx)
    }
}

private val HORIZON = Frame(0f, 1f, 0f, 1f, 0f, 0f)
private val MERIDIAN = Frame(0.22f, 0.04f, 0.97f, 0.97f, 0f, -0.22f)
private val ECLIPTIC = Frame(0.654f, 0.600f, 0.458f, 0.600f, -0.654f, 0f)
private val COLURE = Frame(-0.80f, 0.42f, 0.43f, 0.42f, 0.80f, 0f)
private val CURL_A = Frame(-0.70f, -0.42f, 0.58f, 0.58f, 0f, 0.70f)
private val CURL_B = Frame(0.10f, -0.80f, 0.59f, -0.59f, 0f, 0.10f)
private val COGS = Frame.facing(-0.56f, 0.50f, 0.66f)
private val WHEEL = Frame.facing(0.64f, -0.36f, 0.68f)
private val LID_AT = Frame.facing(0.46f, 0.80f, 0.40f)
private val LID = Frame.facing(0.2997f, 0.6594f, 0.6894f)

// Hourglass centre and tilted axis
private const val HCX = 0.02f
private const val HCY = 0.06f
private const val HAX = 0.4472f
private const val HAY = 0.8944f

// Key light
private const val LX = -0.4205f
private const val LY = 0.7209f
private const val LZ = 0.5507f

/** Marches rays through the scene. Holds scratch values, so use one per thread. */
private class Tracer {
    private var sand = false           // material of the last map() call
    private var gr = 0f; private var gy = 0f   // hourglass (radius, height)
    private var nx = 0f; private var ny = 0f; private var nz = 0f
    private var r = 0f; private var g = 0f; private var b = 0f
    private var wr = 0f; private var wg = 0f; private var wb = 0f
    private var ox = 0f; private var oy = 0f; private var oz = 0f
    private var m00 = 1f; private var m01 = 0f; private var m02 = 0f
    private var m11 = 1f; private var m12 = 0f
    private var m20 = 0f; private var m21 = 0f; private var m22 = 1f
    private var half = 1f; private var unit = 1f

    // ----- Shapes -----

    /** A flat strap bent round the sphere, with raised rails, studs and an engraved scale. */
    private fun strap(x: Float, y: Float, z: Float, f: Frame, rad: Float, w: Float, th: Float, ticks: Float): Float {
        val h = x * f.nx + y * f.ny + z * f.nz
        val qx = x - f.nx * h; val qy = y - f.ny * h; val qz = z - f.nz * h
        val q = len(qx, qy, qz)
        var d = box(q - rad, h, th, w, 0.008f)
        if (d < 0.05f) {
            val ang = atan2(qx * f.vx + qy * f.vy + qz * f.vz, qx * f.ux + qy * f.uy + qz * f.uz)
            val rail = box(q - rad, abs(h) - w + 0.010f, th + 0.012f, 0.010f, 0.006f)
            val cut = max(abs(wrap(ang, ticks)) * rad - 0.0045f, abs(h) - w * 0.50f)
            d = max(d, -max(cut, rad + th - 0.010f - q))
            val stud = len(wrap(ang, ticks / 8f) * rad, h, q - rad - th) - 0.018f
            d = min(d, min(rail, stud))
        }
        return d
    }

    /** Distance to a spiral line of about 1.6 turns. */
    private fun spiral(x: Float, y: Float, size: Float): Float {
        val s = size / 10f
        val a = atan2(y, x)
        val q = len(x, y)
        val k = floor((q / s - a) / TAU + 0.5f).coerceIn(0f, 1f)
        return max(abs(q - s * (a + TAU * k)), q - size)
    }

    private fun curl(x: Float, y: Float, z: Float, f: Frame, size: Float): Float {
        val away = len(x - f.nx, y - f.ny, z - f.nz)
        if (away > size + 0.12f) return away - size - 0.05f
        val u = x * f.ux + y * f.uy + z * f.uz
        val v = x * f.vx + y * f.vy + z * f.vz
        val s = max(spiral(u, v, size), 0f)
        return len(s, (len(x, y, z) - 0.99f) * 0.7f) - 0.009f - 0.009f * smooth(0f, size, len(u, v))
    }

    private fun cog(x: Float, y: Float, rad: Float, teeth: Float, deep: Float): Float {
        val q = len(x, y)
        if (abs(q - rad) > 0.05f) return q - rad - deep
        return q - rad - deep * (1.6f * cos(atan2(y, x) * teeth)).coerceIn(-1f, 1f)
    }

    private fun slab(d: Float, z: Float, h: Float) = max(d, abs(z) - h)

    /** Clockwork roundel, upper left. */
    private fun cogs(x: Float, y: Float, z: Float): Float {
        val q = len(x, y)
        var d = box(q, z + 0.020f, 0.265f, 0.016f, 0.006f)
        d = min(d, box(q - 0.262f, z, 0.026f, 0.040f, 0.010f))
        d = min(d, slab(cog(x + 0.075f, y - 0.070f, 0.108f, 18f, 0.008f), z - 0.010f, 0.014f))
        d = min(d, slab(cog(x - 0.100f, y - 0.020f, 0.078f, 14f, 0.008f), z - 0.022f, 0.012f))
        d = min(d, slab(cog(x + 0.005f, y + 0.120f, 0.090f, 16f, 0.008f), z - 0.014f, 0.014f))
        val hub = min(len(x + 0.075f, y - 0.070f), min(len(x - 0.100f, y - 0.020f), len(x + 0.005f, y + 0.120f)))
        d = max(d, -max(abs(hub - 0.044f) - 0.012f, 0.008f - z))
        return min(d, len(max(hub - 0.012f, 0f), z - 0.030f) - 0.014f)
    }

    /** Great toothed wheel, lower right. */
    private fun wheel(x: Float, y: Float, z: Float): Float {
        val q = len(x, y)
        val a = atan2(y, x)
        var d = slab(q - 0.375f - 0.012f * (1.6f * cos(a * 44f)).coerceIn(-1f, 1f), z, 0.022f)
        d = max(d, -max(abs(wrap(a, 36f)) * q - 0.0095f, abs(q - 0.268f) - 0.050f))
        d = min(d, box(q - 0.340f, z - 0.022f, 0.012f, 0.014f, 0.007f))
        d = min(d, box(q - 0.200f, z - 0.022f, 0.012f, 0.018f, 0.007f))
        val petals = max(abs(wrap(a, 12f)) * q - 0.020f, abs(q - 0.140f) - 0.034f)
        d = max(d, -max(petals, 0.004f - z))
        d = min(d, box(q - 0.085f, z - 0.024f, 0.010f, 0.016f, 0.006f))
        return min(d, len(x, y, z - 0.005f) - 0.058f)
    }

    /** Engraved lid on top. */
    private fun lid(x: Float, y: Float, z: Float): Float {
        val q = len(x, y)
        var d = box(q, z, 0.400f, 0.018f, 0.008f)
        d = min(d, box(q - 0.392f, z, 0.022f, 0.036f, 0.012f))
        if (d < 0.06f) {
            val a = atan2(y, x)
            d = min(d, len(wrap(a, 40f) * q, q - 0.345f, z - 0.018f) - 0.013f)
            var line = min(abs(spiral(abs(x) - 0.175f, y, 0.125f)) - 0.007f, abs(q - 0.310f) - 0.005f)
            line = min(line, abs(len(x, abs(y) + 0.10f) - 0.200f) - 0.007f)
            line = min(line, max(abs(wrap(a, 24f)) * q - 0.004f, abs(q - 0.285f) - 0.018f))
            d = max(d, -max(line, 0.007f - z))
            d = min(d, len(x, y, z + 0.012f) - 0.058f)
        }
        return d
    }

    private inline fun disc(
        x: Float, y: Float, z: Float, at: Frame, rad: Float, f: Frame, d: Float, shape: (Float, Float, Float) -> Float,
    ): Float {
        val px = x - at.nx * rad; val py = y - at.ny * rad; val pz = z - at.nz * rad
        return min(
            d,
            shape(
                px * f.ux + py * f.uy + pz * f.uz,
                px * f.vx + py * f.vy + pz * f.vz,
                px * f.nx + py * f.ny + pz * f.nz,
            ),
        )
    }

    private fun toGlass(x: Float, y: Float, z: Float) {
        val px = x - HCX; val py = y - HCY
        gy = px * HAX + py * HAY
        gr = len(px - HAX * gy, py - HAY * gy, z)
    }

    /** Glass outline from the values left by toGlass(). */
    private fun glass(): Float {
        val y = abs(gy)
        val bulb = len(gr, (y - 0.345f) * 0.92f) - 0.295f
        val neck = max(gr - 0.040f, y - 0.30f)
        val h = max(0.13f - abs(bulb - neck), 0f) / 0.13f
        return min(bulb, neck) - h * h * 0.0325f
    }

    private fun hourglassMetal(x: Float, y: Float, z: Float): Float {
        val gl = glass()
        val h = abs(gy)
        var d = box(gr, h - 0.655f, 0.170f, 0.022f, 0.010f)
        d = min(d, box(gr, h - 0.695f, 0.110f, 0.025f, 0.010f))
        d = min(d, max(gr - 0.036f, abs(h - 0.85f) - 0.16f))
        d = min(d, len(gr - 0.062f, gy) - 0.020f)
        if (gl >= 0.10f) return min(d, gl - 0.05f)   // do not step over the vines
        val phi = atan2(z, (x - HCX) * HAY - (y - HCY) * HAX) + 0.25f
        // Mirrored vines weave pointed frames; a curl fills each frame.
        val s = (h - 0.05f) * 8.6f
        val wave = 0.50f * sin(s)
        val lean = gr * 4.3f * cos(s)
        var vine = min(abs(wrap(phi - wave, 5f)), abs(wrap(phi + wave, 5f))) * gr / sqrt(1f + lean * lean)
        val upper = if (h >= 0.36f) 1f else 0f
        vine = min(vine, max(spiral(wrap(phi + TAU / 10f * upper, 5f) * gr, h - 0.26f - 0.23f * upper, 0.080f), 0f))
        val tube = len(vine, gl - 0.020f) - 0.0125f
        return min(d, max(tube, 0.085f - h) * 0.55f)
    }

    private fun sandShape(x: Float, y: Float, z: Float): Float {
        val inside = glass() + 0.022f
        val px = x - HCX; val py = y - HCY
        // Upper bulb: a dip above the neck. Lower bulb: a heap below it.
        val up = max(inside, max(py - 0.335f - 0.22f * len(px - 0.15f, z), -gy + 0.02f))
        val lx = px + 0.13f
        val low = max(inside, max(py + 0.215f + 0.42f * sqrt(lx * lx + z * z + 0.0025f), gy + 0.02f))
        val stream = max(len(px, z) - 0.009f, abs(py + 0.11f) - 0.13f)
        return min(min(up, low), stream) * 0.85f
    }

    /** Distance to the nearest solid surface; also sets [sand]. */
    private fun map(x: Float, y: Float, z: Float): Float {
        sand = false
        val rad = len(x, y, z)
        var d: Float
        if (rad > 0.80f) {
            d = strap(x, y, z, HORIZON, 1.075f, 0.034f, 0.075f, 96f)
            d = min(d, strap(x, y, z, MERIDIAN, 0.985f, 0.062f, 0.030f, 96f))
            d = min(d, strap(x, y, z, ECLIPTIC, 0.960f, 0.088f, 0.024f, 72f))
            d = min(d, strap(x, y, z, COLURE, 0.935f, 0.050f, 0.022f, 72f))
            d = min(d, curl(x, y, z, CURL_A, 0.20f))
            d = min(d, curl(x, y, z, CURL_B, 0.21f))
            var near = len(x - COGS.nx, y - COGS.ny, z - COGS.nz) - 0.30f
            d = if (near > 0.08f) min(d, near) else disc(x, y, z, COGS, 1.015f, COGS, d) { a, b, c -> cogs(a, b, c) }
            near = len(x - WHEEL.nx, y - WHEEL.ny, z - WHEEL.nz) - 0.40f
            d = if (near > 0.08f) min(d, near) else disc(x, y, z, WHEEL, 1.015f, WHEEL, d) { a, b, c -> wheel(a, b, c) }
            near = len(x - LID_AT.nx, y - LID_AT.ny, z - LID_AT.nz) - 0.43f
            d = if (near > 0.08f) min(d, near) else disc(x, y, z, LID_AT, 1.030f, LID, d) { a, b, c -> lid(a, b, c) }
        } else {
            d = 0.88f - rad
        }
        toGlass(x, y, z)
        val cage = max(gr - 0.36f, abs(gy) - 1.02f)
        if (cage >= 0.06f) return min(d, cage)
        d = min(d, hourglassMetal(x, y, z))
        val s = sandShape(x, y, z)
        if (s < d) { sand = true; return s }
        return d
    }

    // ----- Light and materials -----

    private fun hash(x: Float, y: Float, z: Float): Float {
        var a = x * 0.1031f; var b = y * 0.1030f; var c = z * 0.0973f
        a -= floor(a); b -= floor(b); c -= floor(c)
        val k = a * (b + 33.33f) + b * (a + 33.33f) + c * (c + 33.33f)
        a += k; b += k; c += k
        val v = (a + b) * c
        return v - floor(v)
    }

    private fun noise(px: Float, py: Float, pz: Float): Float {
        val x = px + 50f; val y = py + 50f; val z = pz + 50f
        val ix = floor(x); val iy = floor(y); val iz = floor(z)
        var fx = x - ix; var fy = y - iy; var fz = z - iz
        fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy); fz = fz * fz * (3f - 2f * fz)
        val a = mix(hash(ix, iy, iz), hash(ix + 1f, iy, iz), fx)
        val b = mix(hash(ix, iy + 1f, iz), hash(ix + 1f, iy + 1f, iz), fx)
        val c = mix(hash(ix, iy, iz + 1f), hash(ix + 1f, iy, iz + 1f), fx)
        val d = mix(hash(ix, iy + 1f, iz + 1f), hash(ix + 1f, iy + 1f, iz + 1f), fx)
        return mix(mix(a, b, fy), mix(c, d, fy), fz)
    }

    /** Sunlit courtyard reflected by the metal: blue sky, warm walls, dark floor, soft key light. */
    private fun world(x0: Float, y0: Float, z0: Float) {
        val l = len(x0, y0, z0)
        val x = x0 / l; val y = y0 / l; val z = z0 / l
        val sky = smooth(-0.12f, 0.55f, y)
        wr = mix(0.075f, 0.42f, sky); wg = mix(0.050f, 0.58f, sky); wb = mix(0.035f, 0.85f, sky)
        val wall = smooth(-0.28f, -0.02f, y) * smooth(0.42f, 0.10f, y) * 0.85f
        if (wall > 0f) {
            val arch = 0.35f + 0.65f * smooth(-0.25f, 0.45f, sin(atan2(x, z) * 5f + 0.6f))
            wr = mix(wr, 1.25f * arch, wall); wg = mix(wg, 0.98f * arch, wall); wb = mix(wb, 0.66f * arch, wall)
        }
        val key = smooth(0.80f, 0.95f, x * LX + y * LY + z * LZ)
        val rim = smooth(0.88f, 0.97f, x * 0.8992f + y * 0.2498f + z * 0.3597f)
        wr += 3.6f * key + 1.5f * rim; wg += 3.1f * key + 1.5f * rim; wb += 2.4f * key + 1.6f * rim
    }

    private fun normal(x: Float, y: Float, z: Float, e: Float) {
        val a = map(x + e, y - e, z - e)
        val b = map(x - e, y - e, z + e)
        val c = map(x - e, y + e, z - e)
        val d = map(x + e, y + e, z + e)
        setNormal(a - b - c + d, -a - b + c + d, -a + b - c + d)
    }

    private fun setNormal(x: Float, y: Float, z: Float) {
        val l = max(len(x, y, z), 1e-9f)
        nx = x / l; ny = y / l; nz = z / l
    }

    /** Colour of a solid surface point, into r, g, b. */
    private fun shade(x: Float, y: Float, z: Float, dx: Float, dy: Float, dz: Float, isSand: Boolean) {
        normal(x, y, z, 0.0026f)
        val ax = nx; val ay = ny; val az = nz
        var ao = max(0.020f - map(x + ax * 0.020f, y + ay * 0.020f, z + az * 0.020f), 0f) * 14f
        ao += max(0.060f - map(x + ax * 0.060f, y + ay * 0.060f, z + az * 0.060f), 0f) * 6f
        ao += max(0.150f - map(x + ax * 0.150f, y + ay * 0.150f, z + az * 0.150f), 0f) * 2.6f
        ao = (1f - ao).coerceIn(0.06f, 1f)

        val nl = ax * LX + ay * LY + az * LZ
        var sh = 0f
        if (nl > -0.25f) {
            sh = 1f
            var s = 0.02f
            val bx = x + ax * 0.006f; val by = y + ay * 0.006f; val bz = z + az * 0.006f
            for (i in 0 until 22) {
                val d = map(bx + LX * s, by + LY * s, bz + LZ * s)
                sh = min(sh, 14f * d / s)
                s += d.coerceIn(0.015f, 0.14f)
                if (sh < 0.01f || s > 1.9f) break
            }
            sh = clamp01(sh)
        }

        if (isSand) {
            val n = noise(x * 190f, y * 190f, z * 190f)
            val lit = max(nl + 0.25f, 0f) / 1.25f * (0.35f + 0.65f * sh)
            r = mix(0.66f, 0.96f, n) * (lit * 1.45f + 0.24f * ao)
            g = mix(0.50f, 0.82f, n) * (lit * 1.30f + 0.27f * ao)
            b = mix(0.28f, 0.56f, n) * (lit * 1.05f + 0.32f * ao)
            return
        }

        // Aged bronze: dark patina in the hollows, rubbed bright on the edges.
        val grime = noise(x * 5f, y * 5f, z * 5f) * 0.6f + noise(x * 17f, y * 17f, z * 17f) * 0.4f
        val edge = clamp01(1f + map(x - ax * 0.014f, y - ay * 0.014f, z - az * 0.014f) / 0.014f)
        val worn = clamp01(0.14f + 0.80f * smooth(0.36f, 0.74f, grime) - 0.55f * (1f - ao) + 0.9f * edge * edge) * 0.76f
        val fine = 0.86f + 0.28f * noise(x * 70f, y * 70f, z * 70f)
        val fr = mix(0.080f, 0.80f, worn) * fine
        val fg = mix(0.056f, 0.55f, worn) * fine
        val fb = mix(0.038f, 0.29f, worn) * fine

        setNormal(
            ax + 0.10f * (noise(x * 34f, y * 34f, z * 34f) - 0.5f),
            ay + 0.10f * (noise(x * 34f + 9f, y * 34f + 9f, z * 34f + 9f) - 0.5f),
            az + 0.10f * (noise(x * 34f + 21f, y * 34f + 21f, z * 34f + 21f) - 0.5f),
        )
        val dn = dx * nx + dy * ny + dz * nz
        val rx = dx - 2f * dn * nx; val ry = dy - 2f * dn * ny; val rz = dz - 2f * dn * nz
        world(rx, ry, rz)
        var er = wr * 0.55f; var eg = wg * 0.55f; var eb = wb * 0.55f
        world(rx + 0.30f * ax, ry + 0.30f * ay, rz + 0.30f * az)
        er += wr * 0.225f; eg += wg * 0.225f; eb += wb * 0.225f
        world(rx + 0.16f, ry - 0.12f, rz + 0.10f)
        er += wr * 0.225f; eg += wg * 0.225f; eb += wb * 0.225f

        val grazing = 1f - max(-dn, 0f)
        val fres = grazing * grazing * grazing * grazing * grazing * 0.55f
        val sr = fr + (1f - fr) * fres; val sg = fg + (1f - fg) * fres; val sb = fb + (1f - fb) * fres
        val open = ao * mix(0.25f, 1f, smooth(0f, 0.16f, map(x + rx * 0.16f, y + ry * 0.16f, z + rz * 0.16f)))
        val hx = LX - dx; val hy = LY - dy; val hz = LZ - dz
        val nh = max((nx * hx + ny * hy + nz * hz) / len(hx, hy, hz), 0f)
        val sun = max(nl, 0f) * sh
        val spec = sun * (1.5f * nh.pow(26) + 3.5f * nh.pow(160))
        val base = 0.42f * sun + 0.10f * ao
        r = er * sr * open + sr * spec * 1.30f + fr * base * 1.1f
        g = eg * sg * open + sg * spec * 1.15f + fg * base
        b = eb * sb * open + sb * spec * 0.95f + fb * base * 0.9f
    }

    // ----- Camera -----

    fun view(yaw: Float, pitch: Float, px: Int) {
        val a = Math.toRadians(yaw.toDouble()).toFloat()
        val p = Math.toRadians(pitch.toDouble()).toFloat() - 0.11f
        val cy = cos(a); val sy = sin(a); val cx = cos(p); val sx = sin(p)
        m00 = cy; m01 = -sy * sx; m02 = sy * cx
        m11 = cx; m12 = sx
        m20 = -sy; m21 = -cy * sx; m22 = cy * cx
        ox = m02 * CAMERA; oy = m12 * CAMERA; oz = m22 * CAMERA
        half = px / 2f
        unit = px / 2.56f
    }

    /** Traces one ray. Writes display-ready r, g, b, a with colour multiplied by alpha. */
    fun sample(fx: Float, fy: Float, out: FloatArray, at: Int) {
        out[at] = 0f; out[at + 1] = 0f; out[at + 2] = 0f; out[at + 3] = 0f
        val sx = (fx - half) / unit; val sy = (half - fy) / unit
        if (sx * sx + sy * sy > 1.7956f) return
        val l = len(sx, sy, CAMERA)
        val vx = sx / l; val vy = sy / l; val vz = -CAMERA / l
        val dx = m00 * vx + m01 * vy + m02 * vz
        val dy = m11 * vy + m12 * vz
        val dz = m20 * vx + m21 * vy + m22 * vz

        val bq = ox * dx + oy * dy + oz * dz
        val disc = bq * bq - CAMERA * CAMERA + 1.69f
        if (disc < 0f) return
        val start = -bq - sqrt(disc)
        val far = -bq + sqrt(disc)
        var t = start
        var hit = false
        for (i in 0 until 170) {
            val d = map(ox + dx * t, oy + dy * t, oz + dz * t)
            if (d < 0.0010f) { hit = true; break }
            t += d * 0.80f
            if (t > far) break
        }
        r = 0f; g = 0f; b = 0f
        if (hit) shade(ox + dx * t, oy + dy * t, oz + dz * t, dx, dy, dz, sand)

        // Glass, front and back wall, laid over whatever lies behind it.
        var lr = 0f; var lg = 0f; var lb = 0f; var la = 0f
        val end = if (hit) t else far
        var q = start + 0.7f
        var outside = true
        for (i in 0 until 72) {
            val x = ox + dx * q; val y = oy + dy * q; val z = oz + dz * q
            toGlass(x, y, z)
            val raw = glass()
            val d = if (outside) raw else -raw
            if (d < 0.0012f) {
                val e = 0.002f
                toGlass(x + e, y, z); val gx = glass() - raw
                toGlass(x, y + e, z); val gy2 = glass() - raw
                toGlass(x, y, z + e); val gz = glass() - raw
                val side = if (outside) 1f else -1f
                setNormal(gx * side, gy2 * side, gz * side)
                val dn = dx * nx + dy * ny + dz * nz
                val k = 1f - max(-dn, 0f)
                val fr = 0.05f + 0.95f * k * k * k * k
                world(dx - 2f * dn * nx, dy - 2f * dn * ny, dz - 2f * dn * nz)
                val rest = 1f - la
                val dim = rest * if (outside) 1f else 0.6f
                lr += dim * (wr * fr * 0.85f + 0.025f)
                lg += dim * (wg * fr * 0.85f + 0.033f)
                lb += dim * (wb * fr * 0.85f + 0.040f)
                la += rest * (fr * 0.72f + 0.045f).coerceIn(0f, 0.92f) * if (outside) 1f else 0.55f
                q += if (outside) 0.006f else 0.03f
                outside = !outside
            }
            q += max(abs(d) * 0.85f, 0.002f)
            if (q > end) break
        }
        val rest = if (hit) 1f - la else 0f
        val a = la + rest
        if (a <= 0f) return
        out[at] = tone((lr + rest * r) / a) * a
        out[at + 1] = tone((lg + rest * g) / a) * a
        out[at + 2] = tone((lb + rest * b) / a) * a
        out[at + 3] = a
    }

    /** Filmic curve, then display gamma. */
    private fun tone(c: Float): Float {
        val v = max(c, 0f) * 0.92f
        return clamp01((v * (2.51f * v + 0.03f)) / (v * (2.43f * v + 0.59f) + 0.14f)).pow(1f / 2.2f)
    }

    private companion object {
        const val CAMERA = 5.2f
    }
}
