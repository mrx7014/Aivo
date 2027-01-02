package com.mrx7014.aivo.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.UncensoredModel
import com.mrx7014.aivo.data.repository.BranchSlot
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import com.mrx7014.aivo.tools.ToolRegistry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

data class SpaceRuntimeFeedback(
    val conversationId: String,
    val spaceId: String,
    val errorKind: SpaceErrorKind = SpaceErrorKind.NONE,
    val message: String = "",
    val sessionExpiredNotice: String? = null
)

data class GeminiGroundingFailure(
    val conversationId: String,
    val message: String
)

data class ActiveGenerationState(
    val conversationId: String,
    val streamingMessage: ChatMessage,
    val queueStatusText: String? = null,
    val isGhost: Boolean = false,
    val isUncensored: Boolean = false
)

/**
 * Application-scoped manager for active AI response streaming, keyed by conversation ID.
 *
 * - Survives navigating away from ChatScreen, switching tabs/modes, auto-locking Aivo Dark,
 *   and sending the app to the background.
 * - Periodically persists partial text to Room with `isInterrupted = true` so a process death
 *   or timeout never loses generated text; clean completion clears `isInterrupted = false`.
 * - Keeps Ghost (incognito) chats strictly in memory and never touches Room.
 * - Coordinates [GenerationForegroundService] while any generation is active.
 */
@Singleton
class GenerationManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val chatRepository: ChatRepository,
    private val toolRegistry: ToolRegistry,
    private val preferences: AppPreferences
) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val skipPersistOnCancel = ConcurrentHashMap.newKeySet<String>()

    private val _activeStates = MutableStateFlow<Map<String, ActiveGenerationState>>(emptyMap())
    val activeStates: StateFlow<Map<String, ActiveGenerationState>> = _activeStates.asStateFlow()

    private val _ghostMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val ghostMessages: StateFlow<List<ChatMessage>> = _ghostMessages.asStateFlow()

    private val _autoSpeakEvents = MutableSharedFlow<ChatMessage>(extraBufferCapacity = 4)
    val autoSpeakEvents: SharedFlow<ChatMessage> = _autoSpeakEvents.asSharedFlow()

    private val _spaceFeedbackByConversation = MutableStateFlow<Map<String, SpaceRuntimeFeedback>>(emptyMap())
    val spaceFeedbackByConversation: StateFlow<Map<String, SpaceRuntimeFeedback>> =
        _spaceFeedbackByConversation.asStateFlow()

    private val _geminiGroundingFailures = MutableStateFlow<Map<String, GeminiGroundingFailure>>(emptyMap())
    val geminiGroundingFailures: StateFlow<Map<String, GeminiGroundingFailure>> =
        _geminiGroundingFailures.asStateFlow()

    fun clearSpaceFeedback(conversationId: String) {
        _spaceFeedbackByConversation.update { it - conversationId }
    }

    fun clearGeminiGroundingFailure(conversationId: String) {
        _geminiGroundingFailures.update { it - conversationId }
    }

    fun isGenerating(conversationId: String): Boolean =
        activeJobs[conversationId]?.isActive == true

    fun hasActiveGenerations(): Boolean =
        activeJobs.values.any { it.isActive }

    fun setGhostMessages(messages: List<ChatMessage>) {
        _ghostMessages.value = messages
    }

    fun appendGhostMessage(message: ChatMessage) {
        _ghostMessages.update { it + message }
    }

    fun clearGhostSession() {
        stopGeneration(GHOST_CONVERSATION_ID, persistPartial = false)
        _ghostMessages.value = emptyList()
    }

    /**
     * Launches response generation for [conversationId] on the application scope.
     * Snapshots current mode/settings at start so switching modes or locking mid-stream
     * never interferes with the running request.
     */
    fun startGeneration(
        conversationId: String,
        providerId: String?,
        modelId: String?,
        persona: Persona?,
        spaceId: String? = null,
        forceWebViewSearch: Boolean = false,
        isGhost: Boolean = false,
        inMemoryHistory: List<ChatMessage>? = null,
        branchSlot: BranchSlot? = null,
        onCompleted: (suspend (ChatMessage) -> Unit)? = null
    ) {
        if (activeJobs[conversationId]?.isActive == true) return
        skipPersistOnCancel.remove(conversationId)
        clearSpaceFeedback(conversationId)
        clearGeminiGroundingFailure(conversationId)

        val job = appScope.launch {
            val latestSettings = preferences.settingsFlow.first()
            val isUncensored = latestSettings.uncensoredMode
            val uncensoredModel: UncensoredModel = latestSettings.activeUncensoredModel
            val persistToDb = !isGhost

            val initialPlaceholder = ChatMessage(
                id = "pending_$conversationId",
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = "",
                branchGroupId = branchSlot?.branchGroupId,
                branchIndex = branchSlot?.branchIndex ?: 0,
                isStreaming = true,
                createdAt = branchSlot?.createdAt ?: System.currentTimeMillis()
            )
            updateState(
                conversationId,
                ActiveGenerationState(
                    conversationId = conversationId,
                    streamingMessage = initialPlaceholder,
                    queueStatusText = null,
                    isGhost = isGhost,
                    isUncensored = isUncensored
                )
            )
            startForegroundServiceSafely()

            val lastPersistMs = AtomicLong(0L)
            val lastPersistedLen = AtomicLong(0L)
            var latestPartial: ChatMessage? = null

            val handlePartial: suspend (ChatMessage) -> Unit = { partial ->
                latestPartial = partial
                _activeStates.update { map ->
                    val prev = map[conversationId]
                    map + (
                        conversationId to ActiveGenerationState(
                            conversationId = conversationId,
                            streamingMessage = partial,
                            queueStatusText = prev?.queueStatusText,
                            isGhost = isGhost,
                            isUncensored = isUncensored
                        )
                    )
                }

                // Periodic checkpoint persistence for non-Ghost conversations
                if (persistToDb && (partial.content.isNotBlank() || !partial.reasoning.isNullOrBlank())) {
                    val now = System.currentTimeMillis()
                    val currentLen = (partial.content.length + (partial.reasoning?.length ?: 0)).toLong()
                    val elapsedSinceSave = now - lastPersistMs.get()
                    val deltaChars = currentLen - lastPersistedLen.get()
                    if (lastPersistMs.get() == 0L || (elapsedSinceSave >= PERSIST_INTERVAL_MS && deltaChars >= 32L)) {
                        lastPersistMs.set(now)
                        lastPersistedLen.set(currentLen)
                        runCatching {
                            chatRepository.saveMessage(
                                partial.copy(
                                    isStreaming = false,
                                    isInterrupted = true
                                )
                            )
                        }
                    }
                }
            }

            try {
                val finalMsg = if (isUncensored) {
                    chatRepository.streamUncensoredReply(
                        conversationId = conversationId,
                        persona = persona,
                        webSearch = latestSettings.chatWebSearchEnabled,
                        enableThinking = latestSettings.chatThinkingEnabled,
                        sanitizePii = latestSettings.uncensoredSanitizePii,
                        uncensoredModel = uncensoredModel,
                        persistToDb = persistToDb,
                        inMemoryHistory = inMemoryHistory,
                        branchSlot = branchSlot,
                        onQueueStatus = { status ->
                            _activeStates.update { map ->
                                val prev = map[conversationId] ?: return@update map
                                map + (conversationId to prev.copy(queueStatusText = status))
                            }
                        },
                        onPartialUpdate = handlePartial
                    )
                } else if (!spaceId.isNullOrBlank()) {
                    chatRepository.streamSpaceReply(
                        conversationId = conversationId,
                        spaceId = spaceId,
                        persistToDb = persistToDb,
                        inMemoryHistory = inMemoryHistory,
                        branchSlot = branchSlot,
                        onQueueStatus = { status ->
                            _activeStates.update { map ->
                                val prev = map[conversationId] ?: return@update map
                                map + (conversationId to prev.copy(queueStatusText = status))
                            }
                        },
                        onSpaceError = { kind, message ->
                            _spaceFeedbackByConversation.update { map ->
                                val prev = map[conversationId]
                                map + (
                                    conversationId to SpaceRuntimeFeedback(
                                        conversationId = conversationId,
                                        spaceId = spaceId,
                                        errorKind = kind,
                                        message = message,
                                        sessionExpiredNotice = prev?.sessionExpiredNotice
                                    )
                                )
                            }
                        },
                        onSessionExpired = { notice ->
                            _spaceFeedbackByConversation.update { map ->
                                val prev = map[conversationId]
                                map + (
                                    conversationId to SpaceRuntimeFeedback(
                                        conversationId = conversationId,
                                        spaceId = spaceId,
                                        errorKind = prev?.errorKind ?: SpaceErrorKind.NONE,
                                        message = prev?.message.orEmpty(),
                                        sessionExpiredNotice = notice
                                    )
                                )
                            }
                        },
                        onPartialUpdate = handlePartial
                    )
                } else {
                    val toolDefs = toolRegistry.definitionsFor(persona)
                    chatRepository.streamAssistantReply(
                        conversationId = conversationId,
                        primaryProviderId = providerId,
                        requestedModelId = modelId,
                        persona = persona,
                        enableWebSearch = latestSettings.chatWebSearchEnabled,
                        forceWebViewSearch = forceWebViewSearch,
                        enableThinking = latestSettings.chatThinkingEnabled,
                        toolDefinitions = toolDefs,
                        toolCallHandler = { call, convId ->
                            toolRegistry.execute(call, convId, persona)
                        },
                        persistToDb = persistToDb,
                        inMemoryHistory = inMemoryHistory,
                        branchSlot = branchSlot,
                        onGeminiGroundingFailure = { reason ->
                            _geminiGroundingFailures.update { map ->
                                map + (conversationId to GeminiGroundingFailure(conversationId, reason))
                            }
                        },
                        onPartialUpdate = handlePartial
                    )
                }

                if (isGhost) {
                    _ghostMessages.update { it + finalMsg }
                } else if (!finalMsg.isError && finalMsg.content.isNotBlank()) {
                    // 3.5 Generate a short meaningful title automatically after the first exchange
                    runCatching {
                        val allMessages = chatRepository.getMessages(conversationId)
                        val userMessages = allMessages.filter { it.role == MessageRole.USER }
                        val assistantMessages = allMessages.filter { it.role == MessageRole.ASSISTANT && !it.isError }
                        if (userMessages.size == 1 && assistantMessages.size == 1) {
                            val firstUser = userMessages.first()
                            val smartTitle = com.mrx7014.aivo.core.chat.ChatTitleGenerator.generateTitle(
                                userPrompt = firstUser.content,
                                assistantReply = finalMsg.content,
                                attachmentName = firstUser.attachments.firstOrNull()?.displayName
                            )
                            val existingConv = chatRepository.getConversation(conversationId)
                            if (smartTitle.isNotBlank() && existingConv != null && existingConv.title != smartTitle) {
                                chatRepository.renameConversation(conversationId, smartTitle)
                            }
                        }
                    }

                    // 22: Background completion notification with inline reply (NEVER for Ghost or Uncensored)
                    runCatching {
                        val conv = chatRepository.getConversation(conversationId)
                        if (conv != null && !conv.isUncensored && !isUncensored) {
                            ReplyNotificationHelper.postReplyFinishedNotification(
                                context = context,
                                conversationId = conversationId,
                                conversationTitle = conv.title,
                                replyContent = finalMsg.content,
                                isGhost = false,
                                isUncensored = false
                            )
                        }
                    }
                }
                onCompleted?.invoke(finalMsg)

                if (!finalMsg.isError && finalMsg.content.isNotBlank() && latestSettings.autoSpeakReplies) {
                    _autoSpeakEvents.tryEmit(finalMsg)
                }
            } catch (ce: CancellationException) {
                val skipPersist = skipPersistOnCancel.remove(conversationId)
                val partial = latestPartial
                if (!skipPersist && partial != null && (partial.content.isNotBlank() || !partial.reasoning.isNullOrBlank())) {
                    val interrupted = partial.copy(isStreaming = false, isInterrupted = true)
                    if (isGhost) {
                        _ghostMessages.update { it + interrupted }
                    } else {
                        withContext(NonCancellable) {
                            runCatching { chatRepository.saveMessage(interrupted) }
                        }
                    }
                }
                throw ce
            } finally {
                skipPersistOnCancel.remove(conversationId)
                removeState(conversationId)
                activeJobs.remove(conversationId)
                stopForegroundServiceIfIdle()
            }
        }

        activeJobs[conversationId] = job
    }

    /**
     * Continues a cut-off assistant reply in-place on the application scope so navigating away
     * or backgrounding does not cancel the continuation.
     */
    fun startContinuation(
        conversationId: String,
        targetMessage: ChatMessage,
        providerId: String?,
        modelId: String?,
        persona: Persona?,
        isGhost: Boolean = false,
        inMemoryHistory: List<ChatMessage>? = null
    ) {
        if (activeJobs[conversationId]?.isActive == true) return
        skipPersistOnCancel.remove(conversationId)

        val job = appScope.launch {
            val latestSettings = preferences.settingsFlow.first()
            val isUncensored = latestSettings.uncensoredMode
            val persistToDb = !isGhost

            updateState(
                conversationId,
                ActiveGenerationState(
                    conversationId = conversationId,
                    streamingMessage = targetMessage.copy(isStreaming = true, isTruncated = false),
                    queueStatusText = null,
                    isGhost = isGhost,
                    isUncensored = isUncensored
                )
            )
            startForegroundServiceSafely()

            var latestPartial: ChatMessage? = null
            val lastPersistMs = AtomicLong(0L)
            try {
                val updated = chatRepository.continueReply(
                    conversationId = conversationId,
                    targetMessage = targetMessage,
                    providerId = providerId,
                    modelId = modelId,
                    persona = persona,
                    persistToDb = persistToDb,
                    inMemoryHistory = inMemoryHistory,
                    onPartialUpdate = { partial ->
                        latestPartial = partial
                        _activeStates.update { map ->
                            map + (
                                conversationId to ActiveGenerationState(
                                    conversationId = conversationId,
                                    streamingMessage = partial,
                                    queueStatusText = null,
                                    isGhost = isGhost,
                                    isUncensored = isUncensored
                                )
                            )
                        }
                        if (persistToDb) {
                            val now = System.currentTimeMillis()
                            if (now - lastPersistMs.get() >= PERSIST_INTERVAL_MS) {
                                lastPersistMs.set(now)
                                runCatching {
                                    chatRepository.saveMessage(partial.copy(isStreaming = false, isInterrupted = true))
                                }
                            }
                        }
                    }
                )
                if (isGhost) {
                    _ghostMessages.update { list ->
                        list.map { if (it.id == targetMessage.id) updated else it }
                    }
                }
            } catch (ce: CancellationException) {
                val partial = latestPartial
                if (partial != null) {
                    val saved = partial.copy(isStreaming = false, isInterrupted = true)
                    if (isGhost) {
                        _ghostMessages.update { list ->
                            list.map { if (it.id == targetMessage.id) saved else it }
                        }
                    } else {
                        withContext(NonCancellable) {
                            runCatching { chatRepository.saveMessage(saved) }
                        }
                    }
                }
                throw ce
            } finally {
                removeState(conversationId)
                activeJobs.remove(conversationId)
                stopForegroundServiceIfIdle()
            }
        }

        activeJobs[conversationId] = job
    }

    fun stopGeneration(conversationId: String, persistPartial: Boolean = true) {
        if (!persistPartial) {
            skipPersistOnCancel.add(conversationId)
        }
        val job = activeJobs.remove(conversationId)
        removeState(conversationId)
        job?.cancel()
        stopForegroundServiceIfIdle()
    }

    fun stopAll() {
        val keys = activeJobs.keys.toList()
        for (key in keys) {
            activeJobs.remove(key)?.cancel()
            removeState(key)
        }
        stopForegroundServiceIfIdle()
    }

    fun handleServiceTimeout() {
        // Persist all partial progress via CancellationException handlers and stop cleanly
        stopAll()
    }

    private fun updateState(conversationId: String, state: ActiveGenerationState) {
        _activeStates.update { it + (conversationId to state) }
    }

    private fun removeState(conversationId: String) {
        _activeStates.update { it - conversationId }
    }

    private fun startForegroundServiceSafely() {
        runCatching {
            val intent = Intent(context, GenerationForegroundService::class.java).apply {
                action = GenerationForegroundService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopForegroundServiceIfIdle() {
        if (!hasActiveGenerations()) {
            runCatching {
                context.stopService(Intent(context, GenerationForegroundService::class.java))
            }
        }
    }

    companion object {
        const val GHOST_CONVERSATION_ID = "ghost-ephemeral-session"
        private const val PERSIST_INTERVAL_MS = 1_500L
    }
}
