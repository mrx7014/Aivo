package com.mrx7014.aivo.ui.screens.chat

import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.repository.UsageRepository

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.attachments.AttachmentProcessor
import com.mrx7014.aivo.core.chat.ChatTitleGenerator
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.core.preferences.RecentModelEntry
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.remote.GeminiNativeClient
import com.mrx7014.aivo.data.repository.ActivityLogStore
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.MemoryRepository
import com.mrx7014.aivo.data.repository.ModelMapper
import com.mrx7014.aivo.data.repository.ModelRepository
import com.mrx7014.aivo.data.repository.PersonaRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.data.repository.SpaceRepository
import com.mrx7014.aivo.domain.model.ActivityEvent
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.Conversation
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.Persona
import com.mrx7014.aivo.domain.model.ProposalStatus
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.TermuxProposal
import com.mrx7014.aivo.service.ActiveGenerationState
import com.mrx7014.aivo.service.GeminiGroundingFailure
import com.mrx7014.aivo.service.GenerationManager
import com.mrx7014.aivo.service.SpaceRuntimeFeedback
import com.mrx7014.aivo.tools.TermuxLaunchResult
import com.mrx7014.aivo.tools.TermuxRunner
import com.mrx7014.aivo.ui.components.FriendlyModelName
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
    val openAiSpaces: List<SpaceConfig> = emptyList(),
    val favoriteModels: List<AiModel> = emptyList(),
    val recentModels: List<RecentModelEntry> = emptyList(),
    val liveModelsByProviderId: Map<String, List<AiModel>> = emptyMap(),
    val activeSpace: SpaceConfig? = null,
    val spaceFeedback: SpaceRuntimeFeedback? = null,
    val isDirectGeminiActive: Boolean = false,
    val geminiGroundingFailure: GeminiGroundingFailure? = null,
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
    val autoSpeakCandidate: ChatMessage? = null,
    val activeProviderLimitWarning: UsageLimitEvaluation? = null
)

private data class ChatConfigBundle(
    val providers: List<ProviderConfig>,
    val personas: List<Persona>,
    val settings: UserSettings,
    val allSpaces: List<SpaceConfig>,
    val openAiSpaces: List<SpaceConfig>,
    val favoriteModels: List<AiModel> = emptyList(),
    val liveModelsByProviderId: Map<String, List<AiModel>> = emptyMap(),
    val providerLimitEvaluations: Map<String, UsageLimitEvaluation> = emptyMap()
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
    val activeStates: Map<String, ActiveGenerationState>,
    val spaceFeedbackByConv: Map<String, SpaceRuntimeFeedback>,
    val geminiGroundingFailures: Map<String, GeminiGroundingFailure>,
    val pendingSpaceId: String?,
    val pendingModelOverride: Pair<String, String>? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val providerRepository: ProviderRepository,
    private val personaRepository: PersonaRepository,
    private val modelRepository: ModelRepository,
    private val memoryRepository: MemoryRepository,
    private val spaceRepository: SpaceRepository,
    private val usageRepository: UsageRepository,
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
    private val pendingSpaceIdFlow = MutableStateFlow<String?>(null)
    private val pendingModelOverrideFlow = MutableStateFlow<Pair<String, String>?>(null)
    private val liveModelsByProviderFlow = MutableStateFlow<Map<String, List<AiModel>>>(emptyMap())
    private val ephemeralFlow = MutableStateFlow(ChatEphemeralState())

    init {
        viewModelScope.launch {
            personaRepository.ensureDefaultPersonas()
            // Enforce Gemini API 2-year chat history retention cap on startup
            runCatching { chatRepository.purgeExpiredGeminiGroundedMessages() }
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

    private val runtimeFeedbackFlow = combine(
        generationManager.spaceFeedbackByConversation,
        generationManager.geminiGroundingFailures
    ) { spaceFb, geminiFailures ->
        spaceFb to geminiFailures
    }

    private val pendingSelectionFlow = combine(
        pendingSpaceIdFlow,
        pendingModelOverrideFlow
    ) { spaceId, modelOverride ->
        spaceId to modelOverride
    }

    private val generationBundleFlow = combine(
        isGhostModeFlow,
        generationManager.ghostMessages,
        generationManager.activeStates,
        runtimeFeedbackFlow,
        pendingSelectionFlow
    ) { isGhost, ghostMsgs, activeStates, feedbackPair, pendingPair ->
        GenerationSessionBundle(
            isGhost = isGhost,
            ghostMessages = ghostMsgs,
            activeStates = activeStates,
            spaceFeedbackByConv = feedbackPair.first,
            geminiGroundingFailures = feedbackPair.second,
            pendingSpaceId = pendingPair.first,
            pendingModelOverride = pendingPair.second
        )
    }

    private val modelPickerCatalogFlow = combine(
        modelRepository.observeFavorites(),
        liveModelsByProviderFlow,
        usageRepository.observeTodayProviderEvaluations()
    ) { favorites, liveMap, limitEvals ->
        Triple(favorites, liveMap, limitEvals)
    }

    private val configBundleFlow = combine(
        providerRepository.observeProviders(),
        personaRepository.observePersonas(),
        preferences.settingsFlow,
        combine(spaceRepository.observeSpaces(), spaceRepository.observeOpenAiSpaces()) { a, b -> a to b },
        modelPickerCatalogFlow
    ) { providers, personas, settings, spacesPair, pickerCatalog ->
        ChatConfigBundle(
            providers = providers,
            personas = personas,
            settings = settings,
            allSpaces = spacesPair.first,
            openAiSpaces = spacesPair.second,
            favoriteModels = pickerCatalog.first,
            liveModelsByProviderId = pickerCatalog.second,
            providerLimitEvaluations = pickerCatalog.third
        )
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
        val spacesById = config.allSpaces.associateBy { it.id }

        val activeSpace = if (settings.uncensoredMode) {
            null
        } else {
            val resolvedSpaceId = if (isGhost) {
                genBundle.pendingSpaceId
            } else {
                conv?.spaceId ?: genBundle.pendingSpaceId
            }
            resolvedSpaceId?.let { spacesById[it] }
        }

        val overridePair = genBundle.pendingModelOverride
        val resolvedProviderId = when {
            isGhost -> overridePair?.first ?: settings.activeProviderId
            conv?.providerId != null -> conv.providerId
            else -> overridePair?.first ?: settings.activeProviderId
        }
        val selectedProvider = providers.firstOrNull { it.id == resolvedProviderId }
            ?: providers.firstOrNull()
        val isDirectGemini = !settings.uncensoredMode &&
            activeSpace == null &&
            GeminiNativeClient.isDirectGeminiProvider(selectedProvider)
        val selectedModel = if (activeSpace != null) {
            activeSpace.openaiModelId?.takeIf { it.isNotBlank() } ?: activeSpace.name
        } else {
            val convOrOverrideModel = when {
                isGhost -> overridePair?.second
                conv?.modelId?.isNotBlank() == true -> conv.modelId
                else -> overridePair?.second
            }
            convOrOverrideModel?.takeIf { it.isNotBlank() }
                ?: selectedProvider?.defaultModel?.takeIf { it.isNotBlank() }
                ?: selectedProvider?.preset?.suggestedDefaultModel.orEmpty()
        }
        val selectedPersona = personas.firstOrNull { it.id == (conv?.personaId ?: settings.activePersonaId) }
            ?: personas.firstOrNull { it.isDefault }
            ?: personas.firstOrNull()

        val supportsVision = when {
            settings.uncensoredMode -> true
            activeSpace != null -> activeSpace.supportsAttachments
            else -> selectedProvider != null &&
                modelRepository.isModelKnownVisionCapable(selectedProvider.preset, selectedModel)
        }

        val baseMessages = if (isGhost) genBundle.ghostMessages else persisted
        val activeConvKey = if (isGhost) GenerationManager.GHOST_CONVERSATION_ID else conv?.id
        val activeGen = activeConvKey?.let { genBundle.activeStates[it] }
        val activeFeedback = activeConvKey?.let { genBundle.spaceFeedbackByConv[it] }
        val activeGeminiFailure = activeConvKey?.let { genBundle.geminiGroundingFailures[it] }
        val streaming = activeGen?.streamingMessage
        val mergedMessages = if (streaming != null) {
            baseMessages.filter { it.id != streaming.id } + streaming
        } else {
            baseMessages
        }

        val activeLimitWarning = if (settings.uncensoredMode || activeSpace != null) {
            null
        } else {
            selectedProvider?.id?.let { pid ->
                config.providerLimitEvaluations[pid]?.takeIf { eval ->
                    eval.severity == UsageLimitSeverity.WARNING_80 || eval.severity == UsageLimitSeverity.REACHED
                }
            }
        }

        ChatUiState(
            conversation = if (isGhost) null else conv,
            messages = mergedMessages,
            isGhostMode = isGhost,
            promptTemplates = settings.promptTemplates,
            providers = providers,
            openAiSpaces = config.openAiSpaces,
            favoriteModels = config.favoriteModels,
            recentModels = settings.recentModels,
            liveModelsByProviderId = config.liveModelsByProviderId,
            activeSpace = activeSpace,
            spaceFeedback = activeFeedback,
            isDirectGeminiActive = isDirectGemini,
            geminiGroundingFailure = activeGeminiFailure,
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
            autoSpeakCandidate = ephemeral.autoSpeakCandidate,
            activeProviderLimitWarning = activeLimitWarning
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
            pendingSpaceIdFlow.value = null
            pendingModelOverrideFlow.value = null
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

    /**
     * Switches the provider & model for the CURRENT chat only (never overwrites the global
     * default provider in Settings) and records the pick in recent models.
     */
    fun selectProviderAndModel(providerId: String, modelId: String) {
        val cleanModel = modelId.trim()
        if (providerId.isBlank() || cleanModel.isBlank()) return
        viewModelScope.launch {
            pendingSpaceIdFlow.value = null
            preferences.recordRecentModel(providerId, cleanModel)
            val convId = conversationIdFlow.value
            val currentConv = convId?.let { chatRepository.getConversation(it) }
            if (convId != null && !isGhostModeFlow.value && currentConv?.spaceId == null) {
                pendingModelOverrideFlow.value = null
                chatRepository.updateModelSelection(convId, providerId, cleanModel)
            } else {
                pendingModelOverrideFlow.value = providerId to cleanModel
            }
        }
    }

    fun toggleFavoriteModel(provider: ProviderConfig, modelId: String) {
        val cleanId = modelId.trim()
        if (cleanId.isEmpty()) return
        viewModelScope.launch {
            val currentFavs = uiState.value.favoriteModels
            val existing = currentFavs.firstOrNull {
                it.providerPreset == provider.preset && it.id.equals(cleanId, ignoreCase = true)
            }
            if (existing != null) {
                modelRepository.toggleFavorite(existing)
            } else {
                val verified = VerifiedFreeModels.find(provider.preset, cleanId)
                modelRepository.toggleFavorite(
                    AiModel(
                        id = cleanId,
                        displayName = verified?.displayName ?: FriendlyModelName.format(cleanId),
                        providerPreset = provider.preset,
                        providerId = provider.id,
                        contextLength = verified?.contextLength,
                        supportsVision = verified?.supportsVision == true,
                        supportsTools = verified?.supportsTools == true,
                        supportsReasoning = verified?.supportsReasoning == true,
                        isFreeConfirmed = verified != null,
                        verifiedDate = verified?.verifiedDate,
                        modelPageUrl = verified?.modelPageUrl ?: VerifiedFreeModels.modelPageUrl(provider.preset, cleanId),
                        isFavorite = false
                    )
                )
            }
        }
    }

    fun refreshProviderCatalogsForPicker() {
        val providers = uiState.value.providers
        if (providers.isEmpty()) return
        val favKeys = uiState.value.favoriteModels
            .map { ModelMapper.favoriteKey(it.providerPreset, it.id) }
            .toSet()
        providers.forEach { provider ->
            if (liveModelsByProviderFlow.value.containsKey(provider.id)) return@forEach
            viewModelScope.launch {
                modelRepository.fetchModelsForProvider(provider.id, favKeys).onSuccess { list ->
                    if (list.isNotEmpty()) {
                        liveModelsByProviderFlow.update { current ->
                            current + (provider.id to list.take(80))
                        }
                    }
                }
            }
        }
    }

    fun selectOpenAiSpace(space: SpaceConfig, onConversationCreated: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            if (isGhostModeFlow.value || conversationIdFlow.value == null) {
                pendingSpaceIdFlow.value = space.id
            } else {
                val created = chatRepository.createSpaceConversation(space)
                pendingSpaceIdFlow.value = null
                conversationIdFlow.value = created.id
                onConversationCreated?.invoke(created.id)
            }
        }
    }

    fun switchActiveSpaceToWebView(onOpenSpaceWebView: (spaceId: String, conversationId: String) -> Unit) {
        val space = uiState.value.activeSpace ?: return
        viewModelScope.launch {
            spaceRepository.setUserForcedWebView(space.id, true)
            dismissSpaceFeedback()
            val convId = conversationIdFlow.value ?: chatRepository.getOrCreateSpaceConversation(space).id
            onOpenSpaceWebView(space.id, convId)
        }
    }

    fun redetectActiveSpaceMode(onModeSwitchedToWebView: (spaceId: String, conversationId: String) -> Unit) {
        val space = uiState.value.activeSpace ?: return
        viewModelScope.launch {
            val result = spaceRepository.redetectMode(space.id)
            dismissSpaceFeedback()
            result.onSuccess { detected ->
                if (detected.mode == com.mrx7014.aivo.domain.model.SpaceMode.WEBVIEW ||
                    detected.mode == com.mrx7014.aivo.domain.model.SpaceMode.PENDING
                ) {
                    val convId = conversationIdFlow.value ?: chatRepository.getOrCreateSpaceConversation(space).id
                    onModeSwitchedToWebView(space.id, convId)
                }
            }
        }
    }

    fun savePerSpaceToken(spaceId: String, rawToken: String) {
        viewModelScope.launch {
            spaceRepository.setPerSpaceApiKey(spaceId, rawToken)
            dismissSpaceFeedback()
        }
    }

    fun dismissSpaceFeedback() {
        val activeKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        } ?: return
        generationManager.clearSpaceFeedback(activeKey)
    }

    fun retrySpaceLastTurn() {
        val lastMsg = uiState.value.messages.lastOrNull() ?: return
        dismissSpaceFeedback()
        if (lastMsg.role == MessageRole.ASSISTANT) {
            if (lastMsg.isInterrupted) {
                retryInterruptedMessage(lastMsg)
            } else {
                regenerateMessage(lastMsg)
            }
        } else {
            val convId = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else lastMsg.conversationId
            val space = uiState.value.activeSpace ?: return
            if (generationManager.isGenerating(convId)) return
            generationManager.startGeneration(
                conversationId = convId,
                providerId = null,
                modelId = space.openaiModelId ?: space.name,
                persona = uiState.value.selectedPersona,
                spaceId = space.id,
                isGhost = isGhostModeFlow.value,
                inMemoryHistory = if (isGhostModeFlow.value) generationManager.ghostMessages.value else null
            )
        }
    }

    fun dismissGeminiGroundingFailure() {
        val activeKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        } ?: return
        generationManager.clearGeminiGroundingFailure(activeKey)
    }

    /**
     * Explicit user-initiated fallback when Gemini native Google Search grounding fails:
     * removes the failed error bubble (if present) and retries the same turn with Aivo's
     * WebView search path (`forceWebViewSearch = true`). Never invoked automatically.
     */
    fun retryWithWebViewSearch() {
        val state = uiState.value
        val activeKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        } ?: return
        if (generationManager.isGenerating(activeKey)) return

        dismissGeminiGroundingFailure()
        val providerId = state.selectedProvider?.id
        val modelId = state.selectedModelId.ifBlank { null }
        val lastMsg = state.messages.lastOrNull()

        viewModelScope.launch {
            withContext(NonCancellable) {
                if (isGhostModeFlow.value) {
                    val cleanHistory = if (lastMsg != null && lastMsg.role == MessageRole.ASSISTANT && lastMsg.isError) {
                        generationManager.ghostMessages.value.filterNot { it.id == lastMsg.id }
                    } else {
                        generationManager.ghostMessages.value
                    }
                    generationManager.setGhostMessages(cleanHistory)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        forceWebViewSearch = true,
                        isGhost = true,
                        inMemoryHistory = cleanHistory
                    )
                    return@withContext
                }

                if (lastMsg != null && lastMsg.role == MessageRole.ASSISTANT && lastMsg.isError) {
                    chatRepository.deleteMessage(lastMsg.id)
                }
                generationManager.startGeneration(
                    conversationId = activeKey,
                    providerId = providerId,
                    modelId = modelId,
                    persona = state.selectedPersona,
                    forceWebViewSearch = true,
                    isGhost = false
                )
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
                val activeSpace = if (state.uncensoredMode) null else state.activeSpace
                val spaceId = activeSpace?.id
                if (activeSpace != null && !activeSpace.hasShownPrivacyNotice) {
                    spaceRepository.markPrivacyNoticeShown(activeSpace.id)
                }
                val providerId = if (state.uncensoredMode || activeSpace != null) null else state.selectedProvider?.id
                val modelId = when {
                    state.uncensoredMode -> state.activeUncensoredModel.name
                    activeSpace != null -> activeSpace.openaiModelId?.takeIf { it.isNotBlank() } ?: activeSpace.name
                    else -> state.selectedModelId.ifBlank { null }
                }
                val persona = state.selectedPersona
                if (!isGhostModeFlow.value && !providerId.isNullOrBlank() && !modelId.isNullOrBlank()) {
                    preferences.recordRecentModel(providerId, modelId)
                }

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
                        spaceId = spaceId,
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
                    val created = if (activeSpace != null) {
                        pendingSpaceIdFlow.value = null
                        chatRepository.createSpaceConversation(
                            space = activeSpace,
                            title = title
                        )
                    } else {
                        chatRepository.createConversation(
                            title = title,
                            providerId = providerId,
                            modelId = modelId,
                            personaId = persona?.id ?: preferences.settingsFlow.first().activePersonaId,
                            isUncensored = state.uncensoredMode
                        )
                    }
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
                    spaceId = spaceId ?: existing?.spaceId,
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
                val spaceId = if (state.uncensoredMode) null else state.activeSpace?.id
                val providerId = if (state.uncensoredMode || spaceId != null) null else state.selectedProvider?.id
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
                        spaceId = spaceId,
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
                    spaceId = spaceId,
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
                val spaceId = if (state.uncensoredMode) null else state.activeSpace?.id
                val providerId = if (state.uncensoredMode || spaceId != null) null else state.selectedProvider?.id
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
                        spaceId = spaceId,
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
                    spaceId = spaceId,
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
                val spaceId = if (state.uncensoredMode) null else state.activeSpace?.id
                val providerId = if (state.uncensoredMode || spaceId != null) null else state.selectedProvider?.id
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
                        spaceId = spaceId,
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
                    spaceId = spaceId,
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
