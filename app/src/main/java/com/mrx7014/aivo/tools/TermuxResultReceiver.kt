package com.mrx7014.aivo.tools

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mrx7014.aivo.data.repository.ActivityLogStore
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.ProposalStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Receives execution stdout, stderr, and exitCode from Termux's RunCommandService PendingIntent.
 */
@AndroidEntryPoint
class TermuxResultReceiver : BroadcastReceiver() {

    @Inject lateinit var chatRepository: ChatRepository
    @Inject lateinit var activityLog: ActivityLogStore

    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getStringExtra(EXTRA_MESSAGE_ID) ?: return
        val proposalId = intent.getStringExtra(EXTRA_PROPOSAL_ID) ?: return
        val conversationId = intent.getStringExtra(EXTRA_CONVERSATION_ID)

        val resultBundle = intent.getBundleExtra(TermuxCommandPolicy.EXTRA_RESULT_BUNDLE)
        val stdout = resultBundle?.getString(TermuxCommandPolicy.EXTRA_STDOUT).orEmpty().take(8_000)
        val stderr = resultBundle?.getString(TermuxCommandPolicy.EXTRA_STDERR).orEmpty().take(4_000)
        val exitCode = resultBundle?.getInt(TermuxCommandPolicy.EXTRA_EXIT_CODE, -1) ?: -1
        val errMsg = resultBundle?.getString(TermuxCommandPolicy.EXTRA_ERRMSG).orEmpty()

        val combinedStderr = listOf(stderr, errMsg).filter { it.isNotBlank() }.joinToString("\n")
        val finalStatus = if (exitCode == 0 && errMsg.isBlank()) ProposalStatus.EXECUTED else ProposalStatus.FAILED

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                chatRepository.updateTermuxProposal(messageId, proposalId) { prop ->
                    prop.copy(
                        status = finalStatus,
                        exitCode = exitCode,
                        stdout = stdout,
                        stderr = combinedStderr
                    )
                }
                activityLog.record(
                    type = ActivityEventType.TERMUX,
                    title = "Termux command finished (exit=$exitCode)",
                    detail = buildString {
                        if (stdout.isNotBlank()) appendLine("stdout:\n${stdout.take(1000)}")
                        if (combinedStderr.isNotBlank()) appendLine("stderr:\n${combinedStderr.take(1000)}")
                    }.trim(),
                    conversationId = conversationId
                )
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_RESULT = "com.mrx7014.aivo.action.TERMUX_COMMAND_RESULT"
        const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
        const val EXTRA_PROPOSAL_ID = "extra_proposal_id"
    }
}
