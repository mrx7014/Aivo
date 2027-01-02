package com.mrx7014.aivo.ui.screens.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.data.repository.SpaceRepository
import com.mrx7014.aivo.domain.model.ChatFolder
import com.mrx7014.aivo.domain.model.Conversation
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SpaceConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatsUiState(
    val isLoaded: Boolean = false,
    val searchQuery: String = "",
    val folders: List<ChatFolder> = emptyList(),
    val selectedFolderId: String? = null,
    val pinned: List<Conversation> = emptyList(),
    val recent: List<Conversation> = emptyList(),
    val providers: List<com.mrx7014.aivo.domain.model.ProviderConfig> = emptyList(),
    val providerNamesById: Map<String, String> = emptyMap(),
    val providerPresetsById: Map<String, ProviderPreset> = emptyMap(),
    val spacesById: Map<String, SpaceConfig> = emptyMap(),
    val exportedShareText: Pair<String, String>? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val providerRepository: ProviderRepository,
    private val spaceRepository: SpaceRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFolderId = MutableStateFlow<String?>(null)
    private val pendingExport = MutableStateFlow<Pair<String, String>?>(null)

    private val uncensoredModeFlow = preferences.settingsFlow
        .map { it.uncensoredMode }
        .distinctUntilChanged()

    private val foldersFlow = uncensoredModeFlow.flatMapLatest { uncensored ->
        selectedFolderId.value = null
        chatRepository.observeFolders(isUncensored = uncensored)
    }

    private val conversationsFlow = combine(searchQuery, uncensoredModeFlow) { q, uncensored ->
        q to uncensored
    }.flatMapLatest { (q, uncensored) ->
        chatRepository.observeConversations(query = q, isUncensored = uncensored)
    }

    private val providersListFlow = providerRepository.observeProviders()

    private val spacesByIdFlow = spaceRepository.observeSpaces()
        .map { spaces -> spaces.associateBy { it.id } }

    private val filterBundleFlow = combine(
        searchQuery,
        foldersFlow,
        selectedFolderId
    ) { query, folders, activeFolder ->
        Triple(query, folders, activeFolder)
    }

    val uiState: StateFlow<ChatsUiState> = combine(
        filterBundleFlow,
        conversationsFlow,
        providersListFlow,
        spacesByIdFlow,
        pendingExport
    ) { (query, folders, activeFolder), all, providers, spacesById, export ->
        val validFolder = activeFolder?.takeIf { id -> folders.any { it.id == id } }
        val filtered = if (validFolder == null) all else all.filter { it.folderId == validFolder }
        ChatsUiState(
            isLoaded = true,
            searchQuery = query,
            folders = folders,
            selectedFolderId = validFolder,
            pinned = filtered.filter { it.isPinned },
            recent = filtered.filter { !it.isPinned },
            providers = providers,
            providerNamesById = providers.associate { it.id to it.name },
            providerPresetsById = providers.associate { it.id to it.preset },
            spacesById = spacesById,
            exportedShareText = export
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatsUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectFolder(folderId: String?) {
        selectedFolderId.value = folderId
    }

    fun createFolder(
        name: String,
        colorHex: Long,
        systemPrompt: String = "",
        defaultProviderId: String? = null,
        defaultModelId: String? = null
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val isUncensored = preferences.settingsFlow.first().uncensoredMode
            chatRepository.createFolder(
                name = name,
                colorHex = colorHex,
                isUncensored = isUncensored,
                systemPrompt = systemPrompt,
                defaultProviderId = defaultProviderId,
                defaultModelId = defaultModelId
            )
        }
    }

    fun renameFolder(folderId: String, name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            chatRepository.renameFolder(folderId, name, colorHex)
        }
    }

    fun updateFolder(
        folderId: String,
        name: String,
        colorHex: Long,
        systemPrompt: String,
        defaultProviderId: String?,
        defaultModelId: String?
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            chatRepository.updateFolder(
                folderId = folderId,
                name = name,
                colorHex = colorHex,
                systemPrompt = systemPrompt,
                defaultProviderId = defaultProviderId,
                defaultModelId = defaultModelId
            )
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            if (selectedFolderId.value == folderId) selectedFolderId.value = null
            chatRepository.deleteFolder(folderId)
        }
    }

    fun assignFolder(conversationId: String, folderId: String?) {
        viewModelScope.launch {
            chatRepository.assignFolder(conversationId, folderId)
        }
    }

    fun createNewChat(defaultTitle: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val settings = preferences.settingsFlow.first()
            val providers = providerRepository.getAllProviders()
            val folder = selectedFolderId.value?.let { chatRepository.getFolder(it) }
            // Folder default provider/model takes precedence over app & persona defaults
            val folderProvider = folder?.defaultProviderId?.let { pid -> providers.firstOrNull { it.id == pid } }
            val active = folderProvider
                ?: providers.firstOrNull { it.id == settings.activeProviderId }
                ?: providers.firstOrNull()
            val selectedModelId = if (settings.uncensoredMode) {
                settings.activeUncensoredModel.name
            } else {
                folder?.defaultModelId?.takeIf { it.isNotBlank() }
                    ?: active?.defaultModel?.takeIf { it.isNotBlank() }
                    ?: active?.preset?.suggestedDefaultModel?.takeIf { it.isNotBlank() }
            }
            val selectedProviderName = if (settings.uncensoredMode) {
                settings.activeUncensoredModel.name
            } else {
                active?.name
            }
            val conv = chatRepository.createConversation(
                title = defaultTitle,
                providerId = if (settings.uncensoredMode) null else active?.id,
                modelId = selectedModelId,
                personaId = settings.activePersonaId,
                folderId = selectedFolderId.value,
                isUncensored = settings.uncensoredMode,
                providerName = selectedProviderName
            )
            onCreated(conv.id)
        }
    }

    fun togglePin(conversation: Conversation) {
        viewModelScope.launch {
            chatRepository.setPinned(conversation.id, !conversation.isPinned)
        }
    }

    fun rename(conversationId: String, newTitle: String) {
        viewModelScope.launch {
            chatRepository.renameConversation(conversationId, newTitle)
        }
    }

    fun delete(conversationId: String) {
        viewModelScope.launch {
            chatRepository.deleteConversation(conversationId)
        }
    }

    fun exportMarkdown(conversation: Conversation) {
        viewModelScope.launch {
            val md = chatRepository.exportToMarkdown(conversation.id)
            pendingExport.value = "${conversation.title}.md" to md
        }
    }

    fun exportJson(conversation: Conversation) {
        viewModelScope.launch {
            val jsonStr = chatRepository.exportToJson(conversation.id)
            pendingExport.value = "${conversation.title}.json" to jsonStr
        }
    }

    fun consumeExport() {
        pendingExport.value = null
    }
}
