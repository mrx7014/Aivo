package com.mrx7014.aivo.ui.screens.spaces

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.ParsedSpaceLink
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.SpacePreviewInspection
import com.mrx7014.aivo.data.repository.SpaceRepository
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceHubSearchItem
import com.mrx7014.aivo.domain.model.SpaceMetadataOutcome
import com.mrx7014.aivo.domain.model.SpaceMode
import com.mrx7014.aivo.domain.model.SpaceModeDetectionResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpaceOpenTarget(
    val spaceId: String,
    val conversationId: String,
    val openInWebView: Boolean
)

data class SpacePreviewUiState(
    val rawInput: String = "",
    val parsedLink: ParsedSpaceLink? = null,
    val isLoading: Boolean = false,
    val inspection: SpacePreviewInspection? = null,
    val editableName: String = "",
    val editableDescription: String = "",
    val forceWebView: Boolean = false,
    val optionalPerSpaceToken: String = "",
    val isSaving: Boolean = false
)

data class SpaceHubSearchUiState(
    val query: String = "",
    val useSemantic: Boolean = true,
    val items: List<SpaceHubSearchItem> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

data class SpacesUiState(
    val spaces: List<SpaceConfig> = emptyList(),
    val addedRepoIds: Set<String> = emptySet(),
    val addedDirectUrls: Set<String> = emptySet(),
    val preview: SpacePreviewUiState? = null,
    val hubSearch: SpaceHubSearchUiState = SpaceHubSearchUiState(),
    val busySpaceId: String? = null,
    val toastMessage: String? = null
)

@HiltViewModel
class SpacesViewModel @Inject constructor(
    private val spaceRepository: SpaceRepository,
    private val chatRepository: ChatRepository,
    private val webViewPool: SpaceWebViewPool
) : ViewModel() {

    private val previewState = MutableStateFlow<SpacePreviewUiState?>(null)
    private val hubSearchState = MutableStateFlow(SpaceHubSearchUiState())
    private val busySpaceId = MutableStateFlow<String?>(null)
    private val toastMessage = MutableStateFlow<String?>(null)

    private var previewJob: Job? = null
    private var searchDebounceJob: Job? = null

    val uiState: StateFlow<SpacesUiState> = combine(
        spaceRepository.observeSpaces(),
        previewState,
        hubSearchState,
        busySpaceId,
        toastMessage
    ) { spaces, preview, hubSearch, busyId, toast ->
        SpacesUiState(
            spaces = spaces,
            addedRepoIds = spaces.mapTo(mutableSetOf()) { it.repoId.lowercase() },
            addedDirectUrls = spaces.mapTo(mutableSetOf()) { it.directUrl.trimEnd('/').lowercase() },
            preview = preview,
            hubSearch = hubSearch,
            busySpaceId = busyId,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpacesUiState()
    )

    fun startPreviewFromInput(rawInput: String, perSpaceToken: String = "") {
        val parsed = HuggingFaceUrlParser.parseSpaceLink(rawInput)
            ?: HuggingFaceUrlParser.extractSpaceLinkFromSharedText(rawInput)
            ?: return
        startPreview(parsed, rawInput, perSpaceToken)
    }

    fun startPreview(link: ParsedSpaceLink, rawInput: String = link.canonicalPageUrl ?: link.directUrl, perSpaceToken: String = "") {
        previewJob?.cancel()
        previewState.value = SpacePreviewUiState(
            rawInput = rawInput,
            parsedLink = link,
            isLoading = true,
            editableName = link.suggestedName,
            editableDescription = link.suggestedName,
            optionalPerSpaceToken = perSpaceToken
        )
        previewJob = viewModelScope.launch {
            val result = spaceRepository.inspectSpaceForPreview(link, perSpaceToken = perSpaceToken)
            val meta = (result.metadataOutcome as? SpaceMetadataOutcome.Success)?.metadata
            previewState.update { current ->
                if (current == null) return@update null
                current.copy(
                    isLoading = false,
                    inspection = result,
                    editableName = meta?.title?.takeIf { it.isNotBlank() } ?: current.editableName,
                    editableDescription = meta?.shortDescription?.takeIf { it.isNotBlank() }
                        ?: meta?.title?.takeIf { it.isNotBlank() }
                        ?: current.editableName
                )
            }
        }
    }

    fun retryPreviewWithToken(token: String) {
        val current = previewState.value ?: return
        val link = current.parsedLink ?: return
        startPreview(link, current.rawInput, perSpaceToken = token.trim())
    }

    fun updatePreviewName(value: String) {
        previewState.update { it?.copy(editableName = value) }
    }

    fun updatePreviewDescription(value: String) {
        previewState.update { it?.copy(editableDescription = value) }
    }

    fun updatePreviewForceWebView(force: Boolean) {
        previewState.update { it?.copy(forceWebView = force) }
    }

    fun updatePreviewToken(value: String) {
        previewState.update { it?.copy(optionalPerSpaceToken = value) }
    }

    fun dismissPreview() {
        previewJob?.cancel()
        previewState.value = null
    }

    fun confirmAddPreviewSpace(onAdded: (SpaceConfig) -> Unit) {
        val current = previewState.value ?: return
        val inspection = current.inspection ?: return
        val meta = (inspection.metadataOutcome as? SpaceMetadataOutcome.Success)?.metadata ?: return
        val detection = inspection.detection ?: SpaceModeDetectionResult(mode = SpaceMode.WEBVIEW)
        if (current.isSaving) return

        previewState.update { it?.copy(isSaving = true) }
        viewModelScope.launch {
            val saved = spaceRepository.addSpace(
                repoId = meta.repoId,
                directUrl = meta.directUrl,
                name = current.editableName.ifBlank { meta.title },
                description = current.editableDescription.ifBlank { current.editableName.ifBlank { meta.title } },
                emoji = meta.emoji,
                sdk = meta.sdk,
                detection = detection,
                forceWebView = current.forceWebView,
                perSpaceApiKey = current.optionalPerSpaceToken
            )
            previewState.value = null
            onAdded(saved)
        }
    }

    fun openSpace(space: SpaceConfig, onReady: (SpaceOpenTarget) -> Unit) {
        viewModelScope.launch {
            val conv = chatRepository.getOrCreateSpaceConversation(space)
            val openInWebView = space.effectiveMode == SpaceMode.WEBVIEW || space.effectiveMode == SpaceMode.PENDING
            onReady(
                SpaceOpenTarget(
                    spaceId = space.id,
                    conversationId = conv.id,
                    openInWebView = openInWebView
                )
            )
        }
    }

    fun togglePin(spaceId: String) {
        viewModelScope.launch { spaceRepository.togglePin(spaceId) }
    }

    fun updateSpaceDetails(spaceId: String, name: String, description: String) {
        viewModelScope.launch { spaceRepository.updateDetails(spaceId, name, description) }
    }

    fun setForceWebView(spaceId: String, forced: Boolean) {
        viewModelScope.launch { spaceRepository.setUserForcedWebView(spaceId, forced) }
    }

    fun setPerSpaceToken(spaceId: String, rawToken: String) {
        viewModelScope.launch { spaceRepository.setPerSpaceApiKey(spaceId, rawToken) }
    }

    fun refreshSpaceInfo(spaceId: String, successLabel: String) {
        viewModelScope.launch {
            busySpaceId.value = spaceId
            val res = spaceRepository.refreshInfo(spaceId)
            busySpaceId.value = null
            toastMessage.value = res.fold(
                onSuccess = { successLabel },
                onFailure = { it.message ?: "Refresh failed" }
            )
        }
    }

    fun redetectSpaceMode(spaceId: String, successTemplate: String) {
        viewModelScope.launch {
            busySpaceId.value = spaceId
            val res = spaceRepository.redetectMode(spaceId)
            busySpaceId.value = null
            toastMessage.value = res.fold(
                onSuccess = { String.format(successTemplate, it.mode.name) },
                onFailure = { it.message ?: "Detection failed" }
            )
        }
    }

    fun deleteSpace(space: SpaceConfig, deleteHistory: Boolean) {
        viewModelScope.launch {
            webViewPool.evictAndDestroy(space.id)
            webViewPool.clearSpaceWebData(space.id, space.directUrl)
            spaceRepository.deleteSpace(space.id, deleteHistory = deleteHistory)
        }
    }

    // ---- In-app Hub Search (debounced + paged) ----

    fun openHubSearchIfEmpty() {
        val current = hubSearchState.value
        if (current.items.isEmpty() && !current.isLoading) {
            runHubSearch(query = current.query, page = 0, useSemantic = current.useSemantic, append = false)
        }
    }

    fun updateHubSearchQuery(query: String) {
        hubSearchState.update { it.copy(query = query, errorMessage = null) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(360L)
            val s = hubSearchState.value
            runHubSearch(query = s.query, page = 0, useSemantic = s.useSemantic, append = false)
        }
    }

    fun toggleHubSearchSemantic(useSemantic: Boolean) {
        hubSearchState.update { it.copy(useSemantic = useSemantic, errorMessage = null) }
        searchDebounceJob?.cancel()
        runHubSearch(query = hubSearchState.value.query, page = 0, useSemantic = useSemantic, append = false)
    }

    fun loadMoreHubSearch() {
        val s = hubSearchState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        runHubSearch(query = s.query, page = s.page + 1, useSemantic = s.useSemantic, append = true)
    }

    fun retryHubSearch() {
        val s = hubSearchState.value
        runHubSearch(query = s.query, page = 0, useSemantic = s.useSemantic, append = false)
    }

    private fun runHubSearch(query: String, page: Int, useSemantic: Boolean, append: Boolean) {
        viewModelScope.launch {
            hubSearchState.update {
                if (append) it.copy(isLoadingMore = true, errorMessage = null)
                else it.copy(isLoading = true, errorMessage = null)
            }
            spaceRepository.searchHubSpaces(
                query = query,
                page = page,
                pageSize = 20,
                useSemantic = useSemantic
            ).fold(
                onSuccess = { res ->
                    hubSearchState.update { current ->
                        val merged = if (append) {
                            (current.items + res.items).distinctBy { it.repoId.lowercase() }
                        } else {
                            res.items
                        }
                        current.copy(
                            items = merged,
                            page = page,
                            hasMore = res.hasMore,
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { err ->
                    hubSearchState.update {
                        it.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = err.message ?: "Offline"
                        )
                    }
                }
            )
        }
    }

    fun consumeToast() {
        toastMessage.value = null
    }
}
