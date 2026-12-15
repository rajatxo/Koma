package com.rajatxo.koma.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rajatxo.koma.MainActivity
import com.rajatxo.koma.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Keeps a focus session alive while the page is in the background: one quiet countdown in the
 * shade, the session's music, and a process the phone is not free to collect. The run itself
 * lives in prefs, so if this process is killed the clock still reads right next time Koma opens.
 */
class FocusService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var watcher: Job? = null
    private var player: MediaPlayer? = null
    private var volume = 0f
    private var fade: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // a sticky restart comes back with no intent: the saved run is the truth
        val run = loadRun(this)
        if (run == null) {
            // nothing to count down; a foreground start must still be honoured before it ends
            startForeground(Id, notification(0, 0L))
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(Id, notification(run.first, run.second))
        when (intent?.action) {
            ActionMusicOn -> music(true)
            ActionMusicOff -> music(false)
            // the system brought the service back by itself: the track keeps its place too
            null -> if (loadMusic(this)) music(true)
        }
        watchOtherApps()
        val endAt = endOf(run.first, run.second)
        if (endAt > 0L) scope.launch {
            // the bar in the shade creeps forward; the chronometer does the counting
            while (true) {
                val left = endAt - System.currentTimeMillis()
                if (left <= 0L) break
                delay(BarStepMillis)
                getSystemService(NotificationManager::class.java).notify(Id, notification(run.first, run.second))
            }
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        fade?.cancel()
        runCatching { player?.release() }
        player = null
        playing = false
        scope.cancel()
        super.onDestroy()
    }

    /**
     * While a run is on, another app in front means the person left the session: Koma comes
     * straight back. That is the lock Regain has — not surviving a force stop, but arriving
     * back before the button can be pressed.
     */
    private fun watchOtherApps() {
        if (watcher?.isActive == true) return
        watcher = scope.launch {
            val usage = getSystemService(UsageStatsManager::class.java) ?: return@launch
            val event = UsageEvents.Event()
            while (true) {
                delay(GuardMillis)
                // the run can end while the page is gone: the lock goes with it
                if (!running(this@FocusService)) return@launch
                val now = System.currentTimeMillis()
                val events = usage.queryEvents(now - GuardWindowMillis, now)
                var front: String? = null
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) front = event.packageName
                }
                if (front != null && front != packageName && front !in NeverTaken) {
                    runCatching {
                        startActivity(
                            Intent(this@FocusService, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                        )
                    }
                }
            }
        }
    }

    private fun music(on: Boolean) {
        saveMusic(this, on)
        if (on) {
            val p = player ?: open() ?: return
            player = p
            playing = true
            fade?.cancel()
            fade = scope.launch {
                runCatching { if (!p.isPlaying) p.start() }
                ramp(p, MusicVolume)
            }
        } else {
            playing = false
            val p = player ?: return
            fade?.cancel()
            fade = scope.launch {
                ramp(p, 0f)
                runCatching { p.pause() }
            }
        }
    }

    private suspend fun ramp(p: MediaPlayer, to: Float) {
        val from = volume
        repeat(FadeSteps) { step ->
            volume = from + (to - from) * (step + 1) / FadeSteps
            runCatching { p.setVolume(volume, volume) }
            delay(FadeMillis / FadeSteps)
        }
    }

    /** The bundled track, played straight from assets so it works offline. */
    private fun open(): MediaPlayer? = runCatching {
        val p = MediaPlayer()
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        assets.openFd(MusicAsset).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
        p.isLooping = true
        volume = 0f
        p.setVolume(0f, 0f)             // the ramp in music() sets the real level
        p.setOnErrorListener { _, _, _ -> true }
        p.prepare()
        p
    }.getOrNull()

    private fun notification(minutes: Int, startWall: Long): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(Channel, "Focus session", NotificationManager.IMPORTANCE_LOW)
                .apply { setShowBadge(false); setSound(null, null) },
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val ended = endOf(minutes, startWall)
        val builder = NotificationCompat.Builder(this, Channel)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle("Focus session")
            .setContentText(if (ended > 0L) "Tap to return" else "No end set")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            // the hourglass runs down for a timed session, and up for an open one
            .setWhen(if (ended > 0L) ended else startWall)
        if (ended > 0L) {
            val total = ended - startWall
            val done = ((System.currentTimeMillis() - startWall) * 100f / total).coerceIn(0f, 100f)
            builder.setChronometerCountDown(true).setProgress(100, done.roundToInt(), false)
        }
        return builder.build()
    }

    companion object {
        private const val Channel = "focus"
        private const val Id = 7
        private const val Prefs = "focus_run"
        private const val KeyMinutes = "minutes"
        private const val KeyStart = "start"
        private const val ActionMusicOn = "com.rajatxo.koma.MUSIC_ON"
        private const val ActionMusicOff = "com.rajatxo.koma.MUSIC_OFF"

        const val MusicAsset = "music/celestia.mp3"
        private const val KeyMusic = "music"
        private const val MusicVolume = 0.7f
        private const val FadeMillis = 1200L
        private const val FadeSteps = 60
        private const val BarStepMillis = 10_000L
        private const val GuardMillis = 350L         // how often the foreground is checked
        private const val GuardWindowMillis = 1500L  // how far back the usage events are read

        /** Calls and the system's own UI are never taken away from the person. */
        private val NeverTaken = setOf(
            "com.android.dialer", "com.google.android.dialer", "com.android.incallui",
            "com.android.server.telecom", "com.samsung.android.dialer", "com.android.systemui",
        )

        /** True while the service holds the track, so a rebuilt page shows the note in gold. */
        @Volatile var playing = false

        /** The end of the run in wall time, or 0 for a session with no end. */
        private fun endOf(minutes: Int, startWall: Long): Long =
            if (minutes > 0) startWall + minutes * 60_000L else 0L

        fun start(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, FocusService::class.java),
        )

        fun stop(context: Context) = context.stopService(Intent(context, FocusService::class.java))

        fun musicOn(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, FocusService::class.java).setAction(ActionMusicOn),
        )

        fun musicOff(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, FocusService::class.java).setAction(ActionMusicOff),
        )

        fun saveRun(context: Context, minutes: Int, startWall: Long) {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
                .putInt(KeyMinutes, minutes)
                .putLong(KeyStart, startWall)
                .apply()
        }

        private fun saveMusic(context: Context, on: Boolean) {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
                .putBoolean(KeyMusic, on)
                .apply()
        }

        private fun loadMusic(context: Context): Boolean =
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).getBoolean(KeyMusic, false)

        fun loadRun(context: Context): Pair<Int, Long>? {
            val prefs = context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            val start = prefs.getLong(KeyStart, 0L)
            return if (start > 0L) prefs.getInt(KeyMinutes, 0) to start else null
        }

        /** True when a saved run is still on the clock: the app should open on it, full screen. */
        fun running(context: Context): Boolean {
            val (minutes, startWall) = loadRun(context) ?: return false
            return minutes <= 0 || System.currentTimeMillis() - startWall < minutes * 60_000L
        }

        fun clearRun(context: Context) {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
