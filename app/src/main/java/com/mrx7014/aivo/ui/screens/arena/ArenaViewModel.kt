package com.mrx7014.aivo.ui.screens.arena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.data.repository.ArenaStreamResult
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.ProviderConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArenaSideState(
    val providerId: String = "",
    val providerName: String = "",
    val modelId: String = "",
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
    val left: ArenaSideState = ArenaSideState(),
    val right: ArenaSideState = ArenaSideState(),
    val promptInput: String = "",
    val lastPrompt: String = "",
    val isRunning: Boolean = false
)

@HiltViewModel
class ArenaViewModel @Inject constructor(
    private val providerRepository: ProviderRepository,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    private var compareJob: Job? = null

    init {
        viewModelScope.launch {
            providerRepository.observeProviders().collect { enabled ->
                _uiState.update { current ->
                    val leftInit = if (current.left.providerId.isBlank() && enabled.isNotEmpty()) {
                        val p = enabled.first()
                        current.left.copy(
                            providerId = p.id,
                            providerName = p.name,
                            modelId = current.left.modelId.ifBlank { p.defaultModel }
                        )
                    } else {
                        current.left
                    }
                    val rightInit = if (current.right.providerId.isBlank() && enabled.isNotEmpty()) {
                        val p = enabled.getOrElse(1) { enabled.first() }
                        current.right.copy(
                            providerId = p.id,
                            providerName = p.name,
                            modelId = current.right.modelId.ifBlank { p.defaultModel }
                        )
                    } else {
                        current.right
                    }
                    current.copy(
                        providers = enabled,
                        left = leftInit,
                        right = rightInit
                    )
                }
            }
        }
    }

    fun prefillLeftModel(modelId: String?) {
        if (modelId.isNullOrBlank()) return
        _uiState.update { it.copy(left = it.left.copy(modelId = modelId)) }
    }

    fun updatePrompt(value: String) {
        _uiState.update { it.copy(promptInput = value) }
    }

    fun selectLeft(provider: ProviderConfig, modelId: String = provider.defaultModel) {
        _uiState.update {
            it.copy(
                left = it.left.copy(
                    providerId = provider.id,
                    providerName = provider.name,
                    modelId = modelId
                )
            )
        }
    }

    fun updateLeftModelId(modelId: String) {
        _uiState.update { it.copy(left = it.left.copy(modelId = modelId)) }
    }

    fun selectRight(provider: ProviderConfig, modelId: String = provider.defaultModel) {
        _uiState.update {
            it.copy(
                right = it.right.copy(
                    providerId = provider.id,
                    providerName = provider.name,
                    modelId = modelId
                )
            )
        }
    }

    fun updateRightModelId(modelId: String) {
        _uiState.update { it.copy(right = it.right.copy(modelId = modelId)) }
    }

    fun runComparison() {
        val state = _uiState.value
        val prompt = state.promptInput.trim()
        if (prompt.isBlank() || state.left.providerId.isBlank() || state.right.providerId.isBlank()) return

        compareJob?.cancel()
        _uiState.update {
            it.copy(
                lastPrompt = prompt,
                isRunning = true,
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
            _uiState.update { it.copy(isRunning = false) }
        }
    }

    fun stopComparison() {
        compareJob?.cancel()
        _uiState.update {
            it.copy(
                isRunning = false,
                left = it.left.copy(isStreaming = false),
                right = it.right.copy(isStreaming = false)
            )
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
}
