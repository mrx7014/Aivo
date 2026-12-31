package com.mrx7014.aivo.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mrx7014.aivo.MainActivity
import com.mrx7014.aivo.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Privacy-safe foreground service that keeps active AI response generation alive when the user
 * navigates away, locks the screen, or backgrounds the app.
 *
 * Security/privacy invariant: the notification NEVER displays prompt text, reply content,
 * conversation titles, or model names (including in Uncensored / Aivo Dark mode).
 */
@AndroidEntryPoint
class GenerationForegroundService : Service() {

    @Inject
    lateinit var generationManager: GenerationManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALL) {
            generationManager.stopAll()
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!generationManager.hasActiveGenerations()) {
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notification = buildPrivacySafeNotification()
        val started = runCatching {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            true
        }.getOrDefault(false)

        if (!started) {
            // Gracefully fall back to app-scope coroutine execution without crashing if
            // foreground service start is restricted or notification permission is denied.
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        generationManager.handleServiceTimeout()
        stopForegroundSafely()
        stopSelf(startId)
    }

    override fun onDestroy() {
        stopForegroundSafely()
        super.onDestroy()
    }

    private fun stopForegroundSafely() {
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.generation_notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.generation_notif_channel_desc)
                    setShowBadge(false)
                    setSound(null, null)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    private fun buildPrivacySafeNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPi = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, GenerationForegroundService::class.java).apply {
            action = ACTION_STOP_ALL
        }
        val stopPi = PendingIntent.getService(
            this,
            REQ_STOP_ALL,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.generation_notif_text))
            .setContentIntent(openAppPi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setProgress(0, 0, true)
            .addAction(
                0,
                getString(R.string.chat_stop),
                stopPi
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "aivo_generation_channel"
        const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.mrx7014.aivo.action.START_GENERATION_SERVICE"
        const val ACTION_STOP_ALL = "com.mrx7014.aivo.action.STOP_ALL_GENERATIONS"
        private const val REQ_OPEN_APP = 4103
        private const val REQ_STOP_ALL = 4104
    }
}
