package com.mrx7014.aivo.tools

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.mrx7014.aivo.data.repository.ActivityLogStore
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.TermuxProposal
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface TermuxLaunchResult {
    data object Dispatched : TermuxLaunchResult
    data object NotInstalled : TermuxLaunchResult
    data object PermissionRequired : TermuxLaunchResult
    data class Failed(val message: String) : TermuxLaunchResult
}

/**
 * Dispatches a single user-approved TermuxProposal via Termux's RUN_COMMAND service intent.
 * Must ONLY be invoked directly from an explicit user tap in the UI.
 */
@Singleton
class TermuxRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val activityLog: ActivityLogStore
) {
    fun isTermuxInstalled(): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                TermuxCommandPolicy.TERMUX_PACKAGE,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(TermuxCommandPolicy.TERMUX_PACKAGE, 0)
        }
        true
    } catch (_: Exception) {
        false
    }

    fun hasRunCommandPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            TermuxCommandPolicy.PERMISSION_RUN_COMMAND
        ) == PackageManager.PERMISSION_GRANTED

    fun runExplicitlyApproved(
        conversationId: String,
        messageId: String,
        proposal: TermuxProposal
    ): TermuxLaunchResult {
        if (!isTermuxInstalled()) return TermuxLaunchResult.NotInstalled
        if (!hasRunCommandPermission()) return TermuxLaunchResult.PermissionRequired

        val spec = TermuxCommandPolicy.buildIntentSpec(proposal)
        val resultIntent = Intent(context, TermuxResultReceiver::class.java).apply {
            action = TermuxResultReceiver.ACTION_RESULT
            putExtra(TermuxResultReceiver.EXTRA_CONVERSATION_ID, conversationId)
            putExtra(TermuxResultReceiver.EXTRA_MESSAGE_ID, messageId)
            putExtra(TermuxResultReceiver.EXTRA_PROPOSAL_ID, proposal.id)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            proposal.id.hashCode(),
            resultIntent,
            flags
        )

        val serviceIntent = Intent(spec.action).apply {
            component = ComponentName(spec.targetPackage, spec.targetClass)
            putExtra(TermuxCommandPolicy.EXTRA_COMMAND_PATH, spec.executablePath)
            putExtra(TermuxCommandPolicy.EXTRA_ARGUMENTS, spec.arguments)
            spec.workdir?.let { putExtra(TermuxCommandPolicy.EXTRA_WORKDIR, it) }
            putExtra(TermuxCommandPolicy.EXTRA_BACKGROUND, spec.background)
            putExtra(TermuxCommandPolicy.EXTRA_PENDING_INTENT, pendingIntent)
        }

        return try {
            context.startForegroundService(serviceIntent)
            activityLog.record(
                type = ActivityEventType.TERMUX,
                title = "Dispatched user-approved Termux command",
                detail = proposal.fullCommandLine(),
                conversationId = conversationId
            )
            TermuxLaunchResult.Dispatched
        } catch (se: SecurityException) {
            val msg = se.message ?: "Termux denied RUN_COMMAND (check permission and allow-external-apps=true)"
            activityLog.record(
                type = ActivityEventType.ERROR,
                title = "Termux dispatch denied",
                detail = msg,
                conversationId = conversationId
            )
            TermuxLaunchResult.Failed(msg)
        } catch (e: Exception) {
            val msg = e.message ?: "Failed to start Termux RunCommandService"
            activityLog.record(
                type = ActivityEventType.ERROR,
                title = "Termux dispatch failed",
                detail = msg,
                conversationId = conversationId
            )
            TermuxLaunchResult.Failed(msg)
        }
    }
}
