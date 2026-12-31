package com.rajatxo.koma.ui.scene

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.math.max

/** A part of the scene video, in milliseconds. It must start on a key frame. The last clip in line loops. */
class SceneClip(val startMs: Long, val endMs: Long, val speed: Float = 1f)

/** Leaf colour as dark, middle and bright. Null keeps the golden leaves of the video. */
class LeafTone(val dark: Int, val mid: Int, val bright: Int)

/**
 * Plays one scene video on its own thread, tints the leaves, and draws into one or two TextureViews:
 * the cover, and the full screen above it. Both show the same picture in the same place.
 * Clips loop without restarting the decoder: the next round is fed in as if the video simply went on.
 */
class SceneStage(context: Context, private val hasMask: Boolean = true) {
    private val app = context.applicationContext
    private val jobs = LinkedBlockingQueue<() -> Unit>()
    private val signals = HandlerThread("scene-signal").apply { start() }
    private val arrived = Semaphore(0)

    /** True when this phone cannot play the video. The still picture has to do then. */
    @Volatile var failed = false
        private set

    /** What the player is doing, for a test on a phone. */
    @Volatile var status = "not started"
        private set
    /** Pictures that really arrived in the full screen view. */
    val seenFull get() = shownPanes.firstOrNull { it.full }?.seen ?: 0
    private var frames = 0
    private var trouble = "none"
    private var waiting = 0L
    private fun note() { status = "views " + panes.joinToString("+") { (if (it.full) "full" else "cover") + (if (it.told) " ok" else " empty") + " seen ${it.seen}" } + ", pictures $frames, decoder ${codec?.name ?: "off"}, wanted $wanted, trouble $trouble" }

    // Everything below belongs to the render thread.
    private var resId = 0
    private var clip = SceneClip(0, Long.MAX_VALUE)
    private val line = ArrayDeque<SceneClip>()
    private var after: (() -> Unit)? = null
    private val wishes = HashSet<String>()
    private val wanted get() = wishes.isNotEmpty()

    private class Pane(val texture: SurfaceTexture, val window: EGLSurface, val full: Boolean, var width: Int, var height: Int, val screen: () -> Int, val alpha: () -> Float, val shown: () -> Unit) { var told = false; var drawn = -1f; @Volatile var seen = 0 }
    private val panes = ArrayList<Pane>()
    @Volatile private var shownPanes: List<Pane> = emptyList()
    private var both = false
    private var held = false

    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var pbuffer: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var video: SurfaceTexture? = null
    private var videoSurface: Surface? = null
    private val matrix = FloatArray(16)
    private var haveFrame = false
    private val old = IntArray(2)
    private val oldFrame = IntArray(2)
    private var newest = 0

    private var extractor: MediaExtractor? = null
    private var codec: MediaCodec? = null
    private val info = MediaCodec.BufferInfo()
    private var ready = -1
    private var firstSample = 0L
    private var frameUs = 33_333L
    private var base = 0L
    private var source = 0L
    private var speed = 1f
    private var hevc = false
    private var warm = false
    private var lastQueued = -1L
    private class Seam(val at: Long, val tell: (() -> Unit)?, val melts: Boolean)
    private val seams = ArrayDeque<Seam>()
    // Where the film is now, and how fast it runs. It runs faster only to get to the end of a clip.
    private var place = 0.0
    private var rate = 1f
    private var settled = false
    private var tick = 0L
    private var hurry = 1f
    private var hurryTo = Long.MAX_VALUE
    private var shownPts = 0L
    private var skipped = 0
    private fun endPts() = base + ((firstSample + clip.endMs * 1000 - source) / speed).toLong()

    private val melt = Glide(1f)
    private val wave = Glide(1f)
    private var from: LeafTone? = null
    private var to: LeafTone? = null
    private var nextTone: LeafTone? = null
    private var toneWaiting = false

    init {
        Thread({ loop() }, "scene-stage").start()
    }

    // Calls from the app, any thread.

    fun open(rawRes: Int, first: SceneClip) = post { closeCodec(); resId = rawRes; clip = first; line.clear() }

    /**
     * Goes to the first of [clips], then plays the others in turn. [onLast] is called when the last one is on screen.
     * When the film simply goes on there, the rest of the short clip on screen runs by quickly, without a visible change. Otherwise it melts at once.
     */
    fun play(vararg clips: SceneClip, onLast: (() -> Unit)? = null) = post {
        val left = if (codec != null && warm && line.isEmpty() && seams.isEmpty() && clip.endMs == clips[0].startMs && clip.endMs - clip.startMs <= 12_000) endPts() - shownPts else -1L
        line.clear(); after = onLast
        if (left >= 0) { line.addAll(clips); hurry = (left / 1_200_000f).coerceIn(1.5f, 9f); hurryTo = Long.MAX_VALUE; return@post }
        line.addAll(clips.drop(1)); clip = clips[0]; hurry = 1f
        seams.clear()
        // What the decoder has prepared of the old clip is thrown away, otherwise it would be shown first.
        val c = codec
        if (c != null && warm) { ready = -1; c.flush(); settled = false; waiting = System.nanoTime() }
        if (extractor != null) jump()
    }

    fun tint(tone: LeafTone?, ms: Int = 1500) = post {
        if (wave.moving()) { nextTone = tone; toneWaiting = true } else startTint(tone, ms)
    }

    /** The video runs while anybody wants it. Without a wish the decoder goes back to the phone, the last picture stays. */
    fun want(who: String, on: Boolean) = post { if (on) wishes.add(who) else wishes.remove(who) }

    /** Stands still, but stays ready to go on at once. */
    fun hold(on: Boolean) = post { if (held && !on) { settled = false; waiting = System.nanoTime() }; held = on }

    /** Also moves the cover while the full screen is open. */
    fun mirror(on: Boolean) = post { both = on }

    /** [screen]: height of the whole screen in pixels, so that the cover shows exactly the top of the full picture. */
    fun listener(full: Boolean, screen: () -> Int, alpha: () -> Float, onShown: () -> Unit) = object : TextureView.SurfaceTextureListener {
        private var seen = 0
        private val pane get() = shownPanes.firstOrNull { it.full == full }
        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) = post { attach(st, w, h, full, screen, alpha, onShown) }
        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = post { panes.find { it.texture === st }?.let { it.width = w; it.height = h }; if (haveFrame) draw() }
        override fun onSurfaceTextureUpdated(st: SurfaceTexture) { seen++; pane?.seen = seen }
        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
            post { detach(st); st.release() }
            return false
        }
    }

    private fun post(job: () -> Unit) { jobs.put(job) }

    // Render thread.

    private fun loop() {
        while (true) {
            try {
                if (!wanted || failed || resId == 0 || panes.isEmpty()) {
                    // A short break is only a change from one view to the other.
                    val job = if (codec == null) jobs.take() else jobs.poll(500, TimeUnit.MILLISECONDS)
                    if (job != null) job() else closeCodec()
                    continue
                }
                if (held && codec != null) { jobs.take().invoke(); continue }
                while (true) (jobs.poll() ?: break).invoke()
                if (wanted && panes.isNotEmpty()) step()
            } catch (e: Exception) {
                android.util.Log.w("SceneStage", "The scene cannot be played", e)
                trouble = "${e.javaClass.simpleName} ${e.message}"
                runCatching { closeCodec() }
                if (++failures >= 3) { failed = true; after?.invoke(); after = null } else Thread.sleep(150)
            }
        }
    }
    private var failures = 0

    private fun step() {
        if (codec == null) openCodec()
        val c = codec ?: return
        feed(c)
        note()
        check(System.nanoTime() - waiting < 3_000_000_000L) { "no picture from ${c.name}" }
        val moving = melt.moving() || wave.moving() || panes.any { it.drawn >= 0f && it.drawn != it.alpha() && (it.full || both || panes.size == 1) }
        if (ready < 0) {
            val i = c.dequeueOutputBuffer(info, if (moving) 0 else 8_000)
            if (i >= 0) ready = i
        }
        var fresh = false
        if (ready >= 0) {
            val now = System.nanoTime(); val pts = info.presentationTimeUs
            if (pts >= hurryTo) { hurry = 1f; hurryTo = Long.MAX_VALUE }
            if (!settled) { settled = true; place = pts.toDouble(); rate = 1f; tick = now }
            val dt = (now - tick) / 1e9; tick = now
            rate += (hurry - rate) * (1f - kotlin.math.exp(-dt / 0.14).toFloat())
            place += dt * 1e6 * rate
            val wait = ((pts - place) / rate * 1000).toLong()
            // In a hurry not every picture has to be shown.
            if (hurry > 1f && wait < -4_000_000 && skipped < 3 && seams.isEmpty()) { skipped++; c.releaseOutputBuffer(ready, false); ready = -1; return }
            if (wait <= 2_000_000) {
                if (wait < -100_000_000 || hurry > 1f && wait < -30_000_000) place = pts.toDouble()
                skipped = 0; shownPts = pts
                var tell: (() -> Unit)? = null
                while (seams.isNotEmpty() && info.presentationTimeUs >= seams.first().at) {
                    val s = seams.removeFirst(); tell = s.tell ?: tell
                    if (haveFrame) keepOld(if (s.melts) 700 else 160)       // the short one only hides the sharper key frame
                }
                c.releaseOutputBuffer(ready, true); ready = -1
                fresh = arrived.tryAcquire(20, TimeUnit.MILLISECONDS)
                tell?.invoke()
            } else if (!moving) Thread.sleep(minOf(wait / 1_000_000, 4L))
        }
        if (fresh || arrived.tryAcquire()) {
            arrived.drainPermits()
            val v = video ?: return
            v.updateTexImage(); v.getTransformMatrix(matrix)
            haveFrame = true; warm = true; failures = 0; frames++; waiting = System.nanoTime()
            draw()
        } else if (moving && haveFrame) draw()
        if (toneWaiting && !wave.moving()) { toneWaiting = false; startTint(nextTone, 1500) }
    }

    private fun startTint(tone: LeafTone?, ms: Int) {
        if (tone === to) return
        from = to; to = tone; wave.set(0f); wave.go(1f, ms)
    }

    // Video.

    private fun openCodec() {
        val ex = MediaExtractor()
        app.resources.openRawResourceFd(resId).use { ex.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
        val track = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)!!.startsWith("video/") }
        val format = ex.getTrackFormat(track)
        ex.selectTrack(track)
        firstSample = ex.sampleTime
        frameUs = runCatching { 1_000_000L / format.getInteger(MediaFormat.KEY_FRAME_RATE) }.getOrDefault(33_333L)
        extractor = ex; hevc = format.getString(MediaFormat.KEY_MIME) == "video/hevc"
        waiting = System.nanoTime()
        // The last try is done without the video chip.
        val soft = if (failures < 2) null else MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.firstOrNull { i ->
            !i.isEncoder && (i.name.startsWith("c2.android.") || i.name.startsWith("OMX.google.")) && i.supportedTypes.any { it.equals(format.getString(MediaFormat.KEY_MIME), true) }
        }
        val c = if (soft != null) MediaCodec.createByCodecName(soft.name) else MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        codec = c
        c.configure(format, videoSurface, null, 0)
        c.start()
        lastQueued = -1; warm = false; settled = false; hurry = 1f
        after = seams.firstNotNullOfOrNull { it.tell } ?: after; seams.clear()
        arrived.drainPermits()
        jump()
    }

    private fun closeCodec() {
        ready = -1
        codec?.let { runCatching { it.stop() }; it.release() }; codec = null
        extractor?.release(); extractor = null
    }

    /** Continues with the first frame of the clip. It is a key frame, so the decoder just keeps running. It melts, loops too, unless the film just goes on. */
    private fun jump(melts: Boolean = true) {
        val ex = extractor ?: return
        ex.seekTo(firstSample + clip.startMs * 1000 + frameUs / 2, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val start = if (lastQueued < 0) 0 else lastQueued + frameUs
        base = start; source = ex.sampleTime; speed = clip.speed
        val tell = if (line.isEmpty()) after.also { after = null } else null
        seams.addLast(Seam(start, tell, melts))
        if (hurry > 1f && !melts) hurryTo = start
    }

    private fun feed(c: MediaCodec) {
        val ex = extractor ?: return
        while (true) {
            val i = c.dequeueInputBuffer(0)
            if (i < 0) return
            val end = if (clip.endMs == Long.MAX_VALUE) Long.MAX_VALUE else firstSample + clip.endMs * 1000 - frameUs / 2
            if (ex.sampleTime < 0 || ex.sampleTime >= end) { val next = line.removeFirstOrNull(); val on = next != null && next.startMs == clip.endMs; if (next != null) clip = next; jump(!on) }
            val b = c.getInputBuffer(i)!!
            var size = ex.readSampleData(b, 0)
            // In a hurry the pictures no other picture needs are not even decoded.
            while (hurry > 2f && hurryTo == Long.MAX_VALUE && spare(b, size)) {
                val from = ex.sampleTime
                ex.advance()
                if (ex.sampleTime < 0 || ex.sampleTime >= end) { ex.seekTo(from, MediaExtractor.SEEK_TO_PREVIOUS_SYNC); while (ex.sampleTime != from && ex.sampleTime >= 0) ex.advance(); b.clear(); size = ex.readSampleData(b, 0); break }
                b.clear(); size = ex.readSampleData(b, 0)
            }
            val time = base + ((ex.sampleTime - source) / speed).toLong()
            c.queueInputBuffer(i, 0, max(size, 0), time, 0)
            lastQueued = max(lastQueued, time)
            ex.advance()
        }
    }

    /** True for an H.265 picture that nothing else is built on. */
    private fun spare(b: ByteBuffer, size: Int): Boolean {
        for (i in 0 until minOf(size - 4, 400)) if (b.get(i).toInt() == 0 && b.get(i + 1).toInt() == 0 && b.get(i + 2).toInt() == 1) {
            val type = (b.get(i + 3).toInt() shr 1) and 63
            if (type < 32) return hevc && type < 16 && type % 2 == 0
        }
        return false
    }

    // OpenGL.

    private fun attach(st: SurfaceTexture, w: Int, h: Int, full: Boolean, screen: () -> Int, alpha: () -> Float, shown: () -> Unit) {
        if (display == EGL14.EGL_NO_DISPLAY) openGl()
        val window = EGL14.eglCreateWindowSurface(display, config, st, intArrayOf(EGL14.EGL_NONE), 0)
        if (window == null || window == EGL14.EGL_NO_SURFACE) { trouble = "no window, EGL ${EGL14.eglGetError()}"; note(); return }
        // Never wait for a view that is not being drawn at the moment.
        if (EGL14.eglMakeCurrent(display, window, window, context)) EGL14.eglSwapInterval(display, 0)
        panes.add(Pane(st, window, full, w, h, screen, alpha, shown)); panes.sortBy { it.full }; shownPanes = panes.reversed()
        if (haveFrame) draw()
    }

    private fun detach(st: SurfaceTexture) {
        val p = panes.find { it.texture === st } ?: return
        panes.remove(p); shownPanes = panes.reversed()
        EGL14.eglMakeCurrent(display, pbuffer, pbuffer, context)
        EGL14.eglDestroySurface(display, p.window)
        if (haveFrame) draw()
    }

    private fun openGl() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        EGL14.eglInitialize(display, IntArray(1), 0, IntArray(1), 0)
        val found = arrayOfNulls<EGLConfig>(1)
        val want = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE,
        )
        EGL14.eglChooseConfig(display, want, 0, found, 0, 1, IntArray(1), 0)
        config = found[0]
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        pbuffer = EGL14.eglCreatePbufferSurface(display, config, intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE), 0)
        EGL14.eglMakeCurrent(display, pbuffer, pbuffer, context)

        program = GLES20.glCreateProgram()
        for ((type, source) in listOf(GLES20.GL_VERTEX_SHADER to VERTEX, GLES20.GL_FRAGMENT_SHADER to FRAGMENT)) {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, source); GLES20.glCompileShader(s)
            val ok = IntArray(1); GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { GLES20.glGetShaderInfoLog(s) }
            GLES20.glAttachShader(program, s)
        }
        GLES20.glBindAttribLocation(program, 0, "aPos")
        GLES20.glLinkProgram(program)
        GLES20.glUseProgram(program)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uVideo"), 0); GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uOld"), 1)
        val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer()
        quad.put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)).position(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glEnableVertexAttribArray(0)
        corners = quad

        val id = IntArray(1); GLES20.glGenTextures(1, id, 0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, id[0])
        for ((k, v) in listOf(
            GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR,
            GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE,
        )) GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, k, v)
        video = SurfaceTexture(id[0]).also {
            it.setOnFrameAvailableListener({ arrived.release() }, Handler(signals.looper))
            videoSurface = Surface(it)
        }
    }

    private var corners: java.nio.FloatBuffer? = null
    private val fullW = if (hasMask) FULL_W else PICTURE_W

    /** Keeps the picture that is on screen now, so that the next clip can melt into it. */
    private fun keepOld(ms: Int) {
        val into = 1 - newest
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        if (old[into] == 0) {
            GLES20.glGenTextures(1, old, into); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, old[into])
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, fullW.toInt(), PICTURE_H.toInt(), 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
            for ((k, v) in listOf(
                GLES20.GL_TEXTURE_MIN_FILTER to GLES20.GL_LINEAR, GLES20.GL_TEXTURE_MAG_FILTER to GLES20.GL_LINEAR,
                GLES20.GL_TEXTURE_WRAP_S to GLES20.GL_CLAMP_TO_EDGE, GLES20.GL_TEXTURE_WRAP_T to GLES20.GL_CLAMP_TO_EDGE,
            )) GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, k, v)
            GLES20.glGenFramebuffers(1, oldFrame, into)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (melt.moving()) old[newest] else 0)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, oldFrame[into])
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, old[into], 0)
        GLES20.glViewport(0, 0, fullW.toInt(), PICTURE_H.toInt())
        GLES20.glUniform4f(at("uPart"), 0f, 0f, 1f, 1f)
        GLES20.glUniform1f(at("uAlpha"), 1f)
        GLES20.glUniform1f(at("uUsed"), 1f); GLES20.glUniform1f(at("uTinted"), 0f)
        GLES20.glUniform1f(at("uMelt"), if (melt.moving()) melt.now() else 1f)
        GLES20.glUniformMatrix4fv(at("uTex"), 1, false, matrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, old[into])
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        newest = into
        melt.set(0f); melt.go(1f, ms)
    }

    private fun at(name: String) = GLES20.glGetUniformLocation(program, name)

    private fun tone(name: String, on: String, t: LeafTone?) {
        GLES20.glUniform1f(at(on), if (t == null) 0f else 1f)
        val c = intArrayOf(t?.dark ?: 0, t?.mid ?: 0, t?.bright ?: 0)
        GLES20.glUniform3fv(at(name), 3, FloatArray(9) { ((c[it / 3] shr (16 - 8 * (it % 3))) and 255) / 255f }, 0)
    }

    private fun draw() {
        val top = panes.lastOrNull() ?: return
        for (p in panes) if (p === top || both) draw(p)
    }

    private fun draw(p: Pane) {
        if (p.width == 0 || p.height == 0) return
        if (!EGL14.eglMakeCurrent(display, p.window, p.window, context)) { trouble = "view lost, EGL ${EGL14.eglGetError()}"; return }
        GLES20.glViewport(0, 0, p.width, p.height)
        // The picture covers the whole screen, held at its top. The cover shows the upper part of that.
        val picture = PICTURE_W / PICTURE_H
        val whole = if (p.full) p.height else maxOf(p.screen(), p.height)
        val view = p.width.toFloat() / whole
        val x = minOf(1f, view / picture)
        GLES20.glUniform4f(at("uPart"), (1f - x) / 2f, 0f, x, minOf(1f, picture / view) * p.height / whole)
        GLES20.glUniform1f(at("uAspect"), picture)
        p.drawn = p.alpha(); GLES20.glUniform1f(at("uAlpha"), p.drawn)
        GLES20.glUniform1f(at("uUsed"), PICTURE_W / fullW)
        GLES20.glUniform1f(at("uMelt"), melt.now())
        GLES20.glUniformMatrix4fv(at("uTex"), 1, false, matrix, 0)
        tone("uFrom", "uFromOn", from); tone("uTo", "uToOn", to)
        GLES20.glUniform1f(at("uTinted"), if (hasMask && (from != null && wave.now() < 1f || to != null)) 1f else 0f)
        GLES20.glUniform1f(at("uWave"), -0.25f + 1.65f * wave.now())
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        if (!EGL14.eglSwapBuffers(display, p.window)) { trouble = "swap, EGL ${EGL14.eglGetError()}"; return }
        if (!p.told) { p.told = true; p.shown() }
    }

    private class Glide(private var value: Float) {
        private var start = 0f
        private var begin = 0L
        private var length = 0L
        fun moving() = System.nanoTime() - begin < length
        fun set(v: Float) { value = v; length = 0 }
        fun go(target: Float, ms: Int) { start = now(); value = target; begin = System.nanoTime(); length = ms * 1_000_000L }
        fun now(): Float {
            if (length == 0L) return value
            val t = ((System.nanoTime() - begin).toDouble() / length).coerceIn(0.0, 1.0).toFloat()
            return start + (value - start) * (t * t * t * (t * (t * 6 - 15) + 10))
        }
    }

    private companion object {
        const val FULL_W = 1080f
        const val PICTURE_W = 864f
        const val PICTURE_H = 1920f

        const val VERTEX = """
attribute vec2 aPos;
uniform vec4 uPart;
varying vec2 vP;
void main() {
    vP = uPart.xy + vec2(0.5 + aPos.x * 0.5, 0.5 - aPos.y * 0.5) * uPart.zw;
    gl_Position = vec4(aPos, 0.0, 1.0);
}"""

        // vP is the place in the picture, 0,0 is the top left corner.
        const val FRAGMENT = """
#extension GL_OES_EGL_image_external : require
precision highp float;
varying vec2 vP;
uniform samplerExternalOES uVideo;
uniform mat4 uTex;
uniform vec3 uFrom[3];
uniform vec3 uTo[3];
uniform float uFromOn, uToOn, uTinted, uWave, uAspect, uUsed, uMelt, uAlpha;
uniform sampler2D uOld;

vec3 at(vec2 p) {
    vec3 c = texture2D(uVideo, (uTex * vec4(p.x, 1.0 - p.y, 0.0, 1.0)).xy).rgb;
    return uMelt < 1.0 ? mix(texture2D(uOld, vec2(p.x, 1.0 - p.y)).rgb, c, uMelt) : c;
}

vec3 tone(vec3 c, float y, vec3 a, vec3 b, vec3 d, float on) {
    vec3 t = y < 0.5 ? mix(a, b, y * 2.0) : mix(b, d, y * 2.0 - 1.0);
    return mix(c, t, on);
}

void main() {
    vec3 c = at(vec2(vP.x * uUsed, vP.y));
    if (uTinted > 0.5) {
        float leaf = smoothstep(0.15, 0.85, at(vec2((896.0 + vP.x * 176.0) / 1080.0, (64.0 + vP.y * 392.0) / 1920.0)).r);
        float y = dot(c, vec3(0.299, 0.587, 0.114));
        vec2 q = vec2((vP.x - 0.5) * uAspect, vP.y - 0.5) * 2.0;
        float rough = sin(q.x * 19.0 + sin(q.y * 13.0) * 2.0) * sin(q.y * 23.0 + sin(q.x * 17.0) * 2.0);
        float k = 1.0 - smoothstep(uWave - 0.12, uWave + 0.12, length(q) + rough * 0.05);
        vec3 t = mix(tone(c, y, uFrom[0], uFrom[1], uFrom[2], uFromOn), tone(c, y, uTo[0], uTo[1], uTo[2], uToOn), k);
        c = mix(c, t, leaf);
    }
    gl_FragColor = vec4(c * uAlpha, uAlpha);
}"""
    }
}
