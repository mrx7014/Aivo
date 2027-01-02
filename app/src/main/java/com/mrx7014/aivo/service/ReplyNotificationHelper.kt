package com.mrx7014.aivo.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.mrx7014.aivo.AivoApplication
import com.mrx7014.aivo.MainActivity
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.markdown.MarkdownPlainText
import com.mrx7014.aivo.core.network.ReadableErrorMapper

/**
 * Posts completion notifications with an inline [RemoteInput] reply action when a normal chat reply
 * finishes while Aivo is in the background.
 *
 * Strict privacy invariants:
 * - NEVER posts for Private (Ghost) or Uncensored (Aivo Dark) conversations.
 * - Uses [NotificationCompat.VISIBILITY_PRIVATE] + a generic public lock-screen notification
 *   so reply text and conversation titles are hidden on the lock screen.
 * - Redacts any secret patterns from preview snippets.
 */
object ReplyNotificationHelper {

    const val CHANNEL_ID = "aivo_reply_done_channel"
    const val KEY_INLINE_REPLY = "key_aivo_inline_reply"
    const val EXTRA_CONVERSATION_ID = "com.mrx7014.aivo.extra.CONVERSATION_ID"
    const val EXTRA_NOTIFICATION_ID = "com.mrx7014.aivo.extra.NOTIFICATION_ID"
    const val ACTION_INLINE_REPLY = "com.mrx7014.aivo.action.INLINE_NOTIFICATION_REPLY"

    fun notificationIdFor(conversationId: String): Int =
        5000 + (conversationId.hashCode() and 0x0FFF)

    fun buildSafePreview(rawContent: String, maxChars: Int = 160): String {
        val redacted = ReadableErrorMapper.redactTechnicalDetails(rawContent)
        return MarkdownPlainText.toPlainPreview(redacted, maxLen = maxChars).trim()
    }

    fun postReplyFinishedNotification(
        context: Context,
        conversationId: String,
        conversationTitle: String,
        replyContent: String,
        isGhost: Boolean,
        isUncensored: Boolean
    ) {
        if (isGhost || isUncensored) return
        if (AivoApplication.isAppInForeground) return
        if (conversationId.isBlank() || replyContent.isBlank()) return
        if (!hasNotificationPermission(context)) return

        ensureChannel(context)
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val notifId = notificationIdFor(conversationId)
        val preview = buildSafePreview(replyContent)
        if (preview.isBlank()) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_CONVERSATION
            putExtra(MainActivity.EXTRA_CONVERSATION_ID, conversationId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
            action = ACTION_INLINE_REPLY
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_NOTIFICATION_ID, notifId)
        }
        val replyFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val replyPi = PendingIntent.getBroadcast(
            context,
            notifId + 10_000,
            replyIntent,
            replyFlags
        )

        val remoteInput = RemoteInput.Builder(KEY_INLINE_REPLY)
            .setLabel(context.getString(R.string.reply_notif_reply_hint))
            .build()

        val replyAction = NotificationCompat.Action.Builder(
            0,
            context.getString(R.string.reply_notif_action_reply),
            replyPi
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        // Lock-screen public notification NEVER exposes chat title or reply text
        val publicNotification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.reply_notif_public_title))
            .setContentText(context.getString(R.string.reply_notif_public_text))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val title = conversationTitle.trim().ifBlank { context.getString(R.string.app_name) }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setContentIntent(openPi)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .addAction(replyAction)
            .build()

        runCatching { mgr.notify(notifId, notification) }
    }

    fun postSendingState(context: Context, conversationId: String, notifId: Int) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.reply_notif_public_title))
            .setContentText(context.getString(R.string.reply_notif_sending))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setProgress(0, 0, true)
            .setOngoing(true)
            .build()
        runCatching { mgr.notify(notifId, notification) }
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(NotificationManager::class.java) ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reply_notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reply_notif_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }
}
