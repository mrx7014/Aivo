package com.mrx7014.aivo.ui.screens.chat

import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.repository.SavedBookmarkKind
import com.mrx7014.aivo.data.repository.SavedBookmarkRepository
import com.mrx7014.aivo.data.repository.UsageRepository
import com.mrx7014.aivo.data.repository.UsageSummarySnapshot
import com.mrx7014.aivo.data.repository.UsageTimeRange

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.attachments.AttachmentProcessor
import com.mrx7014.aivo.core.chat.ChatTitleGenerator
import com.mrx7014.aivo.core.chat.ContextWindowEstimate
import com.mrx7014.aivo.core.chat.ContextWindowEstimator
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.ChatDraft
import com.mrx7014.aivo.core.preferences.ChatDraftStore
import com.mrx7014.aivo.core.preferences.ChatScrollPosition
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

enum class ChatNotice {
    ATTACHMENT_BINARY_UNSUPPORTED,
    ATTACHMENT_METADATA_ONLY,
    ATTACHMENT_TOO_LARGE,
    ATTACHMENT_READ_ERROR,
    OFFLINE_SAVED_PENDING,
    OCR_INSERTED,
    OCR_EMPTY,
    OCR_FAILED,
    FOLDER_MOVED,
    MEMORY_SAVED,
    BOOKMARK_SAVED,
    BOOKMARK_REMOVED,
    SUMMARY_FAILED,
    PERSONA_SWITCHED,
    ASK_THREE_CHOSEN,
    TERMUX_NOT_INSTALLED,
    TERMUX_PERMISSION_REQUIRED,
    TERMUX_EXTERNAL_APPS_HINT
}

data class ChatUiState(
    val conversation: Conversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isGhostMode: Boolean = false,
    val activeDraftKey: String = ChatDraftStore.NEW_NORMAL_KEY,
    val draftText: String = "",
    val quotedText: String? = null,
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
    val isRunningOcr: Boolean = false,
    val githubFetchLoading: Boolean = false,
    val githubPreview: com.mrx7014.aivo.core.network.GitHubFetchedPreview? = null,
    val githubErrorKey: String? = null,
    val studyModeState: StudyModeUiState = StudyModeUiState.Idle,
    val suggestedFolder: com.mrx7014.aivo.domain.model.ChatFolder? = null,
    val voiceLanguage: String = "auto",
    val voiceEngineComponent: String = "",
    val autoSpeakReplies: Boolean = false,
    val uncensoredMode: Boolean = false,
    val uncensoredWebSearch: Boolean = false,
    val uncensoredSanitizePii: Boolean = true,
    val chatWebSearchEnabled: Boolean = false,
    val chatThinkingEnabled: Boolean = false,
    val followUpSuggestionsEnabled: Boolean = false,
    val followUpSuggestions: List<String> = emptyList(),
    val bookmarkedMessageIds: Set<String> = emptySet(),
    val contextEstimate: ContextWindowEstimate = ContextWindowEstimate(0, ContextWindowEstimator.DEFAULT_FALLBACK_CONTEXT_TOKENS, 0f, true, true),
    val isSummarizingForNewChat: Boolean = false,
    val askThreeCompletedCount: Int? = null,
    val askThreeActiveGroupId: String? = null,
    val activeUncensoredModel: com.mrx7014.aivo.core.preferences.UncensoredModel =
        com.mrx7014.aivo.core.preferences.UncensoredModelsDefaults.XORTRON,
    val queueStatusText: String? = null,
    val isStreaming: Boolean = false,
    val isOnline: Boolean = true,
    val pendingOfflineMessages: List<ChatMessage> = emptyList(),
    val offlinePendingBannerDismissed: Boolean = false,
    val pinnedMessages: List<ChatMessage> = emptyList(),
    val notice: ChatNotice? = null,
    val customNoticeText: String? = null,
    val autoSpeakCandidate: ChatMessage? = null,
    val activeProviderLimitEvaluation: UsageLimitEvaluation? = null,
    val activeProviderLimitWarning: UsageLimitEvaluation? = null,
    val isSimpleMode: Boolean = false,
    val dismissedHintIds: Set<String> = emptySet()
)

private data class ChatConfigBundle(
    val providers: List<ProviderConfig>,
    val personas: List<Persona>,
    val settings: UserSettings,
    val allSpaces: List<SpaceConfig>,
    val openAiSpaces: List<SpaceConfig>,
    val favoriteModels: List<AiModel> = emptyList(),
    val liveModelsByProviderId: Map<String, List<AiModel>> = emptyMap(),
    val providerLimitEvaluations: Map<String, UsageLimitEvaluation> = emptyMap(),
    val bookmarkedReplyMessageIds: Set<String> = emptySet()
)

private data class ChatEphemeralState(
    val isProcessingAttachment: Boolean = false,
    val isRunningOcr: Boolean = false,
    val githubFetchLoading: Boolean = false,
    val githubPreview: com.mrx7014.aivo.core.network.GitHubFetchedPreview? = null,
    val githubErrorKey: String? = null,
    val studyModeState: StudyModeUiState = StudyModeUiState.Idle,
    val suggestedFolderByConvId: Map<String, com.mrx7014.aivo.domain.model.ChatFolder> = emptyMap(),
    val dismissedFolderSuggestionConvIds: Set<String> = emptySet(),
    val isSummarizingForNewChat: Boolean = false,
    val askThreeCompletedCount: Int? = null,
    val askThreeActiveGroupId: String? = null,
    val followUpsForMessageId: String? = null,
    val followUpSuggestions: List<String> = emptyList(),
    val isOnline: Boolean = true,
    val offlinePendingBannerDismissedForKey: String? = null,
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
    val pendingModelOverride: Pair<String, String>? = null,
    val draftsByKey: Map<String, ChatDraft> = emptyMap()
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
    private val savedBookmarkRepository: SavedBookmarkRepository,
    private val attachmentProcessor: AttachmentProcessor,
    private val generationManager: GenerationManager,
    private val activityLogStore: ActivityLogStore,
    private val termuxRunner: TermuxRunner,
    private val endpointTester: EndpointTester,
    private val connectivityObserver: com.mrx7014.aivo.core.network.ConnectivityObserver,
    private val gitHubLinkFetcher: com.mrx7014.aivo.core.network.GitHubLinkFetcher,
    private val onDeviceOcrEngine: com.mrx7014.aivo.core.ocr.OnDeviceOcrEngine,
    private val preferences: AppPreferences,
    private val draftStore: ChatDraftStore
) : ViewModel() {

    val activityEvents: StateFlow<List<ActivityEvent>> = activityLogStore.events

    private val _selectedUsageRange = MutableStateFlow(UsageTimeRange.TODAY)
    val selectedUsageRange: StateFlow<UsageTimeRange> = _selectedUsageRange.asStateFlow()

    val usageSummary: StateFlow<UsageSummarySnapshot> = _selectedUsageRange
        .flatMapLatest { range -> usageRepository.observeSummary(range) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UsageSummarySnapshot(UsageTimeRange.TODAY)
        )

    private val conversationIdFlow = MutableStateFlow<String?>(null)
    private val isGhostModeFlow = MutableStateFlow(false)
    private val pendingSpaceIdFlow = MutableStateFlow<String?>(null)
    private val pendingModelOverrideFlow = MutableStateFlow<Pair<String, String>?>(null)
    private val liveModelsByProviderFlow = MutableStateFlow<Map<String, List<AiModel>>>(emptyMap())
    private val ephemeralFlow = MutableStateFlow(ChatEphemeralState(isOnline = connectivityObserver.isOnline.value))

    private var followUpJob: Job? = null
    private var lastFollowUpRequestedMsgId: String? = null

    // Stashed normal-chat session state so leaving Private mode restores the exact conversation.
    private var preGhostConversationId: String? = null
    private var preGhostSpaceId: String? = null
    private var preGhostModelOverride: Pair<String, String>? = null

    init {
        viewModelScope.launch {
            connectivityObserver.isOnline.collect { online ->
                ephemeralFlow.update { prev ->
                    prev.copy(
                        isOnline = online,
                        // Re-show the confirmation banner automatically when device comes back online
                        offlinePendingBannerDismissedForKey = if (!prev.isOnline && online) {
                            null
                        } else {
                            prev.offlinePendingBannerDismissedForKey
                        }
                    )
                }
            }
        }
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
                maybeFetchFollowUpSuggestions(msg)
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
        pendingModelOverrideFlow,
        draftStore.drafts
    ) { spaceId, modelOverride, drafts ->
        Triple(spaceId, modelOverride, drafts)
    }

    private val generationBundleFlow = combine(
        isGhostModeFlow,
        generationManager.ghostMessages,
        generationManager.activeStates,
        runtimeFeedbackFlow,
        pendingSelectionFlow
    ) { isGhost, ghostMsgs, activeStates, feedbackPair, pendingTriple ->
        GenerationSessionBundle(
            isGhost = isGhost,
            ghostMessages = ghostMsgs,
            activeStates = activeStates,
            spaceFeedbackByConv = feedbackPair.first,
            geminiGroundingFailures = feedbackPair.second,
            pendingSpaceId = pendingTriple.first,
            pendingModelOverride = pendingTriple.second,
            draftsByKey = pendingTriple.third
        )
    }

    private val bookmarkedReplyIdsFlow = savedBookmarkRepository.observeAll()
        .map { list -> list.filter { it.kind == SavedBookmarkKind.REPLY }.mapTo(mutableSetOf()) { it.messageId } }

    private val modelPickerCatalogFlow = combine(
        modelRepository.observeFavorites(),
        liveModelsByProviderFlow,
        usageRepository.observeTodayProviderEvaluations(),
        bookmarkedReplyIdsFlow
    ) { favorites, liveMap, limitEvals, bookmarkIds ->
        Pair(favorites to liveMap, limitEvals to bookmarkIds)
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
            favoriteModels = pickerCatalog.first.first,
            liveModelsByProviderId = pickerCatalog.first.second,
            providerLimitEvaluations = pickerCatalog.second.first,
            bookmarkedReplyMessageIds = pickerCatalog.second.second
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
            if (baseMessages.any { it.id == streaming.id }) {
                baseMessages.map { if (it.id == streaming.id) streaming else it }
            } else {
                baseMessages + streaming
            }
        } else {
            baseMessages
        }
        val pendingOffline = mergedMessages.filter { it.role == MessageRole.USER && it.isPendingOffline }
        val pinnedMsgs = mergedMessages.filter { it.isPinned && !it.isError }

        val activeDraftKey = ChatDraftStore.keyFor(
            conversationId = if (isGhost) null else (conv?.id ?: conversationIdFlow.value),
            isGhost = isGhost,
            isUncensored = settings.uncensoredMode
        )
        val activeDraft = genBundle.draftsByKey[activeDraftKey] ?: ChatDraft()

        val activeLimitEval = if (settings.uncensoredMode || activeSpace != null) {
            null
        } else {
            selectedProvider?.id?.let { pid -> config.providerLimitEvaluations[pid] }
        }
        val activeLimitWarning = activeLimitEval?.takeIf { eval ->
            eval.severity == UsageLimitSeverity.WARNING_80 || eval.severity == UsageLimitSeverity.REACHED
        }

        val liveForProvider = selectedProvider?.id?.let { config.liveModelsByProviderId[it] }.orEmpty()
        val contextEstimate = ContextWindowEstimator.estimateConversation(
            messages = mergedMessages,
            preset = selectedProvider?.preset,
            modelId = selectedModel,
            liveModels = liveForProvider
        )
        val lastAssistantId = mergedMessages.lastOrNull { it.role == MessageRole.ASSISTANT && !it.isError }?.id
        val visibleFollowUps = if (
            settings.followUpSuggestionsEnabled &&
            activeGen == null &&
            lastAssistantId != null &&
            ephemeral.followUpsForMessageId == lastAssistantId
        ) {
            ephemeral.followUpSuggestions
        } else {
            emptyList()
        }

        val activeSuggestedFolder = if (
            !isGhost && !settings.uncensoredMode &&
            conv != null && conv.folderId == null &&
            conv.id !in ephemeral.dismissedFolderSuggestionConvIds
        ) {
            ephemeral.suggestedFolderByConvId[conv.id]
        } else {
            null
        }

        ChatUiState(
            conversation = if (isGhost) null else conv,
            messages = mergedMessages,
            isGhostMode = isGhost,
            activeDraftKey = activeDraftKey,
            draftText = activeDraft.text,
            quotedText = activeDraft.quotedText,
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
            pendingAttachments = activeDraft.attachments,
            isProcessingAttachment = ephemeral.isProcessingAttachment,
            isRunningOcr = ephemeral.isRunningOcr,
            githubFetchLoading = ephemeral.githubFetchLoading,
            githubPreview = ephemeral.githubPreview,
            githubErrorKey = ephemeral.githubErrorKey,
            studyModeState = ephemeral.studyModeState,
            suggestedFolder = activeSuggestedFolder,
            voiceLanguage = settings.voiceLanguage,
            voiceEngineComponent = settings.voiceEngineComponent,
            autoSpeakReplies = settings.autoSpeakReplies,
            uncensoredMode = settings.uncensoredMode,
            uncensoredWebSearch = settings.uncensoredWebSearch,
            uncensoredSanitizePii = settings.uncensoredSanitizePii,
            chatWebSearchEnabled = settings.chatWebSearchEnabled,
            chatThinkingEnabled = settings.chatThinkingEnabled,
            followUpSuggestionsEnabled = settings.followUpSuggestionsEnabled,
            followUpSuggestions = visibleFollowUps,
            bookmarkedMessageIds = config.bookmarkedReplyMessageIds,
            contextEstimate = contextEstimate,
            isSummarizingForNewChat = ephemeral.isSummarizingForNewChat,
            askThreeCompletedCount = ephemeral.askThreeCompletedCount,
            askThreeActiveGroupId = ephemeral.askThreeActiveGroupId,
            activeUncensoredModel = settings.activeUncensoredModel,
            queueStatusText = activeGen?.queueStatusText,
            isStreaming = activeGen != null || ephemeral.askThreeCompletedCount != null,
            isOnline = ephemeral.isOnline,
            pendingOfflineMessages = pendingOffline,
            offlinePendingBannerDismissed = ephemeral.offlinePendingBannerDismissedForKey == activeDraftKey,
            pinnedMessages = pinnedMsgs,
            notice = ephemeral.notice,
            customNoticeText = ephemeral.customNoticeText,
            autoSpeakCandidate = ephemeral.autoSpeakCandidate,
            activeProviderLimitEvaluation = activeLimitEval,
            activeProviderLimitWarning = activeLimitWarning,
            isSimpleMode = settings.uiComplexityMode == com.mrx7014.aivo.core.preferences.UiComplexityMode.SIMPLE,
            dismissedHintIds = settings.dismissedHintIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    fun dismissHint(hintId: String) {
        viewModelScope.launch { preferences.dismissHint(hintId) }
    }

    fun selectPersona(persona: Persona) {
        viewModelScope.launch {
            personaRepository.setActivePersona(persona.id)
            conversationIdFlow.value?.let { convId ->
                chatRepository.updateConversationPersona(convId, persona.id)
            }
            val prefProvId = persona.preferredProviderId
            val prefModelId = persona.preferredModelId
            if (!prefProvId.isNullOrBlank() && !prefModelId.isNullOrBlank()) {
                val hasProvider = uiState.value.providers.any { it.id == prefProvId }
                if (hasProvider) {
                    selectProviderAndModel(prefProvId, prefModelId)
                }
            }
            ephemeralFlow.update {
                it.copy(
                    notice = ChatNotice.PERSONA_SWITCHED,
                    customNoticeText = persona.name
                )
            }
        }
    }

    fun savePersona(
        id: String?,
        name: String,
        avatar: String,
        systemPrompt: String,
        preferredProviderId: String?,
        preferredModelId: String?
    ) {
        viewModelScope.launch {
            val saved = personaRepository.savePersona(
                id = id,
                name = name,
                avatar = avatar,
                identity = systemPrompt,
                userInfo = "",
                abilities = "",
                allowedTools = setOf(
                    com.mrx7014.aivo.domain.model.AllowedTool.CALCULATOR,
                    com.mrx7014.aivo.domain.model.AllowedTool.WEB_SEARCH,
                    com.mrx7014.aivo.domain.model.AllowedTool.URL_READER,
                    com.mrx7014.aivo.domain.model.AllowedTool.MEMORY_PROPOSE
                ),
                temperature = 0.6f,
                preferredProviderId = preferredProviderId,
                preferredModelId = preferredModelId,
                setAsActive = id == null
            )
            if (id == null) {
                selectPersona(saved)
            }
        }
    }

    fun deletePersona(personaId: String) {
        viewModelScope.launch {
            personaRepository.deletePersona(personaId)
        }
    }

    /**
     * Sends one question to 3 models concurrently inside the current chat, saving all 3 replies as
     * swipeable branches under a shared `branchGroupId` so the user can swipe between them and
     * pick one to continue.
     */
    fun askThreeModels(
        prompt: String,
        choices: List<AskThreeModelChoice>,
        onConversationCreated: ((String) -> Unit)? = null
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || choices.size != 3) return
        val state = uiState.value
        if (state.isGhostMode || state.uncensoredMode || state.activeSpace != null || state.isStreaming) return

        draftStore.clearDraft(currentDraftKey())

        viewModelScope.launch {
            withContext(NonCancellable) {
                ephemeralFlow.update {
                    it.copy(
                        askThreeCompletedCount = 0,
                        askThreeActiveGroupId = null,
                        followUpSuggestions = emptyList(),
                        followUpsForMessageId = null
                    )
                }
                val convId = conversationIdFlow.value ?: run {
                    val title = ChatTitleGenerator.draftTitle(trimmed, null)
                    val first = choices.first()
                    val created = chatRepository.createConversation(
                        title = title,
                        providerId = first.providerId,
                        modelId = first.modelId,
                        personaId = state.selectedPersona?.id,
                        isUncensored = false,
                        providerName = first.providerName
                    )
                    conversationIdFlow.value = created.id
                    onConversationCreated?.invoke(created.id)
                    created.id
                }

                val now = System.currentTimeMillis()
                val userMsg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = trimmed,
                    createdAt = now
                )
                chatRepository.saveMessage(userMsg)

                val history = chatRepository.getMessages(convId)
                val groupId = UUID.randomUUID().toString()
                val completedCounter = AtomicInteger(0)

                coroutineScope {
                    choices.mapIndexed { idx, choice ->
                        async {
                            val res = chatRepository.generateAskThreeSlot(
                                conversationId = convId,
                                providerId = choice.providerId,
                                modelId = choice.modelId,
                                persona = state.selectedPersona,
                                historyMessages = history,
                                branchGroupId = groupId,
                                branchIndex = idx,
                                isSelectedInitially = idx == 0,
                                createdAt = now + 5L
                            )
                            val done = completedCounter.incrementAndGet()
                            ephemeralFlow.update { it.copy(askThreeCompletedCount = done) }
                            res
                        }
                    }.awaitAll()
                }

                ephemeralFlow.update {
                    it.copy(
                        askThreeCompletedCount = null,
                        askThreeActiveGroupId = groupId
                    )
                }
            }
        }
    }

    fun chooseThreeModelReply(message: ChatMessage) {
        val groupId = message.branchGroupId ?: return
        val modelId = message.modelId
        val matchingProvider = uiState.value.providers.firstOrNull {
            it.name.equals(message.providerName, ignoreCase = true)
        }
        if (matchingProvider != null && !modelId.isNullOrBlank()) {
            selectProviderAndModel(matchingProvider.id, modelId)
        }
        ephemeralFlow.update {
            it.copy(
                askThreeActiveGroupId = if (it.askThreeActiveGroupId == groupId) null else it.askThreeActiveGroupId,
                notice = ChatNotice.ASK_THREE_CHOSEN,
                customNoticeText = FriendlyModelName.format(modelId.orEmpty().ifBlank { message.providerName.orEmpty() })
            )
        }
    }

    fun selectUsageRange(range: UsageTimeRange) {
        _selectedUsageRange.value = range
    }

    fun saveProviderDailyLimit(
        providerId: String,
        providerName: String,
        dailyRequestLimit: Int?,
        dailyTokenLimit: Long?
    ) {
        viewModelScope.launch {
            usageRepository.setUserDailyLimits(
                providerId = providerId,
                providerName = providerName,
                dailyRequestLimit = dailyRequestLimit,
                dailyTokenLimit = dailyTokenLimit
            )
        }
    }

    fun resetUsageCounters() {
        viewModelScope.launch {
            usageRepository.resetAllUsage()
        }
    }

    fun toggleReplyBookmark(message: ChatMessage) {
        if (isGhostModeFlow.value || message.content.isBlank()) return
        val convTitle = uiState.value.conversation?.title.orEmpty()
        viewModelScope.launch {
            val saved = savedBookmarkRepository.toggleReplyBookmark(
                conversationId = message.conversationId,
                conversationTitle = convTitle,
                messageId = message.id,
                content = message.content,
                modelId = message.modelId,
                providerName = message.providerName
            )
            ephemeralFlow.update {
                it.copy(notice = if (saved) ChatNotice.BOOKMARK_SAVED else ChatNotice.BOOKMARK_REMOVED)
            }
        }
    }

    fun bookmarkCodeBlock(message: ChatMessage, language: String, code: String) {
        if (isGhostModeFlow.value || code.isBlank()) return
        val convTitle = uiState.value.conversation?.title.orEmpty()
        viewModelScope.launch {
            savedBookmarkRepository.saveCodeBlockBookmark(
                conversationId = message.conversationId,
                conversationTitle = convTitle,
                messageId = message.id,
                language = language,
                code = code,
                modelId = message.modelId,
                providerName = message.providerName
            )
            ephemeralFlow.update { it.copy(notice = ChatNotice.BOOKMARK_SAVED) }
        }
    }

    fun summarizeAndContinueInNewChat(
        continuedTitleTemplate: String,
        handoffPrefix: String,
        onConversationCreated: (String) -> Unit
    ) {
        val state = uiState.value
        val conv = state.conversation ?: return
        if (state.isGhostMode || state.uncensoredMode || state.activeSpace != null) return
        if (ephemeralFlow.value.isSummarizingForNewChat) return

        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isSummarizingForNewChat = true) }
            val result = chatRepository.summarizeConversationForContinuation(
                conversationId = conv.id,
                providerId = state.selectedProvider?.id,
                modelId = state.selectedModelId.ifBlank { null }
            )
            result.fold(
                onSuccess = { summary ->
                    val newTitle = runCatching {
                        String.format(continuedTitleTemplate, conv.title)
                    }.getOrDefault("${conv.title} (Continued)")
                    val created = chatRepository.createConversation(
                        title = newTitle,
                        providerId = state.selectedProvider?.id,
                        modelId = state.selectedModelId.ifBlank { null },
                        personaId = state.selectedPersona?.id,
                        folderId = conv.folderId,
                        isUncensored = false,
                        providerName = state.selectedProvider?.name
                    )
                    chatRepository.saveMessage(
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            conversationId = created.id,
                            role = MessageRole.ASSISTANT,
                            content = "$handoffPrefix$summary",
                            providerName = state.selectedProvider?.name,
                            modelId = state.selectedModelId.ifBlank { null },
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ephemeralFlow.update { it.copy(isSummarizingForNewChat = false) }
                    conversationIdFlow.value = created.id
                    onConversationCreated(created.id)
                },
                onFailure = {
                    ephemeralFlow.update {
                        it.copy(
                            isSummarizingForNewChat = false,
                            notice = ChatNotice.SUMMARY_FAILED
                        )
                    }
                }
            )
        }
    }

    private fun maybeFetchFollowUpSuggestions(completedMsg: ChatMessage) {
        val state = uiState.value
        if (!state.followUpSuggestionsEnabled) return
        if (state.uncensoredMode || state.activeSpace != null) return
        if (completedMsg.role != MessageRole.ASSISTANT || completedMsg.isError || completedMsg.isInterrupted) return
        if (completedMsg.id == lastFollowUpRequestedMsgId) return
        val activeConvKey = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else conversationIdFlow.value
        if (completedMsg.conversationId != activeConvKey) return

        lastFollowUpRequestedMsgId = completedMsg.id
        followUpJob?.cancel()
        followUpJob = viewModelScope.launch {
            val lastUserPrompt = state.messages
                .lastOrNull { it.role == MessageRole.USER && it.createdAt <= completedMsg.createdAt }
                ?.content.orEmpty()
            val suggestions = chatRepository.generateFollowUpSuggestions(
                providerId = state.selectedProvider?.id,
                modelId = state.selectedModelId.ifBlank { null },
                lastUserPrompt = lastUserPrompt,
                lastAssistantReply = completedMsg.content
            )
            if (suggestions.isNotEmpty()) {
                ephemeralFlow.update {
                    it.copy(
                        followUpsForMessageId = completedMsg.id,
                        followUpSuggestions = suggestions
                    )
                }
            }
        }
    }

    private fun currentDraftKey(): String = ChatDraftStore.keyFor(
        conversationId = if (isGhostModeFlow.value) null else conversationIdFlow.value,
        isGhost = isGhostModeFlow.value,
        isUncensored = uiState.value.uncensoredMode
    )

    fun updateDraftText(text: String) {
        draftStore.updateText(currentDraftKey(), text)
    }

    fun setQuotedText(quotedText: String?) {
        draftStore.setQuotedText(currentDraftKey(), quotedText)
    }

    fun saveScrollPosition(draftKey: String, position: ChatScrollPosition) {
        draftStore.saveScrollPosition(draftKey, position)
    }

    fun getSavedScrollPosition(draftKey: String): ChatScrollPosition? =
        draftStore.getScrollPosition(draftKey)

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
            if (!isGhostModeFlow.value) {
                preGhostConversationId = conversationId ?: conversationIdFlow.value
                preGhostSpaceId = pendingSpaceIdFlow.value
                preGhostModelOverride = pendingModelOverrideFlow.value
                isGhostModeFlow.value = true
                conversationIdFlow.value = null
            }
            return
        }
        if (isGhostModeFlow.value) {
            isGhostModeFlow.value = false
            preGhostConversationId = null
            preGhostSpaceId = null
            preGhostModelOverride = null
            if (!generationManager.isGenerating(GenerationManager.GHOST_CONVERSATION_ID)) {
                generationManager.setGhostMessages(emptyList())
                draftStore.clearGhostSession()
            }
        }
        if (conversationIdFlow.value != conversationId) {
            pendingSpaceIdFlow.value = null
            pendingModelOverrideFlow.value = null
            conversationIdFlow.value = conversationId
        }
    }

    /**
     * Toggles Private (Ghost) mode in place.
     * Entering Private saves the active conversation/selection so leaving Private restores the exact
     * same conversation, scroll position, and unsent draft. Private content never touches disk.
     *
     * @return Pair(isNowGhost, restoredConversationId)
     */
    fun toggleGhostMode(): Pair<Boolean, String?> {
        val next = !isGhostModeFlow.value
        if (next) {
            preGhostConversationId = conversationIdFlow.value
            preGhostSpaceId = pendingSpaceIdFlow.value
            preGhostModelOverride = pendingModelOverrideFlow.value
            isGhostModeFlow.value = true
            conversationIdFlow.value = null
            return true to null
        } else {
            val restoredConvId = preGhostConversationId
            val restoredSpaceId = preGhostSpaceId
            val restoredModelOverride = preGhostModelOverride
            preGhostConversationId = null
            preGhostSpaceId = null
            preGhostModelOverride = null

            isGhostModeFlow.value = false
            pendingSpaceIdFlow.value = restoredSpaceId
            pendingModelOverrideFlow.value = restoredModelOverride
            conversationIdFlow.value = restoredConvId

            if (!generationManager.isGenerating(GenerationManager.GHOST_CONVERSATION_ID)) {
                generationManager.setGhostMessages(emptyList())
                draftStore.clearGhostSession()
            }
            return false to restoredConvId
        }
    }

    fun clearGhostChat() {
        generationManager.clearGhostSession()
        draftStore.clearGhostSession()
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

    fun attachSharedUri(uri: Uri, mimeType: String?) = attachSharedUris(listOf(uri), mimeType)

    fun attachSharedUris(uris: List<Uri>, mimeType: String?) {
        if (uris.isEmpty()) return
        if (mimeType?.startsWith("image/", ignoreCase = true) == true) {
            attachImages(uris)
        } else {
            attachFiles(uris)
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
        val targetDraftKey = currentDraftKey()
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            val dataSaver = preferences.settingsFlow.first().dataSaverEnabled
            var notice: ChatNotice? = null
            val added = mutableListOf<MessageAttachment>()
            for (uri in uris) {
                attachmentProcessor.processImageUri(uri, dataSaverEnabled = dataSaver).fold(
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
            if (added.isNotEmpty()) {
                draftStore.addAttachments(targetDraftKey, added)
            }
            ephemeralFlow.update {
                it.copy(
                    isProcessingAttachment = false,
                    notice = notice ?: it.notice
                )
            }
        }
    }

    fun attachFile(uri: Uri) = attachFiles(listOf(uri))

    fun attachFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val targetDraftKey = currentDraftKey()
        viewModelScope.launch {
            ephemeralFlow.update { it.copy(isProcessingAttachment = true) }
            val dataSaver = preferences.settingsFlow.first().dataSaverEnabled
            var notice: ChatNotice? = null
            var customNotice: String? = null
            val added = mutableListOf<MessageAttachment>()
            for (uri in uris) {
                attachmentProcessor.processFileUri(uri, dataSaverEnabled = dataSaver).fold(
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
            if (added.isNotEmpty()) {
                draftStore.addAttachments(targetDraftKey, added)
            }
            ephemeralFlow.update {
                it.copy(
                    isProcessingAttachment = false,
                    notice = notice ?: it.notice,
                    customNoticeText = customNotice ?: it.customNoticeText
                )
            }
        }
    }

    fun removePendingAttachment(attachmentId: String) {
        draftStore.removeAttachment(currentDraftKey(), attachmentId)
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
        val draftKey = currentDraftKey()
        val draft = draftStore.getDraft(draftKey)
        val rawBody = text.trim()
        val trimmed = if (!draft.quotedText.isNullOrBlank()) {
            val quoteBlock = draft.quotedText.lines().joinToString("\n") { "> $it" }
            if (rawBody.isNotEmpty()) "$quoteBlock\n\n$rawBody" else quoteBlock
        } else {
            rawBody
        }
        val attachments = draft.attachments
        if (trimmed.isEmpty() && attachments.isEmpty()) return

        val currentKey = if (isGhostModeFlow.value) {
            GenerationManager.GHOST_CONVERSATION_ID
        } else {
            conversationIdFlow.value
        }
        if (currentKey != null && generationManager.isGenerating(currentKey)) return

        draftStore.clearDraft(draftKey)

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

                val online = connectivityObserver.refreshNow()
                val isLocalEndpoint = !state.uncensoredMode && activeSpace == null &&
                    state.selectedProvider?.baseUrl?.let { raw ->
                        val host = runCatching { java.net.URI(raw).host.orEmpty() }.getOrDefault("")
                        com.mrx7014.aivo.data.remote.LocalNetworkScanner.isPrivateOrLoopbackHost(host)
                    } == true
                val shouldQueueOffline = !online && !isLocalEndpoint

                if (isGhostModeFlow.value) {
                    val userMsg = ChatMessage(
                        id = UUID.randomUUID().toString(),
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        role = MessageRole.USER,
                        content = trimmed,
                        attachments = attachments,
                        isPendingOffline = shouldQueueOffline,
                        createdAt = System.currentTimeMillis()
                    )
                    val updatedHistory = generationManager.ghostMessages.value + userMsg
                    generationManager.setGhostMessages(updatedHistory)
                    if (shouldQueueOffline) {
                        ephemeralFlow.update {
                            it.copy(
                                offlinePendingBannerDismissedForKey = null,
                                notice = ChatNotice.OFFLINE_SAVED_PENDING
                            )
                        }
                        return@withContext
                    }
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
                    isPendingOffline = shouldQueueOffline,
                    createdAt = System.currentTimeMillis()
                )
                chatRepository.saveMessage(userMsg)
                if (shouldQueueOffline) {
                    ephemeralFlow.update {
                        it.copy(
                            offlinePendingBannerDismissedForKey = null,
                            notice = ChatNotice.OFFLINE_SAVED_PENDING
                        )
                    }
                    return@withContext
                }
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

    /**
     * Explicitly triggered ONLY when the user taps "Send now" on the back-online confirmation banner.
     * Never called automatically when connectivity returns.
     */
    fun sendPendingOfflineMessages() {
        val state = uiState.value
        val pending = state.pendingOfflineMessages
        if (pending.isEmpty()) return
        val activeKey = if (state.isGhostMode) GenerationManager.GHOST_CONVERSATION_ID else state.conversation?.id ?: return
        if (generationManager.isGenerating(activeKey)) return

        viewModelScope.launch {
            withContext(NonCancellable) {
                val activeSpace = if (state.uncensoredMode) null else state.activeSpace
                val providerId = if (state.uncensoredMode || activeSpace != null) null else state.selectedProvider?.id
                val modelId = when {
                    state.uncensoredMode -> state.activeUncensoredModel.name
                    activeSpace != null -> activeSpace.openaiModelId?.takeIf { it.isNotBlank() } ?: activeSpace.name
                    else -> state.selectedModelId.ifBlank { null }
                }
                if (state.isGhostMode) {
                    val cleared = generationManager.ghostMessages.value.map { msg ->
                        if (msg.isPendingOffline) msg.copy(isPendingOffline = false) else msg
                    }
                    generationManager.setGhostMessages(cleared)
                    generationManager.startGeneration(
                        conversationId = GenerationManager.GHOST_CONVERSATION_ID,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        spaceId = activeSpace?.id,
                        isGhost = true,
                        inMemoryHistory = cleared
                    )
                } else {
                    pending.forEach { msg ->
                        chatRepository.clearMessagePendingOffline(msg.id)
                    }
                    generationManager.startGeneration(
                        conversationId = activeKey,
                        providerId = providerId,
                        modelId = modelId,
                        persona = state.selectedPersona,
                        spaceId = activeSpace?.id,
                        isGhost = false
                    )
                }
            }
        }
    }

    fun dismissOfflinePendingBanner() {
        ephemeralFlow.update { it.copy(offlinePendingBannerDismissedForKey = currentDraftKey()) }
    }

    fun continueTruncatedMessage(message: ChatMessage) {
        val state = uiState.value
        val activeKey = if (state.isGhostMode) GenerationManager.GHOST_CONVERSATION_ID else message.conversationId
        if (generationManager.isGenerating(activeKey)) return
        val providerId = if (state.uncensoredMode || state.activeSpace != null) null else state.selectedProvider?.id
        val modelId = when {
            state.uncensoredMode -> state.activeUncensoredModel.name
            else -> message.modelId?.takeIf { it.isNotBlank() } ?: state.selectedModelId.ifBlank { null }
        }
        generationManager.startContinuation(
            conversationId = activeKey,
            targetMessage = message,
            providerId = providerId,
            modelId = modelId,
            persona = state.selectedPersona,
            isGhost = state.isGhostMode,
            inMemoryHistory = if (state.isGhostMode) generationManager.ghostMessages.value else null
        )
    }

    fun toggleMessagePinned(message: ChatMessage) {
        val nextPinned = !message.isPinned
        viewModelScope.launch {
            if (isGhostModeFlow.value) {
                generationManager.setGhostMessages(
                    generationManager.ghostMessages.value.map {
                        if (it.id == message.id) it.copy(isPinned = nextPinned) else it
                    }
                )
            } else {
                chatRepository.setMessagePinned(message.id, nextPinned)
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
     * `branchGroupId` so users can swipe or tap `< 1 / N >` between responses freely.
     * Supports passing an explicit [overrideProviderId] / [overrideModelId] for long-press
     * "Regenerate with another model".
     */
    fun regenerateMessage(
        assistantMessage: ChatMessage,
        overrideProviderId: String? = null,
        overrideModelId: String? = null
    ) {
        val targetConvId = if (isGhostModeFlow.value) GenerationManager.GHOST_CONVERSATION_ID else assistantMessage.conversationId
        if (generationManager.isGenerating(targetConvId)) return

        ephemeralFlow.update { it.copy(followUpSuggestions = emptyList(), followUpsForMessageId = null) }

        viewModelScope.launch {
            withContext(NonCancellable) {
                val state = uiState.value
                val spaceId = if (state.uncensoredMode || overrideProviderId != null) null else state.activeSpace?.id
                val providerId = overrideProviderId ?: if (state.uncensoredMode || spaceId != null) null else state.selectedProvider?.id
                val modelId = overrideModelId?.takeIf { it.isNotBlank() } ?: if (state.uncensoredMode) {
                    state.activeUncensoredModel.name
                } else {
                    state.selectedModelId.ifBlank { null }
                }
                if (!isGhostModeFlow.value && !overrideProviderId.isNullOrBlank() && !overrideModelId.isNullOrBlank()) {
                    preferences.recordRecentModel(overrideProviderId, overrideModelId)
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

    // --- Phase 5: GitHub link preview, On-device OCR, Study mode, Local folder suggestion ---

    private var lastStudyTargetMessage: ChatMessage? = null

    fun fetchGitHubPreview(rawUrl: String) {
        ephemeralFlow.update {
            it.copy(githubFetchLoading = true, githubPreview = null, githubErrorKey = null)
        }
        viewModelScope.launch {
            gitHubLinkFetcher.fetchPreview(rawUrl).fold(
                onSuccess = { preview ->
                    ephemeralFlow.update {
                        it.copy(
                            githubFetchLoading = false,
                            githubPreview = preview,
                            githubErrorKey = null
                        )
                    }
                },
                onFailure = { err ->
                    ephemeralFlow.update {
                        it.copy(
                            githubFetchLoading = false,
                            githubPreview = null,
                            githubErrorKey = err.message ?: "FETCH_FAILED"
                        )
                    }
                }
            )
        }
    }

    fun clearGitHubPreview() {
        ephemeralFlow.update {
            it.copy(githubFetchLoading = false, githubPreview = null, githubErrorKey = null)
        }
    }

    fun attachGitHubPreview(preview: com.mrx7014.aivo.core.network.GitHubFetchedPreview) {
        val formatted = preview.formatAsUntrustedDataBlock()
        val attachment = MessageAttachment(
            id = UUID.randomUUID().toString(),
            type = com.mrx7014.aivo.domain.model.AttachmentType.FILE,
            displayName = preview.title.take(80),
            mimeType = "text/plain",
            sizeBytes = formatted.toByteArray(Charsets.UTF_8).size.toLong(),
            localPathOrUri = preview.parsed.canonicalUrl,
            textContent = formatted,
            isMetadataOnly = false
        )
        draftStore.addAttachments(currentDraftKey(), listOf(attachment))
        clearGitHubPreview()
    }

    fun runOnDeviceOcr(uri: Uri, onExtracted: (String) -> Unit) {
        if (ephemeralFlow.value.isRunningOcr) return
        ephemeralFlow.update { it.copy(isRunningOcr = true) }
        viewModelScope.launch {
            onDeviceOcrEngine.extractText(uri).fold(
                onSuccess = { text ->
                    ephemeralFlow.update {
                        it.copy(
                            isRunningOcr = false,
                            notice = if (text.isNotBlank()) ChatNotice.OCR_INSERTED else ChatNotice.OCR_EMPTY,
                            customNoticeText = null
                        )
                    }
                    if (text.isNotBlank()) {
                        onExtracted(text)
                    }
                },
                onFailure = {
                    ephemeralFlow.update {
                        it.copy(
                            isRunningOcr = false,
                            notice = ChatNotice.OCR_FAILED,
                            customNoticeText = null
                        )
                    }
                }
            )
        }
    }

    fun generateStudyMode(message: ChatMessage) {
        lastStudyTargetMessage = message
        ephemeralFlow.update { it.copy(studyModeState = StudyModeUiState.Loading) }
        viewModelScope.launch {
            val snap = uiState.value
            chatRepository.generateStudyDeck(
                providerId = snap.selectedProvider?.id,
                modelId = snap.selectedModelId.ifBlank { null },
                replyText = message.content
            ).fold(
                onSuccess = { deck ->
                    ephemeralFlow.update { it.copy(studyModeState = StudyModeUiState.Ready(deck)) }
                },
                onFailure = {
                    ephemeralFlow.update { it.copy(studyModeState = StudyModeUiState.Error) }
                }
            )
        }
    }

    fun retryStudyMode() {
        lastStudyTargetMessage?.let { generateStudyMode(it) }
    }

    fun dismissStudyMode() {
        ephemeralFlow.update { it.copy(studyModeState = StudyModeUiState.Idle) }
    }

    fun evaluateFolderSuggestion() {
        val snap = uiState.value
        val conv = snap.conversation ?: return
        if (snap.isGhostMode || snap.uncensoredMode || conv.folderId != null) return
        if (conv.id in ephemeralFlow.value.dismissedFolderSuggestionConvIds) return
        val firstUserText = snap.messages.firstOrNull { it.role == MessageRole.USER }?.content.orEmpty()
        if (firstUserText.isBlank()) return

        viewModelScope.launch {
            val folders = chatRepository.observeFolders(isUncensored = false).first()
            if (folders.isEmpty()) return@launch
            val existingConvs = chatRepository.observeConversations(query = "", isUncensored = false).first()
                .filter { it.id != conv.id }
            val suggestion = com.mrx7014.aivo.core.chat.LocalFolderSuggester.suggestFolder(
                chatTitle = conv.title,
                firstUserMessage = firstUserText,
                folders = folders,
                existingConversations = existingConvs
            )
            ephemeralFlow.update { st ->
                val updatedMap = st.suggestedFolderByConvId.toMutableMap()
                if (suggestion != null) {
                    updatedMap[conv.id] = suggestion.folder
                } else {
                    updatedMap.remove(conv.id)
                }
                st.copy(suggestedFolderByConvId = updatedMap)
            }
        }
    }

    fun approveSuggestedFolder() {
        val snap = uiState.value
        val conv = snap.conversation ?: return
        val folder = snap.suggestedFolder ?: return
        viewModelScope.launch {
            chatRepository.assignFolder(conv.id, folder.id)
            ephemeralFlow.update { st ->
                st.copy(
                    suggestedFolderByConvId = st.suggestedFolderByConvId - conv.id,
                    dismissedFolderSuggestionConvIds = st.dismissedFolderSuggestionConvIds + conv.id,
                    notice = ChatNotice.FOLDER_MOVED,
                    customNoticeText = folder.name
                )
            }
        }
    }

    fun dismissSuggestedFolder() {
        val convId = uiState.value.conversation?.id ?: return
        ephemeralFlow.update { st ->
            st.copy(
                suggestedFolderByConvId = st.suggestedFolderByConvId - convId,
                dismissedFolderSuggestionConvIds = st.dismissedFolderSuggestionConvIds + convId
            )
        }
    }
}
