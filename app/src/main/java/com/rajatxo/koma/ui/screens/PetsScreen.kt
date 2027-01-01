package com.rajatxo.koma.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.rajatxo.koma.service.FocusService

// Paws & Ginkgo is a video now, played by SceneStage like the sheep. Only its music is left here.

const val PETS_TITLE = "Paws & Ginkgo"
const val PETS_LINE = "Slow down with someone soft"

/** Nothing to build any more. Kept for whoever still calls it. */
fun preloadPets() = Unit
fun preloadPets(context: Context) = Unit

internal object CatTune : SceneTune {
    private var music: MediaPlayer? = null
    private var on = true
    private var front = true
    private var volume = 0f

    @Synchronized override fun open(context: Context) {
        front = true
        if (music != null) return
        music = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                context.assets.openFd(FocusService.MusicAsset).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                isLooping = true
                setOnErrorListener { _, _, _ -> true }
                prepare()
            }
        }.getOrNull()
        update()
    }
    @Synchronized override fun enable(on: Boolean) { this.on = on; update() }
    @Synchronized override fun fade(volume: Float) { this.volume = volume.coerceIn(0f, 1f); music?.runCatching { setVolume(0.42f * this@CatTune.volume, 0.42f * this@CatTune.volume) } }
    @Synchronized override fun foreground(on: Boolean) { front = on; update() }
    @Synchronized override fun release() { music?.release(); music = null }
    private fun update() { music?.runCatching { setVolume(0.42f * volume, 0.42f * volume); if (on && front) { if (!isPlaying) start() } else if (isPlaying) pause() } }
}
