package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.crypto.PiiScrubber
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import com.mrx7014.aivo.data.remote.ChatStreamEvent
import com.mrx7014.aivo.data.remote.OpenAiCompatibleClient
import com.mrx7014.aivo.data.remote.ToolCallAccumulator
import com.mrx7014.aivo.data.remote.dto.ChatCompletionRequestDto
import com.mrx7014.aivo.data.remote.dto.ChatMessageDto
import com.mrx7014.aivo.data.remote.dto.ToolCallDto
import com.mrx7014.aivo.data.remote.dto.ToolCallFunctionDto
import com.mrx7014.aivo.data.remote.dto.ToolDefinitionDto
import com.mrx7014.aivo.data.remote.dto.UncensoredChatRequestDto
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.AllowedTool
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.Conversation
import com.mrx7014.aivo.domain.model.FallbackNotice
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.MemoryEntry
import com.mrx7014.aivo.domain.model.MemoryProposal
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.SystemPromptBuilder
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.domain.model.ToolCallRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class ToolExecutionOutcome(
    val toolCallId: String,
    val toolName: String,
    val resultContent: String,
    val record: ToolCallRecord,
    val termuxProposal: TermuxProposal? = null,
    val memoryProposal: MemoryProposal? = null
)

typealias ToolCallHandler = suspend (
    call: ToolCallAccumulator.AccumulatedToolCall,
    conversationId: String
) -> ToolExecutionOutcome

@Singleton
class ChatRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val personaDao: PersonaDao,
    private val memoryDao: MemoryDao,
    private val providerRepository: ProviderRepository,
    private val apiClient: OpenAiCompatibleClient,
    private val activityLog: ActivityLogStore,
    private val json: Json
) {
    fun observeConversations(query: String = "", isUncensored: Boolean = false): Flow<List<Conversation>> {
        val source = if (query.isBlank()) {
            conversationDao.observeAll(isUncensored)
        } else {
            conversationDao.search(query.trim(), isUncensored)
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    fun observeConversation(id: String): Flow<Conversation?> =
        conversationDao.observeById(id).map { it?.toDomain() }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeForConversation(conversationId).map { list -> list.map { it.toDomain() } }

    suspend fun getConversation(id: String): Conversation? = conversationDao.getById(id)?.toDomain()

    suspend fun getMessages(conversationId: String): List<ChatMessage> =
        messageDao.getForConversation(conversationId).map { it.toDomain() }

    suspend fun createConversation(
        title: String,
        providerId: String?,
        modelId: String?,
        personaId: String?,
        isUncensored: Boolean = false
    ): Conversation {
        val now = System.currentTimeMillis()
        val entity = ConversationEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            providerId = providerId,
            modelId = modelId,
            personaId = personaId,
            isPinned = false,
            isUncensored = isUncensored,
            createdAt = now,
            updatedAt = now,
            lastMessagePreview = ""
        )
        conversationDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun setPinned(conversationId: String, pinned: Boolean) {
        conversationDao.setPinned(conversationId, pinned)
    }

    suspend fun renameConversation(conversationId: String, newTitle: String) {
        if (newTitle.isNotBlank()) {
            conversationDao.rename(conversationId, newTitle.trim(), System.currentTimeMillis())
        }
    }

    suspend fun updateModelSelection(conversationId: String, providerId: String?, modelId: String?) {
        conversationDao.updateModelSelection(conversationId, providerId, modelId, System.currentTimeMillis())
    }

    suspend fun updatePersona(conversationId: String, personaId: String?) {
        conversationDao.updatePersona(conversationId, personaId, System.currentTimeMillis())
    }

    suspend fun deleteConversation(conversationId: String) {
        conversationDao.deleteById(conversationId)
    }

    suspend fun saveMessage(message: ChatMessage) {
        messageDao.upsert(message.toEntity())
        if (message.role == MessageRole.USER || message.role == MessageRole.ASSISTANT) {
            val preview = message.content.replace("\n", " ").trim().take(120)
            conversationDao.updatePreview(message.conversationId, preview, System.currentTimeMillis())
        }
    }

    suspend fun deleteMessagesAfter(conversationId: String, timestamp: Long) {
        messageDao.deleteAfter(conversationId, timestamp)
    }

    suspend fun deleteMessage(messageId: String) {
        messageDao.deleteById(messageId)
    }

    suspend fun updateMemoryProposal(
        messageId: String,
        proposalId: String,
        updater: (MemoryProposal) -> MemoryProposal
    ) {
        val entity = messageDao.getById(messageId) ?: return
        val domain = entity.toDomain()
        val updatedList = domain.memoryProposals.map { prop ->
            if (prop.id == proposalId) updater(prop) else prop
        }
        messageDao.upsert(domain.copy(memoryProposals = updatedList).toEntity())
    }

    suspend fun updateTermuxProposal(
        messageId: String,
        proposalId: String,
        updater: (TermuxProposal) -> TermuxProposal
    ) {
        val entity = messageDao.getById(messageId) ?: return
        val domain = entity.toDomain()
        val updatedList = domain.termuxProposals.map { prop ->
            if (prop.id == proposalId) updater(prop) else prop
        }
        messageDao.upsert(domain.copy(termuxProposals = updatedList).toEntity())
    }

    /**
     * Streams a completion with automatic provider fallback, optional multi-turn tool calling,
     * and full Activity bottom-sheet instrumentation. Never logs API keys.
     */
    suspend fun streamAssistantReply(
        conversationId: String,
        primaryProviderId: String?,
        requestedModelId: String?,
        persona: Persona?,
        toolDefinitions: List<ToolDefinitionDto> = emptyList(),
        toolCallHandler: ToolCallHandler? = null,
        onPartialUpdate: suspend (ChatMessage) -> Unit
    ): ChatMessage {
        val chain = providerRepository.buildFallbackChain(primaryProviderId, requestedModelId)
        val assistantMsgId = UUID.randomUUID().toString()
        val createdAt = System.currentTimeMillis()

        if (chain.isEmpty()) {
            val errorMsg = ChatMessage(
                id = assistantMsgId,
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = "No provider or model configured. Open Settings to add an OpenAI-compatible provider.",
                isError = true,
                createdAt = createdAt
            )
            saveMessage(errorMsg)
            return errorMsg
        }

        val activeMemories = memoryDao.getEnabled().map {
            MemoryEntry(it.id, it.content, it.category, it.isEnabled, it.createdAt, it.updatedAt)
        }
        val historyMessages = getMessages(conversationId)
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .filter { !it.isError }

        val systemPrompt = SystemPromptBuilder.build(persona, activeMemories)
        val wireMessages = mutableListOf<ChatMessageDto>()
        wireMessages.add(ChatMessageDto(role = "system", content = JsonPrimitive(systemPrompt)))
        for (m in historyMessages) {
            wireMessages.add(toWireMessage(m))
        }

        val collectedContent = StringBuilder()
        val collectedReasoning = StringBuilder()
        val collectedToolRecords = mutableListOf<ToolCallRecord>()
        val collectedTermuxProposals = mutableListOf<TermuxProposal>()
        val collectedMemoryProposals = mutableListOf<MemoryProposal>()

        var activeChainIndex = 0
        var fallbackNotice: FallbackNotice? = null
        var firstProviderName = chain.first().first.config.name
        var firstModelId = chain.first().second
        var lastLatencyMs: Long? = null
        var finalError: String? = null
        val maxToolRounds = 6

        var round = 0
        while (round < maxToolRounds) {
            round++
            var roundSucceeded = false
            var pendingToolCalls: List<ToolCallAccumulator.AccumulatedToolCall> = emptyList()

            while (activeChainIndex < chain.size) {
                val (providerWithSecret, modelId) = chain[activeChainIndex]
                val cfg = providerWithSecret.config
                val secretList = listOf(providerWithSecret.apiKey)

                val requestDto = ChatCompletionRequestDto(
                    model = modelId,
                    messages = wireMessages.toList(),
                    temperature = persona?.temperature?.toDouble(),
                    stream = true,
                    tools = toolDefinitions.takeIf { it.isNotEmpty() },
                    toolChoice = if (toolDefinitions.isNotEmpty()) "auto" else null
                )

                activityLog.record(
                    type = ActivityEventType.REQUEST,
                    title = "POST ${cfg.normalizedBaseUrl()}/chat/completions",
                    detail = "provider=${cfg.name} model=$modelId messages=${wireMessages.size} tools=${toolDefinitions.size}",
                    conversationId = conversationId,
                    knownSecrets = secretList
                )

                var receivedVisibleContentThisAttempt = false
                var roundError: ChatStreamEvent.Failed? = null
                val roundContent = StringBuilder()
                val roundReasoning = StringBuilder()

                apiClient.streamChat(
                    baseUrl = cfg.normalizedBaseUrl(),
                    apiKey = providerWithSecret.apiKey,
                    requestDto = requestDto
                ).collect { event ->
                    when (event) {
                        is ChatStreamEvent.Connected -> {
                            activityLog.record(
                                type = ActivityEventType.RESPONSE,
                                title = "Stream connected (${cfg.name} / $modelId)",
                                statusCode = event.httpStatus,
                                durationMs = event.ttfbMs,
                                detail = "TTFB ${event.ttfbMs} ms",
                                conversationId = conversationId,
                                knownSecrets = secretList
                            )
                        }
                        is ChatStreamEvent.QueueStatus -> Unit
                        is ChatStreamEvent.ReasoningDelta -> {
                            roundReasoning.append(event.text)
                            collectedReasoning.append(event.text)
                            onPartialUpdate(
                                ChatMessage(
                                    id = assistantMsgId,
                                    conversationId = conversationId,
                                    role = MessageRole.ASSISTANT,
                                    content = collectedContent.toString(),
                                    reasoning = collectedReasoning.toString(),
                                    providerName = cfg.name,
                                    modelId = modelId,
                                    toolCalls = collectedToolRecords.toList(),
                                    termuxProposals = collectedTermuxProposals.toList(),
                                    memoryProposals = collectedMemoryProposals.toList(),
                                    fallbackNotice = fallbackNotice,
                                    isStreaming = true,
                                    createdAt = createdAt
                                )
                            )
                        }
                        is ChatStreamEvent.ContentDelta -> {
                            receivedVisibleContentThisAttempt = true
                            roundContent.append(event.text)
                            collectedContent.append(event.text)
                            onPartialUpdate(
                                ChatMessage(
                                    id = assistantMsgId,
                                    conversationId = conversationId,
                                    role = MessageRole.ASSISTANT,
                                    content = collectedContent.toString(),
                                    reasoning = collectedReasoning.toString().ifBlank { null },
                                    providerName = cfg.name,
                                    modelId = modelId,
                                    toolCalls = collectedToolRecords.toList(),
                                    termuxProposals = collectedTermuxProposals.toList(),
                                    memoryProposals = collectedMemoryProposals.toList(),
                                    fallbackNotice = fallbackNotice,
                                    isStreaming = true,
                                    createdAt = createdAt
                                )
                            )
                        }
                        is ChatStreamEvent.ToolCallsReady -> {
                            pendingToolCalls = event.toolCalls
                        }
                        is ChatStreamEvent.Completed -> {
                            lastLatencyMs = event.totalLatencyMs
                            providerRepository.updateHealthFromChat(
                                providerId = cfg.id,
                                status = HealthStatus.HEALTHY,
                                latencyMs = event.totalLatencyMs,
                                httpStatus = 200,
                                error = null
                            )
                            val usageNote = event.usage?.let {
                                "tokens: prompt=${it.promptTokens ?: "?"} completion=${it.completionTokens ?: "?"} total=${it.totalTokens ?: "?"}"
                            }.orEmpty()
                            activityLog.record(
                                type = ActivityEventType.RESPONSE,
                                title = "Completed (${cfg.name} / $modelId)",
                                statusCode = 200,
                                durationMs = event.totalLatencyMs,
                                detail = listOfNotNull(
                                    event.finishReason?.let { "finish=$it" },
                                    usageNote.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                conversationId = conversationId,
                                knownSecrets = secretList
                            )
                            if (roundReasoning.isNotBlank()) {
                                activityLog.record(
                                    type = ActivityEventType.REASONING,
                                    title = "Model reasoning (${cfg.name} / $modelId)",
                                    detail = roundReasoning.toString().take(4000),
                                    conversationId = conversationId,
                                    knownSecrets = secretList
                                )
                            }
                            roundSucceeded = true
                        }
                        is ChatStreamEvent.Failed -> {
                            roundError = event
                            val newHealth = if (event.httpStatus == 429 || (event.httpStatus ?: 0) >= 500) {
                                HealthStatus.DEGRADED
                            } else {
                                HealthStatus.ERROR
                            }
                            providerRepository.updateHealthFromChat(
                                providerId = cfg.id,
                                status = newHealth,
                                latencyMs = event.latencyMs,
                                httpStatus = event.httpStatus,
                                error = event.message
                            )
                            activityLog.record(
                                type = ActivityEventType.ERROR,
                                title = "Failed (${cfg.name} / $modelId)",
                                statusCode = event.httpStatus,
                                durationMs = event.latencyMs,
                                detail = event.message,
                                conversationId = conversationId,
                                knownSecrets = secretList
                            )
                        }
                    }
                }

                if (roundSucceeded) break

                val failure = roundError
                val canFallback = !receivedVisibleContentThisAttempt &&
                    (failure == null || failure.isRetryable || failure.httpStatus == 401 || failure.httpStatus == 404) &&
                    activeChainIndex + 1 < chain.size

                if (canFallback) {
                    val nextPair = chain[activeChainIndex + 1]
                    val reason = failure?.httpStatus?.let { "HTTP $it" }
                        ?: failure?.message?.take(60)
                        ?: "Request failed"
                    fallbackNotice = FallbackNotice(
                        fromProviderName = firstProviderName,
                        fromModel = firstModelId,
                        toProviderName = nextPair.first.config.name,
                        toModel = nextPair.second,
                        reason = reason
                    )
                    activityLog.record(
                        type = ActivityEventType.FALLBACK,
                        title = "Fallback: ${cfg.name} → ${nextPair.first.config.name}",
                        statusCode = failure?.httpStatus,
                        detail = "Switched to ${nextPair.second} after: $reason",
                        conversationId = conversationId,
                        knownSecrets = secretList
                    )
                    activeChainIndex++
                } else {
                    finalError = failure?.message ?: "Unknown streaming error"
                    break
                }
            }

            if (!roundSucceeded) break

            if (pendingToolCalls.isNotEmpty() && toolCallHandler != null) {
                val assistantToolDtos = pendingToolCalls.map { tc ->
                    ToolCallDto(
                        id = tc.id.ifBlank { "call_${UUID.randomUUID().toString().take(8)}" },
                        type = "function",
                        function = ToolCallFunctionDto(
                            name = tc.name,
                            arguments = tc.arguments.toString().ifBlank { "{}" }
                        )
                    )
                }
                wireMessages.add(
                    ChatMessageDto(
                        role = "assistant",
                        content = null,
                        toolCalls = assistantToolDtos
                    )
                )

                for (index in pendingToolCalls.indices) {
                    val tc = pendingToolCalls[index]
                    val resolvedId = assistantToolDtos[index].id
                    val normalizedCall = tc.copy(id = resolvedId)
                    val outcome = toolCallHandler(normalizedCall, conversationId)
                    collectedToolRecords.add(outcome.record)
                    outcome.termuxProposal?.let { collectedTermuxProposals.add(it) }
                    outcome.memoryProposal?.let { collectedMemoryProposals.add(it) }
                    wireMessages.add(
                        ChatMessageDto(
                            role = "tool",
                            toolCallId = resolvedId,
                            name = tc.name,
                            content = JsonPrimitive(outcome.resultContent)
                        )
                    )
                }

                val (usedProvider, usedModel) = chain[activeChainIndex.coerceAtMost(chain.lastIndex)]
                onPartialUpdate(
                    ChatMessage(
                        id = assistantMsgId,
                        conversationId = conversationId,
                        role = MessageRole.ASSISTANT,
                        content = collectedContent.toString(),
                        reasoning = collectedReasoning.toString().ifBlank { null },
                        providerName = usedProvider.config.name,
                        modelId = usedModel,
                        toolCalls = collectedToolRecords.toList(),
                        termuxProposals = collectedTermuxProposals.toList(),
                        memoryProposals = collectedMemoryProposals.toList(),
                        fallbackNotice = fallbackNotice,
                        isStreaming = true,
                        createdAt = createdAt
                    )
                )
            } else {
                break
            }
        }

        val (finalProvider, finalModel) = chain[activeChainIndex.coerceAtMost(chain.lastIndex)]
        val finalText = when {
            collectedContent.isNotEmpty() -> collectedContent.toString()
            finalError != null -> finalError
            collectedTermuxProposals.isNotEmpty() || collectedMemoryProposals.isNotEmpty() -> ""
            else -> ""
        }

        val finalMessage = ChatMessage(
            id = assistantMsgId,
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = finalText,
            reasoning = collectedReasoning.toString().ifBlank { null },
            providerName = finalProvider.config.name,
            modelId = finalModel,
            latencyMs = lastLatencyMs,
            toolCalls = collectedToolRecords.toList(),
            termuxProposals = collectedTermuxProposals.toList(),
            memoryProposals = collectedMemoryProposals.toList(),
            fallbackNotice = fallbackNotice,
            isStreaming = false,
            isError = finalError != null && collectedContent.isEmpty(),
            createdAt = createdAt
        )
        saveMessage(finalMessage)
        return finalMessage
    }

    /**
     * Streams a completion directly from the active Uncensored Darkweb model endpoint
     * (default Xortron on `darkc0de-chat.hf.space/v1/chat/completions`, or any user-added Hugging Face model).
     */
    suspend fun streamUncensoredReply(
        conversationId: String,
        persona: Persona?,
        webSearch: Boolean,
        sanitizePii: Boolean,
        uncensoredModel: com.mrx7014.aivo.core.preferences.UncensoredModel =
            com.mrx7014.aivo.core.preferences.UncensoredModelsDefaults.XORTRON,
        onQueueStatus: suspend (String?) -> Unit = {},
        onPartialUpdate: suspend (ChatMessage) -> Unit
    ): ChatMessage {
        val assistantMsgId = UUID.randomUUID().toString()
        val createdAt = System.currentTimeMillis()
        val providerLabel = uncensoredModel.name
        val modelLabel = if (webSearch) "${uncensoredModel.terminalHandle}+web" else uncensoredModel.terminalHandle

        val activeMemories = memoryDao.getEnabled().map {
            MemoryEntry(it.id, it.content, it.category, it.isEnabled, it.createdAt, it.updatedAt)
        }
        val historyMessages = getMessages(conversationId)
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .filter { !it.isError }

        val redactionCounts = linkedMapOf<String, Int>()
        val wireMessages = mutableListOf<ChatMessageDto>()
        if (persona != null || activeMemories.isNotEmpty()) {
            val rawSystem = SystemPromptBuilder.build(persona, activeMemories)
            val cleanSystem = if (sanitizePii) {
                val scrubbed = PiiScrubber.scrub(rawSystem)
                scrubbed.redactionCounts.forEach { (k, v) ->
                    redactionCounts[k] = (redactionCounts[k] ?: 0) + v
                }
                scrubbed.text
            } else {
                rawSystem
            }
            if (cleanSystem.isNotBlank()) {
                wireMessages.add(ChatMessageDto(role = "system", content = JsonPrimitive(cleanSystem)))
            }
        }
        for (m in historyMessages) {
            wireMessages.add(
                toWireMessage(
                    message = m,
                    sanitizePii = sanitizePii,
                    redactionAccumulator = if (sanitizePii) redactionCounts else null
                )
            )
        }

        val scrubNote = if (sanitizePii && redactionCounts.isNotEmpty()) {
            val summary = redactionCounts.entries.joinToString(", ") { "${it.key}×${it.value}" }
            " redacted=[$summary]"
        } else {
            ""
        }

        activityLog.record(
            type = ActivityEventType.REQUEST,
            title = "POST ${uncensoredModel.endpointUrl}",
            detail = "mode=uncensored model=${uncensoredModel.name} messages=${wireMessages.size} web=$webSearch sanitize=$sanitizePii$scrubNote",
            conversationId = conversationId
        )

        val collectedContent = StringBuilder()
        val collectedReasoning = StringBuilder()
        var lastLatencyMs: Long? = null
        var finalError: String? = null

        val requestDto = UncensoredChatRequestDto(
            messages = wireMessages,
            stream = true,
            web = webSearch
        )

        apiClient.streamUncensoredChat(
            requestDto = requestDto,
            endpointUrl = uncensoredModel.endpointUrl
        ).collect { event ->
            when (event) {
                is ChatStreamEvent.Connected -> {
                    activityLog.record(
                        type = ActivityEventType.RESPONSE,
                        title = "Dark link connected ($modelLabel)",
                        statusCode = event.httpStatus,
                        durationMs = event.ttfbMs,
                        detail = "TTFB ${event.ttfbMs} ms",
                        conversationId = conversationId
                    )
                }
                is ChatStreamEvent.QueueStatus -> {
                    val statusLabel = buildString {
                        append(event.state)
                        if (event.position != null && event.position > 0) {
                            append(" #${event.position}")
                        }
                    }
                    onQueueStatus(statusLabel)
                    activityLog.record(
                        type = ActivityEventType.RESPONSE,
                        title = "Queue status: $statusLabel",
                        detail = "state=${event.state} position=${event.position ?: 0}",
                        conversationId = conversationId
                    )
                }
                is ChatStreamEvent.ReasoningDelta -> {
                    onQueueStatus(null)
                    collectedReasoning.append(event.text)
                    onPartialUpdate(
                        ChatMessage(
                            id = assistantMsgId,
                            conversationId = conversationId,
                            role = MessageRole.ASSISTANT,
                            content = collectedContent.toString(),
                            reasoning = collectedReasoning.toString(),
                            providerName = providerLabel,
                            modelId = modelLabel,
                            isStreaming = true,
                            createdAt = createdAt
                        )
                    )
                }
                is ChatStreamEvent.ContentDelta -> {
                    onQueueStatus(null)
                    collectedContent.append(event.text)
                    onPartialUpdate(
                        ChatMessage(
                            id = assistantMsgId,
                            conversationId = conversationId,
                            role = MessageRole.ASSISTANT,
                            content = collectedContent.toString(),
                            reasoning = collectedReasoning.toString().ifBlank { null },
                            providerName = providerLabel,
                            modelId = modelLabel,
                            isStreaming = true,
                            createdAt = createdAt
                        )
                    )
                }
                is ChatStreamEvent.ToolCallsReady -> Unit
                is ChatStreamEvent.Completed -> {
                    onQueueStatus(null)
                    lastLatencyMs = event.totalLatencyMs
                    activityLog.record(
                        type = ActivityEventType.RESPONSE,
                        title = "Completed ($providerLabel / $modelLabel)",
                        statusCode = 200,
                        durationMs = event.totalLatencyMs,
                        detail = event.finishReason?.let { "finish=$it" }.orEmpty(),
                        conversationId = conversationId
                    )
                    if (collectedReasoning.isNotBlank()) {
                        activityLog.record(
                            type = ActivityEventType.REASONING,
                            title = "Model reasoning ($providerLabel)",
                            detail = collectedReasoning.toString().take(4000),
                            conversationId = conversationId
                        )
                    }
                }
                is ChatStreamEvent.Failed -> {
                    onQueueStatus(null)
                    finalError = event.message
                    activityLog.record(
                        type = ActivityEventType.ERROR,
                        title = "Failed ($providerLabel)",
                        statusCode = event.httpStatus,
                        durationMs = event.latencyMs,
                        detail = event.message,
                        conversationId = conversationId
                    )
                }
            }
        }

        val capturedError = finalError
        val finalText = when {
            collectedContent.isNotEmpty() -> collectedContent.toString()
            capturedError != null -> capturedError
            else -> ""
        }

        val finalMessage = ChatMessage(
            id = assistantMsgId,
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = finalText,
            reasoning = collectedReasoning.toString().ifBlank { null },
            providerName = providerLabel,
            modelId = modelLabel,
            latencyMs = lastLatencyMs,
            isStreaming = false,
            isError = finalError != null && collectedContent.isEmpty(),
            createdAt = createdAt
        )
        saveMessage(finalMessage)
        return finalMessage
    }

    private fun toWireMessage(
        message: ChatMessage,
        sanitizePii: Boolean = false,
        redactionAccumulator: MutableMap<String, Int>? = null
    ): ChatMessageDto {
        val roleStr = when (message.role) {
            MessageRole.USER -> "user"
            MessageRole.ASSISTANT -> "assistant"
            MessageRole.SYSTEM -> "system"
            MessageRole.TOOL -> "tool"
        }

        fun maybeScrub(text: String): String {
            if (!sanitizePii || text.isEmpty()) return text
            val scrubbed = PiiScrubber.scrub(text)
            if (redactionAccumulator != null && scrubbed.hasRedactions) {
                scrubbed.redactionCounts.forEach { (k, v) ->
                    redactionAccumulator[k] = (redactionAccumulator[k] ?: 0) + v
                }
            }
            return scrubbed.text
        }

        if (message.role != MessageRole.USER || message.attachments.isEmpty()) {
            return ChatMessageDto(role = roleStr, content = JsonPrimitive(maybeScrub(message.content)))
        }

        val hasImages = message.attachments.any { it.type == AttachmentType.IMAGE && it.base64Data.isNotEmpty() }
        val fileSnippets = message.attachments
            .filter { it.type == AttachmentType.FILE && it.textContent.isNotEmpty() }
            .joinToString("\n\n") { file ->
                val cleanBody = maybeScrub(file.textContent)
                "<untrusted_attached_file name=\"${file.displayName}\" mime=\"${file.mimeType}\">\n$cleanBody\n</untrusted_attached_file>"
            }

        val cleanContent = maybeScrub(message.content)
        val combinedText = buildString {
            if (cleanContent.isNotBlank()) append(cleanContent)
            if (fileSnippets.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(fileSnippets)
            }
        }

        if (!hasImages) {
            return ChatMessageDto(role = roleStr, content = JsonPrimitive(combinedText))
        }

        val parts: JsonArray = buildJsonArray {
            if (combinedText.isNotBlank()) {
                add(
                    buildJsonObject {
                        put("type", "text")
                        put("text", combinedText)
                    }
                )
            }
            for (att in message.attachments) {
                if (att.type == AttachmentType.IMAGE && att.base64Data.isNotEmpty()) {
                    add(
                        buildJsonObject {
                            put("type", "image_url")
                            put(
                                "image_url",
                                buildJsonObject {
                                    put("url", "data:${att.mimeType};base64,${att.base64Data}")
                                }
                            )
                        }
                    )
                }
            }
        }
        return ChatMessageDto(role = roleStr, content = parts)
    }

    suspend fun exportToMarkdown(conversationId: String): String {
        val conv = getConversation(conversationId) ?: return ""
        val msgs = getMessages(conversationId)
        val sb = StringBuilder()
        sb.appendLine("# ${conv.title}")
        sb.appendLine()
        if (!conv.modelId.isNullOrBlank()) {
            sb.appendLine("- **Model:** `${conv.modelId}`")
            sb.appendLine()
        }
        sb.appendLine("---")
        sb.appendLine()
        for (m in msgs) {
            val heading = when (m.role) {
                MessageRole.USER -> "## User"
                MessageRole.ASSISTANT -> "## Assistant" + (m.modelId?.let { " (`$it`)" }.orEmpty())
                MessageRole.SYSTEM -> "## System"
                MessageRole.TOOL -> "## Tool"
            }
            sb.appendLine(heading)
            sb.appendLine()
            if (!m.reasoning.isNullOrBlank()) {
                sb.appendLine("<details><summary>Reasoning</summary>")
                sb.appendLine()
                sb.appendLine(m.reasoning)
                sb.appendLine()
                sb.appendLine("</details>")
                sb.appendLine()
            }
            sb.appendLine(m.content)
            sb.appendLine()
        }
        return SecretRedactor.redact(sb.toString())
    }

    @Serializable
    private data class ExportPayload(
        val app: String = "Aivo",
        val exportedAt: Long,
        val title: String,
        val modelId: String?,
        val messages: List<ExportMessage>
    )

    @Serializable
    private data class ExportMessage(
        val role: String,
        val content: String,
        val reasoning: String? = null,
        val modelId: String? = null,
        val createdAt: Long
    )

    suspend fun exportToJson(conversationId: String): String {
        val conv = getConversation(conversationId) ?: return "{}"
        val msgs = getMessages(conversationId)
        val payload = ExportPayload(
            exportedAt = System.currentTimeMillis(),
            title = conv.title,
            modelId = conv.modelId,
            messages = msgs.map {
                ExportMessage(
                    role = it.role.name.lowercase(),
                    content = it.content,
                    reasoning = it.reasoning,
                    modelId = it.modelId,
                    createdAt = it.createdAt
                )
            }
        )
        return SecretRedactor.redact(json.encodeToString(payload))
    }

    private fun ConversationEntity.toDomain(): Conversation = Conversation(
        id = id,
        title = title,
        providerId = providerId,
        modelId = modelId,
        personaId = personaId,
        isPinned = isPinned,
        isUncensored = isUncensored,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastMessagePreview = lastMessagePreview
    )

    private fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.USER),
        content = content,
        reasoning = reasoning,
        providerName = providerName,
        modelId = modelId,
        latencyMs = latencyMs,
        attachments = runCatching {
            if (attachmentsJson.isBlank()) emptyList()
            else json.decodeFromString<List<MessageAttachment>>(attachmentsJson)
        }.getOrDefault(emptyList()),
        toolCalls = runCatching {
            if (toolCallsJson.isBlank()) emptyList()
            else json.decodeFromString<List<ToolCallRecord>>(toolCallsJson)
        }.getOrDefault(emptyList()),
        termuxProposals = runCatching {
            if (termuxProposalsJson.isBlank()) emptyList()
            else json.decodeFromString<List<TermuxProposal>>(termuxProposalsJson)
        }.getOrDefault(emptyList()),
        memoryProposals = runCatching {
            if (memoryProposalsJson.isBlank()) emptyList()
            else json.decodeFromString<List<MemoryProposal>>(memoryProposalsJson)
        }.getOrDefault(emptyList()),
        fallbackNotice = fallbackNoticeJson?.takeIf { it.isNotBlank() }?.let {
            runCatching { json.decodeFromString<FallbackNotice>(it) }.getOrNull()
        },
        isStreaming = false,
        isError = isError,
        createdAt = createdAt
    )

    private fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role.name,
        content = content,
        reasoning = reasoning,
        providerName = providerName,
        modelId = modelId,
        latencyMs = latencyMs,
        attachmentsJson = if (attachments.isEmpty()) "" else json.encodeToString(attachments),
        toolCallsJson = if (toolCalls.isEmpty()) "" else json.encodeToString(toolCalls),
        termuxProposalsJson = if (termuxProposals.isEmpty()) "" else json.encodeToString(termuxProposals),
        memoryProposalsJson = if (memoryProposals.isEmpty()) "" else json.encodeToString(memoryProposals),
        fallbackNoticeJson = fallbackNotice?.let { json.encodeToString(it) },
        isError = isError,
        createdAt = createdAt
    )
}
