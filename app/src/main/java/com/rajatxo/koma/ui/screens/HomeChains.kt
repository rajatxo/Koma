package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/*
 * The steel chains of the Home page.
 *
 * Every link is a real 3D shape that is ray traced once in plain Kotlin, with reflections, wear,
 * contact shadows between links and a mint rim light. The result is kept as a picture in the
 * app's cache, so later launches only load it. No AGSL and no image assets.
 *
 * All positions are in body radii: (0, 0) is the centre of the clock, 1 is its edge, y points down.
 */

/** The ring on top of a clock that the chain is linked through. An ellipse when rx != ry. */
class ClockRing(val centerY: Float, val rx: Float, val ry: Float, val tube: Float)

/** A finished picture and where it belongs, in body radii. */
class ChainSprite(val image: ImageBitmap, val left: Float, val top: Float, val width: Float, val height: Float)

/** Chains that hang behind the clock: soft ones far away, sharper ones closer. */
class BackChains(val far: ChainSprite, val middle: ChainSprite, val low: ChainSprite)

object HomeChains {
    private const val CacheVersion = 1
    private val lock = Mutex()
    private val memory = object : LinkedHashMap<String, ChainSprite>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ChainSprite>) = size > 6
    }

    /** [r] is the clock's body radius in pixels, [half] how far the chains reach sideways, in radii. */
    suspend fun back(cacheDir: File, r: Float, half: Float): BackChains = BackChains(
        far = sprite(cacheDir, "far", r, half) {
            paint(
                listOf(
                    Strand(listOf(o(-2.4f, 0.55f), o(-1.4f, 1.02f), o(-0.4f, 1.38f), o(0.6f, 1.28f), o(1.4f, 0.72f), o(2.4f, -0.1f)), 1.0f, 1.0f, 0.60f),
                    Strand(listOf(o(-2.4f, -1.15f), o(-1.4f, -0.72f), o(-0.5f, -0.22f), o(0.5f, 0.10f), o(1.4f, 0.12f), o(2.4f, -0.2f)), 0.9f, 0.9f, 0.45f),
                ),
                r, half, null, quality = 0.5f, blurRadii = 0.030f,
            )
        },
        middle = sprite(cacheDir, "middle", r, half) {
            paint(
                listOf(Strand(listOf(o(-2.4f, 0.82f), o(-1.3f, 0.50f), o(-0.3f, 0.02f), o(0.7f, -0.52f), o(1.4f, -0.86f), o(2.4f, -1.25f)), 1.15f, 1.15f, 0.72f)),
                r, half, null, quality = 1f, blurRadii = 0.004f,
            )
        },
        low = sprite(cacheDir, "low", r, half) {
            paint(
                listOf(Strand(listOf(o(-2.4f, 1.02f), o(-1.3f, 1.16f), o(-0.2f, 1.30f), o(0.8f, 1.52f), o(1.5f, 1.82f), o(2.4f, 2.4f)), 1.25f, 2.0f, 0.95f)),
                r, half, null, quality = 1f, blurRadii = 0f,
            )
        },
    )

    /**
     * The chain the clock hangs from. It has to be drawn after the clock: where a link runs behind
     * the ring, the picture is left open, so the ring stays visible and the two really interlock.
     */
    suspend fun hook(cacheDir: File, id: String, ring: ClockRing, r: Float, half: Float): ChainSprite =
        sprite(cacheDir, "hook_$id", r, half) {
            val turn = 14f * PI.toFloat() / 180f
            val x = ring.rx * cos(turn)
            val y = ring.centerY - ring.ry * sin(turn)
            paint(
                listOf(
                    Strand(listOf(o(-x, y), o(-0.80f, y - 0.03f), o(-1.40f, y - 0.33f), o(-2.4f, y - 1.15f)), 1f, 1.22f, 1f, hooked = true),
                    Strand(listOf(o(x, y), o(0.80f, y + 0.01f), o(1.40f, y - 0.29f), o(2.4f, y - 1.15f)), 1f, 1.22f, 1f, hooked = true),
                ),
                r, half, ring, quality = 1f, blurRadii = 0f,
            )
        }

    private suspend fun sprite(cacheDir: File, name: String, r: Float, half: Float, build: suspend () -> ChainSprite) =
        withContext(Dispatchers.Default) {
            val key = "${name}_${r.roundToInt()}_${(half * 100).roundToInt()}"
            // one at a time: each build already uses several cores, and memory stays low
            lock.withLock {
                memory[key] ?: run {
                    val folder = File(cacheDir, "home_chains_v$CacheVersion")
                    val made = load(folder, key) ?: build().also { save(folder, key, it) }
                    memory[key] = made
                    made
                }
            }
        }

    private fun load(folder: File, key: String): ChainSprite? = runCatching {
        val place = File(folder, "$key.txt").readText().split(' ').map { it.toFloat() }
        val bitmap = BitmapFactory.decodeFile(File(folder, "$key.png").path) ?: return null
        ChainSprite(bitmap.asImageBitmap(), place[0], place[1], place[2], place[3])
    }.getOrNull()

    private fun save(folder: File, key: String, s: ChainSprite) {
        runCatching {
            folder.mkdirs()
            val tmp = File(folder, "$key.tmp")
            tmp.outputStream().buffered().use { s.image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (tmp.renameTo(File(folder, "$key.png"))) {
                File(folder, "$key.txt").writeText("${s.left} ${s.top} ${s.width} ${s.height}")
            }
        }
    }
}

// ---------- geometry ----------

private fun o(x: Float, y: Float) = Offset(x, y)

private const val Tube = 0.026f       // half thickness of the steel
private const val HalfWidth = 0.055f  // middle of the link to the middle of its side
private const val HalfStraight = 0.046f

/** [size0] to [size1]: link size along the strand. [gain]: brightness. */
private class Strand(
    val points: List<Offset>, val size0: Float, val size1: Float, val gain: Float, val hooked: Boolean = false,
)

/** One link: t runs along the chain, u across the link, v is at right angles to its plane. */
private class Link(
    val x: Float, val y: Float, val tx: Float, val ty: Float, roll: Float, val size: Float, val gain: Float, val seed: Float,
) {
    val ux = -ty * cos(roll); val uy = tx * cos(roll); val uz = sin(roll)
    val vx = ty * uz; val vy = -tx * uz; val vz = tx * uy - ty * ux
    val tube = Tube * size
    val b = HalfWidth * size
    val a = HalfStraight * size
    val reach = a + b + tube * 1.25f

    fun distance(px: Float, py: Float, pz: Float): Float {
        val dx = px - x; val dy = py - y
        val t = dx * tx + dy * ty
        val u = dx * ux + dy * uy + pz * uz
        val v = dx * vx + dy * vy + pz * vz
        val along = max(abs(t) - a, 0f)
        val c = sqrt(along * along + u * u) - b
        // the weld: a slightly thicker spot in the middle of one side
        val w = t / (0.30f * a)
        val weld = if (u > 0f && w * w < 6f) 0.13f * tube * kotlin.math.exp(-w * w) else 0f
        return sqrt(c * c + v * v) - tube - weld
    }
}

private fun links(strand: Strand, ring: ClockRing?): List<Link> {
    val line = curve(strand.points)
    val along = FloatArray(line.size)
    for (i in 1 until line.size) along[i] = along[i - 1] + (line[i] - line[i - 1]).getDistance()
    val total = along.last()
    var cursor = 1
    fun at(d: Float): Offset {
        if (d <= 0f) return line[0] + (line[1] - line[0]) * (d / max(along[1], 1e-5f))
        while (cursor > 1 && along[cursor - 1] > d) cursor--
        while (cursor < line.size - 1 && along[cursor] < d) cursor++
        val f = (d - along[cursor - 1]) / max(along[cursor] - along[cursor - 1], 1e-5f)
        return line[cursor - 1] + (line[cursor] - line[cursor - 1]) * f
    }

    val out = ArrayList<Link>()
    // a hooked strand starts with the inner end of the first link around the ring's tube
    var d = if (strand.hooked && ring != null) -(ring.tube + Tube * 1.05f) + Tube else 0f
    var i = 0
    while (d < total) {
        val size = strand.size0 + (strand.size1 - strand.size0) * (d / total).coerceIn(0f, 1f)
        // links touch: the next one starts two tube widths inside this one
        val pitch = (2f * (HalfStraight + HalfWidth) - 2.04f * Tube) * size
        val p0 = at(d); val p1 = at(d + pitch)
        val span = max((p1 - p0).getDistance(), 1e-4f)
        val seed = hash(i, (strand.points[0].x * 97f).toInt(), 5)
        val roll = (if (i % 2 == 0) 62f else -28f) + (seed - 0.5f) * 16f
        out += Link(
            (p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f, (p1.x - p0.x) / span, (p1.y - p0.y) / span,
            roll * PI.toFloat() / 180f, size, strand.gain, seed,
        )
        d += pitch
        i++
    }
    return out
}

private fun curve(points: List<Offset>): List<Offset> {
    val all = listOf(points[0] * 2f - points[1]) + points + (points.last() * 2f - points[points.size - 2])
    return (1 until all.size - 2).flatMap { i ->
        val a = all[i - 1]; val b = all[i]; val c = all[i + 1]; val d = all[i + 2]
        List(80) { j ->
            val t = j / 80f
            (b * 2f + (c - a) * t + (a * 2f - b * 5f + c * 4f - d) * (t * t) + (b * 3f - a - c * 3f + d) * (t * t * t)) * 0.5f
        }
    } + points.last()
}

/** How far a point is from the middle line of the ring's tube, looking straight at it. */
private fun ringDistance(ring: ClockRing, x: Float, y: Float): Float {
    val qx = x; val qy = y - ring.centerY
    val k = hypot(qx / ring.rx, qy / ring.ry)
    val g = hypot(qx / (ring.rx * ring.rx), qy / (ring.ry * ring.ry))
    return if (g < 1e-5f) ring.rx else abs(k * (k - 1f) / g)
}

// ---------- painting ----------

private suspend fun paint(
    strands: List<Strand>, r: Float, half: Float, ring: ClockRing?, quality: Float, blurRadii: Float,
): ChainSprite = coroutineScope {
    val groups = strands.map { s -> links(s, ring).filter { abs(it.x) < half + it.reach } }
    val every = groups.flatten()
    val pad = blurRadii * 3f + 0.01f
    val left = max(every.minOf { it.x - it.reach } - pad, -half)
    val right = min(every.maxOf { it.x + it.reach } + pad, half)
    val top = every.minOf { it.y - it.reach } - pad
    val bottom = every.maxOf { it.y + it.reach } + pad

    val scale = r * quality
    val w = ceil((right - left) * scale).toInt().coerceAtLeast(1)
    val h = ceil((bottom - top) * scale).toInt().coerceAtLeast(1)
    val fine = 2                               // 2 x 2 samples per pixel
    val pixels = IntArray(w * h)
    val bands = min(Runtime.getRuntime().availableProcessors(), 6).coerceAtLeast(1) * 2
    (0 until bands).map { band ->
        async(Dispatchers.Default) {
            val y0 = h * band / bands
            val y1 = h * (band + 1) / bands
            if (y1 > y0) paintBand(groups, ring, left, top, scale, fine, w, y0, y1, pixels)
        }
    }.awaitAll()
    if (blurRadii > 0f) soften(pixels, w, h, (blurRadii * scale).roundToInt())
    val image = Bitmap.createBitmap(unpremultiply(pixels), w, h, Bitmap.Config.ARGB_8888)
    ChainSprite(image.asImageBitmap(), left, top, w / scale, h / scale)
}

private fun paintBand(
    groups: List<List<Link>>, ring: ClockRing?, left: Float, top: Float, scale: Float, fine: Int,
    w: Int, y0: Int, y1: Int, out: IntArray,
) {
    val s = scale * fine
    val fw = w * fine
    val fh = (y1 - y0) * fine
    val topHere = top + y0 / scale
    val depth = FloatArray(fw * fh) { -9f }
    val colour = IntArray(fw * fh)
    val rgb = FloatArray(3)

    // the ring hides whatever runs behind it, and gets a soft contact shadow from the first link
    if (ring != null) {
        val near = groups.mapNotNull { it.firstOrNull() }
        for (yy in 0 until fh) for (xx in 0 until fw) {
            val x = left + (xx + 0.5f) / s; val y = topHere + (yy + 0.5f) / s
            if (abs(x) > ring.rx + ring.tube || abs(y - ring.centerY) > ring.ry + ring.tube) continue
            val d = ringDistance(ring, x, y)
            if (d >= ring.tube) continue
            val z = sqrt(ring.tube * ring.tube - d * d)
            depth[yy * fw + xx] = z
            val gap = near.minOf { it.distance(x - 0.010f, y - 0.012f, z + 0.016f) }
            val shade = 0.78f * (1f - gap / 0.034f).coerceIn(0f, 1f)
            colour[yy * fw + xx] = (shade * 255f).toInt() shl 24
        }
    }

    for (group in groups) for (i in group.indices) {
        val l = group[i]
        val before = group.getOrNull(i - 1)
        val after = group.getOrNull(i + 1)
        val x0 = floor((l.x - l.reach - left) * s).toInt().coerceAtLeast(0)
        val x1 = ceil((l.x + l.reach - left) * s).toInt().coerceAtMost(fw - 1)
        val ya = floor((l.y - l.reach - topHere) * s).toInt().coerceAtLeast(0)
        val yb = ceil((l.y + l.reach - topHere) * s).toInt().coerceAtMost(fh - 1)
        for (yy in ya..yb) for (xx in x0..x1) {
            val x = left + (xx + 0.5f) / s; val y = topHere + (yy + 0.5f) / s
            var z = l.reach
            var d = 1f
            var steps = 0
            while (steps < 40) {
                d = l.distance(x, y, z)
                if (d < 0.0006f) break
                z -= d
                if (z < -l.reach) break
                steps++
            }
            val at = yy * fw + xx
            if (d > 0.0012f || z <= depth[at]) continue
            depth[at] = z
            steel(l, before, after, ring, x, y, z, rgb)
            colour[at] = (255 shl 24) or (byte(rgb[0]) shl 16) or (byte(rgb[1]) shl 8) or byte(rgb[2])
        }
    }

    // samples to pixels, premultiplied
    val n = fine * fine
    for (y in 0 until y1 - y0) for (x in 0 until w) {
        var a = 0; var r = 0; var g = 0; var b = 0
        for (sy in 0 until fine) for (sx in 0 until fine) {
            val c = colour[(y * fine + sy) * fw + x * fine + sx]
            a += c ushr 24; r += c shr 16 and 255; g += c shr 8 and 255; b += c and 255
        }
        out[(y + y0) * w + x] = (a / n shl 24) or (r / n shl 16) or (g / n shl 8) or (b / n)
    }
}

private fun byte(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

/** Colour of one point on a link: dark forged steel in a dim studio. */
private fun steel(l: Link, before: Link?, after: Link?, ring: ClockRing?, x: Float, y: Float, z: Float, out: FloatArray) {
    val e = 0.0012f
    var nx = l.distance(x + e, y, z) - l.distance(x - e, y, z)
    var ny = l.distance(x, y + e, z) - l.distance(x, y - e, z)
    var nz = l.distance(x, y, z + e) - l.distance(x, y, z - e)

    // forged surface: shallow dents and fine grain
    val k = 1f / l.size
    val qx = (x - l.x) * k * 38f + l.seed * 91f; val qy = (y - l.y) * k * 38f; val qz = z * k * 38f
    val dent = noise(qx, qy, qz)
    val grain = noise(qx * 5.3f, qy * 5.3f, qz * 5.3f)
    val inv = 1f / sqrt(nx * nx + ny * ny + nz * nz + 1e-12f)
    nx = nx * inv + (dent - 0.5f) * 0.20f + (grain - 0.5f) * 0.07f
    ny = ny * inv + (noise(qx + 31f, qy, qz) - 0.5f) * 0.20f + (grain - 0.5f) * 0.05f
    nz *= inv
    val m = 1f / sqrt(nx * nx + ny * ny + nz * nz)
    nx *= m; ny *= m; nz *= m

    // light blocked by the neighbouring links, and by the ring
    var open = 1f
    var lit = 1f
    for (other in arrayOf(before, after)) {
        other ?: continue
        val h = 0.030f * l.size
        open *= (0.30f + 0.70f * other.distance(x + nx * h, y + ny * h, z + nz * h) / h).coerceIn(0.12f, 1f)
        for (step in 1..3) {
            val t = 0.028f * step * l.size
            lit = min(lit, (other.distance(x - 0.46f * t, y - 0.68f * t, z + 0.57f * t) / (0.34f * t)).coerceIn(0f, 1f))
        }
    }
    if (ring != null && abs(x) < ring.rx + 0.12f && abs(y - ring.centerY) < ring.ry + 0.12f) {
        val d = hypot(ringDistance(ring, x, y), z) - ring.tube
        open *= (0.35f + d / 0.045f).coerceIn(0.2f, 1f)
    }

    // reflection of the room
    val rx = 2f * nz * nx; val ry = 2f * nz * ny; val rz = 2f * nz * nz - 1f
    val rough = 0.06f + 0.16f * dent
    var v = 0.010f + 0.022f * (0.5f - 0.5f * ry)
    v += 0.62f * lit * step(0.80f - rough, 0.97f, rx * -0.46f + ry * -0.68f + rz * 0.57f)   // big soft box, top left
    v += 0.13f * lit * step(0.82f - rough, 0.96f, rx * 0.74f + ry * -0.52f + rz * 0.43f)    // strip, right
    v += 0.045f * step(0.72f, 0.96f, rx * 0.25f + ry * 0.90f + rz * 0.35f)                    // floor bounce
    v += 0.030f * max(0f, nx * -0.46f + ny * -0.68f + nz * 0.57f) * lit
    // worn, brighter steel on the high spots; grime stays in the joints
    v *= 0.70f + 0.55f * grain
    v += 0.022f * step(0.62f, 0.80f, dent) * lit
    v *= open * l.gain

    // thin mint light from the top right
    val edge = 1f - nz.coerceIn(0f, 1f)
    val rim = edge * edge * max(0f, nx * 0.66f + ny * -0.75f) * 0.62f * (0.35f + 0.65f * open) * l.gain

    out[0] = tone(v * 0.88f + rim * 0.34f)
    out[1] = tone(v * 0.97f + rim * 0.86f)
    out[2] = tone(v * 1.00f + rim * 0.76f)
}

private fun tone(v: Float): Float = (v / (1f + 0.42f * v)).coerceIn(0f, 1f).pow(1f / 2.1f)

private fun step(a: Float, b: Float, x: Float): Float {
    val t = ((x - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun hash(x: Int, y: Int, z: Int): Float {
    var n = x * 374761393 + y * 668265263 + z * 1274126177
    n = (n xor (n ushr 13)) * 1103515245
    return ((n xor (n ushr 16)) and 0xFFFF) / 65535f
}

private fun noise(x: Float, y: Float, z: Float): Float {
    val ix = floor(x).toInt(); val iy = floor(y).toInt(); val iz = floor(z).toInt()
    var fx = x - ix; var fy = y - iy; var fz = z - iz
    fx = fx * fx * (3f - 2f * fx); fy = fy * fy * (3f - 2f * fy); fz = fz * fz * (3f - 2f * fz)
    fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
    fun row(j: Int, k: Int) = mix(hash(ix, iy + j, iz + k), hash(ix + 1, iy + j, iz + k), fx)
    return mix(mix(row(0, 0), row(1, 0), fy), mix(row(0, 1), row(1, 1), fy), fz)
}

/** Two passes of a box blur in each direction, on premultiplied pixels. */
private fun soften(px: IntArray, w: Int, h: Int, radius: Int) {
    if (radius < 1) return
    val line = IntArray(max(w, h))
    fun pass(start: Int, stride: Int, n: Int) {
        for (i in 0 until n) line[i] = px[start + i * stride]
        var a = 0; var r = 0; var g = 0; var b = 0
        fun add(c: Int, sign: Int) {
            a += sign * (c ushr 24); r += sign * (c shr 16 and 255); g += sign * (c shr 8 and 255); b += sign * (c and 255)
        }
        for (i in -radius..radius) if (i in 0 until n) add(line[i], 1)
        val k = 2 * radius + 1
        for (i in 0 until n) {
            px[start + i * stride] = (a / k shl 24) or (r / k shl 16) or (g / k shl 8) or (b / k)
            if (i + radius + 1 < n) add(line[i + radius + 1], 1)
            if (i - radius >= 0) add(line[i - radius], -1)
        }
    }
    repeat(2) {
        for (y in 0 until h) pass(y * w, 1, w)
        for (x in 0 until w) pass(x, w, h)
    }
}

private fun unpremultiply(px: IntArray): IntArray {
    for (i in px.indices) {
        val a = px[i] ushr 24
        if (a == 0 || a == 255) continue
        fun part(shift: Int) = min(255, (px[i] shr shift and 255) * 255 / a) shl shift
        px[i] = (a shl 24) or part(16) or part(8) or part(0)
    }
    return px
}
