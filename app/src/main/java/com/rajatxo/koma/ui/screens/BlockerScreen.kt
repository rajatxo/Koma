package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.ui.komaDesignWidth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Blocker tab page. The "Blocker" title top-left and bottom nav are owned by HomeScreen.
 *
 * Step 1: glass orb. Step 2: one polished gunmetal ring across its front, built in code.
 * Hourglass, second ring, chains and lock come in later steps.
 *
 * Orb spec:
 *  - uiW      = komaDesignWidth(maxWidth, maxHeight)   (min(width, height * 0.60))
 *  - diameter = 0.72 * uiW   (radius = 0.36 * uiW)
 *  - centre   = 50% of screen width, 33% of screen height
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val uiWPx = with(density) { komaDesignWidth(maxWidth, maxHeight).toPx() }
        val screenWPx = with(density) { maxWidth.toPx() }
        val screenHPx = with(density) { maxHeight.toPx() }
        val radius = 0.36f * uiWPx
        val radiusKey = radius.roundToInt()

        // The ring is shaded once, off the main thread, and kept until the size changes.
        val ring by produceState<ImageBitmap?>(null, radiusKey) {
            value = withContext(Dispatchers.Default) { renderRing(radiusKey.toFloat()) }
        }

        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(screenWPx * 0.50f, screenHPx * 0.33f)
            drawGlassOrb(center, radius, ring, radiusKey)
        }
    }
}

// ---------------------------------------------------------------------------
// Glass orb
// ---------------------------------------------------------------------------

private val GlassWhite = Color(0xFFFFFFFF)
private val GlassCool = Color(0xFFCFE3F5)

private fun white(alpha: Float) = GlassWhite.copy(alpha = alpha)
private fun cool(alpha: Float) = GlassCool.copy(alpha = alpha)

private fun polar(c: Offset, radius: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + radius * cos(a).toFloat(), c.y + radius * sin(a).toFloat())
}

private fun DrawScope.drawGlassOrb(c: Offset, r: Float, ring: ImageBitmap?, ringRadius: Int) {

    // 1. Body: almost perfectly clear, with a hint of milkiness only at the very edge.
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to Color.Black.copy(alpha = 0.22f),
                0.80f to Color.Black.copy(alpha = 0.10f),
                0.93f to cool(0.03f),
                0.985f to cool(0.09f),
                1.00f to white(0.15f),
            ),
            center = c,
            radius = r,
        ),
        radius = r,
        center = c,
    )

    // 2. Very faint refracted echo of the far wall.
    val far = c + Offset(r * 0.018f, r * 0.030f)
    highlight(far, r, 28f, 152f, outerFrac = 0.915f, widthFrac = 0.050f, peak = 0.07f, power = 1.4f)
    highlight(far, r, 212f, 338f, outerFrac = 0.925f, widthFrac = 0.035f, peak = 0.05f, power = 1.4f)

    // 3. The ring. It is cut by the glass edge, so its ends run into the rim with no gap:
    //    the glass and the metal read as one piece.
    if (ring != null) {
        val side = ring.width
        val topLeft = Offset(c.x - side / 2f, c.y - side / 2f)
        clipPath(Path().apply { addOval(Rect(c, r * 0.999f)) }) {
            drawImage(
                image = ring,
                dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
                dstSize = IntSize(side, side),
                filterQuality = FilterQuality.Low,
            )
        }
    }

    // 4. Rim, drawn over the ring ends so the two are joined.
    val rimWidth = r * 0.010f
    drawCircle(
        brush = Brush.sweepGradient(
            colorStops = arrayOf(
                0.000f to white(0.26f),
                0.083f to white(0.34f),
                0.167f to white(0.40f),
                0.278f to white(0.22f),
                0.347f to white(0.46f),
                0.417f to white(0.52f),
                0.486f to white(0.34f),
                0.556f to white(0.42f),
                0.653f to white(0.52f),
                0.736f to white(0.36f),
                0.806f to white(0.40f),
                0.889f to white(0.52f),
                0.958f to white(0.38f),
                1.000f to white(0.26f),
            ),
            center = c,
        ),
        radius = r - rimWidth / 2f,
        center = c,
        style = Stroke(width = rimWidth),
    )
    drawCircle(
        color = white(0.05f),
        radius = r + r * 0.003f,
        center = c,
        style = Stroke(width = r * 0.005f),
    )

    // 5. Only soft, slim edge reflections.
    highlight(c, r, 196f, 272f, outerFrac = 0.978f, widthFrac = 0.030f, peak = 0.32f, power = 0.9f)
    highlight(c, r, 14f, 100f, outerFrac = 0.978f, widthFrac = 0.026f, peak = 0.22f, power = 0.9f)
}

/**
 * A reflection hugging the inside of a circle of radius r * outerFrac, between two angles.
 * Width follows sin(pi * t)^power and brightness sin^2, so both tips fade to nothing. Many
 * very faint stacked layers keep the cross-section smooth, with no visible steps.
 */
private fun DrawScope.highlight(
    c: Offset,
    r: Float,
    startDeg: Float,
    endDeg: Float,
    outerFrac: Float,
    widthFrac: Float,
    peak: Float,
    power: Float,
) {
    val outer = r * outerFrac
    val maxWidth = r * widthFrac
    val steps = 120

    fun band(widthScale: Float): Path = Path().apply {
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val p = polar(c, outer, startDeg + (endDeg - startDeg) * t)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        for (i in steps downTo 0) {
            val t = i / steps.toFloat()
            val w = maxWidth * widthScale * sin(PI * t).toFloat().pow(power)
            val p = polar(c, outer - w, startDeg + (endDeg - startDeg) * t)
            lineTo(p.x, p.y)
        }
        close()
    }

    val layers = 18
    val layerAlpha = 1f - (1f - peak.coerceIn(0f, 0.95f)).pow(1f / layers)

    val stops = ArrayList<Pair<Float, Color>>()
    stops.add(0f to white(0f))
    val n = 16
    for (k in 0..n) {
        val t = k / n.toFloat()
        val bell = sin(PI * t).toFloat().pow(2)
        stops.add(((startDeg + (endDeg - startDeg) * t) / 360f) to white(layerAlpha * bell))
    }
    stops.add(1f to white(0f))
    val brush = Brush.sweepGradient(colorStops = stops.toTypedArray(), center = c)

    for (i in 0 until layers) {
        val widthScale = 1f - i / layers.toFloat()
        drawPath(band(widthScale), brush)
    }
}

// ---------------------------------------------------------------------------
// Polished gunmetal ring, shaded in code
// ---------------------------------------------------------------------------
//
// The ring is a real 3D band: a circle around the orb, seen almost edge-on, with a
// slightly rounded, flat-faced profile. Every point of its surface gets a normal; the
// normal bounces the view direction into a small dark studio (soft lights and a dark
// floor), and whatever it hits becomes the colour. That is what makes it look like
// polished metal instead of a grey gradient. Only the front half is built.

private const val RingMajorDeg = 45.0        // the ring's long axis: lower left to upper right
private const val RingOpen = 0.15f           // how open the loop is (minor / major axis)
private const val RingRadius = 1.012f        // of the orb radius: sits on the glass
private const val RingHalfWidth = 0.085f     // half the band width, of the orb radius
private const val RingHalfThick = 0.032f     // half the band thickness
private const val RingShape = 4.2f           // 2 = oval, higher = flatter face, sharper edges
private const val RingGrooves = 5.0f         // fine lines near each edge, like the watch case
private const val Supersample = 2

private class StudioLight(
    dir: DoubleArray,
    val su: Float,
    val sv: Float,
    val intensity: Float,
    val tint: FloatArray,
    soft: Float,
) {
    val lx = dir[0].toFloat()
    val ly = dir[1].toFloat()
    val lz = dir[2].toFloat()
    val t1x: Float
    val t1y: Float
    val t1z: Float
    val t2x: Float
    val t2y: Float
    val t2z: Float
    val edge: Float = 1f - soft - 0.25f

    init {
        // t1 = normalize(cross(up, L)), t2 = cross(L, t1)
        var ax = dir[2]
        var ay = 0.0
        var az = -dir[0]
        val len = sqrt(ax * ax + ay * ay + az * az)
        ax /= len; ay /= len; az /= len
        t1x = ax.toFloat(); t1y = ay.toFloat(); t1z = az.toFloat()
        t2x = (dir[1] * az - dir[2] * ay).toFloat()
        t2y = (dir[2] * ax - dir[0] * az).toFloat()
        t2z = (dir[0] * ay - dir[1] * ax).toFloat()
    }
}

private fun unit(x: Double, y: Double, z: Double): DoubleArray {
    val l = sqrt(x * x + y * y + z * z)
    return doubleArrayOf(x / l, y / l, z / l)
}

private val StudioLights = listOf(
    StudioLight(unit(-0.55, 0.62, 0.56), 0.80f, 0.55f, 0.75f, floatArrayOf(1.00f, 1.00f, 1.00f), 0.15f), // broad soft key, upper left
    StudioLight(unit(0.88, 0.20, 0.42), 0.22f, 0.80f, 0.50f, floatArrayOf(0.85f, 0.93f, 1.00f), 0.10f),  // faint edge light, right
    StudioLight(unit(0.05, 0.92, 0.38), 0.70f, 0.30f, 0.45f, floatArrayOf(1.00f, 1.00f, 1.00f), 0.10f),  // overhead
    StudioLight(unit(-0.80, -0.40, 0.45), 0.30f, 0.60f, 0.30f, floatArrayOf(1.00f, 0.97f, 0.92f), 0.10f), // low left
)

private fun smooth(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun pulse(x: Float, c: Float, w: Float): Float {
    val q = (x - c) / w
    return exp(-q * q)
}

/** What the studio looks like in direction (dx, dy, dz): writes linear r, g, b into [out]. */
private fun studio(dx: Float, dy: Float, dz: Float, out: FloatArray) {
    val up = 0.022f + 0.06f * smooth(0f, 1f, dy) + 0.14f * pulse(dy, 0.06f, 0.05f)
    val dn = 0.006f + 0.02f * smooth(-0.6f, 0f, dy)
    val k = smooth(-0.05f, 0.05f, dy)
    val base = dn * (1f - k) + up * k
    var r = base * 0.92f
    var g = base * 0.97f
    var b = base * 1.05f
    for (l in StudioLights) {
        val c = dx * l.lx + dy * l.ly + dz * l.lz
        if (c <= 0.05f) continue
        val u = (dx * l.t1x + dy * l.t1y + dz * l.t1z) / c
        val v = (dx * l.t2x + dy * l.t2y + dz * l.t2z) / c
        val m = 1f - smooth(l.edge, 1f, max(abs(u) / l.su, abs(v) / l.sv))
        val s = m * l.intensity
        r += s * l.tint[0]
        g += s * l.tint[1]
        b += s * l.tint[2]
    }
    out[0] = r; out[1] = g; out[2] = b
}

/**
 * Builds the ring picture for an orb of radius [r] px. The picture is a square 2.5 * r wide
 * with the orb centre in the middle; the caller cuts it with the glass edge when drawing.
 */
private fun renderRing(r: Float): ImageBitmap {
    val side = (r * 2.5f).roundToInt()
    val ss = Supersample
    val w = side * ss
    val half = side / 2f

    // --- geometry: ring axes (y is up here) ---
    val ang = Math.toRadians(RingMajorDeg)
    val ax0 = cos(ang).toFloat()                 // A: long axis, in the screen plane
    val ay0 = sin(ang).toFloat()
    var px0 = -ay0                               // P: screen direction the front bulges to
    var py0 = ax0
    if (py0 > 0f) { px0 = -px0; py0 = -py0 }     // bulge downward
    val s = sqrt(1f - RingOpen * RingOpen)
    val bx = RingOpen * px0                      // B: short axis, front side has +z
    val by = RingOpen * py0
    val bz = s
    // axis = A x B
    val nxA = ay0 * bz
    val nyA = -ax0 * bz
    val nzA = ax0 * by - ay0 * bx

    // --- band profile: a flat-faced rounded rectangle (super-ellipse) ---
    val ah = RingHalfWidth * r
    val bh = RingHalfThick * r
    val np = (r * 2.1f).roundToInt().coerceAtLeast(300)
    val prH = FloatArray(np)
    val prQ = FloatArray(np)
    val prNh = FloatArray(np)
    val prNq = FloatArray(np)
    val e = RingShape.toDouble()
    for (i in 0 until np) {
        val phi = 2.0 * PI * i / np
        val cp = cos(phi)
        val sp = sin(phi)
        val h = ah * Math.signum(cp) * abs(cp).pow(2.0 / e)
        val q = bh * Math.signum(sp) * abs(sp).pow(2.0 / e)
        var nh = (Math.signum(h) * abs(h / ah).pow(e - 1.0) / ah)
        val nq = (Math.signum(q) * abs(q / bh).pow(e - 1.0) / bh)
        // fine grooves near both edges
        val ripple = 0.30 * sin(2.0 * PI * RingGrooves * h / ah) *
            smooth(0.45f, 0.75f, abs(h / ah).toFloat())
        nh += ripple * abs(nq)
        val len = sqrt(nh * nh + nq * nq)
        prH[i] = h.toFloat()
        prQ[i] = q.toFloat()
        prNh[i] = (nh / len).toFloat()
        prNq[i] = (nq / len).toFloat()
    }

    // --- surface walk with a depth buffer ---
    val zbuf = FloatArray(w * w) { -1e9f }
    val cbuf = IntArray(w * w)
    val nt = (r * 9.2f).roundToInt().coerceAtLeast(1500)
    val ringR = RingRadius * r
    val inv22 = 1.0 / 2.2
    val env = FloatArray(3)

    for (ti in 0 until nt) {
        val t = -0.02 + (PI + 0.04) * ti / (nt - 1)
        val ct = cos(t).toFloat()
        val st = sin(t).toFloat()
        val urx = ct * ax0 + st * bx
        val ury = ct * ay0 + st * by
        val urz = st * bz
        for (pi in 0 until np) {
            val nh = prNh[pi]
            val nq = prNq[pi]
            val nz = nq * urz + nh * nzA
            if (nz <= 0f) continue                       // facing away
            val rad = ringR + prQ[pi]
            val hh = prH[pi]
            val x = rad * urx + hh * nxA
            val y = rad * ury + hh * nyA
            val z = rad * urz + hh * nzA
            val ix = ((half + x) * ss).toInt()
            val iy = ((half - y) * ss).toInt()
            if (ix < 0 || ix >= w || iy < 0 || iy >= w) continue
            val idx = iy * w + ix
            if (z <= zbuf[idx]) continue                 // something nearer is already there

            val nx = nq * urx + nh * nxA
            val ny = nq * ury + nh * nyA
            // bounce the view direction (0, 0, 1) off the surface and look it up in the studio
            val rx = 2f * nz * nx
            val ry = 2f * nz * ny
            val rz = 2f * nz * nz - 1f
            studio(rx, ry, rz, env)
            val graz = (nz * 3f).coerceIn(0f, 1f)
            val dim = 0.55f + 0.45f * graz
            val cr = ((1.0 - exp(-1.6 * env[0])).pow(inv22).toFloat() * dim).coerceIn(0f, 1f)
            val cg = ((1.0 - exp(-1.6 * env[1])).pow(inv22).toFloat() * dim).coerceIn(0f, 1f)
            val cb = ((1.0 - exp(-1.6 * env[2])).pow(inv22).toFloat() * dim).coerceIn(0f, 1f)
            zbuf[idx] = z
            cbuf[idx] = ((cr * 255f + 0.5f).toInt() shl 16) or
                ((cg * 255f + 0.5f).toInt() shl 8) or
                (cb * 255f + 0.5f).toInt()
        }
    }

    // --- close single-sample pin holes, then shrink ss x ss samples to one pixel ---
    val pixels = IntArray(side * side)
    val area = ss * ss
    for (oy in 0 until side) {
        for (ox in 0 until side) {
            var cnt = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (dy in 0 until ss) {
                val row = (oy * ss + dy) * w + ox * ss
                for (dx in 0 until ss) {
                    if (zbuf[row + dx] > -1e8f) {
                        val c = cbuf[row + dx]
                        sr += (c shr 16) and 0xFF
                        sg += (c shr 8) and 0xFF
                        sb += c and 0xFF
                        cnt++
                    }
                }
            }
            if (cnt > 0) {
                val a = min(255, (cnt * 255f / area + 0.5f).toInt())
                pixels[oy * side + ox] =
                    (a shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
            }
        }
    }
    val bmp = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    bmp.setPixels(pixels, 0, side, 0, 0, side, side)
    return bmp.asImageBitmap()
}
