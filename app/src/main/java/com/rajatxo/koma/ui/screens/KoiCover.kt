package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.view.HapticFeedbackConstants
import android.view.TextureView
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.rajatxo.koma.R
import java.lang.ref.SoftReference
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.roundToInt

// The koi pond cover on the Detox page: the view it is drawn into, and its pictures. The scene itself is in KoiPond.kt.

/** The living koi pond cover. [active] = false lets it rest. When the phone cannot draw it, [onFailed] brings the old picture back. */
@Composable
internal fun KoiCover(modifier: Modifier = Modifier, active: () -> Boolean, onFailed: () -> Unit = {}) {
    val quality = SceneQualityStore.get(LocalContext.current)
    val fail by rememberUpdatedState(onFailed)
    key(quality) {
        var ready by remember { mutableStateOf(false) }
        var view by remember { mutableStateOf<PondView?>(null) }
        val run by rememberUpdatedState(restingCover(quality, { ready }, active))
        val shown by animateFloatAsState(if (ready) 1f else 0f, tween(420), label = "pond")
        LaunchedEffect(view) { snapshotFlow { run() }.collect { view?.awake(it) } }
        Box(modifier) {
            if (shown < 1f) CoverStillImage(CoverStill.key("pond", quality))
            AndroidView(factory = { c -> PondView(c, false, quality, { ready = true }, { fail() }).also { view = it } }, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = shown })
        }
    }
}

/** What the choices mean here: how fine the world below the water is, how fine the waves are, and how many koi there are. */
private fun pondDetail(q: SceneQuality) = when (q) {
    SceneQuality.VERY_LIGHT -> PondDetail(under = 0.6f, waves = 48, koi = 7)
    SceneQuality.LIGHT -> PondDetail(under = 0.72f, waves = 60, koi = 8)
    SceneQuality.LOW -> PondDetail(under = 0.85f, waves = 72, koi = 9)
    SceneQuality.HIGH -> PondDetail(under = 1f, waves = 96, koi = 10)
    SceneQuality.MAX -> PondDetail(under = 1f, waves = 128, koi = 11)
}
private fun pondWidth(q: SceneQuality) = when (q) { SceneQuality.VERY_LIGHT -> 480f; SceneQuality.LIGHT -> 600f; SceneQuality.LOW -> 720f; SceneQuality.HIGH -> 900f; SceneQuality.MAX -> 1080f }

/** The eight pictures in drawable-nodpi. They stay in memory only as long as there is room, so the full screen opens fast. */
internal object PondPictures {
    private var kept: SoftReference<PondArt>? = null
    @Synchronized fun get(context: Context): PondArt {
        kept?.get()?.let { return it }
        val res = context.applicationContext.resources
        fun pic(id: Int): PondPic {
            val b = checkNotNull(BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = Bitmap.Config.ARGB_8888 })) { "A pond picture is missing" }
            val data = ByteBuffer.allocateDirect(b.width * b.height * 4).order(ByteOrder.nativeOrder()); b.copyPixelsToBuffer(data); data.rewind()
            return PondPic(b.width, b.height, data).also { b.recycle() }
        }
        return PondArt(
            pic(R.drawable.pond_floor), pic(R.drawable.pond_depth), pic(R.drawable.pond_over), pic(R.drawable.pond_man),
            pic(R.drawable.pond_koi), pic(R.drawable.pond_scales), pic(R.drawable.pond_lily), pic(R.drawable.pond_light),
        ).also { kept = SoftReference(it) }
    }
}

/** A picture that draws itself on its own thread. */
internal class PondView(context: Context, private val full: Boolean, private val q: SceneQuality, private val onReady: () -> Unit, private val onFail: () -> Unit) : TextureView(context), TextureView.SurfaceTextureListener {
    private var painter: Painter? = null
    @Volatile private var awake = true
    @Volatile private var windowShown = true
    @Volatile private var viewShown = true
    @Volatile private var focused = true

    init { surfaceTextureListener = this; isOpaque = true }

    /** Height of the cover as a part of the screen: the whole screen starts exactly there. */
    @Volatile var coverPart = COVER_HEIGHT_FRACTION
    /** Set while the session closes: the koi dart off. */
    @Volatile var flee = false
    private val touches = java.util.concurrent.ConcurrentLinkedQueue<FloatArray>()

    fun awake(on: Boolean) { awake = on }

    /** A finger at (x, y), both 0..1 from the top left. */
    fun touch(x: Float, y: Float) { touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f, 0f)) }
    /** The same finger while it is down, slides, and ([down] = false) leaves. */
    fun finger(x: Float, y: Float, down: Boolean) { touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f, if (down) 1f else 2f)) }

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

    private inner class Painter(private val surface: SurfaceTexture, width: Int, height: Int) : Thread("KomaPond") {
        @Volatile var quit = false
        private val pace = ReadingPace(!q.live)
        @Volatile private var size = width.toLong() shl 32 or height.toLong()
        private var display = EGL14.EGL_NO_DISPLAY; private var egl = EGL14.EGL_NO_CONTEXT; private var window = EGL14.EGL_NO_SURFACE

        fun resize(w: Int, h: Int) { size = w.toLong() shl 32 or h.toLong() }

        override fun run() {
            try {
                if (open()) loop() else post { if (!quit) onFail() }
            } catch (t: Throwable) {
                android.util.Log.w("KomaPond", "The pond cannot be drawn here", t)
                post { if (!quit) onFail() }
            } finally { close(); surface.release() }
        }

        private fun open(): Boolean {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val v = IntArray(2)
            if (!EGL14.eglInitialize(display, v, 0, v, 1)) return false
            val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            for (samples in intArrayOf(0)) for (depth in intArrayOf(0)) {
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
            val s = size; val w = (s shr 32).toInt(); val h = s.toInt(); val k = min(1f, pondWidth(q) * pace.pixels / w)
            surface.setDefaultBufferSize((w * k).roundToInt().coerceAtLeast(2), (h * k).roundToInt().coerceAtLeast(2))
        }

        private fun loop() {
            val pond = KoiPond(PondPictures.get(context), pondDetail(q), full, coverPart)
            if (quit) return
            pond.create()
            val real = IntArray(2); var seen = size; var last = System.nanoTime(); var shown = false; var kept = false
            val still = CoverStill.key("pond", q)
            fun keep() { kept = true; if (!full && pond.frame(0.001f)) CoverStill.take(context, still, real[0], real[1]) }
            while (!quit) {
                val resting = !awake || !windowShown || !viewShown || !focused
                if (shown && resting) { if (!kept && CoverStill.due(still)) keep(); kept = true; sleep(120); last = System.nanoTime(); pace.reset(); continue }
                if (seen != size) { seen = size; scaleSurface() }
                EGL14.eglQuerySurface(display, window, EGL14.EGL_WIDTH, real, 0); EGL14.eglQuerySurface(display, window, EGL14.EGL_HEIGHT, real, 1)
                pond.size(real[0], real[1]); pond.flee = flee
                while (shown) { val p = touches.poll() ?: break; if (p[2] > 0f) { pond.finger(p[0], p[1], p[2] < 1.5f); continue }; val man = pond.touch(p[0], p[1]); post { performHapticFeedback(if (man) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.KEYBOARD_TAP) } }
                if (pond.frightened) { pond.frightened = false; post { performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
                val now = System.nanoTime()
                if (shown && pace.tick(now - last)) { scaleSurface(); if (pace.ease >= 3) SceneQualityStore.tooSlow(context, q) }
                val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.05f); last = now
                // the still part is prepared piece by piece, and slowly while another page is on the screen
                if (!pond.frame(dt)) { sleep(if (resting) 40 else 4); last = System.nanoTime(); continue }
                if (!EGL14.eglSwapBuffers(display, window)) return
                kept = false
                if (!shown) { shown = true; pace.reset(); post { onReady() } }
                val left = (pace.frameNs - (System.nanoTime() - now)) / 1_000_000L
                if (left > 0) sleep(left)
            }
            if (shown && !kept) keep()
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
