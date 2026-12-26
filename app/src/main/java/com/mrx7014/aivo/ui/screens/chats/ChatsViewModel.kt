package com.mrx7014.aivo.ui.screens.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.repository.ChatRepository
import com.mrx7014.aivo.data.repository.ProviderRepository
import com.mrx7014.aivo.domain.model.Conversation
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
    val searchQuery: String = "",
    val pinned: List<Conversation> = emptyList(),
    val recent: List<Conversation> = emptyList(),
    val exportedShareText: Pair<String, String>? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val providerRepository: ProviderRepository,
    private val preferences: AppPreferences
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val pendingExport = MutableStateFlow<Pair<String, String>?>(null)

    private val uncensoredModeFlow = preferences.settingsFlow
        .map { it.uncensoredMode }
        .distinctUntilChanged()

    private val conversationsFlow = combine(searchQuery, uncensoredModeFlow) { q, uncensored ->
        q to uncensored
    }.flatMapLatest { (q, uncensored) ->
        chatRepository.observeConversations(query = q, isUncensored = uncensored)
    }

    val uiState: StateFlow<ChatsUiState> = combine(
        searchQuery,
        conversationsFlow,
        pendingExport
    ) { query, all, export ->
        ChatsUiState(
            searchQuery = query,
            pinned = all.filter { it.isPinned },
            recent = all.filter { !it.isPinned },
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

    fun createNewChat(defaultTitle: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val settings = preferences.settingsFlow.first()
            val providers = providerRepository.getAllProviders()
            val active = providers.firstOrNull { it.id == settings.activeProviderId } ?: providers.firstOrNull()
            val conv = chatRepository.createConversation(
                title = defaultTitle,
                providerId = if (settings.uncensoredMode) null else active?.id,
                modelId = if (settings.uncensoredMode) settings.activeUncensoredModel.name else active?.defaultModel?.takeIf { it.isNotBlank() },
                personaId = settings.activePersonaId,
                isUncensored = settings.uncensoredMode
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
