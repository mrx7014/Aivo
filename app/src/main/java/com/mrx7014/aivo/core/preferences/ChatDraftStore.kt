package com.mrx7014.aivo.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mrx7014.aivo.domain.model.MessageAttachment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class ChatScrollPosition(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0,
    val autoFollow: Boolean = true
)

data class ChatDraft(
    val text: String = "",
    val attachments: List<MessageAttachment> = emptyList(),
    val quotedText: String? = null
) {
    val isEmpty: Boolean
        get() = text.isEmpty() && attachments.isEmpty() && quotedText.isNullOrBlank()
}

@Serializable
private data class PersistedTextDraft(
    val text: String = "",
    val quotedText: String? = null
)

/**
 * Holds per-chat unsent drafts (text + attachments + quoted snippet) and scroll positions.
 *
 * Security / privacy guarantees:
 * - Normal chat text drafts are persisted to local DataStore so unsent text survives restarts.
 * - Full attachment payloads and scroll positions live in memory per chat key.
 * - Private (Ghost) mode drafts and scroll positions live **strictly in memory** and are NEVER
 *   serialized or written to disk.
 */
@Singleton
class ChatDraftStore(
    private val dataStore: DataStore<Preferences>?,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    @Inject
    constructor(dataStore: DataStore<Preferences>) : this(
        dataStore = dataStore,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    )

    companion object {
        const val GHOST_KEY = "__ghost_private_draft__"
        const val NEW_NORMAL_KEY = "__new_normal_chat__"
        const val NEW_UNCENSORED_KEY = "__new_uncensored_chat__"
        private val KEY_PERSISTED_DRAFTS = stringPreferencesKey("chat_text_drafts_v1")
        private const val MAX_PERSISTED_CHATS = 40
        private const val MAX_PERSISTED_TEXT_CHARS = 8_000

        fun keyFor(
            conversationId: String?,
            isGhost: Boolean,
            isUncensored: Boolean
        ): String = when {
            isGhost -> GHOST_KEY
            !conversationId.isNullOrBlank() -> conversationId
            isUncensored -> NEW_UNCENSORED_KEY
            else -> NEW_NORMAL_KEY
        }

        fun isPrivateKey(key: String): Boolean = key == GHOST_KEY
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    private val _drafts = MutableStateFlow<Map<String, ChatDraft>>(emptyMap())
    val drafts: StateFlow<Map<String, ChatDraft>> = _drafts.asStateFlow()

    private val _scrollPositions = MutableStateFlow<Map<String, ChatScrollPosition>>(emptyMap())
    val scrollPositions: StateFlow<Map<String, ChatScrollPosition>> = _scrollPositions.asStateFlow()

    init {
        if (dataStore != null) {
            scope.launch {
                val prefs = runCatching { dataStore.data.first() }.getOrNull() ?: return@launch
                val raw = prefs[KEY_PERSISTED_DRAFTS] ?: return@launch
                val decoded = runCatching {
                    json.decodeFromString<Map<String, PersistedTextDraft>>(raw)
                }.getOrNull().orEmpty()
                if (decoded.isNotEmpty()) {
                    _drafts.update { current ->
                        val merged = current.toMutableMap()
                        decoded.forEach { (key, persisted) ->
                            // Never restore private drafts from disk (defense in depth)
                            if (!isPrivateKey(key) && !merged.containsKey(key)) {
                                val draft = ChatDraft(
                                    text = persisted.text,
                                    quotedText = persisted.quotedText
                                )
                                if (!draft.isEmpty) {
                                    merged[key] = draft
                                }
                            }
                        }
                        merged
                    }
                }
            }
        }
    }

    fun getDraft(key: String): ChatDraft = _drafts.value[key] ?: ChatDraft()

    fun updateText(key: String, text: String) {
        updateDraft(key) { it.copy(text = text) }
    }

    fun setQuotedText(key: String, quotedText: String?) {
        val clean = quotedText?.trim()?.takeIf { it.isNotEmpty() }
        updateDraft(key) { it.copy(quotedText = clean) }
    }

    fun addAttachments(key: String, attachments: List<MessageAttachment>) {
        if (attachments.isEmpty()) return
        updateDraft(key) { it.copy(attachments = it.attachments + attachments) }
    }

    fun removeAttachment(key: String, attachmentId: String) {
        updateDraft(key) { current ->
            current.copy(attachments = current.attachments.filterNot { it.id == attachmentId })
        }
    }

    fun clearDraft(key: String) {
        val removed = _drafts.value.containsKey(key)
        if (!removed) return
        _drafts.update { it - key }
        if (!isPrivateKey(key)) {
            persistNormalTextDraftsAsync()
        }
    }

    fun clearGhostSession() {
        _drafts.update { it - GHOST_KEY }
        _scrollPositions.update { it - GHOST_KEY }
    }

    /**
     * Moves any unsent draft from a "new chat" key to a newly created conversation ID
     * (rarely needed when sending, useful if attachments or quote remain).
     */
    fun migrateDraft(fromKey: String, toKey: String) {
        if (fromKey == toKey || isPrivateKey(fromKey) || isPrivateKey(toKey)) return
        val existing = _drafts.value[fromKey] ?: return
        _drafts.update { (it - fromKey) + (toKey to existing) }
        persistNormalTextDraftsAsync()
    }

    fun saveScrollPosition(key: String, position: ChatScrollPosition) {
        _scrollPositions.update { it + (key to position) }
    }

    fun getScrollPosition(key: String): ChatScrollPosition? = _scrollPositions.value[key]

    fun clearScrollPosition(key: String) {
        _scrollPositions.update { it - key }
    }

    private fun updateDraft(key: String, transform: (ChatDraft) -> ChatDraft) {
        _drafts.update { map ->
            val updated = transform(map[key] ?: ChatDraft())
            if (updated.isEmpty) {
                map - key
            } else {
                map + (key to updated)
            }
        }
        if (!isPrivateKey(key)) {
            persistNormalTextDraftsAsync()
        }
    }

    private fun persistNormalTextDraftsAsync() {
        val ds = dataStore ?: return
        val snapshot = _drafts.value
            .filterKeys { !isPrivateKey(it) && it != NEW_UNCENSORED_KEY }
            .mapValues { (_, draft) ->
                PersistedTextDraft(
                    text = draft.text.take(MAX_PERSISTED_TEXT_CHARS),
                    quotedText = draft.quotedText?.take(1_200)
                )
            }
            .filterValues { it.text.isNotEmpty() || !it.quotedText.isNullOrBlank() }
            .entries
            .take(MAX_PERSISTED_CHATS)
            .associate { it.key to it.value }

        scope.launch {
            runCatching {
                ds.edit { prefs ->
                    if (snapshot.isEmpty()) {
                        prefs.remove(KEY_PERSISTED_DRAFTS)
                    } else {
                        prefs[KEY_PERSISTED_DRAFTS] = json.encodeToString(snapshot)
                    }
                }
            }
        }
    }
}
