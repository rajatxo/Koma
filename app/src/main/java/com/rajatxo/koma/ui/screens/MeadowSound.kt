package com.rajatxo.koma.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.*
import kotlin.random.Random

/** Only BAA, WHOOP, CLICK and DONE make a sound. The rest stay silent on purpose. */
internal enum class Sfx(val gapMs: Long) {
    BAA(2500), WHOOP(120), CLICK(40), DONE(0),
    HOP(0), LAND(0), BONK(0), MUNCH(0), STEP(0), GRASS(0), OPEN(0), CLOSE(0),
}

internal object MeadowSound {
    private const val RATE = 22050
    private const val TWO_PI = 6.2831855f
    private const val MUSIC_VOLUME = 0.6f
    private var pool: SoundPool? = null
    private var music: AudioTrack? = null
    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val last = ConcurrentHashMap<Sfx, Long>()
    @Volatile var on = true
    @Volatile private var front = true

    private fun wave(secs: Float, f: (Float) -> Float) = FloatArray((secs * RATE).toInt()) { f(it / RATE.toFloat()) }

    private fun pcm(a: FloatArray) = ShortArray(a.size) { (a[it].coerceIn(-1f, 1f) * 32000).toInt().toShort() }

    /** A soft sheep "baaa": about 245 Hz, 1.2 s, strong 3rd and 4th harmonics, gentle wobble. */
    private fun baa(): FloatArray {
        val harmonics = floatArrayOf(0.10f, 0.21f, 1f, 0.55f, 0.12f, 0.20f, 0.21f, 0.37f, 0.41f, 0.17f, 0.15f, 0.25f, 0.38f, 0.19f, 0.13f, 0.11f)
        val r = Random(7)
        var phase = 0f
        var breath = 0f
        return wave(1.2f) { t ->
            val x = t / 1.2f
            val wobble = sin(TWO_PI * 5.5f * t)
            phase += (241f + 13f * sin(x * PI.toFloat()) - 5f * x + 2.5f * wobble) / RATE
            phase -= floor(phase)
            var v = 0f
            for (i in harmonics.indices) v += harmonics[i] * sin(TWO_PI * phase * (i + 1))
            breath += (r.nextFloat() * 2f - 1f - breath) * 0.35f
            val env = min(1f, t / 0.09f) * min(1f, (1.2f - t) / 0.22f)
            (v * 0.17f + breath * 0.035f) * env * (0.80f + 0.20f * wobble)
        }
    }

    /** The cartoon "whoop" when a sheep is tapped. */
    private fun whoop(): FloatArray {
        var phase = 0f
        return wave(0.38f) { t ->
            val x = t / 0.38f
            phase += (260f + 640f * x * x) / RATE
            phase -= floor(phase)
            val env = sin(PI.toFloat() * x).pow(0.7f)
            (sin(TWO_PI * phase) + 0.18f * sin(TWO_PI * phase * 2f)) * env * 0.32f
        }
    }

    private fun click(): FloatArray = wave(0.09f) { t -> sin(TWO_PI * 660f * t) * min(1f, t * 200f) * exp(-t * 45f) * 0.22f }

    private fun done(): FloatArray = wave(2.5f) { t ->
        (sin(TWO_PI * 528f * t) + 0.4f * sin(TWO_PI * 792f * t)) * min(1f, t * 20f) * exp(-t * 1.6f) * 0.22f
    }

    /** A 24 s loop: a very quiet flute and a few birds. Echoes wrap round, so the loop has no seam. */
    private fun ambience(): FloatArray {
        val secs = 24f
        val out = FloatArray((secs * RATE).toInt())
        val r = Random(11)

        fun add(at: Float, data: FloatArray, gain: Float) {
            val start = (at * RATE).toInt()
            for (i in data.indices) out[(start + i) % out.size] += data[i] * gain
        }

        fun flute(hz: Float, length: Float): FloatArray {
            var phase = 0f
            var air = 0f
            return wave(length) { t ->
                val vibrato = sin(TWO_PI * 4.8f * t) * min(1f, t)
                phase += hz * (1f + 0.006f * vibrato) / RATE
                phase -= floor(phase)
                air += (r.nextFloat() * 2f - 1f - air) * 0.25f
                val env = min(1f, t / 0.35f) * min(1f, (length - t) / 0.6f)
                (sin(TWO_PI * phase) + 0.20f * sin(TWO_PI * phase * 2f) + 0.06f * sin(TWO_PI * phase * 3f) + air * 0.10f) * env
            }
        }

        // start time, pitch, length (C major pentatonic, slow and airy)
        val tune = arrayOf(
            floatArrayOf(0.5f, 523.25f, 2.4f), floatArrayOf(2.8f, 659.25f, 1.8f), floatArrayOf(4.5f, 587.33f, 3.2f),
            floatArrayOf(9.0f, 440f, 2.0f), floatArrayOf(10.8f, 523.25f, 1.8f), floatArrayOf(12.5f, 392f, 3.6f),
            floatArrayOf(17.5f, 659.25f, 1.6f), floatArrayOf(19.0f, 587.33f, 1.6f), floatArrayOf(20.5f, 523.25f, 3.0f),
        )
        for (n in tune) {
            val note = flute(n[1], n[2])
            add(n[0], note, 0.045f)
            add(n[0] + 0.38f, note, 0.016f)
            add(n[0] + 0.81f, note, 0.008f)
        }

        fun chirp(from: Float, to: Float, length: Float): FloatArray {
            var phase = 0f
            return wave(length) { t ->
                val x = t / length
                phase += (from + (to - from) * x + 140f * sin(TWO_PI * 38f * t)) / RATE
                phase -= floor(phase)
                sin(TWO_PI * phase) * sin(PI.toFloat() * x).pow(2)
            }
        }

        for (at in floatArrayOf(1.6f, 6.9f, 8.1f, 14.8f, 16.4f, 22.3f)) {
            val base = 2600f + 1200f * r.nextFloat()
            val gain = 0.020f + 0.018f * r.nextFloat()
            var time = at
            repeat(2 + r.nextInt(3)) {
                val length = 0.07f + 0.06f * r.nextFloat()
                add(time, chirp(base, base + 900f * (r.nextFloat() - 0.3f), length), gain)
                time += length + 0.05f + 0.05f * r.nextFloat()
            }
        }
        return out
    }

    private fun wav(file: java.io.File, data: ShortArray) {
        val b = ByteBuffer.allocate(44 + data.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + data.size * 2).put("WAVEfmt ".toByteArray()).putInt(16)
        b.putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        b.put("data".toByteArray()).putInt(data.size * 2)
        data.forEach { b.putShort(it) }
        file.writeBytes(b.array())
    }

    /** Call on a background thread. */
    @Synchronized
    fun open(context: Context) {
        release()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val p = SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build()
        pool = p
        val effects = mapOf(Sfx.BAA to baa(), Sfx.WHOOP to whoop(), Sfx.CLICK to click(), Sfx.DONE to done())
        for ((s, data) in effects) {
            val f = java.io.File(context.cacheDir, "meadow_v2_${s.name}.wav")
            wav(f, pcm(data))
            ids[s] = p.load(f.path, 1)
        }
        val loop = pcm(ambience())
        val format = AudioFormat.Builder()
            .setSampleRate(RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        music = AudioTrack(attrs, format, loop.size * 2, AudioTrack.MODE_STATIC, AudioManager.AUDIO_SESSION_ID_GENERATE).apply {
            write(loop, 0, loop.size)
            setLoopPoints(0, loop.size, -1)
            setVolume(MUSIC_VOLUME)
        }
        sync()
    }

    fun play(s: Sfx, rate: Float = 1f, volume: Float = 1f) {
        if (!on || !front) return
        val id = ids[s] ?: return
        val now = SystemClock.uptimeMillis()
        if (now - (last[s] ?: 0L) < s.gapMs) return
        last[s] = now
        // the sheep keeps its natural voice: only a small change in pitch
        val pitch = if (s == Sfx.BAA) rate.coerceIn(0.9f, 1.15f) else rate
        val level = if (s == Sfx.BAA) volume * 0.7f else volume
        pool?.play(id, level, level, 1, 0, pitch)
    }

    fun enable(value: Boolean) { on = value; sync() }

    fun foreground(value: Boolean) {
        front = value
        if (value) pool?.autoResume() else pool?.autoPause()
        sync()
    }

    fun fade(v: Float) { music?.setVolume(MUSIC_VOLUME * v) }

    @Synchronized
    private fun sync() { music?.let { if (on && front) it.play() else it.pause() } }

    @Synchronized
    fun release() {
        pool?.release(); pool = null
        music?.release(); music = null
        ids.clear(); last.clear()
    }
}
