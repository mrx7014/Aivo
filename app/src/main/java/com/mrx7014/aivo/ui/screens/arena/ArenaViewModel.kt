package com.mrx7014.aivo.ui.screens.arena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.local.dao.ArenaVoteDao
import com.mrx7014.aivo.data.local.entity.ArenaVoteEntity
import com.mrx7014.aivo.data.repository.ArenaStreamResult
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.data.repository.SpaceRepository
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.ui.components.FriendlyModelName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ArenaModelOption(
    val modelId: String,
    val displayName: String,
    val providerPreset: ProviderPreset
)

data class ArenaSideState(
    val providerId: String = "",
    val providerName: String = "",
    val providerPreset: ProviderPreset = ProviderPreset.OPENROUTER,
    val modelId: String = "",
    val isSpace: Boolean = false,
    val content: String = "",
    val reasoning: String? = null,
    val latencyMs: Long = 0L,
    val tokenCount: Int? = null,
    val tokensPerSecond: Float? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

data class ArenaUiState(
    val providers: List<ProviderConfig> = emptyList(),
    val openAiSpaces: List<SpaceConfig> = emptyList(),
    val left: ArenaSideState = ArenaSideState(),
    val right: ArenaSideState = ArenaSideState(),
    val promptInput: String = "",
    val lastPrompt: String = "",
    val isRunning: Boolean = false,
    val wasStopped: Boolean = false,
    val runId: Int = 0,
    val roundKey: String = "",
    val roundCreatedAt: Long = 0L,
    val currentRoundVote: ArenaVoteChoice? = null,
    val currentRoundSkipped: Boolean = false,
    val speedVerdict: ArenaSpeedVerdict = ArenaSpeedVerdict(),
    val totalVotesCount: Int = 0,
    val rankedModels: List<ArenaRankedModel> = emptyList()
) {
    val hasAnyBackend: Boolean
        get() = providers.isNotEmpty() || openAiSpaces.isNotEmpty()

    val canVoteCurrentRound: Boolean
        get() = !isRunning && !wasStopped && runId > 0 && roundKey.isNotBlank() &&
            !left.isError && !right.isError &&
            left.content.isNotBlank() && right.content.isNotBlank()
}

@HiltViewModel
class ArenaViewModel @Inject constructor(
    private val providerRepository: ProviderRepository,
    private val spaceRepository: SpaceRepository,
    private val arenaVoteDao: ArenaVoteDao,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    private var compareJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                providerRepository.observeProviders(),
                spaceRepository.observeOpenAiSpaces()
            ) { enabledProviders, openAiSpaces ->
                enabledProviders to openAiSpaces
            }.collect { (enabled, spaces) ->
                _uiState.update { current ->
                    val leftInit = if (current.left.providerId.isBlank()) {
                        when {
                            enabled.isNotEmpty() -> {
                                val p = enabled.first()
                                val modelId = current.left.modelId.ifBlank {
                                    p.defaultModel.ifBlank { p.preset.suggestedDefaultModel }
                                }
                                current.left.copy(
                                    providerId = p.id,
                                    providerName = p.name,
                                    providerPreset = p.preset,
                                    modelId = modelId,
                                    isSpace = false
                                )
                            }
                            spaces.isNotEmpty() -> spaceToSideState(spaces.first(), current.left)
                            else -> current.left
                        }
                    } else {
                        current.left
                    }

                    val rightInit = if (current.right.providerId.isBlank()) {
                        when {
                            enabled.isNotEmpty() -> {
                                val p = enabled.getOrElse(1) { enabled.first() }
                                val defaultCandidate = p.defaultModel.ifBlank { p.preset.suggestedDefaultModel }
                                // Always default to TWO DIFFERENT models when possible
                                val distinctModel = if (
                                    current.right.modelId.isNotBlank() &&
                                    !current.right.modelId.equals(leftInit.modelId, ignoreCase = true)
                                ) {
                                    current.right.modelId
                                } else if (!defaultCandidate.equals(leftInit.modelId, ignoreCase = true) && defaultCandidate.isNotBlank()) {
                                    defaultCandidate
                                } else {
                                    pickDistinctModelForProvider(p, excludeModelId = leftInit.modelId)
                                }
                                current.right.copy(
                                    providerId = p.id,
                                    providerName = p.name,
                                    providerPreset = p.preset,
                                    modelId = distinctModel,
                                    isSpace = false
                                )
                            }
                            spaces.isNotEmpty() -> {
                                val s = spaces.getOrElse(1) { spaces.first() }
                                spaceToSideState(s, current.right)
                            }
                            else -> current.right
                        }
                    } else {
                        current.right
                    }

                    current.copy(
                        providers = enabled,
                        openAiSpaces = spaces,
                        left = leftInit,
                        right = rightInit
                    )
                }
            }
        }

        viewModelScope.launch {
            arenaVoteDao.observeAllOrdered().collect { entities ->
                val records = entities.mapNotNull { it.toRecord() }
                val ranking = ArenaRankingEngine.computeRanking(records)
                _uiState.update { current ->
                    val currentVote = records.firstOrNull { it.roundKey == current.roundKey }?.choice
                    current.copy(
                        totalVotesCount = records.size,
                        rankedModels = ranking,
                        currentRoundVote = currentVote
                    )
                }
            }
        }
    }

    private fun spaceToSideState(space: SpaceConfig, base: ArenaSideState): ArenaSideState =
        base.copy(
            providerId = "${ChatRepository.SPACE_PROVIDER_PREFIX}${space.id}",
            providerName = space.name,
            providerPreset = ProviderPreset.HUGGINGFACE,
            modelId = space.openaiModelId?.takeIf { it.isNotBlank() } ?: space.name,
            isSpace = true
        )

    fun modelOptionsForProvider(provider: ProviderConfig?): List<ArenaModelOption> {
        if (provider == null) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<ArenaModelOption>()

        fun addOption(id: String, displayName: String, preset: ProviderPreset) {
            val clean = id.trim()
            if (clean.isBlank() || !seen.add(clean.lowercase())) return
            result.add(
                ArenaModelOption(
                    modelId = clean,
                    displayName = displayName.ifBlank { FriendlyModelName.format(clean) },
                    providerPreset = preset
                )
            )
        }

        if (provider.defaultModel.isNotBlank()) {
            addOption(provider.defaultModel, FriendlyModelName.format(provider.defaultModel), provider.preset)
        }
        if (provider.preset.suggestedDefaultModel.isNotBlank()) {
            addOption(
                provider.preset.suggestedDefaultModel,
                FriendlyModelName.format(provider.preset.suggestedDefaultModel),
                provider.preset
            )
        }

        val matchingVerified = VerifiedFreeModels.ALL.filter { it.providerPreset == provider.preset }
        matchingVerified.forEach { m -> addOption(m.id, m.displayName, m.providerPreset) }

        if (provider.preset == ProviderPreset.OPENROUTER || provider.preset == ProviderPreset.CUSTOM) {
            VerifiedFreeModels.ALL.forEach { m -> addOption(m.id, m.displayName, m.providerPreset) }
        }
        return result
    }

    private fun pickDistinctModelForProvider(provider: ProviderConfig, excludeModelId: String): String {
        val options = modelOptionsForProvider(provider)
        return options.firstOrNull { !it.modelId.equals(excludeModelId, ignoreCase = true) }?.modelId
            ?: VerifiedFreeModels.ALL.firstOrNull { !it.id.equals(excludeModelId, ignoreCase = true) }?.id
            ?: provider.defaultModel
    }

    fun prefillLeftModel(modelId: String?) {
        if (modelId.isNullOrBlank()) return
        _uiState.update { current ->
            val matchingVerified = VerifiedFreeModels.ALL.firstOrNull { it.id.equals(modelId, ignoreCase = true) }
            val matchingProvider = matchingVerified?.let { vm ->
                current.providers.firstOrNull { it.preset == vm.providerPreset }
            }
            val updatedLeft = if (matchingProvider != null) {
                current.left.copy(
                    providerId = matchingProvider.id,
                    providerName = matchingProvider.name,
                    providerPreset = matchingProvider.preset,
                    modelId = modelId,
                    isSpace = false
                )
            } else {
                current.left.copy(modelId = modelId)
            }
            val updatedRight = if (current.right.modelId.equals(modelId, ignoreCase = true)) {
                val rightProvider = current.providers.firstOrNull { it.id == current.right.providerId }
                if (rightProvider != null) {
                    current.right.copy(modelId = pickDistinctModelForProvider(rightProvider, modelId))
                } else {
                    current.right
                }
            } else {
                current.right
            }
            current.copy(left = updatedLeft, right = updatedRight)
        }
    }

    fun updatePrompt(value: String) {
        _uiState.update { it.copy(promptInput = value) }
    }

    fun selectLeft(provider: ProviderConfig, modelId: String = provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }) {
        _uiState.update {
            it.copy(
                left = it.left.copy(
                    providerId = provider.id,
                    providerName = provider.name,
                    providerPreset = provider.preset,
                    modelId = modelId,
                    isSpace = false
                )
            )
        }
    }

    fun selectLeftSpace(space: SpaceConfig) {
        _uiState.update { it.copy(left = spaceToSideState(space, it.left)) }
    }

    fun updateLeftModelId(modelId: String) {
        _uiState.update { it.copy(left = it.left.copy(modelId = modelId)) }
    }

    fun selectRight(provider: ProviderConfig, modelId: String = provider.defaultModel.ifBlank { provider.preset.suggestedDefaultModel }) {
        _uiState.update {
            val resolved = if (modelId.equals(it.left.modelId, ignoreCase = true)) {
                pickDistinctModelForProvider(provider, it.left.modelId)
            } else {
                modelId
            }
            it.copy(
                right = it.right.copy(
                    providerId = provider.id,
                    providerName = provider.name,
                    providerPreset = provider.preset,
                    modelId = resolved,
                    isSpace = false
                )
            )
        }
    }

    fun selectRightSpace(space: SpaceConfig) {
        _uiState.update { it.copy(right = spaceToSideState(space, it.right)) }
    }

    fun updateRightModelId(modelId: String) {
        _uiState.update { it.copy(right = it.right.copy(modelId = modelId)) }
    }

    fun runComparison() {
        val state = _uiState.value
        val prompt = state.promptInput.trim()
        if (prompt.isBlank() || state.left.providerId.isBlank() || state.right.providerId.isBlank()) return

        compareJob?.cancel()
        val nextRunId = state.runId + 1
        val newRoundKey = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                lastPrompt = prompt,
                isRunning = true,
                wasStopped = false,
                runId = nextRunId,
                roundKey = newRoundKey,
                roundCreatedAt = now,
                currentRoundVote = null,
                currentRoundSkipped = false,
                speedVerdict = ArenaSpeedVerdict(),
                left = it.left.copy(
                    content = "",
                    reasoning = null,
                    latencyMs = 0L,
                    tokenCount = null,
                    tokensPerSecond = null,
                    isStreaming = true,
                    isError = false
                ),
                right = it.right.copy(
                    content = "",
                    reasoning = null,
                    latencyMs = 0L,
                    tokenCount = null,
                    tokensPerSecond = null,
                    isStreaming = true,
                    isError = false
                )
            )
        }

        compareJob = viewModelScope.launch {
            coroutineScope {
                val leftDef = async {
                    chatRepository.streamArenaReply(
                        providerId = state.left.providerId,
                        modelId = state.left.modelId,
                        prompt = prompt,
                        onPartial = { partial -> applySideResult(isLeft = true, res = partial, streaming = true) }
                    )
                }
                val rightDef = async {
                    chatRepository.streamArenaReply(
                        providerId = state.right.providerId,
                        modelId = state.right.modelId,
                        prompt = prompt,
                        onPartial = { partial -> applySideResult(isLeft = false, res = partial, streaming = true) }
                    )
                }
                val finalLeft = leftDef.await()
                val finalRight = rightDef.await()
                applySideResult(isLeft = true, res = finalLeft, streaming = false)
                applySideResult(isLeft = false, res = finalRight, streaming = false)
            }
            _uiState.update { finished ->
                val verdict = ArenaSpeedEvaluator.evaluate(
                    left = finished.left,
                    right = finished.right,
                    isRunning = false
                )
                finished.copy(
                    isRunning = false,
                    speedVerdict = verdict
                )
            }
        }
    }

    fun stopComparison() {
        compareJob?.cancel()
        _uiState.update {
            it.copy(
                isRunning = false,
                wasStopped = true,
                speedVerdict = ArenaSpeedVerdict(),
                left = it.left.copy(isStreaming = false),
                right = it.right.copy(isStreaming = false)
            )
        }
    }

    /**
     * Records or updates the user's quality vote for the current completed round.
     * Strictly one vote per round (`roundKey` primary key); tapping a different choice updates it.
     */
    fun castVote(choice: ArenaVoteChoice) {
        val state = _uiState.value
        if (!state.canVoteCurrentRound) return

        val now = System.currentTimeMillis()
        val createdAt = state.roundCreatedAt.takeIf { it > 0L } ?: now
        val entity = ArenaVoteEntity(
            roundKey = state.roundKey,
            leftProviderId = state.left.providerId,
            leftProviderName = state.left.providerName,
            leftModelId = state.left.modelId,
            rightProviderId = state.right.providerId,
            rightProviderName = state.right.providerName,
            rightModelId = state.right.modelId,
            choice = choice.name,
            leftLatencyMs = state.left.latencyMs.takeIf { it > 0L },
            rightLatencyMs = state.right.latencyMs.takeIf { it > 0L },
            leftTokensPerSecond = state.left.tokensPerSecond,
            rightTokensPerSecond = state.right.tokensPerSecond,
            createdAt = createdAt,
            updatedAt = now
        )
        _uiState.update { it.copy(currentRoundVote = choice, currentRoundSkipped = false) }
        viewModelScope.launch {
            arenaVoteDao.upsert(entity)
        }
    }

    /**
     * Skips voting for the current round. Skips are never persisted and do not affect Elo.
     */
    fun skipVote() {
        val roundKey = _uiState.value.roundKey
        _uiState.update { it.copy(currentRoundVote = null, currentRoundSkipped = true) }
        if (roundKey.isNotBlank()) {
            viewModelScope.launch {
                arenaVoteDao.deleteByRoundKey(roundKey)
            }
        }
    }

    fun resetRanking() {
        viewModelScope.launch {
            arenaVoteDao.deleteAll()
            _uiState.update { it.copy(currentRoundVote = null) }
        }
    }

    fun continueWithWinner(isLeftWinner: Boolean, onConversationCreated: (String) -> Unit) {
        val state = _uiState.value
        val winner = if (isLeftWinner) state.left else state.right
        if (state.lastPrompt.isBlank() || winner.content.isBlank() || winner.isError) return

        viewModelScope.launch {
            val conv = chatRepository.createConversationFromArena(
                prompt = state.lastPrompt,
                winnerProviderId = winner.providerId,
                winnerProviderName = winner.providerName,
                winnerModelId = winner.modelId,
                winnerContent = winner.content,
                winnerReasoning = winner.reasoning,
                latencyMs = winner.latencyMs,
                tokenCount = winner.tokenCount,
                tokensPerSecond = winner.tokensPerSecond
            )
            onConversationCreated(conv.id)
        }
    }

    private fun applySideResult(isLeft: Boolean, res: ArenaStreamResult, streaming: Boolean) {
        _uiState.update { current ->
            val updater: (ArenaSideState) -> ArenaSideState = { side ->
                side.copy(
                    providerName = res.providerName,
                    modelId = res.modelId,
                    content = res.content,
                    reasoning = res.reasoning,
                    latencyMs = res.latencyMs,
                    tokenCount = res.tokenCount,
                    tokensPerSecond = res.tokensPerSecond,
                    isStreaming = streaming,
                    isError = res.isError
                )
            }
            if (isLeft) current.copy(left = updater(current.left))
            else current.copy(right = updater(current.right))
        }
    }

    private fun ArenaVoteEntity.toRecord(): ArenaVoteRecord? {
        val parsedChoice = runCatching { ArenaVoteChoice.valueOf(choice) }.getOrNull() ?: return null
        return ArenaVoteRecord(
            roundKey = roundKey,
            leftProviderId = leftProviderId,
            leftProviderName = leftProviderName,
            leftModelId = leftModelId,
            rightProviderId = rightProviderId,
            rightProviderName = rightProviderName,
            rightModelId = rightModelId,
            choice = parsedChoice,
            leftLatencyMs = leftLatencyMs,
            rightLatencyMs = rightLatencyMs,
            leftTokensPerSecond = leftTokensPerSecond,
            rightTokensPerSecond = rightTokensPerSecond,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}
