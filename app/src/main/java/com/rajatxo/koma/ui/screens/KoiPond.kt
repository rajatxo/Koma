package com.rajatxo.koma.ui.screens

import android.opengl.GLES30 as GL
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// The koi pond, seen from above. Stones, dock and fisherman were built in 3D and rendered once, as pictures without water:
// the bottom of the pond, and everything that stands above the surface. All that lives is drawn here, in every frame:
// the water with real travelling waves, the net of light on the bottom, the koi with a bending spine, lily pads that
// bob, the rod, the line and its float. Seen like this one unit is a forearm; x goes right, y up the screen, z to the eye.

/** One picture, four bytes per point, colours already multiplied by alpha. */
internal class PondPic(val w: Int, val h: Int, val data: ByteBuffer)
internal class PondArt(val floor: PondPic, val depth: PondPic, val over: PondPic, val man: PondPic, val koi: PondPic, val scales: PondPic, val lily: PondPic, val light: PondPic)
/** [under] = how fine the world below the surface is, [waves] = cells across, [koi] = how many. */
internal class PondDetail(val under: Float, val waves: Int, val koi: Int)

private fun pMix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun pEase(a: Float, b: Float, x: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }
private fun pWrap(a: Float): Float { var x = a; while (x > PI.toFloat()) x -= 2f * PI.toFloat(); while (x < -PI.toFloat()) x += 2f * PI.toFloat(); return x }
private fun calmed(b: ByteBuffer): ByteBuffer { (b as Buffer).position(0); return b }
private const val HALF_W = 3f; private const val HALF_H = 6.7f; private const val EYE = 17f
private const val DOCK_Y = 2.55f; private const val MAN_X = -1.32f; private const val DOCK_Z = 0.46f
/** The shore, left and right, at height [y]. */
private fun shoreL(y: Float): Float { val t = (y + 6.7f) / 13.4f; val a = max(0f, (t - 0.86f) / 0.14f); val b = max(0f, (0.12f - t) / 0.12f); return -2.35f + 0.35f * sin(y * 0.9f + 1f) + a * a + b * b }
private fun shoreR(y: Float): Float { val t = (y + 6.7f) / 13.4f; val a = max(0f, (t - 0.84f) / 0.16f); val b = max(0f, (0.13f - t) / 0.13f); return 2.38f + 0.34f * sin(y * 0.75f + 2.6f) - 1.2f * a * a - b * b }

// ---------------------------------------------------------------- the water: a sheet of small cells which pull at each other

internal class PondWaves(val w: Int) {
    val h = (w * 13.8f / 6.4f).toInt(); private val cell = 6.4f / w
    private var now = FloatArray(w * h); private var old = FloatArray(w * h); private val wet = FloatArray(w * h); private var rest = 0f
    val bytes: ByteBuffer = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
    init { for (j in 0 until h) for (i in 0 until w) { val x = -3.2f + (i + 0.5f) * cell; val y = -6.9f + (j + 0.5f) * cell; val d = min(x - shoreL(y), shoreR(y) - x); wet[j * w + i] = if (i == 0 || j == 0 || i == w - 1 || j == h - 1) 0f else pEase(-0.30f, 0.05f, d) } }
    /** Presses the water down by [by] in a round spot. */
    fun press(x: Float, y: Float, wide: Float, by: Float) {
        val ci = (x + 3.2f) / cell - 0.5f; val cj = (y + 6.9f) / cell - 0.5f; val r = wide / cell; val n = (r * 2.2f).toInt() + 1
        for (j in max(1, cj.toInt() - n)..min(h - 2, cj.toInt() + n)) for (i in max(1, ci.toInt() - n)..min(w - 2, ci.toInt() + n)) { val d = ((i - ci) * (i - ci) + (j - cj) * (j - cj)) / (r * r); if (d < 4.5f) now[j * w + i] -= by * exp(-d) * wet[j * w + i] }
    }
    fun step(dt: Float) {
        rest = min(rest + dt, 0.05f); val s = 1f / 60f
        while (rest >= s) {
            rest -= s; val c = (1.55f * s / cell).let { it * it }.coerceAtMost(0.45f)
            for (j in 1 until h - 1) { var k = j * w + 1; for (i in 1 until w - 1) { val v = now[k]; val n = now[k - 1] + now[k + 1] + now[k - w] + now[k + w]; old[k] = (v + (v - old[k]) * 0.990f + c * (n - 4f * v)) * wet[k] * 0.9985f; k++ } }
            val t = now; now = old; old = t
        }
    }
    fun upload() { bytes.asFloatBuffer().put(now) }
    fun at(x: Float, y: Float): Float { val i = ((x + 3.2f) / cell).toInt().coerceIn(1, w - 2); val j = ((y + 6.9f) / cell).toInt().coerceIn(1, h - 2); return now[j * w + i] }
    fun slopeX(x: Float, y: Float) = (at(x + cell, y) - at(x - cell, y)) / (2f * cell)
    fun slopeY(x: Float, y: Float) = (at(x, y + cell) - at(x, y - cell)) / (2f * cell)
}

// ---------------------------------------------------------------- who lives here

internal class Koi(val skin: Int, val size: Float, r: Random) {
    var x = 0f; var y = 0f; var z = -0.5f; var dir = 0f; var turn = 0f; var speed = 0.3f; var phase = r.nextFloat() * 6f; var beat = 0.4f
    var toX = 0f; var toY = 0f; var left = 0f; var fear = 0f; var deep = -0.55f; var hungry = false; val own = r.nextFloat()
}
private class Food(val x: Float, val y: Float) { var age = 0f; var gone = 0f }
private class Pad(val kind: Int, val x: Float, val y: Float, val size: Float, val turn: Float) { var dx = 0f; var dy = 0f; var vx = 0f; var vy = 0f }
private class Petal(val kind: Int, var x: Float, var y: Float, val size: Float, var turn: Float) { var vx = 0f; var vy = 0f }

internal enum class Angler { WAIT, NIBBLE, STRIKE, PULL, RELEASE, BACK, THROW, FLY }

/** Everything that moves. The cover and the whole screen share one world, so nothing jumps when one takes over from the other. */
internal class PondWorld(cells: Int, count: Int) {
    private val r = Random(System.nanoTime()); val water = PondWaves(cells); var time = 0f; private set
    val koi = ArrayList<Koi>(); private val food = ArrayList<Food>()
    /** How much of the pond they use: 0 only what the cover shows, 1 all of it. */
    var room = 0f
    var flee = false
    init { val skins = intArrayOf(0, 2, 3, 1, 4, 5, 0, 1, 2, 3, 4); for (i in 0 until count) koi.add(Koi(skins[i % skins.size], 1.02f + 0.42f * r.nextFloat(), r).apply { goal(this); x = toX; y = toY; goal(this); dir = atan2(toY - y, toX - x) }) }

    private fun goal(k: Koi) { val low = pMix(-1.6f, -5.7f, room); k.toY = low + (5.7f - low) * r.nextFloat(); val a = shoreL(k.toY) + 0.55f; val b = shoreR(k.toY) - 0.55f; k.toX = a + (b - a) * r.nextFloat(); k.left = 5f + 7f * r.nextFloat(); k.deep = -(0.34f + 0.52f * r.nextFloat()) }
    fun feed(x: Float, y: Float) { if (food.size < 10) for (i in 0..2) food.add(Food(x + (r.nextFloat() - 0.5f) * 0.34f, y + (r.nextFloat() - 0.5f) * 0.34f)); water.press(x, y, 0.10f, 0.05f) }
    /** Something moves through the water at (x, y): who is close darts away. */
    fun scare(x: Float, y: Float, reach: Float) { for (k in koi) if (hypot(k.x - x, k.y - y) < reach) { k.fear = 1f; k.toX = k.x + (k.x - x) * 3f; k.toY = k.y + (k.y - y) * 3f; k.left = 1.6f; k.hungry = false } }
    fun crumbs(): List<FloatArray> = food.map { floatArrayOf(it.x, it.y, min(1f, it.age * 6f) * (1f - it.gone)) }

    private fun swim(k: Koi, dt: Float) {
        k.left -= dt; k.fear = max(0f, k.fear - dt / 1.3f); var want = 0.30f + 0.16f * sin(time * 0.37f + k.own * 20f); val hooked = k === caught
        var tx = k.toX; var ty = k.toY; var deep = k.deep
        val f = if (k.fear > 0f || hooked) null else food.filter { it.gone == 0f }.minByOrNull { hypot(it.x - k.x, it.y - k.y) }?.takeIf { hypot(it.x - k.x, it.y - k.y) < 3.4f }
        k.hungry = f != null
        if (f != null) { tx = f.x; ty = f.y; val d = hypot(tx - k.x, ty - k.y); want = 0.35f + 0.75f * pEase(0.2f, 1.6f, d); deep = if (d < 1f) -0.10f else -0.3f; if (d < 0.13f && f.age > 0.5f) { f.gone = 0.01f; water.press(f.x, f.y, 0.07f, 0.035f) } }
        else if (k === guest) { tx = floatX; ty = floatY; val d = hypot(tx - k.x, ty - k.y); want = 0.12f + 0.55f * pEase(0.1f, 1.5f, d); deep = -0.16f }
        else if (flee) { tx = k.x + (if (k.x < 0f) -4f else 4f); ty = k.y + (k.y - 1f) * 0.5f; want = 4.2f }
        else if (k.left < 0f || hypot(tx - k.x, ty - k.y) < 0.5f) goal(k)
        if (k.fear > 0f) want += 3.0f * k.fear * k.fear
        // they keep away from each other and from the stones
        var ax = tx - k.x; var ay = ty - k.y; val l = hypot(ax, ay) + 1e-3f; ax /= l; ay /= l
        if (f == null) for (o in koi) if (o !== k) { val dx = k.x - o.x; val dy = k.y - o.y; val d = hypot(dx, dy); if (d < 1.25f) { val p = (1.25f - d) * 1.5f / (d + 0.1f); ax += dx * p; ay += dy * p; if (k !== caught) { val q = (1.0f - d) * 0.32f * dt / (d + 0.05f); if (q > 0f) { k.x += dx * q; k.y += dy * q } } } }
        if (!flee) { val a = k.x - shoreL(k.y) - 0.42f; val b = shoreR(k.y) - 0.42f - k.x; if (a < 0.35f) ax += (0.35f - a) * 3.4f; if (b < 0.35f) ax -= (0.35f - b) * 3.4f; if (k.y > 5.5f) ay -= (k.y - 5.5f) * 3f; val low = -5.5f; if (k.y < low) ay += (low - k.y) * 3f }
        val sharp = 1.15f + 3.4f * k.fear + (if (k.hungry) 1.0f else 0f); val need = (pWrap(atan2(ay, ax) - k.dir) * 1.9f).coerceIn(-sharp, sharp)
        k.turn += (need - k.turn) * min(1f, dt * (3f + 6f * k.fear))
        if (hooked) { k.turn = 1.3f * sin(time * 5f); want = 0.2f }
        k.dir += k.turn * dt; val push = want - k.speed; k.speed += push * min(1f, dt * (if (push > 0f) 2.6f + 4f * k.fear else 0.9f))
        k.beat += ((0.28f + 1.5f * max(0f, push) + 0.30f * k.speed + 0.10f * abs(k.turn) + (if (hooked) 0.9f else 0f)).coerceIn(0.2f, 1.25f) - k.beat) * min(1f, dt * 3f)
        k.phase += dt * (3.0f + 4.4f * k.speed + 3.5f * k.beat); k.x += cos(k.dir) * k.speed * dt; k.y += sin(k.dir) * k.speed * dt; k.z += (deep - k.z) * min(1f, dt * 1.1f)
        if (k.fear > 0.55f || flee || k.z > -0.20f && k.speed > 0.3f) water.press(k.x + cos(k.dir) * 0.1f, k.y + sin(k.dir) * 0.1f, 0.13f, min(0.16f, 0.10f * k.speed + 0.02f) * dt * (if (flee || k.fear > 0.55f) 0.9f else if (k.z > -0.25f) 2f else 1f))
    }

    // ------------------------------------------------ the fisherman
    var mood = Angler.WAIT; private set
    private var since = 0f; private var long = 9f; private var guest: Koi? = null; private var caught: Koi? = null
    /** 0 = the rod lies quiet over the water, 1 = lifted far back. */
    var lift = 0f; private set
    var bow = 0.12f; private set                            // how much the rod bends
    var floatX = HOME_X; private set; var floatY = HOME_Y; private set; var floatZ = 0f; private set; var inWater = true; private set
    private var fromX = 0f; private var fromY = 0f; private var fromZ = 0f; private var spotX = HOME_X; private var spotY = HOME_Y
    private fun be(m: Angler) { mood = m; since = 0f }
    /** A tap on the man: he draws the line in and casts again. */
    fun cast() { if (mood == Angler.WAIT || mood == Angler.NIBBLE) { guest = null; be(Angler.BACK) } }

    /** A point of the rod, [t] from the hand to the tip. */
    fun rod(t: Float, out: FloatArray) {
        val hx = pMix(0.49f, 0.40f, lift); val hz = pMix(0.34f, 0.58f, lift); val pitch = (pMix(13f, 60f, lift) + 0.5f * sin(time * 1.1f)) * PI.toFloat() / 180f; val az = -25f * PI.toFloat() / 180f
        val s = 0.24f + 2.02f * t; val dx = cos(pitch) * cos(az); val dy = cos(pitch) * sin(az); val dz = sin(pitch); val sag = bow * t * t
        out[0] = MAN_X + hx + dx * s; out[1] = DOCK_Y - 0.02f + dy * s; out[2] = DOCK_Z + hz + dz * s - sag
        // under load the tip leans towards the float
        val lx = floatX - out[0]; val ly = floatY - out[1]; val l = hypot(lx, ly) + 1e-3f; out[0] += lx / l * sag * 0.55f; out[1] += ly / l * sag * 0.55f
    }
    private val tip = FloatArray(3)
    private fun fish(dt: Float) {
        since += dt; val t = since; rod(1f, tip); var toBow = 0.12f
        when (mood) {
            Angler.WAIT -> { lift += (0f - lift) * min(1f, dt * 2f); rideFloat(dt); if (t > long) { guest = koi.filter { it.fear == 0f && !it.hungry }.minByOrNull { hypot(it.x - floatX, it.y - floatY) }; if (guest != null) be(Angler.NIBBLE) else since = long - 3f } }
            Angler.NIBBLE -> {
                rideFloat(dt); val g = guest; val d = if (g == null) 9f else hypot(g.x - floatX, g.y - floatY)
                if (g == null || g.fear > 0f || t > 12f) { guest = null; long = 5f + 6f * r.nextFloat(); be(Angler.WAIT) }
                else if (d < 0.34f) { bites += dt; val b = bites; floatZ -= 0.11f * max(0f, sin(b * 7.5f)) * pEase(0f, 0.5f, b); toBow = 0.16f; if (sin(b * 7.5f) > 0.9f) water.press(floatX, floatY, 0.06f, 0.35f * dt); if (b > 2.1f) { bites = 0f; caught = g; guest = null; be(Angler.STRIKE) } }
            }
            Angler.STRIKE -> { lift = 0.52f * pEase(0f, 0.28f, t); toBow = 0.62f; caught?.let { floatX = it.x + cos(it.dir) * 0.06f; floatY = it.y + sin(it.dir) * 0.06f; it.z += (-0.07f - it.z) * min(1f, dt * 6f) }; floatZ = -0.03f; if (t < 0.15f) water.press(floatX, floatY, 0.15f, 0.40f * dt); if (t > 0.4f) be(Angler.PULL) }
            Angler.PULL -> {
                lift = 0.52f + 0.07f * sin(t * 2.3f); toBow = 0.58f + 0.10f * sin(t * 9f)
                caught?.let { val k = min(1f, dt * 0.75f); it.x += (-0.10f - it.x) * k * 0.55f; it.y += (1.62f - it.y) * k * 0.55f; floatX = it.x + cos(it.dir) * 0.08f; floatY = it.y + sin(it.dir) * 0.08f; water.press(it.x - 0.3f * cos(it.dir), it.y - 0.3f * sin(it.dir), 0.15f, 0.34f * sin(t * 11f) * dt) }
                floatZ = -0.02f + 0.03f * sin(t * 12f); if (t > 2.6f) { caught?.let { it.fear = 1f; it.toX = it.x + 2f; it.toY = it.y - 2.5f; it.left = 2f; water.press(it.x, it.y, 0.17f, 0.030f) }; caught = null; be(Angler.RELEASE) }
            }
            Angler.RELEASE -> { toBow = 0.10f; lift += (0.35f - lift) * min(1f, dt * 2f); rideFloat(dt); if (t > 1.5f) be(Angler.BACK) }
            Angler.BACK -> {                                 // the line comes out of the water and swings behind him
                val k = pEase(0f, 0.95f, t); lift = pMix(min(lift, 0.6f), 1f, pEase(0f, 0.85f, t)); toBow = 0.24f * (1f - k)
                if (inWater && t > 0.12f) { inWater = false; water.press(floatX, floatY, 0.07f, 0.03f); fromX = floatX; fromY = floatY; fromZ = 0f }
                if (!inWater) { val e = pEase(0.12f, 0.95f, t); floatX = pMix(fromX, tip[0] - 0.42f, e); floatY = pMix(fromY, tip[1] + 0.25f, e); floatZ = pMix(fromZ, tip[2] - 0.30f, e) + 0.45f * sin(e * PI.toFloat()) }
                if (t > 1.15f) { fromX = floatX; fromY = floatY; fromZ = floatZ; val a = r.nextFloat() * 6.28f; spotX = HOME_X + 0.42f * cos(a); spotY = HOME_Y + 0.50f * sin(a); be(Angler.THROW) }
            }
            Angler.THROW -> { lift = 1f - pEase(0f, 0.34f, t); toBow = -0.30f * (1f - pEase(0.2f, 0.5f, t)); flight(t); if (t > 0.34f) be(Angler.FLY) }
            Angler.FLY -> { lift = 0f; flight(t + 0.34f); if (t > 0.62f) { inWater = true; floatX = spotX; floatY = spotY; floatZ = -0.10f; water.press(floatX, floatY, 0.10f, 0.040f); long = 11f + 13f * r.nextFloat(); be(Angler.WAIT) } }
        }
        bow += (toBow - bow) * min(1f, dt * 11f)
    }
    private var bites = 0f
    private fun flight(t: Float) { val e = pEase(0.05f, 0.96f, t).let { it * (0.6f + 0.4f * it) }; floatX = pMix(fromX, spotX, e); floatY = pMix(fromY, spotY, e); floatZ = pMix(fromZ, 0f, e * e) + 0.75f * sin(e * PI.toFloat()) }
    private fun rideFloat(dt: Float) { floatZ += (water.at(floatX, floatY) * 1.2f + 0.012f * sin(time * 1.9f) - floatZ) * min(1f, dt * 7f); floatX += (spotX - floatX) * dt * 0.25f - water.slopeX(floatX, floatY) * dt * 0.5f; floatY += (spotY - floatY) * dt * 0.25f - water.slopeY(floatX, floatY) * dt * 0.5f }

    // ------------------------------------------------ what floats
    private val pads = listOf(Pad(0, 1.62f, 4.75f, 0.62f, 0.3f), Pad(2, 0.72f, 5.25f, 0.46f, 2.0f), Pad(1, 1.95f, 3.78f, 0.44f, 4.2f), Pad(3, -1.62f, 0.62f, 0.44f, 1.1f), Pad(0, 1.72f, -1.95f, 0.50f, 3.1f), Pad(1, 1.15f, -2.72f, 0.64f, 0.9f), Pad(2, 1.98f, -3.12f, 0.42f, 5.2f), Pad(3, -1.72f, -4.15f, 0.60f, 2.6f), Pad(1, -1.05f, -4.85f, 0.48f, 0.2f), Pad(0, -1.85f, -5.12f, 0.40f, 4.0f), Pad(4, 1.22f, 4.40f, 0.44f, 0f), Pad(5, -1.28f, -4.35f, 0.42f, 0.5f), Pad(5, 1.68f, -2.45f, 0.34f, 2f))
    private val petals = List(13) { i -> Petal(i % 6, -1.6f + 3.4f * r.nextFloat(), -5.5f + 11f * r.nextFloat(), 0.17f + 0.08f * r.nextFloat(), r.nextFloat() * 6.28f) }
    private val seat = FloatArray(6)
    fun floaters(put: (kind: Int, x: Float, y: Float, size: Float, turn: Float, high: Float) -> Unit) {
        for (p in pads) put(p.kind, p.x + p.dx, p.y + p.dy, p.size, p.turn * 0f + 0.07f * sin(time * 0.31f + p.turn * 3f), if (p.kind >= 4) 0.10f else 0.02f)
        for (p in petals) put(6 + p.kind, p.x, p.y, p.size, p.turn, 0.01f)
    }
    private fun drift(dt: Float) {
        for (p in pads) { val ax = -water.slopeX(p.x, p.y) * 2.4f - p.dx * 2.2f + 0.05f * sin(time * 0.5f + p.turn * 5f); val ay = -water.slopeY(p.x, p.y) * 2.4f - p.dy * 2.2f + 0.05f * cos(time * 0.43f + p.turn * 4f); p.vx += (ax - 1.5f * p.vx) * dt; p.vy += (ay - 1.5f * p.vy) * dt; p.dx += p.vx * dt; p.dy += p.vy * dt }
        for (p in petals) {
            p.vx += (0.045f + 0.03f * sin(time * 0.2f + p.y) - water.slopeX(p.x, p.y) * 5f - p.vx) * min(1f, dt * 1.6f); p.vy += (-0.050f + 0.03f * sin(time * 0.17f + p.x * 2f) - water.slopeY(p.x, p.y) * 5f - p.vy) * min(1f, dt * 1.6f); p.x += p.vx * dt; p.y += p.vy * dt; p.turn += dt * (0.05f + (p.vx - p.vy) * 0.5f)
            val a = shoreL(p.y) + 0.1f; val b = shoreR(p.y) - 0.1f; if (p.x < a) p.x = a; if (p.x > b) { p.x = b; p.vx = -0.05f }; if (p.y < -6.4f) { p.y = 6.4f; p.x = -0.9f + 1.5f * r.nextFloat() }
        }
    }
    private var drop = 2f
    @Synchronized fun step(dt: Float) {
        time += dt; for (k in koi) swim(k, dt); val it0 = food.iterator(); while (it0.hasNext()) { val f = it0.next(); f.age += dt; if (f.gone > 0f || f.age > 14f) { f.gone += dt * 4f; if (f.gone >= 1f) it0.remove() } }
        fish(dt); drift(dt); drop -= dt; if (drop < 0f) { drop = 1.5f + 3.5f * r.nextFloat(); val y = pMix(-1.2f, -5.5f, room) + 6.5f * r.nextFloat(); val a = shoreL(y); water.press(a + (shoreR(y) - a) * r.nextFloat(), y, 0.055f, 0.022f) }   // a midge touches the water
        water.step(dt)
    }
    companion object { const val HOME_X = 0.98f; const val HOME_Y = 1.42f; @Volatile var last: PondWorld? = null }
}

// ---------------------------------------------------------------- shaders

private const val HEAD = """#version 300 es
precision highp float; precision highp sampler2D;
uniform vec4 uView; uniform float uTime;
vec3 lin(vec3 c) { return c * c; }
// 1.0 = soft rocks, more = deeper cracks and brighter edges
const float ROCKS = 1.32;
// contrast of the koi and of the lotus: 0.0 = as painted, 1.0 = very strong
const float KOI = 0.45;
const float LOTUS = 0.45;
vec3 crisp(vec3 c, float k) { float l = max(dot(c, vec3(0.30, 0.59, 0.11)), 1e-4); return c * pow(l / 0.15, k - 1.0); }
vec3 rich(vec3 c) { return max(mix(vec3(dot(c, vec3(0.30, 0.59, 0.11))), c, 1.22), 0.0); }
// takes a finished colour: the dark gets darker, the light gets lighter, nothing burns out
vec3 pop(vec3 g, float k) { g = clamp(g, 0.0, 1.0); return mix(g, g * g * (3.0 - 2.0 * g), k); }
float h2(vec2 p) { p = fract(p * vec2(123.34, 345.45)); p += dot(p, p + 34.345); return fract(p.x * p.y); }
float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f); return mix(mix(h2(i), h2(i + vec2(1, 0)), f.x), mix(h2(i + vec2(0, 1)), h2(i + vec2(1, 1)), f.x), f.y); }
// the shade of a tree above: 1 in the sun
float dapple(vec2 p) { vec2 q = p * 0.62 + vec2(0.10 * sin(uTime * 0.37), 0.08 * sin(uTime * 0.29 + 1.0)); float n = vn(q + 7.0) * 0.62 + vn(q * 2.3 + 3.0 + 0.10 * sin(uTime * 0.8)) * 0.38; return smoothstep(0.34, 0.56, n); }
"""
private const val QuadV = HEAD + """
layout(location = 0) in vec2 aP; out vec2 vP; out vec2 vS;
void main() { gl_Position = vec4(aP, 0.0, 1.0); vS = aP * 0.5 + 0.5; vP = (aP - uView.zw) / uView.xy; }
"""
private const val ItemV = HEAD + """
layout(location = 0) in vec4 aPU; layout(location = 1) in vec4 aC; out vec2 vU; out vec4 vC; out vec2 vP;
void main() { gl_Position = vec4(aPU.xy * uView.xy + uView.zw, 0.0, 1.0); vU = aPU.zw; vC = aC; vP = aPU.xy; }
"""
private const val MAPS = """
vec2 still(vec2 p) { return vec2(p.x / 6.0 + 0.5, 0.5 - p.y / 13.4); }
"""
private const val FloorF = HEAD + MAPS + """
in vec2 vP; in vec2 vS; out vec4 o; uniform sampler2D uFloor, uDepth, uLight;
// one picture of the net of light; there are 24 of them, and they flow into each other
float net(vec2 p, float n) { p = fract(p) * 0.984 + 0.008; float x = mod(n, 6.0), y = floor(n / 6.0); return textureLod(uLight, (p + vec2(x, y)) / vec2(6.0, 4.0), 0.0).r; }
float caustic(vec2 p, float t) { float f = fract(t) * 24.0, a = floor(f); return mix(net(p, a), net(p, mod(a + 1.0, 24.0)), f - a); }
void main() {
  vec2 s = still(vP); vec3 c = lin(texture(uFloor, s).rgb); float d = texture(uDepth, s).r * 1.5;
  float sun = smoothstep(0.02, 0.30, dot(c, vec3(0.4))) * mix(0.30, 1.0, dapple(vP));
  float k = caustic(vP * 0.37 + vec2(uTime * 0.006, 0.0), uTime / 5.6) * 0.62 + caustic(vP.yx * 0.29 + vec2(0.37, 0.11), uTime / 7.3 + 0.4) * 0.48; k = k * k * 3.1;
  c *= mix(0.62, 1.0, dapple(vP)) * (0.72 + sun * smoothstep(0.02, 0.45, d) * k * 1.55 * vec3(1.0, 0.98, 0.84)); o = vec4(sqrt(c), 0.0);
}
"""
private const val ShadeF = HEAD + """
in vec2 vU; in vec4 vC; in vec2 vP; out vec4 o; uniform sampler2D uPic;
void main() { o = vec4(vec3(0.0), textureLod(uPic, vU, vC.r).a * vC.a); }
"""
private const val KoiF = HEAD + """
in vec2 vU; in vec4 vC; in vec2 vP; out vec4 o; uniform sampler2D uPic, uScales; uniform vec2 uCell;
void main() {
  vec4 t = texture(uPic, vU); if (t.a < 0.004) discard; vec3 c = lin(t.rgb / t.a); vec2 q = vec2(fract(vU.x * 2.0), fract(vU.y * 4.0));
  vec3 n = vec3(0.0, 0.0, 1.0); if (vC.b > -5.0) n = texture(uScales, q).rgb * 2.0 - 1.0;
  n = normalize(vec3(n.x * vC.r - n.y * vC.g, n.x * vC.g + n.y * vC.r, n.z)); vec3 s = normalize(vec3(0.62, 0.50, 1.0));
  float sun = mix(0.35, 1.0, dapple(vP)), d = max(dot(n, s), 0.0), h = pow(max(dot(n, normalize(s + vec3(0, 0, 1))), 0.0), 38.0);
  c = c * (vec3(0.34, 0.42, 0.44) * (0.6 + 0.4 * n.z) + vec3(1.42, 1.26, 1.02) * d * sun) + vec3(1.0, 0.95, 0.82) * h * 0.30 * sun;
  float a = t.a * vC.a; o = vec4(pop(sqrt(c), KOI) * a, a);
}
"""
private const val WaterF = HEAD + MAPS + """
in vec2 vP; in vec2 vS; out vec4 o; uniform sampler2D uUnder, uDepth, uWave; uniform vec2 uCell;
float high(vec2 p) { return texture(uWave, vec2(p.x / 6.4 + 0.5, p.y / 13.8 + 0.5)).r; }
vec2 slope(vec2 p) {
  vec2 e = uCell; vec2 g = vec2(high(p + vec2(e.x, 0)) - high(p - vec2(e.x, 0)), high(p + vec2(0, e.y)) - high(p - vec2(0, e.y))) / (2.0 * e) * 1.15;
  float t = uTime; g += 0.020 * vec2(cos(p.x * 2.3 + p.y * 1.1 + t * 1.2), 0.6 * cos(p.y * 2.9 - p.x * 1.3 - t * 1.0)); g += 0.013 * vec2(cos(p.x * 5.1 - p.y * 3.7 - t * 1.9), cos(p.y * 6.1 + p.x * 2.9 + t * 1.7));
  vec2 q = p * 3.1 + vec2(t * 0.16, -t * 0.12); float n = vn(q); g += 0.050 * vec2(vn(q + vec2(0.12, 0)) - n, vn(q + vec2(0, 0.12)) - n) / 0.12 * 0.5; return g;
}
void main() {
  vec2 g = slope(vP); float d = texture(uDepth, still(vP)).r * 1.5; vec2 bend = -g / (1.0 + 2.2 * length(g)) * min(d + 0.12, 1.0) * 0.55;
  vec2 q = vS + bend * uView.xy * 0.5; d = texture(uDepth, still(vP + bend)).r * 1.5; vec4 seen = texture(uUnder, q); vec3 c = lin(seen.rgb); float deep = d; d = mix(d, min(d, 0.20), seen.a);
  float shade = dapple(vP);
  vec3 tint = exp(-vec3(1.02, 0.40, 0.50) * (d * 1.20 + 0.06)); c = c * tint + vec3(0.008, 0.056, 0.058) * (1.0 - exp(-d * 1.5)) * mix(0.55, 1.0, shade);
  vec3 n = normalize(vec3(-g, 1.0)); vec3 v = normalize(vec3(vP * 0.16, -2.7)); vec3 r = reflect(v, n); float f = 0.022 + 0.42 * pow(clamp(1.0 - dot(-v, n), 0.0, 1.0), 3.0);
  // above there are branches, and holes of bright sky between them
  vec2 w = vP * 0.34 + r.xy * 2.6; float sky = smoothstep(0.38, 0.72, vn(w * 1.3 + 2.0) * 0.6 + vn(w * 3.1) * 0.4);
  c += (mix(vec3(0.03, 0.09, 0.07), vec3(0.62, 0.86, 1.0), sky)) * (f + min(dot(g, g) * 0.8, 0.16) + 0.012 * sky) * 1.25;
  float glint = pow(max(dot(normalize(vec3(-g * 2.6, 1.0)), normalize(vec3(0.262, 0.212, 1.0))), 0.0), 500.0) * 0.45 / (1.0 + 9.0 * dot(g, g)); c += vec3(1.0, 0.90, 0.68) * glint * shade;
  o = vec4(sqrt(c), 1.0);
}
"""
private const val FloatF = HEAD + """
in vec2 vU; in vec4 vC; in vec2 vP; out vec4 o; uniform sampler2D uPic;
void main() { vec4 t = texture(uPic, vU); vec3 c = t.a > 0.0 ? lin(t.rgb / t.a) : vec3(0); c *= mix(vec3(0.42, 0.47, 0.50), vec3(1.06, 1.0, 0.92), dapple(vP)) * vC.r; o = vec4(pop(sqrt(c), LOTUS), 1.0) * t.a * vC.a; }
"""
private const val OverF = HEAD + MAPS + """
in vec2 vP; in vec2 vS; out vec4 o; uniform sampler2D uOver, uMan; uniform vec4 uBox; uniform vec3 uPose; uniform vec2 uGrid;
vec4 man(vec2 q, float n) { return textureLod(uMan, (clamp(q, 0.004, 0.996) + vec2(mod(n, 4.0), floor(n / 4.0))) / vec2(4.0, 3.0), 0.0); }
void main() {
  vec2 s = still(vP); vec4 t = texture(uOver, s); vec2 q = (s - uBox.xy) / uBox.zw; vec2 e = min(q, 1.0 - q); float k = smoothstep(0.0, 0.03, min(e.x, e.y));
  if (k > 0.0) t = mix(t, mix(man(q, uPose.x), man(q, uPose.y), uPose.z), k);
  if (t.a < 0.003) discard; vec3 c = crisp(lin(t.rgb / t.a), ROCKS); c *= mix(vec3(0.44, 0.49, 0.53), vec3(1.05, 1.0, 0.93), dapple(vP)); o = vec4(sqrt(rich(c)) * t.a, t.a);
}
"""
/** Rod, line, float and crumbs: simple shapes with soft edges. u: 0 flat, 1 round like a stick, 2 a ball. */
private const val LineF = HEAD + """
in vec2 vU; in vec4 vC; in vec2 vP; out vec4 o; 
void main() {
  float k = floor(vU.x * 0.1); vec2 p = vec2(vU.x - k * 10.0 - 5.0, vU.y); vec3 c = vC.rgb; float a;
  if (k < 1.5) { float w = fwidth(p.y) + 1e-4; a = smoothstep(1.0, 1.0 - 1.6 * w, abs(p.y)); if (k > 0.5) { float z = sqrt(max(0.0, 1.0 - p.y * p.y)); c *= 0.45 + 0.60 * max(0.0, p.y * 0.55 + z * 0.84); c += 0.30 * pow(max(0.0, p.y * 0.34 + z * 0.94), 30.0); } }
  else { float r = length(p), w = fwidth(r) + 1e-4; a = smoothstep(1.0, 1.0 - 1.8 * w, r); vec3 n = vec3(p, sqrt(max(0.0, 1.0 - r * r))); if (k > 2.5) c = mix(vec3(0.78, 0.05, 0.02), vec3(0.95, 0.92, 0.85), smoothstep(0.50, 0.58, r)); if (k > 2.5) c = mix(vec3(0.03), c, smoothstep(0.10, 0.17, r)); float d = max(0.0, dot(n, normalize(vec3(0.62, 0.5, 1.0)))); c = c * (0.35 + 0.75 * d) + 0.5 * pow(max(0.0, dot(n, normalize(vec3(0.33, 0.27, 1.0)))), 60.0); }
  c *= mix(0.55, 1.0, dapple(vP)); a *= vC.a; o = vec4(sqrt(c) * a, a);
}
"""
private const val AirF = HEAD + """
in vec2 vP; in vec2 vS; out vec4 o;
void main() { vec2 p = vS * 2.0 - 1.0; float e = smoothstep(0.55, 1.65, length(p * vec2(0.85, 0.95))); float w = 0.10 * smoothstep(1.9, 0.0, length(p - vec2(1.0, 1.05))); o = vec4(vec3(1.0, 0.84, 0.58) * w, 0.52 * e); }
"""

private class PondProgram(v: String, f: String) {
    val id: Int = GL.glCreateProgram(); private val at = HashMap<String, Int>()
    init {
        for ((type, src) in listOf(GL.GL_VERTEX_SHADER to v, GL.GL_FRAGMENT_SHADER to f)) { val s = GL.glCreateShader(type); GL.glShaderSource(s, src); GL.glCompileShader(s); val ok = IntArray(1); GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0); check(ok[0] != 0) { "Pond shader: " + GL.glGetShaderInfoLog(s) }; GL.glAttachShader(id, s) }
        GL.glLinkProgram(id); val ok = IntArray(1); GL.glGetProgramiv(id, GL.GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { "Pond program: " + GL.glGetProgramInfoLog(id) }
    }
    operator fun get(name: String) = at.getOrPut(name) { GL.glGetUniformLocation(id, name) }
}

// ---------------------------------------------------------------- the painter

internal class KoiPond(art: PondArt, private val detail: PondDetail, private val full: Boolean, private val part: Float) {
    var target = 0
    private var art: PondArt? = art                         // only until the pictures are in the graphics memory
    private var w = 0; private var h = 0; private var open = 0f; private val view = FloatArray(4)
    private val world = (PondWorld.last?.takeIf { it.koi.size == detail.koi && it.water.w == detail.waves } ?: PondWorld(detail.waves, detail.koi)).also { PondWorld.last = it }
    private lateinit var floorP: PondProgram; private lateinit var shadeP: PondProgram; private lateinit var koiP: PondProgram; private lateinit var waterP: PondProgram; private lateinit var floatP: PondProgram; private lateinit var overP: PondProgram; private lateinit var lineP: PondProgram; private lateinit var airP: PondProgram
    private var floorT = 0; private var depthT = 0; private var overT = 0; private var manT = 0; private var koiT = 0; private var scalesT = 0; private var lilyT = 0; private var lightT = 0; private var waveT = 0
    private var quad = 0; private var items = 0; private var itemsB = 0; private var under = 0; private var underT = 0; private var uw = 0; private var uh = 0
    /** Set while the session closes. */
    var flee = false
    /** True once after the finger has scared a koi. */
    var frightened = false

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }
    private fun picture(p: PondPic, mips: Boolean): Int {
        val t = gen(GL::glGenTextures); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glPixelStorei(GL.GL_UNPACK_ALIGNMENT, 1); GL.glTexImage2D(GL.GL_TEXTURE_2D, 0, GL.GL_RGBA8, p.w, p.h, 0, GL.GL_RGBA, GL.GL_UNSIGNED_BYTE, calmed(p.data))
        if (mips) GL.glGenerateMipmap(GL.GL_TEXTURE_2D); wrap(if (mips) GL.GL_LINEAR_MIPMAP_LINEAR else GL.GL_LINEAR); return t
    }
    private fun wrap(small: Int) { GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, small); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE) }

    fun create() {
        val art = art ?: return; this.art = null
        floorP = PondProgram(QuadV, FloorF); shadeP = PondProgram(ItemV, ShadeF); koiP = PondProgram(ItemV, KoiF); waterP = PondProgram(QuadV, WaterF); floatP = PondProgram(ItemV, FloatF); overP = PondProgram(QuadV, OverF); lineP = PondProgram(ItemV, LineF); airP = PondProgram(QuadV, AirF)
        GL.glActiveTexture(GL.GL_TEXTURE0); floorT = picture(art.floor, true); depthT = picture(art.depth, false); overT = picture(art.over, true); manT = picture(art.man, false); koiT = picture(art.koi, true); scalesT = picture(art.scales, true); lilyT = picture(art.lily, true); lightT = picture(art.light, false)
        waveT = gen(GL::glGenTextures); GL.glBindTexture(GL.GL_TEXTURE_2D, waveT); GL.glTexImage2D(GL.GL_TEXTURE_2D, 0, GL.GL_R16F, world.water.w, world.water.h, 0, GL.GL_RED, GL.GL_FLOAT, null); wrap(GL.GL_LINEAR)
        val b = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()); b.asFloatBuffer().put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
        quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, 32, calmed(b), GL.GL_STATIC_DRAW); GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 0, 0)
        items = gen(GL::glGenVertexArrays); GL.glBindVertexArray(items); itemsB = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, itemsB); GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 4, GL.GL_FLOAT, false, 32, 0); GL.glEnableVertexAttribArray(1); GL.glVertexAttribPointer(1, 4, GL.GL_FLOAT, false, 32, 16); GL.glBindVertexArray(0)
    }
    fun size(width: Int, height: Int) { w = max(1, width); h = max(1, height) }

    /** The whole screen opens with exactly what the cover shows, and then draws back until the pond is complete. */
    private fun aim(dt: Float) {
        open += dt; val e = if (full) pEase(0f, 1f, pEase(0.15f, 3.4f, open)) else 0f; val tall = h / w.toFloat() / (if (full) 1f else part)
        val half = min(HALF_W, HALF_H / tall); val top = half * tall; val zoom = pMix(1.14f, 1f, e); val t = pMix(min(top, 5.75f), top, e); world.room = e
        view[0] = zoom / half; view[1] = zoom / (half * h / w); view[2] = 0f; view[3] = 1f - t * view[1]
    }

    // ------------------------------------------------ small shapes, gathered and drawn together
    private val buffer = ByteBuffer.allocateDirect(4 * 8 * 9000).order(ByteOrder.nativeOrder()); private val out = buffer.asFloatBuffer(); private var count = 0
    private fun dot(x: Float, y: Float, u: Float, v: Float, a: Float, b: Float, c: Float, d: Float) { if (count < 9000) { out.put(x); out.put(y); out.put(u); out.put(v); out.put(a); out.put(b); out.put(c); out.put(d); count++ } }
    private fun flush(p: PondProgram) {
        if (count == 0) return
        begin(p); GL.glBindVertexArray(items); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, itemsB); GL.glBufferData(GL.GL_ARRAY_BUFFER, count * 32, calmed(buffer), GL.GL_STREAM_DRAW); GL.glDrawArrays(GL.GL_TRIANGLES, 0, count); (out as Buffer).position(0); count = 0
    }
    private fun begin(p: PondProgram) { GL.glUseProgram(p.id); GL.glUniform4f(p["uView"], view[0], view[1], view[2], view[3]); GL.glUniform1f(p["uTime"], world.time % 3600f) }
    private fun use(p: PondProgram, name: String, unit: Int, tex: Int) { GL.glActiveTexture(GL.GL_TEXTURE0 + unit); GL.glBindTexture(GL.GL_TEXTURE_2D, tex); GL.glUniform1i(p[name], unit) }

    /** A picture of an atlas as a turned square. */
    private fun sprite(x: Float, y: Float, sx: Float, sy: Float, turn: Float, u0: Float, v0: Float, u1: Float, v1: Float, a: Float, b: Float, c: Float, d: Float) {
        val cx = cos(turn); val s = sin(turn)
        fun p(i: Int, j: Int) { val px = i * sx; val py = j * sy; dot(x + px * cx - py * s, y + px * s + py * cx, if (i < 0) u0 else u1, if (j > 0) v0 else v1, a, b, c, d) }
        p(-1, -1); p(1, -1); p(1, 1); p(-1, -1); p(1, 1); p(-1, 1)
    }

    private val sx = FloatArray(SPINE + 1); private val sy = FloatArray(SPINE + 1); private val sa = FloatArray(SPINE + 1)
    /** Where the spine lies: it follows the turn of the head, and a wave runs through it which grows towards the tail. */
    private fun spine(k: Koi) {
        val step = k.size / SPINE; var x = k.x + cos(k.dir) * k.size * 0.38f; var y = k.y + sin(k.dir) * k.size * 0.38f
        for (i in 0..SPINE) {
            val s = i / SPINE.toFloat(); val bend = -k.turn * 0.36f * k.size * s; val a = k.dir + bend * (0.35f + 0.9f * s) + k.beat * (0.07f + 0.62f * s * s) * sin(k.phase - 4.3f * s) * (0.55f + 0.45f * s)
            sx[i] = x; sy[i] = y; sa[i] = a; x -= cos(a) * step; y -= sin(a) * step
        }
    }
    private fun body(k: Koi, lod: Float, ox: Float, oy: Float, grow: Float, alpha: Float) {
        val far = EYE / (EYE - k.z); val u0 = (k.skin % 2) * 0.5f; val v0 = (k.skin / 2) * 0.25f; val wide = k.size * 0.25f * grow
        for (i in 0 until SPINE) for (side in 0..1) {
            fun p(n: Int, j: Int) { val a = sa[n]; val v = if (side == 0) (if (j == 0) -1f else 0f) else (if (j == 0) 0f else 1f); val x = sx[n] + sin(a) * v * wide; val y = sy[n] - cos(a) * v * wide; dot(x * far + ox, y * far + oy, u0 + (0.003f + 0.994f * n / SPINE) * 0.5f, v0 + (v * 0.492f + 0.5f) * 0.25f, if (lod > 0f) lod else -cos(a), -sin(a), 0f, alpha) }
            p(i, 0); p(i + 1, 0); p(i + 1, 1); p(i, 0); p(i + 1, 1); p(i, 1)
        }
    }
    private fun fins(k: Koi, lod: Float, ox: Float, oy: Float, alpha: Float) {
        val far = EYE / (EYE - k.z); val t = world.time
        for (pair in 0..1) for (s in intArrayOf(-1, 1)) {
            val n = if (pair == 0) (SPINE * 0.20f).toInt() else (SPINE * 0.44f).toInt(); val a = sa[n]; val w0 = k.size * (if (pair == 0) 0.090f else 0.080f); val row = 0.5f + 0.5f * sin(t * (1.9f + 2.2f * k.beat) + k.own * 20f + s * 0.9f); val fold = min(1f, k.speed * 0.42f)
            val open = (if (pair == 0) pMix(1.15f, 0.42f, fold) + 0.38f * row * (1f - fold * 0.6f) else 0.55f) + 0.16f * s * k.turn; val d = a + PI.toFloat() - s * open; val l = k.size * (if (pair == 0) 0.235f else 0.125f)
            val rx = sx[n] - sin(a) * s * w0; val ry = sy[n] + cos(a) * s * w0; val cx = rx + cos(d) * l * 0.5f; val cy = ry + sin(d) * l * 0.5f
            val u1 = 1f / 6f; if (lod > 0f) sprite(cx * far + ox, cy * far + oy, l * 0.5f, l * 0.5f, d, 0.002f, 0.752f, u1 - 0.002f, 0.998f, lod, 0f, 0f, alpha) else sprite(cx * far + ox, cy * far + oy, l * 0.5f, l * 0.5f, d, 0.002f, 0.752f, u1 - 0.002f, 0.998f, 1f, 0f, -9f, alpha)
        }
    }
    /** A stick from a to b, [ra] and [rb] thick; kind 0 flat, 1 round. */
    private fun stick(ax: Float, ay: Float, bx: Float, by: Float, ra: Float, rb: Float, kind: Int, r: Float, g: Float, b: Float, a: Float) {
        val l = hypot(bx - ax, by - ay) + 1e-5f; val nx = -(by - ay) / l; val ny = (bx - ax) / l; val up = if (nx * 0.62f + ny * 0.5f < 0f) -1f else 1f; val u = kind * 10f + 5f
        fun p(end: Int, s: Float) { val x = if (end == 0) ax else bx; val y = if (end == 0) ay else by; val q = if (end == 0) ra else rb; dot(x + nx * s * q * up, y + ny * s * q * up, u, s, r, g, b, a) }
        p(0, -1f); p(1, -1f); p(1, 1f); p(0, -1f); p(1, 1f); p(0, 1f)
    }
    private fun ball(x: Float, y: Float, q: Float, kind: Int, r: Float, g: Float, b: Float, a: Float) { fun p(i: Int, j: Int) { dot(x + i * q, y + j * q, kind * 10f + 5f + i, j.toFloat(), r, g, b, a) }; p(-1, -1); p(1, -1); p(1, 1); p(-1, -1); p(1, 1); p(-1, 1) }
    private val a3 = FloatArray(3); private val b3 = FloatArray(3)

    /** Draws the next picture; always ready. */
    /** The cover and the whole screen draw on their own threads, but they share the pond: one after the other. */
    fun frame(dt: Float): Boolean = synchronized(world) { paint(dt) }
    private fun paint(dt: Float): Boolean {
        world.flee = flee; world.step(dt); aim(dt); world.water.upload(); val t = world.time
        GL.glDisable(GL.GL_DEPTH_TEST); GL.glDisable(GL.GL_CULL_FACE); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, waveT); GL.glPixelStorei(GL.GL_UNPACK_ALIGNMENT, 4); GL.glTexSubImage2D(GL.GL_TEXTURE_2D, 0, 0, 0, world.water.w, world.water.h, GL.GL_RED, GL.GL_FLOAT, calmed(world.water.bytes))
        val nw = max(2, (w * detail.under).toInt()); val nh = max(2, (h * detail.under).toInt())
        if (nw != uw || nh != uh) {
            uw = nw; uh = nh; if (underT != 0) { GL.glDeleteTextures(1, intArrayOf(underT), 0); GL.glDeleteFramebuffers(1, intArrayOf(under), 0) }
            underT = gen(GL::glGenTextures); GL.glBindTexture(GL.GL_TEXTURE_2D, underT); GL.glTexImage2D(GL.GL_TEXTURE_2D, 0, GL.GL_RGBA8, uw, uh, 0, GL.GL_RGBA, GL.GL_UNSIGNED_BYTE, null); wrap(GL.GL_LINEAR)
            under = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, under); GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_COLOR_ATTACHMENT0, GL.GL_TEXTURE_2D, underT, 0)
        }
        // ---- below the surface
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, under); GL.glViewport(0, 0, uw, uh); GL.glDisable(GL.GL_BLEND)
        begin(floorP); use(floorP, "uFloor", 0, floorT); use(floorP, "uDepth", 1, depthT); use(floorP, "uLight", 2, lightT); square()
        GL.glEnable(GL.GL_BLEND); GL.glBlendFunc(GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA)
        // shadows on the bottom: of the koi, of what floats, of rod and line
        GL.glBlendFuncSeparate(GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ZERO, GL.GL_ONE)
        for (k in world.koi) { spine(k); val fall = 1.12f + k.z; val lod = 2.6f + 1.4f * fall; body(k, lod, -0.50f * fall, -0.42f * fall, 1.06f, 0.50f); fins(k, lod, -0.50f * fall, -0.42f * fall, 0.30f) }
        GL.glUseProgram(shadeP.id); use(shadeP, "uPic", 0, koiT); flush(shadeP)
        world.floaters { kind, x, y, s, turn, _ -> cell(kind) { u0, v0, u1, v1, z -> sprite(x - 0.52f, y - 0.44f, s * z, s * z, turn, u0, v0, u1, v1, 4.0f, 0f, 0f, 0.55f) } }
        GL.glUseProgram(shadeP.id); use(shadeP, "uPic", 0, lilyT); flush(shadeP)
        for (i in 0 until 10) { world.rod(i / 10f, a3); world.rod((i + 1) / 10f, b3); val fa = a3[2] + 1.0f; val fb = b3[2] + 1.0f; if (a3[0] - 0.62f * fa > -0.9f) stick(a3[0] - 0.62f * fa, a3[1] - 0.50f * fa, b3[0] - 0.62f * fb, b3[1] - 0.50f * fb, 0.030f, 0.022f, 0, 0f, 0f, 0f, 0.20f) }
        flush(lineP)
        // the deep ones first; alpha says where a koi is, because there is less water above it than above the bottom
        GL.glBlendFuncSeparate(GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA)
        for (k in world.koi.sortedBy { it.z }) { spine(k); fins(k, 0f, 0f, 0f, 0.92f); body(k, 0f, 0f, 0f, 1f, 1f) }
        GL.glUseProgram(koiP.id); use(koiP, "uPic", 0, koiT); use(koiP, "uScales", 1, scalesT); flush(koiP)
        // ---- the surface
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h); GL.glDisable(GL.GL_BLEND)
        begin(waterP); use(waterP, "uUnder", 0, underT); use(waterP, "uDepth", 1, depthT); use(waterP, "uWave", 2, waveT); GL.glUniform2f(waterP["uCell"], 6.4f / world.water.w, 13.8f / world.water.h); square()
        GL.glEnable(GL.GL_BLEND); GL.glBlendFunc(GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA)
        for (c in world.crumbs()) ball(c[0], c[1], 0.030f * c[2] + 0.001f, 2, 0.34f, 0.16f, 0.05f, 1f); flush(lineP)
        world.floaters { kind, x, y, s, turn, high -> val f = EYE / (EYE - high - world.water.at(x, y)); cell(kind) { u0, v0, u1, v1, z -> sprite(x * f, y * f, s * z, s * z, turn, u0, v0, u1, v1, 1f, 0f, 0f, 1f) } }
        GL.glUseProgram(floatP.id); use(floatP, "uPic", 0, lilyT); flush(floatP)
        if (world.inWater) bobber()
        // ---- stones, dock and the fisherman
        begin(overP); use(overP, "uOver", 0, overT); use(overP, "uMan", 1, manT); val pose = world.lift.coerceIn(0f, 1f) * 11f; val at = min(10, pose.toInt()); GL.glUniform4f(overP["uBox"], 0.10f, 0.22f, 0.33f, 0.18f); GL.glUniform3f(overP["uPose"], at.toFloat(), at + 1f, pose - at); square()
        // ---- rod and line
        for (i in 0 until 14) { world.rod(i / 14f, a3); world.rod((i + 1) / 14f, b3); val fa = EYE / (EYE - a3[2]); val fb = EYE / (EYE - b3[2]); val ring = if (i % 3 == 2) 0.72f else 1f; stick(a3[0] * fa, a3[1] * fa, b3[0] * fb, b3[1] * fb, pMix(0.0230f, 0.0080f, i / 14f) * fa, pMix(0.0230f, 0.0080f, (i + 1) / 14f) * fb, 1, 0.55f * ring, 0.33f * ring, 0.11f * ring, 1f) }
        world.rod(1f, a3); val x0 = a3[0]; val y0 = a3[1]; val z0 = a3[2]; val x1 = world.floatX; val y1 = world.floatY; val z1 = world.floatZ + 0.06f; val slack = if (world.bow > 0.3f) 0.02f else 0.16f; var px = x0 * EYE / (EYE - z0); var py = y0 * EYE / (EYE - z0)
        for (i in 1..12) { val s = i / 12f; val z = pMix(z0, z1, s) - slack * 4f * s * (1f - s); val f = EYE / (EYE - z); val sway = 0.02f * sin(t * 1.3f + s * 3f) * s * (1f - s) * 4f; val x = (pMix(x0, x1, s) + sway) * f; val y = (pMix(y0, y1, s) + slack * 0.5f * s * (1f - s)) * f; stick(px, py, x, y, 0.0055f, 0.0055f, 0, 0.80f, 0.84f, 0.80f, 0.62f); px = x; py = y }
        if (!world.inWater) bobber() ; flush(lineP)
        GL.glBlendFunc(GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA); begin(airP); square(); GL.glBindVertexArray(0); return true
    }
    private fun bobber() { val z = world.floatZ; val f = EYE / (EYE - z); ball(world.floatX * f, world.floatY * f, 0.062f * f * (if (z < -0.05f) max(0.45f, 1f + (z + 0.05f) * 5f) else 1f), 3, 1f, 1f, 1f, 1f); flush(lineP) }
    private fun square() { GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4) }
    /** Where a floating thing is in its picture: four pads, two flowers, and eight petals and leaves. */
    private inline fun cell(kind: Int, put: (Float, Float, Float, Float, Float) -> Unit) {
        val t = 1f / 3f
        if (kind < 6) { val i = kind % 3; val j = kind / 3; put(i * t, j * t, (i + 1) * t, (j + 1) * t, 1f) }
        else { val k = kind - 6; val i = if (k < 4) k % 2 else 2 + k % 2; val j = if (k < 4) k / 2 else (k - 4) / 2; put(i * t / 2f, 2f * t + j * t / 2f, (i + 1) * t / 2f, 2f * t + (j + 1) * t / 2f, 1f) }
    }

    // ------------------------------------------------ fingers
    private var held = false; private var lastX = 0f; private var lastY = 0f; private var way = 0f
    private fun spotX(x: Float) = (x - view[2]) / view[0]
    private fun spotY(y: Float) = (y - view[3]) / view[1]
    /** A finger comes down, slides or ([down] = false) leaves; both -1..1 and up is positive. It draws real waves. */
    fun finger(x: Float, y: Float, down: Boolean): Unit = synchronized(world) { slide(x, y, down) }
    private fun slide(x: Float, y: Float, down: Boolean) {
        if (!down) { held = false; return }
        val px = spotX(x); val py = spotY(y); if (!held) { held = true; lastX = px; lastY = py; way = 0f; return }
        val d = hypot(px - lastX, py - lastY); way += d; if (way < 0.12f) return
        val n = (d / 0.08f).toInt().coerceIn(1, 10); for (i in 1..n) world.water.press(pMix(lastX, px, i / n.toFloat()), pMix(lastY, py, i / n.toFloat()), 0.09f, min(0.012f, 0.004f + d * 0.030f) / sqrt(n.toFloat()))
        if (world.koi.any { it.fear < 0.5f && hypot(it.x - px, it.y - py) < 0.75f }) frightened = true
        world.scare(px, py, 0.75f); lastX = px; lastY = py
    }
    /** A tap: on the man he casts again, on the water a little food falls in. True for the man. */
    fun touch(x: Float, y: Float): Boolean = synchronized(world) { tap(x, y) }
    private fun tap(x: Float, y: Float): Boolean {
        val px = spotX(x); val py = spotY(y); if (abs(px - MAN_X) < 0.75f && abs(py - DOCK_Y) < 0.65f) { world.cast(); return true }
        if (px > shoreL(py) && px < shoreR(py)) world.feed(px, py); return false
    }
    private companion object { const val SPINE = 22 }
}
