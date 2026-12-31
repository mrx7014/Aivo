package com.mrx7014.aivo.ui.screens.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.LiveOpenRouterCheck
import com.mrx7014.aivo.data.repository.ModelMapper
import com.mrx7014.aivo.data.repository.ModelRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ModelUseCase
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.VerifiedFreeModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ModelsTab {
    VERIFIED_FREE,
    TOP_MODELS,
    FAVORITES,
    SPACES
}

data class MissingProviderPrompt(
    val preset: ProviderPreset,
    val modelId: String,
    val modelDisplayName: String = ""
)

private data class ModelsInternalState(
    val activeTab: ModelsTab = ModelsTab.VERIFIED_FREE,
    val searchQuery: String = "",
    val selectedUseCase: ModelUseCase? = null,
    val selectedProviderId: String? = null,
    val liveModels: List<AiModel> = emptyList(),
    val isLoadingLive: Boolean = false,
    val liveError: String? = null,
    val filterFreeOnly: Boolean = false,
    val filterVisionOnly: Boolean = false,
    val filterToolsOnly: Boolean = false,
    val isVerifyingOpenRouter: Boolean = false,
    val openRouterLiveCheck: LiveOpenRouterCheck? = null,
    val openRouterVerifyError: String? = null,
    val missingProviderPrompt: MissingProviderPrompt? = null,
    val lastSelectedModelToast: String? = null
)

data class ModelsUiState(
    val activeTab: ModelsTab = ModelsTab.VERIFIED_FREE,
    val searchQuery: String = "",
    val selectedUseCase: ModelUseCase? = null,
    val providers: List<ProviderConfig> = emptyList(),
    val selectedProviderId: String? = null,
    val verifiedFreeModels: List<VerifiedFreeModel> = VerifiedFreeModels.ALL,
    val liveModels: List<AiModel> = emptyList(),
    val favorites: List<AiModel> = emptyList(),
    val favoriteKeys: Set<String> = emptySet(),
    val isLoadingLive: Boolean = false,
    val liveError: String? = null,
    val filterFreeOnly: Boolean = false,
    val filterVisionOnly: Boolean = false,
    val filterToolsOnly: Boolean = false,
    val isVerifyingOpenRouter: Boolean = false,
    val openRouterLiveCheck: LiveOpenRouterCheck? = null,
    val openRouterVerifyError: String? = null,
    val missingProviderPrompt: MissingProviderPrompt? = null,
    val lastSelectedModelToast: String? = null
)

@HiltViewModel
class ModelsViewModel @Inject constructor(
    private val modelRepository: ModelRepository,
    private val providerRepository: ProviderRepository,
    private val endpointTester: EndpointTester,
    private val chatRepository: ChatRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val internal = MutableStateFlow(ModelsInternalState())

    val uiState: StateFlow<ModelsUiState> = combine(
        internal,
        providerRepository.observeProviders(),
        modelRepository.observeFavorites(),
        preferences.settingsFlow
    ) { state, providers, favorites, settings ->
        val favKeys = favorites.map { ModelMapper.favoriteKey(it.providerPreset, it.id) }.toSet()
        val resolvedProviderId = state.selectedProviderId
            ?.takeIf { id -> providers.any { it.id == id } }
            ?: settings.activeProviderId?.takeIf { id -> providers.any { it.id == id } }
            ?: providers.firstOrNull()?.id

        val query = state.searchQuery.trim()
        val filteredVerified = VerifiedFreeModels.ALL.filter { m ->
            val matchesUseCase = state.selectedUseCase == null || state.selectedUseCase in m.useCases
            val matchesQuery = query.isEmpty() ||
                m.displayName.contains(query, ignoreCase = true) ||
                m.id.contains(query, ignoreCase = true) ||
                m.providerPreset.displayName.contains(query, ignoreCase = true)
            matchesUseCase && matchesQuery
        }

        val liveWithFavs = state.liveModels
            .map { m -> m.copy(isFavorite = favKeys.contains(ModelMapper.favoriteKey(m.providerPreset, m.id))) }
            .filter { m ->
                val matchesQuery = query.isEmpty() ||
                    m.displayName.contains(query, ignoreCase = true) ||
                    m.id.contains(query, ignoreCase = true)
                val matchesFree = !state.filterFreeOnly || m.isFreeConfirmed
                val matchesVision = !state.filterVisionOnly || m.supportsVision
                val matchesTools = !state.filterToolsOnly || m.supportsTools
                matchesQuery && matchesFree && matchesVision && matchesTools
            }

        val filteredFavorites = favorites.filter { m ->
            query.isEmpty() ||
                m.displayName.contains(query, ignoreCase = true) ||
                m.id.contains(query, ignoreCase = true) ||
                m.providerPreset.displayName.contains(query, ignoreCase = true)
        }

        ModelsUiState(
            activeTab = state.activeTab,
            searchQuery = state.searchQuery,
            selectedUseCase = state.selectedUseCase,
            providers = providers,
            selectedProviderId = resolvedProviderId,
            verifiedFreeModels = filteredVerified,
            liveModels = liveWithFavs,
            favorites = filteredFavorites,
            favoriteKeys = favKeys,
            isLoadingLive = state.isLoadingLive,
            liveError = state.liveError,
            filterFreeOnly = state.filterFreeOnly,
            filterVisionOnly = state.filterVisionOnly,
            filterToolsOnly = state.filterToolsOnly,
            isVerifyingOpenRouter = state.isVerifyingOpenRouter,
            openRouterLiveCheck = state.openRouterLiveCheck,
            openRouterVerifyError = state.openRouterVerifyError,
            missingProviderPrompt = state.missingProviderPrompt,
            lastSelectedModelToast = state.lastSelectedModelToast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModelsUiState()
    )

    fun selectTab(tab: ModelsTab) {
        internal.update { it.copy(activeTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        internal.update { it.copy(searchQuery = query) }
    }

    fun selectUseCase(useCase: ModelUseCase?) {
        internal.update { it.copy(selectedUseCase = useCase) }
    }

    fun selectProvider(providerId: String) {
        internal.update {
            it.copy(
                selectedProviderId = providerId,
                liveModels = emptyList(),
                liveError = null
            )
        }
    }

    fun toggleFreeFilter() {
        internal.update { it.copy(filterFreeOnly = !it.filterFreeOnly) }
    }

    fun toggleVisionFilter() {
        internal.update { it.copy(filterVisionOnly = !it.filterVisionOnly) }
    }

    fun toggleToolsFilter() {
        internal.update { it.copy(filterToolsOnly = !it.filterToolsOnly) }
    }

    fun fetchLiveModels() {
        val providerId = uiState.value.selectedProviderId ?: return
        val favKeys = uiState.value.favoriteKeys
        viewModelScope.launch {
            internal.update { it.copy(isLoadingLive = true, liveError = null) }
            val result = modelRepository.fetchModelsForProvider(providerId, favKeys)
            result.fold(
                onSuccess = { list ->
                    internal.update {
                        it.copy(
                            isLoadingLive = false,
                            liveModels = list,
                            liveError = null
                        )
                    }
                },
                onFailure = { err ->
                    internal.update {
                        it.copy(
                            isLoadingLive = false,
                            liveError = err.message ?: "Failed to fetch models"
                        )
                    }
                }
            )
        }
    }

    fun verifyOpenRouterLive() {
        if (internal.value.isVerifyingOpenRouter) return
        viewModelScope.launch {
            internal.update { it.copy(isVerifyingOpenRouter = true, openRouterVerifyError = null) }
            modelRepository.verifyOpenRouterFreeModelsLive().fold(
                onSuccess = { check ->
                    internal.update {
                        it.copy(
                            isVerifyingOpenRouter = false,
                            openRouterLiveCheck = check,
                            openRouterVerifyError = null
                        )
                    }
                },
                onFailure = { err ->
                    internal.update {
                        it.copy(
                            isVerifyingOpenRouter = false,
                            openRouterVerifyError = err.message ?: "Verification failed"
                        )
                    }
                }
            )
        }
    }

    fun toggleFavorite(model: AiModel) {
        viewModelScope.launch {
            modelRepository.toggleFavorite(model)
        }
    }

    fun toggleFavoriteVerified(verified: VerifiedFreeModel) {
        val isFav = uiState.value.favoriteKeys.contains(
            ModelMapper.favoriteKey(verified.providerPreset, verified.id)
        )
        val model = AiModel(
            id = verified.id,
            displayName = verified.displayName,
            providerPreset = verified.providerPreset,
            contextLength = verified.contextLength,
            supportsVision = verified.supportsVision,
            supportsTools = verified.supportsTools,
            supportsReasoning = verified.supportsReasoning,
            isFreeConfirmed = true,
            verifiedDate = verified.verifiedDate,
            freeTierNote = verified.freeTierNote,
            modelPageUrl = verified.modelPageUrl,
            isFavorite = isFav
        )
        toggleFavorite(model)
    }

    fun useModel(
        preset: ProviderPreset,
        modelId: String,
        modelDisplayName: String = "",
        explicitProviderId: String? = null,
        activeConversationId: String? = null,
        onReadyForChat: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val providers = providerRepository.getAllProviders()
            val targetProvider = explicitProviderId?.let { id -> providers.firstOrNull { it.id == id } }
                ?: providers.firstOrNull { it.preset == preset }
                ?: if (preset == ProviderPreset.CUSTOM) providers.firstOrNull() else null

            if (targetProvider == null) {
                internal.update {
                    it.copy(
                        missingProviderPrompt = MissingProviderPrompt(
                            preset = preset,
                            modelId = modelId,
                            modelDisplayName = modelDisplayName
                        )
                    )
                }
                return@launch
            }

            providerRepository.updateDefaultModel(targetProvider.id, modelId)
            providerRepository.setActiveProvider(targetProvider.id)
            val convId = if (activeConversationId != null) {
                chatRepository.updateModelSelection(activeConversationId, targetProvider.id, modelId)
                activeConversationId
            } else {
                chatRepository.createConversation(
                    title = modelDisplayName.ifBlank { modelId.substringAfterLast('/') },
                    providerId = targetProvider.id,
                    modelId = modelId,
                    personaId = null,
                    isUncensored = false
                ).id
            }
            internal.update { it.copy(lastSelectedModelToast = modelId) }
            onReadyForChat?.invoke(convId)
        }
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

    fun saveQuickProviderAndUseModel(
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newApiKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int,
        activeConversationId: String?,
        onReadyForChat: (String) -> Unit
    ) {
        val pendingPrompt = internal.value.missingProviderPrompt
        viewModelScope.launch {
            var resolvedBase = baseUrl.trim()
            var resolvedModel = defaultModel.trim().ifBlank { pendingPrompt?.modelId.orEmpty() }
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

            val convId = if (activeConversationId != null) {
                chatRepository.updateModelSelection(activeConversationId, saved.id, resolvedModel)
                activeConversationId
            } else {
                val title = pendingPrompt?.modelDisplayName?.takeIf { it.isNotBlank() }
                    ?: resolvedModel.substringAfterLast('/').ifBlank { resolvedName }
                chatRepository.createConversation(
                    title = title,
                    providerId = saved.id,
                    modelId = resolvedModel,
                    personaId = null,
                    isUncensored = false
                ).id
            }

            internal.update {
                it.copy(
                    missingProviderPrompt = null,
                    lastSelectedModelToast = resolvedModel
                )
            }
            onReadyForChat(convId)
        }
    }

    fun dismissMissingProviderPrompt() {
        internal.update { it.copy(missingProviderPrompt = null) }
    }

    fun consumeToast() {
        internal.update { it.copy(lastSelectedModelToast = null) }
    }
}
