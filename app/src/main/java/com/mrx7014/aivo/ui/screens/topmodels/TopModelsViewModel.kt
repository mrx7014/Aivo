package com.mrx7014.aivo.ui.screens.topmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.remote.EndpointTestResult
import com.mrx7014.aivo.data.remote.EndpointTester
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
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
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LeaderboardCategory {
    ALL,
    CODING,
    REASONING,
    ARABIC,
    VISION,
    FAST
}

data class RankedModelEntry(
    val rank: Int,
    val model: VerifiedFreeModel,
    val scoreLabel: String,
    val isArabicStrong: Boolean,
    val hasConfiguredProvider: Boolean,
    val configuredProviderId: String?
)

data class TopModelsUiState(
    val category: LeaderboardCategory = LeaderboardCategory.ALL,
    val entries: List<RankedModelEntry> = emptyList(),
    val verifiedDate: String = VerifiedFreeModels.VERIFIED_DATE,
    val configuredProviderCount: Int = 0
)

@HiltViewModel
class TopModelsViewModel @Inject constructor(
    private val providerRepository: ProviderRepository,
    private val endpointTester: EndpointTester,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow(LeaderboardCategory.ALL)

    val uiState: StateFlow<TopModelsUiState> = combine(
        selectedCategory,
        providerRepository.observeProviders()
    ) { category, providers ->
        val ranked = buildLeaderboard(category, providers)
        TopModelsUiState(
            category = category,
            entries = ranked,
            verifiedDate = VerifiedFreeModels.VERIFIED_DATE,
            configuredProviderCount = providers.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TopModelsUiState())

    fun selectCategory(category: LeaderboardCategory) {
        selectedCategory.value = category
    }

    fun startChatWithModel(
        entry: RankedModelEntry,
        onConversationCreated: (String) -> Unit,
        onNeedsProvider: (RankedModelEntry) -> Unit
    ) {
        val providerId = entry.configuredProviderId
        if (providerId == null) {
            onNeedsProvider(entry)
            return
        }
        viewModelScope.launch {
            providerRepository.updateDefaultModel(providerId, entry.model.id)
            providerRepository.setActiveProvider(providerId)
            val conv = chatRepository.createConversation(
                title = entry.model.displayName,
                providerId = providerId,
                modelId = entry.model.id,
                personaId = null,
                isUncensored = false
            )
            onConversationCreated(conv.id)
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
            val result = endpointTester.testEndpoint(
                preset = preset,
                rawUrl = rawUrl,
                modelId = modelId,
                apiKey = apiKeyInput,
                customName = customName
            )
            onResult(result)
        }
    }

    fun saveQuickProviderAndStartChat(
        entry: RankedModelEntry,
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newApiKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int,
        onConversationCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            var resolvedBase = baseUrl.trim()
            var resolvedModel = defaultModel.trim().ifBlank { entry.model.id }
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
            val conv = chatRepository.createConversation(
                title = entry.model.displayName,
                providerId = saved.id,
                modelId = resolvedModel,
                personaId = null,
                isUncensored = false
            )
            onConversationCreated(conv.id)
        }
    }

    private fun buildLeaderboard(
        category: LeaderboardCategory,
        providers: List<ProviderConfig>
    ): List<RankedModelEntry> {
        val enabledByPreset = providers.associateBy { it.preset }

        val filtered = VerifiedFreeModels.ALL.filter { m ->
            when (category) {
                LeaderboardCategory.ALL -> true
                LeaderboardCategory.CODING -> ModelUseCase.CODING in m.useCases
                LeaderboardCategory.REASONING -> ModelUseCase.REASONING in m.useCases || m.supportsReasoning
                LeaderboardCategory.ARABIC -> isStrongArabicModel(m)
                LeaderboardCategory.VISION -> ModelUseCase.VISION in m.useCases || m.supportsVision
                LeaderboardCategory.FAST -> ModelUseCase.FAST in m.useCases
            }
        }

        val sorted = filtered.sortedByDescending { scoreModel(it, category) }
        return sorted.mapIndexed { idx, model ->
            val matchedProvider = enabledByPreset[model.providerPreset]
            val score = scoreModel(model, category)
            RankedModelEntry(
                rank = idx + 1,
                model = model,
                scoreLabel = "${score.coerceAtMost(99)}/100",
                isArabicStrong = isStrongArabicModel(model),
                hasConfiguredProvider = matchedProvider != null,
                configuredProviderId = matchedProvider?.id
            )
        }
    }

    private fun isStrongArabicModel(model: VerifiedFreeModel): Boolean {
        val id = model.id.lowercase()
        return id.contains("gemini") ||
            id.contains("gemma-4") ||
            id.contains("qwen") ||
            id.contains("glm") ||
            id.contains("gpt-oss-120b") ||
            id.contains("nemotron-3-ultra")
    }

    private fun scoreModel(model: VerifiedFreeModel, category: LeaderboardCategory): Int {
        var score = 74
        val id = model.id.lowercase()
        // Context window bonus
        score += when {
            (model.contextLength ?: 0) >= 1_000_000 -> 8
            (model.contextLength ?: 0) >= 200_000 -> 6
            (model.contextLength ?: 0) >= 128_000 -> 4
            else -> 1
        }
        // Capability bonuses
        if (model.supportsReasoning) score += 5
        if (model.supportsTools) score += 4
        if (model.supportsVision) score += 3

        // Category-specific weightings
        when (category) {
            LeaderboardCategory.CODING -> {
                if (id.contains("gemini-helium") || id.contains("qwen4") || id.contains("gpt-oss-120b")) score += 6
                if (id.contains("nemotron-3-ultra") || id.contains("glm-5.3")) score += 5
            }
            LeaderboardCategory.REASONING -> {
                if (id.contains("nemotron-3-ultra") || id.contains("gemini-helium") || id.contains("intellect-4")) score += 6
                if (id.contains("gpt-oss-120b") || id.contains("particle-1")) score += 5
            }
            LeaderboardCategory.ARABIC -> {
                if (id.contains("gemini-helium") || id.contains("gemini-4-hydrogen")) score += 8
                if (id.contains("qwen4") || id.contains("qwen3.8")) score += 6
                if (id.contains("gemma-4-31b") || id.contains("glm-5.3")) score += 4
            }
            LeaderboardCategory.VISION -> {
                if (id.contains("gemini-helium") || id.contains("super-vl")) score += 6
                if (id.contains("gemma-4-31b") || id.contains("particle-1")) score += 4
            }
            LeaderboardCategory.FAST -> {
                if (id.contains("groq") || model.providerPreset.name == "GROQ") score += 7
                if (id.contains("flash") || id.contains("lightning")) score += 6
            }
            LeaderboardCategory.ALL -> {
                if (id.contains("gemini-helium") || id.contains("nemotron-3-ultra") || id.contains("particle-1")) score += 5
                if (id.contains("gpt-oss-120b") || id.contains("qwen4")) score += 4
            }
        }
        return score.coerceIn(70, 99)
    }
}
