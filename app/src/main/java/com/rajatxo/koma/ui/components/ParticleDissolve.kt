package com.rajatxo.koma.ui.components

/*
 * PARTICLE DISSOLVE
 * -----------------
 * Any composable (a Continue pill, a plain Text, an icon) breaks into tiny white-ish dots that blow away
 * to the right, and the same dots can fly back and rebuild it.
 *
 *   - A front sweeps LEFT -> RIGHT across the content. Whatever is left of the front is already dust.
 *   - Right at the front the dust is a dense cloud, then it thins into a long wind-blown trail.
 *   - The edge of the front is ragged: the last bit of real content turns into pixel-dots before it launches.
 *
 * Reversing = play the same timeline backwards (progress 1 -> 0).
 *
 * TWO ENTRY POINTS
 *   ParticleDissolve(dissolved = ...) { anything }   // wraps ANY composable
 *   ParticleText("Hello", dissolved = ...)           // convenience for plain text
 */

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * true when the screen being shown was reached by going BACK. Pills read this so that they rebuild
 * themselves out of dust instead of just appearing. Provide it once, at the top of your navigation.
 */
val LocalAssembleOnEnter = compositionLocalOf { false }

// ── Tunables (all in "timeline units": 0 = intact, 1 = all dust has finished flying) ──────────────────────
private const val SWEEP = 0.52f      // the front needs this much of the timeline to cross the content
private const val BAND = 0.11f       // ragged edge: real content is cut this far (of its width) ahead of the front
private const val JITTER = 0.10f     // launch-time randomness per particle
private const val MAX_LIFE = 0.44f   // longest flight of one particle
private const val TAU = 6.2831855f

/**
 * Wraps [content]. [dissolved] = false shows it normally, true turns it to dust (and false again rebuilds it).
 *
 * @param startDissolved start fully dust and rebuild on entry (use LocalAssembleOnEnter.current for "came back").
 * @param durationMillis full dissolve (or rebuild) time. 1300 matches the reference video.
 * @param midpoint 0..1. [onMidpoint] fires once, going forward, when progress passes it.
 * @param contentKey change it when the content's look changes (label text etc.) so the picture is retaken.
 * @param maxParticles budget. Text uses ~1 per pixel until the budget; big shapes are sampled coarser.
 * @param glow adds a faint halo to the brightest dots.
 * @param blockTouches eat taps while the content is dust. Off for copy, which never owns a tap.
 */
@Composable
fun ParticleDissolve(
    dissolved: Boolean,
    modifier: Modifier = Modifier,
    startDissolved: Boolean = false,
    durationMillis: Int = 1300,
    midpoint: Float = 0.5f,
    onMidpoint: (() -> Unit)? = null,
    onFinished: (dissolved: Boolean) -> Unit = {},
    contentKey: Any? = null,
    maxParticles: Int = 9000,
    glow: Boolean = true,
    blockTouches: Boolean = true,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val layer = rememberGraphicsLayer()
    val progress = remember { Animatable(if (startDissolved) 1f else 0f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var field by remember { mutableStateOf<ParticleField?>(null) }
    var ready by remember { mutableStateOf(false) } // a capture attempt has finished (success or not)
    val renderer = remember { ParticleRenderer() }
    val latestMidpoint by rememberUpdatedState(onMidpoint)
    val latestFinished by rememberUpdatedState(onFinished)

    // Take the picture the dust is made from. Runs ahead of time so a tap can start instantly.
    LaunchedEffect(boxSize, contentKey) {
        if (boxSize.width == 0 || boxSize.height == 0) return@LaunchedEffect
        ready = false
        delay(100) // let the first layout and any entrance settle
        androidx.compose.runtime.withFrameNanos { }
        androidx.compose.runtime.withFrameNanos { }
        field = try {
            val captured = layer.toImageBitmap().asAndroidBitmap()
            val soft = if (captured.config == Bitmap.Config.HARDWARE) {
                captured.copy(Bitmap.Config.ARGB_8888, false)
            } else captured
            withContext(Dispatchers.Default) { buildField(soft, maxParticles) }
        } catch (e: Exception) {
            null
        }
        ready = true
    }

    LaunchedEffect(dissolved) {
        val target = if (dissolved) 1f else 0f
        if (progress.value == target) return@LaunchedEffect
        snapshotFlow { ready }.first { it }
        var fired = false
        if (field == null) {
            // Capture failed: no dust, but never leave the UI stuck.
            progress.snapTo(target)
        } else {
            val remaining = abs(target - progress.value)
            progress.animateTo(
                target,
                tween((durationMillis * remaining).roundToInt().coerceAtLeast(1), easing = LinearEasing),
            ) {
                if (target == 1f && !fired && value >= midpoint) {
                    fired = true
                    latestMidpoint?.invoke()
                }
            }
        }
        if (target == 1f && !fired) latestMidpoint?.invoke()
        latestFinished(dissolved)
    }

    // While it is dust (or turning into it) the invisible content must not catch taps.
    val blocking by remember { derivedStateOf { progress.value > 0f } }
    val inputBlocker = if (blockTouches && (dissolved || blocking)) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
    } else Modifier

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .then(inputBlocker)
            .drawWithContent {
                // Always record, so the picture can be taken even while the content is hidden.
                layer.record { this@drawWithContent.drawContent() }
                val p = progress.value
                val f = field
                when {
                    p <= 0f -> {
                        layer.alpha = 1f
                        drawLayer(layer)
                    }
                    f == null -> {                      // no particles available: plain fade
                        layer.alpha = 1f - p
                        drawLayer(layer)
                    }
                    else -> {
                        layer.alpha = 1f
                        // Real content only ahead of the ragged edge.
                        val clipX = floor(min(1f, p / SWEEP + BAND) * size.width) // whole pixel: no hairline at the seam
                        if (clipX < size.width) clipRect(left = clipX) { drawLayer(layer) }
                        drawIntoCanvas { renderer.draw(it.nativeCanvas, f, p, density, glow) }
                    }
                }
            },
    ) {
        content()
    }
}

/** Plain text that dissolves into dust and rebuilds itself. Use it anywhere. */
@Composable
fun ParticleText(
    text: String,
    dissolved: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    startDissolved: Boolean = false,
    durationMillis: Int = 1300,
    onFinished: (dissolved: Boolean) -> Unit = {},
) {
    ParticleDissolve(
        dissolved = dissolved,
        modifier = modifier,
        startDissolved = startDissolved,
        durationMillis = durationMillis,
        onFinished = onFinished,
        contentKey = text,
    ) {
        Text(text = text, color = color, style = style)
    }
}

// ── The dust ──────────────────────────────────────────────────────────────────────────────────────────────

/** Every particle's fixed properties, sorted by launch time. Positions are in pixels of the captured picture. */
internal class ParticleField(
    val count: Int,
    val width: Int,
    val height: Int,
    val stride: Int,
    val rx: FloatArray,       // resting x
    val ry: FloatArray,       // resting y
    val u: FloatArray,        // resting x / width
    val launch: FloatArray,   // timeline position where it lets go
    val life: FloatArray,     // flight length (timeline units)
    val alpha: FloatArray,    // alpha of the source pixel (soft edges)
    val bin: IntArray,        // colour bin 0..511
    val binColor: IntArray,   // bin -> exact ARGB
    val rnd: FloatArray,      // 11 random numbers per particle
)

internal fun buildField(bitmap: Bitmap, maxParticles: Int): ParticleField? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val px = IntArray(w * h)
    bitmap.getPixels(px, 0, w, 0, 0, w, h) // straight (non-premultiplied) ARGB

    var covered = 0
    for (p in px) if ((p ushr 24) >= 90) covered++
    if (covered == 0) return null
    val stride = max(1, ceil(sqrt(covered.toFloat() / maxParticles)).toInt())

    fun at(x: Int, y: Int): Int {
        val sx = min(w - 1, x + stride / 2)
        val sy = min(h - 1, y + stride / 2)
        return px[sy * w + sx]
    }

    var n = 0
    run {
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) { if ((at(x, y) ushr 24) >= 90) n++; x += stride }
            y += stride
        }
    }
    if (n == 0) return null

    val rx = FloatArray(n); val ry = FloatArray(n); val u = FloatArray(n)
    val launch = FloatArray(n); val life = FloatArray(n); val alpha = FloatArray(n)
    val bin = IntArray(n); val rnd = FloatArray(n * 11)
    val binColor = IntArray(512)
    val rng = Random(7L)

    var i = 0
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val c = at(x, y)
            val a = c ushr 24
            if (a >= 90) {
                val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
                val q = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
                if (binColor[q] == 0) binColor[q] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                bin[i] = q
                alpha[i] = a / 255f
                for (k in 0 until 11) rnd[i * 11 + k] = rng.nextFloat()
                rx[i] = x + stride / 2f
                ry[i] = y + stride / 2f
                u[i] = rx[i] / w
                val l = max(0f, SWEEP * u[i] + (rnd[i * 11] - 0.5f) * JITTER)
                launch[i] = l
                life[i] = min(0.30f + 0.14f * rnd[i * 11 + 1], 1f - l)
                i++
            }
            x += stride
        }
        y += stride
    }

    // Sort by launch time so the renderer only walks the particles that are active right now.
    val order = (0 until n).sortedBy { launch[it] }.toIntArray()
    fun FloatArray.perm() = FloatArray(n) { this[order[it]] }
    fun IntArray.perm() = IntArray(n) { this[order[it]] }
    val rndSorted = FloatArray(n * 11)
    for (k in 0 until n) System.arraycopy(rnd, order[k] * 11, rndSorted, k * 11, 11)
    return ParticleField(
        count = n, width = w, height = h, stride = stride,
        rx = rx.perm(), ry = ry.perm(), u = u.perm(), launch = launch.perm(), life = life.perm(),
        alpha = alpha.perm(), bin = bin.perm(), binColor = binColor, rnd = rndSorted,
    )
}

/** Draws the dust for one timeline position. One instance per ParticleDissolve, reused every frame. */
internal class ParticleRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var cap = 0
    private var keys = LongArray(0)
    private var xs = FloatArray(0)
    private var ys = FloatArray(0)
    private var pts = FloatArray(0)

    private fun ensure(n: Int) {
        if (cap >= n) return
        cap = n
        keys = LongArray(n); xs = FloatArray(n); ys = FloatArray(n); pts = FloatArray(n * 2)
    }

    private fun lowerBound(a: FloatArray, count: Int, v: Float): Int {
        var lo = 0; var hi = count
        while (lo < hi) { val mid = (lo + hi) ushr 1; if (a[mid] < v) lo = mid + 1 else hi = mid }
        return lo
    }

    fun draw(canvas: android.graphics.Canvas, f: ParticleField, tn: Float, density: Float, glow: Boolean) {
        ensure(f.count)
        val w = f.width.toFloat()
        val h = f.height.toFloat()
        val wind = 0.45f * w + 2.2f * h               // how far the dust can travel (px)
        val base = 0.85f * density                    // a normal dust dot is ~0.85dp
        val stride = f.stride.toFloat()
        val restLimit = tn / SWEEP + BAND             // not-yet-launched dots are shown only this far ahead
        val lastLaunch = tn + SWEEP * BAND + 0.06f

        var n = 0
        var i = lowerBound(f.launch, f.count, tn - MAX_LIFE)
        while (i < f.count) {
            val launch = f.launch[i]
            if (launch > lastLaunch) break
            val a = (tn - launch) / f.life[i]
            if (a > 1f) { i++; continue }
            val ca = f.alpha[i]
            if (a < 0f) {
                // Still attached: draw as a square block so the edge looks like content crumbling.
                if (f.u[i] < restLimit) {
                    val lvl = (ca * 7f).roundToInt()
                    if (lvl > 0) {
                        keys[n] = (((((f.bin[i] shl 3) or lvl) shl 4) or (1 shl 3)).toLong() shl 32) or n.toLong()
                        xs[n] = f.rx[i]; ys[n] = f.ry[i]; n++
                    }
                }
                i++; continue
            }
            val r = i * 11
            val rnd = f.rnd
            val e = 1f - (1f - a).pow(2.2f)
            val burst = 1f - (1f - min(1f, a * 4f)).pow(3)
            val th = TAU * rnd[r + 5]
            val rho = h * 0.22f * rnd[r + 6] * burst
            val x = f.rx[i] +
                wind * (0.18f + 0.82f * rnd[r + 2].pow(1.25f)) * e +
                cos(th) * rho +
                h * 0.05f * sin(TAU * (1.1f * a + rnd[r + 8])) * a
            val y = f.ry[i] -
                h * (0.05f + 0.55f * rnd[r + 3]) * e +
                h * 0.5f * (rnd[r + 4] - 0.5f) * e +
                sin(th) * rho +
                h * 0.08f * sin(TAU * (1.3f * a + rnd[r + 7])) * a
            val twinkle = 0.5f + 0.5f * sin(TAU * (2.5f * a + rnd[r + 9]))
            val al = (1f - a).pow(0.6f) * (0.7f + 0.3f * twinkle) * ca
            val aLvl = (al * 7f).roundToInt()
            if (aLvl > 0) {
                val normal = base * (0.8f + 1.0f * rnd[r + 10] * rnd[r + 10]) * (1f - 0.35f * a)
                val lift = (1f - min(1f, a * 3.5f)).let { it * it }       // starts as big as the block it came from
                val sz = normal + max(0f, stride * 0.9f - normal) * lift
                val sLvl = (((sz / base) - 0.6f) / 0.35f).roundToInt().coerceIn(0, 7)
                keys[n] = (((((f.bin[i] shl 3) or aLvl) shl 4) or sLvl).toLong() shl 32) or n.toLong()
                xs[n] = x; ys[n] = y; n++
            }
            i++
        }
        if (n == 0) return

        java.util.Arrays.sort(keys, 0, n)
        var s = 0
        while (s < n) {
            val k = (keys[s] shr 32).toInt()
            var e = s
            while (e < n && (keys[e] shr 32).toInt() == k) e++
            var m = 0
            for (j in s until e) {
                val idx = (keys[j] and 0xFFFFFFFFL).toInt()
                pts[m++] = xs[idx]; pts[m++] = ys[idx]
            }
            val sLvl = k and 7
            val rest = ((k shr 3) and 1) == 1
            val aLvl = (k shr 4) and 7
            val bin = k shr 7
            val width = if (rest) stride else base * (0.6f + 0.35f * sLvl)
            paint.color = f.binColor[bin]
            paint.strokeCap = if (rest) Paint.Cap.SQUARE else Paint.Cap.ROUND
            if (glow && !rest && aLvl >= 3 && sLvl >= 1) {
                paint.strokeWidth = width * 2.7f
                paint.alpha = ((aLvl / 7f) * 0.14f * 255f).toInt()
                canvas.drawPoints(pts, 0, m, paint)
            }
            paint.strokeWidth = width
            paint.alpha = (aLvl * 255) / 7
            canvas.drawPoints(pts, 0, m, paint)
            s = e
        }
    }
}
