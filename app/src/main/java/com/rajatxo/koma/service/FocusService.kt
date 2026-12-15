package com.rajatxo.koma.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.rajatxo.koma.MainActivity
import com.rajatxo.koma.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Keeps a focus session alive while the page is in the background: one quiet countdown in the
 * shade, and a process the phone is not free to collect. The run itself lives in prefs, so if
 * this process is killed the clock still reads right the next time Koma is opened.
 */
class FocusService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // a sticky restart comes back with no intent: the saved run is the truth
        val run = loadRun(this) ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(Id, notification(run.first, run.second))
        val endAt = endOf(run.first, run.second)
        if (endAt > 0L) {
            val left = endAt - System.currentTimeMillis()
            if (left <= 0L) {
                // the run finished while nothing was watching it
                stopSelf()
                return START_NOT_STICKY
            }
            scope.launch {
                delay(left)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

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
        if (ended > 0L) builder.setChronometerCountDown(true)
        return builder.build()
    }

    companion object {
        private const val Channel = "focus"
        private const val Id = 7
        private const val Prefs = "focus_run"
        private const val KeyMinutes = "minutes"
        private const val KeyStart = "start"

        /** The end of the run in wall time, or 0 for a session with no end. */
        private fun endOf(minutes: Int, startWall: Long): Long =
            if (minutes > 0) startWall + minutes * 60_000L else 0L

        fun start(context: Context) = ContextCompat.startForegroundService(
            context, Intent(context, FocusService::class.java),
        )

        fun stop(context: Context) = context.stopService(Intent(context, FocusService::class.java))

        fun saveRun(context: Context, minutes: Int, startWall: Long) {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit()
                .putInt(KeyMinutes, minutes)
                .putLong(KeyStart, startWall)
                .apply()
        }

        fun loadRun(context: Context): Pair<Int, Long>? {
            val prefs = context.getSharedPreferences(Prefs, Context.MODE_PRIVATE)
            val start = prefs.getLong(KeyStart, 0L)
            return if (start > 0L) prefs.getInt(KeyMinutes, 0) to start else null
        }

        fun clearRun(context: Context) {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
