package com.rajatxo.koma.service

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService

/**
 * Owns the notification-access grant. Besides future alert muting, it reads YouTube's active
 * media-session title/channel so Study Mode can judge a playing video reliably.
 */
class KomaNotificationListenerService : NotificationListenerService() {
    private var manager: MediaSessionManager? = null
    private val component by lazy { ComponentName(this, KomaNotificationListenerService::class.java) }
    private val callbacks = HashMap<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private val sessionsChanged =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers -> updateSessions(controllers) }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val m = getSystemService(MediaSessionManager::class.java)
        manager = m
        runCatching {
            m.removeOnActiveSessionsChangedListener(sessionsChanged)
            m.addOnActiveSessionsChangedListener(sessionsChanged, component)
            updateSessions(m.getActiveSessions(component))
        }.onFailure { clearYouTube() }
    }

    override fun onListenerDisconnected() {
        runCatching { manager?.removeOnActiveSessionsChangedListener(sessionsChanged) }
        callbacks.values.forEach { runCatching { it.first.unregisterCallback(it.second) } }
        callbacks.clear()
        clearYouTube()
        manager = null
        super.onListenerDisconnected()
    }

    private fun updateSessions(controllers: List<MediaController>?) {
        val list = controllers.orEmpty()
        val keep = HashSet<MediaSession.Token>()
        for (controller in list) {
            if (controller.packageName != YouTubePackage) continue
            keep.add(controller.sessionToken)
            if (controller.sessionToken !in callbacks) {
                val cb = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        if (controller.packageName == YouTubePackage) publish(metadata)
                    }
                }
                runCatching { controller.registerCallback(cb, Handler(Looper.getMainLooper())) }
                callbacks[controller.sessionToken] = controller to cb
            }
            publish(controller.metadata)
        }
        val stale = callbacks.keys - keep
        for (token in stale) {
            callbacks.remove(token)?.let { runCatching { it.first.unregisterCallback(it.second) } }
        }
        if (keep.isEmpty()) clearYouTube()
    }

    private fun publish(metadata: MediaMetadata?) {
        val title = listOfNotNull(
            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
            metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()
        if (title.isBlank()) return
        val channel = listOfNotNull(
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST),
            metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
            metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()
        youtubeTitle = title
        youtubeChannel = channel
        youtubeAt = SystemClock.uptimeMillis()
    }

    private fun clearYouTube() {
        youtubeTitle = ""
        youtubeChannel = ""
        youtubeAt = 0L
    }

    companion object {
        private const val YouTubePackage = "com.google.android.youtube"

        @Volatile var youtubeTitle: String = ""
            private set
        @Volatile var youtubeChannel: String = ""
            private set
        @Volatile var youtubeAt: Long = 0L
            private set
    }
}
