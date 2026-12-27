package com.mrx7014.aivo.ui.screens.chat

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.attachments.AttachmentProcessor
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.data.repository.ActivityLogStore
import com.mrx7014.aivo.data.repository.BranchSlot
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.MemoryRepository
import com.mrx7014.aivo.data.repository.ModelRepository
import com.mrx7014.aivo.data.repository.PersonaRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.ActivityEvent
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.Conversation
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.tools.TermuxRunner
import com.mrx7014.aivo.tools.ToolRegistry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class ChatNotice {
    ATTACHMENT_BINARY_UNSUPPORTED,
    ATTACHMENT_READ_ERROR,
    MEMORY_SAVED,
    TERMUX_NOT_INSTALLED,
    TERMUX_PERMISSION_REQUIRED,
    TERMUX_EXTERNAL_APPS_HINT
}

data class ChatUiState(
    val conversation: Conversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isGhostMode: Boolean = false,
    val promptTemplates: List<PromptTemplate> = emptyList(),
    val providers: List<ProviderConfig> = emptyList(),
    val selectedProvider: ProviderConfig? = null,
    val selectedModelId: String = "",
    val selectedModelSupportsVision: Boolean = false,
    val personas: List<Persona> = emptyList(),
    val selectedPersona: Persona? = null,
    val pendingAttachments: List<MessageAttachment> = emptyList(),
    val isProcessingAttachment: Boolean = false,
    val voiceLanguage: String = "auto",
    val autoSpeakReplies: Boolean = false,
    val uncensoredMode: Boolean = false,
    val uncensoredWebSearch: Boolean = false,
    val uncensoredSanitizePii: Boolean = true,
    val chatWebSearchEnabled: Boolean = false,
    val chatThinkingEnabled: Boolean = false,
    val activeUncensoredModel: com.mrx7014.aivo.core.preferences.UncensoredModel =
        com.mrx7014.aivo.core.preferences.UncensoredModelsDefaults.XORTRON,
    val queueStatusText: String? = null,
    val isStreaming: Boolean = false,
    val notice: ChatNotice? = null,
    val customNoticeText: String? = null,
    val autoSpeakCandidate: ChatMessage? = null
)

private data class ChatConfigBundle(
    val providers: List<ProviderConfig>,
    val personas: List<Persona>,
    val settings: UserSettings
)

private data class ChatEphemeralState(
    val streamingMessage: ChatMessage? = null,
    val queueStatusText: String? = null,
    val pendingAttachments: List<MessageAttachment> = emptyList(),
    val isProcessingAttachment: Boolean = false,
    val notice: ChatNotice? = null,
    val customNoticeText: String? = null,
    val autoSpeakCandidate: ChatMessage? = null
)

private data class GhostSessionBundle(
    val isGhost: Boolean,
    val ghostMessages: List<ChatMessage>
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val providerRepository: ProviderRepository,
    private val personaRepository: PersonaRepository,
    private val modelRepository: ModelRepository,
    private val memoryRepository: MemoryRepository,
    private val attachmentProcessor: AttachmentProcessor,
    private val toolRegistry: ToolRegistry,
    private val activityLogStore: ActivityLogStore,
    private val termuxRunner: TermuxRunner,
    private val preferences: AppPreferences
) : ViewModel() {

    init {
        viewModelScope.launch {
            personaRepository.ensureDefaultPersonas()
        }
    }

    val activityEvents: StateFlow<List<ActivityEvent>> = activityLogStore.events

    private val conversationIdFlow = MutableStateFlow<String?>(null)
    private val isGhostModeFlow = MutableStateFlow(false)
    private val ghostMessagesFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val ephemeralFlow = MutableStateFlow(ChatEphemeralState())
    private var activeStreamJob: Job? = null

    private val conversationFlow = conversationIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(null) else chatRepository.observeConversation(id)
    }

    private val persistedMessagesFlow = conversationIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatRepository.observeMessages(id)
    }

    private val ghostBundleFlow = combine(isGhostModeFlow, ghostMessagesFlow) { isGhost, msgs ->
        GhostSessionBundle(isGhost, msgs)
    }

    private val configBundleFlow = combine(
        providerRepository.observeProviders(),
        personaRepository.observePersonas(),
        preferences.settingsFlow
    ) { providers, personas, settings ->
        ChatConfigBundle(providers, personas, settings)
    }

    val uiState: StateFlow<ChatUiState> = combine(
        conversationFlow,
        persistedMessagesFlow,
        ghostBundleFlow,
        ephemeralFlow,
        configBundleFlow
    ) { conv, persisted, ghostBundle, ephemeral, config ->
        val providers = config.providers
        val personas = config.personas
        val settings = config.settings
        val isGhost = ghostBundle.isGhost

        val selectedProvider = providers.firstOrNull { it.id == (conv?.providerId ?: settings.activeProviderId) }
            ?: providers.firstOrNull()
        val selectedModel = conv?.modelId?.takeIf { it.isNotBlank() }
            ?: selectedProvider?.defaultModel?.takeIf { it.isNotBlank() }
            ?: selectedProvider?.preset?.suggestedDefaultModel.orEmpty()
        val selectedPersona = personas.firstOrNull { it.id == (conv?.personaId ?: settings.activePersonaId) }
            ?: personas.firstOrNull { it.isDefault }
            ?: personas.firstOrNull()

        val supportsVision = settings.uncensoredMode || (
            selectedProvider != null &&
                modelRepository.isModelKnownVisionCapable(selectedProvider.preset, selectedModel)
            )

        val baseMessages = if (isGhost) ghostBundle.ghostMessages else persisted
        val activeConvKey = if (isGhost) GHOST_CONVERSATION_ID else conv?.id
        val streaming = ephemeral.streamingMessage
        val mergedMessages = if (streaming != null && streaming.conversationId == activeConvKey) {
            baseMessages.filter { it.id != streaming.id } + streaming
        } else {
            baseMessages
        }

        ChatUiState(
            conversation = if (isGhost) null else conv,
            messages = mergedMessages,
            isGhostMode = isGhost,
            promptTemplates = settings.promptTemplates,
            providers = providers,
            selectedProvider = selectedProvider,
            selectedModelId = selectedModel,
            selectedModelSupportsVision = supportsVision,
            personas = personas,
            selectedPersona = selectedPersona,
            pendingAttachments = ephemeral.pendingAttachments,
            isProcessingAttachment = ephemeral.isProcessingAttachment,
            voiceLanguage = settings.voiceLanguage,
            autoSpeakReplies = settings.autoSpeakReplies,
            uncensoredMode = settings.uncensoredMode,
            uncensoredWebSearch = settings.uncensoredWebSearch,
            uncensoredSanitizePii = settings.uncensoredSanitizePii,
            chatWebSearchEnabled = settings.chatWebSearchEnabled,
            chatThinkingEnabled = settings.chatThinkingEnabled,
            activeUncensoredModel = settings.activeUncensoredModel,
            queueStatusText = ephemeral.queueStatusText,
            isStreaming = streaming != null && streaming.conversationId == activeConvKey,
            notice = ephemeral.notice,
            customNoticeText = ephemeral.customNoticeText,
            autoSpeakCandidate = ephemeral.autoSpeakCandidate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    fun toggleChatWebSearch() {
        viewModelScope.launch {
            preferences.setChatWebSearchEnabled(!uiState.value.chatWebSearchEnabled)
        }
    }

    fun toggleChatThinking() {
        viewModelScope.launch {
            preferences.setChatThinkingEnabled(!uiState.value.chatThinkingEnabled)
        }
    }

    fun toggleUncensoredWebSearch() {
        viewModelScope.launch {
            preferences.setUncensoredWebSearch(!uiState.value.uncensoredWebSearch)
        }
    }

    fun toggleUncensoredSanitizePii() {
        viewModelScope.launch {
            preferences.setUncensoredSanitizePii(!uiState.value.uncensoredSanitizePii)
        }
    }

    fun loadConversation(conversationId: String?, ghostMode: Boolean = false) {
        if (ghostMode) {
            if (!isGhostModeFlow.value) {
                activeStreamJob?.cancel()
                activeStreamJob = null
                isGhostModeFlow.value = true
                conversationIdFlow.value = null
                ghostMessagesFlow.value = emptyList()
                ephemeralFlow.update { it.copy(streamingMessage = null, queueStatusText = null) }
            }
            return
        }
        if (isGhostModeFlow.value) {
            isGhostModeFlow.value = false
            ghostMessagesFlow.value = emptyList()
        }
        if (conversationIdFlow.value != conversationId) {
            conversationIdFlow.value = conversationId
        }
    }

    fun toggleGhostMode() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        val next = !isGhostModeFlow.value
        isGhostModeFlow.value = next
        ghostMessagesFlow.value = emptyList()
        if (next) {
            conversationIdFlow.value = null
        }
        ephemeralFlow.update { it.copy(streamingMessage = null, queueStatusText = null) }
    }

    fun addPromptTemplate(command: String, title: String, content: String) {
        if (command.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            preferences.addPromptTemplate(command = command, title = title, promptText = content)
        }
    }

    fun deletePromptTemplate(templateId: String) {
        viewModelScope.launch {
            preferences.deletePromptTemplate(templateId)
        }
    }

    fun selectMessageBranch(message: ChatMessage, targetIndex: Int) {
        if (isGhostModeFlow.value) return
        val groupId = message.branchGroupId?.takeIf { it.isNotBlank() } ?: message.id
        if (targetIndex < 0 || targetIndex >= message.branchTotal) return
        viewModelScope.launch {
            chatRepository.selectMessageBranch(message.conversationId, groupId, targetIndex)
        }
    }

    fun attachSharedUri(uri: Uri, mimeType: String?) {
        if (mimeType?.startsWith("image/", ignoreCase = true) == true) {
            attachImage(uri)
        } else {
            attachFile(uri)
        }
    }

    fun selectProviderAndModel(providerId: String, modelId: String) {
        viewModelScope.launch {
            preferences.setActiveProviderId(providerId)
            val convId = conversationIdFlow.value
            if (convId != null && !isGhostModeFlow.value) {
                chatRepository.updateModelSelection(convId, providerId, modelId)
            }
        }
    }

    fun selectPersona(personaId: String) {
        viewModelScope.launch {
            personaRepository.setActivePersona(personaId)
            val convId = conversationIdFlow.value
            if (convId != null && !isGhostModeFlow.value) {
                chatRepository.updatePersona(convId, personaId)
            }
        }
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            attachmentProcessor.processImageUri(uri).fold(
                onSuccess = { att ->
                    ephemeralFlow.update {
                        it.copy(
                            isProcessingAttachment = false,
                            pendingAttachments = it.pendingAttachments + att
                        )
                    }
                },
                onFailure = {
                    ephemeralFlow.update {
                        it.copy(
                            isProcessingAttachment = false,
                            notice = ChatNotice.ATTACHMENT_READ_ERROR
                        )
                    }
                }
            )
        }
    }

    fun attachFile(uri: Uri) {
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            attachmentProcessor.processFileUri(uri).fold(
                onSuccess = { att ->
                    ephemeralFlow.update {
                        it.copy(
                            isProcessingAttachment = false,
                            pendingAttachments = it.pendingAttachments + att
                        )
                    }
                },
                onFailure = { err ->
                    val notice = if (err.message == "BINARY_UNSUPPORTED") {
                        ChatNotice.ATTACHMENT_BINARY_UNSUPPORTED
                    } else {
                        ChatNotice.ATTACHMENT_READ_ERROR
                    }
                    ephemeralFlow.update {
                        it.copy(
                            isProcessingAttachment = false,
                            notice = notice
                        )
                    }
                }
            )
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        ephemeralFlow.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun approveMemoryProposal(
        messageId: String,
        proposalId: String,
        editedContent: String,
        editedCategory: String
    ) {
        val clean = editedContent.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            memoryRepository.saveMemory(content = clean, category = editedCategory.trim())
            if (!isGhostModeFlow.value) {
                chatRepository.updateMemoryProposal(messageId, proposalId) { prop ->
                    prop.copy(
                        content = clean,
                        category = editedCategory.trim(),
                        status = ProposalStatus.APPROVED
                    )
                }
            }
            ephemeralFlow.update { it.copy(notice = ChatNotice.MEMORY_SAVED) }
        }
    }

    fun dismissMemoryProposal(messageId: String, proposalId: String) {
        if (isGhostModeFlow.value) return
        viewModelScope.launch {
            chatRepository.updateMemoryProposal(messageId, proposalId) { prop ->
                prop.copy(status = ProposalStatus.DISMISSED)
            }
        }
    }

    fun saveManualMemory(content: String, category: String) {
        val clean = content.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            memoryRepository.saveMemory(content = clean, category = category.trim())
            ephemeralFlow.update { it.copy(notice = ChatNotice.MEMORY_SAVED) }
        }
    }

    /**
     * Runs a single TermuxProposal ONLY after an explicit user tap.
     * Returns whether permission request is needed.
     */
    fun runTermuxProposalOnUserTap(
        conversationId: String,
        messageId: String,
        proposal: TermuxProposal
    ): TermuxLaunchResult {
        val result = termuxRunner.runExplicitlyApproved(conversationId, messageId, proposal)
        when (result) {
            TermuxLaunchResult.Dispatched -> {
                if (!isGhostModeFlow.value) {
                    viewModelScope.launch {
                        chatRepository.updateTermuxProposal(messageId, proposal.id) { prop ->
                            prop.copy(status = ProposalStatus.APPROVED, exitCode = null, stdout = "", stderr = "")
                        }
                    }
                }
            }
            TermuxLaunchResult.NotInstalled -> {
                ephemeralFlow.update { it.copy(notice = ChatNotice.TERMUX_NOT_INSTALLED) }
            }
            TermuxLaunchResult.PermissionRequired -> {
                ephemeralFlow.update { it.copy(notice = ChatNotice.TERMUX_PERMISSION_REQUIRED) }
            }
            is TermuxLaunchResult.Failed -> {
                if (!isGhostModeFlow.value) {
                    viewModelScope.launch {
                        chatRepository.updateTermuxProposal(messageId, proposal.id) { prop ->
                            prop.copy(status = ProposalStatus.FAILED, stderr = result.message)
                        }
                    }
                }
                ephemeralFlow.update {
                    it.copy(
                        notice = ChatNotice.TERMUX_EXTERNAL_APPS_HINT,
                        customNoticeText = result.message
                    )
                }
            }
        }
        return result
    }

    fun dismissTermuxProposal(messageId: String, proposalId: String) {
        if (isGhostModeFlow.value) return
        viewModelScope.launch {
            chatRepository.updateTermuxProposal(messageId, proposalId) { prop ->
                prop.copy(status = ProposalStatus.DISMISSED)
            }
        }
    }

    fun clearActivityLog() {
        activityLogStore.clear()
    }

    fun formatSanitizedActivityLog(): String = activityLogStore.formatSanitizedLog()

    fun consumeNotice() {
        ephemeralFlow.update { it.copy(notice = null, customNoticeText = null) }
    }

    fun consumeAutoSpeakCandidate() {
        ephemeralFlow.update { it.copy(autoSpeakCandidate = null) }
    }

    fun sendMessage(
        text: String,
        onConversationCreated: ((String) -> Unit)? = null
    ) {
        val trimmed = text.trim()
        val attachments = ephemeralFlow.value.pendingAttachments
        if (trimmed.isEmpty() && attachments.isEmpty()) return
        if (activeStreamJob?.isActive == true) return

        ephemeralFlow.update { it.copy(pendingAttachments = emptyList()) }

        activeStreamJob = viewModelScope.launch {
            val state = uiState.value
            val providerId = if (state.uncensoredMode) null else state.selectedProvider?.id
            val modelId = if (state.uncensoredMode) state.activeUncensoredModel.name else state.selectedModelId.ifBlank { null }
            val persona = state.selectedPersona

            if (isGhostModeFlow.value) {
                val userMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = GHOST_CONVERSATION_ID,
                    role = MessageRole.USER,
                    content = trimmed,
                    attachments = attachments,
                    createdAt = System.currentTimeMillis()
                )
                val updatedHistory = ghostMessagesFlow.value + userMsg
                ghostMessagesFlow.value = updatedHistory
                val finalMsg = streamReplyForConversation(
                    conversationId = GHOST_CONVERSATION_ID,
                    providerId = providerId,
                    modelId = modelId,
                    persona = persona,
                    persistToDb = false,
                    inMemoryHistory = updatedHistory
                )
                if (finalMsg != null) {
                    ghostMessagesFlow.update { it + finalMsg }
                }
                return@launch
            }

            val convId = conversationIdFlow.value ?: run {
                val fallbackTitle = attachments.firstOrNull()?.displayName ?: "New chat"
                val title = trimmed.lineSequence().firstOrNull()?.take(48)?.ifBlank { fallbackTitle } ?: fallbackTitle
                val created = chatRepository.createConversation(
                    title = title,
                    providerId = providerId,
                    modelId = modelId,
                    personaId = persona?.id ?: preferences.settingsFlow.first().activePersonaId,
                    isUncensored = state.uncensoredMode
                )
                conversationIdFlow.value = created.id
                onConversationCreated?.invoke(created.id)
                created.id
            }

            // Auto-title conversation on first real user message
            val existing = chatRepository.getConversation(convId)
            if (existing != null && chatRepository.getMessages(convId).isEmpty() && trimmed.isNotBlank()) {
                chatRepository.renameConversation(convId, trimmed.lineSequence().first().take(48))
            }

            val userMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = convId,
                role = MessageRole.USER,
                content = trimmed,
                attachments = attachments,
                createdAt = System.currentTimeMillis()
            )
            chatRepository.saveMessage(userMsg)
            streamReplyForConversation(convId, providerId, modelId, persona)
        }
    }

    fun editUserMessageAndResend(message: ChatMessage, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isEmpty() || activeStreamJob?.isActive == true) return

        activeStreamJob = viewModelScope.launch {
            val state = uiState.value
            if (isGhostModeFlow.value) {
                val updatedHistory = ghostMessagesFlow.value
                    .filter { it.createdAt <= message.createdAt }
                    .map { if (it.id == message.id) it.copy(content = trimmed) else it }
                ghostMessagesFlow.value = updatedHistory
                val finalMsg = streamReplyForConversation(
                    conversationId = GHOST_CONVERSATION_ID,
                    providerId = state.selectedProvider?.id,
                    modelId = state.selectedModelId.ifBlank { null },
                    persona = state.selectedPersona,
                    persistToDb = false,
                    inMemoryHistory = updatedHistory
                )
                if (finalMsg != null) {
                    ghostMessagesFlow.update { it + finalMsg }
                }
                return@launch
            }

            val updated = message.copy(content = trimmed)
            chatRepository.saveMessage(updated)
            chatRepository.deleteMessagesAfter(message.conversationId, message.createdAt)
            streamReplyForConversation(
                conversationId = message.conversationId,
                providerId = state.selectedProvider?.id,
                modelId = state.selectedModelId.ifBlank { null },
                persona = state.selectedPersona
            )
        }
    }

    /**
     * Non-destructive regeneration: keeps previous assistant versions in Room under the same
     * `branchGroupId` so users can switch between `< 1 / N >` responses freely.
     */
    fun regenerateMessage(assistantMessage: ChatMessage) {
        if (activeStreamJob?.isActive == true) return
        activeStreamJob = viewModelScope.launch {
            val state = uiState.value
            if (isGhostModeFlow.value) {
                val priorHistory = ghostMessagesFlow.value.filter { it.createdAt < assistantMessage.createdAt }
                ghostMessagesFlow.value = priorHistory
                val finalMsg = streamReplyForConversation(
                    conversationId = GHOST_CONVERSATION_ID,
                    providerId = state.selectedProvider?.id,
                    modelId = state.selectedModelId.ifBlank { null },
                    persona = state.selectedPersona,
                    persistToDb = false,
                    inMemoryHistory = priorHistory
                )
                if (finalMsg != null) {
                    ghostMessagesFlow.update { it + finalMsg }
                }
                return@launch
            }

            val convId = assistantMessage.conversationId
            val historyBefore = chatRepository.getMessages(convId)
                .filter { it.createdAt < assistantMessage.createdAt }
            val branchSlot = chatRepository.prepareBranchForRegenerate(assistantMessage)
            streamReplyForConversation(
                conversationId = convId,
                providerId = state.selectedProvider?.id,
                modelId = state.selectedModelId.ifBlank { null },
                persona = state.selectedPersona,
                persistToDb = true,
                inMemoryHistory = historyBefore,
                branchSlot = branchSlot
            )
        }
    }

    fun stopStreaming() {
        val partial = ephemeralFlow.value.streamingMessage
        activeStreamJob?.cancel()
        activeStreamJob = null
        ephemeralFlow.update { it.copy(streamingMessage = null, queueStatusText = null) }
        if (partial != null && partial.content.isNotBlank()) {
            val finalized = partial.copy(isStreaming = false)
            if (isGhostModeFlow.value) {
                ghostMessagesFlow.update { it + finalized }
            } else {
                viewModelScope.launch {
                    chatRepository.saveMessage(finalized)
                }
            }
        }
    }

    private suspend fun streamReplyForConversation(
        conversationId: String,
        providerId: String?,
        modelId: String?,
        persona: Persona?,
        persistToDb: Boolean = true,
        inMemoryHistory: List<ChatMessage>? = null,
        branchSlot: BranchSlot? = null
    ): ChatMessage? {
        try {
            ephemeralFlow.update {
                it.copy(
                    streamingMessage = ChatMessage(
                        id = "pending",
                        conversationId = conversationId,
                        role = MessageRole.ASSISTANT,
                        content = "",
                        branchGroupId = branchSlot?.branchGroupId,
                        branchIndex = branchSlot?.branchIndex ?: 0,
                        isStreaming = true,
                        createdAt = branchSlot?.createdAt ?: System.currentTimeMillis()
                    ),
                    queueStatusText = null
                )
            }
            val latestSettings = preferences.settingsFlow.first()
            val finalMsg = if (latestSettings.uncensoredMode) {
                chatRepository.streamUncensoredReply(
                    conversationId = conversationId,
                    persona = persona,
                    webSearch = latestSettings.chatWebSearchEnabled,
                    enableThinking = latestSettings.chatThinkingEnabled,
                    sanitizePii = latestSettings.uncensoredSanitizePii,
                    uncensoredModel = latestSettings.activeUncensoredModel,
                    persistToDb = persistToDb,
                    inMemoryHistory = inMemoryHistory,
                    branchSlot = branchSlot,
                    onQueueStatus = { status ->
                        ephemeralFlow.update { it.copy(queueStatusText = status) }
                    },
                    onPartialUpdate = { partial ->
                        ephemeralFlow.update { it.copy(streamingMessage = partial) }
                    }
                )
            } else {
                val toolDefs = toolRegistry.definitionsFor(persona)
                chatRepository.streamAssistantReply(
                    conversationId = conversationId,
                    primaryProviderId = providerId,
                    requestedModelId = modelId,
                    persona = persona,
                    enableWebSearch = latestSettings.chatWebSearchEnabled,
                    enableThinking = latestSettings.chatThinkingEnabled,
                    toolDefinitions = toolDefs,
                    toolCallHandler = { call, convId ->
                        toolRegistry.execute(call, convId, persona)
                    },
                    persistToDb = persistToDb,
                    inMemoryHistory = inMemoryHistory,
                    branchSlot = branchSlot,
                    onPartialUpdate = { partial ->
                        ephemeralFlow.update { it.copy(streamingMessage = partial) }
                    }
                )
            }
            if (!finalMsg.isError && finalMsg.content.isNotBlank() && latestSettings.autoSpeakReplies) {
                ephemeralFlow.update { it.copy(autoSpeakCandidate = finalMsg) }
            }
            return finalMsg
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            ephemeralFlow.update { it.copy(streamingMessage = null, queueStatusText = null) }
        }
    }

    companion object {
        private const val GHOST_CONVERSATION_ID = "ghost-ephemeral-session"
    }
}
