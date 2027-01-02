package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.data.local.dao.SavedBookmarkDao
import com.mrx7014.aivo.data.local.entity.SavedBookmarkEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

enum class SavedBookmarkKind {
    REPLY,
    CODE_BLOCK
}

data class SavedBookmark(
    val id: String,
    val conversationId: String,
    val conversationTitle: String,
    val messageId: String,
    val kind: SavedBookmarkKind,
    val title: String,
    val content: String,
    val codeLanguage: String = "",
    val modelId: String? = null,
    val providerName: String? = null,
    val createdAt: Long
)

@Singleton
class SavedBookmarkRepository @Inject constructor(
    private val dao: SavedBookmarkDao
) {
    fun observeAll(): Flow<List<SavedBookmark>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<SavedBookmark> =
        dao.getAll().map { it.toDomain() }

    /**
     * Toggles a reply bookmark for [messageId]. Returns `true` if saved, `false` if removed.
     */
    suspend fun toggleReplyBookmark(
        conversationId: String,
        conversationTitle: String,
        messageId: String,
        content: String,
        modelId: String?,
        providerName: String?
    ): Boolean {
        val existing = dao.getReplyBookmark(messageId)
        if (existing != null) {
            dao.deleteById(existing.id)
            return false
        }
        val firstLine = content.lineSequence()
            .map { it.trim().trimStart('#', '*', '-', '>', ' ') }
            .firstOrNull { it.isNotBlank() }
            ?.take(80)
            ?: conversationTitle
        dao.upsert(
            SavedBookmarkEntity(
                id = "bm_reply_${UUID.randomUUID()}",
                conversationId = conversationId,
                conversationTitle = conversationTitle,
                messageId = messageId,
                kind = SavedBookmarkKind.REPLY.name,
                title = firstLine,
                content = content,
                codeLanguage = "",
                modelId = modelId,
                providerName = providerName,
                createdAt = System.currentTimeMillis()
            )
        )
        return true
    }

    suspend fun saveCodeBlockBookmark(
        conversationId: String,
        conversationTitle: String,
        messageId: String,
        language: String,
        code: String,
        modelId: String?,
        providerName: String?
    ): SavedBookmark {
        val cleanLang = language.trim()
        val firstCodeLine = code.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            ?.take(72)
            ?: cleanLang.ifBlank { "Code" }
        val entity = SavedBookmarkEntity(
            id = "bm_code_${UUID.randomUUID()}",
            conversationId = conversationId,
            conversationTitle = conversationTitle,
            messageId = messageId,
            kind = SavedBookmarkKind.CODE_BLOCK.name,
            title = firstCodeLine,
            content = code,
            codeLanguage = cleanLang,
            modelId = modelId,
            providerName = providerName,
            createdAt = System.currentTimeMillis()
        )
        dao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun restoreBookmark(bookmark: SavedBookmark) {
        dao.upsert(bookmark.toEntity())
    }

    suspend fun deleteBookmark(id: String) {
        dao.deleteById(id)
    }

    private fun SavedBookmarkEntity.toDomain(): SavedBookmark = SavedBookmark(
        id = id,
        conversationId = conversationId,
        conversationTitle = conversationTitle,
        messageId = messageId,
        kind = runCatching { SavedBookmarkKind.valueOf(kind) }.getOrDefault(SavedBookmarkKind.REPLY),
        title = title,
        content = content,
        codeLanguage = codeLanguage,
        modelId = modelId,
        providerName = providerName,
        createdAt = createdAt
    )

    private fun SavedBookmark.toEntity(): SavedBookmarkEntity = SavedBookmarkEntity(
        id = id,
        conversationId = conversationId,
        conversationTitle = conversationTitle,
        messageId = messageId,
        kind = kind.name,
        title = title,
        content = content,
        codeLanguage = codeLanguage,
        modelId = modelId,
        providerName = providerName,
        createdAt = createdAt
    )
}
