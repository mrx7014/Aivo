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
import com.mrx7014.aivo.domain.model.ModelPricingTier
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.VerifiedFreeModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ModelsTab {
    VERIFIED_FREE,
    TOP_MODELS,
    SPACES,
    FAVORITES
}

enum class ModelsPriceFilter {
    ALL,
    FREE,
    PAID
}

/**
 * Pure catalog merge + pricing filter helper for unit testing and ModelsViewModel.
 * - Merges curated verified free models with live models fetched from configured providers.
 * - Live pricing takes precedence over curated entries when the provider reports pricing.
 * - Unknown pricing appears under [ModelsPriceFilter.ALL] ONLY — never guessed as FREE or PAID.
 */
object ModelsCatalogFilter {
    fun verifiedToAiModel(
        verified: VerifiedFreeModel,
        favoriteKeys: Set<String>
    ): AiModel = AiModel(
        id = verified.id,
        displayName = verified.displayName,
        providerPreset = verified.providerPreset,
        providerId = null,
        contextLength = verified.contextLength,
        supportsVision = verified.supportsVision,
        supportsTools = verified.supportsTools,
        supportsReasoning = verified.supportsReasoning,
        isFreeConfirmed = true,
        pricingTier = ModelPricingTier.FREE,
        pricingSummary = null,
        verifiedDate = verified.verifiedDate,
        freeTierNote = verified.freeTierNote,
        modelPageUrl = verified.modelPageUrl,
        isFavorite = favoriteKeys.contains(ModelMapper.favoriteKey(verified.providerPreset, verified.id))
    )

    fun mergeAndFilter(
        verified: List<VerifiedFreeModel>,
        liveByProvider: Map<String, List<AiModel>>,
        favoriteKeys: Set<String>,
        priceFilter: ModelsPriceFilter,
        query: String
    ): List<AiModel> {
        val merged = LinkedHashMap<String, AiModel>()

        // Start with curated verified free models
        verified.forEach { v ->
            val key = ModelMapper.favoriteKey(v.providerPreset, v.id).lowercase()
            merged[key] = verifiedToAiModel(v, favoriteKeys)
        }

        // Overlay live models from configured providers (preserving live pricing authority)
        liveByProvider.values.flatten().forEach { live ->
            val key = ModelMapper.favoriteKey(live.providerPreset, live.id).lowercase()
            val existing = merged[key]
            val resolved = if (existing != null) {
                val resolvedTier = if (live.pricingTier != ModelPricingTier.UNKNOWN) {
                    live.pricingTier
                } else {
                    existing.pricingTier
                }
                live.copy(
                    displayName = existing.displayName.ifBlank { live.displayName },
                    contextLength = live.contextLength ?: existing.contextLength,
                    supportsVision = live.supportsVision || existing.supportsVision,
                    supportsTools = live.supportsTools || existing.supportsTools,
                    supportsReasoning = live.supportsReasoning || existing.supportsReasoning,
                    pricingTier = resolvedTier,
                    isFreeConfirmed = resolvedTier == ModelPricingTier.FREE,
                    verifiedDate = live.verifiedDate ?: existing.verifiedDate,
                    freeTierNote = if (resolvedTier == ModelPricingTier.FREE) {
                        live.freeTierNote ?: existing.freeTierNote
                    } else {
                        null
                    },
                    modelPageUrl = existing.modelPageUrl.ifBlank { live.modelPageUrl },
                    isFavorite = favoriteKeys.contains(ModelMapper.favoriteKey(live.providerPreset, live.id))
                )
            } else {
                live.copy(
                    isFavorite = favoriteKeys.contains(ModelMapper.favoriteKey(live.providerPreset, live.id))
                )
            }
            merged[key] = resolved
        }

        val cleanQuery = query.trim()
        return merged.values
            .filter { model ->
                val matchesPrice = when (priceFilter) {
                    ModelsPriceFilter.ALL -> true
                    ModelsPriceFilter.FREE -> model.pricingTier == ModelPricingTier.FREE
                    ModelsPriceFilter.PAID -> model.pricingTier == ModelPricingTier.PAID
                }
                val matchesQuery = cleanQuery.isEmpty() ||
                    model.displayName.contains(cleanQuery, ignoreCase = true) ||
                    model.id.contains(cleanQuery, ignoreCase = true) ||
                    model.providerPreset.displayName.contains(cleanQuery, ignoreCase = true)
                matchesPrice && matchesQuery
            }
            .sortedWith(
                compareByDescending<AiModel> { it.isFavorite }
                    .thenBy {
                        when (it.pricingTier) {
                            ModelPricingTier.FREE -> 0
                            ModelPricingTier.PAID -> 1
                            ModelPricingTier.UNKNOWN -> 2
                        }
                    }
                    .thenBy { it.displayName.lowercase() }
            )
    }
}

data class MissingProviderPrompt(
    val preset: ProviderPreset,
    val modelId: String,
    val modelDisplayName: String = ""
)

private data class ModelsInternalState(
    val activeTab: ModelsTab = ModelsTab.VERIFIED_FREE,
    val searchQuery: String = "",
    val priceFilter: ModelsPriceFilter = ModelsPriceFilter.ALL,
    val selectedProviderId: String? = null,
    val liveModelsByProvider: Map<String, List<AiModel>> = emptyMap(),
    val isLoadingCatalogs: Boolean = false,
    val liveError: String? = null,
    val isVerifyingOpenRouter: Boolean = false,
    val openRouterLiveCheck: LiveOpenRouterCheck? = null,
    val openRouterVerifyError: String? = null,
    val missingProviderPrompt: MissingProviderPrompt? = null,
    val lastSelectedModelToast: String? = null
)

data class ModelsUiState(
    val activeTab: ModelsTab = ModelsTab.VERIFIED_FREE,
    val searchQuery: String = "",
    val priceFilter: ModelsPriceFilter = ModelsPriceFilter.ALL,
    val providers: List<ProviderConfig> = emptyList(),
    val selectedProviderId: String? = null,
    val exploreModels: List<AiModel> = emptyList(),
    val favorites: List<AiModel> = emptyList(),
    val favoriteKeys: Set<String> = emptySet(),
    val isLoadingCatalogs: Boolean = false,
    val liveError: String? = null,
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
    private val syncedProviderIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            providerRepository.observeProviders()
                .map { list -> list.map { it.id }.toSet() }
                .distinctUntilChanged()
                .collect { providerIds ->
                    // Drop removed providers' cached catalogs
                    val stale = syncedProviderIds - providerIds
                    if (stale.isNotEmpty()) {
                        syncedProviderIds.removeAll(stale)
                        internal.update { st ->
                            st.copy(liveModelsByProvider = st.liveModelsByProvider - stale)
                        }
                    }
                    // Auto-load catalogs for newly configured providers
                    val pending = providerIds - syncedProviderIds
                    if (pending.isNotEmpty()) {
                        syncProviderCatalogs(pending.toList(), force = false)
                    }
                }
        }
    }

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

        val exploreModels = ModelsCatalogFilter.mergeAndFilter(
            verified = VerifiedFreeModels.ALL,
            liveByProvider = state.liveModelsByProvider,
            favoriteKeys = favKeys,
            priceFilter = state.priceFilter,
            query = state.searchQuery
        )

        val query = state.searchQuery.trim()
        val filteredFavorites = favorites.filter { m ->
            query.isEmpty() ||
                m.displayName.contains(query, ignoreCase = true) ||
                m.id.contains(query, ignoreCase = true) ||
                m.providerPreset.displayName.contains(query, ignoreCase = true)
        }

        ModelsUiState(
            activeTab = state.activeTab,
            searchQuery = state.searchQuery,
            priceFilter = state.priceFilter,
            providers = providers,
            selectedProviderId = resolvedProviderId,
            exploreModels = exploreModels,
            favorites = filteredFavorites,
            favoriteKeys = favKeys,
            isLoadingCatalogs = state.isLoadingCatalogs,
            liveError = state.liveError,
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

    fun selectPriceFilter(filter: ModelsPriceFilter) {
        internal.update { it.copy(priceFilter = filter) }
    }

    fun refreshConfiguredProviderCatalogs() {
        val ids = uiState.value.providers.map { it.id }
        if (ids.isEmpty()) return
        syncProviderCatalogs(ids, force = true)
    }

    private fun syncProviderCatalogs(providerIds: List<String>, force: Boolean) {
        if (providerIds.isEmpty()) return
        viewModelScope.launch {
            internal.update { it.copy(isLoadingCatalogs = true, liveError = null) }
            val favKeys = uiState.value.favoriteKeys
            var lastError: String? = null
            providerIds.forEach { pid ->
                if (!force && pid in syncedProviderIds) return@forEach
                syncedProviderIds.add(pid)
                modelRepository.fetchModelsForProvider(pid, favKeys).fold(
                    onSuccess = { models ->
                        internal.update { st ->
                            st.copy(liveModelsByProvider = st.liveModelsByProvider + (pid to models))
                        }
                    },
                    onFailure = { err ->
                        syncedProviderIds.remove(pid)
                        lastError = err.message
                    }
                )
            }
            internal.update { st ->
                st.copy(
                    isLoadingCatalogs = false,
                    liveError = if (st.liveModelsByProvider.isEmpty()) lastError else null
                )
            }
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
