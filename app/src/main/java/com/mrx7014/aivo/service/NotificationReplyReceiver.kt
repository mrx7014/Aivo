package com.mrx7014.aivo.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.PersonaRepository
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Handles inline replies sent directly from the background completion notification shade.
 * Never accepts replies for Private or Uncensored conversations.
 */
@AndroidEntryPoint
class NotificationReplyReceiver : BroadcastReceiver() {

    @Inject
    lateinit var chatRepository: ChatRepository

    @Inject
    lateinit var personaRepository: PersonaRepository

    @Inject
    lateinit var generationManager: GenerationManager

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ReplyNotificationHelper.ACTION_INLINE_REPLY) return
        val convId = intent.getStringExtra(ReplyNotificationHelper.EXTRA_CONVERSATION_ID)
            ?.takeIf { it.isNotBlank() } ?: return
        val notifId = intent.getIntExtra(
            ReplyNotificationHelper.EXTRA_NOTIFICATION_ID,
            ReplyNotificationHelper.notificationIdFor(convId)
        )
        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(ReplyNotificationHelper.KEY_INLINE_REPLY)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() } ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val conv = chatRepository.getConversation(convId) ?: return@launch
                // Strict privacy invariant: never reply inline to Uncensored conversations
                if (conv.isUncensored) return@launch
                if (generationManager.isGenerating(convId)) return@launch

                ReplyNotificationHelper.postSendingState(appContext, convId, notifId)

                val userMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = replyText,
                    createdAt = System.currentTimeMillis()
                )
                chatRepository.saveMessage(userMsg)

                val persona = conv.personaId?.let { personaRepository.getPersona(it) }
                generationManager.startGeneration(
                    conversationId = convId,
                    providerId = conv.providerId,
                    modelId = conv.modelId,
                    persona = persona,
                    spaceId = conv.spaceId,
                    isGhost = false
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
