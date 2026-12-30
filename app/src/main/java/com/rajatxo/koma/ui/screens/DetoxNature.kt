package com.rajatxo.koma.ui.screens
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.GLES30 as GL
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.R
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing

private const val COVER_HEIGHT_FRACTION = 0.60f

private val SoundOnIcon = ImageVector.Builder("SoundOn", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(3f, 9f); verticalLineTo(15f); horizontalLineTo(7f); lineTo(12f, 20f); verticalLineTo(4f); lineTo(7f, 9f); close()
        moveTo(16.5f, 12f); curveTo(16.5f, 10.23f, 15.48f, 8.71f, 14f, 7.97f); verticalLineTo(16.03f)
        curveToRelative(1.48f, -0.74f, 2.5f, -2.26f, 2.5f, -4.03f); close()
        moveTo(14f, 3.23f); verticalLineTo(5.29f); curveToRelative(2.89f, 0.86f, 5f, 3.5f, 5f, 6.71f)
        reflectiveCurveToRelative(-2.11f, 5.85f, -5f, 6.71f); verticalLineTo(20.77f)
        curveToRelative(4.01f, -0.91f, 7f, -4.49f, 7f, -8.77f); reflectiveCurveToRelative(-2.99f, -7.86f, -7f, -8.77f); close()
    }
}.build()

private val SoundOffIcon = ImageVector.Builder("SoundOff", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(3f, 9f); verticalLineTo(15f); horizontalLineTo(7f); lineTo(12f, 20f); verticalLineTo(4f); lineTo(7f, 9f); close()
    }
    path(stroke = SolidColor(Color.White), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
        moveTo(16f, 9f); lineTo(21f, 15f); moveTo(21f, 9f); lineTo(16f, 15f)
    }
}.build()

/** Call when the Detox tab opens, so the first Start is instant. */
internal fun warmDetoxMeadow() { meadowParts }

private fun View.hapticTap() { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

// ---------- sound: everything is synthesised, no audio files needed ----------
private enum class Sfx(val gapMs: Long, val secs: Float) {
    BAA(220, 0.75f), HOP(90, 0.18f), LAND(90, 0.14f), BONK(150, 0.22f), MUNCH(350, 0.3f),
    STEP(75, 0.09f), GRASS(150, 0.35f), CLICK(30, 0.12f), OPEN(0, 1.4f), CLOSE(0, 0.8f), DONE(0, 2.2f)
}

private object MeadowSound {
    private const val RATE = 22050
    private var pool: SoundPool? = null
    private var music: AudioTrack? = null
    private val ids = java.util.concurrent.ConcurrentHashMap<Sfx, Int>()
    private val last = java.util.concurrent.ConcurrentHashMap<Sfx, Long>()
    @Volatile var on = true
    @Volatile private var front = true

    private fun wave(secs: Float, f: (Float) -> Float) =
        ShortArray((secs * RATE).toInt()) { (f(it / RATE.toFloat()).coerceIn(-1f, 1f) * 32000).toInt().toShort() }

    private fun synth(s: Sfx): ShortArray {
        val r = Random(s.ordinal); var low = 0f; var ph = 0f
        fun noise(k: Float): Float { low += (r.nextFloat() * 2f - 1f - low) * k; return low }
        fun tone(hz: Float): Float { ph += hz / RATE; return sin(ph * TAU) }
        return wave(s.secs) { t ->
            val x = t / s.secs
            val env = min(1f, t * 80f) * (1f - x) * (1f - x)
            when (s) {
                Sfx.BAA -> {                       // nasal, trembling "meeeh"
                    ph += (330f - 50f * x + 9f * sin(t * 50f)) / RATE
                    var v = 0f
                    for (h in 1..8) v += sin(ph * TAU * h) * (if (h in 2..4) 0.16f else 0.05f)
                    v * min(1f, t * 14f) * (1f - x * x) * (0.72f + 0.28f * sin(t * 62f))
                }
                Sfx.HOP -> tone(260f + 420f * x) * env * 0.4f
                Sfx.LAND -> (tone(95f - 40f * x) * 0.6f + noise(0.1f)) * env
                Sfx.BONK -> (tone(180f - 70f * x) * 0.7f + noise(0.3f) * 0.4f) * env
                Sfx.MUNCH -> noise(0.45f) * env * max(0f, sin(t * 60f)) * 1.3f
                Sfx.STEP -> noise(0.2f) * env * 1.2f
                Sfx.GRASS -> noise(0.6f) * sin(x * PI.toFloat()) * 0.35f
                Sfx.CLICK -> tone(880f) * env * 0.35f
                Sfx.OPEN -> (sin(TAU * 523.25f * t) + sin(TAU * 659.25f * t) + sin(TAU * 783.99f * t)) * sin(x * PI.toFloat()) * 0.12f
                Sfx.CLOSE -> (tone(660f - 330f * x) * 0.2f + noise(0.08f)) * sin(x * PI.toFloat())
                Sfx.DONE -> (sin(TAU * 528f * t) + 0.5f * sin(TAU * 792f * t)) * env * 0.35f
            }
        }
    }

    /** A 16 s loop: soft pad, slow bells and a breeze. Every part fits the loop, so no click. */
    private fun calm(): ShortArray {
        val len = 16f; val r = Random(4); var wind = 0f
        val bells = floatArrayOf(523.25f, 659.25f, 783.99f, 880f, 659.25f, 587.33f, 783.99f, 523.25f)
        return wave(len) { t ->
            val swell = 0.75f + 0.25f * sin(TAU * t / 8f)
            val pad = (sin(TAU * 130.8125f * t) + sin(TAU * 196f * t) * 0.7f + sin(TAU * 261.625f * t) * 0.4f + sin(TAU * 329.625f * t) * 0.25f) * 0.07f * swell
            val n = (t / 2f).toInt().coerceAtMost(7); val q = t - n * 2f
            val bell = sin(TAU * bells[n] * q) * min(1f, q * 60f) * exp(-q * 3f) * 0.09f
            wind += (r.nextFloat() * 2f - 1f - wind) * 0.04f
            pad + bell + wind * 0.12f * min(1f, min(t, len - t))
        }
    }

    private fun wav(file: java.io.File, pcm: ShortArray) {
        val b = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2).put("WAVEfmt ".toByteArray()).putInt(16)
        b.putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        b.put("data".toByteArray()).putInt(pcm.size * 2)
        pcm.forEach { b.putShort(it) }
        file.writeBytes(b.array())
    }

    private val attrs get() = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

    /** Call on a background thread. */
    @Synchronized fun open(context: Context) {
        release()
        val p = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, id, status -> if (status == 0 && id == ids[Sfx.OPEN]) play(Sfx.OPEN) }
        pool = p
        for (s in listOf(Sfx.OPEN) + Sfx.values().filter { it != Sfx.OPEN }) {
            val f = java.io.File(context.cacheDir, "meadow_${s.name}.wav")
            wav(f, synth(s)); ids[s] = p.load(f.path, 1)
        }
        val pcm = calm()
        music = AudioTrack(
            attrs, AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            pcm.size * 2, AudioTrack.MODE_STATIC, android.media.AudioManager.AUDIO_SESSION_ID_GENERATE,
        ).apply { write(pcm, 0, pcm.size); setLoopPoints(0, pcm.size, -1); setVolume(0.7f) }
        sync()
    }

    fun play(s: Sfx, rate: Float = 1f, volume: Float = 1f) {
        if (!on || !front) return
        val id = ids[s] ?: return
        val now = android.os.SystemClock.uptimeMillis()
        if (now - (last[s] ?: 0L) < s.gapMs) return
        last[s] = now
        pool?.play(id, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
    }

    fun enable(value: Boolean) { on = value; sync() }
    fun foreground(value: Boolean) { front = value; if (value) pool?.autoResume() else pool?.autoPause(); sync() }
    fun fade(v: Float) { music?.setVolume(0.7f * v) }
    @Synchronized private fun sync() { music?.let { if (on && front) it.play() else it.pause() } }
    @Synchronized fun release() { pool?.release(); pool = null; music?.release(); music = null; ids.clear(); last.clear() }
}

// ---------------------------------------------------------------- the meadow: small maths

private const val TAU = 6.2831855f
private fun mClamp(x: Float, a: Float = 0f, b: Float = 1f) = if (x < a) a else if (x > b) b else x
private fun mMix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun mStep(a: Float, b: Float, x: Float): Float { val t = mClamp((x - a) / (b - a)); return t * t * (3f - 2f * t) }
private fun mWrap(a: Float): Float { var x = a; while (x > PI) x -= TAU; while (x < -PI) x += TAU; return x }

private fun mHash(x: Int, y: Int, z: Int): Float {
    var h = x * 374761393 + y * 668265263 + z * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
}

private fun mNoise(x: Float, y: Float, s: Int): Float {
    val xi = floor(x).toInt(); val yi = floor(y).toInt(); val fx = x - xi; val fy = y - yi
    val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy)
    return mMix(mMix(mHash(xi, yi, s), mHash(xi + 1, yi, s), u), mMix(mHash(xi, yi + 1, s), mHash(xi + 1, yi + 1, s), u), v)
}

/** 3x4 rigid transforms, row major. */
private object MeadowRig {
    fun id(m: FloatArray, o: Int) { for (i in 0 until 12) m[o + i] = if (i % 5 == 0) 1f else 0f }
    /** out = a * b */
    fun mul(a: FloatArray, ao: Int, b: FloatArray, bo: Int, out: FloatArray, oo: Int) {
        for (r in 0..2) {
            val a0 = a[ao + r * 4]; val a1 = a[ao + r * 4 + 1]; val a2 = a[ao + r * 4 + 2]; val a3 = a[ao + r * 4 + 3]
            for (c in 0..3) out[oo + r * 4 + c] = a0 * b[bo + c] + a1 * b[bo + 4 + c] + a2 * b[bo + 8 + c] + (if (c == 3) a3 else 0f)
        }
    }
    /** Rotation about a point: first roll (x), then pitch (z, nose up), then yaw (y, to the right). */
    fun turn(m: FloatArray, px: Float, py: Float, pz: Float, yaw: Float, pitch: Float, roll: Float) {
        val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch); val cr = cos(roll); val sr = sin(roll)
        // yaw: x -> (c, 0, s); pitch: x -> (c, s, 0)
        val a00 = cy * cp; val a01 = -cy * sp; val a02 = -sy
        val a10 = sp; val a11 = cp; val a12 = 0f
        val a20 = sy * cp; val a21 = -sy * sp; val a22 = cy
        m[0] = a00; m[1] = a01 * cr + a02 * sr; m[2] = -a01 * sr + a02 * cr
        m[4] = a10; m[5] = a11 * cr + a12 * sr; m[6] = -a11 * sr + a12 * cr
        m[8] = a20; m[9] = a21 * cr + a22 * sr; m[10] = -a21 * sr + a22 * cr
        m[3] = px - (m[0] * px + m[1] * py + m[2] * pz); m[7] = py - (m[4] * px + m[5] * py + m[6] * pz); m[11] = pz - (m[8] * px + m[9] * py + m[10] * pz)
    }
}

private fun mat4Mul(a: FloatArray, b: FloatArray, o: FloatArray) {
    for (c in 0..3) for (r in 0..3) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
}

// ---------------------------------------------------------------- the sheep: a body made of soft volumes

private const val BONES = 15
private const val B_REAR = 0; private const val B_FRONT = 1; private const val B_NECK = 2; private const val B_HEAD = 3
private const val B_EAR = 4; private const val B_LEG = 6; private const val B_TAIL = 14
private const val FURROWS = 5             // floats per vertex: see sheep()

/** One rounded volume: a tapering capsule, optionally squashed along one axis. */
private class MeadowVol(
    val bone: Int, val ax: Float, val ay: Float, val az: Float, val bx: Float, val by: Float, val bz: Float, val ra: Float, val rb: Float,
    val sy: Float = 1f, val sz: Float = 1f, val k: Float = 0.05f,
)

private val Volumes = ArrayList<MeadowVol>().apply {
    // barrel
    add(MeadowVol(B_REAR, -0.285f, 0.545f, 0f, -0.05f, 0.525f, 0f, 0.184f, 0.196f, 1.0f, 1.04f, 0.09f))
    add(MeadowVol(B_FRONT, -0.05f, 0.525f, 0f, 0.215f, 0.555f, 0f, 0.196f, 0.170f, 1.0f, 1.02f, 0.09f))
    // neck, skull, muzzle
    add(MeadowVol(B_NECK, 0.25f, 0.60f, 0f, 0.43f, 0.735f, 0f, 0.122f, 0.088f, 1f, 0.94f, 0.07f))
    add(MeadowVol(B_HEAD, 0.455f, 0.765f, 0f, 0.515f, 0.765f, 0f, 0.083f, 0.076f, 1f, 0.92f, 0.045f))
    add(MeadowVol(B_HEAD, 0.53f, 0.752f, 0f, 0.655f, 0.700f, 0f, 0.064f, 0.042f, 1f, 0.90f, 0.04f))
    for (s in intArrayOf(-1, 1)) {
        val e = if (s < 0) B_EAR else B_EAR + 1
        add(MeadowVol(e, 0.452f, 0.800f, s * 0.062f, 0.432f, 0.782f, s * 0.165f, 0.024f, 0.030f, 0.42f, 1f, 0.02f))
        add(MeadowVol(e, 0.432f, 0.782f, s * 0.165f, 0.438f, 0.765f, s * 0.200f, 0.029f, 0.013f, 0.42f, 1f, 0.015f))
        val f = if (s < 0) B_LEG else B_LEG + 2
        add(MeadowVol(f, 0.215f, 0.46f, s * 0.088f, 0.222f, 0.25f, s * 0.092f, 0.074f, 0.040f, 1f, 1f, 0.05f))
        add(MeadowVol(f + 1, 0.222f, 0.25f, s * 0.092f, 0.222f, 0.045f, s * 0.092f, 0.037f, 0.029f, 1f, 1f, 0.02f))
        add(MeadowVol(f + 1, 0.222f, 0.028f, s * 0.092f, 0.245f, 0.022f, s * 0.092f, 0.032f, 0.024f, 1f, 1f, 0.012f))
        val h = if (s < 0) B_LEG + 4 else B_LEG + 6
        add(MeadowVol(h, -0.290f, 0.47f, s * 0.090f, -0.325f, 0.27f, s * 0.098f, 0.105f, 0.046f, 1f, 1f, 0.06f))
        add(MeadowVol(h + 1, -0.325f, 0.27f, s * 0.098f, -0.318f, 0.045f, s * 0.098f, 0.040f, 0.029f, 1f, 1f, 0.02f))
        add(MeadowVol(h + 1, -0.318f, 0.028f, s * 0.098f, -0.293f, 0.022f, s * 0.098f, 0.032f, 0.024f, 1f, 1f, 0.012f))
    }
    add(MeadowVol(B_TAIL, -0.440f, 0.615f, 0f, -0.530f, 0.520f, 0f, 0.040f, 0.034f, 1f, 1f, 0.03f))
}

private fun MeadowVol.dist(x: Float, y: Float, z: Float): Float {
    val ex = bx - ax; val ey = by - ay; val ez = bz - az
    val t = mClamp(((x - ax) * ex + (y - ay) * ey + (z - az) * ez) / (ex * ex + ey * ey + ez * ez + 1e-9f))
    val r = mMix(ra, rb, t)
    val dx = x - ax - ex * t; val dy = (y - ay - ey * t) / sy; val dz = (z - az - ez * t) / sz
    return (sqrt(dx * dx + dy * dy + dz * dz) - r) * min(1f, min(sy, sz) * 1.1f)
}

private fun sheepField(x: Float, y: Float, z: Float): Float {
    var d = 9f
    for (v in Volumes) {
        val e = v.dist(x, y, z)
        val h = mClamp(0.5f + 0.5f * (d - e) / v.k)
        d = mMix(d, e, h) - v.k * h * (1f - h)
    }
    // the fleece is never perfectly smooth
    if (y > 0.36f && x < 0.40f) d -= 0.010f * (mNoise(x * 13f + 9f, z * 13f + y * 9f, 4) - 0.5f) * mStep(0.36f, 0.45f, y)
    return d
}

private class MeadowMesh(val vertices: ByteBuffer, val indices: ByteBuffer, val count: Int, val stride: Int)

/** Goes through Buffer, so it also runs on old Android versions. */
private fun java.nio.Buffer.at(i: Int): java.nio.Buffer { position(i); return this }
private fun direct(n: Int): ByteBuffer = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())

/** Turns the volumes into one seamless skin (surface nets), and decides which bones move each point. */
private fun buildSheep(): MeadowMesh {
    val s = 0.0185f
    val x0 = -0.62f; val y0 = -0.03f; val z0 = -0.27f
    val nx = 74; val ny = 51; val nz = 30
    val f = FloatArray(nx * ny * nz)
    for (k in 0 until nz) for (j in 0 until ny) for (i in 0 until nx) f[(k * ny + j) * nx + i] = sheepField(x0 + i * s, y0 + j * s, z0 + k * s)
    val at = IntArray(nx * ny * nz) { -1 }
    val pos = ArrayList<FloatArray>()
    for (k in 0 until nz - 1) for (j in 0 until ny - 1) for (i in 0 until nx - 1) {
        var px = 0f; var py = 0f; var pz = 0f; var n = 0
        val o = (k * ny + j) * nx + i
        fun edge(a: Int, b: Int, ax: Int, ay: Int, az: Int, bx: Int, by: Int, bz: Int) {
            val fa = f[a]; val fb = f[b]
            if ((fa < 0f) == (fb < 0f)) return
            val t = fa / (fa - fb); px += mMix(ax.toFloat(), bx.toFloat(), t); py += mMix(ay.toFloat(), by.toFloat(), t); pz += mMix(az.toFloat(), bz.toFloat(), t); n++
        }
        val dy = nx; val dz = nx * ny
        for (a in 0..1) for (b in 0..1) {
            edge(o + a * dy + b * dz, o + 1 + a * dy + b * dz, 0, a, b, 1, a, b)
            edge(o + a + b * dz, o + a + dy + b * dz, a, 0, b, a, 1, b)
            edge(o + a + b * dy, o + a + b * dy + dz, a, b, 0, a, b, 1)
        }
        if (n > 0) { at[o] = pos.size; pos.add(floatArrayOf(x0 + (i + px / n) * s, y0 + (j + py / n) * s, z0 + (k + pz / n) * s)) }
    }
    val idx = ArrayList<Int>()
    fun quad(a: Int, b: Int, c: Int, d: Int, flip: Boolean) {
        if (a < 0 || b < 0 || c < 0 || d < 0) return
        if (flip) { idx.add(a); idx.add(c); idx.add(b); idx.add(b); idx.add(c); idx.add(d) } else { idx.add(a); idx.add(b); idx.add(c); idx.add(b); idx.add(d); idx.add(c) }
    }
    for (k in 1 until nz - 1) for (j in 1 until ny - 1) for (i in 1 until nx - 1) {
        val o = (k * ny + j) * nx + i; val dy = nx; val dz = nx * ny
        val a = f[o] < 0f
        if (a != (f[o + 1] < 0f)) quad(at[o - dy - dz], at[o - dz], at[o - dy], at[o], !a)
        if (a != (f[o + dy] < 0f)) quad(at[o - 1 - dz], at[o - 1], at[o - dz], at[o], !a)
        if (a != (f[o + dz] < 0f)) quad(at[o - 1 - dy], at[o - dy], at[o - 1], at[o], !a)
    }
    // position (3f), normal (3f), fur length, bones (4 bytes), weights (4 bytes)
    val stride = 36
    val vb = direct(pos.size * stride)
    val w = FloatArray(BONES)
    for (p in pos) {
        val (x, y, z) = p
        val e = 0.006f
        var gx = sheepField(x + e, y, z) - sheepField(x - e, y, z); var gy = sheepField(x, y + e, z) - sheepField(x, y - e, z); var gz = sheepField(x, y, z + e) - sheepField(x, y, z - e)
        val l = sqrt(gx * gx + gy * gy + gz * gz) + 1e-9f; gx /= l; gy /= l; gz /= l
        w.fill(0f)
        for (v in Volumes) { val d = max(0f, v.dist(x, y, z)); val q = exp(-(d / (v.k * 0.55f)).pow(1.3f)); if (q > w[v.bone]) w[v.bone] = q }
        val top = w.indices.sortedByDescending { w[it] }.take(4)
        val sum = top.sumOf { w[it].toDouble() }.toFloat()
        // wool: long on the body, short on the legs, almost none on the face and ears
        val fur = mMix(0.16f, 1f, mStep(0.20f, 0.42f, y)) * mMix(1f, 0.10f, mStep(0.46f, 0.55f, x)) * (if (w[B_EAR] + w[B_EAR + 1] > 0.35f) 0.12f else 1f)
        vb.putFloat(x).putFloat(y).putFloat(z).putFloat(gx).putFloat(gy).putFloat(gz).putFloat(fur)
        for (b in top) vb.put(b.toByte())
        var left = 255
        for (q in 0..3) { val v = if (q == 3) left else min(left, (w[top[q]] / sum * 255f).roundToInt()); left -= v; vb.put(v.toByte()) }
    }
    vb.at(0)
    val ib = direct(idx.size * 2); idx.forEach { ib.putShort(it.toShort()) }; ib.at(0)
    return MeadowMesh(vb, ib, idx.size, stride)
}

// ---------------------------------------------------------------- the grass: every blade is real geometry

private const val CHUNK = 1.75f                 // metres
private const val FIELD_X = 4                // chunks across
private const val FIELD_Z = 9                // chunks deep
private const val BLADES = 3600              // per chunk
private const val BLADE_VERTS = 7
private const val GRASS_STRIDE = 12
private const val FIELD_LEFT = -FIELD_X * CHUNK / 2f
private const val FIELD_TOP = -8.6f

private class MeadowLawn(val vertices: ByteBuffer, val indices: ByteBuffer, val chunkBytes: Int, val indexCount: Int)

private fun buildLawn(): MeadowLawn {
    val chunkBytes = BLADES * BLADE_VERTS * GRASS_STRIDE
    val vb = direct(chunkBytes * FIELD_X * FIELD_Z)
    fun work(cz: Int, cx: Int) {
        val out = vb.duplicate().order(ByteOrder.nativeOrder()); out.at((cz * FIELD_X + cx) * chunkBytes)
        val r = Random(cz * 131 + cx * 17 + 5)
        var left = BLADES
        while (left > 0) {
            // a tuft
            val tx = FIELD_LEFT + (cx + r.nextFloat()) * CHUNK; val tz = FIELD_TOP + (cz + r.nextFloat()) * CHUNK
            val rich = mNoise(tx * 1.1f + 40f, tz * 1.1f + 40f, 7) * 0.65f + mNoise(tx * 2.7f + 9f, tz * 2.7f + 9f, 8) * 0.35f
            // the worn path the first three stand on
            val along = tx * 0.45f + tz * 0.89f; val across = abs(tx * 0.89f - tz * 0.45f - 0.10f + 0.22f * sin(along * 1.3f))
            val path = (1f - mStep(0.35f, 1.05f, across)) * mStep(-4.6f, -2.4f, along) * (1f - mStep(2.0f, 4.0f, along))
            val tall = r.nextFloat() < mMix(0.74f, 0.07f, path) * mStep(0.22f, 0.52f, rich)
            val size = if (tall) mMix(0.16f, 0.27f, r.nextFloat()) * mMix(0.80f, 1.12f, rich) else mMix(0.075f, 0.150f, r.nextFloat()) * mMix(1f, 0.62f, path)
            val n = min(left, if (tall) 22 + r.nextInt(14) else 14 + r.nextInt(10))
            left -= n
            val hue = r.nextFloat()
            val spread = if (tall) 0.045f else 0.085f
            for (b in 0 until n) {
                val a = r.nextFloat() * TAU; val dx = cos(a); val dz = sin(a)
                val rr = sqrt(r.nextFloat()) * spread
                val bx = tx + dx * rr; val bz = tz + dz * rr
                val inner = r.nextFloat()
                val len = size * mMix(0.62f, 1.08f, r.nextFloat())
                val lean = mMix(0.22f, 1.10f, inner) * (if (tall) 1f else 1.1f)      // radians away from upright at the tip, times 1.x
                val half = (if (tall) 0.0074f else 0.0062f) * mMix(0.75f, 1.25f, r.nextFloat())
                val twist = (r.nextFloat() - 0.5f) * 0.9f
                val wx = -sin(a + twist); val wz = cos(a + twist)
                val h = ((mClamp(hue * 0.65f + r.nextFloat() * 0.35f)) * 127f).roundToInt()
                var px = 0f; var py = 0f                                                  // along the lean, and up
                for (seg in 0..3) {
                    val t = seg / 3f
                    val ang = lean * (0.35f + 1.25f * t)
                    if (seg > 0) { val m = lean * (0.35f + 1.25f * (t - 0.166f)); px += sin(m) * len / 3f; py += cos(m) * len / 3f }
                    // normal: at right angles to the blade, pointing up and out
                    val nx = -cos(ang) * dx; val ny = sin(ang); val nz = -cos(ang) * dz
                    val wide = half * when (seg) { 0 -> 0.75f; 1 -> 1f; 2 -> 0.80f; else -> 0f }
                    val x = bx + dx * px; val z = bz + dz * px
                    for (side in if (seg == 3) intArrayOf(0) else intArrayOf(-1, 1)) {
                        out.putShort(((x + wx * wide * side) / 12f * 32767f).roundToInt().toShort())
                        out.putShort((max(0f, py) * 32767f).roundToInt().toShort())
                        out.putShort(((z + wz * wide * side) / 12f * 32767f).roundToInt().toShort())
                        out.putShort((t * 32767f).roundToInt().toShort())
                        // slightly rounded across
                        val qx = nx + wx * side * 0.45f; val qz = nz + wz * side * 0.45f; val ql = 1f / sqrt(qx * qx + ny * ny + qz * qz + 1e-6f)
                        out.put((qx * ql * 127f).roundToInt().toByte()); out.put((ny * ql * 127f).roundToInt().toByte()); out.put((qz * ql * 127f).roundToInt().toByte()); out.put(h.toByte())
                    }
                }
            }
        }
    }
    val threads = (0 until 3).map { k -> Thread { for (c in 0 until FIELD_X * FIELD_Z) if (c % 3 == k) work(c / FIELD_X, c % FIELD_X) }.also { it.start() } }
    threads.forEach { it.join() }
    vb.at(0)
    val ib = direct(BLADES * 15 * 2)
    for (b in 0 until BLADES) { val o = b * BLADE_VERTS; for (i in intArrayOf(0, 1, 2, 1, 3, 2, 2, 3, 4, 3, 5, 4, 4, 5, 6)) ib.putShort((o + i).toShort()) }
    ib.at(0)
    return MeadowLawn(vb, ib, chunkBytes, BLADES * 15)
}

/** A cube of curls: r = woolly bumps, g = fine strands. It repeats in all directions. */
private const val WOOL = 48
private fun buildWool(): ByteBuffer {
    val b = direct(WOOL * WOOL * WOOL * 4)
    val cells = 7
    val fx = FloatArray(cells * cells * cells * 3) { mHash(it, 3, 5) }
    for (z in 0 until WOOL) for (y in 0 until WOOL) for (x in 0 until WOOL) {
        val px = x * cells / WOOL.toFloat(); val py = y * cells / WOOL.toFloat(); val pz = z * cells / WOOL.toFloat()
        var best = 9f; var second = 9f
        for (k in -1..1) for (j in -1..1) for (i in -1..1) {
            val cx = floor(px).toInt() + i; val cy = floor(py).toInt() + j; val cz = floor(pz).toInt() + k
            val o = ((Math.floorMod(cz, cells) * cells + Math.floorMod(cy, cells)) * cells + Math.floorMod(cx, cells)) * 3
            val dx = cx + fx[o] - px; val dy = cy + fx[o + 1] - py; val dz = cz + fx[o + 2] - pz
            val d = dx * dx + dy * dy + dz * dz
            if (d < best) { second = best; best = d } else if (d < second) second = d
        }
        val bump = mClamp(1f - sqrt(best) * 0.95f)
        val fine = mHash(x / 2, y / 2, z / 2) * 0.5f + mHash(x, y, z + 99) * 0.5f
        val gap = mClamp((sqrt(second) - sqrt(best)) * 2.2f)
        b.put((bump * 255f).toInt().toByte()).put((fine * 255f).toInt().toByte()).put((gap * 255f).toInt().toByte()).put(-1)
    }
    b.at(0)
    return b
}

/** Everything heavy, made once per app start, away from the main thread. */
private class MeadowParts(val sheep: MeadowMesh, val lawn: MeadowLawn, val wool: ByteBuffer)
private val meadowParts: MeadowParts by lazy {
    var s: MeadowMesh? = null; var w: ByteBuffer? = null
    val a = Thread { s = buildSheep() }.also { it.start() }; val b = Thread { w = buildWool() }.also { it.start() }
    val l = buildLawn(); a.join(); b.join()
    MeadowParts(s!!, l, w!!)
}

// ---------------------------------------------------------------- the flock: how they move and what they feel like doing

private enum class MeadowMind { GRAZE, LOOK, WALK, RUN, HOP, BUTT, COME }

private class MeadowSheep(val id: Int, val size: Float, var x: Float, var z: Float, var heading: Float) {
    val homeX = x; val homeZ = z; val homeHeading = heading
    val rnd = Random(id * 77 + 3)
    var speed = 0f; var want = 0f; var phase = rnd.nextFloat(); var gait = 0f
    var y = 0f; var vy = 0f; var hops = 0; var pause = 0f; var spin = 0f
    var mind = MeadowMind.GRAZE; var left = rnd.nextFloat() * 4f; var tx = x; var tz = z
    var friend: MeadowSheep? = null; var lead = false; var round = 0; var step = 0f
    // the pose eases towards these
    var neck = -0.9f; var neckTo = -0.9f; var look = 0f; var lookTo = 0f; var nod = 0f; var nodTo = 0f; var bend = 0f; var tilt = 0f; var tiltTo = 0f; var squash = 0f
    var earL = 0f; var earR = 0f; var earNext = rnd.nextFloat() * 3f; var wag = 0f; var nextLook = rnd.nextFloat() * 3f
    var reach = 0f; var legs = 1f
    val lamb get() = size < 0.7f
    val bones = FloatArray(BONES * 12)

    fun home() { x = homeX; z = homeZ; heading = homeHeading; speed = 0f; want = 0f; y = 0f; vy = 0f; hops = 0; mind = MeadowMind.GRAZE; left = 2f + id; friend = null; bend = 0f; spin = 0f; reach = 0f }
}

private class MeadowFlock {
    val all = listOf(
        // the three from the picture
        MeadowSheep(0, 0.80f, 0.36f, -1.27f, 0.99f), MeadowSheep(1, 0.90f, 0.46f, 0.02f, 1.97f), MeadowSheep(2, 0.86f, -0.76f, 0.64f, -0.47f),
        // they join in full screen
        MeadowSheep(3, 0.58f, -3.6f, -2.6f, 0.2f), MeadowSheep(4, 0.55f, -3.9f, -1.9f, 0.1f), MeadowSheep(5, 0.88f, 3.7f, 1.9f, 3.0f),
        MeadowSheep(6, 0.62f, 3.9f, 3.1f, 3.3f), MeadowSheep(7, 0.92f, -3.8f, 4.2f, -0.2f),
    )
    var playing = false; private set
    var clock = 0f
    // where they may roam
    private val minX = -2.0f; private val maxX = 1.9f; private val minZ = -4.7f; private val maxZ = 4.6f
    private var nextGame = 2.6f
    val seen get() = if (playing) all.size else 3
    var fleeing = false; private set

    fun play(on: Boolean) {
        playing = on
        fleeing = false
        all.forEach { it.home() }
        nextGame = 2.6f
        if (on) {
            for (i in 0..2) { all[i].mind = MeadowMind.LOOK; all[i].left = 1.2f + i * 0.7f }
            send(all[3], MeadowMind.RUN, -1.1f, -3.3f); send(all[4], MeadowMind.RUN, -0.3f, -3.9f); send(all[5], MeadowMind.WALK, 1.35f, 2.1f); send(all[6], MeadowMind.RUN, 0.3f, 2.9f); send(all[7], MeadowMind.WALK, -1.2f, 3.7f)
        }
    }

    private fun send(s: MeadowSheep, m: MeadowMind, x: Float, z: Float) { s.mind = m; s.tx = mClamp(x, minX, maxX); s.tz = mClamp(z, minZ, maxZ); s.left = 14f }

    /** The session is closing: every sheep bolts outward, off the screen. */
    fun flee() {
        if (fleeing || !playing) return
        fleeing = true
        MeadowSound.play(Sfx.BAA, 1f, 0.8f); MeadowSound.play(Sfx.GRASS, 0.8f)
        for (s in all) {
            s.friend = null; s.lead = false; s.mind = MeadowMind.RUN
            var dx = s.x; var dz = s.z - 0.4f
            val l = hypot(dx, dz)
            if (l < 0.45f) {
                val a = s.heading + if (s.id % 2 == 0) 0.65f else -0.65f
                dx = cos(a); dz = sin(a)
            }
            val d = hypot(dx, dz).coerceAtLeast(0.01f)
            s.tx = s.x + dx / d * 14f; s.tz = s.z + dz / d * 14f
            s.left = 30f; s.speed = max(s.speed, 1.80f)
        }
    }

    private fun roam(s: MeadowSheep, far: Float) {
        for (k in 0..11) {
            val a = s.heading + (s.rnd.nextFloat() - 0.5f) * (if (k < 6) 2.6f else TAU); val d = far * (0.5f + 0.6f * s.rnd.nextFloat())
            s.tx = s.x + cos(a) * d; s.tz = s.z + sin(a) * d
            if (s.tx in minX..maxX && s.tz in minZ..maxZ && all.none { it !== s && hypot(it.x - s.tx, it.z - s.tz) < 0.95f }) return
        }
        s.tx = mMix(minX, maxX, s.rnd.nextFloat()); s.tz = mMix(minZ, maxZ, s.rnd.nextFloat())
    }

    /** A finger on the meadow. True when a sheep was touched. */
    fun touch(x: Float, z: Float): Boolean {
        val near = all.minBy { hypot(it.x - x, it.z - z) }
        if (hypot(near.x - x, near.z - z) < 0.50f) {
            near.friend?.friend = null; near.friend = null
            near.mind = MeadowMind.HOP; MeadowSound.play(Sfx.BAA, voice(near), 1f); near.hops = 2 + near.rnd.nextInt(3); near.pause = 0f; near.spin = (near.rnd.nextFloat() - 0.5f) * 2.4f
            all.filter { it !== near && it.mind == MeadowMind.GRAZE && hypot(it.x - near.x, it.z - near.z) < 2.2f }.forEach { it.mind = MeadowMind.LOOK; it.left = 1.6f + it.rnd.nextFloat(); face(it, near) }
            return true
        }
        all.sortedBy { hypot(it.x - x, it.z - z) }.take(3).forEachIndexed { i, s ->
            s.friend?.friend = null; s.friend = null
            val a = atan2(s.z - z, s.x - x); send(s, MeadowMind.COME, x + cos(a) * (0.55f + 0.1f * i), z + sin(a) * (0.55f + 0.1f * i)); s.left = 9f
        }
        MeadowSound.play(Sfx.GRASS); MeadowSound.play(Sfx.BAA, 0.9f + 0.3f * all[0].rnd.nextFloat(), 0.5f)
        return false
    }

    private fun voice(s: MeadowSheep) = if (s.lamb) 1.4f else 1.15f - 0.3f * s.size + 0.05f * s.id % 0.2f

    private fun face(s: MeadowSheep, o: MeadowSheep) { s.lookTo = mClamp(mWrap(atan2(o.z - s.z, o.x - s.x) - s.heading), -1.05f, 1.05f) }

    private fun next(s: MeadowSheep) {
        s.friend = null
        val r = s.rnd.nextFloat(); val fun0 = if (s.lamb) 0.42f else 0.10f
        when {
            r < fun0 * 0.55f -> { s.mind = MeadowMind.HOP; s.hops = 1 + s.rnd.nextInt(4); s.pause = 0f; s.spin = (s.rnd.nextFloat() - 0.5f) * 2.2f }
            r < fun0 -> { roam(s, 2.6f); s.mind = MeadowMind.RUN; s.left = 6f }
            r < fun0 + 0.26f -> { roam(s, 1.7f); s.mind = MeadowMind.WALK; s.left = 9f }
            r < fun0 + 0.40f -> { if (s.rnd.nextFloat() < 0.5f) MeadowSound.play(Sfx.BAA, voice(s), 0.45f); s.mind = MeadowMind.LOOK; s.left = 1.6f + 2.2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 1.8f }
            else -> { s.mind = MeadowMind.GRAZE; s.left = (if (s.lamb) 2f else 4f) + 4f * s.rnd.nextFloat() }
        }
    }

    /** Now and then two of them start something together: tag, or a friendly head bump. */
    private fun game() {
        val free = all.filter { it.friend == null && it.mind != MeadowMind.HOP && it.mind != MeadowMind.COME && it.x in minX - 0.3f..maxX + 0.3f }
        if (free.size < 2) return
        val a = free.sortedBy { it.size + 0.5f * it.rnd.nextFloat() }.first(); val b = free.filter { it !== a }.minBy { hypot(it.x - a.x, it.z - a.z) + 0.8f * it.size }
        a.friend = b; b.friend = a
        MeadowSound.play(Sfx.BAA, voice(a), 0.7f)
        if (a.rnd.nextFloat() < 0.58f) {
            a.lead = true; b.lead = false; a.round = 3 + a.rnd.nextInt(3); a.mind = MeadowMind.RUN; b.mind = MeadowMind.RUN; a.left = 13f; b.left = 13f; roam(a, 2.4f)
        } else {
            a.round = 2 + a.rnd.nextInt(2); b.round = a.round; a.mind = MeadowMind.BUTT; b.mind = MeadowMind.BUTT; a.left = 12f; b.left = 12f; a.lead = true; b.lead = false; a.step = 0f; b.step = 0f
        }
    }

    fun step(dt: Float) {
        clock += dt
        if (playing && !fleeing) { nextGame -= dt; if (nextGame < 0f) { game(); nextGame = 3.2f + 3.5f * all[0].rnd.nextFloat() } }
        for (i in 0 until seen) if (playing) think(all[i], dt) else rest(all[i], dt)
        if (playing && !fleeing) apart()
        for (i in 0 until seen) { move(all[i], dt); pose(all[i]) }
    }

    /** Cover: they stay where they are in the picture and hardly move. */
    private fun rest(s: MeadowSheep, dt: Float) {
        s.want = 0f; s.left -= dt
        if (s.left < 0f) {
            if (s.mind == MeadowMind.GRAZE && s.rnd.nextFloat() < 0.35f) { s.mind = MeadowMind.LOOK; s.left = 2.5f + 2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.9f } else { s.mind = MeadowMind.GRAZE; s.left = 3f + 3f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.45f }
        }
        s.neckTo = if (s.mind == MeadowMind.LOOK) -0.30f else -0.86f - 0.10f * sin(clock * 0.7f + s.id * 2f)
        s.nodTo = if (s.mind == MeadowMind.LOOK) -0.05f else 0.10f + 0.05f * sin(clock * 5.2f + s.id)
        s.reach = 0.35f
    }

    private fun steer(s: MeadowSheep, dt: Float, top: Float, stop: Float): Boolean {
        val dx = s.tx - s.x; val dz = s.tz - s.z; val d = hypot(dx, dz)
        if (d < stop) { s.want = 0f; return true }
        var gx = dx / d; var gz = dz / d
        for (o in all) if (o !== s) {
            val ox = s.x - o.x; val oz = s.z - o.z; val q = hypot(ox, oz) + 1e-4f
            val room = 0.80f + 0.18f * s.speed
            if (q < room && (o !== s.friend || q < 0.55f)) { val p = (1f - q / room) * 1.7f; gx += ox / q * p - oz / q * p * 0.5f; gz += oz / q * p + ox / q * p * 0.5f }
        }
        val e = mWrap(atan2(gz, gx) - s.heading)
        val rate = (1.5f + 1.1f * s.speed) * (if (s.lamb) 1.35f else 1f)
        val turn = mClamp(e * 3.2f, -rate, rate)
        s.heading = mWrap(s.heading + turn * dt)
        s.bend = mMix(s.bend, mClamp(turn * 0.13f, -0.30f, 0.30f), mClamp(dt * 4f))
        s.want = top * (1f - 0.72f * mStep(0.5f, 2.2f, abs(e))) * mMix(0.35f, 1f, mStep(0f, 0.7f, d - stop))
        return false
    }

    private fun think(s: MeadowSheep, dt: Float) {
        s.left -= dt
        s.reach = if (s.mind == MeadowMind.GRAZE) 1f else 0f
        if (s.mind != MeadowMind.WALK && s.mind != MeadowMind.RUN && s.mind != MeadowMind.COME && s.mind != MeadowMind.BUTT) s.bend *= 1f - mClamp(dt * 2f)
        when (s.mind) {
            MeadowMind.GRAZE -> {
                s.neckTo = -1.22f + 0.06f * sin(clock * 0.9f + s.id); s.nodTo = 0.32f + 0.07f * sin(clock * 6.5f + s.id * 1.7f)
                s.nextLook -= dt; if (s.nextLook < 0f) { s.nextLook = 1.2f + 2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.9f; s.step = if (s.rnd.nextFloat() < 0.6f) 0.8f else 0f }
                if (s.rnd.nextFloat() < dt * 0.2f) MeadowSound.play(Sfx.MUNCH, voice(s), 0.35f)
                s.step -= dt; s.want = if (s.step > 0f) 0.16f else 0f
                if (s.left < 0f) next(s)
            }
            MeadowMind.LOOK -> {
                s.want = 0f; s.neckTo = -0.12f; s.nodTo = -0.06f
                s.nextLook -= dt; if (s.nextLook < 0f) { s.nextLook = 1f + 1.6f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 1.7f }
                if (s.left < 0f) next(s)
            }
            MeadowMind.WALK -> { s.neckTo = -0.36f; s.nodTo = 0f; s.lookTo = 0f; if (steer(s, dt, 0.42f, 0.18f) || s.left < 0f) { s.mind = MeadowMind.GRAZE; s.left = 3f + 5f * s.rnd.nextFloat() } }
            MeadowMind.COME -> { s.neckTo = -0.16f; s.nodTo = 0f; s.lookTo = 0f; if (steer(s, dt, 1.25f, 0.16f) || s.left < 0f) { s.mind = MeadowMind.LOOK; s.left = 2.2f + 2f * s.rnd.nextFloat() } }
            MeadowMind.RUN -> {
                s.neckTo = -0.10f; s.nodTo = 0.02f; s.lookTo = 0f
                val f = s.friend
                val top = (if (s.lamb) 2.05f else 1.70f) * (if (fleeing) 2.30f else 1f)
                if (f == null) { if (steer(s, dt, top, 0.35f) || s.left < 0f) next(s) } else if (s.lead) {
                    if (steer(s, dt, top, 0.55f)) { if (--s.round <= 0) s.left = -1f else roam(s, 2.4f) }
                    if (s.left < 0f) { f.friend = null; f.mind = MeadowMind.LOOK; f.left = 1f; s.friend = null; s.mind = MeadowMind.HOP; s.hops = 2; s.pause = 0.1f; s.spin = 1.2f }
                } else {
                    s.tx = f.x - cos(f.heading) * 0.75f; s.tz = f.z - sin(f.heading) * 0.75f
                    steer(s, dt, top * 1.02f, 0.12f); if (s.left < 0f) { s.friend = null; next(s) }
                }
            }
            MeadowMind.HOP -> {
                s.want = 0.30f; s.neckTo = 0.02f; s.nodTo = -0.05f; s.lookTo = 0f
                if (s.y <= 0f && s.vy <= 0f) {
                    s.pause -= dt
                    if (s.pause < 0.10f) s.squash = max(s.squash, 0.7f)
                    if (s.pause <= 0f) { if (s.hops-- > 0) { MeadowSound.play(Sfx.HOP, voice(s), 0.45f); s.vy = 1.75f + 0.55f * s.rnd.nextFloat(); s.y = 0.001f; s.pause = 0.17f + 0.12f * s.rnd.nextFloat(); s.tiltTo = (s.rnd.nextFloat() - 0.4f) * 0.55f } else { s.spin = 0f; next(s) } }
                } else s.heading = mWrap(s.heading + s.spin * dt)
            }
            MeadowMind.BUTT -> {
                val f = s.friend
                if (f == null) { next(s); return }
                val dx = f.x - s.x; val dz = f.z - s.z; val d = hypot(dx, dz); val gap = 0.60f * (s.size + f.size)
                val e = mWrap(atan2(dz, dx) - s.heading)
                s.neckTo = -0.62f; s.nodTo = -0.42f; s.lookTo = mClamp(e, -0.5f, 0.5f)
                if (d > gap + 0.55f && s.step <= 0f) { s.tx = f.x; s.tz = f.z; steer(s, dt, 0.95f, 0.1f) } else {
                    s.heading = mWrap(s.heading + mClamp(e * 4f, -2.2f, 2.2f) * dt); s.bend *= 1f - mClamp(dt * 4f)
                    if (abs(e) < 0.35f) s.step += dt
                    // back off, wait, charge, bump
                    val c = s.step
                    s.want = if (c < 0.75f) (if (d < gap + 0.42f) -0.34f else 0f) else if (c < 1.05f) 0f else 1.15f
                    if (c >= 1.05f && d <= gap) {
                        MeadowSound.play(Sfx.BONK, 1f, 0.8f); s.speed = -0.55f; f.speed = -0.55f; s.squash = 1f; f.squash = 1f; s.neck -= 0.16f; f.neck -= 0.16f; s.step = 0.02f; f.step = 0.02f
                        s.round--; f.round = s.round
                        if (s.round <= 0) { s.left = -1f }
                    }
                    if (c > 3f) s.left = -1f
                }
                if (s.left < 0f) { f.friend = null; s.friend = null; f.mind = MeadowMind.LOOK; f.left = 1.2f; s.mind = if (s.lamb) MeadowMind.HOP else MeadowMind.LOOK; s.hops = 2; s.pause = 0.2f; s.left = 1.5f }
            }
        }
    }

    /** Two soft circles per sheep keep them from walking through each other. */
    private fun apart() {
        for (i in all.indices) for (j in i + 1 until all.size) {
            val a = all[i]; val b = all[j]
            for (p in intArrayOf(-1, 1)) for (q in intArrayOf(-1, 1)) {
                val ax = a.x + cos(a.heading) * 0.20f * p * a.size; val az = a.z + sin(a.heading) * 0.20f * p * a.size
                val bx = b.x + cos(b.heading) * 0.20f * q * b.size; val bz = b.z + sin(b.heading) * 0.20f * q * b.size
                val d = hypot(ax - bx, az - bz) + 1e-4f; val r = 0.225f * (a.size + b.size)
                if (d < r) { val k = (r - d) * 0.22f / d; a.x += (ax - bx) * k; a.z += (az - bz) * k; b.x -= (ax - bx) * k; b.z -= (az - bz) * k }
            }
        }
    }

    private fun move(s: MeadowSheep, dt: Float) {
        s.speed += mClamp(s.want - s.speed, -3.6f * dt, 2.6f * dt)
        s.x += cos(s.heading) * s.speed * dt; s.z += sin(s.heading) * s.speed * dt
        s.gait = mMix(s.gait, mStep(0.75f, 1.45f, s.speed), mClamp(dt * 5f))
        val stride = mMix(0.50f, 1.18f, s.gait) * s.size
        s.phase += s.speed * dt / stride
        if (playing && s.phase >= 1f && s.speed > 0.1f) MeadowSound.play(Sfx.STEP, voice(s), mClamp(s.speed * 0.2f, 0.08f, 0.35f))
        s.phase -= floor(s.phase)
        s.legs = mMix(s.legs, mClamp(abs(s.speed) / 0.30f), mClamp(dt * 7f))
        if (s.y > 0f || s.vy > 0f) { s.vy -= 9.0f * dt; s.y += s.vy * dt; if (s.y <= 0f) { s.y = 0f; s.vy = 0f; s.squash = 1f; s.tiltTo = 0f; if (playing) MeadowSound.play(Sfx.LAND, voice(s), 0.45f) } }
        s.squash *= exp(-dt * 7f)
        val k = mClamp(dt * 4.2f); val kk = mClamp(dt * 7f)
        s.neck = mMix(s.neck, s.neckTo, k); s.look = mMix(s.look, s.lookTo, mClamp(dt * 3f)); s.nod = mMix(s.nod, s.nodTo, kk); s.tilt = mMix(s.tilt, s.tiltTo, kk)
        // ears flick, the tail wiggles
        s.earNext -= dt
        if (s.earNext < 0f) { if (s.rnd.nextBoolean()) s.earL = 1f else s.earR = 1f; if (s.rnd.nextFloat() < 0.4f) s.wag = 1f; s.earNext = 0.9f + 3.2f * s.rnd.nextFloat() }
        s.earL *= exp(-dt * 3.4f); s.earR *= exp(-dt * 3.4f); s.wag *= exp(-dt * 1.1f)
    }

    private val t1 = FloatArray(12); private val t2 = FloatArray(12); private val rootM = FloatArray(12)

    private fun pose(s: MeadowSheep) {
        val b = s.bones; val g = s.gait; val p = s.phase * TAU; val w = s.legs * (1f - g)
        val air = mClamp(s.y * 5f)
        val breath = sin(clock * 2.1f + s.id * 1.3f)
        val bob = (0.010f * sin(p * 2f) * w + 0.052f * max(0f, sin(p + 0.6f)) * g * s.legs - 0.045f * s.squash) + 0.0025f * breath
        val c = cos(s.heading); val n = sin(s.heading); val z = s.size
        rootM[0] = c * z; rootM[1] = 0f; rootM[2] = -n * z; rootM[3] = s.x; rootM[4] = 0f; rootM[5] = z; rootM[6] = 0f; rootM[7] = s.y + bob * z; rootM[8] = n * z; rootM[9] = 0f; rootM[10] = c * z; rootM[11] = s.z
        // gallop rocking, and leaning into the turn
        MeadowRig.turn(t1, 0f, 0.42f, 0f, 0f, 0.115f * sin(p) * g * s.legs + s.tilt * air - 0.05f * s.reach, -s.bend * 0.45f * g + 0.030f * sin(p) * w)
        MeadowRig.mul(rootM, 0, t1, 0, t2, 0)
        System.arraycopy(t2, 0, rootM, 0, 12)
        val sway = 0.050f * sin(p) * w
        MeadowRig.turn(t1, 0f, 0.52f, 0f, -s.bend * 0.85f - sway, -0.055f * sin(p + 0.9f) * g * s.legs, 0f); MeadowRig.mul(rootM, 0, t1, 0, b, B_REAR * 12)
        MeadowRig.turn(t1, 0f, 0.52f, 0f, s.bend * 0.85f + sway, 0.055f * sin(p + 0.9f) * g * s.legs, 0f); MeadowRig.mul(rootM, 0, t1, 0, b, B_FRONT * 12)
        val drop = s.neck + 0.035f * sin(p * 2f + 0.5f) * w - 0.12f * sin(p) * g * s.legs
        MeadowRig.turn(t1, 0.27f, 0.60f, 0f, s.look * 0.55f + s.bend * 0.6f, drop, 0f); MeadowRig.mul(b, B_FRONT * 12, t1, 0, b, B_NECK * 12)
        // the head stays roughly level while the neck goes down
        MeadowRig.turn(t1, 0.45f, 0.755f, 0f, s.look * 0.55f, -drop * 0.42f + s.nod - 0.10f, s.look * 0.10f); MeadowRig.mul(b, B_NECK * 12, t1, 0, b, B_HEAD * 12)
        for (e in 0..1) {
            val q = if (e == 0) s.earL else s.earR; val side = if (e == 0) -1f else 1f
            MeadowRig.turn(t1, 0.452f, 0.800f, side * 0.062f, side * (-0.12f + 0.55f * q * sin(clock * 24f)) - side * 0.5f * g * s.legs, 0f, side * (0.10f - 0.30f * q + 0.35f * air)); MeadowRig.mul(b, B_HEAD * 12, t1, 0, b, (B_EAR + e) * 12)
        }
        MeadowRig.turn(t1, -0.42f, 0.61f, 0f, 0.55f * s.wag * sin(clock * 21f) + 0.06f * sin(clock * 1.7f + s.id), -0.55f * (g * s.legs + air), 0f); MeadowRig.mul(b, 0, t1, 0, b, B_TAIL * 12)
        for (l in 0..3) {                                        // front left, front right, hind left, hind right
            val hind = l > 1; val side = if (l % 2 == 0) -1f else 1f
            val walkAt = when (l) { 0 -> 0.25f; 1 -> 0.75f; 2 -> 0f; else -> 0.5f }
            val runAt = when (l) { 0 -> 0.02f; 1 -> 0.10f; 2 -> 0.52f; else -> 0.60f }
            var q = s.phase + mMix(walkAt, runAt, if (g > 0.5f) 1f else 0f); q -= floor(q)
            val duty = mMix(0.62f, 0.38f, g); val amp = mMix(0.30f, 0.74f, g)
            var a: Float; var lift: Float
            if (q < duty) { a = amp * (1f - 2f * q / duty); lift = 0f } else { val u = (q - duty) / (1f - duty); a = amp * (-1f + 2f * u * u * (3f - 2f * u)); lift = sin(u * PI.toFloat()) }
            a *= s.legs; lift *= s.legs
            // in the air: legs stretched, stiff like a lamb's
            a = mMix(a, if (hind) -0.38f else 0.40f, air * (if (g > 0.4f) 0.3f else 1f)); lift = mMix(lift, 0.25f, air)
            val crouch = 0.45f * s.squash
            val fold = lift * mMix(0.75f, 1.30f, g) + crouch
            val hx = if (hind) -0.290f else 0.215f; val kx = if (hind) -0.325f else 0.222f; val ky = if (hind) 0.27f else 0.25f
            MeadowRig.turn(t1, hx, 0.46f, side * 0.09f, 0f, a + (if (hind) -fold * 0.35f else fold * 0.45f), 0f); MeadowRig.mul(b, (if (hind) B_REAR else B_FRONT) * 12, t1, 0, b, (B_LEG + l * 2) * 12)
            MeadowRig.turn(t1, kx, ky, side * 0.095f, 0f, if (hind) fold * 0.8f else -fold, 0f); MeadowRig.mul(b, (B_LEG + l * 2) * 12, t1, 0, b, (B_LEG + l * 2 + 1) * 12)
        }
    }
}

// ---------------------------------------------------------------- light and surfaces

private const val LIGHT = """#version 300 es
precision highp float;
precision highp sampler2DShadow;
precision mediump sampler3D;
uniform mat4 uSunVP;
uniform vec3 uSun, uEye;
uniform sampler2DShadow uFlockShade, uGrassShade;
uniform float uTexel;
const vec3 SUN = vec3(3.55, 2.85, 1.72);
const vec3 SKY = vec3(0.30, 0.46, 0.58);
const vec3 LAWN = vec3(0.13, 0.26, 0.05);
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
vec3 inSun(vec3 p) { vec4 q = uSunVP * vec4(p, 1.0); return q.xyz * 0.5 + 0.5; }
float soft(sampler2DShadow m, vec3 q, float r, float bias) {
  float e = r * uTexel; q.z -= bias;
  return 0.25 * (texture(m, q + vec3(-0.9, -0.4, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(0.4, -0.9, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(0.9, 0.4, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(-0.4, 0.9, 0.0) * vec3(e, e, 1.0)));
}
vec3 film(vec3 c) { c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)); }
"""

private const val GRASS_MOVE = """
uniform float uTime;
uniform vec4 uBody[16];
uniform int uBodies;
vec3 sway(vec3 p, float t) {
  // Just a light breeze in the grass; most movement comes from the sheep.
  float gust = 0.5 + 0.5 * sin(p.x * 0.55 - p.z * 0.35 - uTime * 0.75 + 1.6 * sin(p.z * 0.31 + uTime * 0.17));
  float b = t * t * p.y;
  p.x += b * (0.012 + 0.070 * gust) * (0.55 + 0.45 * sin(uTime * 1.9 + p.x * 3.1 + p.z * 2.3));
  p.z += b * (0.006 + 0.040 * gust) * sin(uTime * 1.5 + p.x * 2.2 - p.z * 3.7);
  p.y -= b * 0.022 * gust;
  // hooves and bodies press it down and to the side
  for (int i = 0; i < uBodies; i++) {
    vec4 s = uBody[i];
    vec2 d = p.xz - s.xy; float l = length(d) + 1e-4; float k = (1.0 - smoothstep(s.z * 0.35, s.z, l)) * s.w;
    p.xz += d / l * k * 0.11 * t; p.y *= 1.0 - 0.66 * k;
  }
  return p;
}
"""

private val GrassV = LIGHT + GRASS_MOVE + """
layout(location = 0) in vec4 aPos; layout(location = 1) in vec4 aNor;
uniform mat4 uVP;
out vec3 vP, vN; out vec3 vK; out float vPatchy;
void main() {
  vec3 p = vec3(aPos.x * 12.0, aPos.y, aPos.z * 12.0); float t = aPos.w;
  float tall = smoothstep(0.02, 0.24, p.y);
  p = sway(p, t);
  vP = p; vN = aNor.xyz; vK = vec3(t, aNor.w, tall);
  vPatchy = vnoise(p.xz * 0.9 + 3.0);
  gl_Position = uVP * vec4(p, 1.0);
}
"""

private val GrassF = LIGHT + """
in vec3 vP, vN; in vec3 vK; in float vPatchy;
out vec4 o;
void main() {
  float t = vK.x, h = vK.y;
  vec3 V = normalize(uEye - vP), N = normalize(vN);
  if (dot(N, V) < 0.0) N = -N;
  float patchy = vPatchy;
  vec3 low = vec3(0.012, 0.050, 0.008), mid = vec3(0.070, 0.230, 0.018), top = vec3(0.180, 0.400, 0.036);
  vec3 a = mix(mix(low, mid, smoothstep(0.0, 0.5, t)), top, smoothstep(0.35, 1.0, t));
  a = mix(a, a * vec3(1.55, 1.12, 0.62), smoothstep(0.55, 1.0, h) * 0.75);
  a = mix(a, a * vec3(0.55, 0.82, 0.90), smoothstep(0.45, 0.0, h) * 0.65);
  a *= mix(0.80, 1.18, patchy);
  float open = mix(0.10, 1.0, smoothstep(0.0, 0.135, vP.y));
  vec3 q = inSun(vP);
  float s = soft(uFlockShade, q, 1.5, 0.0012) * mix(0.16, 1.0, soft(uGrassShade, q, 1.2, 0.0016));
  float nl = dot(N, uSun);
  float front = max(nl, 0.0), through = max(-nl, 0.0);
  vec3 H = normalize(uSun + V);
  float gloss = pow(max(dot(N, H), 0.0), 26.0) * 0.16 * t;
  vec3 c = a * (SUN * s * (front * 0.92 + 0.10) + (SKY * open * (0.55 + 0.45 * N.y) + LAWN * open * 0.30) * mix(0.50, 1.0, s));
  c += a * vec3(1.30, 1.18, 0.35) * SUN * through * s * 0.95;
  c += SUN * gloss * s;
  o = vec4(film(c), 1.0);
}
"""

private val GroundV = LIGHT + """
layout(location = 0) in vec2 aPos;
uniform mat4 uVP; out vec3 vP;
void main() { vP = vec3(aPos.x * 14.0, 0.0, aPos.y * 18.0); gl_Position = uVP * vec4(vP, 1.0); }
"""
private val GroundF = LIGHT + """
in vec3 vP; out vec4 o;
void main() {
  vec2 p = vP.xz;
  float n = vnoise(p * 9.0) * 0.5 + vnoise(p * 27.0) * 0.3 + vnoise(p * 81.0) * 0.2;
  vec3 a = mix(vec3(0.008, 0.022, 0.005), vec3(0.030, 0.082, 0.012), n);
  vec3 q = inSun(vP);
  float s = soft(uFlockShade, q, 1.6, 0.0012) * mix(0.18, 1.0, soft(uGrassShade, q, 1.4, 0.0016));
  o = vec4(film(a * (SUN * s * uSun.y * 1.2 + SKY * 0.34)), 1.0);
}
"""

private const val SKIN = """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in float aFur;
layout(location = 3) in uvec4 aBone; layout(location = 4) in vec4 aWeight;
uniform vec4 uBones[45];
void skin(vec3 p, vec3 n, out vec3 P, out vec3 N) {
  vec4 a = vec4(0.0), b = vec4(0.0), c = vec4(0.0);
  for (int i = 0; i < 4; i++) { int k = int(aBone[i]) * 3; float w = aWeight[i]; a += uBones[k] * w; b += uBones[k + 1] * w; c += uBones[k + 2] * w; }
  vec4 q = vec4(p, 1.0); P = vec3(dot(a, q), dot(b, q), dot(c, q)); N = normalize(vec3(dot(a.xyz, n), dot(b.xyz, n), dot(c.xyz, n)));
}
"""

private val SheepV = LIGHT + SKIN + """
uniform mat4 uVP; uniform float uShell;
out vec3 vP, vN, vR, vM; out float vF;
void main() {
  // the tips of the wool hang a little
  vec3 g = normalize(aNor + vec3(-0.25, -0.35, 0.0) * uShell * uShell);
  skin(aPos + g * uShell * aFur * 0.026, aNor, vP, vN);
  vR = aPos; vM = aNor; vF = aFur;
  gl_Position = uVP * vec4(vP, 1.0);
}
"""

private val SheepF = LIGHT + """
in vec3 vP, vN, vR, vM; in float vF;
uniform float uShell, uTint;
uniform sampler3D uWool;
out vec4 o;
void main() {
  float woolly = smoothstep(0.25, 0.8, vF);
  vec3 u = vR * 3.3 + vec3(uTint * 0.37);
  vec4 w1 = texture(uWool, u), w2 = texture(uWool, u * 2.3 + 0.31), w3 = texture(uWool, u * 5.1 + 0.77);
  float curl = w1.r * 0.42 + w2.r * 0.38 + w3.g * 0.20;
  float cover = 1.0;
  if (uShell > 0.0) {
    float len = mix(0.75, curl * 1.5, 0.80);
    cover = smoothstep(uShell * 0.96, uShell * 0.96 - 0.16, len - 0.16 + 0.10 * (w3.r - 0.5));
    cover = clamp((len - uShell * 0.92) * 5.0 + 0.35, 0.0, 1.0);
    if (cover < 0.10 || vF < 0.05) discard;
  }
  // curls bend the light
  float e = 0.05;
  vec3 g = vec3(texture(uWool, u + vec3(e, 0, 0)).r, texture(uWool, u + vec3(0, e, 0)).r, texture(uWool, u + vec3(0, 0, e)).r) - w1.r;
  vec3 g2 = vec3(texture(uWool, u * 2.3 + 0.31 + vec3(e, 0, 0)).r, texture(uWool, u * 2.3 + 0.31 + vec3(0, e, 0)).r, texture(uWool, u * 2.3 + 0.31 + vec3(0, 0, e)).r) - w2.r;
  vec3 N = normalize(vN), V = normalize(uEye - vP);
  vec3 nb = normalize(N - (g * 0.75 + g2 * 0.55) * woolly);

  vec3 a = mix(vec3(0.68, 0.625, 0.55), vec3(0.745, 0.705, 0.63), woolly);
  a *= mix(1.0, mix(0.66, 1.05, smoothstep(0.15, 0.75, curl)), woolly);
  a *= mix(0.72, 1.0, smoothstep(0.05, 0.45, vR.y));                                   // the legs are a little dirty
  float hoof = 1.0 - smoothstep(0.038, 0.050, vR.y); a = mix(a, vec3(0.055, 0.045, 0.040), hoof);
  // face: pink nose and inner ears, dark eyes
  float z = abs(vR.z);
  float nose = smoothstep(0.662, 0.690, vR.x + (0.70 - vR.y) * 0.15); a = mix(a, vec3(0.50, 0.30, 0.27), nose * 0.75);
  a = mix(a, vec3(0.10, 0.06, 0.05), 1.0 - smoothstep(0.006, 0.010, length(vec3(vR.x - 0.688, vR.y - 0.703, z - 0.016))));
  float mouth = 1.0 - smoothstep(0.002, 0.005, abs(vR.y - 0.677 - (vR.x - 0.68) * 0.25)); a = mix(a, vec3(0.30, 0.19, 0.17), mouth * step(0.625, vR.x) * 0.7);
  float ear = smoothstep(0.095, 0.125, z) * step(0.72, vR.y) * step(vR.x, 0.52); a = mix(a, vec3(0.74, 0.50, 0.44), ear * smoothstep(0.1, 0.7, vM.x + 0.3) * 0.55);
  float eye = 1.0 - smoothstep(0.0125, 0.0155, length(vec3(vR.x - 0.553, vR.y - 0.790, z - 0.058)));
  a = mix(a, vec3(0.012, 0.010, 0.009), eye);

  vec3 q = inSun(vP + N * 0.012);
  float s = soft(uFlockShade, q, 1.7, 0.0030);
  float grassy = mix(soft(uGrassShade, q, 1.7, 0.0018), 1.0, smoothstep(0.16, 0.34, vP.y));
  s *= mix(0.25, 1.0, grassy);
  float nl = dot(nb, uSun), soaked = dot(N, uSun);
  float wrap = mix(max(nl, 0.0), clamp((nl + 0.28) / 1.28, 0.0, 1.0), 0.55);
  float ao = mix(0.34, 1.0, smoothstep(-0.95, 0.45, N.y)) * mix(0.42, 1.0, smoothstep(0.0, 0.30, vP.y));
  ao *= mix(1.0, mix(0.62, 1.0, max(uShell, w1.b * 0.7)), woolly);
  float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6);
  vec3 c = a * (SUN * 0.74 * wrap * s * mix(1.0, ao, 0.35) + mix(LAWN * 1.15, SKY * 0.92, 0.5 + 0.5 * nb.y) * ao);
  c += vec3(1.0, 0.86, 0.66) * a * SUN * rim * s * clamp(soaked + 0.65, 0.0, 1.0) * 0.30 * woolly;       // light caught in the fluff
  c += SUN * eye * pow(max(dot(reflect(-uSun, N), V), 0.0), 40.0) * 1.2;
  o = vec4(film(c), cover);
}
"""

private val SheepShadeV = LIGHT + SKIN + "void main() { vec3 P, N; skin(aPos + aNor * aFur * 0.014, aNor, P, N); gl_Position = uSunVP * vec4(P, 1.0); }"
private val GrassShadeV = LIGHT + "layout(location = 0) in vec4 aPos; void main() { gl_Position = uSunVP * vec4(aPos.x * 12.0, aPos.y, aPos.z * 12.0, 1.0); }"
private const val ShadeF = "#version 300 es\nprecision mediump float; void main() {}"

private const val AirV = "#version 300 es\nlayout(location = 0) in vec2 aPos; out vec2 v; void main() { v = aPos; gl_Position = vec4(aPos, 0.0, 1.0); }"
/** Warm haze from the sun side, slow cloud shadow, darker corners. Full screen gets soft dappled leaf shade top and bottom. */
private const val AirF = """#version 300 es
precision highp float;
in vec2 v; uniform float uTime, uFade, uFull, uAspect; out vec4 o;
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) {
  float s = 0.0, a = 0.5;
  for (int i = 0; i < 3; i++) { s += a * vnoise(p); p = mat2(1.6, 1.2, -1.2, 1.6) * p + 5.1; a *= 0.5; }
  return s / 0.875;
}
float dapple(vec2 p) {
  // Large out-of-focus canopy shapes with soft edges, like sunlight through leaves.
  vec2 q = p * vec2(1.75, 1.50);
  vec2 w = vec2(fbm(q * 0.55 + vec2(0.0, 1.7)), fbm(q * 0.55 + vec2(4.2, 0.6))) - 0.5;
  float broad = fbm(q + 1.45 * w + vec2(1.2, 0.4));
  float fine = vnoise(p * vec2(5.4, 4.8) + 1.4 * w + vec2(2.1, 3.4));
  return smoothstep(0.30, 0.72, broad * 0.84 + fine * 0.16);
}
float leaves(vec2 p) {
  float m = 0.0;
  for (int i = 0; i < 11; i++) {
    float f = float(i), h = hash(vec2(f, 3.7)), k = hash(vec2(f, 9.1));
    vec2 d = p - vec2((f / 10.0 * 2.0 - 1.0) * uAspect * 1.1, 1.04 - 0.34 * k);
    float a = h * 3.14 + 0.09 * sin(uTime * 0.55 + f);
    d = mat2(cos(a), -sin(a), sin(a), cos(a)) * d;
    float l = 1.0 - smoothstep(0.45, 1.45, length(d / (vec2(0.20, 0.085) * (0.8 + 0.6 * h))));
    m = 1.0 - (1.0 - m) * (1.0 - l * 0.8);
  }
  return m;
}
void main() {
  float sun = exp(-length((v - vec2(1.05, 1.15)) * vec2(0.62, 0.50)) * 1.55);
  float beam = 0.86 + 0.14 * sin(atan(v.y - 1.5, v.x - 1.4) * 22.0 + uTime * 0.07);
  float dark = smoothstep(0.75, 1.75, length(v * vec2(0.92, 0.85))) * 0.42;
  float warm = sun * 0.34 * beam;
  float a = warm + dark - warm * dark;
  vec3 col = mix(vec3(0.0, 0.03, 0.01), vec3(1.0, 0.88, 0.58), warm / max(a, 1e-3));
  if (uFull > 0.0) {
    vec2 p = vec2(v.x * uAspect, v.y);
    float top = smoothstep(0.24, 1.04, v.y), bottom = smoothstep(0.24, 1.04, -v.y);
    float band = max(top, bottom);
    if (band > 0.001) {
      float edge = max(smoothstep(0.52, 1.05, v.y), smoothstep(0.52, 1.05, -v.y));
      float leaf = leaves(v.y >= 0.0 ? p : vec2(-p.x, -p.y));
      float shadow = clamp(band * (0.24 + 0.50 * leaf) + edge * 0.18, 0.0, 0.74) * uFull;
      float shadeA = a * (1.0 - shadow) + shadow;
      col = (col * a * (1.0 - shadow) + vec3(0.012, 0.028, 0.010) * shadow) / max(shadeA, 1e-4);
      a = shadeA;
    }
  }
  o = vec4(col, a);
}
"""

private class MeadowProgram(v: String, f: String) {
    val id: Int = GL.glCreateProgram()
    private val at = HashMap<String, Int>()
    init {
        for ((type, src) in listOf(GL.GL_VERTEX_SHADER to v, GL.GL_FRAGMENT_SHADER to f)) {
            val s = GL.glCreateShader(type); GL.glShaderSource(s, src); GL.glCompileShader(s)
            val ok = IntArray(1); GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "Meadow shader: " + GL.glGetShaderInfoLog(s) }
            GL.glAttachShader(id, s)
        }
        GL.glLinkProgram(id)
        val ok = IntArray(1); GL.glGetProgramiv(id, GL.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "Meadow program: " + GL.glGetProgramInfoLog(id) }
    }
    operator fun get(name: String) = at.getOrPut(name) { GL.glGetUniformLocation(id, name) }
}

// ---------------------------------------------------------------- the camera

private const val PITCH = 1.17f            // looking down, almost from straight above
private const val VIEW = 0.40f             // horizontal field of view, radians

/** Shows [width] metres of meadow around ([x], [z]). [lift] moves that point up (+) or down (-) the picture, in half heights. */
private class MeadowCamera {
    val vp = FloatArray(16); val eye = FloatArray(3)
    private var aspect = 1f; private var lift = 0f; private var sx = 1f
    private val view = FloatArray(16); private val proj = FloatArray(16)

    fun set(x: Float, z: Float, width: Float, w: Int, h: Int, lift: Float) {
        this.lift = lift; aspect = w / h.toFloat()
        val d = width / 2f / tan(VIEW / 2f)
        val c = cos(PITCH); val s = sin(PITCH)
        eye[0] = x; eye[1] = 0.25f + d * s; eye[2] = z + d * c
        // right = x, up = (0, c, -s), back = (0, s, c)
        view.fill(0f); view[0] = 1f; view[5] = c; view[9] = -s; view[6] = s; view[10] = c; view[15] = 1f
        view[12] = -eye[0]; view[13] = -(c * eye[1] - s * eye[2]); view[14] = -(s * eye[1] + c * eye[2])
        sx = 1f / tan(VIEW / 2f)
        val near = d * 0.35f; val far = d * 2.6f
        proj.fill(0f); proj[0] = sx; proj[5] = sx * aspect; proj[9] = -lift; proj[10] = -(far + near) / (far - near); proj[11] = -1f; proj[14] = -2f * far * near / (far - near)
        mat4Mul(proj, view, vp)
    }

    /** Where a point of the picture (-1..1, y up) meets the ground at [y]. */
    fun ground(nx: Float, ny: Float, y: Float, out: FloatArray) {
        val vx = nx / sx; val vy = (ny - lift) / (sx * aspect); val c = cos(PITCH); val s = sin(PITCH)
        val dx = vx; val dy = vy * c - s; val dz = -vy * s - c
        val t = (y - eye[1]) / dy
        out[0] = eye[0] + dx * t; out[1] = eye[2] + dz * t
    }

    fun sees(x0: Float, x1: Float, z0: Float, z1: Float): Boolean {
        val out = IntArray(4)
        for (i in 0..7) {
            val x = if (i and 1 == 0) x0 else x1; val y = if (i and 2 == 0) 0f else 0.4f; val z = if (i and 4 == 0) z0 else z1
            val cx = vp[0] * x + vp[4] * y + vp[8] * z + vp[12]; val cy = vp[1] * x + vp[5] * y + vp[9] * z + vp[13]; val cw = vp[3] * x + vp[7] * y + vp[11] * z + vp[15]
            if (cx < -cw) out[0]++; if (cx > cw) out[1]++; if (cy < -cw) out[2]++; if (cy > cw) out[3]++
        }
        return out.none { it == 8 }
    }
}

// ---------------------------------------------------------------- drawing it

private const val SHELLS = 4

/** Draws the meadow. All calls come from one GL thread. [full] = the full-screen version, where they play. */
private class MeadowRenderer(private val parts: MeadowParts, private val full: Boolean) {
    val flock = MeadowFlock().also { it.play(full) }
    val camera = MeadowCamera()
    val touches = ConcurrentLinkedQueue<FloatArray>()     // picture coordinates, -1..1
    @Volatile var onTouch: ((Boolean) -> Unit)? = null
    /** Full screen starts exactly where the cover is: the cover's height as a part of the screen. */
    @Volatile var coverPart = 0.6f
    /** Set while the session closes: the flock runs off screen. */
    @Volatile var flee = false
    var target = 0                                        // framebuffer to draw into

    private var w = 1; private var h = 1; private var time = 0f; private var arrive = 0f
    private lateinit var grass: MeadowProgram; private lateinit var ground: MeadowProgram; private lateinit var sheep: MeadowProgram; private lateinit var air: MeadowProgram
    private lateinit var sheepShade: MeadowProgram; private lateinit var grassShade: MeadowProgram
    private var quad = 0; private var sheepVao = 0; private val lawnVao = IntArray(FIELD_X * FIELD_Z)
    private var wool = 0; private var flockMap = 0; private var flockFbo = 0; private var grassMap = 0; private var grassFbo = 0
    private val map = if (full) 1536 else 1024
    private val sunVP = FloatArray(16); private val sun = FloatArray(3)
    private val body = FloatArray(16 * 4); private val activeBody = FloatArray(16 * 4); private val spot = FloatArray(2)

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }

    fun create() {
        grass = MeadowProgram(GrassV, GrassF); ground = MeadowProgram(GroundV, GroundF); sheep = MeadowProgram(SheepV, SheepF); air = MeadowProgram(AirV, AirF)
        sheepShade = MeadowProgram(SheepShadeV, ShadeF); grassShade = MeadowProgram(GrassShadeV, ShadeF)
        val q = direct(32); floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f).forEach { q.putFloat(it) }; q.at(0)
        quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, 32, q, GL.GL_STATIC_DRAW)
        GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 8, 0)

        val m = parts.sheep
        sheepVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(sheepVao)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, m.vertices.capacity(), m.vertices.duplicate().at(0), GL.GL_STATIC_DRAW)
        GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, m.indices.capacity(), m.indices.duplicate().at(0), GL.GL_STATIC_DRAW)
        for (i in 0..4) GL.glEnableVertexAttribArray(i)
        GL.glVertexAttribPointer(0, 3, GL.GL_FLOAT, false, m.stride, 0); GL.glVertexAttribPointer(1, 3, GL.GL_FLOAT, false, m.stride, 12); GL.glVertexAttribPointer(2, 1, GL.GL_FLOAT, false, m.stride, 24)
        GL.glVertexAttribIPointer(3, 4, GL.GL_UNSIGNED_BYTE, m.stride, 28); GL.glVertexAttribPointer(4, 4, GL.GL_UNSIGNED_BYTE, true, m.stride, 32)

        val l = parts.lawn
        val vb = gen(GL::glGenBuffers); GL.glBindVertexArray(0); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vb); GL.glBufferData(GL.GL_ARRAY_BUFFER, l.vertices.capacity(), l.vertices.duplicate().at(0), GL.GL_STATIC_DRAW)
        val ib = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, ib); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, l.indices.capacity(), l.indices.duplicate().at(0), GL.GL_STATIC_DRAW)
        for (c in lawnVao.indices) {
            lawnVao[c] = gen(GL::glGenVertexArrays); GL.glBindVertexArray(lawnVao[c])
            GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vb); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, ib)
            GL.glEnableVertexAttribArray(0); GL.glEnableVertexAttribArray(1)
            GL.glVertexAttribPointer(0, 4, GL.GL_SHORT, true, GRASS_STRIDE, c * l.chunkBytes); GL.glVertexAttribPointer(1, 4, GL.GL_BYTE, true, GRASS_STRIDE, c * l.chunkBytes + 8)
        }
        GL.glBindVertexArray(0)

        wool = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + 2); GL.glBindTexture(GL.GL_TEXTURE_3D, wool)
        GL.glTexStorage3D(GL.GL_TEXTURE_3D, 5, GL.GL_RGBA8, WOOL, WOOL, WOOL); GL.glTexSubImage3D(GL.GL_TEXTURE_3D, 0, 0, 0, 0, WOOL, WOOL, WOOL, GL.GL_RGBA, GL.GL_UNSIGNED_BYTE, parts.wool.duplicate().at(0))
        GL.glGenerateMipmap(GL.GL_TEXTURE_3D)
        GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        for (d in intArrayOf(GL.GL_TEXTURE_WRAP_S, GL.GL_TEXTURE_WRAP_T, GL.GL_TEXTURE_WRAP_R)) GL.glTexParameteri(GL.GL_TEXTURE_3D, d, GL.GL_REPEAT)

        shade(0).let { flockMap = it.first; flockFbo = it.second }
        shade(1).let { grassMap = it.first; grassFbo = it.second }
        aimSun()
        // the grass shades itself; that never changes, so it is drawn once
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, grassFbo); GL.glViewport(0, 0, map, map); GL.glDepthMask(true); GL.glEnable(GL.GL_DEPTH_TEST); GL.glDisable(GL.GL_CULL_FACE); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(grassShade.id); GL.glUniformMatrix4fv(grassShade["uSunVP"], 1, false, sunVP, 0)
        for (c in lawnVao) { GL.glBindVertexArray(c); GL.glDrawElements(GL.GL_TRIANGLES, l.indexCount, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glBindVertexArray(0)
    }

    private fun shade(unit: Int): Pair<Int, Int> {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + unit); GL.glBindTexture(GL.GL_TEXTURE_2D, t)
        GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_DEPTH_COMPONENT24, map, map)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_MODE, GL.GL_COMPARE_REF_TO_TEXTURE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_FUNC, GL.GL_LEQUAL)
        val f = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, f)
        GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, t, 0)
        GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0); GL.glReadBuffer(GL.GL_NONE)
        return t to f
    }

    /** Low sun from the top right, like in the picture. The box around the meadow is fitted as tightly as it goes. */
    private fun aimSun() {
        val sx = 0.545f; val sy = 0.43f; val sz = -0.815f; val l = sqrt(sx * sx + sy * sy + sz * sz)
        sun[0] = sx / l; sun[1] = sy / l; sun[2] = sz / l
        // axes: r across, u up, d towards the sun
        val rl = hypot(sun[0], sun[2]); val r = floatArrayOf(-sun[2] / rl, 0f, sun[0] / rl)
        val u = floatArrayOf(sun[1] * r[2] - sun[2] * r[1], sun[2] * r[0] - sun[0] * r[2], sun[0] * r[1] - sun[1] * r[0])
        val x0 = if (full) -3.7f else -2.6f; val x1 = if (full) 3.7f else 2.6f; val z0 = if (full) -8.6f else -3.6f; val z1 = if (full) 7.6f else 4.4f
        val lo = floatArrayOf(99f, 99f, 99f); val hi = floatArrayOf(-99f, -99f, -99f); val ax = arrayOf(r, u, sun)
        for (i in 0..7) for (k in 0..2) {
            val v = (if (i and 1 == 0) x0 else x1) * ax[k][0] + (if (i and 2 == 0) 0f else 1.0f) * ax[k][1] + (if (i and 4 == 0) z0 else z1) * ax[k][2]
            lo[k] = min(lo[k], v); hi[k] = max(hi[k], v)
        }
        for (k in 0..2) {
            val s = 2f / (hi[k] - lo[k]) * (if (k == 2) -1f else 1f); val t = -(hi[k] + lo[k]) / (hi[k] - lo[k]) * (if (k == 2) -1f else 1f)
            sunVP[k] = ax[k][0] * s; sunVP[4 + k] = ax[k][1] * s; sunVP[8 + k] = ax[k][2] * s; sunVP[12 + k] = t
        }
        sunVP[3] = 0f; sunVP[7] = 0f; sunVP[11] = 0f; sunVP[15] = 1f
    }

    fun size(width: Int, height: Int) { w = max(1, width); h = max(1, height) }

    private fun aim() {
        if (!full) { camera.set(-0.10f, 0.42f, 3.25f, w, h, 0f); return }
        // from the cover's view up and back, until the whole flock fits; then still
        val e = mStep(0f, 1f, mStep(0.15f, 3.4f, arrive))
        camera.set(
            mMix(-0.10f, 0f, e), mMix(0.42f, 0.10f, e),
            mMix(3.25f, 4.65f, e), w, h, mMix(1f - coverPart, 0f, e),
        )
    }

    private fun light(p: MeadowProgram) {
        GL.glUseProgram(p.id)
        GL.glUniformMatrix4fv(p["uVP"], 1, false, camera.vp, 0); GL.glUniformMatrix4fv(p["uSunVP"], 1, false, sunVP, 0)
        GL.glUniform3f(p["uSun"], sun[0], sun[1], sun[2]); GL.glUniform3f(p["uEye"], camera.eye[0], camera.eye[1], camera.eye[2])
        GL.glUniform1i(p["uFlockShade"], 0); GL.glUniform1i(p["uGrassShade"], 1); GL.glUniform1f(p["uTexel"], 1f / map)
    }

    fun frame(dt: Float) {
        time += dt; if (full) arrive += dt
        if (flee) flock.flee()
        aim()
        while (true) {
            val t = touches.poll() ?: break
            camera.ground(t[0], t[1], 0.35f, spot); onTouch?.invoke(flock.touch(spot[0], spot[1]))
        }
        flock.step(dt)

        // shadows of the flock
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, flockFbo); GL.glViewport(0, 0, map, map)
        GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE)
        GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(sheepShade.id); GL.glUniformMatrix4fv(sheepShade["uSunVP"], 1, false, sunVP, 0)
        GL.glBindVertexArray(sheepVao)
        for (i in 0 until flock.seen) { GL.glUniform4fv(sheepShade["uBones"], BONES * 3, flock.all[i].bones, 0); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }

        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h)
        GL.glColorMask(true, true, true, true); GL.glClearColor(0.05f, 0.12f, 0.03f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, flockMap); GL.glActiveTexture(GL.GL_TEXTURE0 + 1); GL.glBindTexture(GL.GL_TEXTURE_2D, grassMap); GL.glActiveTexture(GL.GL_TEXTURE0 + 2); GL.glBindTexture(GL.GL_TEXTURE_3D, wool)

        // sheep first: they hide the grass behind them, which saves work
        GL.glEnable(GL.GL_CULL_FACE)
        light(sheep); GL.glUniform1i(sheep["uWool"], 2)
        GL.glBindVertexArray(sheepVao); GL.glUniform1f(sheep["uShell"], 0f)
        for (i in 0 until flock.seen) { fleece(i); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glDisable(GL.GL_CULL_FACE)

        // grass
        light(grass); GL.glUniform1f(grass["uTime"], time)
        var n = 0
        for (i in 0 until flock.seen) {
            val s = flock.all[i]; val k = 1f - 0.8f * mClamp(s.y * 4f)
            for (e in intArrayOf(-1, 1)) { val o = 0.22f * e * s.size; body[n * 4] = s.x + cos(s.heading) * o; body[n * 4 + 1] = s.z + sin(s.heading) * o; body[n * 4 + 2] = 0.30f * s.size; body[n * 4 + 3] = k; n++ }
        }
        val blades = parts.lawn.indexCount / 15 * 16 / 20 * 15
        for (c in lawnVao.indices) {
            val x = FIELD_LEFT + (c % FIELD_X) * CHUNK; val z = FIELD_TOP + (c / FIELD_X) * CHUNK
            if (!camera.sees(x - 0.3f, x + CHUNK + 0.3f, z - 0.3f, z + CHUNK + 0.3f)) continue
            // Only upload bodies whose press radius reaches this chunk; far chunks skip the vertex loop.
            var near = 0
            for (i in 0 until n) {
                val o = i * 4
                val bx = body[o]; val bz = body[o + 1]; val r = body[o + 2] + 0.02f
                if (bx + r < x || bx - r > x + CHUNK || bz + r < z || bz - r > z + CHUNK) continue
                System.arraycopy(body, o, activeBody, near * 4, 4); near++
            }
            if (near > 0) GL.glUniform4fv(grass["uBody"], near, activeBody, 0)
            GL.glUniform1i(grass["uBodies"], near)
            GL.glBindVertexArray(lawnVao[c]); GL.glDrawElements(GL.GL_TRIANGLES, blades, GL.GL_UNSIGNED_SHORT, 0)
        }
        light(ground); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)

        // wool: the same skin again and again, a little further out each time
        GL.glColorMask(true, true, true, false); GL.glEnable(GL.GL_CULL_FACE); GL.glEnable(GL.GL_SAMPLE_ALPHA_TO_COVERAGE)
        light(sheep); GL.glBindVertexArray(sheepVao)
        val shells = SHELLS
        for (i in 0 until flock.seen) {
            fleece(i)
            for (l in 1..shells) { GL.glUniform1f(sheep["uShell"], l / shells.toFloat()); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }
        }
        GL.glDisable(GL.GL_SAMPLE_ALPHA_TO_COVERAGE); GL.glDisable(GL.GL_CULL_FACE)

        // the air
        GL.glDisable(GL.GL_DEPTH_TEST); GL.glEnable(GL.GL_BLEND); GL.glBlendFunc(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA)
        GL.glUseProgram(air.id); GL.glUniform1f(air["uTime"], time); GL.glUniform1f(air["uFull"], if (full) 1f else 0f)
        GL.glUniform1f(air["uAspect"], w.toFloat() / h); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glDisable(GL.GL_BLEND); GL.glColorMask(true, true, true, true); GL.glBindVertexArray(0)
    }

    private fun fleece(i: Int) { GL.glUniform4fv(sheep["uBones"], BONES * 3, flock.all[i].bones, 0); GL.glUniform1f(sheep["uTint"], i.toFloat()) }
}

// ---------------------------------------------------------------- the meadow on screen

/** A picture that draws itself on its own thread. If the phone cannot do it, [onFail] lets the page fall back. */
private class MeadowView(
    context: Context,
    private val full: Boolean,
    private val onReady: () -> Unit,
    private val onFail: () -> Unit = {},
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var painter: Painter? = null
    @Volatile private var awake = true
    @Volatile private var windowShown = true
    @Volatile private var viewShown = true
    @Volatile var coverPart = COVER_HEIGHT_FRACTION
    @Volatile var flee = false
    private val touches = ConcurrentLinkedQueue<FloatArray>()

    init { surfaceTextureListener = this; isOpaque = true }

    fun awake(on: Boolean) { awake = on }

    /** A finger at (x, y), both 0..1 from the top left. */
    fun touch(x: Float, y: Float) { touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f)) }

    override fun onWindowVisibilityChanged(visibility: Int) { super.onWindowVisibilityChanged(visibility); windowShown = visibility == VISIBLE }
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

    private inner class Painter(private val surface: SurfaceTexture, width: Int, height: Int) : Thread("KomaMeadow") {
        @Volatile var quit = false
        @Volatile private var size = width.toLong() shl 32 or height.toLong()
        private var display = EGL14.EGL_NO_DISPLAY; private var context = EGL14.EGL_NO_CONTEXT; private var window = EGL14.EGL_NO_SURFACE

        fun resize(w: Int, h: Int) { size = w.toLong() shl 32 or h.toLong() }

        override fun run() {
            try {
                if (open()) loop() else post { if (!quit) onFail() }
            } catch (t: Throwable) {
                android.util.Log.w("KomaMeadow", "The meadow cannot be drawn here", t)
                post { if (!quit) onFail() }
            } finally { close(); surface.release() }
        }

        private fun open(): Boolean {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val v = IntArray(2)
            if (!EGL14.eglInitialize(display, v, 0, v, 1)) return false
            val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            for (samples in intArrayOf(2, 0)) for (depth in intArrayOf(24, 16)) {
                if (found[0] != null) break
                val want = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, depth,
                    EGL14.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL14.EGL_SAMPLES, samples, EGL14.EGL_NONE,
                )
                if (!EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) || n[0] == 0) found[0] = null
            }
            val config = found[0] ?: return false
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            if (context == EGL14.EGL_NO_CONTEXT) return false
            scaleSurface()
            window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
            return window != EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(display, window, window, context)
        }

        /** Fixed internal size per mode: no reallocation steps, and the cover costs less than the full screen. */
        private fun scaleSurface() {
            val s = size; val w = (s shr 32).toInt(); val h = s.toInt()
            val maxWidth = if (full) 1080f else 864f
            val k = min(1f, maxWidth / w)
            surface.setDefaultBufferSize((w * k).roundToInt().coerceAtLeast(2), (h * k).roundToInt().coerceAtLeast(2))
        }

        private fun loop() {
            val renderer = MeadowRenderer(meadowParts, full)
            if (quit) return
            renderer.create()
            renderer.onTouch = { sheep -> post { performHapticFeedback(if (sheep) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.KEYBOARD_TAP) } }
            val real = IntArray(2)
            var seen = size; var last = System.nanoTime(); var frames = 0
            while (!quit) {
                if (!awake || !windowShown || !viewShown) { sleep(120); last = System.nanoTime(); continue }
                if (seen != size) { seen = size; scaleSurface() }
                EGL14.eglQuerySurface(display, window, EGL14.EGL_WIDTH, real, 0); EGL14.eglQuerySurface(display, window, EGL14.EGL_HEIGHT, real, 1)
                renderer.size(real[0], real[1]); renderer.coverPart = coverPart; renderer.flee = flee
                while (true) renderer.touches.add(touches.poll() ?: break)
                val now = System.nanoTime(); val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.05f); last = now
                renderer.frame(dt)
                if (!EGL14.eglSwapBuffers(display, window)) return
                if (++frames == 1) post { onReady() }
                val took = (System.nanoTime() - now) / 1e6f
                val frameMs = if (full) 16f else 33f                               // cover 30fps, session 60fps
                if (took < frameMs) sleep((frameMs - took).toLong().coerceAtLeast(1L))
            }
        }

        private fun close() {
            if (display == EGL14.EGL_NO_DISPLAY) return
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, window)
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
            EGL14.eglReleaseThread()
        }
    }
}

/** The quiet meadow on the Detox page. It fades in on the dark cover once its first frame is ready. */
@Composable
internal fun MeadowCover(modifier: Modifier = Modifier, active: () -> Boolean, onFailed: () -> Unit = {}) {
    var ready by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<MeadowView?>(null) }
    val shown by animateFloatAsState(if (ready) 1f else 0f, tween(280), label = "meadow")
    val run by rememberUpdatedState(active)
    val fail by rememberUpdatedState(onFailed)
    LaunchedEffect(view) { snapshotFlow { run() }.collect { view?.awake(it) } }
    AndroidView(
        factory = { c -> MeadowView(c, false, onReady = { ready = true }, onFail = { fail() }).also { view = it } },
        modifier = modifier.graphicsLayer { alpha = shown },
    )
}

private fun minutesOf(duration: String): Int = duration.filter { it.isDigit() }.toIntOrNull()?.let { if (duration.endsWith("h")) it * 60 else it } ?: 30

/** The whole screen, the whole flock, until the time is over or the user leaves. */
@Composable
internal fun MeadowSession(duration: String, coverPart: Float, onClosed: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE) }
    var sound by remember { mutableStateOf(prefs.getBoolean("meadow_sound", true)) }
    var ready by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val enter = remember { Animatable(0f) }
    val end = rememberSaveable { android.os.SystemClock.elapsedRealtime() + minutesOf(duration) * 60_000L }
    var left by remember { mutableStateOf((end - android.os.SystemClock.elapsedRealtime()) / 1000) }
    var view by remember { mutableStateOf<MeadowView?>(null) }
    val closed by rememberUpdatedState(onClosed)

    LaunchedEffect(Unit) { delay(5000); if (!ready) leaving = true }
    LaunchedEffect(Unit) { MeadowSound.on = sound; withContext(Dispatchers.IO) { runCatching { MeadowSound.open(context.applicationContext) } } }

    Dialog(
        onDismissRequest = { leaving = true },
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val here = LocalView.current
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val watch = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_PAUSE) MeadowSound.foreground(false)
                if (e == Lifecycle.Event.ON_RESUME) MeadowSound.foreground(true)
            }
            owner.lifecycle.addObserver(watch)
            onDispose { owner.lifecycle.removeObserver(watch); MeadowSound.release() }
        }
        DisposableEffect(here) {
            (here.parent as? DialogWindowProvider)?.window?.let { w ->
                w.setWindowAnimations(0)
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
                WindowCompat.getInsetsController(w, w.decorView).apply { isAppearanceLightStatusBars = false; isAppearanceLightNavigationBars = false }
            }
            onDispose { }
        }
        LaunchedEffect(Unit) {
            while (left > 0) { delay(250); left = ((end - android.os.SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0) }
            MeadowSound.play(Sfx.DONE); here.hapticDone()
            delay(1200); leaving = true
        }
        // One value drives the whole intro and exit. It is only read in the draw phase, so nothing recomposes.
        LaunchedEffect(ready, leaving) {
            if (leaving) {
                MeadowSound.play(Sfx.CLOSE)
                enter.animateTo(0f, tween(650, delayMillis = if (ready) 150 else 0, easing = FastOutSlowInEasing)) { MeadowSound.fade(value) }
                closed()
            } else if (ready) enter.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }

        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val density = LocalDensity.current
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { p -> if (!leaving) view?.touch(p.x / size.width, p.y / size.height) } },
        ) {
            val u = maxWidth / 390f
            val soft = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 8f))
            AndroidView(
                factory = { c -> MeadowView(c, true, onReady = { ready = true }, onFail = { leaving = true }).also { it.coverPart = coverPart; view = it } },
                update = { it.flee = leaving },
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = enter.value
                    scaleX = 1.08f - 0.08f * enter.value; scaleY = scaleX
                },
            )
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = enter.value; translationY = (1f - enter.value) * 14.dp.toPx() }) {
                Row(
                    Modifier.fillMaxWidth().padding(top = statusTop + u * 16, start = u * 18, end = u * 18),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundButton(u, Icons.Filled.Close, "Close") { here.hapticTap(); MeadowSound.play(Sfx.CLICK, 0.8f); leaving = true }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Nature", color = KomaColors.Cream, fontFamily = CalSansFamily, fontSize = with(density) { (u * 30).toSp() }, style = soft)
                        Text("Breathe slowly with the flock", color = KomaColors.Cream.copy(alpha = 0.82f), fontFamily = PoppinsFamily, fontSize = with(density) { (u * 12).toSp() }, style = soft)
                    }
                    RoundButton(u, if (sound) SoundOnIcon else SoundOffIcon, if (sound) "Sound off" else "Sound on") {
                        here.hapticTap(); sound = !sound
                        prefs.edit().putBoolean("meadow_sound", sound).apply()
                        MeadowSound.enable(sound); MeadowSound.play(Sfx.CLICK, 1.3f)
                    }
                }
                val time = if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60) else "%02d:%02d".format(left / 60, left % 60)
                Text(
                    time,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = navBottom + u * 40),
                    color = KomaColors.Cream, fontFamily = CalSansFamily, fontSize = with(density) { (u * 24).toSp() }, style = soft,
                )
            }
        }
    }
}

@Composable
private fun RoundButton(u: Dp, icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(u * 44).clip(CircleShape).background(Color.Black.copy(alpha = 0.34f))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = KomaColors.Cream, modifier = Modifier.size(u * 22)) }
}

private fun android.view.View.hapticDone() { performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS) }
