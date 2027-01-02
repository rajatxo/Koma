package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.view.TextureView
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// The Reading cover on the Detox page. The scene itself is in ReadingGarden.kt; here are the view it is drawn into and
// the few pictures which the phone paints for it: the print of the book, and wings and body of the butterflies.

/** The living Reading cover. [active] = false lets it rest. When the phone cannot draw it, [onFailed] brings the old picture back. */
@Composable
internal fun ReadingCover(modifier: Modifier = Modifier, active: () -> Boolean, onFailed: () -> Unit = {}) {
    val quality = SceneQualityStore.get(LocalContext.current)
    val run by rememberUpdatedState(active)
    val fail by rememberUpdatedState(onFailed)
    key(quality) {
        var ready by remember { mutableStateOf(false) }
        var view by remember { mutableStateOf<ReadingView?>(null) }
        val shown by animateFloatAsState(if (ready) 1f else 0f, tween(420), label = "reading")
        LaunchedEffect(view) { snapshotFlow { run() }.collect { view?.awake(it) } }
        AndroidView(factory = { c -> ReadingView(c, quality, { ready = true }, { fail() }).also { view = it } }, modifier = modifier.graphicsLayer { alpha = shown })
    }
}

/** What the three choices mean here. Only the flowers, the butterflies and the light cost anything while it runs. */
private fun detailOf(q: SceneQuality) = when (q) {
    SceneQuality.LOW -> GardenDetail(blades = 120_000, tiles = 2, shadow = 1024, petal = 4)
    SceneQuality.HIGH -> GardenDetail(blades = 180_000, tiles = 2, shadow = 1280, petal = 5)
    SceneQuality.MAX -> GardenDetail(blades = 230_000, tiles = 2, shadow = 1536, petal = 7)
}
private fun widthOf(q: SceneQuality) = when (q) { SceneQuality.LOW -> 720f; SceneQuality.HIGH -> 900f; SceneQuality.MAX -> 1080f }

/** Starts with 60 pictures a second. A phone which cannot keep up gets 30, and then fewer pixels. */
private class ReadingPace {
    var ease = 0; private set
    private var slow = 0; private var seen = 0
    val frameNs get() = if (ease == 0) 16_600_000L else 33_000_000L
    val pixels get() = if (ease >= 3) 0.66f else if (ease == 2) 0.82f else 1f
    fun reset() { slow = 0; seen = 0 }
    /** True when the number of pixels has just changed. */
    fun tick(realNs: Long): Boolean {
        if (realNs > 400_000_000L) { reset(); return false }
        if (++seen < 60) return false
        slow = if (realNs > frameNs * 135 / 100) min(slow + 2, 60) else max(slow - 1, 0)
        if (slow < 60 || ease >= 3) return false
        ease++; reset(); return ease >= 2
    }
}

/** A picture that draws itself on its own thread. */
private class ReadingView(context: Context, private val q: SceneQuality, private val onReady: () -> Unit, private val onFail: () -> Unit) : TextureView(context), TextureView.SurfaceTextureListener {
    private var painter: Painter? = null
    @Volatile private var awake = true
    @Volatile private var windowShown = true
    @Volatile private var viewShown = true
    @Volatile private var focused = true

    init { surfaceTextureListener = this; isOpaque = true }

    fun awake(on: Boolean) { awake = on }

    override fun onWindowVisibilityChanged(visibility: Int) { super.onWindowVisibilityChanged(visibility); windowShown = visibility == VISIBLE }
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) { super.onWindowFocusChanged(hasWindowFocus); focused = hasWindowFocus }
    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this) viewShown = visibility == VISIBLE
    }
    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) { painter = Painter(surface, width, height).also { it.start() } }
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) { painter?.resize(width, height) }
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val p = painter ?: return true
        painter = null
        p.quit = true
        return false                                      // the painter lets go of the surface itself, when it is done with it
    }

    private inner class Painter(private val surface: SurfaceTexture, width: Int, height: Int) : Thread("KomaReading") {
        @Volatile var quit = false
        private val pace = ReadingPace()
        @Volatile private var size = width.toLong() shl 32 or height.toLong()
        private var display = EGL14.EGL_NO_DISPLAY; private var egl = EGL14.EGL_NO_CONTEXT; private var window = EGL14.EGL_NO_SURFACE

        fun resize(w: Int, h: Int) { size = w.toLong() shl 32 or h.toLong() }

        override fun run() {
            try {
                if (open()) loop() else post { if (!quit) onFail() }
            } catch (t: Throwable) {
                android.util.Log.w("KomaReading", "The Reading scene cannot be drawn here", t)
                post { if (!quit) onFail() }
            } finally { close(); surface.release() }
        }

        private fun open(): Boolean {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val v = IntArray(2)
            if (!EGL14.eglInitialize(display, v, 0, v, 1)) return false
            val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            for (samples in intArrayOf(q.samples, 2, 0)) for (depth in intArrayOf(24, 16)) {
                if (found[0] != null) break
                val want = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, depth,
                    EGL14.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL14.EGL_SAMPLES, samples, EGL14.EGL_NONE,
                )
                if (!EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) || n[0] == 0) found[0] = null
            }
            val config = found[0] ?: return false
            egl = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            if (egl == EGL14.EGL_NO_CONTEXT) return false
            scaleSurface()
            window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
            return window != EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(display, window, window, egl)
        }

        private fun scaleSurface() {
            val s = size; val w = (s shr 32).toInt(); val h = s.toInt(); val k = min(1f, widthOf(q) * pace.pixels / w)
            surface.setDefaultBufferSize((w * k).roundToInt().coerceAtLeast(2), (h * k).roundToInt().coerceAtLeast(2))
        }

        private fun loop() {
            val garden = ReadingGarden(ReadingArt.all, detailOf(q))
            if (quit) return
            garden.create()
            val real = IntArray(2); var seen = size; var last = System.nanoTime(); var shown = false
            while (!quit) {
                val resting = !awake || !windowShown || !viewShown || !focused
                if (shown && resting) { sleep(120); last = System.nanoTime(); pace.reset(); continue }
                if (seen != size) { seen = size; scaleSurface() }
                EGL14.eglQuerySurface(display, window, EGL14.EGL_WIDTH, real, 0); EGL14.eglQuerySurface(display, window, EGL14.EGL_HEIGHT, real, 1)
                garden.size(real[0], real[1])
                val now = System.nanoTime()
                if (shown && pace.tick(now - last)) scaleSurface()
                val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.05f); last = now
                // the still part is prepared piece by piece, and slowly while another page is on the screen
                if (!garden.frame(dt)) { sleep(if (resting) 40 else 4); last = System.nanoTime(); continue }
                if (!EGL14.eglSwapBuffers(display, window)) return
                if (!shown) { shown = true; pace.reset(); post { onReady() } }
                val left = (pace.frameNs - (System.nanoTime() - now)) / 1_000_000L
                if (left > 0) sleep(left)
            }
        }

        private fun close() {
            if (display == EGL14.EGL_NO_DISPLAY) return
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, window)
            if (egl != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, egl)
            EGL14.eglReleaseThread()
        }
    }
}

// ---------------------------------------------------------------- what the phone paints once

internal object ReadingArt {
    const val UNIT = 150f; const val ROOT_X = 20f; const val ROOT_Y = 154f            // size of a wing, and where it is joined to the body
    private const val WING_W = 184; private const val WING_H = 288; private const val BODY_W = 80
    private const val PRINT_W = 1536; private const val PRINT_H = 1088
    private const val TURN = (2 * PI).toFloat()
    private val SIDES = intArrayOf(-1, 1)
    private fun soften(from: Float, to: Float, x: Float): Float { val t = ((x - from) / (to - from)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

    /** Painted when it is needed for the first time, on the thread of the scene. */
    val all: GardenArt by lazy {
        val b = Bitmap.createBitmap(BODY_W, WING_H, Bitmap.Config.ARGB_8888); paintBody(Canvas(b))
        GardenArt(print(), PRINT_W, PRINT_H, bytes(paintWing()), WING_W, WING_H, bytes(b), BODY_W, WING_H)
    }

    private fun bytes(b: Bitmap): ByteBuffer {
        val p = IntArray(b.width * b.height); b.getPixels(p, 0, b.width, 0, 0, b.width, b.height); val o = ByteBuffer.allocateDirect(p.size * 4).order(ByteOrder.nativeOrder())
        for (c in p) { o.put((c shr 16).toByte()); o.put((c shr 8).toByte()); o.put(c.toByte()); o.put((c ushr 24).toByte()) }
        b.recycle(); return o
    }

    /** Both pages, side by side: white print on black, set in even lines like in a real book. */
    private fun print(): ByteBuffer {
        val b = Bitmap.createBitmap(PRINT_W, PRINT_H, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.BLACK)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.SERIF; textSize = 22f }; val words = STORY.split(' '); val half = PRINT_W / 2; val wide = 592f; var k = 0
        for (page in 0..1) {
            val x0 = page * half + (if (page == 0) 96f else 80f); var y = 103f
            for (row in 0 until 36) {
                val indent = if (row % 9 == 0) 34f else 0f; val end = row % 9 == 8; val line = ArrayList<String>(); var full = 0f; val space = 5f
                while (true) { val w = words[k % words.size]; val l = ink.measureText(w); if (indent + full + l + space * line.size > wide * (if (end) 0.66f else 1f)) break; line.add(w); full += l; k++ }
                val gap = if (end) 6f else (wide - indent - full) / max(1, line.size - 1); var x = x0 + indent
                for (w in line) { c.drawText(w, x, y, ink); x += ink.measureText(w) + gap }
                y += 25.5f
            }
            c.drawText((46 + page).toString(), page * half + 372f, 1036f, ink)
        }
        val p = IntArray(PRINT_W * PRINT_H); b.getPixels(p, 0, PRINT_W, 0, 0, PRINT_W, PRINT_H); b.recycle()
        val o = ByteBuffer.allocateDirect(p.size).order(ByteOrder.nativeOrder()); for (v in p) o.put(v.toByte()); return o
    }

    private const val STORY = "The morning came slowly over the meadow, and nobody was in a hurry. She sat down in the grass, opened the book " +
        "where a petal had marked the page, and let the world grow quiet around her. The wind turned no leaves today. " +
        "It only moved the blossoms a little, as if it was reading over her shoulder and did not want to disturb. There " +
        "was a time for messages and a time for noise, but it was not now. Now there was light on the paper, the smell " +
        "of warm grass, and one sentence after another, each of them waiting patiently until it was her turn to be " +
        "read. Two white butterflies came by, chased each other across the margin, and were gone again before the " +
        "chapter ended."

    // The wings' outlines, in hundredths of a wing; the body lies on x = 0 and looks up.
    private val fore = Path().apply { moveTo(2f, -13f); cubicTo(18f, -46f, 52f, -83f, 88f, -88f); cubicTo(99f, -89f, 103f, -80f, 101f, -69f); cubicTo(98f, -52f, 92f, -36f, 85f, -20f); cubicTo(80f, -7f, 66f, -1f, 48f, 2f); cubicTo(30f, 4f, 14f, 4f, 2f, 3f); close() }
    private val hind = Path().apply { moveTo(2f, -4f); cubicTo(26f, -9f, 58f, -8f, 74f, 8f); cubicTo(83f, 20f, 82f, 36f, 76f, 49f); cubicTo(69f, 63f, 56f, 74f, 43f, 74f); cubicTo(29f, 73f, 17f, 58f, 10f, 40f); cubicTo(6f, 29f, 3f, 20f, 2f, 12f); close() }
    private val foreVeins = arrayOf(
        floatArrayOf(3f, -11f, 22f, -40f, 50f, -62f), floatArrayOf(3f, -7f, 26f, -24f, 52f, -38f), floatArrayOf(50f, -62f, 55f, -51f, 52f, -38f),          // the cell
        floatArrayOf(36f, -51f, 60f, -73f, 86f, -87f), floatArrayOf(50f, -62f, 74f, -77f, 97f, -87f), floatArrayOf(54f, -56f, 78f, -68f, 102f, -75f), floatArrayOf(54f, -48f, 76f, -55f, 100f, -61f),
        floatArrayOf(52f, -38f, 74f, -43f, 95f, -45f), floatArrayOf(44f, -33f, 66f, -31f, 89f, -30f), floatArrayOf(30f, -25f, 54f, -17f, 80f, -12f), floatArrayOf(3f, -3f, 30f, -6f, 62f, -1f),
    )
    private val hindVeins = arrayOf(
        floatArrayOf(3f, -1f, 20f, -3f, 40f, 6f), floatArrayOf(3f, 4f, 16f, 14f, 32f, 24f), floatArrayOf(40f, 6f, 41f, 16f, 32f, 24f),
        floatArrayOf(18f, -2f, 46f, -7f, 72f, 7f), floatArrayOf(40f, 6f, 60f, 10f, 80f, 24f), floatArrayOf(41f, 14f, 60f, 24f, 79f, 41f), floatArrayOf(37f, 21f, 54f, 36f, 70f, 59f),
        floatArrayOf(32f, 24f, 46f, 44f, 55f, 71f), floatArrayOf(24f, 19f, 32f, 42f, 41f, 74f), floatArrayOf(4f, 8f, 14f, 32f, 26f, 68f),
    )

    private fun onRoot(c: Canvas) { c.translate(ROOT_X, ROOT_Y); c.scale(UNIT / 100f, UNIT / 100f) }

    // small smooth noise for the scales and the fur
    private fun dot(x: Int, y: Int): Float { var h = x * 374761393 + y * 668265263; h = (h xor (h ushr 13)) * 1274126177; return ((h xor (h ushr 16)) and 0xFFFF) / 65535f }
    private fun noise(x: Float, y: Float): Float {
        val ix = floor(x).toInt(); val iy = floor(y).toInt(); val fx = soften(0f, 1f, x - ix); val fy = soften(0f, 1f, y - iy)
        val a = dot(ix, iy) + (dot(ix + 1, iy) - dot(ix, iy)) * fx; val b = dot(ix, iy + 1) + (dot(ix + 1, iy + 1) - dot(ix, iy + 1)) * fx; return a + (b - a) * fy
    }

    /** One wing, pixel by pixel: powdery scales, veins standing out of the sheet, grey dust at the root and the tip, thin see-through edges. */
    private fun paintWing(): Bitmap {
        val w = WING_W; val h = WING_H
        fun layer(f: (Canvas) -> Unit): IntArray { val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); onRoot(c); f(c); return IntArray(w * h).also { b.getPixels(it, 0, w, 0, 0, w, h); b.recycle() } }
        fun lines(c: Canvas, veins: Array<FloatArray>, wide: Float, soft: Float) {
            val l = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeWidth = wide; color = Color.BLACK; if (soft > 0f) maskFilter = BlurMaskFilter(soft, BlurMaskFilter.Blur.NORMAL) }
            for (v in veins) { val a = Path(); a.moveTo(v[0], v[1]); a.quadTo(v[2], v[3], v[4], v[5]); c.drawPath(a, l) }
        }
        val out = IntArray(w * h)
        for (part in 0..1) {                                                                     // the front wing lies over the rear one
            val shape = if (part == 0) hind else fore; val veins = if (part == 0) hindVeins else foreVeins
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
            val mask = layer { it.drawPath(shape, fill) }
            val inner = layer { c -> c.drawPath(shape, Paint(fill).apply { maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL) }) }
            val thin = layer { lines(it, veins, 0.75f, 0f) }; val wide = layer { lines(it, veins, 2.6f, 2.6f) }
            val under = if (part == 0) layer { c -> c.drawPath(fore, Paint(fill).apply { maskFilter = BlurMaskFilter(5f, BlurMaskFilter.Blur.NORMAL) }) } else null
            for (y in 0 until h) for (x in 0 until w) {
                val n = y * w + x; val m = (mask[n] ushr 24) / 255f; if (m <= 0f) continue
                val ux = (x - ROOT_X) / UNIT * 100f; val uy = (y - ROOT_Y) / UNIT * 100f; val far = hypot(ux, uy); val way = atan2(uy, ux)
                val deep = ((inner[n] ushr 24) / 255f - 0.5f) * 2f                                   // 0 at the edge, 1 inside
                val line = (thin[n] ushr 24) / 255f; val ridge = (wide[n] ushr 24) / 255f
                val right = if (x + 1 < w) (wide[n + 1] ushr 24) / 255f else 0f; val below = if (y + 1 < h) (wide[n + w] ushr 24) / 255f else 0f
                val relief = (ridge - right) * 1.1f - (ridge - below) * 1.1f                          // light from the top right on the veins
                val scales = noise(far * 1.1f, way * 70f) * 0.55f + noise(ux * 1.7f, uy * 1.7f) * 0.45f; val cloud = noise(ux * 0.07f + 9f, uy * 0.07f + part * 7f)
                var l = 0.925f + 0.065f * scales + 0.035f * cloud + 0.35f * relief - 0.05f * (1f - ridge) * soften(0f, 1f, deep)
                l *= 1f - 0.36f * line * (1f - 0.35f * far / 130f)
                val root = exp(-far / 15f) * (0.55f + 0.6f * noise(far * 0.5f, way * 26f))
                val tip = if (part == 1) soften(104f, 134f, far + 9f * noise(ux * 0.22f, uy * 0.22f)) * (0.35f + 0.35f * scales) else 0f
                val rim = (1f - soften(0f, 0.22f, deep)) * (0.16f + 0.18f * scales)
                val dust = (root * 0.85f + tip * 0.55f + rim).coerceIn(0f, 0.85f)
                var r = 1.0f * l; var g = 0.984f * l; var b = 0.968f * l
                r += (0.36f - r) * dust; g += (0.43f - g) * dust; b += (0.41f - b) * dust
                if (under != null) { val k = 1f - 0.30f * (under[n] ushr 24) / 255f; r *= k; g *= k; b *= k }
                val a = m * (0.90f + 0.10f * soften(0f, 0.5f, deep)) * (1f - 0.07f * scales)
                val old = out[n]; val oa = (old ushr 24) / 255f * (1f - a); val sum = a + oa
                fun mix(v: Float, s: Int) = ((v.coerceIn(0f, 1f) * 255f * a + (old shr s and 255) * oa) / sum).toInt().coerceIn(0, 255)
                out[n] = ((sum * 255f).toInt().coerceIn(0, 255) shl 24) or (mix(r, 16) shl 16) or (mix(g, 8) shl 8) or mix(b, 0)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).also { it.setHasMipMap(true) }
    }

    /** Head, furry chest and ringed rear, hair by hair, with a hint of teal. */
    private fun paintBody(c: Canvas) {
        c.translate(BODY_W / 2f, ROOT_Y); c.scale(UNIT / 100f, UNIT / 100f)
        val f = Paint(Paint.ANTI_ALIAS_FLAG); val hair = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        for (s in SIDES) {
            hair.strokeWidth = 0.95f; hair.color = 0xFF4A5650.toInt(); val a = Path(); a.moveTo(1.4f * s, -22f); a.cubicTo(4f * s, -36f, 9f * s, -47f, 16f * s, -57f); c.drawPath(a, hair)
            hair.strokeWidth = 2.5f; hair.color = 0xFF39433E.toInt(); c.drawLine(14.6f * s, -54.8f, 16.6f * s, -58f, hair)
        }
        fun tone(x: Float, half: Float, dark: Int, light: Int): Int {
            val k = (0.62f + 0.55f * x / half).coerceIn(0f, 1f)
            fun m(a: Int, b: Int): Int = (a + (b - a) * k).toInt()
            return Color.rgb(m(Color.red(dark), Color.red(light)), m(Color.green(dark), Color.green(light)), m(Color.blue(dark), Color.blue(light)))
        }
        // the rear, in rings
        var y = 6f
        while (y < 43f) { val half = 3.7f * (1f - soften(20f, 46f, y)) + 0.5f; val ring = 0.80f + 0.20f * cos((y - 6f) * TURN / 5.2f); var x = -half; while (x <= half) { val t = tone(x, half, 0xFF26332F.toInt(), 0xFF93ACA2.toInt()); f.color = Color.rgb((Color.red(t) * ring).toInt(), (Color.green(t) * ring).toInt(), (Color.blue(t) * ring).toInt()); c.drawCircle(x, y, 0.55f, f); x += 0.45f }; y += 0.5f }
        f.color = 0xFF3C4B46.toInt(); c.drawOval(-4.4f, -17f, 4.4f, 9f, f); c.drawCircle(0f, -20f, 3.5f, f)
        for (k in 0 until 620) {
            val a = dot(k, 1) * TURN; val d = sqrt(dot(k, 2)); val head = k % 6 == 0; val hx = cos(a) * d * (if (head) 3.1f else 4.5f); val hy = if (head) -20f + sin(a) * d * 3.1f else -4f + sin(a) * d * 12.5f
            val t = tone(hx, 4.5f, 0xFF35504A.toInt(), 0xFFD3EBE0.toInt()); val v = 0.72f + 0.36f * dot(k, 3); hair.strokeWidth = 0.42f + 0.25f * dot(k, 4)
            hair.color = Color.argb(225, (Color.red(t) * v).toInt().coerceIn(0, 255), (Color.green(t) * v).toInt().coerceIn(0, 255), (Color.blue(t) * v).toInt().coerceIn(0, 255))
            c.drawLine(hx, hy, hx * 1.32f + (dot(k, 5) - 0.5f) * 1.4f, hy + 2.4f + 2.2f * dot(k, 6), hair)
        }
        for (s in SIDES) { f.color = 0xFF151C1A.toInt(); c.drawCircle(2.7f * s, -21.2f, 1.55f, f); f.color = 0xC8FFFFFF.toInt(); c.drawCircle(2.7f * s + 0.5f, -21.8f, 0.42f, f) }
    }
}
