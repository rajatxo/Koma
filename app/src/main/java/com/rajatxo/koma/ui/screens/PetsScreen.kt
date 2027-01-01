@file:Suppress("DEPRECATION")

package com.rajatxo.koma.ui.screens

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES30 as GL
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.rajatxo.koma.R
import com.rajatxo.koma.service.FocusService
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.PoppinsFamily
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.*
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

// ---------------------------------------------------------------- the picture on screen

/** Only a window on to [PawStage]: it owns no thread, context or world. If a phone cannot draw, it stays invisible. */
private class PawView(context: Context, val full: Boolean, private val onShown: () -> Unit, val onFail: () -> Unit = {}) : TextureView(context), TextureView.SurfaceTextureListener {
    @Volatile var awake = true
        set(value) { field = value; PawStage.wake() }
    @Volatile var tone = 0
    @Volatile private var windowShown = true
    @Volatile private var viewShown = true
    @Volatile private var focused = true
    private var drawn = false
    private var told = false
    /** Where this picture is on the screen. */
    @Volatile var atX = 0; private set
    @Volatile var atY = 0; private set
    private fun locate() { val at = IntArray(2); getLocationOnScreen(at); atX = at[0]; atY = at[1] }
    /** Called on the main thread when the way back is done and the cover plays again behind this page. */
    @Volatile var onHome: (() -> Unit)? = null
    /** Called on the main thread with the cat which was tapped. */
    @Volatile var onCat: ((Int) -> Unit)? = null
    val showing get() = awake && windowShown && viewShown && focused

    init { PawStage.bind(context); surfaceTextureListener = this; isOpaque = true }

    /** All in 0..1 from the top left. */
    fun tap(x: Float, y: Float) { PawStage.touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f, 0f, 0f, 1f)) }
    fun swipe(x: Float, y: Float, dx: Float, dy: Float) { PawStage.touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f, dx * 2f, -dy * 2f, 0f)) }

    fun tell() { if (!told) { told = true; onShown() } }
    /** Keeps the last cover picture, so that coming back never shows another one first. */
    fun keep() {
        if (full || !drawn || !isAvailable || width < 2 || height < 2) return
        val k = min(1f, 900f / width)
        val picture: Bitmap? = getBitmap((width * k).roundToInt(), (height * k).roundToInt())
        if (picture != null) PawStage.still = picture
    }

    override fun onWindowVisibilityChanged(visibility: Int) { super.onWindowVisibilityChanged(visibility); if (visibility != VISIBLE) keep(); windowShown = visibility == VISIBLE; PawStage.wake() }
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) { super.onWindowFocusChanged(hasWindowFocus); focused = hasWindowFocus; PawStage.wake() }
    override fun onVisibilityChanged(changedView: View, visibility: Int) { super.onVisibilityChanged(changedView, visibility); if (changedView === this) { viewShown = visibility == VISIBLE; PawStage.wake() } }
    override fun onDetachedFromWindow() { keep(); super.onDetachedFromWindow() }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) { locate(); PawStage.attach(this, surface, width, height) }
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) { locate(); if (!full) PawStage.still = null; PawStage.resize(surface, width, height) }
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        drawn = true; tell()
        if (!full) { val at = IntArray(2); getLocationOnScreen(at); PawStage.coverAt = floatArrayOf(at[0].toFloat(), at[1].toFloat(), width.toFloat(), height.toFloat()) }
    }
    /** The stage destroys its EGL surface first and only then releases the texture. */
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean { keep(); PawStage.detach(surface); return false }
}

// ---------------------------------------------------------------- one stage for every picture

private class PawSeat(val view: PawView, val texture: SurfaceTexture, var width: Int, var height: Int) {
    var window: EGLSurface = EGL14.EGL_NO_SURFACE
    var resized = true
    var drawn = false
    var fails = 0
}

private class PawBake(val slot: Int, val tone: Int) { var step = 0 }

private const val IDLE_RELEASE_NS = 90_000_000_000L

/**
 * One render thread and one EGL context for the whole process. TextureViews attach and detach; shaders, meshes,
 * baked ground and the cats stay. Everything marked "render thread" is only ever touched from [run].
 */
private object PawStage {
    @Volatile var still: Bitmap? = null                               // the last cover frame
    @Volatile var coverAt: FloatArray? = null                          // x, y, width, height on screen
    val touches = ConcurrentLinkedQueue<FloatArray>()                  // x, y, dx, dy, tap

    private val jobs = LinkedBlockingQueue<() -> Unit>()
    @Volatile private var worker: Thread? = null
    @Volatile private var app: Context? = null

    // render thread
    private val seats = ArrayList<PawSeat>()
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var egl: EGLContext = EGL14.EGL_NO_CONTEXT
    private lateinit var config: EGLConfig
    private var pbuffer: EGLSurface = EGL14.EGL_NO_SURFACE
    private var renderer: PawRenderer? = null
    private var world: PawWorld? = null
    private var bake: PawBake? = null
    private var q = SceneQuality.LOW
    private val governor = SceneGovernor()
    private var emptySince = System.nanoTime()
    private var refreshed = false
    private var homeAt = 0L
    private var copied = false                                         // the full picture of this moment is there as a texture
    private var coverTop = 0f; private var coverTall = COVER_HEIGHT_FRACTION   // the cover within the full screen, 0..1 from the top
    private var carry = 0L                                             // until then the cover plays on, although its window has no focus yet
    private var recovered = false

    @Synchronized private fun post(job: () -> Unit) {
        if (worker == null) worker = thread(name = "KomaPets") { loop() }
        jobs.add(job)
    }
    fun wake() { if (worker != null) jobs.add {} }

    @Synchronized fun bind(context: Context) {
        if (app != null) return
        val a = context.applicationContext ?: return
        app = a
        a.registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) { if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) post { if (drawable().isEmpty()) closeGl() } }
            override fun onLowMemory() { post { if (drawable().isEmpty()) closeGl() } }
            override fun onConfigurationChanged(newConfig: Configuration) {}
        })
        val wanted = SceneQualityStore.get(a)
        post {
            governor.ease = a.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE).getInt("cats_ease", 0).coerceIn(0, SceneGovernor.MOST)
            if (a.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE).getBoolean("cats_trying", false)) { governor.ease = max(governor.ease, 3); trying(false) }
            if (wanted != q || world != null) { q = wanted; closeGl(); if (seats.isEmpty()) world = null }
        }
    }
    /** Remembers that a start is going on. If the app dies in the middle of it, the next one is gentler. */
    private var trial = 0L
    private fun trying(on: Boolean) { trial = if (on) System.nanoTime() else 0L; app?.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE)?.edit()?.putBoolean("cats_trying", on)?.commit() }
    /** The user picked another quality. */
    fun quality(wanted: SceneQuality) = post { if (wanted != q) { q = wanted; governor.ease = 0; governor.reset(); still = null; closeGl() } }

    /** Compiles the shaders and uploads the meshes ahead of the first look. */
    fun warm() = post {
        if (renderer == null) {
            val me = Thread.currentThread(); me.priority = Thread.MIN_PRIORITY
            try { open() } finally { me.priority = Thread.NORM_PRIORITY }
            emptySince = System.nanoTime()
        }
    }

    fun attach(view: PawView, texture: SurfaceTexture, width: Int, height: Int) = post {
        seats.add(PawSeat(view, texture, width, height))
    }
    fun resize(texture: SurfaceTexture, width: Int, height: Int) = post {
        seats.firstOrNull { it.texture === texture }?.let { it.width = width; it.height = height; it.resized = true }
    }
    fun detach(texture: SurfaceTexture) = post {
        val seat = seats.firstOrNull { it.texture === texture }
        if (seat != null) {
            seats.remove(seat); drop(seat)
        }
        texture.release()
        if (seats.isEmpty()) emptySince = System.nanoTime()
    }
    /** A new full-screen session. A surface which is only rebuilt in the middle of one keeps its place. */
    fun enter() = post { trying(true); land().enter(); refreshed = false; carry = 0L; bake = null; touches.clear() }
    fun end() = post { trying(false); world?.let { if (!it.home) it.end() }; bake = null }
    fun begin() = post { world?.begin() }
    fun leave() = post { world?.leave() }

    private fun screen(): IntArray = app?.let { wholeScreen(it) } ?: Resources.getSystem().displayMetrics.let { m -> intArrayOf(min(m.widthPixels, m.heightPixels), max(m.widthPixels, m.heightPixels)) }
    private fun land(): PawWorld = world ?: screen().let { PawWorld(it[0] / it[1].toFloat()) }.also { world = it }

    private fun live(s: PawSeat) = if (s.view.full) s.view.showing || !s.drawn else s.view.showing || !s.drawn || System.nanoTime() < carry
    private fun drawable(): List<PawSeat> {
        val full = seats.lastOrNull { it.view.full }
        // while the full screen is there, the cover behind it does not draw
        return if (full != null) (if (live(full)) listOf(full) else emptyList()) else seats.filter { live(it) }
    }

    private fun loop() {
        var due = 0L; var last = System.nanoTime()
        while (true) {
            try {
                val busy = drawable().isNotEmpty()
                val wait = if (busy) max(0L, due - System.nanoTime()) else if (seats.isEmpty()) 1_000_000_000L else 100_000_000L
                val job = jobs.poll(wait, TimeUnit.NANOSECONDS)
                if (job != null) { job(); continue }
                if (busy) {
                    val now = System.nanoTime(); val gap = now - last; last = now; due = now + governor.frameNs(q)
                    // painting a new leaf colour takes a little longer and says nothing about the phone
                    if (bake != null || now < carry) governor.reset()
                    else if (governor.tick(q, gap)) {
                        Log.i("KomaPets", "holding back: ${governor.ease}")
                        app?.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE)?.edit()?.putInt("cats_ease", governor.ease)?.apply()
                        for (s in seats) s.resized = true
                    }
                    tick(gap / 1e9f)
                    if (trial != 0L && now - trial > 6_000_000_000L) trying(false)
                } else idle()
            } catch (t: Throwable) {
                Log.w("KomaPets", "The pets cannot be drawn here", t)
                for (s in seats) s.view.post { s.view.onFail() }
                seats.clear(); closeGl()
            }
        }
    }

    private fun idle() {
        if (drawable().isNotEmpty()) return
        val now = System.nanoTime()
        if (renderer != null && now - emptySince > IDLE_RELEASE_NS) closeGl()
    }

    private fun open(): PawRenderer {
        renderer?.let { return it }
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2)
        check(EGL14.eglInitialize(display, v, 0, v, 1)) { "No EGL" }
        val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        for (samples in intArrayOf(q.samples, 2, 0)) if (found[0] == null) {
            val want = intArrayOf(EGL14.EGL_SAMPLE_BUFFERS, min(samples, 1), EGL14.EGL_SAMPLES, samples, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, 24, EGL14.EGL_NONE)
            if (!EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) || n[0] == 0) found[0] = null
        }
        config = checkNotNull(found[0]) { "No EGL config" }
        egl = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        check(egl != EGL14.EGL_NO_CONTEXT) { "No GLES 3 context" }
        pbuffer = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, pbuffer, pbuffer, egl)) { "No pbuffer" }
        val r = PawRenderer(pawParts, q, land())
        r.create(); r.lay()
        renderer = r
        return r
    }

    /** Destroying the context frees every GL object with it. The cats stay where they are. */
    private fun closeGl() {
        renderer = null; bake = null
        if (display == EGL14.EGL_NO_DISPLAY) return
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        for (s in seats) { if (s.window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, s.window); s.window = EGL14.EGL_NO_SURFACE; s.resized = true }
        if (pbuffer != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, pbuffer)
        if (egl != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, egl)
        EGL14.eglReleaseThread()
        display = EGL14.EGL_NO_DISPLAY; egl = EGL14.EGL_NO_CONTEXT; pbuffer = EGL14.EGL_NO_SURFACE
    }

    private fun drop(s: PawSeat) {
        if (display == EGL14.EGL_NO_DISPLAY || s.window == EGL14.EGL_NO_SURFACE) return
        EGL14.eglMakeCurrent(display, pbuffer, pbuffer, egl)
        EGL14.eglDestroySurface(display, s.window); s.window = EGL14.EGL_NO_SURFACE
    }

    private fun lost(s: PawSeat) {
        val error = EGL14.eglGetError()
        if (error == 0x300E && !recovered) { recovered = true; closeGl(); return } // EGL_CONTEXT_LOST
        drop(s); s.resized = true
        check(++s.fails < 4) { "EGL error $error" }
    }

    /** Makes the seat's surface current and returns its real size, or null if that did not work. */
    private fun face(s: PawSeat): IntArray? {
        if (s.resized) {
            val most = (if (s.view.full) q.fullWidth else q.coverWidth) * governor.pixels()
            val k = min(1f, most / s.width)
            s.texture.setDefaultBufferSize((s.width * k).roundToInt().coerceAtLeast(2), (s.height * k).roundToInt().coerceAtLeast(2))
            s.resized = false
        }
        if (s.window == EGL14.EGL_NO_SURFACE) s.window = EGL14.eglCreateWindowSurface(display, config, s.texture, intArrayOf(EGL14.EGL_NONE), 0)
        if (s.window == EGL14.EGL_NO_SURFACE || !EGL14.eglMakeCurrent(display, s.window, s.window, egl)) { lost(s); return null }
        val size = IntArray(2)
        EGL14.eglQuerySurface(display, s.window, EGL14.EGL_WIDTH, size, 0); EGL14.eglQuerySurface(display, s.window, EGL14.EGL_HEIGHT, size, 1)
        return if (size[0] < 2 || size[1] < 2) null else size
    }

    private fun show(s: PawSeat) {
        if (!EGL14.eglSwapBuffers(display, s.window)) { lost(s); return }
        s.fails = 0; recovered = false
        if (!s.drawn) { s.drawn = true; s.view.postDelayed({ s.view.tell() }, 100) }
    }

    private fun tick(real: Float) {
        val draw = drawable(); if (draw.isEmpty()) return
        emptySince = System.nanoTime()
        val r = open(); val w = r.world
        val full = seats.lastOrNull { it.view.full }
        w.cats.play(full != null && !w.leaving && w.zoom > 0f)
        if (full != null) w.advance(real.coerceAtMost(0.1f), full.view.tone) { r.fullGround.slot(it) >= 0 }
        w.step(real.coerceIn(0.001f, 0.05f))
        if (full == null) {
            for (s in draw) if (renderer === r) cover(r, s)
            // while the cover is calm, the full page gets ready behind it, so that Start has nothing left to do
            if (renderer === r && r.coverGround.tone[0] == 0 && draw.all { it.drawn }) fullGround(r, 1)
        }
        else {
            drawFull(r, full)
            // on the way back the cover behind shows the very same picture, so that the page can melt away over it
            if (w.leaving && renderer === r) {
                val now = System.nanoTime(); carry = now + 1_500_000_000L
                if (w.home && !refreshed) { refreshed = true; homeAt = now; full.view.post { full.view.onHome?.invoke() } }
                for (s in seats.toList()) if (!s.view.full && renderer === r) {
                    // arrived: its own picture takes over softly
                    if (w.home) cover(r, s, if (copied) 1f - pawCl((now - homeAt) / 2.5e8f) else 0f) else mirror(r, s)
                }
            }
        }
    }

    /** The part of the full picture which lies over the cover. Copying it costs next to nothing; if a phone cannot, it is drawn again. */
    private fun mirror(r: PawRenderer, s: PawSeat) {
        val (w, h) = face(s) ?: return
        if (copied) r.paste(w, h, 1f)
        else {
            val world = r.world; val t = world.zoom
            r.camera.set(pawMix(CoverPose[0], FullPose[0], t), pawMix(CoverPose[1], FullPose[1], t), pawMix(CoverPose[2], FullPose[2], t),
                1f, w / h.toFloat(), 0.5f, (pawMix(coverTop + COVER_HEIGHT_FRACTION / 2f, 0.5f, t) - coverTop) / coverTall)
            r.frame(r.fullGround, w, h, world.from, world.to, r.waveRadius(world), governor.layers(q.catLayers))
        }
        show(s)
    }

    /** [over]: how much of the copied full picture still lies on top. */
    private fun cover(r: PawRenderer, s: PawSeat, over: Float = 0f) {
        val (w, h) = face(s) ?: return
        val k = min(1f, q.coverWidth / s.width); if (!r.ready(r.coverGround, (s.width * k).roundToInt(), (s.height * k).roundToInt(), 1f)) return
        r.camera.set(CoverPose[0], CoverPose[1], CoverPose[2], 1f, w / h.toFloat(), 0.5f, 0.5f)
        r.frame(r.coverGround, w, h, 0, 0, 99f, governor.layers(q.catLayers))
        if (over > 0f) r.paste(w, h, over)
        show(s)
    }

    /** Paints the ground of the full page, [parts] small parts at a time. True when it is complete. */
    private fun fullGround(r: PawRenderer, parts: Int): Boolean {
        val all = screen(); val k = min(1f, q.fullWidth / all[0])
        if (governor.ease >= 3) r.bakeSamples = 2
        repeat(parts) { if (r.ready(r.fullGround, (all[0] * k).roundToInt(), (all[1] * k).roundToInt(), BAKE_TALL)) return true; GL.glFinish() }
        return false
    }

    private fun drawFull(r: PawRenderer, s: PawSeat) {
        val (w, h) = face(s) ?: return
        val world = r.world; val ground = r.fullGround
        // the ground is painted for the whole screen once; a window which still grows or a smaller picture does not repaint it
        if (!fullGround(r, 3)) return
        // colours already on screen must be there before this frame (a context which was just rebuilt has only gold)
        for (tone in intArrayOf(world.from, world.to)) if (tone != 0 && ground.slot(tone) < 0) {
            r.bake(ground, (1..2).first { ground.tone[it] != world.from && ground.tone[it] != world.to }, tone); bake = null
        }
        val wanted = if (world.leaving) 0 else s.view.tone
        if (wanted != 0 && ground.slot(wanted) < 0) {
            val free = (1..2).firstOrNull { it != ground.slot(world.from) && it != ground.slot(world.to) }
            run {
                // a new colour is painted a piece per frame into a slot that is not on screen
                var job = bake
                if (job == null || job.tone != wanted) {
                    val slot = if (job != null) job.slot else free
                    job = if (slot == null) null else PawBake(slot, wanted).also { ground.tone[slot] = -1 }
                    bake = job
                }
                if (job != null) { r.piece(ground, job.slot, job.tone, job.step++); if (job.step >= r.pieces()) bake = null }
            }
        }
        // the camera: from the cover's own framing to the whole page
        val at = coverAt; val t = world.zoom
        // the painted ground ends a little below the screen, so a cover measured while it was moved up must not count
        val rect = 1f; val cx = 0.5f
        val cy = if (at == null) COVER_HEIGHT_FRACTION / 2f else ((at[1] - s.view.atY).coerceAtLeast(0f) + s.height * COVER_HEIGHT_FRACTION / 2f) / s.height
        r.camera.set(pawMix(CoverPose[0], FullPose[0], t), pawMix(CoverPose[1], FullPose[1], t), pawMix(CoverPose[2], FullPose[2], t),
            pawMix(rect, 1f, t), w / h.toFloat(), pawMix(cx, 0.5f, t), pawMix(cy, 0.5f, t))
        while (true) {
            val touch = touches.poll() ?: break
            if (world.leaving) continue
            val hit = world.touch(r.camera, touch)
            if (touch[4] > 0.5f) s.view.post { s.view.performHapticFeedback(if (hit) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.KEYBOARD_TAP); if (hit) s.view.onCat?.invoke(world.cats.tapped) }
        }
        r.frame(ground, w, h, world.from, world.to, r.waveRadius(world), governor.layers(q.catLayers))
        copied = false
        if (world.leaving) {
            if (at != null) { coverTop = (at[1] - s.view.atY).coerceAtLeast(0f) / s.height; coverTall = at[3] / s.height } else { coverTop = 0f; coverTall = COVER_HEIGHT_FRACTION }
            copied = r.copy(w, h, coverTop, coverTall)
        }
        show(s)
    }
}

// ---------------------------------------------------------------- the world: it outlives every surface

/** z, width, pitch */
private val CoverPose = floatArrayOf(-0.06f, 1.30f, 0.93f)
private val FullPose = floatArrayOf(-0.22f, 1.46f, 0.96f)
private val PawLens = 1f / tan(0.20f)
/** The full ground is baked this much taller than the screen, so the cover framing at the start of the intro has leaves below it. */
private const val OUTRO = 0.85f       // seconds from the full page back to the cover
private const val BAKE_TALL = 1.18f

/** Cats, leaves, the colour wave and the full screen's timeline. [aspect] is the screen's width over height. */
private class PawWorld(aspect: Float) {
    val cats = PawCats(); val loose: PawLoose
    val halfX: Float; val zTop: Float; val zLow: Float
    var from = 0; var to = 0; var progress = 0f
    private var dir = 1f; private var length = 1.4f
    var zoom = 0f
    private var clock = -1f; private var out = -1f; private var zoomAtExit = 0f
    val leaving get() = out >= 0f
    /** Back at the cover's framing. The cats keep walking; both pictures show the same moment. */
    val home get() = out >= OUTRO && from == to && to == 0
    private val at = FloatArray(2); private val was = FloatArray(2)

    init {
        val camera = PawCamera()
        camera.set(FullPose[0], FullPose[1], FullPose[2], 1f, aspect, 0.5f, 0.5f)
        camera.ground(1f, 0.54f, 0f, at); cats.z0 = at[1]; cats.wide0 = at[0] - 0.23f
        camera.ground(1f, -0.68f, 0f, at); cats.z1 = at[1]; cats.wide1 = at[0] - 0.20f
        cats.start()
        camera.set(FullPose[0], FullPose[1], FullPose[2], 1f, aspect / BAKE_TALL, 0.5f, 0.5f / BAKE_TALL)
        camera.ground(1f, 1f, 0f, at); halfX = at[0]; zTop = at[1]
        camera.ground(1f, -1f, 0f, at); zLow = at[1]
        loose = PawLoose(cats.z0, cats.z1, cats.wide0, cats.wide1)
    }

    /** A new full screen: hold the cover's framing in gold until it is on screen. */
    fun enter() { from = 0; to = 0; progress = 0f; dir = 1f; zoom = 0f; clock = -1f; out = -1f }
    fun begin() { if (clock < 0f) clock = 0f }
    fun leave() {
        if (leaving) return
        out = 0f; zoomAtExit = zoom
        if (from != to) { if (from == 0) { dir = -1f; length = 0.55f } else length = 0.15f }
    }
    fun end() = enter()

    fun advance(dt: Float, wanted: Int, ready: (Int) -> Boolean) {
        if (out >= 0f) { out += dt; zoom = zoomAtExit * (1f - pawEase(0f, OUTRO, out)) }
        else if (clock >= 0f) { clock += dt; zoom = pawEase(0.12f, 1.9f, clock) }
        if (from != to) {
            progress += dt / length * dir
            if (progress >= 1f) from = to else if (progress <= 0f && dir < 0f) to = from
        }
        val goal = if (leaving) 0 else wanted
        if (from == to && goal != to && (leaving || clock >= 0.3f) && ready(goal)) { to = goal; progress = 0f; dir = 1f; length = if (leaving) 0.4f else 1.4f }
    }

    fun step(dt: Float) {
        cats.step(dt)
        // only a moving paw stirs the loose leaves
        for (i in 0 until cats.pushes) {
            if (i % 6 > 3) continue                                   // four paws, then the body twice
            val o = i * 8; val b = cats.push; if (b[o + 1] > 0.06f) continue
            val vx = pawCl(b[o + 3] * 0.55f, -1.1f, 1.1f); val vz = pawCl(b[o + 5] * 0.55f, -1.1f, 1.1f)
            if (vx * vx + vz * vz > 0.02f) loose.push(b[o], b[o + 2], vx, vz, b[o + 6] * 0.60f)
        }
        loose.step(dt)
    }

    /** A tap or a drag from the finger. Returns true when a tap met a cat. */
    fun touch(camera: PawCamera, t: FloatArray): Boolean {
        camera.ground(t[0], t[1], 0.03f, at); camera.ground(t[0] - t[2], t[1] - t[3], 0.03f, was)
        loose.push(at[0], at[1], pawCl((at[0] - was[0]) * 25f, -1f, 1f), pawCl((at[1] - was[1]) * 25f, -1f, 1f), 0.09f)
        if (t[4] < 0.5f) return false
        camera.ground(t[0], t[1], 0.10f, at)
        return cats.touch(at[0], at[1])
    }
}

/** A few hundred leaves on top which a paw or a finger can move. Those at rest cost nothing to simulate. */
private class PawLoose(z0: Float, z1: Float, wide0: Float, wide1: Float) {
    val count = 700
    val data = FloatArray(count * LEAF_FLOATS)
    var version = 1
        private set
    private val vx = FloatArray(count); private val vy = FloatArray(count); private val vz = FloatArray(count)
    private val spin = FloatArray(count); private val rest = FloatArray(count)
    private val moving = IntArray(count); private val on = BooleanArray(count); private var active = 0

    init {
        val r = Random(11)
        for (i in 0 until count) {
            val o = i * LEAF_FLOATS
            val z = pawMix(z0 - 0.1f, z1 + 0.2f, r.nextFloat()); val w = pawMix(wide0, wide1, pawCl((z - z0) / (z1 - z0))) + 0.1f
            rest[i] = 0.030f + 0.006f * r.nextFloat()
            data[o] = (r.nextFloat() * 2f - 1f) * w; data[o + 1] = rest[i]; data[o + 2] = z; data[o + 3] = pawMix(0.026f, 0.040f, r.nextFloat())
            val yaw = r.nextFloat() * TAU; val f = -PI.toFloat() / 4f
            data[o + 4] = cos(yaw / 2) * sin(f); data[o + 5] = sin(yaw / 2) * cos(f); data[o + 6] = -sin(yaw / 2) * sin(f); data[o + 7] = cos(yaw / 2) * cos(f)
            data[o + 8] = r.nextFloat(); data[o + 9] = pawMix(-1f, 1f, r.nextFloat())
        }
    }

    fun push(x: Float, z: Float, ux: Float, uz: Float, radius: Float) {
        for (i in 0 until count) {
            val o = i * LEAF_FLOATS; val dx = data[o] - x; val dz = data[o + 2] - z; val d2 = dx * dx + dz * dz
            if (d2 >= radius * radius) continue
            val d = sqrt(d2) + 1e-4f; val k = pawCl(1f - d / radius)
            vx[i] = dx / d * 0.25f * k + ux * 0.6f * k; vz[i] = dz / d * 0.25f * k + uz * 0.6f * k; vy[i] = 0.16f * k
            spin[i] = (data[o + 9] * 7f) * k
            if (!on[i]) { on[i] = true; moving[active++] = i }
        }
    }

    fun step(dt: Float) {
        if (active == 0) return
        var kept = 0; val drag = exp(-5f * dt)
        for (m in 0 until active) {
            val i = moving[m]; val o = i * LEAF_FLOATS
            data[o] += vx[i] * dt; data[o + 2] += vz[i] * dt
            vy[i] -= 1.5f * dt; var y = data[o + 1] + vy[i] * dt
            if (y <= rest[i]) { y = rest[i]; vy[i] = 0f }
            data[o + 1] = y
            // turn about the upright axis
            val s = sin(spin[i] * dt * 0.5f); val c = cos(spin[i] * dt * 0.5f)
            val qx = data[o + 4]; val qy = data[o + 5]; val qz = data[o + 6]; val qw = data[o + 7]
            data[o + 4] = c * qx + s * qz; data[o + 5] = c * qy + s * qw; data[o + 6] = c * qz - s * qx; data[o + 7] = c * qw - s * qy
            vx[i] *= drag; vz[i] *= drag; spin[i] *= drag
            if (abs(vx[i]) + abs(vz[i]) > 0.012f || y > rest[i]) moving[kept++] = i else on[i] = false
        }
        active = kept; version++
    }
}

// ---------------------------------------------------------------- music only

private class PawMusic(private val context: Context) {
    private var music: MediaPlayer? = null
    fun music(on: Boolean) {
        if (!on) { music?.runCatching { pause() }; return }
        if (music == null) music = runCatching {
            val p = MediaPlayer()
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            context.assets.openFd(FocusService.MusicAsset).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.isLooping = true
            p.setVolume(0.42f, 0.42f)
            p.setOnErrorListener { _, _, _ -> true }
            p.prepare()
            p
        }.getOrNull()
        music?.runCatching { if (!isPlaying) start() }
    }
    fun quiet() { music?.runCatching { pause() } }
    fun release() { music?.release(); music = null }
}

/** One real meow: every cat answers with the same recording, a little higher or lower. */
private class PawVoices(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val meow = pool.load(context, R.raw.cat_meow_1, 1)
    private val pitch = floatArrayOf(0.94f, 1.06f, 0.84f, 0.90f, 1.00f, 1.14f)
    private var last = 0L
    fun tapped(cat: Int) {
        val now = SystemClock.elapsedRealtime(); if (now - last < 350) return
        last = now
        pool.play(meow, 0.55f, 0.55f, 2, 0, pitch[cat % pitch.size] * (0.97f + 0.06f * Random.nextFloat()))
    }
    fun quiet() { pool.autoPause() }
    fun release() { pool.release() }
}

// ---------------------------------------------------------------- the pages

const val PETS_TITLE = "Paws & Ginkgo"
const val PETS_LINE = "Slow down with someone soft"

private val PawCream = Color(0xFFF4F1E8)
private tailrec fun Context.page(): Activity? = when (this) { is Activity -> this; is ContextWrapper -> baseContext.page(); else -> null }

/** Starts the stage after app start: shaders and meshes are ready before anyone looks. */
fun preloadPets() { PawStage.warm() }

/** As above, and with a context it can also follow memory warnings and remember the quality level. */
fun preloadPets(context: Context) { PawStage.bind(context); PawStage.warm() }

/** The quiet cover for the Detox pager. It sleeps while [active] is false. */
@Composable
fun PetsCover(modifier: Modifier = Modifier, active: () -> Boolean = { true }) {
    var view by remember { mutableStateOf<PawView?>(null) }; val run by rememberUpdatedState(active)
    LaunchedEffect(view) { snapshotFlow { run() }.collect { view?.awake = it } }
    DisposableEffect(view) { val v = view; onDispose { v?.keep() } }
    var ready by remember { mutableStateOf(false) }
    val still = remember { PawStage.still }
    val quality = SceneQualityStore.get(LocalContext.current)
    LaunchedEffect(quality) { PawStage.quality(quality) }
    // the saved frame is the same picture, so it swaps at once; the drawable is only for a cold start
    val spec: AnimationSpec<Float> = if (still != null) snap() else tween(160)
    val alpha by animateFloatAsState(if (ready) 1f else 0f, spec, label = "pets")
    Box(modifier.background(Color(0xFF0B1208))) {
        if (still == null) Image(painterResource(R.drawable.detox_cover_pets), contentDescription = PETS_TITLE, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else if (!ready) Image(still.asImageBitmap(), contentDescription = PETS_TITLE, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        AndroidView(factory = { c -> PawView(c, false, { ready = true }).also { view = it } }, modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha })
    }
}

/** The whole screen: six cats on a still ginkgo carpet. It opens its own window, so it can be called from anywhere. */
@Composable
fun PetsSession(minutes: Int = 30, onClose: () -> Unit) {
    var back by remember { mutableIntStateOf(0) }
    Dialog(onDismissRequest = { back++ }, properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { PetsPage(minutes, back, onClose) }
}

@Composable
private fun PetsPage(minutes: Int, back: Int, onClose: () -> Unit) {
    val here = LocalView.current; val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE) }
    var ready by remember { mutableStateOf(false) }; var leaving by remember { mutableStateOf(false) }; var failed by remember { mutableStateOf(false) }
    var home by remember { mutableStateOf(false) }
    var tone by rememberSaveable { mutableIntStateOf(prefs.getInt("pets_leaf", 0).coerceIn(0, 4)) }
    var music by rememberSaveable { mutableStateOf(prefs.getBoolean("pets_music", true)) }
    var palette by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    val end = rememberSaveable { SystemClock.elapsedRealtime() + minutes * 60_000L }
    var left by remember { mutableLongStateOf(minutes * 60L) }
    val done by rememberUpdatedState(onClose); var closed by remember { mutableStateOf(false) }
    val close = { if (!closed) { closed = true; done() } }
    // hidden until the first frame is there, so the cover stays in view; on the way out it fades last
    val scene by animateFloatAsState(if (ready && !home) 1f else 0f, tween(200), label = "scene")
    // on the way back this page melts away while the camera still moves; the cover behind shows the same picture, with the page's black, words and buttons on it
    val melt by animateFloatAsState(if (leaving && ready) 1f else 0f, tween((OUTRO * 1000).toInt()), label = "melt")
    val words by animateFloatAsState(if ((settled || failed) && !leaving) 1f else 0f, tween(if (leaving) 200 else 420), label = "words")
    val song = remember { PawMusic(context.applicationContext) }
    val voices = remember { PawVoices(context.applicationContext) }
    val sound by rememberUpdatedState(music)
    var view by remember { mutableStateOf<PawView?>(null) }

    LaunchedEffect(back) { if (back > 0) leaving = true }
    LaunchedEffect(Unit) { delay(8000); if (!ready) { failed = true; leaving = true } }
    LaunchedEffect(leaving) { if (leaving) { PawStage.leave(); if (ready) withTimeoutOrNull(2500) { snapshotFlow { home }.first { it } }; home = true; delay(270); close() } }
    LaunchedEffect(ready) { if (ready) { PawStage.begin(); delay(1200); settled = true } }
    LaunchedEffect(Unit) { while (true) { left = max(0L, (end - SystemClock.elapsedRealtime()) / 1000); delay(500) } }
    LaunchedEffect(ready, music, leaving) { song.music(ready && music && !leaving) }

    // both bars stay, with nothing behind them but the scene
    DisposableEffect(Unit) {
        PawStage.enter()
        val provider = here.parent as? DialogWindowProvider
        val w = provider?.window ?: context.page()?.window; here.keepScreenOn = true
        val watch = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityPaused(a: Activity) { if (a === context.page()) { song.quiet(); voices.quiet() } }
            override fun onActivityResumed(a: Activity) { if (a === context.page() && ready && music) song.music(true) }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        }
        val app = context.applicationContext as? Application; app?.registerActivityLifecycleCallbacks(watch)
        var undo = {}
        if (w != null) {
            val bars = WindowCompat.getInsetsController(w, here); val s = w.statusBarColor; val n = w.navigationBarColor; val ls = bars.isAppearanceLightStatusBars; val ln = bars.isAppearanceLightNavigationBars
            WindowCompat.setDecorFitsSystemWindows(w, false)
            if (provider != null) {
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS); w.setWindowAnimations(0); w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                if (Build.VERSION.SDK_INT >= 30) w.attributes = w.attributes.also { it.fitInsetsTypes = 0; it.fitInsetsSides = 0 }   // also below the bars
                w.setDimAmount(0f); w.setFormat(PixelFormat.TRANSLUCENT)
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.decorView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                if (Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.also { it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
            }
            w.statusBarColor = android.graphics.Color.TRANSPARENT; w.navigationBarColor = android.graphics.Color.TRANSPARENT; bars.isAppearanceLightStatusBars = false; bars.isAppearanceLightNavigationBars = false
            val contrast = if (Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced else false; if (Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
            undo = { w.statusBarColor = s; w.navigationBarColor = n; bars.isAppearanceLightStatusBars = ls; bars.isAppearanceLightNavigationBars = ln; if (Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = contrast }
        }
        onDispose { PawStage.end(); undo(); here.keepScreenOn = false; app?.unregisterActivityLifecycleCallbacks(watch); song.release(); voices.release() }
    }

    BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false); var at = down.position; var moved = 0f
            while (true) {
                val e = awaitPointerEvent(); val p = e.changes.firstOrNull { it.id == down.id } ?: break
                val d = p.position - at; at = p.position; moved += d.getDistance()
                p.consume()
                if (!p.pressed) { if (moved <= viewConfiguration.touchSlop && !leaving) view?.tap(at.x / size.width, at.y / size.height); break }
                if (moved > viewConfiguration.touchSlop && !leaving) view?.swipe(at.x / size.width, at.y / size.height, d.x / size.width, d.y / size.height)
            }
        }
    }) {
        val u = maxWidth / 392f
        Box(Modifier.fillMaxSize().graphicsLayer {
            // never quite zero: a picture nobody draws would hold up the render thread
            alpha = if (leaving && ready) (1f - melt).coerceAtLeast(0.004f) else scene
        }) {
            AndroidView(
                factory = { c -> PawView(c, true, { ready = true; failed = false }, { failed = true }).also { it.tone = tone; it.onHome = { home = true }; it.onCat = { cat -> if (sound && !leaving) voices.tapped(cat) }; view = it } },
                update = { it.tone = tone },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxWidth().height(u * 190).graphicsLayer { alpha = words }.background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.62f), 0.55f to Color.Black.copy(alpha = 0.30f), 1f to Color.Transparent)))
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = u * 18, vertical = u * 10).graphicsLayer { alpha = words }, verticalAlignment = Alignment.CenterVertically) {
            PawButton(u, "Close", { leaving = true }) {
                val r = size.width * 0.17f; val c = center; val w = size.width * 0.042f
                drawLine(PawCream, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r), w, StrokeCap.Round); drawLine(PawCream, Offset(c.x + r, c.y - r), Offset(c.x - r, c.y + r), w, StrokeCap.Round)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val big = with(LocalDensity.current) { (u * 23).toSp() }; val small = with(LocalDensity.current) { (u * 12.5f).toSp() }
                Text(PETS_TITLE, color = PawCream, fontFamily = CalSansFamily, fontSize = big, maxLines = 1, textAlign = TextAlign.Center)
                Spacer(Modifier.height(u * 3))
                Text(if (left > 0) "%d:%02d  ·  tap a cat to say hello".format(left / 60, left % 60) else "Time is up, stay as long as you like", color = PawCream.copy(alpha = 0.82f), fontFamily = PoppinsFamily, fontSize = small, maxLines = 1, textAlign = TextAlign.Center)
            }
            PawButton(u, if (music) "Turn music off" else "Turn music on", { if (!leaving) { music = !music; prefs.edit().putBoolean("pets_music", music).apply() } }) {
                val s = size.width; val w = s * 0.042f; val c = PawCream.copy(alpha = if (music) 1f else 0.55f)
                drawCircle(c, s * 0.066f, Offset(s * 0.385f, s * 0.645f)); drawCircle(c, s * 0.066f, Offset(s * 0.625f, s * 0.595f))
                drawLine(c, Offset(s * 0.432f, s * 0.64f), Offset(s * 0.432f, s * 0.37f), w, StrokeCap.Round); drawLine(c, Offset(s * 0.672f, s * 0.59f), Offset(s * 0.672f, s * 0.32f), w, StrokeCap.Round); drawLine(c, Offset(s * 0.432f, s * 0.37f), Offset(s * 0.672f, s * 0.32f), w * 1.7f, StrokeCap.Round)
                if (!music) drawLine(PawCream, Offset(s * 0.30f, s * 0.30f), Offset(s * 0.70f, s * 0.70f), w, StrokeCap.Round)
            }
        }
        // the colour of the leaves
        val open by animateFloatAsState(if (palette) 1f else 0f, spring(0.78f, 420f), label = "palette")
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = u * 22).graphicsLayer { alpha = words }.height(u * 54).clip(CircleShape).background(Color.Black.copy(alpha = 0.46f)).border(u * 0.8f, PawCream.copy(alpha = 0.16f), CircleShape).padding(horizontal = u * 5),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in PawTones.indices) {
                val show = if (i == tone) 1f else open.coerceIn(0f, 1f); if (show < 0.01f) continue
                val chosen by animateFloatAsState(if (palette && i == tone) 1f else 0f, label = "chosen")
                Canvas(Modifier.size(u * 44 * show + 0.01.dp, u * 44).graphicsLayer { alpha = show }.clip(CircleShape).background(PawCream.copy(alpha = 0.16f * chosen))
                    .clickable(remember { MutableInteractionSource() }, null, onClickLabel = listOf("Golden", "Red", "Green", "Pink", "White")[i] + " leaves", role = Role.Button) {
                        if (leaving) return@clickable
                        here.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        if (!palette) palette = true else { if (tone != i) { tone = i; prefs.edit().putInt("pets_leaf", i).apply() }; palette = false }
                    }) { smallLeaf(PawTones[i], size.height) }
            }
            if (!palette) { Text("Leaves", color = PawCream, fontFamily = PoppinsFamily, fontSize = with(LocalDensity.current) { (u * 13.5f).toSp() }, modifier = Modifier.clickable(remember { MutableInteractionSource() }, null) { if (!leaving) { here.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); palette = true } }.padding(start = u * 3, end = u * 15)) }
        }
    }
}

private fun DrawScope.smallLeaf(t: FloatArray, s: Float) {
    fun c(i: Int) = Color(t[i].pow(1 / 2.2f), t[i + 1].pow(1 / 2.2f), t[i + 2].pow(1 / 2.2f))
    val o = Offset(center.x, s * 0.66f); val r = s * 0.40f; val p = Path().apply {
        moveTo(o.x, o.y)
        for (k in 0..40) { val u = k / 20f - 1f; val a = u * 1.12f; val q = r * (1f - 0.26f * exp(-u * u * 60f) - 0.15f * u * u * u * u + 0.02f * sin(u * 14f)); lineTo(o.x + sin(a) * q, o.y - cos(a) * q) }
        close()
    }
    drawPath(p, Brush.radialGradient(listOf(c(0), c(3), c(6)), o, r))
    for (k in -6..6) { val a = k / 6f * 1.02f; drawLine(c(0).copy(alpha = 0.35f), o, Offset(o.x + sin(a) * r * 0.78f, o.y - cos(a) * r * 0.78f), s * 0.008f) }
    drawLine(c(3), o, Offset(o.x + s * 0.035f, o.y + s * 0.17f), s * 0.028f, StrokeCap.Round)
}

@Composable
private fun PawButton(u: Dp, label: String, onClick: () -> Unit, icon: DrawScope.() -> Unit) {
    val here = LocalView.current; val touch = remember { MutableInteractionSource() }; val down by touch.collectIsPressedAsState(); val k by animateFloatAsState(if (down) 0.88f else 1f, spring(0.5f, 700f), label = "press")
    Canvas(Modifier.size(u * 46).graphicsLayer { scaleX = k; scaleY = k }.clip(CircleShape).background(Color.Black.copy(alpha = 0.38f)).border(u * 0.8f, PawCream.copy(alpha = 0.16f), CircleShape)
        .clickable(touch, null, onClickLabel = label, role = Role.Button) { here.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); onClick() }) { icon() }
}

// ---------------------------------------------------------------- small maths

private const val TAU = 6.2831855f
private fun pawCl(x: Float, a: Float = 0f, b: Float = 1f) = if (x < a) a else if (x > b) b else x
private fun pawMix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun pawEase(a: Float, b: Float, x: Float): Float { val t = pawCl((x - a) / (b - a)); return t * t * (3f - 2f * t) }
private fun pawWrap(a: Float): Float { var x = a; while (x > PI) x -= TAU; while (x < -PI) x += TAU; return x }
private fun pawHash3(x: Int, y: Int, z: Int): Float {
    var h = x * 374761393 + y * 668265263 + z * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
}
private fun pawNoise2(x: Float, y: Float, s: Int): Float {
    val xi = floor(x).toInt(); val yi = floor(y).toInt(); val fx = x - xi; val fy = y - yi
    val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy)
    return pawMix(pawMix(pawHash3(xi, yi, s), pawHash3(xi + 1, yi, s), u), pawMix(pawHash3(xi, yi + 1, s), pawHash3(xi + 1, yi + 1, s), u), v)
}
private fun pawBytes(n: Int): ByteBuffer = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())
private fun pawRewound(b: ByteBuffer): ByteBuffer { (b as java.nio.Buffer).position(0); return b }

/** 3x4 transforms, row major. */
private object PawRig {
    fun mul(a: FloatArray, ao: Int, b: FloatArray, bo: Int, o: FloatArray, oo: Int) {
        for (r in 0..2) {
            val a0 = a[ao + r * 4]; val a1 = a[ao + r * 4 + 1]; val a2 = a[ao + r * 4 + 2]; val a3 = a[ao + r * 4 + 3]
            for (c in 0..3) o[oo + r * 4 + c] = a0 * b[bo + c] + a1 * b[bo + 4 + c] + a2 * b[bo + 8 + c] + (if (c == 3) a3 else 0f)
        }
    }
    /** Turn about a point: roll (x), then pitch (z, nose up), then yaw (y, to the right). */
    fun turn(m: FloatArray, px: Float, py: Float, pz: Float, yaw: Float, pitch: Float, roll: Float, scale: Float = 1f) {
        val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch); val cr = cos(roll); val sr = sin(roll)
        val a01 = -cy * sp; val a02 = -sy; val a21 = -sy * sp
        m[0] = cy * cp; m[1] = a01 * cr + a02 * sr; m[2] = -a01 * sr + a02 * cr
        m[4] = sp; m[5] = cp * cr; m[6] = -cp * sr
        m[8] = sy * cp; m[9] = a21 * cr + cy * sr; m[10] = -a21 * sr + cy * cr
        if (scale != 1f) for (i in intArrayOf(0, 1, 2, 4, 5, 6, 8, 9, 10)) m[i] *= scale
        m[3] = px - (m[0] * px + m[1] * py + m[2] * pz); m[7] = py - (m[4] * px + m[5] * py + m[6] * pz); m[11] = pz - (m[8] * px + m[9] * py + m[10] * pz)
    }
    fun point(m: FloatArray, o: Int, x: Float, y: Float, z: Float, out: FloatArray) {
        out[0] = m[o] * x + m[o + 1] * y + m[o + 2] * z + m[o + 3]; out[1] = m[o + 4] * x + m[o + 5] * y + m[o + 6] * z + m[o + 7]; out[2] = m[o + 8] * x + m[o + 9] * y + m[o + 10] * z + m[o + 11]
    }
    private fun frame(dx: Float, dy: Float, dz: Float, px: Float, py: Float, pz: Float, f: FloatArray) {
        val l = 1f / (sqrt(dx * dx + dy * dy + dz * dz) + 1e-9f); val x = dx * l; val y = dy * l; val z = dz * l
        var sx = y * pz - z * py; var sy = z * px - x * pz; var sz = x * py - y * px
        val k = 1f / (sqrt(sx * sx + sy * sy + sz * sz) + 1e-9f); sx *= k; sy *= k; sz *= k
        f[0] = x; f[1] = y; f[2] = z; f[3] = sx; f[4] = sy; f[5] = sz
        f[6] = sy * z - sz * y; f[7] = sz * x - sx * z; f[8] = sx * y - sy * x
    }
    private val fa = FloatArray(9); private val fb = FloatArray(9)
    /** The transform which takes the bone a0->a1 (bending towards pa) onto b0->b1 (bending towards pb). */
    fun align(a0: FloatArray, a1: FloatArray, pa: FloatArray, b0: FloatArray, b1: FloatArray, pb: FloatArray, m: FloatArray) {
        frame(a1[0] - a0[0], a1[1] - a0[1], a1[2] - a0[2], pa[0], pa[1], pa[2], fa); frame(b1[0] - b0[0], b1[1] - b0[1], b1[2] - b0[2], pb[0], pb[1], pb[2], fb)
        for (r in 0..2) {
            for (c in 0..2) m[r * 4 + c] = fb[r] * fa[c] + fb[3 + r] * fa[3 + c] + fb[6 + r] * fa[6 + c]
            m[r * 4 + 3] = b0[r] - (m[r * 4] * a0[0] + m[r * 4 + 1] * a0[1] + m[r * 4 + 2] * a0[2])
        }
    }
}

private fun pawMat4(a: FloatArray, b: FloatArray, o: FloatArray) {
    for (c in 0..3) for (r in 0..3) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
}

// ---------------------------------------------------------------- the cat: bones and soft volumes, in metres, nose towards +x

private const val BONES = 23
private const val B_HIP = 0; private const val B_CHEST = 1; private const val B_NECK = 2; private const val B_HEAD = 3
private const val B_EAR = 4; private const val B_LEG = 6; private const val B_TAIL = 18
private const val TAIL_X = -0.172f; private const val TAIL_Y = 0.218f; private const val TAIL_L = 0.054f

/** Rest joints of a leg: shoulder/hip, elbow/knee, wrist/hock, toes. */
private fun pawJoints(leg: Int): Array<FloatArray> {
    val s = if (leg % 2 == 0) -1f else 1f
    return if (leg < 2) arrayOf(floatArrayOf(0.106f, 0.185f, s * 0.036f), floatArrayOf(0.090f, 0.116f, s * 0.040f), floatArrayOf(0.108f, 0.043f, s * 0.036f), floatArrayOf(0.124f, 0.013f, s * 0.036f))
    else arrayOf(floatArrayOf(-0.122f, 0.185f, s * 0.036f), floatArrayOf(-0.088f, 0.112f, s * 0.050f), floatArrayOf(-0.158f, 0.062f, s * 0.042f), floatArrayOf(-0.132f, 0.013f, s * 0.042f))
}

private class PawVol(val bone: Int, val ax: Float, val ay: Float, val az: Float, val bx: Float, val by: Float, val bz: Float, val ra: Float, val rb: Float,
    val sx: Float = 1f, val sy: Float = 1f, val sz: Float = 1f, val k: Float = 0.02f) {
    fun dist(x: Float, y: Float, z: Float): Float {
        val dx = (bx - ax) * sx; val dy = (by - ay) * sy; val dz = (bz - az) * sz
        val px = (x - ax) * sx; val py = (y - ay) * sy; val pz = (z - az) * sz
        val t = pawCl((px * dx + py * dy + pz * dz) / (dx * dx + dy * dy + dz * dz + 1e-9f))
        val qx = px - dx * t; val qy = py - dy * t; val qz = pz - dz * t
        return (sqrt(qx * qx + qy * qy + qz * qz) - pawMix(ra, rb, t)) / max(sx, max(sy, sz))
    }
}

private val BodyParts = ArrayList<PawVol>().apply {
    add(PawVol(B_HIP, -0.132f, 0.196f, 0f, -0.05f, 0.198f, 0f, 0.052f, 0.050f, sz = 1.05f, k = 0.04f))
    add(PawVol(B_HIP, -0.06f, 0.194f, 0f, 0.0f, 0.190f, 0f, 0.049f, 0.052f, sz = 1.04f, k = 0.04f))
    add(PawVol(B_CHEST, -0.01f, 0.189f, 0f, 0.060f, 0.182f, 0f, 0.053f, 0.059f, sz = 1.12f, k = 0.04f))
    add(PawVol(B_CHEST, 0.055f, 0.182f, 0f, 0.108f, 0.186f, 0f, 0.059f, 0.054f, sz = 1.12f, k = 0.04f))
    add(PawVol(B_CHEST, 0.10f, 0.185f, 0f, 0.138f, 0.198f, 0f, 0.050f, 0.043f, k = 0.03f))
    add(PawVol(B_NECK, 0.128f, 0.215f, 0f, 0.190f, 0.272f, 0f, 0.046f, 0.038f, k = 0.035f))
    for (l in 0..3) {
        val j = pawJoints(l); val b = B_LEG + l * 3; val s = if (l % 2 == 0) -1f else 1f
        val r = if (l < 2) floatArrayOf(0.032f, 0.0195f, 0.0145f, 0.0135f) else floatArrayOf(0.046f, 0.027f, 0.0135f, 0.0135f)
        add(PawVol(b, j[0][0], j[0][1], j[0][2], j[1][0], j[1][1], j[1][2], r[0], r[1], sz = 1.12f, k = 0.028f))
        if (l < 2) add(PawVol(B_CHEST, 0.076f, 0.232f, s * 0.021f, j[0][0], j[0][1], j[0][2], 0.013f, 0.026f, k = 0.022f)) else add(PawVol(b, -0.140f, 0.176f, s * 0.038f, -0.104f, 0.140f, s * 0.047f, 0.040f, 0.032f, sz = 1.22f, k = 0.028f))
        add(PawVol(b + 1, j[1][0], j[1][1], j[1][2], j[2][0], j[2][1], j[2][2], r[1] * 0.95f, r[2], k = 0.014f))
        add(PawVol(b + 2, j[2][0], j[2][1], j[2][2], j[3][0] - 0.006f, 0.016f, j[3][2], r[2], r[3], k = 0.010f))
        for (t in -1..1) add(PawVol(b + 2, j[3][0] - 0.002f, 0.0135f, j[3][2] + t * 0.0088f, j[3][0] + 0.010f - abs(t) * 0.003f, 0.0105f, j[3][2] + t * 0.0098f + s * 0f, 0.0114f, 0.0098f, k = 0.004f))
    }
    for (i in 0..4) add(PawVol(B_TAIL + i, TAIL_X - i * TAIL_L, TAIL_Y, 0f, TAIL_X - (i + 1) * TAIL_L, TAIL_Y, 0f, 0.0165f - i * 0.0014f, 0.0151f - i * 0.0014f, k = 0.018f))
}

private const val HX = 0.226f; private const val HY = 0.297f          // the middle of the skull
private val HeadParts = ArrayList<PawVol>().apply {
    add(PawVol(B_HEAD, HX - 0.010f, HY + 0.001f, 0f, HX + 0.004f, HY + 0.002f, 0f, 0.0455f, 0.0435f, sy = 1.04f, sz = 0.94f, k = 0.014f))
    add(PawVol(B_NECK, 0.170f, 0.254f, 0f, 0.200f, 0.279f, 0f, 0.040f, 0.037f, k = 0.02f))
    add(PawVol(B_HEAD, HX + 0.016f, HY + 0.018f, 0f, HX + 0.0425f, HY - 0.0055f, 0f, 0.0165f, 0.0078f, sz = 0.92f, k = 0.012f))
    for (s in intArrayOf(-1, 1)) {
        add(PawVol(B_HEAD, HX + 0.022f, HY + 0.0245f, s * 0.011f, HX + 0.016f, HY + 0.0225f, s * 0.028f, 0.0100f, 0.0100f, k = 0.012f))          // brow
        add(PawVol(B_HEAD, HX + 0.002f, HY - 0.0135f, s * 0.0230f, HX + 0.018f, HY - 0.020f, s * 0.0165f, 0.0262f, 0.0170f, k = 0.013f))        // cheek
        add(PawVol(B_HEAD, HX + 0.034f, HY - 0.0215f, s * 0.0078f, HX + 0.0385f, HY - 0.0228f, s * 0.0074f, 0.0122f, 0.0108f, k = 0.0045f))    // whisker pad
        add(PawVol(B_EAR + (s + 1) / 2, HX - 0.012f, HY + 0.030f, s * 0.0285f, HX - 0.018f, HY + 0.073f, s * 0.041f, 0.0215f, 0.0040f, sx = 1.9f, k = 0.010f))
    }
    add(PawVol(B_HEAD, HX + 0.0462f, HY - 0.0098f, -0.0036f, HX + 0.0462f, HY - 0.0098f, 0.0036f, 0.0047f, 0.0047f, k = 0.0035f))               // nose
    add(PawVol(B_HEAD, HX + 0.028f, HY - 0.0355f, 0f, HX + 0.033f, HY - 0.0355f, 0f, 0.0105f, 0.0094f, k = 0.0045f))                            // chin
}
private const val EX = 0.0335f; private const val EY = 0.0115f; private const val EZ = 0.0220f      // where an eye sits, from the middle of the skull
/** What is scooped out of the ears, and the hollows the eyes lie in. */
private val EarCups = listOf(-1f, 1f).map { s -> PawVol(0, HX + 0.004f, HY + 0.044f, s * 0.0315f, HX - 0.008f, HY + 0.069f, s * 0.0405f, 0.0122f, 0.0022f, sx = 1.45f) }
private val EyeCups = listOf(-1f, 1f).map { s -> PawVol(0, HX + EX + 0.0072f, HY + EY + 0.001f, s * (EZ + 0.0040f), HX + EX + 0.0074f, HY + EY + 0.001f, s * (EZ + 0.0040f), 0.0104f, 0.0104f, k = 0.01f) }

private fun pawSmin(a: Float, b: Float, k: Float): Float { val h = max(k - abs(a - b), 0f) / k; return min(a, b) - h * h * k * 0.25f }
private fun pawField(parts: List<PawVol>, cups: Boolean, x: Float, y: Float, z: Float): Float {
    var d = 1f
    for (v in parts) d = pawSmin(d, v.dist(x, y, z), v.k)
    if (cups && y > HY + 0.02f) for (c in EarCups) d = -pawSmin(-d, c.dist(x, y, z), 0.003f)
    if (cups && x > HX + 0.012f) for (c in EyeCups) d = -pawSmin(-d, c.dist(x, y, z), 0.007f)
    return d
}

private class PawMesh(val vertices: ByteBuffer, val indices: ByteBuffer, val count: Int, val stride: Int)

private const val CAT_STRIDE = 48

/** Turns the soft volumes into skin: position, normal, direction of the hair, length of the hair, bones. */
private fun buildCat(): PawMesh {
    val out = java.io.ByteArrayOutputStream(); val idx = ArrayList<Int>(60000); var total = 0
    val row = pawBytes(CAT_STRIDE); val raw = ByteArray(CAT_STRIDE)
    fun surface(parts: List<PawVol>, head: Boolean, s: Float, x0: Float, x1: Float, y0: Float, y1: Float, z1: Float) {
        val nx = ((x1 - x0) / s).toInt() + 1; val ny = ((y1 - y0) / s).toInt() + 1; val nz = (2 * z1 / s).toInt() + 1; val z0 = -z1
        val f = FloatArray(nx * ny * nz) { i -> pawField(parts, head, x0 + (i % nx) * s, y0 + (i / nx % ny) * s, z0 + (i / nx / ny) * s) }
        val at = IntArray(f.size) { -1 }; val pos = ArrayList<FloatArray>()
        for (k in 0 until nz - 1) for (j in 0 until ny - 1) for (i in 0 until nx - 1) {
            val o = (k * ny + j) * nx + i; var px = 0f; var py = 0f; var pz = 0f; var n = 0
            for (e in 0 until 12) {
                val ax = e / 4; val u = e and 1; val v = (e shr 1) and 1
                val ox = if (ax == 0) 0 else u; val oy = if (ax == 1) 0 else if (ax == 0) u else v; val oz = if (ax == 2) 0 else v
                val a = f[o + ox + oy * nx + oz * nx * ny]
                val b = f[o + ox + oy * nx + oz * nx * ny + (if (ax == 0) 1 else if (ax == 1) nx else nx * ny)]
                if ((a < 0f) == (b < 0f)) continue
                val t = a / (a - b); px += ox + (if (ax == 0) t else 0f); py += oy + (if (ax == 1) t else 0f); pz += oz + (if (ax == 2) t else 0f); n++
            }
            if (n > 0) { at[o] = pos.size; pos.add(floatArrayOf(x0 + (i + px / n) * s, y0 + (j + py / n) * s, z0 + (k + pz / n) * s)) }
        }
        fun quad(a: Int, b: Int, c: Int, d: Int, flip: Boolean) {
            if (a < 0 || b < 0 || c < 0 || d < 0) return
            for (q in if (flip) intArrayOf(a, c, b, b, c, d) else intArrayOf(a, b, c, b, d, c)) idx.add(q + total)
        }
        val dy = nx; val dz = nx * ny
        for (k in 1 until nz - 1) for (j in 1 until ny - 1) for (i in 1 until nx - 1) {
            val o = (k * ny + j) * nx + i; val a = f[o] < 0f
            if (a != (f[o + 1] < 0f)) quad(at[o - dy - dz], at[o - dz], at[o - dy], at[o], !a)
            if (a != (f[o + dy] < 0f)) quad(at[o - 1 - dz], at[o - 1], at[o - dz], at[o], !a)
            if (a != (f[o + dz] < 0f)) quad(at[o - 1 - dy], at[o - dy], at[o - 1], at[o], !a)
        }
        val w = FloatArray(BONES)
        for (p in pos) {
            val x = p[0]; val y = p[1]; val z = p[2]; val e = s * 0.5f
            var gx = pawField(parts, head, x + e, y, z) - pawField(parts, head, x - e, y, z); var gy = pawField(parts, head, x, y + e, z) - pawField(parts, head, x, y - e, z); var gz = pawField(parts, head, x, y, z + e) - pawField(parts, head, x, y, z - e)
            val l = sqrt(gx * gx + gy * gy + gz * gz) + 1e-9f; gx /= l; gy /= l; gz /= l
            w.fill(0f)
            for (v in parts) { val d = max(0f, v.dist(x, y, z)); val q = exp(-(d / (v.k * 0.5f + 0.003f)).pow(1.4f)); if (q > w[v.bone]) w[v.bone] = q }
            val ear = if (head) max(w[B_EAR], w[B_EAR + 1]) * pawEase(HY + 0.026f, HY + 0.040f, y) else 0f
            val leg = if (head || x < TAIL_X - 0.02f) 0f else 1f - pawEase(0.085f, 0.165f, y)
            val tail = if (head) 0f else pawEase(-TAIL_X, -TAIL_X + 0.035f, -x)
            // which way the hair lies
            var fx: Float; var fy: Float; var fz: Float
            if (head) {
                fx = x - (HX + 0.050f); fy = y - (HY - 0.009f); fz = z * 1.15f
                if (x < HX) fy -= (HX - x) * 1.5f
                if (ear > 0.3f) { fx = -0.2f; fy = 1f; fz = z * 6f }
            } else { fx = pawMix(-1f, -0.12f, leg); fy = pawMix(-0.42f, -1f, leg) * (1f - tail) - 0.12f * tail; fz = sign(z) * 0.10f; if (x > 0.085f && leg < 0.4f) { val k = pawEase(0.085f, 0.135f, x) * (1f - leg / 0.4f); fx = pawMix(fx, -0.45f, k); fy = pawMix(fy, -0.85f, k); fz = pawMix(fz, pawCl(z * 13f, -0.75f, 0.75f) + 0.34f * sin(y * 62f + z * 31f) * cos(z * 74f - y * 23f), k) } }
            val dn = fx * gx + fy * gy + fz * gz; fx -= dn * gx; fy -= dn * gy; fz -= dn * gz
            val fl = 1f / (sqrt(fx * fx + fy * fy + fz * fz) + 1e-3f); fx *= fl; fy *= fl; fz *= fl
            // how long it is
            var fur = 1f
            if (head) {
                val face = pawEase(HX - 0.006f, HX + 0.030f, x)
                fur = pawMix(0.85f, 0.20f, face) * pawMix(1f, 0.30f, ear)
                val ex = x - (HX + EX); val ey = y - (HY + EY); val ez = abs(z) - EZ; fur *= pawMix(0.05f, 1f, pawEase(0.009f, 0.021f, sqrt(ex * ex + ey * ey + ez * ez)))
                val nn = sqrt((x - HX - 0.050f).pow(2) + (y - HY + 0.0100f).pow(2) + z * z); fur *= pawEase(0.005f, 0.018f, nn)
                if (x < HX - 0.02f && y < HY) fur = 1.05f
            } else {
                fur = pawMix(1f, 0.26f, leg) * pawMix(1f, 1.5f, tail)
                if (x > 0.115f && leg < 0.6f) fur *= pawMix(1f, 0.88f + 0.20f * sin(y * 95f + z * 60f) * cos(z * 120f), pawCl(gx * 1.3f) * (1f - leg))        // the ruff
                if (gy < -0.2f && leg < 0.9f) fur *= 1.2f
                if (y < 0.03f && x > TAIL_X) fur = 0.12f
            }
            row.clear()
            row.putFloat(x).putFloat(y).putFloat(z).putFloat(gx).putFloat(gy).putFloat(gz).putFloat(fx).putFloat(fy).putFloat(fz).putFloat(fur)
            val top = w.indices.sortedByDescending { w[it] }.take(4); val sum = top.sumOf { w[it].toDouble() }.toFloat() + 1e-9f
            for (b in top) row.put(b.toByte())
            var left = 255
            for (q in 0..3) { val v = if (q == 3) left else min(left, (w[top[q]] / sum * 255f).roundToInt()); left -= v; row.put(v.toByte()) }
            pawRewound(row); row.get(raw); out.write(raw)
        }
        total += pos.size
    }
    surface(BodyParts, false, 0.0125f, -0.475f, 0.27f, -0.02f, 0.34f, 0.12f)
    surface(HeadParts, true, 0.0052f, 0.13f, 0.30f, 0.20f, 0.395f, 0.075f)
    val vb = pawBytes(out.size()); vb.put(out.toByteArray()); pawRewound(vb)
    val ib = pawBytes(idx.size * 2); idx.forEach { ib.putShort(it.toShort()) }; pawRewound(ib)
    return PawMesh(vb, ib, idx.size, CAT_STRIDE)
}

// ---------------------------------------------------------------- how a cat holds itself

private const val Y = 0; private const val P = 1; private const val A = 2; private const val ROLL = 3; private const val N = 4; private const val H = 5
private const val FLX = 6; private const val FLY = 7; private const val FRX = 8; private const val FRY = 9; private const val FZ = 10; private const val FA = 11
private const val HLX = 12; private const val HLY = 13; private const val HRX = 14; private const val HRY = 15; private const val HZ = 16; private const val HA = 17
private const val TP = 18; private const val TC = 19; private const val TS = 20; private const val BODY = 21; private const val BEND = 22; private const val TILT = 23
private const val POSE = 24

private fun pawPose(y: Float, p: Float, a: Float, n: Float, h: Float, fx: Float, fa: Float, hx: Float, ha: Float, tp: Float, tc: Float, ts: Float,
    r: Float = 0f, fy: Float = 0.013f, hy: Float = 0.013f, fz: Float = 0.034f, hz: Float = 0.042f, body: Float = 0f, bend: Float = 0f, frx: Float = fx, fry: Float = fy) =
    floatArrayOf(y, p, a, r, n, h, fx, fy, frx, fry, fz, fa, hx, hy, hx, hy, hz, ha, tp, tc, ts, body, bend, 0f)

private val Stand = pawPose(0.194f, 0f, 0.02f, 0.05f, 0f, 0.120f, 0f, -0.134f, 0f, 0.75f, -0.16f, 0.05f)
private val Sit = pawPose(0.155f, 0.60f, 0.25f, 0.42f, 0.10f, 0.112f, 0f, 0.014f, 0.95f, 0.26f, -0.05f, 0.64f, hz = 0.054f)
private val Loaf = pawPose(0.082f, 0.03f, 0.05f, 0.30f, 0.05f, 0.165f, 0.90f, -0.050f, 0.95f, 0.42f, -0.11f, 0.56f, hz = 0.060f, fz = 0.028f)
private val Curl = pawPose(0.074f, 0f, 0.05f, -0.30f, -0.20f, 0.085f, 0.90f, 0.02f, 0.95f, 0.42f, -0.11f, 0.72f, r = 0.30f, hz = 0.034f, fz = 0.016f, bend = 0.92f)
private val Flank = pawPose(0.066f, 0f, 0.02f, 0.16f, 0.10f, 0.150f, 0.1f, -0.150f, 0f, 0.05f, -0.05f, 0.18f, r = 1.32f, fy = 0.045f, hy = 0.050f, body = 1f)
private val Belly = pawPose(0.068f, 0f, 0.05f, -0.50f, -1.25f, 0.125f, -0.7f, -0.085f, 0.2f, 0.05f, 0.03f, 0.25f, r = 2.75f, fy = 0.100f, hy = 0.075f, hz = 0.062f, body = 1f, fry = 0.085f)
private val Groom = pawPose(0.152f, 0.56f, 0.28f, 0.10f, -0.50f, 0.112f, 0f, 0.014f, 0.95f, 0.26f, -0.05f, 0.64f, hz = 0.054f, frx = 0.176f, fry = 0.158f)
private val Stretch = pawPose(0.172f, -0.20f, -0.08f, 0.12f, 0.20f, 0.185f, 0.10f, -0.128f, 0f, -0.95f, 0.10f, 0f)
private val Crouch = pawPose(0.122f, -0.05f, 0.03f, -0.05f, 0.05f, 0.130f, 0f, -0.080f, 0.25f, 0.62f, -0.18f, 0.10f)
private val Rear = pawPose(0.168f, 1.02f, 0.12f, 0.80f, 0.42f, 0.150f, -0.6f, -0.010f, 0.70f, 0.95f, -0.32f, 0.20f, fy = 0.225f, hz = 0.050f, frx = 0.165f, fry = 0.275f)
private val Fly = pawPose(0.190f, 0f, 0f, 0.05f, 0.05f, 0.185f, -0.5f, -0.205f, 0.4f, -0.25f, 0f, 0f, fy = 0.085f, hy = 0.080f, body = 1f)

private val Legs = pawPose(0.138f, 0.98f, 0.34f, 0.50f, 0.02f, 0.085f, -0.5f, 0.150f, -0.75f, 0.30f, -0.05f, 0.45f, fy = 0.105f, hy = 0.030f, fz = 0.030f, hz = 0.080f, fry = 0.085f)
private val Puff = pawPose(0.284f, 0f, 0.56f, 0.02f, -0.06f, 0.088f, 0f, -0.096f, 0f, -1.25f, 0.06f, 0f, fz = 0.030f, hz = 0.034f)
private val Low = pawPose(0.104f, -0.07f, 0.02f, -0.10f, 0.08f, 0.145f, 0.35f, -0.072f, 0.55f, 0.50f, -0.14f, 0f, hz = 0.052f)
private val Long = pawPose(0.190f, 0.05f, -0.14f, 0.34f, 0.10f, 0.168f, 0f, -0.215f, 0f, -0.55f, 0.02f, 0f)
private val Itch = pawPose(0.148f, 0.62f, 0.26f, 0.05f, -0.10f, 0.118f, 0f, 0.014f, 0.95f, 0.30f, -0.05f, 0.50f, hz = 0.058f)

private enum class PawMood { LEGS, SCRATCH, ROLL, PUFF, RUB, LASH, GETUP, WALK, SIT, LOAF, CURL, FLANK, BELLY, GROOM, STRETCH, STALK, LEAP, BAT, PET, CHASE, CUDDLE, STAND }

private const val SPAN = 0.212f                              // shoulders to hips

/** A value which has weight: it speeds up, slows down and settles. */
private class PawSprung(var x: Float = 0f, var v: Float = 0f) { fun to(t: Float, w: Float, dt: Float, damp: Float = 1f) { v += (w * w * (t - x) - 2f * damp * w * v) * dt; x += v * dt } }

private class PawCat(val id: Int, val coat: Int, val size: Float, val kitten: Boolean, var x: Float, var z: Float, var heading: Float, var mood: PawMood, var left: Float) {
    val bones = FloatArray(BONES * 12); val pose = Stand.copyOf(); val poseV = FloatArray(POSE); val want = Stand.copyOf()
    var fx = x + cos(heading) * SPAN / 2 * size; var fz = z + sin(heading) * SPAN / 2 * size; var hx = 2 * x - fx; var hz = 2 * z - fz     // shoulders and hips on the ground
    var lead = heading; var turn = 0f; var speed = 0f; var goal = 0f; var tx = x; var tz = z; var then = PawMood.SIT; var faceTo = 9f; var moving = false
    var y = 0f; var vy = 0f; var jumpX = 0f; var jumpZ = 0f; var land = PawSprung()
    var phase = 0f; var trot = 0f; var run = 0f; var legs = 0f; val offs = floatArrayOf(0.25f, 0.75f, 0f, 0.5f)
    val plant = FloatArray(8); val from = FloatArray(8); val swing = FloatArray(4) { -1f }; val e0 = FloatArray(4); val lift = FloatArray(4); val free = FloatArray(4); val local = FloatArray(8); var placed = false
    val tailY = Array(5) { PawSprung() }; val tailP = Array(5) { PawSprung(0.1f) }; var lastHeading = heading
    val lookS = PawSprung(); val nodS = PawSprung(); var lookTo = 0f; var nodTo = 0f; var lookLeft = 0f; val tilt = PawSprung()
    var eyes = 1f; var eyesTo = 1f; var blink = 3f; var mouth = 0f; var mouthTo = 0f; var mate: PawCat? = null; var purr = 0f; var side = if (id % 2 == 0) 1f else -1f; var ear = 0f; var beat = 0; var pace0 = 0.3f; var aim = 9f; var asleep = false; var up = false; var best = 9f; var stall = 0f; var pivot = false; var say = 0f; var since = 0f; var then2 = PawMood.SIT; var thenLeft = 9f; var puff = 0f; var itch = 0f; var tall = false; var rest = false; var restS = 0f; var out = false; var scared = 0f; var lean = 0f; val way = ArrayDeque<FloatArray>(); var sway = 0f; var swayTo = 0f
    val look get() = lookS.x; val nod get() = nodS.x
    val paw = FloatArray(12); val pawV = FloatArray(12); var fresh = true
}

/** Six grown cats and two kittens, and what is on their minds. */
/** Six grown cats, and what is on their minds. Most of them stroll, one or two rest, and one at a time runs. */
private class PawCats {
    private val r = Random(3)
    private var full = false
    private var runIn = 5f; private var runner = 0
    /** The full screen plays; the cover stays quiet. Nobody is moved or restarted by the change. */
    fun play(on: Boolean) {
        if (on == full) return
        full = on; runIn = 4f
        if (on) for ((i, c) in all.withIndex()) c.left = min(c.left, 0.4f + 0.7f * i)
    }
    private fun d(a: Float) = a * PI.toFloat() / 180f
    val all = listOf(
        PawCat(0, 1, 1.03f, false, -0.02f, 0.06f, d(74f), PawMood.SIT, 9f), PawCat(1, 4, 1.00f, false, 0.34f, -0.36f, d(118f), PawMood.LOAF, 14f),
        PawCat(2, 0, 0.99f, false, -0.36f, -0.52f, d(52f), PawMood.STAND, 9f), PawCat(3, 3, 1.01f, false, 0.28f, 0.50f, d(124f), PawMood.GROOM, 9f),
        PawCat(4, 5, 1.03f, false, -0.30f, -1.06f, d(66f), PawMood.SIT, 10f), PawCat(5, 2, 0.98f, false, 0.36f, -1.10f, d(132f), PawMood.LOAF, 16f),
    )
    val push = FloatArray(all.size * 6 * 8); var pushes = 0
    var z0 = -1.7f; var z1 = 1.1f; var wide0 = 0.9f; var wide1 = 0.55f
    private var clock = 0f
    private val t1 = FloatArray(12); private val t2 = FloatArray(12); private val torso = FloatArray(12); private val spot = FloatArray(3)
    private val rest = Array(4) { pawJoints(it) }
    private val a = FloatArray(3); private val b = FloatArray(3); private val k = FloatArray(3); private val f = FloatArray(3); private val pr = FloatArray(3); private val pp = FloatArray(3); private val up = floatArrayOf(0f, 0f, 1f); private val upW = FloatArray(3); private val q3 = FloatArray(3)

    private fun wide(z: Float) = pawMix(wide0, wide1, pawCl((z - z0) / (z1 - z0)))
    private fun black(c: PawCat) = c.coat == 0
    /** The black one never sits down: he strolls, stands for a moment, or runs. */
    private fun set(c: PawCat, m: PawMood, t: Float) { c.since = 0f; c.mood = if (black(c) && (m == PawMood.SIT || m == PawMood.GROOM || m == PawMood.LOAF || m == PawMood.CURL || m == PawMood.FLANK)) PawMood.STAND else m; c.left = t; c.beat = 0; c.goal = 0f }
    private fun go(c: PawCat, x: Float, z: Float, v: Float, then: PawMood) { val qz = pawCl(z, z0, z1); val w = wide(qz); c.tall = r.nextFloat() < 0.45f; send(c.id, pawCl(x, -w, w), qz, v, then, PI.toFloat() / 2 + (r.nextFloat() - 0.5f) * 1.9f) }
    private fun tucked(m: PawMood) = m == PawMood.LOAF || m == PawMood.CURL || m == PawMood.FLANK || m == PawMood.BELLY || m == PawMood.LEAP || m == PawMood.ROLL || m == PawMood.LEGS

    fun start() { repeat(60) { step(0.033f) } }

    /** A finger on the ground at (x, z). Returns true when it met a cat. */
    @Volatile var tapped = 0; private set

    fun touch(x: Float, z: Float): Boolean {
        val c = all.minByOrNull { val q = hypot(it.x - x, it.z - 0.10f * it.size - z); q / (0.6f + 0.4f * it.size) } ?: return false
        if (hypot(c.x - x, c.z - 0.10f * c.size - z) > 0.13f + 0.10f * c.size) return false
        c.ear = 1f; tapped = c.id; if (c.mood == PawMood.LEAP) return true
        val up = pawCl(pawWrap(PI.toFloat() / 2 - c.heading), -1.1f, 1.1f); c.purr = 4f
        when (r.nextInt(5)) {
            0, 1 -> if (tucked(c.mood)) { c.lookTo = up; c.nodTo = 0.5f; c.lookLeft = 3f; c.left = max(c.left, 4f); c.beat = 9 } else set(c, PawMood.PET, 5f)
            2 -> set(c, PawMood.BELLY, 6f)
            3 -> { c.lookTo = up; c.nodTo = 0.6f; c.lookLeft = 3f; if (tucked(c.mood)) set(c, PawMood.STRETCH, 3f) else set(c, PawMood.PET, 4f) }
            else -> { hop(c, 1.35f, cos(c.heading) * 0.25f, sin(c.heading) * 0.25f); c.then = PawMood.CHASE }
        }
        return true
    }
    private fun hop(c: PawCat, v: Float, vx: Float, vz: Float) { c.mood = PawMood.LEAP; c.beat = 0; c.vy = v * (if (c.kitten) 0.85f else 1f); c.jumpX = vx; c.jumpZ = vz; c.left = 0.20f; c.then = PawMood.SIT; c.goal = 0f }

    /** Everybody turns on the spot before he walks, and slows down before his place. */
    private val film = true
    fun act(i: Int, m: PawMood, t: Float = (3f + 4f * r.nextFloat())) { val c = all[i]; c.way.clear(); c.mate = null; c.asleep = false; c.up = false; if (film && abs(c.pose[ROLL]) > 0.6f && m != PawMood.BELLY && m != PawMood.FLANK && m != PawMood.ROLL && m != PawMood.CURL) { set(c, PawMood.GETUP, 0.9f); c.then2 = m; c.thenLeft = t } else set(c, m, t) }
    fun send(i: Int, x: Float, z: Float, v: Float, then: PawMood, aim: Float) { val c = all[i]; c.way.clear(); c.mate = null; c.asleep = false; c.up = false; c.mood = PawMood.WALK; c.beat = 0; c.goal = v; c.pace0 = v; c.tx = x; c.tz = z; c.left = 20f; c.then = then; c.faceTo = 9f; c.aim = aim; c.best = 9f; c.stall = 0f; c.pivot = false }
    /** Walks through points (x, z, speed) without stopping, and then is [then]. */
    fun path(i: Int, then: PawMood, aim: Float, vararg p: Float) { send(i, p[0], p[1], p[2], then, aim); val c = all[i]; c.left = 40f; for (k in 3 until p.size step 3) c.way.add(floatArrayOf(p[k], p[k + 1], p[k + 2])) }
    private fun onward(c: PawCat) { val n = c.way.removeFirst(); c.tx = n[0]; c.tz = n[1]; c.goal = n[2]; c.pace0 = n[2]; c.best = 9f; c.stall = 0f; c.pivot = false }
    fun rub(i: Int, m: Int, t: Float) { val c = all[i]; act(i, PawMood.RUB, t); c.mate = all[m]; val o = all[m]; c.side = if (cos(o.heading) * (c.z - o.z) - sin(o.heading) * (c.x - o.x) > 0f) 1f else -1f }
    fun snuggle(i: Int, m: Int, t: Float) { rub(i, m, t); all[i].mood = PawMood.CUDDLE }
    fun hunt(i: Int, m: Int) { act(i, PawMood.CHASE, 5f); all[i].mate = all[m] }
    fun jump(i: Int, v: Float, vx: Float, vz: Float) { hop(all[i], v, vx, vz) }
    /** Brings somebody who is nearly there exactly to his place. */
    fun draw(i: Int, x: Float, z: Float, h: Float, k: Float) { val c = all[i]; val s = SPAN / 2 * c.size; val a = c.heading + pawWrap(h - c.heading) * k; val nx = c.x + (x - c.x) * k; val nz = c.z + (z - c.z) * k; c.fx = nx + cos(a) * s; c.fz = nz + sin(a) * s; c.hx = nx - cos(a) * s; c.hz = nz - sin(a) * s; c.lead = pawWrap(c.lead + pawWrap(h - c.lead) * k) }
    fun lay(i: Int, x: Float, z: Float, h: Float, m: PawMood, side: Float) { val c = all[i]; val s = SPAN / 2 * c.size; c.x = x; c.z = z; c.heading = h; c.lead = h; c.lastHeading = h; c.fx = x + cos(h) * s; c.fz = z + sin(h) * s; c.hx = x - cos(h) * s; c.hz = z - sin(h) * s; c.placed = false; c.side = side; act(i, m); c.asleep = true }

    private fun next(c: PawCat) {
        val u = r.nextFloat(); val t = 4f + 5f * r.nextFloat(); c.mate = null
        if (!full) { set(c, if (u < 0.40f) PawMood.SIT else if (u < 0.65f) PawMood.GROOM else if (u < 0.90f) PawMood.LOAF else PawMood.STRETCH, if (u < 0.9f) t + 3f else 3.2f); return }
        val walking = all.count { it !== c && (it.mood == PawMood.WALK || it.mood == PawMood.CHASE) }
        if (black(c) || walking < 3 || walking == 3 && u < 0.6f) { stroll(c); return }
        val v = r.nextFloat()
        when {
            v < 0.30f -> set(c, PawMood.GROOM, t)
            v < 0.48f -> set(c, PawMood.LOAF, t)
            v < 0.60f -> set(c, PawMood.STRETCH, 3.2f)
            v < 0.85f -> cuddle(c)
            else -> set(c, PawMood.SIT, t)
        }
    }
    /** To the emptiest of a few places. */
    private fun stroll(c: PawCat) {
        var rx = 0f; var rz = 0f; var best = -1f
        for (k in 0..7) { val qz = pawMix(z0, z1, r.nextFloat()); val qx = (r.nextFloat() * 2f - 1f) * wide(qz); val room = min(all.minOf { if (it === c) 9f else hypot((if (it.mood == PawMood.WALK) it.tx else it.x) - qx, (if (it.mood == PawMood.WALK) it.tz else it.z) - qz) }, 0.55f) + 0.25f * min(0.8f, hypot(c.x - qx, c.z - qz)); if (room > best) { best = room; rx = qx; rz = qz } }
        go(c, rx, rz, 0.27f + 0.08f * r.nextFloat(), if (r.nextFloat() < 0.55f) PawMood.STAND else listOf(PawMood.SIT, PawMood.GROOM, PawMood.LOAF).random(r))
    }
    private fun cuddle(c: PawCat) {
        val m = all.filter { o -> o !== c && !black(o) && (o.mood == PawMood.LOAF || o.mood == PawMood.SIT) && abs(o.x) < 0.28f && all.none { it.mate === o } }.minByOrNull { hypot(it.x - c.x, it.z - c.z) }
        if (m == null) { stroll(c); return }
        val t = 13f + 5f * r.nextFloat(); set(m, PawMood.LOAF, t + 1f); snuggle(c.id, m.id, t)
    }
    /** Every cat has its mad minute, one after the other. */
    private fun race(dt: Float) {
        runIn -= dt; if (runIn > 0f) return
        if (all.any { it.run > 0.15f || it.mood == PawMood.CHASE }) return
        val c = all[intArrayOf(2, 0, 4, 1, 5, 3)[runner % 6]]
        if (c.mood == PawMood.LEAP || c.mood == PawMood.CUDDLE || c.mood == PawMood.PET || c.mood == PawMood.BELLY || c.mood == PawMood.GETUP || all.any { it.mate === c }) { runIn = 0.8f; if (r.nextFloat() < 0.35f) runner++; return }
        val down = c.z < (z0 + z1) / 2; val side = if (c.x > 0f) -1f else 1f; val za = pawMix(z0, z1, if (down) 0.55f else 0.45f); val zb = pawMix(z0, z1, if (down) 0.96f else 0.04f)
        path(c.id, PawMood.STAND, PI.toFloat() / 2 + (r.nextFloat() - 0.5f), side * wide(za) * 0.75f, za, 1.45f, -side * wide(zb) * 0.55f, zb, 1.20f)
        runner++; runIn = 5f + 3f * r.nextFloat()
    }

    fun step(dt: Float) {
        clock += dt; pushes = 0; if (full) race(dt)
        for (c in all) { c.moving = false; think(c, dt); travel(c, dt) }
        for (i in all.indices) for (j in 0 until i) apart(all[i], all[j], dt)
        for (c in all) { settle(c, dt); feet(c, dt); limbs(c, dt); touchGround(c, dt) }
    }

    /** Only the one who is walking gives way; a cat at rest is never pushed over the ground. */
    private fun apart(p: PawCat, q: PawCat, dt: Float) {
        if (p.y > 0.05f || q.y > 0.05f) return
        val near = (if (p.mate === q || q.mate === p) 0.088f else 0.104f) * (p.size + q.size); val wp = if (p.moving && !q.moving) 1f else if (q.moving && !p.moving) 0f else 0.5f; val g0 = min(1f, dt * (if (p.moving || q.moving) 14f else 2.5f))
        for (u in 0..1) for (w in 0..1) {
            var dx = (if (u == 0) p.fx else p.hx) - (if (w == 0) q.fx else q.hx); var dz = (if (u == 0) p.fz else p.hz) - (if (w == 0) q.fz else q.hz); val l = hypot(dx, dz) + 1e-4f
            if (l >= near) continue
            dx /= l; dz /= l; val g = min((near - l) * g0, dt * 0.75f); val a = g * wp; val b = g * (1f - wp)
            if (u == 0) { p.fx += dx * a; p.fz += dz * a } else { p.hx += dx * a; p.hz += dz * a }
            if (w == 0) { q.fx -= dx * b; q.fz -= dz * b } else { q.hx -= dx * b; q.hz -= dz * b }
        }
    }

    private fun steer(c: PawCat, dt: Float, x: Float, z: Float, stop: Float): Boolean {
        val mid = film && c.mood == PawMood.WALK
        val dx = x - (if (mid) c.x else c.fx); val dz = z - (if (mid) c.z else c.fz); val l = hypot(dx, dz)
        if (l < (if (mid) 0.022f else stop)) return true
        // somebody lies there already: this is close enough
        if (!film && c.mood == PawMood.WALK && l < 0.45f && all.any { it !== c && !it.moving && hypot(it.x - x, it.z - z) < 0.21f * (c.size + it.size) && hypot(it.x - c.fx, it.z - c.fz) < 0.25f * (c.size + it.size) }) return true
        c.moving = true
        var ax = dx / l; var az = dz / l
        for (o in all) { if (o === c || o === c.mate || o.y > 0.2f) continue
            val ox = o.x - c.fx; val oz = o.z - c.fz; val far = hypot(ox, oz) + 1e-4f; val room = 0.19f * (c.size + o.size) + 0.22f * c.speed; if (far > room || far > l + 0.05f) continue
            val ahead = (ox * dx + oz * dz) / (far * l); if (ahead < 0f) continue
            val s = if (dx * oz - dz * ox > 0f) 1f else -1f; val k = (1f - far / room) * 3.0f * (0.3f + ahead); ax += oz / far * s * k - ox / far * k * 0.3f; az += -ox / far * s * k - oz / far * k * 0.3f }
        // in the film everybody slows down before his place, so that he does not circle around it
        if (film && c.mood == PawMood.WALK) c.goal = min(c.pace0, 0.14f + 1.7f * l)
        if (film) {
            // he turns on the spot first and only then walks; and when the way is blocked, this is close enough
            val way = atan2(az, ax); val away = abs(pawWrap(way - c.lead))
            val slow = c.mood != PawMood.CHASE && !(c.mood == PawMood.WALK && c.pace0 >= 1f); if (away > (if (c.way.isNotEmpty()) 1.7f else 0.80f) && (slow || c.speed < 0.25f)) c.pivot = true else if (away < (if (c.way.isNotEmpty()) 0.9f else if (slow) 0.25f else 0.55f)) c.pivot = false
            if (c.pivot) { c.speed = max(0f, c.speed - 1.4f * dt); face(c, way, dt); return false }
            if (l < c.best - 0.01f) { c.best = l; c.stall = 0f } else c.stall += dt
            if (c.mood == PawMood.WALK && c.stall > 1.1f) return true
        }
        val off = pawWrap(atan2(az, ax) - c.lead); val most = (if (film) 2.4f else 1.5f) + 1.3f * pawCl(c.speed / 1.2f) + (if (c.kitten) 0.5f else 0f)
        val t = pawCl(off * 2.6f, -most, most); c.turn += (t - c.turn) * min(1f, dt * 6f); if (film) { c.turn = pawCl(c.turn, -0.25f - 3.0f * c.speed / c.size, 0.25f + 3.0f * c.speed / c.size); if (c.mood == PawMood.WALK) c.lookTo = pawCl(off * 0.9f, -0.7f, 0.7f) }; c.lead = pawWrap(c.lead + c.turn * dt)
        // the shoulders cannot turn further than the spine bends
        val bent = pawWrap(c.lead - c.heading); if (abs(bent) > 0.75f) c.lead = pawWrap(c.heading + 0.75f * sign(bent))
        val brake = if (c.goal > 1f) 3.2f else 0.9f
        val v = min(c.goal, sqrt(2f * brake * max(0f, l - stop) + 0.004f)) * pawCl(1.2f - abs(off) * 0.62f, 0.35f, 1f)
        c.speed += pawCl(v - c.speed, -(brake + 0.6f) * dt, (if (c.goal > 1f) 3.6f else 0.8f) * dt)
        return false
    }
    /** Turns on the spot with small steps. True when it is done. */
    private fun face(c: PawCat, to: Float, dt: Float): Boolean {
        val off = pawWrap(to - c.lead); val top = if (c.mood == PawMood.CHASE || c.mood == PawMood.WALK && c.pace0 >= 1f) 3.6f else if (c.kitten) 2.1f else 1.6f; val t = pawCl(off * 2.2f, -top, top); c.turn += (t - c.turn) * min(1f, dt * 2.6f); if (film) { c.lookTo = pawCl(pawWrap(to - c.heading) * 0.85f, -1.0f, 1.0f); c.lookLeft = 0.3f }; c.lead = pawWrap(c.lead + c.turn * dt)
        val bent = pawWrap(c.lead - c.heading); if (abs(bent) > 0.10f) { val m = (abs(bent) - 0.10f) * sign(bent) * min(1f, dt * 9f); val cs = cos(m); val sn = sin(m); val px = pawMix(c.x, c.hx, 0.5f); val pz = pawMix(c.z, c.hz, 0.5f); for (e in 0..1) { val ox = (if (e == 0) c.fx else c.hx) - px; val oz = (if (e == 0) c.fz else c.hz) - pz; val nx = px + ox * cs - oz * sn; val nz = pz + ox * sn + oz * cs; if (e == 0) { c.fx = nx; c.fz = nz } else { c.hx = nx; c.hz = nz } } }
        return abs(off) < 0.12f
    }

    private fun think(c: PawCat, dt: Float) {
        c.left -= dt; c.since += dt; c.purr = max(0f, c.purr - dt); c.ear = max(0f, c.ear - dt * 2.2f); c.eyesTo = 1f; c.want[TILT] = 0f; c.mouthTo = c.say; c.lookLeft -= dt
        if (c.lookLeft < 0f) {                               // a quick look somewhere, then a long calm one
            c.lookLeft = 1.4f + 4f * r.nextFloat(); val u = r.nextFloat()
            if (u < 0.42f) { c.lookTo = pawCl(pawWrap(PI.toFloat() / 2 - c.heading), -1.0f, 1.0f); c.nodTo = 0.50f }
            else if (u < 0.65f) { val o = all.filter { it !== c }.minByOrNull { hypot(it.x - c.x, it.z - c.z) }!!; c.lookTo = pawCl(pawWrap(atan2(o.z - c.z, o.x - c.x) - c.heading), -1.0f, 1.0f); c.nodTo = if (o.kitten) -0.10f else 0.08f }
            else { c.lookTo = (r.nextFloat() - 0.5f) * 1.2f; c.nodTo = 0.22f * r.nextFloat() }
        }
        when (c.mood) {
            PawMood.WALK -> {
                if (film && abs(c.pose[ROLL]) > 0.5f) { copy(Loaf, c); return }
                stride(c)
                if (c.faceTo < 8f) { if (face(c, c.faceTo, dt) || c.left < 0f) { c.faceTo = 9f; set(c, c.then, 2.5f + 4f * r.nextFloat()); if (film && c.aim > 50f) c.asleep = true } }
                else if (c.way.isNotEmpty()) { if (hypot(c.tx - c.fx, c.tz - c.fz) < 0.13f + 0.13f * c.speed || steer(c, dt, c.tx, c.tz, -0.8f)) onward(c) }
                else if (steer(c, dt, c.tx, c.tz, 0.05f) || c.left < 0f) { c.goal = 0f; c.left = 4f; c.faceTo = if (film) pawWrap(if (c.aim > 50f) c.aim - 100f else c.aim) else if (r.nextFloat() < 0.75f) PI.toFloat() / 2 + (r.nextFloat() - 0.5f) * 1.9f else c.lead }
            }
            PawMood.CHASE -> {
                stride(c); val m = c.mate
                if (m == null) { val z = c.z + (if (c.z > (z0 + z1) / 2) -0.9f else 0.9f); go(c, -c.x, z, if (c.kitten) 1.25f else 1.6f, PawMood.SIT); return }
                c.goal = if (c.kitten) 1.35f else 1.7f; c.lookTo = 0f; c.nodTo = 0f
                val met = steer(c, dt, pawCl(m.x, -wide(m.z), wide(m.z)), pawCl(m.z, z0, z1), 0.17f)
                if (met) { hop(c, 1.05f, cos(c.lead) * 0.35f, sin(c.lead) * 0.35f); if (m.kitten && m.mood != PawMood.LEAP) set(m, PawMood.BELLY, 4f) } else if (c.left < 0f) { c.mate = null; set(c, PawMood.SIT, 4f) }
            }
            PawMood.CUDDLE -> {
                val m = c.mate
                if (m == null || m.mood == PawMood.WALK || m.mood == PawMood.LEAP || m.mood == PawMood.STRETCH || c.left < 0f) { c.mate = null; set(c, PawMood.STRETCH, 3f) }
                else {
                    val s = c.side; val off = 0.100f * (c.size + m.size); val al = if (c.kitten) 0.03f else 0f; val h = m.heading
                    val gx = m.x + cos(h) * al - sin(h) * off * s; val gz = m.z + sin(h) * al + cos(h) * off * s; val fr = SPAN / 2 * c.size
                    if (film && c.beat > 1) draw(c.id, gx + cos(h) * (if (c.mood == PawMood.RUB) 0.05f else 0f), gz + sin(h) * (if (c.mood == PawMood.RUB) 0.05f else 0f), h, min(1f, dt * 1.1f))
                    when (c.beat) {
                        0 -> { stride(c); c.goal = if (c.kitten) 0.32f else 0.30f; if (steer(c, dt, gx - cos(h) * 0.22f, gz - sin(h) * 0.22f, 0.07f)) c.beat = 1 }
                        1 -> { stride(c); c.goal = 0.20f; if (steer(c, dt, gx + cos(h) * fr, gz + sin(h) * fr, 0.045f)) c.beat = 2 }
                        2 -> { copy(Stand, c); if (face(c, h, dt)) c.beat = 3 }
                        else -> { copy(Loaf, c); c.lookTo = -s * 0.80f; c.eyesTo = 0.06f; c.nodTo = -0.04f + (if (c.left % 7f < 3f) 0.10f * sin(clock * 7.5f) else 0f); c.want[TILT] = -s * 0.22f; c.lookLeft = 0.5f; m.lookTo = s * 0.50f; m.lookLeft = 0.6f; m.eyesTo = 0.12f; c.purr = 0.5f; c.swayTo = 1f; m.swayTo = 1f }
                    }
                }
            }
            PawMood.GETUP -> { copy(Loaf, c); if (c.left < 0f) set(c, c.then2, c.thenLeft) }
            PawMood.RUB -> {
                val m = c.mate
                if (m == null || m.mood == PawMood.WALK || c.left < 0f) { c.mate = null; set(c, PawMood.SIT, (3f + 4f * r.nextFloat())) }
                else {
                    val s = c.side; val off = 0.092f * (c.size + m.size); val h = m.heading; val gx = m.x - sin(h) * off * s; val gz = m.z + cos(h) * off * s; val fr = SPAN / 2 * c.size; c.tall = true
                    if (c.beat > 0) { c.lookTo = -s * 0.62f; c.lookLeft = 0.5f; c.eyesTo = 0.10f; c.want[TILT] = -s * 0.34f; c.lean = -s * 0.10f; m.lookTo = s * 0.55f; m.lookLeft = 0.5f; m.eyesTo = 0.22f; m.want[TILT] = s * 0.20f; c.purr = 0.5f }
                    if (film && c.beat > 1) draw(c.id, gx + cos(h) * (if (c.mood == PawMood.RUB) 0.05f else 0f), gz + sin(h) * (if (c.mood == PawMood.RUB) 0.05f else 0f), h, min(1f, dt * 1.1f))
                    when (c.beat) {
                        0 -> { stride(c); c.goal = 0.30f; if (steer(c, dt, gx - cos(h) * 0.20f, gz - sin(h) * 0.20f, 0.06f)) c.beat = 1 }
                        1 -> { val l = c.lookTo; stride(c); c.lookTo = l; c.goal = 0.13f; if (steer(c, dt, gx + cos(h) * (fr + 0.07f), gz + sin(h) * (fr + 0.07f), 0.04f)) c.beat = 2; c.lookTo = l; c.nodTo = 0.05f }
                        2 -> { copy(Stand, c); c.want[TP] = -1.35f; if (face(c, h, dt)) c.beat = 3 }
                        else -> { copy(Stand, c); c.want[TP] = -1.35f; c.want[TC] = 0.02f; val q = clock * 2.6f; c.lookTo = -s * (0.72f + 0.22f * sin(q)); c.nodTo = 0.10f + 0.22f * cos(q); c.want[BEND] = 0.05f * s * sin(q) }
                    }
                }
            }
            PawMood.LEGS -> { copy(Legs, c); c.want[TS] *= c.side; c.want[HLX] += 0.006f * sin(clock * 0.9f); c.want[HRY] += 0.006f * max(0f, sin(clock * 1.3f)); if (c.left < 0f) set(c, PawMood.SIT, (3f + 4f * r.nextFloat())) }
            PawMood.SCRATCH -> {
                copy(Itch, c); val on = c.left > 0.7f && c.since > 0.5f; val s = c.side
                if (c.left > 0.45f) { val k = if (s > 0f) HRX else HLX; c.want[k] = 0.100f; c.want[k + 1] = 0.212f; c.want[BEND] = 0.20f * s; c.want[TILT] = 0.40f * s; c.lookTo = 0.50f * s; c.nodTo = -0.18f; c.lookLeft = 0.3f; c.eyesTo = 0.08f }
                c.itch += ((if (on && c.since % 2.1f < 1.6f) 1f else 0f) - c.itch) * min(1f, dt * 9f); if (c.left < 0f) set(c, PawMood.SIT, (3f + 4f * r.nextFloat()))
            }
            PawMood.PUFF -> {
                copy(Puff, c); c.scared = 1f; c.lookTo = 0.10f * sin(clock * 1.1f); c.nodTo = 0.12f; c.lookLeft = 0.4f; c.mouthTo = 0.55f * pawEase(0.5f, 0.8f, c.since) * (1f - pawEase(1.6f, 1.9f, c.since)); c.want[BEND] = 0.10f * c.side
                if (c.left < 0f) set(c, PawMood.SIT, (3f + 4f * r.nextFloat()))
            }
            PawMood.LASH -> { copy(Low, c); c.nodTo = 0.04f; c.lookLeft = 0.4f; c.want[BEND] = 0.05f * sin(clock * 9f) * pawEase(0.5f, 1f, sin(clock * 1.3f)); val m = c.mate; c.lookTo = if (m == null) 0f else pawCl(pawWrap(atan2(m.z - c.z, m.x - c.x) - c.heading), -0.9f, 0.9f); if (c.left < 0f) set(c, PawMood.SIT, (3f + 4f * r.nextFloat())) }
            PawMood.ROLL -> {
                // down on the chest, onto the side, over the back to the other side, and back again
                if (c.since < 0.6f) copy(Loaf, c) else {
                    copy(Belly, c); mirror(c); val q = (c.since - 0.6f) * 1.55f; val to = PI.toFloat() - 1.65f * cos(q); val was = c.want[ROLL]; c.want[ROLL] = c.side * to; val open = 1f - abs(cos(q))
                    c.want[BEND] = c.side * 0.26f * sin(q * 2f + 0.5f); c.want[FLX] += 0.03f * sin(q * 2f); c.want[FRX] += 0.03f * cos(q * 2f); c.want[HLX] -= 0.05f * (1f - open); c.want[HRX] -= 0.05f * (1f - open); c.want[HLY] -= 0.02f * (1f - open); c.want[HRY] -= 0.02f * (1f - open)
                    c.nodTo = 0.05f; c.eyesTo = pawMix(0.25f, 0.9f, open); c.lookLeft = 0.3f; c.lookTo = 0.3f * c.side * sin(q)
                    val mv = c.poseV[ROLL] * 0.022f * c.size * dt; val mx = -sin(c.heading) * mv; val mz = cos(c.heading) * mv; c.fx += mx; c.hx += mx; c.fz += mz; c.hz += mz
                }
                if (c.left < 0f) { if (film) { set(c, PawMood.GETUP, 0.9f); c.then2 = PawMood.SIT; c.thenLeft = (3f + 4f * r.nextFloat()) } else set(c, PawMood.SIT, 4f) }
            }
            PawMood.STAND -> { val l = c.lookTo; val n = c.nodTo; val k = c.lookLeft; stride(c); c.lookTo = l; c.nodTo = n; c.lookLeft = k; c.want[BEND] = 0.05f * sin(clock * 0.7f + c.id); c.want[Y] -= 0.004f * (1f + sin(clock * 0.9f + c.id)); if (c.left < 0f) next(c) }
            PawMood.SIT -> { copy(Sit, c); if (c.left < 0f) next(c) }
            PawMood.LOAF -> { copy(Loaf, c); if (c.id % 2 == 0 && c.beat != 9) c.eyesTo = 0.40f; if (c.left < 0f) set(c, PawMood.STRETCH, 3.2f) }
            PawMood.CURL -> { copy(Curl, c); mirror(c); if (c.beat != 9 || c.lookLeft < 0.2f) { c.lookTo = 0.9f * c.side; c.nodTo = -0.1f; c.eyesTo = 0f }; if (c.left < 0f) set(c, PawMood.STRETCH, 3.4f) }
            PawMood.FLANK -> { copy(Flank, c); mirror(c); c.want[HRX] += 0.010f * sin(clock * 0.8f); if (c.left < 0f) set(c, PawMood.SIT, 4f) }
            PawMood.BELLY -> {
                if (film && c.since < 0.5f && abs(c.pose[ROLL]) < 0.6f) { copy(Loaf, c); return }
                copy(Belly, c); mirror(c); val q = clock * 3.6f + c.id
                c.want[ROLL] += c.side * 0.34f * sin(clock * 1.7f + c.id); c.want[BEND] = 0.20f * sin(clock * 1.7f + c.id + 0.8f)
                c.want[FLX] += 0.024f * sin(q); c.want[FLY] += 0.024f * cos(q); c.want[FRX] += 0.024f * sin(q + 2.2f); c.want[FRY] += 0.024f * cos(q + 2.2f); c.want[HLX] += 0.016f * sin(q * 0.7f); c.want[HRX] += 0.016f * sin(q * 0.7f + 2f)
                c.nodTo = 0.1f; if (c.left < 0f) { if (film) { set(c, PawMood.GETUP, 0.9f); c.then2 = PawMood.SIT; c.thenLeft = (3f + 4f * r.nextFloat()) } else set(c, PawMood.SIT, 4f) }
            }
            PawMood.GROOM -> {
                copy(Groom, c); val lick = c.left % 6f > 1.6f && !c.rest; c.restS += ((if (c.rest) 1f else 0f) - c.restS) * min(1f, dt * 6f); val q = sin(clock * 7.5f); c.lookTo = 0.30f - 0.14f * c.restS; c.lookLeft = 0.4f
                c.nodTo = if (lick) 0.13f * q else 0.36f; if (c.since > 0.25f) { PawRig.point(c.bones, B_HEAD * 12, HX + 0.050f, HY - 0.034f, 0f, f); val sz = c.size; val px = f[0] - c.x; val pz = f[2] - c.z; val k = pawEase(0.25f, 0.8f, c.since) * (1f - c.restS); c.want[FRX] = pawMix(c.want[FRX], (px * cos(c.heading) + pz * sin(c.heading)) / sz + 0.004f, k); c.want[FRY] = pawMix(c.want[FRY], f[1] / sz - 0.008f, k) }
                c.want[FRY] += if (lick) 0.004f * sin(clock * 7.5f + 0.9f) else -0.018f; c.eyesTo = if (lick) 0.12f else 1f
                if (c.left < 0f) next(c)
            }
            PawMood.STRETCH -> { copy(Stretch, c); val g = pawEase(0.9f, 1.4f, c.left); if (c.left < 1.25f) copy(Long, c); if (c.left < 0.35f) copy(Stand, c); c.eyesTo = pawMix(1f, 0.05f, g); c.lookTo = 0f; c.nodTo = 0.1f; c.mouthTo = 0.9f * pawEase(1.0f, 1.3f, c.left) * (1f - pawEase(2.0f, 2.3f, c.left)); if (c.left < 0f) next(c) }
            PawMood.STALK -> {
                if (c.beat == 0) { c.beat = 1; val h = c.heading + (r.nextFloat() - 0.5f) * 1.6f; c.tz = pawCl(c.z + sin(h) * 0.45f, z0, z1); c.tx = pawCl(c.x + cos(h) * 0.45f, -wide(c.tz), wide(c.tz)) }
                copy(Crouch, c); val h = atan2(c.tz - c.z, c.tx - c.x); val ok = abs(pawWrap(h - c.lead)) < 0.15f || face(c, h, dt); if (!ok) c.left = max(c.left, 1.5f); c.lookTo = 0f; c.nodTo = 0f; c.lookLeft = 0.5f
                val wig = 1f - pawEase(0f, 1.0f, c.left); c.want[BEND] = 0.15f * sin(clock * 15f) * wig; c.want[TS] = 0.35f * sin(clock * 5f)
                if (c.left < 0f) { val t = 0.42f; hop(c, 1.30f, pawCl((c.tx - c.x) / t, -1.2f, 1.2f), pawCl((c.tz - c.z) / t, -1.2f, 1.2f)) }
            }
            PawMood.BAT -> {
                copy(Rear, c); val q = clock * 6.5f
                c.want[FLX] += 0.030f * sin(q); c.want[FLY] += 0.038f * cos(q); c.want[FRX] += 0.030f * sin(q + 2.6f); c.want[FRY] += 0.038f * cos(q + 2.6f); c.nodTo = 0.2f; c.lookTo = 0.2f * sin(clock * 2f); c.lookLeft = 0.4f
                if (c.left < 0f) set(c, PawMood.SIT, 3f)
            }
            PawMood.PET -> { copy(if (black(c)) Stand else Sit, c); val q = clock * 1.9f; c.eyesTo = 0.04f; c.lookTo = pawCl(pawWrap(PI.toFloat() / 2 - c.heading), -0.9f, 0.9f) + 0.20f * sin(q); c.nodTo = 0.48f + 0.10f * sin(q * 1.3f); c.want[TILT] = 0.26f * sin(q); c.lookLeft = 0.6f; c.purr = 0.5f; if (c.left < 0f) set(c, PawMood.SIT, 5f) }
            PawMood.LEAP -> {
                c.lookTo = 0f; c.nodTo = 0f
                if (c.beat == 0) { copy(Crouch, c); c.want[Y] = 0.105f; if (c.left < 0f) { c.beat = 1; c.y = 0.001f } }          // gather first, then go
                else {
                    val up = c.vy > 0f; copy(Fly, c); c.want[P] = pawCl(c.vy * 0.38f, -0.42f, 0.55f); c.want[A] = if (up) -0.14f else 0.16f
                    if (!up) { c.want[FLX] = 0.150f; c.want[FRX] = 0.140f; c.want[FLY] = 0.030f; c.want[FRY] = 0.030f; c.want[HLX] = -0.090f; c.want[HRX] = -0.090f }
                    c.y += c.vy * dt; c.vy -= 6.6f * dt; val mx = c.jumpX * dt; val mz = c.jumpZ * dt; c.fx += mx; c.hx += mx; c.fz += mz; c.hz += mz; c.speed = 0f
                    if (c.y <= 0f && c.vy < 0f) { c.land.v += c.vy * 0.42f; c.y = 0f; for (l in 0..3) c.swing[l] = -1f; if (c.then == PawMood.CHASE) { c.mate = null; c.mood = PawMood.CHASE; c.left = 4f; c.beat = 0 } else { set(c, PawMood.STALK, 1.1f); c.beat = 1; c.tx = c.x + cos(c.lead); c.tz = c.z + sin(c.lead); if (r.nextFloat() < 0.75f) set(c, PawMood.SIT, 3f) } }
                }
            }
        }
        if (!c.moving) { if (c.mood != PawMood.WALK && c.mood != PawMood.STALK && c.beat != 2) c.turn *= exp(-dt * 7f); c.speed = max(0f, c.speed - (if (c.speed > 0.6f) 3.5f else 1.0f) * dt) }
    }
    private fun stride(c: PawCat) { copy(Stand, c); c.want[Y] = 0.190f - 0.010f * c.trot - 0.026f * c.run; val up = (if (film) c.tall else c.id % 3 == 0) && c.run < 0.3f; c.want[TP] = if (up) (if (film) -1.42f else -1.05f) else pawMix(0.42f, -0.05f, max(c.trot * 0.6f, c.run)); c.want[TC] = if (up) 0.02f else -0.15f; c.want[TS] = 0f; c.lookTo = pawCl(c.turn * 0.30f, -0.5f, 0.5f); c.nodTo = 0.02f; c.lookLeft = 0.3f }
    private fun copy(p: FloatArray, c: PawCat) { val t = c.want[TILT]; p.copyInto(c.want); c.want[TILT] = t; if (p === Sit || p === Loaf || p === Groom) c.want[TS] *= c.side; if (c.kitten && (p === Stand || p === Sit || p === Groom)) c.want[Y] -= 0.012f }
    private fun mirror(c: PawCat) { c.want[ROLL] *= c.side; c.want[BEND] *= c.side; c.want[TS] *= c.side }

    /** The shoulders lead; the hips are drawn along behind them. */
    private fun travel(c: PawCat, dt: Float) {
        if (c.speed <= 0f) return
        c.fx += cos(c.lead) * c.speed * dt; c.fz += sin(c.lead) * c.speed * dt
        val dx = c.fx - c.hx; val dz = c.fz - c.hz; val l = hypot(dx, dz) + 1e-5f; val s = SPAN * c.size; c.hx = c.fx - dx / l * s; c.hz = c.fz - dz / l * s
    }

    private fun settle(c: PawCat, dt: Float) {
        val w = wide(c.z) + 0.10f; val ox = pawCl(c.x, -w, w) - c.x; if (ox != 0f && !c.out) { c.fx += ox * min(1f, dt * 3f); c.hx += ox * min(1f, dt * 3f) }
        val dx = c.fx - c.hx; val dz = c.fz - c.hz; val l = hypot(dx, dz) + 1e-5f; val s = SPAN * c.size / 2; val mx = (c.fx + c.hx) / 2; val mz = (c.fz + c.hz) / 2
        c.fx = mx + dx / l * s; c.fz = mz + dz / l * s; c.hx = mx - dx / l * s; c.hz = mz - dz / l * s; c.x = mx; c.z = mz; c.heading = atan2(dz, dx)
        if (!c.moving && c.mood != PawMood.WALK && c.mood != PawMood.STALK && !(c.mood == PawMood.CUDDLE && c.beat == 2)) c.lead = pawWrap(c.lead + pawWrap(c.heading - c.lead) * min(1f, dt * 3f))
        val v = c.speed / c.size; val g = 1f - exp(-dt * 6f)
        c.trot += (pawEase(0.52f, 0.72f, v) * (1f - pawEase(1.15f, 1.40f, v)) - c.trot) * g; c.run += (pawEase(1.15f, 1.40f, v) - c.run) * g; c.legs += (pawCl(v / 0.10f) - c.legs) * (1f - exp(-dt * 8f))
        c.phase += dt * pace(c, v); c.phase -= floor(c.phase)
        for (i in 0..3) { val to = if (c.run > 0.5f) RunAt[i] else if (c.trot > 0.5f) TrotAt[i] else WalkAt[i]; var q = to - c.offs[i]; q -= floor(q + 0.5f); c.offs[i] += q * min(1f, dt * 7f) }
        val rate = when (c.mood) { PawMood.LEAP -> 17f; PawMood.BAT -> 9f; PawMood.STALK -> 8f; PawMood.CHASE -> 9f; PawMood.WALK -> 6.5f; PawMood.BELLY, PawMood.GROOM, PawMood.ROLL, PawMood.LEGS -> 6f; PawMood.PUFF -> 12f; PawMood.SCRATCH -> 7.5f; PawMood.CURL, PawMood.FLANK -> 3.4f; else -> 4.6f } * (if (c.kitten) 1.2f else 1f)
        for (i in 0 until POSE) { c.poseV[i] += (rate * rate * (c.want[i] - c.pose[i]) - 2f * rate * c.poseV[i]) * dt; c.pose[i] += c.poseV[i] * dt }
        if (c.mood != PawMood.SCRATCH) c.itch *= 1f - min(1f, dt * 9f); c.scared = max(0f, c.scared - dt * 0.9f); c.puff += ((if (c.mood == PawMood.PUFF) 1f else 0f) - c.puff) * (1f - exp(-dt * (if (c.mood == PawMood.PUFF) 9f else 1.3f))); if (c.mood != PawMood.RUB) c.lean *= 1f - min(1f, dt * 5f); if (c.scared > 0f) c.eyesTo = 1f
        if (c.asleep) { c.eyesTo = 0f; c.eyes = min(c.eyes, c.eyes * (1f - min(1f, dt * 3f))); c.blink = 3f; if (c.mood != PawMood.CURL) { c.lookTo = (0.10f + 0.07f * (c.id % 4)) * c.side; c.nodTo = -0.30f } }
        if (c.up) { c.lookTo = pawCl(pawWrap(PI.toFloat() / 2 - c.heading), -0.9f, 0.9f); c.nodTo = 0.55f; c.lookLeft = 1f; c.eyesTo = 1f }
        c.lookS.to(c.lookTo, 8.5f, dt); c.nodS.to(c.nodTo, 9.5f, dt); c.land.to(0f, 15f, dt, 0.62f)
        c.blink -= dt; if (c.blink < -0.13f) c.blink = 2f + 5f * r.nextFloat()
        c.eyes += ((if (c.blink < 0f) 0f else c.eyesTo) - c.eyes) * (1f - exp(-dt * (if (c.blink < 0f) 38f else 9f))); c.mouth += (c.mouthTo - c.mouth) * (1f - exp(-dt * 8f))
    }
    private fun pace(c: PawCat, v: Float) = if (v < 0.01f) 0f else pawMix(pawMix(0.62f + 1.45f * v, 1.10f + 1.05f * v, c.trot), 1.65f + 0.62f * v, c.run)
    private fun duty(c: PawCat) = pawMix(pawMix(0.66f, 0.47f, c.trot), 0.30f, c.run)

    /** Every paw stays where it was put down until it is lifted again. */
    private fun feet(c: PawCat, dt: Float) {
        val s = c.size; val cs = cos(c.heading); val sn = sin(c.heading); val v = c.speed / s; val f0 = pace(c, v); val on = duty(c); val gait = c.speed > 0.035f * s; val q = c.pose
        var busy = 0; for (l in 0..3) if (c.swing[l] >= 0f) busy++
        for (l in 0..3) {
            val hind = l > 1; val o = l * 2; val sd = if (l % 2 == 0) -1f else 1f
            val lx = q[(if (hind) HLX else FLX) + (if (l % 2 == 0) 0 else 2)]; val lz = sd * (if (hind) q[HZ] else q[FZ]) * (1f - 0.30f * c.legs * (1f - c.run * 0.5f))
            // the front feet belong to the shoulders, which may already point elsewhere
            val bx = if (hind) lx + SPAN / 2 else lx - SPAN / 2; val h = if (hind) pawWrap(c.heading - 0.5f * pawWrap(c.lead - c.heading)) else pawMix(0f, pawWrap(c.lead - c.heading), 0.6f) + c.heading; val ch = cos(h); val sh = sin(h)
            val ex = if (hind) c.hx else c.fx; val ez = if (hind) c.hz else c.fz; val homeX = ex + (ch * bx - sh * lz) * s; val homeZ = ez + (sh * bx + ch * lz) * s
            val loose = tucked(c.mood) && !(c.mood == PawMood.LEAP && c.beat == 0) || (c.mood == PawMood.GROOM && l == 1) || (c.mood == PawMood.BAT && !hind) || (c.mood == PawMood.SCRATCH && c.left > 0.45f && l == (if (c.side > 0f) 3 else 2)) || c.y > 0f
            c.free[l] += ((if (loose) 1f else 0f) - c.free[l]) * (1f - exp(-dt * (if (c.mood == PawMood.LEAP) 26f else 7f)))
            if (!c.placed || loose && c.free[l] > 0.5f) { c.plant[o] = homeX; c.plant[o + 1] = homeZ; c.swing[l] = -1f }
            c.lift[l] = 0f
            if (!loose || c.free[l] <= 0.5f) {
                if (gait) {
                    var u = c.phase - c.offs[l]; u -= floor(u)
                    if (u < on) { if (c.swing[l] >= 0f) c.swing[l] = -1f; if (hypot(c.plant[o] - homeX, c.plant[o + 1] - homeZ) > 0.17f * s) { val g = min(1f, dt * 12f); c.plant[o] += (homeX - c.plant[o]) * g; c.plant[o + 1] += (homeZ - c.plant[o + 1]) * g } }
                    else {
                        val e = (u - on) / (1f - on); if (c.swing[l] < 0f) { c.from[o] = c.plant[o]; c.from[o + 1] = c.plant[o + 1]; c.e0[l] = min(e, 0.85f) }
                        val p = pawCl((e - c.e0[l]) / (1f - c.e0[l])); c.swing[l] = p; val ahead = ((1f - e) * (1f - on) + on * 0.5f) / f0 * c.speed; val way = if (hind) c.heading else c.lead
                        glide(c, l, homeX + cos(way) * ahead, homeZ + sin(way) * ahead, p, pawMix(pawMix(0.020f, 0.030f, c.trot), 0.048f, c.run))
                    }
                } else {
                    val away = hypot(c.plant[o] - homeX, c.plant[o + 1] - homeZ)
                    if (c.swing[l] < 0f && away > 0.020f * s) { val pair = 3 - l; if (busy == 0 || (busy == 1 && c.swing[pair] >= 0f) || away > 0.12f * s) { busy++; c.swing[l] = 0f; c.from[o] = c.plant[o]; c.from[o + 1] = c.plant[o + 1] } }
                    if (c.swing[l] >= 0f) { c.swing[l] += dt / 0.24f; if (c.swing[l] >= 1f) { c.plant[o] = homeX; c.plant[o + 1] = homeZ; c.swing[l] = -1f } else glide(c, l, homeX, homeZ, c.swing[l], 0.016f) }
                }
            }
            val wx = pawMix(c.plant[o], homeX, c.free[l]) - c.x; val wz = pawMix(c.plant[o + 1], homeZ, c.free[l]) - c.z
            c.local[o] = (cs * wx + sn * wz) / s; c.local[o + 1] = (-sn * wx + cs * wz) / s
        }
        c.placed = true
    }
    private fun glide(c: PawCat, l: Int, x: Float, z: Float, p: Float, high: Float) { val o = l * 2; val g = p * p * (3f - 2f * p); c.plant[o] = pawMix(c.from[o], x, g); c.plant[o + 1] = pawMix(c.from[o + 1], z, g); c.lift[l] = high * sin(PI.toFloat() * p.pow(0.75f)) }

    private fun limbs(c: PawCat, dt: Float) {
        val q = c.pose; val m = c.bones; val p = c.phase * TAU; val g = c.legs * c.run; val t = c.legs * c.trot; val w = c.legs * (1f - c.run) * (1f - c.trot)
        val breath = sin(clock * (if (c.mood == PawMood.CURL) 1.5f else 2.2f) + c.id * 1.3f)
        // walk: hips and shoulders roll in turn; trot: a small bounce; run: the back folds and opens
        val bob = 0.0022f * cos(p * 2f + 0.6f) * w + 0.0060f * cos(p * 2f - 2.4f) * t + 0.0100f * cos(p * 2f - 5.0f) * g + c.land.x + 0.0008f * breath
        val pitch = q[P] + 0.012f * sin(p * 2f) * w + 0.105f * cos(p - 1.1f) * g; val arch = q[A] - 0.24f * cos(p - 2.5f) * g + 0.008f * breath - c.land.x * 2.5f
        val bent = pawWrap(c.lead - c.heading); val bend = q[BEND] + pawCl(bent * 0.26f, -0.13f, 0.13f) + 0.045f * sin(p + 0.8f) * w + 0.02f * sin(p) * t
        val mx = -0.01f; val my = 0.20f; val roll = 0.055f * sin(p + 1.2f) * w - pawCl(c.turn * c.speed * 0.16f, -0.22f, 0.22f)
        PawRig.turn(torso, mx, my, 0f, 0f, pitch, q[ROLL] + c.lean); torso[7] += q[Y] - my + bob
        PawRig.turn(t1, mx, my, 0f, -bend, arch, roll); PawRig.mul(torso, 0, t1, 0, m, B_HIP * 12)
        PawRig.turn(t1, mx, my, 0f, bend, -arch, -roll * 0.7f); PawRig.mul(torso, 0, t1, 0, m, B_CHEST * 12)
        // the head stays level and quiet, whatever the body does
        val nk = q[N] + c.nod * 0.30f - 0.10f * g; val chest = (pitch - arch) * (1f - q[BODY]); val steady = -(0.045f * sin(p + 0.8f) * w)
        PawRig.turn(t1, 0.128f, 0.214f, 0f, c.look * 0.40f + steady * 0.5f, nk - chest, 0f); t1[3] -= 0.011f; t1[7] -= 0.007f; PawRig.mul(m, B_CHEST * 12, t1, 0, m, B_NECK * 12)
        PawRig.turn(t1, 0.196f, 0.276f, 0f, c.look * 0.60f + steady * 0.5f, q[H] - q[N] + c.nod * 0.70f + 0.16f * c.mouth, q[TILT] + c.look * 0.10f, if (c.kitten) 1.30f else 0.98f); t1[3] -= 0.007f; t1[7] -= 0.004f; PawRig.mul(m, B_NECK * 12, t1, 0, m, B_HEAD * 12)
        for (e in 0..1) {
            val s = if (e == 0) -1f else 1f; val back = 0.35f * g + (if (c.mood == PawMood.STALK || c.mood == PawMood.LASH) 0.12f else 0f) + 0.55f * min(1f, c.scared * 2f) + (if (c.purr > 0f) 0.14f else 0f); val tw = max(0f, sin(clock * 0.8f + c.id * 2.1f + e * 1.7f) - 0.985f) * 60f
            PawRig.turn(t1, HX - 0.012f, HY + 0.028f, s * 0.027f, s * (back + 0.35f * c.ear * sin(clock * 30f) + 0.20f * tw * sin(clock * 40f)) - 0.12f * c.look, 0.18f * back, s * back * 0.6f); PawRig.mul(m, B_HEAD * 12, t1, 0, m, (B_EAR + e) * 12)
        }
        for (l in 0..3) leg(c, l)
        tail(c, dt, (pitch + arch) * (1f - q[BODY]), p, g)
        val cs = cos(c.heading); val sn = sin(c.heading); val z = c.size; val o = t2
        o[0] = cs * z; o[1] = 0f; o[2] = -sn * z; o[3] = c.x; o[4] = 0f; o[5] = z; o[6] = 0f; o[7] = c.y + 0.012f; o[8] = sn * z; o[9] = 0f; o[10] = cs * z; o[11] = c.z
        for (i in 0 until BONES) { System.arraycopy(m, i * 12, t1, 0, 12); PawRig.mul(o, 0, t1, 0, m, i * 12) }
    }

    /** Five joints with weight. They swing out in a turn and come back late. */
    private fun tail(c: PawCat, dt: Float, hip: Float, p: Float, g: Float) {
        val q = c.pose; val m = c.bones; val spin = pawWrap(c.heading - c.lastHeading) / max(dt, 0.004f); c.lastHeading = c.heading
        val flick = if (c.mood == PawMood.LASH) 2.7f else if (c.mood == PawMood.STALK || c.mood == PawMood.BAT) 1f else 0f; val idle = pawEase(0.2f, 0.9f, sin(clock * 0.37f + c.id * 1.9f))
        c.sway += (c.swayTo - c.sway) * min(1f, dt * 1.5f); c.swayTo = 0f
        for (i in 0..4) {
            val far = i / 4f; val calm = 0.46f * c.sway * (0.25f + 0.75f * far) * sin(clock * (1.7f + 0.25f * (c.id % 3)) + c.id * 2.1f - i * 0.7f) + 0.20f * far * idle * sin(clock * 1.5f + c.id - i * 0.85f) + 0.26f * far * flick * sin(clock * 5.5f - i * 0.9f)
            val ty = -q[TS] * (if (i == 0) 0.75f else 1f) + calm - pawCl(spin, -3f, 3f) * 0.10f + 0.07f * sin(p - 0.5f - i * 0.75f) * c.legs * (1f - g); val hook = if (i > 2 && q[TP] < -0.4f) 0.32f else 0f
            c.tailY[i].to(ty, 9.5f - i * 1.1f, dt, 0.60f); c.tailP[i].to((if (i == 0) q[TP] else q[TC]) + hook + 0.05f * far * calm + 0.16f * c.sway * far * max(0f, sin(clock * 1.25f + c.id)) + 0.09f * sin(p - 1f - i * 0.8f) * g - c.land.v * 0.10f, 10f - i * 1.1f, dt, 0.62f)
            PawRig.turn(t1, TAIL_X - i * TAIL_L, TAIL_Y, 0f, c.tailY[i].x, c.tailP[i].x - (if (i == 0) hip else 0f), 0f, if (c.kitten && i > 0) 0.88f else 1f); PawRig.mul(m, (if (i == 0) B_HIP else B_TAIL + i - 1) * 12, t1, 0, m, (B_TAIL + i) * 12)
        }
    }

    private fun leg(c: PawCat, l: Int) {
        val q = c.pose; val m = c.bones; val hind = l > 1; val s = if (l % 2 == 0) -1f else 1f; val from = (if (hind) B_HIP else B_CHEST) * 12; val j = rest[l]; val o2 = l * 2
        val lx0 = q[(if (hind) HLX else FLX) + (if (l % 2 == 0) 0 else 2)]; val ly = q[(if (hind) HLY else FLY) + (if (l % 2 == 0) 0 else 2)]; val lz0 = s * (if (hind) q[HZ] else q[FZ])
        val kick = if (hind && l == (if (c.side > 0f) 3 else 2)) c.itch * c.free[l] else 0f; val px = c.local[o2] + 0.016f * kick * sin(clock * 38f); val py = pawMix(0.013f + c.lift[l], ly, c.free[l]) + 0.022f * kick * cos(clock * 38f); val pz = c.local[o2 + 1]; var fa = if (hind) q[HA] else q[FA]
        val sw = c.swing[l]
        if (sw >= 0f) fa -= (if (hind) 0.75f else 1.15f) * sin(PI.toFloat() * sw) * (1f - sw * 0.55f) * pawMix(0.75f, 1.15f, max(c.trot, c.run)) * (1f - c.free[l])      // the wrist folds as it comes forward
        else if (c.legs > 0.2f) { val back = (if (hind) -0.134f else 0.112f) - px; fa -= pawCl((back - 0.030f) * 9f, 0f, 0.75f) * c.legs }                                                      // heel up before it leaves
        // the shoulder blade is loose: it slides with the paw and stands up over the leg which carries
        val slide = if (hind) 0f else pawCl((px - 0.115f) * 0.24f, -0.026f, 0.026f) * (1f - q[BODY]); val rise = if (hind) 0f else (if (sw < 0f) 0.0065f else -0.0035f) * c.legs * (1f - c.run)
        PawRig.point(m, from, j[0][0] + slide, j[0][1] + rise, j[0][2], a)
        val fx = j[2][0] - j[3][0]; val fy = j[2][1] - j[3][1]; val ca = cos(fa); val sa = sin(fa); val vx = fx * ca - fy * sa; val vy = fx * sa + fy * ca; val body = q[BODY]
        PawRig.point(torso, 0, lx0, ly, lz0, f); val tx = f[0]; val ty = f[1]; val tz = f[2]; PawRig.point(torso, 0, lx0 + vx, ly + vy, lz0, f); val ox = f[0] - tx; val oy = f[1] - ty; val oz = f[2] - tz
        val ex = pawMix(px, tx, body); val ey = max(0.012f, pawMix(py, ty, body)); val ez = pawMix(pz, tz, body); val ux = pawMix(vx, ox, body); val uy = pawMix(vy, oy, body); val uz = pawMix(0f, oz, body)
        val l1 = dist(j[0], j[1]); val l2 = dist(j[1], j[2]); k[0] = ex + ux; k[1] = ey + uy; k[2] = ez + uz
        var dx = k[0] - a[0]; var dy = k[1] - a[1]; var dz = k[2] - a[2]; val len = sqrt(dx * dx + dy * dy + dz * dz) + 1e-6f; val most = (l1 + l2) * 0.992f
        // near full stretch it eases in instead of snapping straight
        val soft = most * 0.90f; val dl = max(abs(l1 - l2) + 0.006f, if (len > soft) soft + (most - soft) * (1f - exp(-(len - soft) / (most - soft))) else len)
        dx /= len; dy /= len; dz /= len; k[0] = a[0] + dx * dl; k[1] = a[1] + dy * dl; k[2] = a[2] + dz * dl
        pr[0] = if (hind) 1f else -1f; pr[1] = if (hind) 0.12f + 0.26f * pawCl((0.135f - q[Y]) / 0.05f) * (1f - body) else 0f; pr[2] = s * (if (hind) 0.34f else 0.16f)
        for (i in 0..2) pp[i] = m[from + i * 4] * pr[0] + m[from + i * 4 + 1] * pr[1] + m[from + i * 4 + 2] * pr[2]
        val along = (l1 * l1 - l2 * l2 + dl * dl) / (2f * dl); val high = sqrt(max(0f, l1 * l1 - along * along))
        val d0 = pp[0] * dx + pp[1] * dy + pp[2] * dz; var hx = pp[0] - d0 * dx; var hy = pp[1] - d0 * dy; var hz = pp[2] - d0 * dz; val hl = 1f / (sqrt(hx * hx + hy * hy + hz * hz) + 1e-6f); hx *= hl; hy *= hl; hz *= hl
        b[0] = a[0] + dx * along + hx * high; b[1] = max(0.02f, a[1] + dy * along + hy * high); b[2] = a[2] + dz * along + hz * high
        val o = (B_LEG + l * 3) * 12
        PawRig.align(j[0], j[1], pr, a, b, pp, t1); System.arraycopy(t1, 0, m, o, 12)
        PawRig.align(j[1], j[2], pr, b, k, pp, t1); System.arraycopy(t1, 0, m, o + 12, 12)
        // the foot points from the ankle to the paw on the ground, even when the leg could not reach
        f[0] = ex; f[1] = ey; f[2] = ez
        upW[0] = pawMix(0f, torso[2], body); upW[1] = pawMix(0f, torso[6], body); upW[2] = pawMix(1f, torso[10], body)
        PawRig.align(j[2], j[3], up, k, f, upW, t1); System.arraycopy(t1, 0, m, o + 24, 12)
    }
    private fun dist(p: FloatArray, q: FloatArray) = sqrt((p[0] - q[0]).pow(2) + (p[1] - q[1]).pow(2) + (p[2] - q[2]).pow(2))

    /** Tells the leaves where paws and bodies are, and how fast they go. */
    private fun touchGround(c: PawCat, dt: Float) {
        for (l in 0..3) {
            val j = rest[l][3]; PawRig.point(c.bones, (B_LEG + l * 3 + 2) * 12, j[0], j[1], j[2], f); val o = l * 3
            for (i in 0..2) { if (!c.fresh) c.pawV[o + i] = pawMix(c.pawV[o + i], pawCl((f[i] - c.paw[o + i]) / dt, -4f, 4f), 0.6f); c.paw[o + i] = f[i] }
            add(c.paw[o], c.paw[o + 1], c.paw[o + 2], c.pawV[o], c.pawV[o + 1], c.pawV[o + 2], 0.046f + 0.032f * c.size, 0.4f * (if (c.y > 0.02f) 1f else pawEase(0.55f, 1.0f, c.speed)))
        }
        c.fresh = false
        val vx = cos(c.lead) * c.speed + (if (c.y > 0f) c.jumpX else 0f); val vz = sin(c.lead) * c.speed + (if (c.y > 0f) c.jumpZ else 0f)
        for (e in 0..1) { PawRig.point(c.bones, e * 12, if (e == 0) -0.10f else 0.09f, 0.18f, 0f, f); add(f[0], f[1], f[2], vx, 0f, vz, 0.10f * c.size + 0.02f, 1f) }
    }
    private fun add(x: Float, y: Float, z: Float, vx: Float, vy: Float, vz: Float, r: Float, kind: Float) { val o = pushes++ * 8; push[o] = x; push[o + 1] = y; push[o + 2] = z; push[o + 3] = vx; push[o + 4] = vy; push[o + 5] = vz; push[o + 6] = r; push[o + 7] = kind }
}
private val WalkAt = floatArrayOf(0.25f, 0.75f, 0f, 0.5f); private val TrotAt = floatArrayOf(0.5f, 0f, 0f, 0.5f); private val RunAt = floatArrayOf(0.60f, 0.48f, 0f, 0.11f)


private const val LEAF_FLOATS = 10

/** The thick layer underneath, which never moves. */
private fun buildCarpet(n: Int, x0: Float, x1: Float, z0: Float, z1: Float): ByteBuffer {
    val b = pawBytes(n * LEAF_FLOATS * 4); val r = Random(5)
    var i = 0
    while (i < n) {
        val x = pawMix(x0, x1, r.nextFloat()); val z = pawMix(z0, z1, r.nextFloat())
        val thick = 0.62f * pawNoise2(x * 2.3f + 30f, z * 2.3f + 30f, 1) + 0.38f * pawNoise2(x * 6.1f + 9f, z * 6.1f + 9f, 2)
        if (r.nextFloat() > pawEase(0.13f, 0.36f, thick) + 0.05f) { if (r.nextFloat() < 0.97f) continue }
        val yaw = r.nextFloat() * TAU; val a = r.nextFloat() * TAU; val t = 0.70f * r.nextFloat(); val f = (if (r.nextFloat() < 0.35f) PI.toFloat() else 0f) / 2f - PI.toFloat() / 4f
        // yaw * lay-down, then tilt
        val q = floatArrayOf(cos(yaw / 2) * sin(f), sin(yaw / 2) * cos(f), -sin(yaw / 2) * sin(f), cos(yaw / 2) * cos(f)); val tx = cos(a) * sin(t / 2); val tz = sin(a) * sin(t / 2); val tw = cos(t / 2)
        b.putFloat(x).putFloat(0.004f + 0.018f * (i / n.toFloat()) + 0.006f * r.nextFloat()).putFloat(z).putFloat(pawMix(0.026f, 0.042f, r.nextFloat()))
        b.putFloat(tw * q[0] + tx * q[3] - tz * q[1]).putFloat(tw * q[1] - tx * q[2] + tz * q[0]).putFloat(tw * q[2] + tx * q[1] + tz * q[3]).putFloat(tw * q[3] - tx * q[0] - tz * q[2])
        b.putFloat(r.nextFloat()).putFloat(pawMix(-1f, 1f, r.nextFloat())); i++
    }
    return pawRewound(b) as ByteBuffer
}

/** One ginkgo leaf as a fan: (across -1..1, out 0..1); the stem has out < 0. */
private fun buildLeaf(cols: Int, rings: Int, stem: Int): PawMesh {
    val v = ArrayList<Float>(); val x = ArrayList<Int>()
    for (k in 0..rings) for (c in 0..cols) { v.add(c * 2f / cols - 1f); v.add(k / rings.toFloat()) }
    for (k in 0 until rings) for (c in 0 until cols) { val a = k * (cols + 1) + c; val b = a + cols + 1; if (k > 0) x.addAll(listOf(a, a + 1, b + 1)); x.addAll(listOf(a, b + 1, b)) }
    val s = v.size / 2
    for (k in 0..stem) { v.add(-1f); v.add(-0.001f - k / stem.toFloat()); v.add(1f); v.add(-0.001f - k / stem.toFloat()) }
    for (k in 0 until stem) { val a = s + k * 2; x.addAll(listOf(a, a + 1, a + 2, a + 1, a + 3, a + 2)) }
    val vb = pawBytes(v.size * 4); v.forEach { vb.putFloat(it) }; pawRewound(vb); val ib = pawBytes(x.size * 2); x.forEach { ib.putShort(it.toShort()) }; pawRewound(ib)
    return PawMesh(vb, ib, x.size, 8)
}

// ---------------------------------------------------------------- light and surfaces

private const val PAW_LIGHT = """#version 300 es
precision highp float;
precision highp sampler2DShadow;
precision mediump sampler3D;
uniform mat4 uSunVP;
uniform vec3 uSun, uEye;
uniform sampler2DShadow uShade;
uniform float uTexel, uWave;

uniform vec2 uWaveCenter;
const vec3 SUN = vec3(2.75, 2.24, 1.55);
const vec3 SKY = vec3(0.35, 0.36, 0.375);
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
vec3 inSun(vec3 p) { vec4 q = uSunVP * vec4(p, 1.0); return q.xyz * 0.5 + 0.5; }
float soft(vec3 q, float r, float bias) {
  float e = r * uTexel; q.z -= bias;
  return 0.5 * (texture(uShade, q + vec3(-0.65 * e, -0.65 * e, 0.0)) + texture(uShade, q + vec3(0.65 * e, 0.65 * e, 0.0)));
}
// the cats' own shadow: wide, soft, and never quite dark
float pets(vec3 q, float r, float bias) {
  q.z -= bias; float s = 0.0;
  for (int i = 0; i < 6; i++) { float a = float(i) * 2.39996, l = sqrt((float(i) + 0.5) / 6.0) * r * 0.000977; s += texture(uShade, q + vec3(cos(a) * l, sin(a) * l, 0.0)); }
  return s / 6.0;
}
float shadeOf(vec3 q) { return mix(0.03, 1.0, pets(q, 7.0, 0.0016)); }
vec3 film(vec3 c) { c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)); }
"""

private const val LEAF_SHAPE = """
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec4 iPlace;
layout(location = 2) in vec4 iTurn;
layout(location = 3) in vec2 iSeed;
uniform mat4 uVP;
vec3 spin(vec4 q, vec3 v) { return v + 2.0 * cross(q.xyz, cross(q.xyz, v) + q.w * v); }
vec3 fan(vec2 p, float s, float c) {
  if (p.y < 0.0) { float t = -p.y; return vec3(p.x * mix(0.030, 0.017, t) + 0.10 * t * t * (s - 0.5) * 3.0, -0.52 - t * 0.98, 0.10 * t * t * c); }
  float a = p.x * mix(1.02, 1.28, s);
  float R = 1.0 - (0.10 + 0.34 * fract(s * 7.3)) * exp(-p.x * p.x * 70.0) - 0.17 * p.x * p.x * p.x * p.x + 0.026 * sin(p.x * 13.0 + s * 40.0) + 0.012 * sin(p.x * 25.0 + s * 90.0);
  float r = p.y * R; vec2 q = vec2(sin(a), cos(a)) * r;
  float z = c * 0.30 * q.x * q.x + 0.085 * p.y * p.y * sin(p.x * 7.0 + s * 30.0) + (fract(s * 3.7) - 0.4) * 0.34 * r * r - 0.10 * abs(q.x) * fract(s * 5.1);
  return vec3(q.x, q.y - 0.52, z);
}
vec3 place(vec2 p) { return iPlace.xyz + spin(iTurn, fan(p, iSeed.x, iSeed.y) * iPlace.w); }
"""
private val LeafV = PAW_LIGHT + LEAF_SHAPE + """
out vec3 vP, vN; out vec2 vL; out float vS;
void main() {
  vec3 p = place(aPos); vec2 e = aPos; float d = 0.04; vec2 o = e.y < 0.0 ? vec2(0.0) : e;
  vec2 k = vec2(clamp(o.x, -0.95, 0.95), max(o.y, 0.12));
  vec3 u = place(k + vec2(d, 0.0)) - place(k - vec2(d, 0.0)), v = place(k + vec2(0.0, d)) - place(k - vec2(0.0, d));
  vP = p; vN = normalize(cross(u, v)); vL = aPos; vS = iSeed.x; gl_Position = uVP * vec4(p, 1.0);
}"""
private const val LEAF_COLOUR = """
uniform vec3 uTone[8];
vec3 leafTone(int k, float s, vec2 l) {
  float m = fract(s * 13.7), n = fract(s * 29.3);
  vec3 c = mix(uTone[k], uTone[k + 1], smoothstep(0.0, 0.55, m)); c = mix(c, uTone[k + 2], smoothstep(0.6, 1.0, m) * 0.85);
  c = mix(c, uTone[k + 3], (1.0 - smoothstep(0.0, 0.7, l.y)) * 0.35 * n);
  return c * mix(0.80, 1.12, fract(s * 51.1));
}
"""
private val LeafF = PAW_LIGHT + LEAF_COLOUR + """
in vec3 vP, vN; in vec2 vL; in float vS;
uniform float uBake;
out vec4 o;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); float back = dot(N, V) < 0.0 ? 1.0 : 0.0; if (back > 0.5) N = -N;
  float wave = smoothstep(-0.12, 0.12, uWave - length(vP.xz - uWaveCenter) + 0.25 * vnoise(vP.xz * 5.0) + 0.14 * (vS - 0.5));
  vec3 c = mix(leafTone(0, vS, vL), leafTone(4, vS, vL), wave);
  float w = fwidth(vL.x) * 60.0;
  if (vL.y >= 0.0) {
    float fine = sin(vL.x * 95.0 + sin(vL.x * 31.0) * 1.2), rib = mix(sin(vL.x * 47.0), fine, smoothstep(0.35, 0.6, vL.y));
    float show = 1.0 - smoothstep(0.7, 2.2, w);
    c *= 1.0 + 0.11 * rib * show; N = normalize(N + 0.16 * rib * show * normalize(cross(N, V)));
    c *= mix(1.0, 0.72, smoothstep(0.90, 1.0, vL.y) * fract(vS * 17.0)); c *= 0.93 + 0.14 * vnoise(vL * vec2(6.0, 4.0) + vS * 90.0);
    c = mix(c, c * vec3(0.55, 0.40, 0.28), smoothstep(0.78, 0.9, vnoise(vL * 5.0 + vS * 60.0)) * step(0.72, fract(vS * 23.0)));
    c *= mix(1.0, 1.10, back);
  } else c = mix(c * vec3(0.85, 0.8, 0.6), vec3(0.45, 0.36, 0.10), 0.4);
  float nl = dot(N, uSun), sun = uBake > 1.5 ? 0.0 : uBake > 0.5 ? soft(inSun(vP), 1.1, 0.0011) : shadeOf(inSun(vP));
  float deep = mix(0.58, 1.0, smoothstep(0.002, 0.030, vP.y));
  vec3 through = c * c * vec3(1.35, 1.0, 0.5);
  vec3 L = c * SUN * max(nl, 0.0) * sun + through * SUN * 0.62 * max(-nl, 0.0) * sun + through * SUN * 0.10 * sun;
  vec3 H = normalize(uSun + V); float g = pow(max(dot(N, H), 0.0), 38.0) * 0.22 + 0.05 * pow(1.0 - max(dot(N, V), 0.0), 4.0);
  L += SUN * g * sun * step(0.0, nl);
  L += c * (SKY * (0.55 + 0.45 * N.y) + mix(uTone[1], uTone[5], wave) * 0.34) * deep;
  if (uBake < 0.5) L *= mix(0.66, 1.0, shadeOf(inSun(vP)));
  o = vec4(film(L * 0.92), uBake > 0.5 ? vS : 1.0);   // a baked leaf keeps its own number for the wave's edge
}"""
private val LeafShadeV = PAW_LIGHT + LEAF_SHAPE + "void main() { gl_Position = uSunVP * vec4(place(aPos), 1.0); }"
private const val NothingF = "#version 300 es\nprecision mediump float; void main() {}"

private val SoilV = PAW_LIGHT + "layout(location = 0) in vec2 aPos; uniform mat4 uVP; out vec3 vP; void main() { vP = vec3(aPos.x * 4.0, 0.0, aPos.y * 5.0 - 0.8); gl_Position = uVP * vec4(vP, 1.0); }"
private val SoilF = PAW_LIGHT + """
in vec3 vP; uniform float uBake; out vec4 o;
float h(vec2 p) { return 0.5 * vnoise(p * 9.0) + 0.28 * vnoise(p * 27.0) + 0.16 * vnoise(p * 83.0) + 0.10 * vnoise(p * 210.0); }
void main() {
  vec2 p = vP.xz; float e = 0.004, a = h(p); vec3 N = normalize(vec3(a - h(p + vec2(e, 0.0)), 0.16, a - h(p + vec2(0.0, e))));
  vec3 c = mix(vec3(0.022, 0.015, 0.010), vec3(0.075, 0.055, 0.038), a); float peb = smoothstep(0.80, 0.86, vnoise(p * 34.0)); c = mix(c, vec3(0.16, 0.14, 0.12) * (0.6 + 0.6 * vnoise(p * 90.0)), peb * 0.25);
  float sun = uBake > 1.5 ? 0.0 : soft(inSun(vP), 1.4, 0.0012);
  o = vec4(film(c * (SUN * max(dot(N, uSun), 0.0) * sun + SKY * 0.85)), 0.5);
}"""

private const val CopyF = "#version 300 es\nprecision highp float; in vec2 v; out vec4 o; uniform sampler2D uPicture; uniform vec3 uPart; void main() { vec2 t = v * 0.5 + 0.5; o = vec4(texture(uPicture, vec2(t.x, uPart.x + t.y * uPart.y)).rgb, uPart.z); }"
private const val ScreenV = "#version 300 es\nlayout(location = 0) in vec2 aPos; out vec2 v; void main() { v = aPos; gl_Position = vec4(aPos, 0.0, 1.0); }"
/** The carpet, painted once in sun and once in shade; the cats' shadows choose between the two. */
private val FloorF = PAW_LIGHT + """
in vec2 v; out vec4 o;
uniform sampler2D uLit0, uDim0, uLit1, uDim1; uniform highp sampler2D uFar; uniform mat4 uBack, uBakeBack, uBakeVP, uVP; uniform float uSwap;
void main() {
  // where this pixel meets the leaves, and where that spot is in the baked picture
  vec4 a = uBack * vec4(v, -1.0, 1.0), b = uBack * vec4(v, 1.0, 1.0); vec3 n = a.xyz / a.w, f = b.xyz / b.w;
  vec3 G = mix(n, f, clamp((n.y - 0.012) / max(n.y - f.y, 0.0001), 0.0, 1.0));
  vec4 k = uBakeVP * vec4(G, 1.0); vec2 t = k.xy / k.w * 0.5 + 0.5;
  float z = texture(uFar, t).r; vec4 q = uBakeBack * vec4(t * 2.0 - 1.0, z * 2.0 - 1.0, 1.0); vec3 P = q.xyz / q.w;
  float s = mix(0.14, 1.0, shadeOf(inSun(P + vec3(0.0, 0.004, 0.0))));
  vec4 top = texture(uLit1, t); vec3 c = mix(texture(uDim1, t).rgb, top.rgb, s);
  if (uSwap > 0.5) { float w = smoothstep(-0.12, 0.12, uWave - length(P.xz - uWaveCenter) + 0.25 * vnoise(P.xz * 5.0) + 0.14 * (top.a - 0.5)); c = mix(mix(texture(uDim0, t).rgb, texture(uLit0, t).rgb, s), c, w); }
  c *= mix(0.90, 1.0, s);
  o = vec4(c, 1.0); vec4 d = uVP * vec4(P, 1.0); gl_FragDepth = d.z / d.w * 0.5 + 0.5;
}"""
private val BlobV = PAW_LIGHT + "layout(location = 0) in vec2 aPos; uniform mat4 uVP; uniform vec4 uBlob; out vec2 v; void main() { v = aPos; gl_Position = uVP * vec4(uBlob.x + aPos.x * uBlob.z, 0.03, uBlob.y + aPos.y * uBlob.z, 1.0); }"
private const val BlobF = "#version 300 es\nprecision highp float; in vec2 v; uniform vec4 uBlob; out vec4 o; void main() { float d = max(0.0, 1.0 - dot(v, v)); o = vec4(0.05, 0.025, 0.0, d * d * uBlob.w); }"

private const val CAT_SKIN = """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aLie; layout(location = 3) in uvec4 aBone; layout(location = 4) in vec4 aPart;
uniform vec4 uBones[69];
uniform float uMouth;
void skin(vec3 p, vec3 n, vec3 t, out vec3 P, out vec3 Nn, out vec3 T) {
  float jaw = uMouth * smoothstep(0.236, 0.250, p.x) * (1.0 - smoothstep(0.2655, 0.2725, p.y)) * step(0.2, p.y); p.y -= 0.013 * jaw; p.x -= 0.004 * jaw;
  vec4 a = vec4(0.0), b = vec4(0.0), c = vec4(0.0);
  for (int i = 0; i < 4; i++) { int k = int(aBone[i]) * 3; float w = aPart[i]; a += uBones[k] * w; b += uBones[k + 1] * w; c += uBones[k + 2] * w; }
  vec4 q = vec4(p, 1.0); P = vec3(dot(a, q), dot(b, q), dot(c, q));
  Nn = normalize(vec3(dot(a.xyz, n), dot(b.xyz, n), dot(c.xyz, n))); T = vec3(dot(a.xyz, t), dot(b.xyz, t), dot(c.xyz, t)); T /= length(T) + 1e-4;
}
"""
private val CatV = PAW_LIGHT + CAT_SKIN + """
uniform mat4 uVP; uniform float uFur, uSize, uShell;
out vec3 vP, vN, vT, vQ, vR, vL; out float vFur, vSun;
void main() {
  vec3 P, N, T; skin(aPos, aNor, aLie.xyz, P, N, T);
  float len = uFur * aLie.w * uSize, h = uShell;
  vec3 lay = T - vec3(0.0, 0.18, 0.0);
  P += N * len * h * (1.0 - 0.34 * h) + lay * len * h * h * 0.80;
  vSun = mix(0.06, 1.0, pets(inSun(P + N * 0.008), 3.0, 0.0030));      // soft enough to be known only at the corners
  vP = P; vN = N; vT = normalize(T + N * 0.55 + 1e-4); vQ = aPos; vR = aNor; vL = aLie.xyz; vFur = aLie.w * uFur; gl_Position = uVP * vec4(P, 1.0);
}"""
private fun catF(taps: Int) = PAW_LIGHT + "const int TAPS = $taps;\n" + """
in vec3 vP, vN, vT, vQ, vR, vL; in float vFur, vSun;
uniform sampler3D uHair; uniform float uShell, uFur, uMouth, uSeed, uOpen; uniform int uCoat; uniform vec3 uGold;
out vec4 o;
const vec3 WHITE = vec3(0.69, 0.655, 0.61), ORANGE = vec3(0.520, 0.185, 0.040), SAND = vec3(0.660, 0.350, 0.135), CREAM = vec3(0.72, 0.50, 0.28), GREY = vec3(0.150, 0.143, 0.146), COAL = vec3(0.0125, 0.0110, 0.0115);
float n3(vec3 p) { return texture(uHair, p).b; }
float bands(float x, float w) { return smoothstep(0.5 - w, 0.5 + w, 0.5 + 0.5 * sin(x)); }
vec3 coat(vec3 p, out vec3 nose) {
  vec3 h = p - vec3(0.226, 0.297, 0.0); float az = abs(p.z), head = smoothstep(0.182, 0.200, p.x) * smoothstep(0.232, 0.250, p.y);
  float n = n3(p * 3.1 + uSeed) - 0.5, n2 = n3(p * 9.0 + uSeed * 1.7) - 0.5; float tail = smoothstep(0.175, 0.200, -p.x), tt = clamp((-p.x - 0.175) / 0.27, 0.0, 1.0);
  float top = smoothstep(0.170, 0.215, p.y + n * 0.06); nose = vec3(0.62, 0.27, 0.22);
  float muzzle = smoothstep(0.020, 0.030, h.x + 0.35 * max(0.0, -h.y - 0.01) + n2 * 0.006) * (1.0 - smoothstep(-0.009, 0.001, h.y));
  float mark = bands(az * 330.0 + n2 * 3.0, 0.35) * smoothstep(0.012, 0.026, h.y) * smoothstep(-0.02, 0.01, h.x) * head;      // the M on the forehead
  float cheek = bands(h.y * 420.0 + az * 120.0 + n2 * 4.0, 0.3) * smoothstep(0.024, 0.036, az) * (1.0 - smoothstep(0.0, 0.012, h.y)) * head;
  float tabby = bands(p.x * 112.0 + (p.y - 0.18) * 26.0 * sign(p.x) + n * 7.0, 0.42) * smoothstep(0.11, 0.17, p.y) * (1.0 - head) * (1.0 - tail);
  float legs = bands(p.y * 230.0 + n2 * 4.0, 0.4) * (1.0 - smoothstep(0.11, 0.15, p.y)) * (1.0 - tail);
  if (uCoat == 0) { nose = vec3(0.022, 0.018, 0.018); vec3 c = mix(COAL, vec3(0.030, 0.017, 0.012), 0.35 * smoothstep(-0.1, 0.3, n)); float s = length((p - vec3(0.150, 0.196, 0.004)) * vec3(0.6, 1.0, 1.0)); return mix(c, WHITE * 0.85, (1.0 - smoothstep(0.007, 0.014, s + n2 * 0.006))); }
  if (uCoat == 1) {
    vec3 c = WHITE; float cap = smoothstep(0.017, 0.025, h.y + n2 * 0.014 - 0.45 * max(az - 0.030, 0.0)) * smoothstep(0.0055, 0.0100, az + n2 * 0.008) * smoothstep(-0.034, -0.018, h.x + n2 * 0.01);
    c = mix(c, mix(ORANGE, SAND, 0.45 + 0.4 * n2), head * cap);
    float dab = max(1.0 - smoothstep(0.0055, 0.0095, length((h - vec3(0.043, -0.0065, -0.0105)) * vec3(0.6, 0.8, 1.1)) + n2 * 0.008), max(1.0 - smoothstep(0.004, 0.008, length((h - vec3(0.043, -0.016, 0.0120)) * vec3(0.6, 0.9, 1.1)) + n2 * 0.008), 0.7 * (1.0 - smoothstep(0.004, 0.009, length((h - vec3(0.038, -0.039, 0.0)) * vec3(0.5, 1.0, 0.8)) + n2 * 0.006)))); c = mix(c, mix(ORANGE, SAND, 0.3), dab * head);
    float patchy = smoothstep(0.115, 0.145, n) * top * (1.0 - head) * (1.0 - smoothstep(0.085, 0.115, p.x)); c = mix(c, mix(ORANGE, SAND, 0.45), patchy);
    return mix(c, mix(mix(ORANGE, SAND, 0.55 + 0.6 * n2), WHITE, 0.55 * smoothstep(0.72, 1.0, tt)), tail); }
  if (uCoat == 2) { nose = vec3(0.66, 0.24, 0.17); vec3 c = mix(CREAM, SAND, 0.42 + 0.45 * n); c = mix(c, mix(ORANGE, SAND, 0.55), 0.50 * max(tabby, max(legs * 0.6, max(mark, cheek))) + 0.35 * tail * bands(p.x * 150.0, 0.4)); return mix(c, WHITE * vec3(1.0, 0.95, 0.86), 0.65 * max(muzzle, 1.0 - smoothstep(0.125, 0.160, p.y + 0.3 * az + tail))); }
  if (uCoat == 3) { nose = vec3(0.62, 0.25, 0.17); vec3 c = mix(ORANGE, SAND, 0.52 + 0.7 * n2); c = mix(c, ORANGE * 0.92, 0.55 * max(tabby, max(mark, max(cheek, legs * 0.5)))); float bib = smoothstep(0.128, 0.150, p.x) * (1.0 - smoothstep(0.215, 0.245, p.y)) * (1.0 - head); c = mix(c, CREAM * 1.06, 0.8 * bib); c = mix(c, WHITE, 0.92 * muzzle * head); c = mix(c, WHITE, 0.8 * (1.0 - smoothstep(0.004, 0.009, length(vec2(h.y - 0.018, az - 0.020)))) * head); return mix(c, CREAM * 1.08, tail * smoothstep(0.60, 0.92, tt + n2 * 0.2)); }
  if (uCoat == 4) {
    vec3 cc = mix(ORANGE, SAND, 0.30 + 0.5 * n2); cc = mix(cc, ORANGE * 0.72, 0.6 * max(mark, cheek));
    float cap = smoothstep(-0.018, -0.006, h.y + n2 * 0.008 + 0.55 * max(az - 0.012, 0.0) - 0.45 * max(h.x - 0.022, 0.0) - 0.9 * max(0.010 - az, 0.0) * step(0.03, h.x) * 0.0) * (1.0 - 0.95 * muzzle);
    float blaze = (1.0 - smoothstep(0.002, 0.007, abs(az - 0.0115) + n2 * 0.004)) * smoothstep(0.026, 0.034, h.x) * (1.0 - smoothstep(0.004, 0.012, h.y));
    vec3 c = mix(WHITE, cc, head * cap); c = mix(c, WHITE, blaze * 0.85); float nape = smoothstep(0.225, 0.245, p.y + (0.16 - p.x) * 0.35 + n * 0.02) * step(p.x, 0.215) * smoothstep(0.07, 0.11, p.x) * (1.0 - head); c = mix(c, cc, nape);
    float spot = smoothstep(0.10, 0.13, n) * top * (1.0 - head) * step(p.x, 0.05); c = mix(c, cc, spot);
    return mix(c, mix(ORANGE * 0.85, mix(SAND, WHITE, 0.35), bands(p.x * 170.0, 0.35)), tail); }
  nose = vec3(0.045, 0.035, 0.036); vec3 c = mix(GREY, GREY * 1.35, 0.5 + n2);
  float low = 1.0 - smoothstep(0.150, 0.172, p.y + n * 0.05 - 0.9 * max(p.x - 0.10, 0.0) * step(p.y, 0.245)); c = mix(c, WHITE, max(low, smoothstep(0.128, 0.146, p.x + n2 * 0.012) * (1.0 - smoothstep(0.235, 0.262, p.y))) * (1.0 - head) * (1.0 - tail));
  float blaze = 1.0 - smoothstep(0.0045, 0.0085, az + n2 * 0.006 - 0.10 * max(h.y - 0.004, 0.0) + 0.02 * step(h.y, -0.002)); blaze *= smoothstep(0.0, 0.02, h.x) * (1.0 - smoothstep(0.034, 0.044, h.y));
  float lower = smoothstep(0.004, 0.013, -h.y - 0.004 + 0.24 * max(h.x - 0.02, 0.0) + n2 * 0.007) * smoothstep(-0.012, 0.008, h.x); float bridge = (1.0 - smoothstep(0.006, 0.009, az)) * smoothstep(0.034, 0.038, h.x) * smoothstep(-0.012, -0.007, h.y);
  c = mix(c, WHITE, head * max(blaze, lower * (1.0 - bridge))); c = mix(c, WHITE, (1.0 - smoothstep(0.258, 0.272, p.y + n2 * 0.01)) * smoothstep(0.185, 0.200, p.x + 0.2 * (p.y - 0.24)));
  return c;
}
void main() {
  vec3 p = vQ; float az = abs(p.z); vec3 h = p - vec3(0.226, 0.297, 0.0);
  // every hair keeps its place on the skin through all the layers
  float long_ = smoothstep(0.004, 0.018, vFur); vec3 d = normalize(vL + 1e-4) * mix(0.0022, 0.0040, long_); float f1 = mix(15.0, 9.5, long_);
  float hair = TAPS > 2 ? texture(uHair, (p - d * 1.5) * f1).r + texture(uHair, (p - d * 0.5) * f1).r + texture(uHair, (p + d * 0.5) * f1).r + texture(uHair, (p + d * 1.5) * f1).r : 2.0 * (texture(uHair, (p - d) * f1).r + texture(uHair, (p + d) * f1).r);
  hair = clamp((hair * 0.25 - 0.5) * 2.6 + 0.5, 0.0, 1.0); hair = mix(hair, texture(uHair, p * 26.0 + 0.37).g, 0.25);
  float et = clamp((h.y - 0.040) / 0.030, 0.0, 1.0); float inEar = smoothstep(0.034, 0.042, h.y) * smoothstep(0.25, 0.60, vR.x) * (1.0 - smoothstep(0.45, 1.05, abs(az - mix(0.0315, 0.0400, et)) / mix(0.0125, 0.0040, et)));
  float bare = 1.0 - smoothstep(0.0, 0.0022, vFur);
  float alpha = 1.0;
  if (uShell > 0.0) { alpha = smoothstep(uShell * 0.86 - 0.12, uShell * 0.86 + 0.14, hair + 0.05) * (1.0 - 0.40 * uShell); if (bare > 0.6 || alpha < 0.02) discard; }
  vec3 noseC, c = coat(p, noseC);
  vec3 N = normalize(vN), T = normalize(vT), V = normalize(uEye - vP);
  float dark = 1.0 - smoothstep(0.02, 0.10, c.r);
  float front = smoothstep(0.085, 0.135, p.x) * smoothstep(0.10, 0.14, p.y) * (1.0 - smoothstep(0.235, 0.265, p.y));
  c *= mix(mix(0.60, 1.26, hair), mix(0.83, 1.13, hair), front * 0.68) * mix(0.62, 1.10, mix(0.55, uShell, long_ * 0.8 + 0.2));
  c = mix(c, mix(vec3(0.50, 0.235, 0.19), vec3(0.20, 0.075, 0.06), 1.0 - et) * (dark > 0.5 ? 0.16 : 1.0), inEar * (0.85 - 0.75 * uShell)); c = mix(c, WHITE * (dark > 0.5 ? 0.06 : 0.9), smoothstep(0.55, 0.8, hair) * inEar * 0.55 * (1.0 - et) * uShell);
  // nose leather, lips, lids
  float nz = length((h - vec3(0.0500, -0.0098, 0.0)) * vec3(0.6, 1.20, 0.74 + 0.75 * smoothstep(-0.008, -0.0155, h.y))); float nose = (1.0 - smoothstep(0.0046, 0.0060, nz)) * step(0.040, h.x);
  float holes = 1.0 - smoothstep(0.0009, 0.0020, length(vec2((h.y + 0.0112) * 1.5, az - 0.0033))); c = mix(c, noseC * (0.80 + 0.35 * smoothstep(-0.014, -0.007, h.y)), nose); c = mix(c, noseC * 0.12, nose * holes);
  float lip = (1.0 - smoothstep(0.0007, 0.0020, abs(h.y + 0.0322 - 0.42 * max(az - 0.004, 0.0)))) * step(0.030, h.x) * smoothstep(0.017, 0.009, az); float split = (1.0 - smoothstep(0.0005, 0.0016, az)) * step(0.038, h.x) * step(-0.0325, h.y) * step(h.y, -0.0145);
  c = mix(c, vec3(0.10, 0.035, 0.03) * (dark > 0.5 ? 0.3 : 1.0), max(lip * 0.42, split * 0.5));
  float open = uMouth * smoothstep(0.032, 0.036, h.x) * (1.0 - smoothstep(0.0085, 0.012, length(vec2((h.y + 0.0345) * 1.5, p.z)))); vec3 gape = mix(vec3(0.42, 0.10, 0.09), vec3(0.05, 0.008, 0.008), smoothstep(-0.038, -0.030, h.y)); c = mix(c, gape, open);
  float eye = length((h - vec3(0.0335, 0.0115, sign(p.z) * 0.0220)) * vec3(0.7, 1.15, 1.0)); c *= 1.0 - 0.18 * (1.0 - smoothstep(0.0090, 0.0150, eye)); c = mix(c, c * 0.55, (1.0 - smoothstep(0.0008, 0.0026, abs(h.y - 0.0045 + 1.1 * (0.0135 - az)))) * step(0.0085, az) * step(az, 0.0140) * step(0.03, h.x) * (1.0 - dark));      // the corner of the eye runs towards the nose
  float toe = step(p.y, 0.020) * step(-0.17, p.x) * (1.0 - smoothstep(0.0, 0.0022, abs(fract((az - 0.036 + (p.x < 0.0 ? -0.006 : 0.0)) / 0.0092) - 0.5) * 0.0092)); c *= 1.0 - 0.35 * toe * step(0.1, abs(p.x));
  float sun = vSun;
  float nl = dot(N, uSun), wrapd = clamp((nl + 0.28) / 1.28, 0.0, 1.0);
  float occ = mix(0.45, 1.0, uShell) * mix(0.55, 1.0, smoothstep(0.0, 0.10, vP.y)); occ = mix(1.0, occ, 0.75);
  vec3 L = c * SUN * wrapd * wrapd * sun + c * (SKY * (0.62 + 0.38 * N.y) + uGold * (0.42 - 0.38 * N.y)) * occ;
  float th = dot(T, normalize(uSun + V)), st = sqrt(max(0.0, 1.0 - th * th));
  L += SUN * sun * smoothstep(-0.25, 0.3, nl) * (pow(st, 70.0) * 0.050 + pow(st, 16.0) * mix(0.022, 0.009, dark) * mix(vec3(1.0), c * 1.6 + 0.12, 0.6)) * (0.3 + 0.7 * uShell) * (1.0 - nose) * mix(0.6, 1.4, hair);
  float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0); L += (c * 0.9 + 0.012) * SUN * rim * sun * (0.25 + 0.75 * max(0.0, dot(-V, uSun) + 0.6)) * uShell * 0.9; L += c * SKY * rim * 0.35 + SKY * rim * 0.016;
  if (nose > 0.5) L += SUN * sun * 0.12 * pow(max(dot(N, normalize(uSun + V)), 0.0), 40.0);
  o = vec4(film(L * 0.92), alpha);
}"""
private val CatShadeV = PAW_LIGHT + CAT_SKIN + "uniform float uFur, uSize; void main() { vec3 P, N, T; skin(aPos, aNor, aLie.xyz, P, N, T); gl_Position = uSunVP * vec4(P + N * uFur * aLie.w * uSize * 0.5, 1.0); }"

private val EyeV = PAW_LIGHT + """
layout(location = 0) in vec2 aPos; uniform mat4 uVP; uniform vec4 uBones[3]; uniform float uSide; uniform vec3 uBall; uniform float uBig;
out vec3 vP, vN; out vec2 v;
void main() {
  vec3 f = normalize(vec3(0.875, 0.10, 0.475 * uSide)), r = normalize(cross(vec3(0.0, 1.0, 0.0), f)), u = cross(f, r); v = aPos * vec2(uSide, 1.0);
  float e = length(aPos) + 1e-5, a = min(e, 1.0) * 0.86 * uBig; vec3 n = f * cos(a) + (r * aPos.x + u * aPos.y) / e * sin(a); vec3 p = vec3(uBall.xy, uBall.z * uSide) + n * 0.0150; vec4 q = vec4(p, 1.0);
  vP = vec3(dot(uBones[0], q), dot(uBones[1], q), dot(uBones[2], q)); vN = normalize(vec3(dot(uBones[0].xyz, n), dot(uBones[1].xyz, n), dot(uBones[2].xyz, n))); gl_Position = uVP * vec4(vP + normalize(uEye - vP) * 0.0030, 1.0);
}"""
private val EyeF = PAW_LIGHT + """
in vec3 vP, vN; in vec2 v; uniform float uOpen, uPupil; uniform vec3 uIris, uLidUp, uLidLow; uniform vec2 uGaze; uniform vec3 uGold; out vec4 o;
float lids(vec2 q, float k) { float x = q.x / 0.76, s = max(0.0, 1.0 - x * x); float e = min(0.58 * pow(s, 0.60) * k - q.y - 0.10 * (1.0 - k), q.y + 0.10 * (1.0 - k) + 0.47 * pow(s, 0.78) * k); return min(e, (1.0 - abs(x)) * 0.62); }
void main() {
  vec2 q = v; q.y += q.x * 0.20 * uOpen; q.y -= (0.55 * q.x * q.x - 0.12) * (1.0 - uOpen); float e = lids(q, uOpen), full = lids(q, 1.0), px = fwidth(q.y) * 0.8;
  vec3 N = normalize(vN), V = normalize(uEye - vP); float sun = pets(inSun(vP + N * 0.012), 3.0, 0.0034);
  vec2 g = (v - uGaze) / 0.60; float r = length(g); vec2 pq = g / vec2(mix(0.13, 0.62, uPupil), 0.80); float pupil = 1.0 - smoothstep(0.88, 1.10, length(pq));
  float a = atan(g.y, g.x); vec3 c = uIris * 0.74 * (0.70 + 0.38 * vnoise(vec2(a * 9.0, r * 3.0)) + 0.26 * vnoise(vec2(a * 23.0, 2.0))); c = mix(c * vec3(1.20, 0.98, 0.50), c, smoothstep(0.20, 0.60, r)); c *= 1.0 - 0.80 * smoothstep(0.78, 1.02, r); c = mix(c, vec3(0.004), pupil);
  vec3 L = c * (SUN * (0.22 + 0.55 * max(dot(N, uSun), 0.0)) * mix(0.35, 1.0, sun) + SKY * 1.0); vec3 R = reflect(-V, N);
  L += mix(uGold * 0.30, SKY * 1.4, smoothstep(-0.2, 0.7, R.y)) * (0.035 + 0.5 * pow(1.0 - max(dot(N, V), 0.0), 4.0));
  L += vec3(2.8) * smoothstep(0.085, 0.045, length((v - vec2(0.13, 0.17)) * vec2(1.0, 0.85))) + vec3(0.35) * smoothstep(0.10, 0.02, length(v - vec2(-0.16, -0.16)));
  float up = 0.58 * pow(max(0.0, 1.0 - q.x * q.x / 0.5776), 0.60) * uOpen - q.y; L *= mix(0.22, 1.0, smoothstep(0.0, 0.26, up)) * mix(0.35, 1.0, smoothstep(0.0, 0.10, e));
  // the lids: a dark wet edge, then thin fur which melts into the face
  vec3 l = mix(uLidLow, uLidUp, smoothstep(-0.20, 0.10, q.y)) * (0.78 + 0.20 * vnoise(q * vec2(34.0, 9.0))); float rim = 1.0 - smoothstep(0.03, mix(0.075, 0.115, uOpen), -e); l = mix(l, vec3(0.030, 0.017, 0.013) * min(1.0, 0.25 + 2.0 * uLidUp.r), rim);
  float nl = clamp((dot(N, uSun) + 0.28) / 1.28, 0.0, 1.0); vec3 S = l * SUN * nl * nl * sun + l * (SKY * 0.85 + uGold * 0.25) * 0.8 + SUN * 0.03 * sun * rim * pow(max(dot(N, normalize(uSun + V)), 0.0), 20.0);
  float inside = smoothstep(-px, px, e); float cover = max(inside, (1.0 - smoothstep(0.02, 0.17, -full)) * mix(1.0 - smoothstep(0.06, 0.30, -e), 1.0, smoothstep(0.0, 0.5, uOpen)));
  if (cover < 0.01) discard; o = vec4(film(mix(S, L, inside) * 0.95), cover);
}"""
private val WhiskerV = PAW_LIGHT + """
layout(location = 0) in vec4 aPos; layout(location = 1) in vec4 aTip; uniform mat4 uVP; uniform vec4 uBones[3]; uniform float uPixel; out float vA;
vec3 at(float t) { vec3 p = mix(aPos.xyz, aTip.xyz, t); p.y -= 0.016 * t * t; vec4 q = vec4(p, 1.0); vec3 w = vec3(dot(uBones[0], q), dot(uBones[1], q), dot(uBones[2], q)); return w; }
void main() { float t = aPos.w; vec4 a = uVP * vec4(at(t), 1.0), b = uVP * vec4(at(t + 0.05), 1.0); vec2 d = normalize(b.xy / b.w - a.xy / a.w + 1e-6); a.xy += vec2(-d.y, d.x) * aTip.w * uPixel * a.w * mix(1.15, 0.45, t); vA = mix(0.75, 0.12, t); gl_Position = a; }"""
private const val WhiskerF = "#version 300 es\nprecision mediump float; in float vA; uniform vec3 uTint; out vec4 o; void main() { o = vec4(uTint, vA); }"

private class PawProgram(v: String, f: String) {
    val id: Int = GL.glCreateProgram()
    private val at = HashMap<String, Int>()
    init {
        for ((type, src) in listOf(GL.GL_VERTEX_SHADER to v, GL.GL_FRAGMENT_SHADER to f)) {
            val s = GL.glCreateShader(type); GL.glShaderSource(s, src); GL.glCompileShader(s)
            val ok = IntArray(1); GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "Paws shader: " + GL.glGetShaderInfoLog(s) + src.takeLast(300) }
            GL.glAttachShader(id, s)
        }
        GL.glLinkProgram(id)
        val ok = IntArray(1); GL.glGetProgramiv(id, GL.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "Paws program: " + GL.glGetProgramInfoLog(id) }
    }
    operator fun get(name: String) = at.getOrPut(name) { GL.glGetUniformLocation(id, name) }
}

/** Looks down at the ground from high up, like the photo. */
private class PawCamera {
    val vp = FloatArray(16); val eye = FloatArray(3); val back = FloatArray(16)
    private var sx = 1f; private var sy = 1f; private var ox = 0f; private var oy = 0f; private var c = 1f; private var s = 0f
    /**
     * [width] metres of ground fill a rectangle [rect] of the picture wide, whose middle is at ([cx], [cy]) in 0..1
     * from the top left. [aspect] is the picture's width over height. A rect of 1 in the middle is a plain view.
     */
    fun set(z: Float, width: Float, pitch: Float, rect: Float, aspect: Float, cx: Float, cy: Float) {
        val d = width / 2f * PawLens; c = cos(pitch); s = sin(pitch)
        eye[0] = 0f; eye[1] = 0.1f + d * s; eye[2] = z + d * c
        val v = FloatArray(16); v[0] = 1f; v[5] = c; v[9] = -s; v[6] = s; v[10] = c; v[15] = 1f
        v[12] = -eye[0]; v[13] = -(c * eye[1] - s * eye[2]); v[14] = -(s * eye[1] + c * eye[2])
        sx = PawLens * rect; sy = sx * aspect; ox = cx * 2f - 1f; oy = 1f - cy * 2f
        val near = d * 0.30f; val far = d * 3f
        val p = FloatArray(16); p[0] = sx; p[5] = sy; p[8] = -ox; p[9] = -oy; p[10] = -(far + near) / (far - near); p[11] = -1f; p[14] = -2f * far * near / (far - near)
        pawMat4(p, v, vp)
        // the way back from the picture to the ground
        val ip = FloatArray(16); ip[0] = 1f / sx; ip[5] = 1f / sy; ip[11] = 1f / p[14]; ip[12] = -ox / sx; ip[13] = -oy / sy; ip[14] = -1f; ip[15] = p[10] / p[14]
        val iv = FloatArray(16); iv[0] = 1f; iv[5] = c; iv[6] = -s; iv[9] = s; iv[10] = c; iv[12] = eye[0]; iv[13] = eye[1]; iv[14] = eye[2]; iv[15] = 1f
        pawMat4(iv, ip, back)
    }
    fun ground(nx: Float, ny: Float, y: Float, out: FloatArray) {
        val vx = (nx - ox) / sx; val vy = (ny - oy) / sy; val dy = vy * c - s; val dz = -vy * s - c; val t = (y - eye[1]) / min(dy, -0.05f)
        out[0] = eye[0] + vx * t; out[1] = eye[2] + dz * t
    }
}

/** Leaf colours: deep, main, light, near the stem. */
private val PawTones = listOf(
    floatArrayOf(0.64f, 0.255f, 0.004f, 0.86f, 0.42f, 0.006f, 0.95f, 0.58f, 0.026f, 0.50f, 0.44f, 0.02f),
    floatArrayOf(0.42f, 0.040f, 0.012f, 0.70f, 0.105f, 0.018f, 0.86f, 0.26f, 0.035f, 0.55f, 0.20f, 0.02f),
    floatArrayOf(0.085f, 0.20f, 0.018f, 0.20f, 0.39f, 0.030f, 0.46f, 0.60f, 0.075f, 0.34f, 0.46f, 0.05f),
    floatArrayOf(0.66f, 0.21f, 0.28f, 0.86f, 0.40f, 0.46f, 0.94f, 0.64f, 0.66f, 0.70f, 0.42f, 0.30f),
    floatArrayOf(0.42f, 0.44f, 0.50f, 0.66f, 0.68f, 0.72f, 0.86f, 0.86f, 0.84f, 0.50f, 0.54f, 0.48f),
)
private val PawIris = floatArrayOf(0.44f, 0.46f, 0.10f, 0.36f, 0.30f, 0.11f, 0.52f, 0.34f, 0.08f, 0.40f, 0.46f, 0.36f, 0.36f, 0.40f, 0.17f, 0.50f, 0.42f, 0.07f)
private val PawLids = floatArrayOf(0.013f, 0.0115f, 0.012f, 0.013f, 0.0115f, 0.012f, 0.50f, 0.24f, 0.085f, 0.64f, 0.56f, 0.48f, 0.56f, 0.32f, 0.14f, 0.60f, 0.40f, 0.22f, 0.56f, 0.30f, 0.12f, 0.66f, 0.52f, 0.38f, 0.47f, 0.20f, 0.060f, 0.58f, 0.40f, 0.26f, 0.165f, 0.155f, 0.155f, 0.42f, 0.40f, 0.38f)
private val PawFur = floatArrayOf(0.0080f, 0.0225f, 0.0085f, 0.0205f, 0.0100f, 0.0160f)

private class PawParts(val cat: PawMesh, val leaf: PawMesh, val far: PawMesh, val hair: ByteBuffer, val balls: FloatArray)
private val pawParts: PawParts by lazy {
    val hair = pawBytes(64 * 64 * 64 * 4); val r = Random(9); val grid = FloatArray(512) { r.nextFloat() }
    fun g(x: Int, y: Int, z: Int) = grid[(x and 7) + (y and 7) * 8 + (z and 7) * 64]
    val e = FloatArray(8) { val t = it / 8f; t * t * (3 - 2 * t) }
    for (z in 0 until 64) for (y in 0 until 64) for (x in 0 until 64) {
        val i = x shr 3; val j = y shr 3; val k = z shr 3; val u = e[x and 7]; val v = e[y and 7]; val w = e[z and 7]
        val s = pawMix(pawMix(pawMix(g(i, j, k), g(i + 1, j, k), u), pawMix(g(i, j + 1, k), g(i + 1, j + 1, k), u), v), pawMix(pawMix(g(i, j, k + 1), g(i + 1, j, k + 1), u), pawMix(g(i, j + 1, k + 1), g(i + 1, j + 1, k + 1), u), v), w)
        hair.put((r.nextFloat() * 255).toInt().toByte()).put((r.nextFloat() * 255).toInt().toByte()).put((s * 255).toInt().toByte()).put(-1)
    }
    pawRewound(hair)
    // where the skin is, along the way the eye looks out
    val dx = 0.875f; val dy = 0.10f; val dz = 0.475f; val l = sqrt(dx * dx + dy * dy + dz * dz); var t = 0f; val ox = HX + EX - 0.0200f; val oy = HY + EY - 0.0023f; val oz = EZ - 0.0109f
    while (t < 0.06f && pawField(HeadParts, true, ox + dx / l * t, oy + dy / l * t, oz + dz / l * t) < 0f) t += 0.0004f
    t += 0.0026f - 0.0150f
    PawParts(buildCat(), buildLeaf(14, 3, 3), buildLeaf(7, 2, 1), hair, floatArrayOf(ox + dx / l * t, oy + dy / l * t, oz + dz / l * t))
}

/** The carpet painted for one framing: a lit and a shaded picture per colour slot, and its depth. Slot 0 is always gold. */
private class PawGround {
    var step = 0
    var w = 0; var h = 0; var tall = 1f
    val camera = PawCamera()
    val lit = IntArray(3); val dim = IntArray(3); val tone = intArrayOf(-1, -1, -1)
    var far = 0; var scratch = 0; var fbo = 0
    fun slot(t: Int) = if (t == 0) (if (tone[0] == 0) 0 else -1) else if (tone[1] == t) 1 else if (tone[2] == t) 2 else -1
}

private const val PIECE = 1000

/**
 * Draws everything. It lives exactly as long as one GL context and all calls come from the stage's thread.
 *
 * The cover and the full screen each keep their own [PawGround], baked at their own size and framing, so switching
 * between them never rebakes. The floor shader reprojects a ground to whatever camera is looking, which is what
 * lets the intro and the exit move the camera over the full ground.
 */
private class PawRenderer(private val parts: PawParts, private val q: SceneQuality, val world: PawWorld) {
    val camera = PawCamera()
    val coverGround = PawGround(); val fullGround = PawGround()
    var target = 0
    private var wave = 99f; private var waveX = 0f; private var waveZ = 0f
    private lateinit var leafP: PawProgram; private lateinit var soilP: PawProgram; private lateinit var floorP: PawProgram; private lateinit var catP: PawProgram; private lateinit var blobP: PawProgram
    private lateinit var eyeP: PawProgram; private lateinit var hairP: PawProgram; private lateinit var leafS: PawProgram; private lateinit var catS: PawProgram
    private var quad = 0; private var catVao = 0; private var bedVao = 0; private var eyeVao = 0; private var eyeCount = 0; private var hairVao = 0; private var hairCount = 0
    private var bedVbo = 0; private var bedCount = 0; private var looseVao = 0; private var looseVbo = 0; private var looseVersion = 0
    private var wool = 0; private var shadeMap = 0; private var shadeFbo = 0; private var bedShade = 0; private var bedShadeFbo = 0; private val map = q.shadow
    private val sunVP = FloatArray(16); private val sun = FloatArray(3); private val tones = FloatArray(24); private val spot = FloatArray(2)
    private val leaf = if (q == SceneQuality.LOW) parts.far else parts.leaf; private val small = if (q == SceneQuality.MAX) parts.leaf else parts.far
    /** Samples per pixel when the ground is painted. */
    var bakeSamples = if (q == SceneQuality.MAX) 4 else 2
    private var bakeFbo = 0; private val bakeBuffers = IntArray(2); private var bakeW = 0; private var bakeH = 0
    private val looseBuffer = pawBytes(world.loose.data.size * 4)

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }
    private fun mesh(m: PawMesh): Int {
        val vao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(vao)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, m.vertices.capacity(), pawRewound(m.vertices), GL.GL_STATIC_DRAW)
        GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, m.indices.capacity(), pawRewound(m.indices), GL.GL_STATIC_DRAW)
        return vao
    }
    private fun leafMesh(m: PawMesh, instances: Int): Int {
        val vao = mesh(m); GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 8, 0)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, instances)
        for ((i, o) in listOf(4 to 0, 4 to 16, 2 to 32).withIndex()) { GL.glEnableVertexAttribArray(i + 1); GL.glVertexAttribPointer(i + 1, o.first, GL.GL_FLOAT, false, LEAF_FLOATS * 4, o.second); GL.glVertexAttribDivisor(i + 1, 1) }
        return vao
    }

    fun create() {
        leafP = PawProgram(LeafV, LeafF); soilP = PawProgram(SoilV, SoilF); floorP = PawProgram(ScreenV, FloorF); catP = PawProgram(CatV, catF(if (q == SceneQuality.MAX) 4 else 2)); blobP = PawProgram(BlobV, BlobF)
        eyeP = PawProgram(EyeV, EyeF); hairP = PawProgram(WhiskerV, WhiskerF); leafS = PawProgram(LeafShadeV, NothingF); catS = PawProgram(CatShadeV, NothingF)
        val q = pawBytes(32); floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f).forEach { q.putFloat(it) }; pawRewound(q)
        quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, 32, q, GL.GL_STATIC_DRAW)
        GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 8, 0)
        catVao = mesh(parts.cat)
        for ((i, o) in listOf(3 to 0, 3 to 12, 4 to 24).withIndex()) { GL.glEnableVertexAttribArray(i); GL.glVertexAttribPointer(i, o.first, GL.GL_FLOAT, false, CAT_STRIDE, o.second) }
        GL.glEnableVertexAttribArray(3); GL.glVertexAttribIPointer(3, 4, GL.GL_UNSIGNED_BYTE, CAT_STRIDE, 40); GL.glEnableVertexAttribArray(4); GL.glVertexAttribPointer(4, 4, GL.GL_UNSIGNED_BYTE, true, CAT_STRIDE, 44)
        bedVbo = gen(GL::glGenBuffers); bedVao = leafMesh(leaf, bedVbo)
        looseVbo = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, looseVbo); GL.glBufferData(GL.GL_ARRAY_BUFFER, looseBuffer.capacity(), null, GL.GL_DYNAMIC_DRAW)
        looseVao = leafMesh(small, looseVbo)
        // the eye: a small disc, bent over the eyeball in the shader
        val ev = ArrayList<Float>(); val ex = ArrayList<Int>(); for (k in 0..6) for (c in 0..20) { val a = c / 20f * TAU; ev.add(cos(a) * k / 6f); ev.add(sin(a) * k / 6f) }
        for (k in 0 until 6) for (c in 0 until 20) { val a = k * 21 + c; ex.addAll(listOf(a, a + 1, a + 21, a + 1, a + 22, a + 21)) }
        eyeCount = ex.size; eyeVao = mesh(PawMesh(floats(ev), shorts(ex), ex.size, 8)); GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 8, 0)
        // whiskers and brows: root, tip
        val wv = ArrayList<Float>(); val wx = ArrayList<Int>(); val r = Random(4)
        for (s in intArrayOf(-1, 1)) for (i in 0 until 14) {
            val brow = i > 10; val a = i % 4; val b = i / 4
            val rx = if (brow) HX + 0.026f else HX + 0.041f - a * 0.0034f; val ry = if (brow) HY + 0.030f else HY - 0.0185f - b * 0.0038f; val rz = s * (if (brow) 0.018f + (i - 11) * 0.002f else 0.0135f + a * 0.0020f)
            val len = if (brow) 0.030f + 0.012f * r.nextFloat() else 0.046f + 0.028f * r.nextFloat(); val up = if (brow) 0.85f else 0.26f - b * 0.26f + 0.12f * r.nextFloat()
            val tx = rx + len * (if (brow) 0.05f else 0.22f - a * 0.16f); val ty = ry + len * up; val tz = rz + s * len * (if (brow) 0.35f else 0.95f)
            val o = wv.size / 8; for (k in 0..7) for (e in intArrayOf(-1, 1)) { wv.addAll(listOf(rx, ry, rz, k / 7f, tx, ty, tz, e.toFloat())) }
            for (k in 0 until 7) { val q0 = o + k * 2; wx.addAll(listOf(q0, q0 + 1, q0 + 2, q0 + 1, q0 + 3, q0 + 2)) }
        }
        hairCount = wx.size; hairVao = mesh(PawMesh(floats(wv), shorts(wx), wx.size, 32)); for (i in 0..1) { GL.glEnableVertexAttribArray(i); GL.glVertexAttribPointer(i, 4, GL.GL_FLOAT, false, 32, i * 16) }
        GL.glBindVertexArray(0)
        wool = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + 1); GL.glBindTexture(GL.GL_TEXTURE_3D, wool)
        GL.glTexImage3D(GL.GL_TEXTURE_3D, 0, GL.GL_RGBA8, 64, 64, 64, 0, GL.GL_RGBA, GL.GL_UNSIGNED_BYTE, pawRewound(parts.hair)); GL.glGenerateMipmap(GL.GL_TEXTURE_3D)
        GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        for (d in intArrayOf(GL.GL_TEXTURE_WRAP_S, GL.GL_TEXTURE_WRAP_T, GL.GL_TEXTURE_WRAP_R)) GL.glTexParameteri(GL.GL_TEXTURE_3D, d, GL.GL_REPEAT)
        // one shadow map for the cats every frame, one for the leaves, painted once
        shadeMap = shadow(); shadeFbo = depthOnly(shadeMap)
        bedShade = shadow(); bedShadeFbo = depthOnly(bedShade)
    }
    private fun shadow(): Int {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_DEPTH_COMPONENT24, map, map); params(GL.GL_LINEAR)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_MODE, GL.GL_COMPARE_REF_TO_TEXTURE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_FUNC, GL.GL_LEQUAL)
        return t
    }
    private fun floats(v: List<Float>): ByteBuffer { val b = pawBytes(v.size * 4); v.forEach { b.putFloat(it) }; return pawRewound(b) }
    private fun shorts(v: List<Int>): ByteBuffer { val b = pawBytes(v.size * 2); v.forEach { b.putShort(it.toShort()) }; return pawRewound(b) }
    private fun params(f: Int) { GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, f); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, f); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE) }
    private fun depthOnly(t: Int): Int { val f = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, f); GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, t, 0); GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0); GL.glReadBuffer(GL.GL_NONE); return f }


    /** Lays the one carpet which both pictures share, and paints its shadows. */
    fun lay() {
        val x = world.halfX + 0.1f; val z0 = world.zTop - 0.1f; val z1 = world.zLow + 0.15f
        bedCount = min(q.leaves, (2f * x * (z1 - z0) * 2000f).toInt())
        val bed = buildCarpet(bedCount, -x, x, z0, z1); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, bedVbo); GL.glBufferData(GL.GL_ARRAY_BUFFER, bed.capacity(), bed, GL.GL_STATIC_DRAW)
        aimSun(world.halfX + 0.12f, world.zTop - 0.12f, world.zLow + 0.12f)
        openShade(bedShadeFbo); light(leafS, camera); many(bedVao, leaf.count, bedCount)
    }

    private fun texture(format: Int, w: Int, h: Int, filter: Int): Int { val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + 7); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, format, w, h); params(filter); return t }

    /** Bakes the gold ground for a picture of this size. One small part per call, so that no phone has to do it all at once; true when it is complete. [tall] extends it downwards. */
    fun ready(g: PawGround, w: Int, h: Int, tall: Float): Boolean {
        val high = (h * tall).roundToInt()
        if (g.w == w && g.h == high) {
            if (g.tone[0] == 0) return true
            piece(g, 0, 0, g.step++); return g.tone[0] == 0
        }
        if (g.fbo != 0) {
            GL.glDeleteTextures(3, g.lit, 0); GL.glDeleteTextures(3, g.dim, 0); GL.glDeleteTextures(1, intArrayOf(g.far), 0)
            GL.glDeleteFramebuffers(1, intArrayOf(g.fbo), 0)
            g.lit.fill(0); g.dim.fill(0); g.tone.fill(-1)
        }
        g.w = w; g.h = high; g.tall = tall
        g.camera.set(if (tall > 1f) FullPose[0] else CoverPose[0], if (tall > 1f) FullPose[1] else CoverPose[1], if (tall > 1f) FullPose[2] else CoverPose[2], 1f, w / high.toFloat(), 0.5f, 0.5f * h / high)
        g.far = texture(GL.GL_DEPTH_COMPONENT24, w, high, GL.GL_NEAREST)
        g.fbo = gen(GL::glGenFramebuffers)
        g.step = 0; g.tone[0] = -1
        // both share one easel: a picture which is only half done starts again
        for (o in arrayOf(coverGround, fullGround)) if (o !== g && o.tone[0] != 0) o.step = 0
        return false
    }

    fun pieces() = 2 * ((bedCount + PIECE - 1) / PIECE)
    fun bake(g: PawGround, slot: Int, tone: Int) { g.tone[slot] = -1; for (i in 0 until pieces()) { piece(g, slot, tone, i); GL.glFinish() } }

    /** One part of a bake: first the sunny picture, then the shaded one, a few thousand leaves at a time. */
    fun piece(g: PawGround, slot: Int, tone: Int, step: Int) {
        val per = pieces() / 2; val pass = step / per; val part = step % per
        if (g.lit[slot] == 0) { g.lit[slot] = texture(GL.GL_RGBA8, g.w, g.h, GL.GL_LINEAR); g.dim[slot] = texture(GL.GL_RGBA8, g.w, g.h, GL.GL_LINEAR) }
        PawTones[tone].copyInto(tones, 0); PawTones[tone].copyInto(tones, 12); wave = 99f
        GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, bedShade)
        GL.glViewport(0, 0, g.w, g.h); GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE)
        // how far away every leaf is: only once, for all colours
        if (slot == 0 && pass == 0) {
            GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, g.fbo); GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_COLOR_ATTACHMENT0, GL.GL_TEXTURE_2D, 0, 0)
            GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, g.far, 0); GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0)
            paint(g, 0f, part, false)
            GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, 0, 0); GL.glDrawBuffers(1, intArrayOf(GL.GL_COLOR_ATTACHMENT0), 0)
        }
        easel(g.w, g.h)
        paint(g, pass + 1f, part, true)
        if (part == per - 1) {
            GL.glBindFramebuffer(GL.GL_READ_FRAMEBUFFER, bakeFbo); GL.glBindFramebuffer(GL.GL_DRAW_FRAMEBUFFER, g.fbo)
            GL.glFramebufferTexture2D(GL.GL_DRAW_FRAMEBUFFER, GL.GL_COLOR_ATTACHMENT0, GL.GL_TEXTURE_2D, if (pass == 0) g.lit[slot] else g.dim[slot], 0)
            GL.glBlitFramebuffer(0, 0, g.w, g.h, 0, 0, g.w, g.h, GL.GL_COLOR_BUFFER_BIT, GL.GL_NEAREST)
        }
        if (step == pieces() - 1) { g.tone[slot] = tone; putAway() }
    }
    private fun paint(g: PawGround, bake: Float, part: Int, colour: Boolean) {
        if (part == 0) { GL.glClearColor(0f, 0f, 0f, 1f); GL.glClear(if (colour) GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT else GL.GL_DEPTH_BUFFER_BIT); light(soilP, g.camera); GL.glUniform1f(soilP["uBake"], bake); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4) }
        light(leafP, g.camera); GL.glUniform1f(leafP["uBake"], bake)
        bedFrom(part * PIECE); many(bedVao, leaf.count, min(PIECE, bedCount - part * PIECE)); bedFrom(0)
    }
    /** The big picture with several samples per pixel which a bake is painted on. It goes away when the bake is done. */
    private fun easel(w: Int, h: Int) {
        if (bakeFbo != 0 && bakeW == w && bakeH == h) { GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, bakeFbo); return }
        putAway(); bakeW = w; bakeH = h; bakeFbo = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, bakeFbo)
        for ((i, f) in intArrayOf(GL.GL_RGBA8, GL.GL_DEPTH_COMPONENT24).withIndex()) {
            bakeBuffers[i] = gen(GL::glGenRenderbuffers); GL.glBindRenderbuffer(GL.GL_RENDERBUFFER, bakeBuffers[i]); GL.glRenderbufferStorageMultisample(GL.GL_RENDERBUFFER, bakeSamples, f, w, h)
            GL.glFramebufferRenderbuffer(GL.GL_FRAMEBUFFER, if (i == 0) GL.GL_COLOR_ATTACHMENT0 else GL.GL_DEPTH_ATTACHMENT, GL.GL_RENDERBUFFER, bakeBuffers[i])
        }
    }
    fun putAway() { if (bakeFbo == 0) return; GL.glDeleteRenderbuffers(2, bakeBuffers, 0); GL.glDeleteFramebuffers(1, intArrayOf(bakeFbo), 0); bakeFbo = 0 }
    private fun bedFrom(first: Int) {
        GL.glBindVertexArray(bedVao); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, bedVbo)
        for ((i, o) in listOf(4 to 0, 4 to 16, 2 to 32).withIndex()) GL.glVertexAttribPointer(i + 1, o.first, GL.GL_FLOAT, false, LEAF_FLOATS * 4, first * LEAF_FLOATS * 4 + o.second)
    }

    /** How far the new colour has spread from the middle of the view, in metres of ground. */
    fun waveRadius(world: PawWorld): Float {
        camera.ground(0f, 0f, 0.02f, spot); waveX = spot[0]; waveZ = spot[1]
        if (world.from == world.to) return 99f
        var reach = 0f
        for (x in intArrayOf(-1, 1)) for (y in intArrayOf(-1, 1)) { camera.ground(x.toFloat(), y.toFloat(), 0.02f, spot); reach = max(reach, hypot(spot[0] - waveX, spot[1] - waveZ)) }
        // starts below zero, so that the ragged edge shows nothing at the first frame
        return pawEase(0f, 1f, world.progress) * (reach + 0.9f) - 0.45f
    }

    private fun aimSun(half: Float, zTop: Float, zLow: Float) {
        val l = sqrt(0.50f * 0.50f + 0.84f * 0.84f + 0.38f * 0.38f); sun[0] = 0.50f / l; sun[1] = 0.84f / l; sun[2] = -0.38f / l
        val rl = hypot(sun[2], sun[0]); val r = floatArrayOf(sun[2] / rl, 0f, -sun[0] / rl)
        val u = floatArrayOf(sun[1] * r[2] - sun[2] * r[1], sun[2] * r[0] - sun[0] * r[2], sun[0] * r[1] - sun[1] * r[0])
        val lo = floatArrayOf(9f, 9f, 9f); val hi = floatArrayOf(-9f, -9f, -9f)
        for (i in 0..7) { val x = if (i and 1 == 0) -half else half; val y = if (i and 2 == 0) 0f else 0.45f; val z = if (i and 4 == 0) zTop else zLow
            for ((k, a) in listOf(r, u, sun).withIndex()) { val d = a[0] * x + a[1] * y + a[2] * z; lo[k] = min(lo[k], d); hi[k] = max(hi[k], d) } }
        for ((k, a) in listOf(r, u, sun).withIndex()) { val s = (if (k == 2) -2f else 2f) / (hi[k] - lo[k]); for (c in 0..2) sunVP[c * 4 + k] = a[c] * s; sunVP[12 + k] = -(hi[k] + lo[k]) / 2f * s }
        sunVP[15] = 1f
    }
    private fun light(p: PawProgram, eye: PawCamera) {
        GL.glUseProgram(p.id); GL.glUniformMatrix4fv(p["uSunVP"], 1, false, sunVP, 0); GL.glUniform3fv(p["uSun"], 1, sun, 0); GL.glUniform3fv(p["uEye"], 1, eye.eye, 0); GL.glUniformMatrix4fv(p["uVP"], 1, false, eye.vp, 0)
        GL.glUniform1i(p["uShade"], 0); GL.glUniform1f(p["uTexel"], 1f / map); GL.glUniform1f(p["uWave"], wave); GL.glUniform2f(p["uWaveCenter"], waveX, waveZ); GL.glUniform3fv(p["uTone"], 8, tones, 0)
    }
    private fun many(vao: Int, count: Int, n: Int) { GL.glBindVertexArray(vao); GL.glDrawElementsInstanced(GL.GL_TRIANGLES, count, GL.GL_UNSIGNED_SHORT, 0, n) }
    private fun openShade(fbo: Int) { GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, fbo); GL.glViewport(0, 0, map, map); GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE); GL.glClear(GL.GL_DEPTH_BUFFER_BIT) }

    fun frame(g: PawGround, w: Int, h: Int, from: Int, to: Int, radius: Float, shells: Int) {
        val cats = world.cats
        wave = radius; PawTones[from].copyInto(tones, 0); PawTones[to].copyInto(tones, 12)
        val order = cats.all.sortedBy { it.z }
        // shadows: only the cats move, the carpet was baked once
        GL.glActiveTexture(GL.GL_TEXTURE0); openShade(shadeFbo); light(catS, camera); GL.glBindVertexArray(catVao)
        for (c in order) { fit(catS, c); GL.glDrawElements(GL.GL_TRIANGLES, parts.cat.count, GL.GL_UNSIGNED_SHORT, 0) }
        // the floor
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h); GL.glColorMask(true, true, true, true); GL.glClearColor(0f, 0f, 0f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT); GL.glBindTexture(GL.GL_TEXTURE_2D, shadeMap)
        light(floorP, camera); GL.glUniformMatrix4fv(floorP["uBack"], 1, false, camera.back, 0); GL.glUniform1f(floorP["uSwap"], if (from != to) 1f else 0f)
        GL.glUniformMatrix4fv(floorP["uBakeVP"], 1, false, g.camera.vp, 0); GL.glUniformMatrix4fv(floorP["uBakeBack"], 1, false, g.camera.back, 0)
        val old = g.slot(from).coerceAtLeast(0); val new = g.slot(to).coerceAtLeast(0)
        for ((i, t) in intArrayOf(g.lit[old], g.dim[old], g.lit[new], g.dim[new], g.far).withIndex()) { GL.glActiveTexture(GL.GL_TEXTURE0 + 2 + i); GL.glBindTexture(GL.GL_TEXTURE_2D, t); GL.glUniform1i(floorP[arrayOf("uLit0", "uDim0", "uLit1", "uDim1", "uFar")[i]], 2 + i) }
        GL.glActiveTexture(GL.GL_TEXTURE0); GL.glDepthFunc(GL.GL_ALWAYS); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glDepthFunc(GL.GL_LEQUAL)
        // the loose leaves on top, lit live so that the cats shade them
        if (looseVersion != world.loose.version) {
            looseVersion = world.loose.version; looseBuffer.asFloatBuffer().put(world.loose.data)
            GL.glBindBuffer(GL.GL_ARRAY_BUFFER, looseVbo); GL.glBufferSubData(GL.GL_ARRAY_BUFFER, 0, looseBuffer.capacity(), pawRewound(looseBuffer))
        }
        light(leafP, camera); GL.glUniform1f(leafP["uBake"], 0f); many(looseVao, small.count, world.loose.count)
        // the soft dark under a cat
        GL.glEnable(GL.GL_BLEND); GL.glBlendFuncSeparate(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA); GL.glDisable(GL.GL_DEPTH_TEST); GL.glDepthMask(false); light(blobP, camera); GL.glBindVertexArray(quad)
        for (c in cats.all) for (e in 0..1) { val b = c.bones; val o = e * 12; val x = if (e == 0) -0.10f else 0.09f; val gx = b[o] * x + b[o + 1] * 0.16f + b[o + 3]; val gy = b[o + 4] * x + b[o + 5] * 0.16f + b[o + 7]; val gz = b[o + 8] * x + b[o + 9] * 0.16f + b[o + 11]
            GL.glUniform4f(blobP["uBlob"], gx, gz, 0.170f * c.size, 0.56f * (1f - pawEase(0.08f, 0.55f, gy))); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4) }
        GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthMask(true)
        for (c in order) {
            // each cat takes the new colour's glow as the wave passes it
            val m = if (from == to) 1f else pawEase(-0.12f, 0.12f, radius - hypot(c.x - waveX, c.z - waveZ))
            draw(c, shells, w, pawMix(PawTones[from][3], PawTones[to][3], m), pawMix(PawTones[from][4], PawTones[to][4], m), pawMix(PawTones[from][5], PawTones[to][5], m))
        }
        GL.glDisable(GL.GL_CULL_FACE); GL.glDisable(GL.GL_BLEND); GL.glDepthMask(true)
    }
    private var copyP: PawProgram? = null; private var copyTex = 0; private var copyFrom = 0f; private var copyPart = 1f
    /** Keeps a strip of the picture which was just drawn, [top] and [tall] in 0..1 of its height. False if this phone cannot. */
    fun copy(w: Int, h: Int, top: Float, tall: Float): Boolean {
        while (GL.glGetError() != GL.GL_NO_ERROR) { /* not ours */ }
        val low = ((1f - top - tall) * h).coerceIn(0f, h - 2f); val y = low.toInt(); val rows = min(h - y, kotlin.math.ceil(tall * h).toInt() + 1)
        if (copyTex == 0) copyTex = gen(GL::glGenTextures)
        GL.glActiveTexture(GL.GL_TEXTURE0 + 7); GL.glBindTexture(GL.GL_TEXTURE_2D, copyTex)
        GL.glCopyTexImage2D(GL.GL_TEXTURE_2D, 0, GL.GL_RGB, 0, y, w, rows, 0)
        for (d in intArrayOf(GL.GL_TEXTURE_MIN_FILTER, GL.GL_TEXTURE_MAG_FILTER)) GL.glTexParameteri(GL.GL_TEXTURE_2D, d, GL.GL_LINEAR)
        for (d in intArrayOf(GL.GL_TEXTURE_WRAP_S, GL.GL_TEXTURE_WRAP_T)) GL.glTexParameteri(GL.GL_TEXTURE_2D, d, GL.GL_CLAMP_TO_EDGE)
        copyFrom = (low - y) / rows; copyPart = tall * h / rows
        return GL.glGetError() == GL.GL_NO_ERROR
    }
    /** Lays that strip over the whole of the current picture. */
    fun paste(w: Int, h: Int, alpha: Float) {
        val p = copyP ?: PawProgram(ScreenV, CopyF).also { copyP = it }
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h); GL.glDisable(GL.GL_DEPTH_TEST); GL.glDisable(GL.GL_CULL_FACE)
        if (alpha < 1f) { GL.glEnable(GL.GL_BLEND); GL.glBlendFuncSeparate(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA, GL.GL_ONE, GL.GL_ONE_MINUS_SRC_ALPHA) } else GL.glDisable(GL.GL_BLEND)
        GL.glUseProgram(p.id); GL.glActiveTexture(GL.GL_TEXTURE0 + 7); GL.glBindTexture(GL.GL_TEXTURE_2D, copyTex)
        GL.glUniform1i(p["uPicture"], 7); GL.glUniform3f(p["uPart"], copyFrom, copyPart, alpha)
        GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4); GL.glBindVertexArray(0); GL.glDisable(GL.GL_BLEND); GL.glEnable(GL.GL_DEPTH_TEST)
    }
    private fun fit(p: PawProgram, c: PawCat) { GL.glUniform4fv(p["uBones"], BONES * 3, c.bones, 0); GL.glUniform1f(p["uFur"], PawFur[c.coat] * (if (c.kitten) 1.45f else 1f) * (1f + 1.5f * c.puff)); GL.glUniform1f(p["uSize"], c.size); GL.glUniform1f(p["uMouth"], c.mouth) }
    private fun draw(c: PawCat, layers: Int, w: Int, red: Float, green: Float, blue: Float) {
        GL.glEnable(GL.GL_CULL_FACE); light(catP, camera); fit(catP, c); GL.glUniform1i(catP["uHair"], 1); GL.glUniform1i(catP["uCoat"], c.coat); GL.glUniform1f(catP["uSeed"], c.id * 0.37f); GL.glUniform1f(catP["uOpen"], c.eyes); GL.glUniform3f(catP["uGold"], red * 0.9f, green * 0.9f, blue * 0.9f)
        GL.glBindVertexArray(catVao); val shells = if (PawFur[c.coat] > 0.012f) layers else max(3, layers * 2 / 3)      // short fur needs fewer layers
        GL.glDisable(GL.GL_BLEND)
        for (s in 0..shells) { if (s == 1) GL.glEnable(GL.GL_BLEND); GL.glUniform1f(catP["uShell"], s / shells.toFloat()); GL.glDrawElements(GL.GL_TRIANGLES, parts.cat.count, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glDisable(GL.GL_CULL_FACE)
        val b = B_HEAD * 12
        run {
            GL.glEnable(GL.GL_BLEND); GL.glDepthMask(false); light(eyeP, camera); GL.glUniform4fv(eyeP["uBones"], 3, c.bones, b); GL.glUniform3f(eyeP["uBall"], parts.balls[0], parts.balls[1], parts.balls[2]); GL.glUniform1f(eyeP["uOpen"], c.eyes); GL.glUniform1f(eyeP["uPupil"], if (c.kitten) 0.82f else if (c.mood == PawMood.STALK || c.mood == PawMood.CHASE) 0.90f else 0.60f); GL.glUniform1f(eyeP["uBig"], if (c.kitten) 1.44f else 1.30f)
            GL.glUniform3fv(eyeP["uLidUp"], 1, PawLids, c.coat * 6); GL.glUniform3fv(eyeP["uLidLow"], 1, PawLids, c.coat * 6 + 3); GL.glUniform3f(eyeP["uIris"], PawIris[c.coat * 3], PawIris[c.coat * 3 + 1], PawIris[c.coat * 3 + 2]); GL.glUniform3f(eyeP["uGold"], red, green, blue); GL.glBindVertexArray(eyeVao)
            for (s in intArrayOf(-1, 1)) { GL.glUniform1f(eyeP["uSide"], s.toFloat()); GL.glUniform2f(eyeP["uGaze"], pawCl(-0.04f + (c.lookTo - c.look) * 0.3f * s, -0.22f, 0.22f), pawCl((c.nodTo - c.nod) * 0.3f + 0.04f, -0.15f, 0.15f)); GL.glDrawElements(GL.GL_TRIANGLES, eyeCount, GL.GL_UNSIGNED_SHORT, 0) }
        }
        GL.glEnable(GL.GL_BLEND); GL.glDepthMask(false); light(hairP, camera); GL.glUniform4fv(hairP["uBones"], 3, c.bones, b); GL.glUniform1f(hairP["uPixel"], 0.95f / w); val v = if (c.coat == 0) 0.55f else 0.97f; GL.glUniform3f(hairP["uTint"], v, v, v * 0.97f)
        GL.glBindVertexArray(hairVao); GL.glDrawElements(GL.GL_TRIANGLES, hairCount, GL.GL_UNSIGNED_SHORT, 0); GL.glDepthMask(true)
    }
}
