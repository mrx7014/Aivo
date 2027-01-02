package com.mrx7014.aivo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mrx7014.aivo.data.local.entity.ArenaVoteEntity
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.FavoriteModelEntity
import com.mrx7014.aivo.data.local.entity.FolderEntity
import com.mrx7014.aivo.data.local.entity.MemoryEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import com.mrx7014.aivo.data.local.entity.PersonaEntity
import com.mrx7014.aivo.data.local.entity.ProviderEntity
import com.mrx7014.aivo.data.local.entity.SpaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders WHERE isUncensored = :isUncensored ORDER BY createdAt ASC")
    fun observeAll(isUncensored: Boolean): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    suspend fun getAll(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Query("UPDATE folders SET name = :name, colorHex = :colorHex WHERE id = :id")
    suspend fun update(id: String, name: String, colorHex: Long)

    @Query(
        """
        UPDATE folders
        SET name = :name,
            colorHex = :colorHex,
            systemPrompt = :systemPrompt,
            defaultProviderId = :defaultProviderId,
            defaultModelId = :defaultModelId
        WHERE id = :id
        """
    )
    suspend fun updateFull(
        id: String,
        name: String,
        colorHex: Long,
        systemPrompt: String,
        defaultProviderId: String?,
        defaultModelId: String?
    )

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM folders WHERE isUncensored = :isUncensored")
    suspend fun deleteAllByUncensored(isUncensored: Boolean)
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY priority ASC, name ASC")
    fun observeAll(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers ORDER BY priority ASC, name ASC")
    suspend fun getAll(): List<ProviderEntity>

    @Query("SELECT * FROM providers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(provider: ProviderEntity)

    @Query("UPDATE providers SET encryptedApiKey = :encryptedApiKey, namedApiKeysJson = :namedApiKeysJson WHERE id = :id")
    suspend fun updateApiKeys(id: String, encryptedApiKey: String, namedApiKeysJson: String)

    @Query("DELETE FROM providers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        """
        UPDATE providers
        SET healthStatus = :status,
            lastLatencyMs = :latencyMs,
            lastHttpStatus = :httpStatus,
            lastError = :error,
            lastCheckedAt = :checkedAt
        WHERE id = :id
        """
    )
    suspend fun updateHealth(
        id: String,
        status: String,
        latencyMs: Long?,
        httpStatus: Int?,
        error: String?,
        checkedAt: Long
    )
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations WHERE isUncensored = :isUncensored ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAll(isUncensored: Boolean): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    suspend fun getAll(): List<ConversationEntity>

    @Query(
        """
        SELECT DISTINCT c.* FROM conversations c
        LEFT JOIN messages m ON c.id = m.conversationId
        WHERE c.isUncensored = :isUncensored
          AND (c.title LIKE '%' || :query || '%' OR m.content LIKE '%' || :query || '%')
        ORDER BY c.isPinned DESC, c.updatedAt DESC
        """
    )
    fun search(query: String, isUncensored: Boolean): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ConversationEntity?>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE spaceId = :spaceId ORDER BY updatedAt DESC")
    fun observeBySpaceId(spaceId: String): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE spaceId = :spaceId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestForSpace(spaceId: String): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET folderId = :folderId WHERE id = :id")
    suspend fun setFolder(id: String, folderId: String?)

    @Query("UPDATE conversations SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolder(folderId: String)

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: String, title: String, updatedAt: Long)

    @Query("UPDATE conversations SET providerId = :providerId, modelId = :modelId, lastModelProviderName = :providerName, conversationType = :conversationType, spaceId = :spaceId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateModelSelection(
        id: String,
        providerId: String?,
        modelId: String?,
        providerName: String?,
        conversationType: String = "API",
        spaceId: String? = null,
        updatedAt: Long
    )

    @Query("UPDATE conversations SET personaId = :personaId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePersona(id: String, personaId: String?, updatedAt: Long)

    @Query("UPDATE conversations SET lastMessagePreview = :preview, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePreview(id: String, preview: String, updatedAt: Long)

    @Query(
        """
        UPDATE conversations
        SET lastMessagePreview = :preview,
            modelId = :modelId,
            lastModelProviderName = COALESCE(:providerName, lastModelProviderName),
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updatePreviewAndModel(
        id: String,
        preview: String,
        modelId: String,
        providerName: String?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE conversations
        SET modelId = :modelId,
            lastModelProviderName = COALESCE(:providerName, lastModelProviderName)
        WHERE id = :id
        """
    )
    suspend fun updateReplyModel(id: String, modelId: String, providerName: String?)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM conversations WHERE spaceId = :spaceId")
    suspend fun deleteBySpaceId(spaceId: String)

    @Query("DELETE FROM conversations WHERE isUncensored = :isUncensored")
    suspend fun deleteAllByUncensored(isUncensored: Boolean): Int
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, branchIndex ASC")
    fun observeForConversation(conversationId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND isSelectedBranch = 1 ORDER BY createdAt ASC")
    suspend fun getForConversation(conversationId: String): List<MessageEntity>

    @Query(
        """
        SELECT * FROM messages
        WHERE conversationId = :conversationId
          AND role = 'ASSISTANT'
          AND isSelectedBranch = 1
          AND isError = 0
          AND modelId IS NOT NULL
          AND TRIM(modelId) != ''
        ORDER BY createdAt DESC
        LIMIT 1
        """
    )
    suspend fun getLatestAssistantMessage(conversationId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY createdAt ASC, branchIndex ASC")
    suspend fun getAllBranchesForConversation(conversationId: String): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    suspend fun getAll(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Query("UPDATE messages SET isSelectedBranch = 0 WHERE conversationId = :conversationId AND branchGroupId = :branchGroupId")
    suspend fun deselectBranchGroup(conversationId: String, branchGroupId: String)

    @Query("UPDATE messages SET isSelectedBranch = 1 WHERE conversationId = :conversationId AND branchGroupId = :branchGroupId AND branchIndex = :branchIndex")
    suspend fun selectBranch(conversationId: String, branchGroupId: String, branchIndex: Int)

    @Query("UPDATE messages SET branchGroupId = :branchGroupId WHERE id = :id")
    suspend fun setBranchGroupId(id: String, branchGroupId: String)

    @Query("SELECT COALESCE(MAX(branchIndex), -1) FROM messages WHERE conversationId = :conversationId AND branchGroupId = :branchGroupId")
    suspend fun getMaxBranchIndex(conversationId: String, branchGroupId: String): Int

    @Query("UPDATE messages SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE messages SET isPendingOffline = 0 WHERE id = :id")
    suspend fun clearPendingOffline(id: String)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId AND isPendingOffline = 1 ORDER BY createdAt ASC")
    suspend fun getPendingOffline(conversationId: String): List<MessageEntity>

    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND createdAt > :afterTimestamp")
    suspend fun deleteAfter(conversationId: String, afterTimestamp: Long)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM messages WHERE isGeminiGrounded = 1 AND groundingExpiresAt IS NOT NULL AND groundingExpiresAt <= :nowMs")
    suspend fun deleteExpiredGroundedMessages(nowMs: Long): Int
}

@Dao
interface FavoriteModelDao {
    @Query("SELECT * FROM favorite_models ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FavoriteModelEntity)

    @Query("DELETE FROM favorite_models WHERE providerPreset = :providerPreset AND modelId = :modelId")
    suspend fun delete(providerPreset: String, modelId: String)
}

@Dao
interface PersonaDao {
    @Query("SELECT * FROM personas ORDER BY isDefault DESC, createdAt ASC")
    fun observeAll(): Flow<List<PersonaEntity>>

    @Query("SELECT * FROM personas ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAll(): List<PersonaEntity>

    @Query("SELECT * FROM personas WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PersonaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(persona: PersonaEntity)

    @Query("DELETE FROM personas WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE isEnabled = 1 ORDER BY updatedAt DESC")
    suspend fun getEnabled(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memory: MemoryEntity)

    @Update
    suspend fun update(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SpaceDao {
    @Query("SELECT * FROM spaces ORDER BY pinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<SpaceEntity>>

    @Query("SELECT * FROM spaces WHERE mode = 'OPENAI' AND userForcedWebView = 0 ORDER BY pinned DESC, name ASC")
    fun observeOpenAiSpaces(): Flow<List<SpaceEntity>>

    @Query("SELECT * FROM spaces ORDER BY pinned DESC, createdAt DESC")
    suspend fun getAll(): List<SpaceEntity>

    @Query("SELECT * FROM spaces WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<SpaceEntity?>

    @Query("SELECT * FROM spaces WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SpaceEntity?

    @Query("SELECT * FROM spaces WHERE LOWER(repoId) = LOWER(:repoId) OR LOWER(directUrl) = LOWER(:directUrl) LIMIT 1")
    suspend fun findByRepoIdOrDirectUrl(repoId: String, directUrl: String): SpaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(space: SpaceEntity)

    @Query("UPDATE spaces SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE spaces SET name = :name, description = :description WHERE id = :id")
    suspend fun updateDetails(id: String, name: String, description: String)

    @Query("UPDATE spaces SET userForcedWebView = :forced WHERE id = :id")
    suspend fun setUserForcedWebView(id: String, forced: Boolean)

    @Query("UPDATE spaces SET lastUrl = :lastUrl, lastScrollY = :lastScrollY WHERE id = :id")
    suspend fun updateWebViewState(id: String, lastUrl: String?, lastScrollY: Int)

    @Query("UPDATE spaces SET hasShownPrivacyNotice = 1 WHERE id = :id")
    suspend fun markPrivacyNoticeShown(id: String)

    @Query("UPDATE spaces SET encryptedApiKey = :encryptedApiKey WHERE id = :id")
    suspend fun updateEncryptedApiKey(id: String, encryptedApiKey: String)

    @Query("DELETE FROM spaces WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ArenaVoteDao {
    @Query("SELECT * FROM arena_votes ORDER BY createdAt ASC, roundKey ASC")
    fun observeAllOrdered(): Flow<List<ArenaVoteEntity>>

    @Query("SELECT * FROM arena_votes ORDER BY createdAt ASC, roundKey ASC")
    suspend fun getAllOrdered(): List<ArenaVoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vote: ArenaVoteEntity)

    @Query("DELETE FROM arena_votes WHERE roundKey = :roundKey")
    suspend fun deleteByRoundKey(roundKey: String)

    @Query("DELETE FROM arena_votes")
    suspend fun deleteAll()
}
