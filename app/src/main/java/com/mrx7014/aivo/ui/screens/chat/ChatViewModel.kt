package com.mrx7014.aivo.ui.screens.chat

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.attachments.AttachmentProcessor
import com.mrx7014.aivo.core.chat.ChatTitleGenerator
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.repository.ActivityLogStore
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
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.service.ActiveGenerationState
import com.mrx7014.aivo.service.GenerationManager
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.tools.TermuxRunner
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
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
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

enum class ChatNotice {
    ATTACHMENT_BINARY_UNSUPPORTED,
    ATTACHMENT_METADATA_ONLY,
    ATTACHMENT_TOO_LARGE,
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
    val voiceEngineComponent: String = "",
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
    val pendingAttachments: List<MessageAttachment> = emptyList(),
    val isProcessingAttachment: Boolean = false,
    val notice: ChatNotice? = null,
    val customNoticeText: String? = null,
    val autoSpeakCandidate: ChatMessage? = null
)

private data class GenerationSessionBundle(
    val isGhost: Boolean,
    val ghostMessages: List<ChatMessage>,
    val activeStates: Map<String, ActiveGenerationState>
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
    private val generationManager: GenerationManager,
    private val activityLogStore: ActivityLogStore,
    private val termuxRunner: TermuxRunner,
    private val endpointTester: EndpointTester,
    private val preferences: AppPreferences
) : ViewModel() {

    val activityEvents: StateFlow<List<ActivityEvent>> = activityLogStore.events

    private val conversationIdFlow = MutableStateFlow<String?>(null)
    private val isGhostModeFlow = MutableStateFlow(false)
    private val ephemeralFlow = MutableStateFlow(ChatEphemeralState())

    init {
        viewModelScope.launch {
            personaRepository.ensureDefaultPersonas()
        }
        viewModelScope.launch {
            generationManager.autoSpeakEvents.collect { msg ->
                val activeConvKey = if (isGhostModeFlow.value) {
                    GenerationManager.GHOST_CONVERSATION_ID
                } else {
                    conversationIdFlow.value
                }
                if (msg.conversationId == activeConvKey) {
                    ephemeralFlow.update { it.copy(autoSpeakCandidate = msg) }
                }
            }
        }
    }

    private val conversationFlow = conversationIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(null) else chatRepository.observeConversation(id)
    }

    private val persistedMessagesFlow = conversationIdFlow.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatRepository.observeMessages(id)
    }

    private val generationBundleFlow = combine(
        isGhostModeFlow,
        generationManager.ghostMessages,
        generationManager.activeStates
    ) { isGhost, ghostMsgs, activeStates ->
        GenerationSessionBundle(isGhost, ghostMsgs, activeStates)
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
        generationBundleFlow,
        ephemeralFlow,
        configBundleFlow
    ) { conv, persisted, genBundle, ephemeral, config ->
        val providers = config.providers
        val personas = config.personas
        val settings = config.settings
        val isGhost = genBundle.isGhost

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

        val baseMessages = if (isGhost) genBundle.ghostMessages else persisted
        val activeConvKey = if (isGhost) GenerationManager.GHOST_CONVERSATION_ID else conv?.id
        val activeGen = activeConvKey?.let { genBundle.activeStates[it] }
        val streaming = activeGen?.streamingMessage
        val mergedMessages = if (streaming != null) {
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
            voiceEngineComponent = settings.voiceEngineComponent,
            autoSpeakReplies = settings.autoSpeakReplies,
            uncensoredMode = settings.uncensoredMode,
            uncensoredWebSearch = settings.uncensoredWebSearch,
            uncensoredSanitizePii = settings.uncensoredSanitizePii,
            chatWebSearchEnabled = settings.chatWebSearchEnabled,
            chatThinkingEnabled = settings.chatThinkingEnabled,
            activeUncensoredModel = settings.activeUncensoredModel,
            queueStatusText = activeGen?.queueStatusText,
            isStreaming = activeGen != null,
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
        // Never cancel active GenerationManager jobs when navigating or switching chats/modes.
        if (ghostMode) {
            isGhostModeFlow.value = true
            conversationIdFlow.value = null
            return
        }
        if (isGhostModeFlow.value) {
            isGhostModeFlow.value = false
        }
        if (conversationIdFlow.value != conversationId) {
            conversationIdFlow.value = conversationId
        }
    }

    fun toggleGhostMode() {
        val next = !isGhostModeFlow.value
        isGhostModeFlow.value = next
        if (next) {
            conversationIdFlow.value = null
        } else if (!generationManager.isGenerating(GenerationManager.GHOST_CONVERSATION_ID)) {
            generationManager.setGhostMessages(emptyList())
        }
    }

    fun clearGhostChat() {
        generationManager.clearGhostSession()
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

    fun attachImage(uri: Uri) = attachImages(listOf(uri))

    fun attachImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            var notice: ChatNotice? = null
            val added = mutableListOf<MessageAttachment>()
            for (uri in uris) {
                attachmentProcessor.processImageUri(uri).fold(
                    onSuccess = { att -> added.add(att) },
                    onFailure = { err ->
                        notice = if (err.message == "FILE_TOO_LARGE") {
                            ChatNotice.ATTACHMENT_TOO_LARGE
                        } else {
                            ChatNotice.ATTACHMENT_READ_ERROR
                        }
                    }
                )
            }
            ephemeralFlow.update {
                it.copy(
                    isProcessingAttachment = false,
                    pendingAttachments = it.pendingAttachments + added,
                    notice = notice ?: it.notice
                )
            }
        }
    }

    fun attachFile(uri: Uri) = attachFiles(listOf(uri))

    fun attachFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            var notice: ChatNotice? = null
            var customNotice: String? = null
            val added = mutableListOf<MessageAttachment>()
            for (uri in uris) {
                attachmentProcessor.processFileUri(uri).fold(
                    onSuccess = { att ->
                        added.add(att)
                        if (att.isMetadataOnly) {
                            notice = ChatNotice.ATTACHMENT_METADATA_ONLY
                            customNotice = att.displayName
                        }
                    },
                    onFailure = { err ->
                        notice = when (err.message) {
                            "FILE_TOO_LARGE" -> ChatNotice.ATTACHMENT_TOO_LARGE
                            "BINARY_UNSUPPORTED" -> ChatNotice.ATTACHMENT_BINARY_UNSUPPORTED
                            else -> ChatNotice.ATTACHMENT_READ_ERROR
                        }
                    }
                )
            }
            ephemeralFlow.update {
                it.copy(
                    isProcessingAttachment = false,
                    pendingAttachments = it.pendingAttachments + added,
                    notice = notice ?: it.notice,
                    customNoticeText = customNotice ?: it.customNoticeText
                )
            }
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

        val currentKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        }
        if (currentKey != null && generationManager.isGenerating(currentKey)) return

        ephemeralFlow.update { it.copy(pendingAttachments = emptyList()) }

        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = uiState.value
                val providerId = if (state.uncensoredMode) null else state.selectedProvider?.id
                val modelId = if (state.uncensoredMode) {
                    state.activeUncensoredModel.name
                } else {
                    state.selectedModelId.ifBlank { null }
                }
                val persona = state.selectedPersona

                if (isGhostModeFlow.value) {
                    val userMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        role = MessageRole.USER,
                        content = trimmed,
                        attachments = attachments,
                        createdAt = System.currentTimeMillis()
                    )
                    val updatedHistory = generationManager.ghostMessages.value + userMsg
                    generationManager.setGhostMessages(updatedHistory)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = persona,
                        isGhost = true,
                        inMemoryHistory = updatedHistory
                    )
                    return@withContext
                }

                val convId = conversationIdFlow.value ?: run {
                    val title = ChatTitleGenerator.draftTitle(
                        userPrompt = trimmed,
                        attachmentName = attachments.firstOrNull()?.displayName
                    )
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

                val existing = chatRepository.getConversation(convId)
                if (existing != null && chatRepository.getMessages(convId).isEmpty() && (trimmed.isNotBlank() || attachments.isNotEmpty())) {
                    val draftTitle = ChatTitleGenerator.draftTitle(
                        userPrompt = trimmed,
                        attachmentName = attachments.firstOrNull()?.displayName
                    )
                    chatRepository.renameConversation(convId, draftTitle)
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
                generationManager.startGeneration(
                    conversationId = convId,
                    providerId = providerId,
                    modelId = modelId,
                    persona = persona,
                    isGhost = false
                )
            }
        }
    }

    fun editUserMessageAndResend(message: ChatMessage, newContent: String) {
        val trimmed = newContent.trim()
        val targetConvId = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else message.conversationId
        if (trimmed.isEmpty() || generationManager.isGenerating(targetConvId)) return

        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = uiState.value
                val providerId = if (state.uncensoredMode) null else state.selectedProvider?.id
                val modelId = if (state.uncensoredMode) {
                    state.activeUncensoredModel.name
                } else {
                    state.selectedModelId.ifBlank { null }
                }
                if (isGhostModeFlow.value) {
                    val updatedHistory = generationManager.ghostMessages.value
                        .filter { it.createdAt <= message.createdAt }
                        .map { if (it.id == message.id) it.copy(content = trimmed) else it }
                    generationManager.setGhostMessages(updatedHistory)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        isGhost = true,
                        inMemoryHistory = updatedHistory
                    )
                    return@withContext
                }

                val updated = message.copy(content = trimmed)
                chatRepository.saveMessage(updated)
                chatRepository.deleteMessagesAfter(message.conversationId, message.createdAt)
                generationManager.startGeneration(
                    conversationId = message.conversationId,
                    providerId = providerId,
                    modelId = modelId,
                    persona = state.selectedPersona,
                    isGhost = false
                )
            }
        }
    }

    /**
     * Non-destructive regeneration: keeps previous assistant versions in Room under the same
     * `branchGroupId` so users can switch between `< 1 / N >` responses freely.
     */
    fun regenerateMessage(assistantMessage: ChatMessage) {
        val targetConvId = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else assistantMessage.conversationId
        if (generationManager.isGenerating(targetConvId)) return

        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = uiState.value
                val providerId = if (state.uncensoredMode) null else state.selectedProvider?.id
                val modelId = if (state.uncensoredMode) {
                    state.activeUncensoredModel.name
                } else {
                    state.selectedModelId.ifBlank { null }
                }
                if (isGhostModeFlow.value) {
                    val priorHistory = generationManager.ghostMessages.value
                        .filter { it.createdAt < assistantMessage.createdAt }
                    generationManager.setGhostMessages(priorHistory)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        isGhost = true,
                        inMemoryHistory = priorHistory
                    )
                    return@withContext
                }

                val convId = assistantMessage.conversationId
                val historyBefore = chatRepository.getMessages(convId)
                    .filter { it.createdAt < assistantMessage.createdAt }
                val branchSlot = chatRepository.prepareBranchForRegenerate(assistantMessage)
                generationManager.startGeneration(
                    conversationId = convId,
                    providerId = providerId,
                    modelId = modelId,
                    persona = state.selectedPersona,
                    isGhost = false,
                    inMemoryHistory = historyBefore,
                    branchSlot = branchSlot
                )
            }
        }
    }

    /**
     * Retries an interrupted assistant reply by discarding the partial interrupted entry
     * and regenerating cleanly from the preceding conversation history.
     */
    fun retryInterruptedMessage(interruptedMessage: ChatMessage) {
        val targetConvId = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else interruptedMessage.conversationId
        if (generationManager.isGenerating(targetConvId)) return

        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = uiState.value
                val providerId = if (state.uncensoredMode) null else state.selectedProvider?.id
                val modelId = if (state.uncensoredMode) {
                    state.activeUncensoredModel.name
                } else {
                    state.selectedModelId.ifBlank { null }
                }
                if (isGhostModeFlow.value) {
                    val priorHistory = generationManager.ghostMessages.value
                        .filter { it.id != interruptedMessage.id && it.createdAt < interruptedMessage.createdAt }
                    generationManager.setGhostMessages(priorHistory)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        isGhost = true,
                        inMemoryHistory = priorHistory
                    )
                    return@withContext
                }

                val convId = interruptedMessage.conversationId
                val historyBefore = chatRepository.getMessages(convId)
                    .filter { it.id != interruptedMessage.id && it.createdAt < interruptedMessage.createdAt }
                chatRepository.deleteMessage(interruptedMessage.id)
                generationManager.startGeneration(
                    conversationId = convId,
                    providerId = providerId,
                    modelId = modelId,
                    persona = state.selectedPersona,
                    isGhost = false,
                    inMemoryHistory = historyBefore
                )
            }
        }
    }

    fun stopStreaming() {
        val activeConvKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        } ?: return
        generationManager.stopGeneration(activeConvKey, persistPartial = true)
    }

    fun testProviderConnection(
        preset: ProviderPreset,
        rawUrl: String,
        modelId: String,
        apiKeyInput: String,
        customName: String,
        onResult: (EndpointTestResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = endpointTester.testEndpoint(
                preset = preset,
                rawUrl = rawUrl,
                modelId = modelId,
                apiKey = apiKeyInput,
                customName = customName
            )
            onResult(res)
        }
    }

    fun saveQuickProvider(
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newApiKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            var resolvedBase = baseUrl.trim()
            var resolvedModel = defaultModel.trim().ifBlank { preset.suggestedDefaultModel }
            var resolvedName = name.trim().ifBlank { preset.displayName }

            val parsed = HuggingFaceUrlParser.parse(resolvedBase, resolvedName, resolvedModel)
            if (parsed != null && (parsed.needsLiveDiscovery || preset == ProviderPreset.HUGGINGFACE)) {
                val (live, _) = if (parsed.needsLiveDiscovery) {
                    endpointTester.resolveInputLive(
                        rawUrl = resolvedBase,
                        customName = resolvedName,
                        customModelId = resolvedModel,
                        apiKey = newApiKey.orEmpty()
                    )
                } else {
                    parsed to emptyList()
                }
                val finalParsed = live ?: parsed
                resolvedBase = finalParsed.baseUrl
                if (resolvedModel.isBlank()) resolvedModel = finalParsed.suggestedModelId
                if (resolvedName.isBlank()) resolvedName = finalParsed.suggestedName
            }

            val saved = providerRepository.saveProvider(
                id = null,
                name = resolvedName,
                preset = preset,
                baseUrl = resolvedBase,
                newApiKey = newApiKey,
                defaultModel = resolvedModel,
                fallbackEnabled = fallbackEnabled,
                priority = priority,
                setAsActive = true
            )
            conversationIdFlow.value?.let { convId ->
                chatRepository.updateModelSelection(convId, saved.id, resolvedModel)
            }
            onSaved()
        }
    }
}
