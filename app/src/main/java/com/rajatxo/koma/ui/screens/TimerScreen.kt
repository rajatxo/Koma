package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.*

private const val BodyGold = false
private const val RingGold = false

private const val CenterY = 0.36f      // watch centre, fraction of screen height
private const val WidthF = 0.70f       // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius

@Composable
fun TimerScreen(seconds: Int = 10 * 3600 + 10 * 60 + 35) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val r = w * WidthF / 2f
        val art by produceState<ImageBitmap?>(null, r) {
            value = withContext(Dispatchers.Default) { renderWatch(r) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(w / 2f, h * CenterY)
            val image = art ?: return@Canvas
            drawImage(image, topLeft = Offset(c.x - image.width / 2f, c.y - r * 1.75f))
            val s = seconds % 60
            val m = seconds / 60f % 60f
            val hr = seconds / 3600f % 12f
            val dark = if (BodyGold) Color(0xFF1B130B) else Color(0xFF12151A)
            val shine = if (BodyGold) Color(0xFFC9A869) else Color(0xFFAEB6C2)
            hand(c, r * Dial, hr * 30f, 0.52f, 0.040f, dark, shine, true)
            hand(c, r * Dial, m * 6f, 0.84f, 0.028f, dark, shine, true)
            hand(c, r * Dial, s * 6f, 0.86f, 0.010f, Color(0xFF0E1C45), Color(0xFF7D9BE8), false)
            drawCircle(dark, r * 0.05f, c)
            drawCircle(shine, r * 0.022f, c)
            glass(c, r * Dial)
            flare(c + Offset(r * 0.70f, -r * 0.68f), r * 0.16f, 0.85f)
            flare(c + Offset(-r * 0.69f, r * 0.66f), r * 0.10f, 0.55f)
        }
    }
}

private fun DrawScope.hand(
    c: Offset, d: Float, angle: Float, len: Float, width: Float,
    dark: Color, shine: Color, ornate: Boolean,
) {
    fun body(color: Color, scale: Float) {
        val w = d * width * scale
        val shaft = Path().apply {
            moveTo(c.x - w / 2, c.y + d * 0.14f)
            lineTo(c.x - w * 0.3f, c.y - d * len * 0.72f)
            lineTo(c.x, c.y - d * len)
            lineTo(c.x + w * 0.3f, c.y - d * len * 0.72f)
            lineTo(c.x + w / 2, c.y + d * 0.14f)
            close()
        }
        drawPath(shaft, color)
        if (!ornate) {
            drawCircle(color, d * 0.022f * scale, Offset(c.x, c.y + d * 0.19f))
            return
        }
        for (side in floatArrayOf(-1f, 1f)) {
            for ((at, k, up) in listOf(Triple(-len * 0.45f, 1f, 1f), Triple(0.12f, 0.55f, -1f))) {
                fun x(v: Float) = c.x + side * v * k * d
                fun y(v: Float) = c.y + (at + up * v * k) * d
                val curl = Path().apply {
                    moveTo(x(0f), y(0f))
                    cubicTo(x(0.015f), y(-0.085f), x(0.115f), y(-0.095f), x(0.108f), y(-0.02f))
                    cubicTo(x(0.105f), y(0.025f), x(0.045f), y(0.022f), x(0.048f), y(-0.018f))
                    cubicTo(x(0.052f), y(-0.043f), x(0.085f), y(-0.035f), x(0.080f), y(-0.016f))
                }
                drawPath(curl, color, style = Stroke(d * 0.018f * k * scale, cap = StrokeCap.Round))
            }
        }
        val by = c.y - d * len * 0.68f
        val bud = Path().apply {
            moveTo(c.x, by - d * 0.055f)
            lineTo(c.x + d * 0.030f * scale, by)
            lineTo(c.x, by + d * 0.055f)
            lineTo(c.x - d * 0.030f * scale, by)
            close()
        }
        drawPath(bud, color)
    }
    translate(-d * 0.022f, d * 0.035f) { rotate(angle, c) { body(Color.Black.copy(alpha = 0.28f), 1.1f) } }
    rotate(angle, c) {
        body(dark, 1f)
        drawLine(shine.copy(alpha = 0.7f), c, Offset(c.x, c.y - d * len * 0.9f), d * width * 0.16f)
    }
}

private fun DrawScope.glass(c: Offset, d: Float) {
    drawCircle(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.26f),
            0.32f to Color.White.copy(alpha = 0.04f),
            0.75f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.10f),
            start = c + Offset(-d * 0.7f, -d * 0.7f),
            end = c + Offset(d * 0.7f, d * 0.7f),
        ),
        d, c,
    )
    val box = androidx.compose.ui.geometry.Rect(c, d * 0.91f)
    drawArc(
        Color.White.copy(alpha = 0.55f), 198f, 62f, false, box.topLeft, box.size,
        style = Stroke(d * 0.018f, cap = StrokeCap.Round),
    )
    drawCircle(Color.Black.copy(alpha = 0.18f), d * 0.975f, c, style = Stroke(d * 0.05f))
}

private fun DrawScope.flare(at: Offset, size: Float, strength: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = strength),
            0.18f to Color.White.copy(alpha = strength * 0.3f),
            1f to Color.Transparent,
            center = at, radius = size,
        ),
        size, at, blendMode = BlendMode.Screen,
    )
}

// ---------- renderer: every metal pixel is shaded from its surface direction ----------

private fun step01(x: Float) = x.coerceIn(0f, 1f)
private fun gauss(x: Float) = exp(-x * x)

private fun tint(l: Float, gold: Boolean, alpha: Float = 1f): Int {
    val v = l.coerceIn(0f, 1f)
    val red = if (gold) v * 1.28f else v * 0.945f
    val green = if (gold) v * 0.96f + 0.02f * v * v * v else v * 0.968f
    val blue = if (gold) v * 0.46f + 0.3f * v.pow(5) else v
    return android.graphics.Color.argb(
        (alpha * 255).toInt(), (step01(red) * 255).toInt(),
        (step01(green) * 255).toInt(), (step01(blue) * 255).toInt(),
    )
}

private fun light(x: Float, y: Float, z: Float, lx: Float, ly: Float, lz: Float, k: Int, i: Float): Float {
    val d = (x * lx + y * ly + z * lz) / sqrt(lx * lx + ly * ly + lz * lz)
    return if (d > 0f) i * d.pow(k) else 0f
}

/** Dim studio with a few hard lamps, so only small areas flash. */
private fun shade(nx0: Float, ny0: Float, nz0: Float): Float {
    val n = sqrt(nx0 * nx0 + ny0 * ny0 + nz0 * nz0)
    val nx = nx0 / n; val ny = ny0 / n; val nz = nz0 / n
    val x = 2 * nz * nx; val y = 2 * nz * ny; val z = 2 * nz * nz - 1
    val l = 0.08f + 0.12f * step01(-y) +
        light(x, y, z, 0.65f, -0.6f, 0.5f, 28, 1.2f) +
        light(x, y, z, -0.75f, -0.4f, 0.52f, 45, 0.7f) +
        light(x, y, z, -0.6f, 0.65f, 0.45f, 40, 0.5f) +
        light(x, y, z, 0.93f, 0.1f, 0.35f, 40, 0.3f) +
        light(x, y, z, -0.3f, -0.1f, 0.95f, 140, 0.45f)
    return 1.25f * l / (1f + 0.33f * l)
}

private fun lobe(deg: Float, at: Float, spread: Float): Float {
    val diff = ((deg - at + 540f) % 360f) - 180f
    return gauss(diff / spread)
}

/** Gold-bar cross section bent into a circle. */
private fun bezel(u: Float, v: Float, rho: Float): Float {
    val knots = floatArrayOf(0.835f, 0.855f, 0.8575f, 0.866f, 0.8685f, 0.899f, 0.9015f, 0.958f, 0.9605f, 1.01f)
    val slopes = floatArrayOf(0.9f, 0.9f, -1.2f, -1.2f, 1.25f, 1.25f, 0.04f, 0.04f, -1.35f, -1.35f)
    var i = 1
    while (i < knots.size - 1 && rho > knots[i]) i++
    val t = step01((rho - knots[i - 1]) / (knots[i] - knots[i - 1]))
    var slope = slopes[i - 1] + (slopes[i] - slopes[i - 1]) * t
    val face = step01((rho - 0.9f) / 0.002f) * step01((0.959f - rho) / 0.002f)
    val reed = (rho - 0.901f) / 0.0116f * 2f * PI.toFloat()
    slope += face * 0.34f * sin(reed)
    val deg = atan2(v, u) * 180f / PI.toFloat()
    val a = lobe(deg, -45f, 20f)
    val b = lobe(deg, 135f, 20f)
    var l = shade(-slope * u / rho, -slope * v / rho, 1f) * 0.8f
    val flat = 0.13f + 0.62f * a + 0.38f * b + 0.04f * cos(reed)
    l = l * (1 - face) + flat * face
    for ((edge, power) in listOf(0.8685f to 0.5f, 0.9005f to 0.9f, 0.9595f to 0.9f, 0.996f to 0.7f)) {
        l += gauss((rho - edge) / 0.0018f) * power * (0.04f + 0.95f * a + 0.6f * b)
    }
    for (groove in floatArrayOf(0.8635f, 0.897f, 0.963f)) l *= 1f - 0.55f * gauss((rho - groove) / 0.0022f)
    return l
}

private fun noise(x: Int, y: Int): Float {
    var n = x * 374761393 + y * 668265263
    n = (n xor (n ushr 13)) * 1274126177
    return ((n xor (n ushr 16)) and 1023) / 1023f
}

private fun smoothNoise(x: Float, y: Float): Float {
    val xi = floor(x).toInt(); val yi = floor(y).toInt()
    val fx = x - xi; val fy = y - yi
    val top = noise(xi, yi) * (1 - fx) + noise(xi + 1, yi) * fx
    val bottom = noise(xi, yi + 1) * (1 - fx) + noise(xi + 1, yi + 1) * fx
    return top * (1 - fy) + bottom * fy
}

private fun paper(u: Float, v: Float, rho: Float): Int {
    val grain = (smoothNoise(u * 7, v * 7) - 0.5f) * 0.07f + (smoothNoise(u * 140, v * 140) - 0.5f) * 0.05f
    val spot = step01((smoothNoise(u * 34, v * 34) - 0.72f) * 2.2f)
    val q = rho / Dial
    val age = step01((q - 0.55f) / 0.45f).pow(2) * 0.2f
    val shadow = 1f - 0.55f * step01((hypot(u + 0.022f, v - 0.03f) - Dial * 0.93f) / (Dial * 0.1f))
    val red = (0.93f + grain - spot * 0.08f - age * 0.6f) * shadow
    val green = (0.89f + grain - spot * 0.16f - age * 0.85f) * shadow
    val blue = (0.80f + grain - spot * 0.25f - age * 1.2f) * shadow
    return android.graphics.Color.rgb(
        (step01(red) * 255).toInt(), (step01(green) * 255).toInt(), (step01(blue) * 255).toInt(),
    )
}

private fun over(under: Int, top: Int, a: Float): Int {
    if (a <= 0f) return under
    fun mix(x: Int, y: Int) = (x + (y - x) * a).toInt()
    val alpha = a + (under ushr 24) / 255f * (1 - a)
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        mix(under shr 16 and 255, top shr 16 and 255),
        mix(under shr 8 and 255, top shr 8 and 255),
        mix(under and 255, top and 255),
    )
}

/** Points of the hanging ring (right half), as two cubic curves. */
private val ringHalf: List<Offset> = buildList {
    fun curve(a: Offset, b: Offset, c: Offset, d: Offset) {
        for (i in 0..40) {
            val t = i / 40f
            val s = 1 - t
            add(a * (s * s * s) + b * (3 * s * s * t) + c * (3 * s * t * t) + d * (t * t * t))
        }
    }
    curve(Offset(0f, -1.655f), Offset(0.21f, -1.655f), Offset(0.338f, -1.6f), Offset(0.338f, -1.49f))
    curve(Offset(0.338f, -1.49f), Offset(0.338f, -1.41f), Offset(0.314f, -1.365f), Offset(0.312f, -1.272f))
}

/** The shoulder bar the ring legs are welded into. */
private val shoulder: List<Offset> = run {
    val right = listOf(
        0.13f to -1.325f, 0.225f to -1.298f, 0.275f to -1.312f, 0.35f to -1.308f, 0.362f to -1.285f,
        0.355f to -1.232f, 0.325f to -1.218f, 0.22f to -1.212f, 0.14f to -1.188f, 0.095f to -1.158f,
    ).map { Offset(it.first, it.second) }
    var p = listOf(Offset(0f, -1.335f)) + right + right.reversed().map { Offset(-it.x, it.y) }
    repeat(2) {
        p = p.indices.flatMap { i ->
            val a = p[i]
            val b = p[(i + 1) % p.size]
            listOf(a * 0.75f + b * 0.25f, a * 0.25f + b * 0.75f)
        }
    }
    p
}

private fun ringDistance(u: Float, v: Float): Float {
    var best = 9f
    val x = abs(u)
    for (i in 0 until ringHalf.size - 1) {
        val a = ringHalf[i]
        val ex = ringHalf[i + 1].x - a.x
        val ey = ringHalf[i + 1].y - a.y
        val len = ex * ex + ey * ey
        val k = if (len == 0f) 0f else step01(((x - a.x) * ex + (v - a.y) * ey) / len)
        best = min(best, hypot(x - a.x - k * ex, v - a.y - k * ey))
    }
    return best - 0.043f
}

private fun shoulderDistance(u: Float, v: Float): Float {
    var best = 9f
    var inside = false
    for (i in shoulder.indices) {
        val a = shoulder[i]
        val b = shoulder[(i + 1) % shoulder.size]
        val ex = b.x - a.x
        val ey = b.y - a.y
        val k = step01(((u - a.x) * ex + (v - a.y) * ey) / (ex * ex + ey * ey + 1e-9f))
        best = min(best, hypot(u - a.x - k * ex, v - a.y - k * ey))
        if ((a.y > v) != (b.y > v) && u < a.x + (v - a.y) * ex / ey) inside = !inside
    }
    return if (inside) -best else best
}

private fun smin(a: Float, b: Float, k: Float): Float {
    val h = step01(0.5f + 0.5f * (b - a) / k)
    return b + (a - b) * h - k * h * (1 - h)
}

private fun rounded(d: Float, radius: Float): Float {
    val q = (-d).coerceIn(0f, radius)
    return sqrt(max(0f, radius * radius - (radius - q) * (radius - q)))
}

private fun weldHeight(u: Float, v: Float): Float {
    val a = ringDistance(u, v)
    val b = shoulderDistance(u, v)
    var h = -smin(-rounded(a, 0.043f), -rounded(b, 0.07f), 0.022f)
    h = -smin(-h, -rounded(smin(a, b, 0.04f), 0.035f), 0.018f)
    return h
}

/** A lathe-turned part: stem, foot, crown. Returns (light, coverage). */
private fun turned(u: Float, v: Float, r: Float, top: Float, bottom: Float, flutes: Int, half: (Float) -> Float): Pair<Float, Float>? {
    if (v < top || v > bottom) return null
    val t = (v - top) / (bottom - top)
    val w = half(t)
    val cover = step01((w - abs(u)) * r + 0.5f)
    if (cover <= 0f) return null
    var phi = asin((u / w).coerceIn(-1f, 1f))
    var ao = 1f
    if (flutes > 0) {
        ao = 0.55f + 0.45f * step01(cos(phi * flutes) * 1.6f + 0.7f)
        phi += 0.62f * sin(phi * flutes)
    }
    val dw = (half(min(1f, t + 0.02f)) - half(max(0f, t - 0.02f))) / (0.04f * (bottom - top))
    ao *= 1f - 0.55f * gauss((t - 1f) / 0.07f)
    return shade(sin(phi), -dw.coerceIn(-3f, 3f) * cos(phi), cos(phi)) * ao to cover
}

private fun renderWatch(r: Float): ImageBitmap {
    val width = (r * 2.1f).toInt()
    val height = (r * 2.8f).toInt()
    val cx = width / 2f
    val cy = r * 1.75f
    val pixels = IntArray(width * height)
    val topScale = 0.74f
    for (py in 0 until height) for (px in 0 until width) {
        val u = (px + 0.5f - cx) / r
        val v = (py + 0.5f - cy) / r
        val rho = hypot(u, v)
        var color = 0
        // stem, crown and ring, scaled about the top of the case
        if (v < -0.96f) {
            val tu = u / topScale
            val tv = (v + 1f) / topScale - 1f
            val tr = r * topScale
            val parts = listOfNotNull(
                turned(tu, tv, tr, -1.055f, -0.975f, 0) { 0.135f - 0.022f * (2 * it - 1).pow(6) },
                turned(tu, tv, tr, -1.175f, -1.05f, 0) { 0.078f + 0.022f * (2 * it - 1).pow(4) },
                turned(tu, tv, tr, -1.358f, -1.318f, 0) { 0.094f - 0.01f * (2 * it - 1).pow(6) },
                turned(tu, tv, tr, -1.535f, -1.352f, 16) {
                    if (it < 0.3f) 0.128f * sqrt(step01(1f - ((0.3f - it) / 0.34f).pow(2))) else 0.128f
                },
            )
            for ((l, cover) in parts) color = over(color, tint(l, BodyGold), cover)
            if (tv < -1.13f && abs(tu) < 0.42f) {
                val a = ringDistance(tu, tv)
                val b = shoulderDistance(tu, tv)
                val cover = step01(0.5f - smin(a, b, 0.04f) * tr)
                if (cover > 0f) {
                    val e = 1.5f / tr
                    val gx = (weldHeight(tu + e, tv) - weldHeight(tu - e, tv)) / (2 * e)
                    val gy = (weldHeight(tu, tv + e) - weldHeight(tu, tv - e)) / (2 * e)
                    color = over(color, tint(shade(-gx, -gy, 1f), if (a < b) RingGold else BodyGold), cover)
                }
            }
        }
        val caseCover = step01((1f - rho) * r + 0.5f)
        if (caseCover > 0f) {
            val dialCover = step01((Dial - rho) * r + 0.5f)
            val metal = if (dialCover < 1f) tint(bezel(u, v, max(rho, Dial)), BodyGold) else 0
            val face = if (dialCover > 0f) paper(u, v, rho) else 0
            color = over(color, over(metal or (255 shl 24), face, dialCover), caseCover)
        }
        pixels[py * width + px] = color
    }
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    printDial(android.graphics.Canvas(bitmap), cx, cy, r * Dial)
    return bitmap.asImageBitmap()
}

/** Minute track and watch-style Roman numerals. */
private fun printDial(canvas: android.graphics.Canvas, cx: Float, cy: Float, d: Float) {
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF0201710.toInt() }
    fun line(width: Float) = Paint(ink).apply { style = Paint.Style.STROKE; strokeWidth = d * width }
    canvas.drawCircle(cx, cy, d * 0.955f, line(0.006f))
    canvas.drawCircle(cx, cy, d * 0.895f, line(0.004f))
    for (i in 0 until 60) {
        canvas.save()
        canvas.rotate(i * 6f, cx, cy)
        canvas.drawLine(cx, cy - d * 0.953f, cx, cy - d * 0.897f, line(if (i % 5 == 0) 0.011f else 0.004f))
        canvas.restore()
    }
    val h = d * 0.215f
    val thick = 0.135f * h
    val thin = 0.045f * h
    val numerals = listOf("XII", "I", "II", "III", "IIII", "V", "VI", "VII", "VIII", "IX", "X", "XI")
    numerals.forEachIndexed { i, text ->
        canvas.save()
        canvas.rotate(i * 30f, cx, cy)
        val top = cy - d * 0.735f - h / 2
        val bottom = top + h
        var x = cx - text.sumOf { (if (it == 'I') 0.23 else 0.54) }.toFloat() * h / 2
        fun stroke(a: Float, b: Float, w: Float) {
            val p = android.graphics.Path()
            p.moveTo(a - w / 2, top); p.lineTo(a + w / 2, top)
            p.lineTo(b + w / 2, bottom); p.lineTo(b - w / 2, bottom); p.close()
            canvas.drawPath(p, ink)
        }
        fun serif(at: Float, y: Float, w: Float) =
            canvas.drawRect(at - w / 2, y - h * 0.018f, at + w / 2, y + h * 0.018f, ink)
        for (ch in text) {
            val w = (if (ch == 'I') 0.23f else 0.54f) * h
            val a = x + w * 0.14f
            val b = x + w * 0.86f
            when (ch) {
                'I' -> { stroke(x + w / 2, x + w / 2, thick); serif(x + w / 2, top, w * 0.92f); serif(x + w / 2, bottom, w * 0.92f) }
                'V' -> { stroke(a, x + w * 0.52f, thick); stroke(b, x + w * 0.52f, thin); serif(a, top, w * 0.42f); serif(b, top, w * 0.32f) }
                else -> {
                    stroke(a, b, thick); stroke(b, a, thin)
                    serif(a, top, w * 0.42f); serif(a, bottom, w * 0.42f); serif(b, top, w * 0.32f); serif(b, bottom, w * 0.32f)
                }
            }
            x += w
        }
        canvas.restore()
    }
}
