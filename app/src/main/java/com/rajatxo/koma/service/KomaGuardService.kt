package com.rajatxo.koma.service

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
import com.rajatxo.koma.data.BlockerPrefs

/**
 * Small persistent foreground service that keeps Koma's process alive while any app, website,
 * keyword or social rule is on, so the accessibility service is not frozen or evicted.
 */
class KomaGuardService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prepare(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Id, notification())
        if (!BlockerPrefs.anyProtectionEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun notification() = NotificationCompat.Builder(this, Channel)
        .setSmallIcon(R.drawable.ic_blocker)
        .setContentTitle("Koma protection is on")
        .setContentText("Watching selected apps, websites and social screens")
        .setContentIntent(
            PendingIntent.getActivity(
                this, 1,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setShowWhen(false)
        .build()

    companion object {
        private const val Channel = "protection"
        private const val Id = 8

        fun prepare(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(Channel, "Background protection", NotificationManager.IMPORTANCE_LOW)
                    .apply { setShowBadge(false); setSound(null, null) },
            )
        }

        /** Start or stop the foreground guard to match the current blocker settings. */
        fun sync(context: Context) {
            val app = context.applicationContext
            if (BlockerPrefs.anyProtectionEnabled(app)) {
                runCatching {
                    ContextCompat.startForegroundService(app, Intent(app, KomaGuardService::class.java))
                }
            } else {
                runCatching { app.stopService(Intent(app, KomaGuardService::class.java)) }
            }
        }
    }
}
