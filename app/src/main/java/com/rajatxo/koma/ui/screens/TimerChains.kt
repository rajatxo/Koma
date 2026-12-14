package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlin.math.*

/*
 * Chains around the watch. Everything is laid out on a 1080-wide design board
 * where the watch centre is (540, 796) and its radius 388, then scaled to the
 * real watch, so the chains always line up with it.
 */

private const val IntroSeconds = 1.2f     // opening animation length
private const val IntroZoom = 0.5f        // how close the camera starts
private const val FrontShadow = 0.28f     // shadow of the nearest chain
private const val SwayAmount = 1f         // slow idle movement of the chains

private class Spec(
    val points: List<Offset>, val size0: Float, val size1: Float, val gain: Float,
    val hook: Boolean = false, val bezier: Boolean = false,
)

private class Layer(val image: ImageBitmap, val left: Float, val top: Float, val width: Float, val height: Float)

class ChainScene internal constructor(
    internal val far: Any, internal val back: Any, internal val hook: Any,
    internal val shadow: Any, internal val front: Any,
    internal val cross: Any, internal val corner: Any, internal val deep: Any,
)

private val builder = CoroutineScope(Dispatchers.Default + SupervisorJob())

@Volatile private var cached: Pair<Float, ChainScene>? = null
private var pending: Pair<Float, Deferred<ChainScene>>? = null

/** One build per size; the warm-up and the page wait on the same job. */
private fun request(radius: Float): Deferred<ChainScene> = synchronized(builder) {
    val ready = cached
    if (ready != null && abs(ready.first - radius) < 1f) return@synchronized CompletableDeferred(ready.second)
    val running = pending
    if (running != null && abs(running.first - radius) < 1f) return@synchronized running.second
    builder.async { buildScene(radius / 388f).also { cached = radius to it } }
        .also { pending = radius to it }
}

/** Call early (e.g. from Home) so the intro starts the moment the tab opens. */
fun warmChains(radius: Float) {
    if (radius > 0f) request(radius)
}

/** Builds the chain images once, off the main thread. */
@Composable
fun rememberChainScene(watchRadius: Float): State<ChainScene?> =
    produceState(cached?.takeIf { abs(it.first - watchRadius) < 1f }?.second, watchRadius) {
        if (value == null && watchRadius > 0f) value = request(watchRadius).await()
    }

/** Seconds since the page opened; starts once the chains are ready. */
@Composable
fun rememberChainTime(ready: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time.floatValue = (it - start) / 1_000_000_000f }
    }
    return time
}

private fun remaining(t: Float): Float {
    val p = (t / IntroSeconds).coerceIn(0f, 1f)
    return (1f - p) * (1f - p) * (1f - p)
}

private fun sway(t: Float, speed: Float, phase: Float = 0f): Float =
    ((t - IntroSeconds * 0.7f) / 1.5f).coerceIn(0f, 1f) * sin(t * speed + phase) * SwayAmount

/** The opening camera move of the watch. It ends completely still. */
fun DrawScope.watchMotion(t: Float, c: Offset, content: DrawScope.() -> Unit) {
    val u = remaining(t)
    withTransform({
        scale(1f + IntroZoom * u, 1f + IntroZoom * u, c)
        rotate(-6f * u, c)
    }, content)
}

private fun DrawScope.layer(item: Any, c: Offset, k: Float, alpha: Float = 1f) {
    val l = item as Layer
    drawImage(
        image = l.image,
        dstOffset = IntOffset((c.x + (l.left - 540f) * k).roundToInt(), (c.y + (l.top - 796f) * k).roundToInt()),
        dstSize = IntSize((l.width * k).roundToInt(), (l.height * k).roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}

private fun DrawScope.fullShift(c: Offset, m: Float): Float = (size.height * 0.5f - c.y) * m

/** Glides the watch, and whatever is fixed to it, to the middle of the screen. */
fun DrawScope.fullMotion(c: Offset, m: Float, content: DrawScope.() -> Unit) {
    val shift = fullShift(c, m)
    withTransform({
        translate(0f, shift)
        scale(1f + 0.08f * m, 1f + 0.08f * m, c)
    }, content)
}

/** Draw before the watch. */
fun DrawScope.chainsBehind(scene: ChainScene?, t: Float, c: Offset, r: Float, m: Float) {
    scene ?: return
    val k = r / 388f
    val u = remaining(t)
    val shift = fullShift(c, m)   // read here: a transform block cannot ask the DrawScope
    withTransform({
        translate(-90f * u * k, (60f * u + 9f * sway(t, 0.45f, 1f)) * k + shift * 0.4f)
        scale(1f + 0.28f * u, 1f + 0.28f * u, c)
        rotate(-4f * u + 0.5f * sway(t, 0.55f), c)
    }) { layer(scene.far, c, k) }
    val full = Offset(c.x, size.height * 0.5f)
    if (m > 0f) {
        withTransform({ translate(0f, 60f * (1f - m) * k + 7f * sway(t, 0.4f) * k) }) { layer(scene.deep, full, k, m) }
        withTransform({
            translate((110f * (1f - m) + 9f * sway(t, 0.45f, 2f)) * k, (80f * (1f - m) + 6f * sway(t, 0.45f, 2f)) * k)
        }) { layer(scene.cross, full, k, m) }
    }
    fullMotion(c, m) {
        withTransform({
            translate(16f * sway(t, 0.5f) * k, -8f * sway(t, 0.5f) * k)
            scale(1f + 0.42f * u, 1f + 0.42f * u, c)
            rotate(10f * u, c)
        }) { layer(scene.back, c, k) }
    }
}

/** Draw after the watch. */
fun DrawScope.chainsFront(scene: ChainScene?, t: Float, c: Offset, r: Float, m: Float) {
    scene ?: return
    val k = r / 388f
    val u = remaining(t)
    val shift = fullShift(c, m)   // read here: a transform block cannot ask the DrawScope
    val hookPoint = Offset(c.x - 94f * k, c.y - 523f * k)
    if (m > 0f) {
        withTransform({
            translate((90f * (1f - m) - 8f * sway(t, 0.6f)) * k, (-90f * (1f - m) + 6f * sway(t, 0.6f)) * k)
        }) { layer(scene.corner, Offset(c.x, size.height * 0.5f), k, m) }
    }
    fullMotion(c, m) {
        watchMotion(t, c) {
            withTransform({ rotate(1.1f * sway(t, 0.7f), hookPoint) }) { layer(scene.hook, c, k) }
        }
    }
    withTransform({ translate(0f, shift * 1.15f) }) {
        withTransform({
            translate((-340f * u + 22f * sway(t, 0.42f)) * k, (170f * u + 10f * sway(t, 0.42f)) * k)
            scale(1f + 0.65f * u, 1f + 0.65f * u, c)
            rotate(-9f * u, c)
        }) {
            withTransform({ translate(-14f * k, 30f * k) }) { layer(scene.shadow, c, k, FrontShadow) }
            layer(scene.front, c, k)
        }
    }
    // the black floor is fixed in TimerScreen now
}

// ---------- building the chains ----------

private fun p(x: Int, y: Int) = Offset(x.toFloat(), y.toFloat())

private fun buildScene(k: Float): ChainScene {
    val far = render(
        listOf(
            Spec(listOf(p(-160, 1090), p(10, 1300), p(150, 1440), p(300, 1470), p(430, 1370), p(520, 1170), p(560, 980)), 1.15f, 1.15f, 0.55f),
            Spec(listOf(p(1240, 830), p(1110, 1080), p(960, 1270), p(820, 1320), p(690, 1210), p(600, 1020), p(550, 880)), 1.15f, 1.15f, 0.55f),
            Spec(listOf(p(-150, 330), p(60, 500), p(190, 640), p(320, 720), p(500, 760)), 0.95f, 0.95f, 0.45f),
        ),
        k * 0.6f,
    )
    val back = render(
        listOf(
            Spec(
                listOf(p(-150, 950), p(30, 865), p(190, 775), p(360, 690), p(590, 585), p(780, 470), p(920, 345), p(1020, 225), p(1110, 100), p(1210, -30)),
                1.2f, 1.2f, 0.68f,
            ),
        ),
        k * 1.35f,
    )
    val hook = render(
        listOf(Spec(listOf(p(-190, -640), p(110, 0), p(250, 290), p(424, 273)), 1.6f, 0.95f, 0.88f, hook = true, bezier = true)),
        k * 1.4f,
    )
    val front = render(
        listOf(Spec(listOf(p(-150, 1062), p(330, 992), p(560, 1262), p(1240, 1535)), 0.95f, 4.3f, 0.86f, bezier = true)),
        k * 1.25f,
    )
    // extra chains that only show in full screen
    val cross = render(
        listOf(Spec(listOf(p(1300, 2090), p(900, 1790), p(520, 1490), p(180, 1240), p(-60, 1040), p(-260, 890)), 1.35f, 1.1f, 0.66f)),
        k * 1.1f,
    )
    val corner = render(
        listOf(Spec(listOf(p(620, -520), p(800, -250), p(960, -80), p(1220, 10)), 1.15f, 1.35f, 0.72f, bezier = true)),
        k * 1.25f,
    )
    val deep = render(
        listOf(
            Spec(listOf(p(-200, 1900), p(150, 1750), p(420, 1960), p(800, 2250), p(1300, 2200)), 1.3f, 1.7f, 0.5f),
            Spec(listOf(p(-200, 2400), p(300, 2180), p(700, 2130), p(1300, 2420)), 1f, 1f, 0.45f),
        ),
        k * 0.6f,
    )
    return ChainScene(
        far = finish(far, k, blurRadius = 12f),
        cross = finish(cross, k),
        corner = finish(corner, k),
        deep = finish(deep, k, blurRadius = 12f),
        back = finish(back, k),
        hook = finish(hook, k, underTitle = true),
        shadow = finish(front, k, blurRadius = 24f, shadow = true),
        front = finish(front, k, nearBlur = true),
    )
}

/** A painted area of the design board. [s] is pixels per design unit. */
private class Sheet(val left: Float, val top: Float, val s: Float, val w: Int, val h: Int) {
    val pixels = IntArray(w * h)
}

private fun path(spec: Spec): List<Offset> {
    val pts = spec.points
    if (spec.bezier) {
        return List(801) { i ->
            val t = i / 800f
            val q = 1 - t
            pts[0] * (q * q * q) + pts[1] * (3 * q * q * t) + pts[2] * (3 * q * t * t) + pts[3] * (t * t * t)
        }
    }
    val all = listOf(pts.first()) + pts + pts.last()
    return (1 until all.size - 2).flatMap { i ->
        val a = all[i - 1]; val b = all[i]; val c = all[i + 1]; val d = all[i + 2]
        List(120) { j ->
            val t = j / 120f
            (b * 2f + (c - a) * t + (a * 2f - b * 5f + c * 4f - d) * (t * t) + (b * 3f - a - c * 3f + d) * (t * t * t)) * 0.5f
        }
    } + pts.last()
}

private fun render(specs: List<Spec>, s: Float): Sheet {
    val paths = specs.map { path(it) }
    var minX = 3000f; var minY = 3000f; var maxX = -3000f; var maxY = -3000f
    paths.forEachIndexed { i, line ->
        line.forEachIndexed { j, q ->
            val m = 40f * (specs[i].size0 + (specs[i].size1 - specs[i].size0) * j / line.size) + 10f
            minX = min(minX, q.x - m); maxX = max(maxX, q.x + m)
            minY = min(minY, q.y - m); maxY = max(maxY, q.y + m)
        }
    }
    if (specs.any { it.hook }) maxX = max(maxX, 490f)
    minX = max(minX, -300f); minY = max(minY, -700f); maxX = min(maxX, 1340f); maxY = min(maxY, 2500f)
    val sheet = Sheet(minX, minY, s, ((maxX - minX) * s).toInt(), ((maxY - minY) * s).toInt())
    val depth = FloatArray(sheet.w * sheet.h) { -1e9f }
    val light = FloatArray(sheet.w * sheet.h)
    var thickness = 11f

    specs.forEachIndexed { n, spec ->
        val line = paths[n]
        val length = FloatArray(line.size)
        for (i in 1 until line.size) length[i] = length[i - 1] + (line[i] - line[i - 1]).getDistance()
        val total = length.last()
        fun at(d: Float): Offset {
            var i = 1
            while (i < line.size - 1 && length[i] < d) i++
            val f = ((d - length[i - 1]) / (length[i] - length[i - 1] + 1e-6f)).coerceIn(0f, 1f)
            return line[i - 1] + (line[i] - line[i - 1]) * f
        }
        if (spec.hook) {
            // the ring's leg hides whatever passes behind it
            for (y in 0 until sheet.h) for (x in 0 until sheet.w) {
                val px = x / s + sheet.left; val py = y / s + sheet.top
                val f = (((px - 441f) * 7f + (py - 248f) * 64f) / (7f * 7f + 64f * 64f)).coerceIn(0f, 1f)
                val d = hypot(px - 441f - f * 7f, py - 248f - f * 64f)
                if (d < 12.5f) depth[y * sheet.w + x] = sqrt(12.5f * 12.5f - d * d) * s
            }
            // round connector looped around the ring
            link(sheet, depth, light, Offset(446f, 273f), 1f, 0f, 90f - 33.4f, 8f, 22f, 7.5f, spec.gain)
        }
        var d = if (spec.hook) total else 0f
        var i = 0
        while (if (spec.hook) d > 0f else d < total) {
            val size = spec.size0 * (spec.size1 / spec.size0).pow(d / total)
            val pitch = 56f * size * (if (spec.hook) 0.95f else 0.985f)
            val from = if (spec.hook) d - pitch else d
            val a = at(from); val b = at(from + pitch)
            val span = (b - a).getDistance()
            if (span > 28f * size) {
                val roll = if (spec.hook) (if (i % 2 == 0) 34f else 116f) else (if (i % 2 == 0) 18f else 108f)
                link(
                    sheet, depth, light, (a + b) * 0.5f, (b.x - a.x) / span, (b.y - a.y) / span, roll,
                    17f * size, 22f * size, 11f * size, spec.gain,
                )
                thickness = max(thickness, 11f * min(size, 2.5f))
            }
            d = if (spec.hook) from else from + pitch
            i++
        }
    }
    colour(sheet, depth, light, (thickness * 0.8f * s).toInt().coerceAtLeast(1), thickness * 1.3f * s)
    return sheet
}

private fun lamp(x: Float, y: Float, z: Float, lx: Float, ly: Float, lz: Float, k: Int, i: Float): Float {
    val d = (x * lx + y * ly + z * lz) / sqrt(lx * lx + ly * ly + lz * lz)
    return if (d > 0f) i * d.pow(k) else 0f
}

/** One stadium-shaped link, a real tube in 3D with a depth test. */
private fun link(
    sheet: Sheet, depth: FloatArray, light: FloatArray, centre: Offset, tx: Float, ty: Float, roll: Float,
    a: Float, b: Float, tube: Float, gain: Float,
) {
    val s = sheet.s
    val cx = (centre.x - sheet.left) * s
    val cy = (centre.y - sheet.top) * s
    val reach = (a + b + tube) * s
    if (cx + reach < 0 || cy + reach < 0 || cx - reach > sheet.w || cy - reach > sheet.h) return
    val cr = cos(roll * PI.toFloat() / 180f)
    val sr = sin(roll * PI.toFloat() / 180f)
    // u is the link's width axis, v is at right angles to the link's plane
    val ux = -ty * cr; val uy = tx * cr; val uz = sr
    val vx = ty * uz; val vy = -tx * uz; val vz = tx * uy - ty * ux
    val around = max(12, (2f * PI.toFloat() * tube * s * 1.35f).toInt())
    val cosine = FloatArray(around) { cos(it * 2f * PI.toFloat() / around) }
    val sine = FloatArray(around) { sin(it * 2f * PI.toFloat() / around) }
    val quarter = PI.toFloat() * b
    val perimeter = 4f * a + 2f * quarter
    val steps = (perimeter * s * 1.35f).toInt()
    for (step in 0 until steps) {
        val q = perimeter * step / steps
        val x: Float; val y: Float; val ox: Float; val oy: Float
        when {
            q < 2 * a -> { x = q - a; y = b; ox = 0f; oy = 1f }
            q < 2 * a + quarter -> {
                val h = PI.toFloat() / 2 - (q - 2 * a) / b
                ox = cos(h); oy = sin(h); x = a + b * ox; y = b * oy
            }
            q < 4 * a + quarter -> { x = a - (q - 2 * a - quarter); y = -b; ox = 0f; oy = -1f }
            else -> {
                val h = -PI.toFloat() / 2 - (q - 4 * a - quarter) / b
                ox = cos(h); oy = sin(h); x = -a + b * ox; y = b * oy
            }
        }
        val lx = x * tx + y * ux; val ly = x * ty + y * uy; val lz = y * uz
        val outX = ox * tx + oy * ux; val outY = ox * ty + oy * uy; val outZ = oy * uz
        for (j in 0 until around) {
            val nz = outZ * cosine[j] + vz * sine[j]
            if (nz < -0.05f) continue
            val nx = outX * cosine[j] + vx * sine[j]
            val ny = outY * cosine[j] + vy * sine[j]
            val px = (cx + (lx + tube * nx) * s).toInt()
            val py = (cy + (ly + tube * ny) * s).toInt()
            if (px < 0 || py < 0 || px >= sheet.w || py >= sheet.h) continue
            val index = py * sheet.w + px
            val z = (lz + tube * nz) * s
            if (z <= depth[index]) continue
            depth[index] = z
            val rx = 2 * nz * nx; val ry = 2 * nz * ny; val rz = 2 * nz * nz - 1
            var l = 0.10f + 0.20f * (-ry).coerceIn(0f, 1f) +
                lamp(rx, ry, rz, 0.6f, -0.65f, 0.45f, 14, 1.15f) +
                lamp(rx, ry, rz, -0.7f, -0.55f, 0.45f, 26, 0.75f) +
                lamp(rx, ry, rz, -0.2f, -0.3f, 0.93f, 90, 0.55f) +
                lamp(rx, ry, rz, 0.1f, 0.95f, 0.25f, 10, 0.38f) +
                lamp(rx, ry, rz, -0.95f, 0.2f, 0.2f, 30, 0.3f)
            l = 1.3f * l / (1f + 0.36f * l)
            light[index] = l.coerceIn(0.004f, 1f) * gain
        }
    }
}

/** Running box blur along both directions. */
private fun blur(data: FloatArray, w: Int, h: Int, radius: Int) {
    val line = FloatArray(max(w, h))
    fun pass(start: Int, stride: Int, n: Int) {
        for (i in 0 until n) line[i] = data[start + i * stride]
        var sum = 0f
        for (i in -radius..radius) sum += line[i.coerceIn(0, n - 1)]
        for (i in 0 until n) {
            data[start + i * stride] = sum / (2 * radius + 1)
            sum += line[min(i + radius + 1, n - 1)] - line[max(i - radius, 0)]
        }
    }
    for (y in 0 until h) pass(y * w, 1, w)
    for (x in 0 until w) pass(x, w, h)
}

/** Contact shadows between links, and the pale green light from the top right. */
private fun colour(sheet: Sheet, depth: FloatArray, light: FloatArray, radius: Int, fall: Float) {
    val w = sheet.w
    val h = sheet.h
    val cover = FloatArray(w * h) { if (light[it] > 0f) 1f else 0f }
    val average = FloatArray(w * h) { if (light[it] > 0f) depth[it] else 0f }
    blur(cover, w, h, radius)
    blur(average, w, h, radius)
    val edge = max(2, (8f * sheet.s).toInt())
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        if (light[i] <= 0f) continue
        val under = ((average[i] / max(cover[i], 0.001f) - depth[i]) / fall).coerceIn(0f, 1f)
        val l = light[i] * (1f - 0.65f * under)
        val sx = x + edge
        val sy = y - edge
        val rim = if (sx >= w || sy < 0 || light[sy * w + sx] <= 0f) 0.4f else 0f
        fun mix(v: Float, mint: Float) = ((1f - (1f - v.coerceIn(0f, 1f)) * (1f - rim * mint)) * 255).toInt()
        sheet.pixels[i] = android.graphics.Color.rgb(
            mix(l * 0.91f, 0.60f), mix(l * 0.98f, 0.95f), mix(l * 1.0f, 0.84f),
        )
    }
}

/** Turns a sheet into an image at screen size, with the optional blur effects. */
private fun finish(
    sheet: Sheet, k: Float, blurRadius: Float = 0f, shadow: Boolean = false, nearBlur: Boolean = false,
    underTitle: Boolean = false,
): Any {
    val widthUnits = sheet.w / sheet.s
    val heightUnits = sheet.h / sheet.s
    // blurred images are stored small, which is cheaper and softer
    val s = if (blurRadius > 0f) k / 4f else k
    val w = max(1, (widthUnits * s).toInt())
    val h = max(1, (heightUnits * s).toInt())
    val source = Bitmap.createBitmap(sheet.pixels, sheet.w, sheet.h, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(w * h)
    Bitmap.createScaledBitmap(source, w, h, true).getPixels(pixels, 0, w, 0, 0, w, h)

    if (blurRadius > 0f || nearBlur || underTitle) {
        val channels = Array(4) { c ->
            FloatArray(w * h) { i ->
                val a = (pixels[i] ushr 24) / 255f
                if (c == 3) a else ((pixels[i] shr (16 - 8 * c)) and 255) / 255f * a
            }
        }
        val radius = max(1, ((if (nearBlur || underTitle) 6f else blurRadius * 0.7f) * s).toInt())
        val soft = channels.map { it.copyOf().also { copy -> repeat(2) { _ -> blur(copy, w, h, radius) } } }
        for (i in 0 until w * h) {
            // only the links closest to the eye drift out of focus
            // 1 near the page title, 0 from a few links further down
            val title = if (underTitle) ((350f - (i / w / s + sheet.top)) / 150f).coerceIn(0f, 1f) else 0f
            val mix = if (underTitle) title else if (nearBlur) ((i % w / s + sheet.left - 690f) / 330f).coerceIn(0f, 1f) else 1f
            fun value(c: Int) = channels[c][i] + (soft[c][i] - channels[c][i]) * mix
            val a = value(3)
            val dim = 1f - 0.55f * title
            fun part(c: Int) = if (shadow || a <= 0f) 0 else (value(c) / a * dim * 255).toInt().coerceIn(0, 255)
            pixels[i] = android.graphics.Color.argb((a * 255).toInt().coerceIn(0, 255), part(0), part(1), part(2))
        }
    }
    val image = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    return Layer(image, sheet.left, sheet.top, widthUnits, heightUnits)
}
