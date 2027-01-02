package com.mrx7014.aivo.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val preset: String,
    val baseUrl: String,
    val encryptedApiKey: String,
    val namedApiKeysJson: String = "[]",
    val defaultModel: String,
    val fallbackEnabled: Boolean,
    val priority: Int,
    val healthStatus: String,
    val lastLatencyMs: Long?,
    val lastHttpStatus: Int?,
    val lastError: String?,
    val lastCheckedAt: Long?
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long = 0xFF00A896L,
    val isUncensored: Boolean = false,
    val systemPrompt: String = "",
    val defaultProviderId: String? = null,
    val defaultModelId: String? = null,
    val createdAt: Long
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val providerId: String?,
    val modelId: String?,
    val personaId: String?,
    val folderId: String? = null,
    val isPinned: Boolean,
    val isUncensored: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessagePreview: String,
    val lastModelProviderName: String? = null,
    val conversationType: String = "API",
    val spaceId: String? = null
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["conversationId", "createdAt"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val reasoning: String?,
    val providerName: String?,
    val modelId: String?,
    val latencyMs: Long?,
    val tokenCount: Int? = null,
    val tokensPerSecond: Float? = null,
    val branchGroupId: String? = null,
    val branchIndex: Int = 0,
    val isSelectedBranch: Boolean = true,
    val attachmentsJson: String,
    val toolCallsJson: String,
    val termuxProposalsJson: String,
    val memoryProposalsJson: String,
    val searchSourcesJson: String = "[]",
    val fallbackNoticeJson: String?,
    val isGeminiGrounded: Boolean = false,
    val groundingExpiresAt: Long? = null,
    val isInterrupted: Boolean = false,
    val isTruncated: Boolean = false,
    val isPendingOffline: Boolean = false,
    val isPinned: Boolean = false,
    val isError: Boolean,
    val createdAt: Long
)

@Entity(tableName = "favorite_models", primaryKeys = ["providerPreset", "modelId"])
data class FavoriteModelEntity(
    val providerPreset: String,
    val modelId: String,
    val displayName: String,
    val modelPageUrl: String,
    val supportsVision: Boolean,
    val isFreeConfirmed: Boolean,
    val verifiedDate: String?,
    val addedAt: Long
)

@Entity(tableName = "personas")
data class PersonaEntity(
    @PrimaryKey val id: String,
    val name: String,
    val avatar: String,
    val identity: String,
    val userInfo: String,
    val abilities: String,
    val allowedToolsCsv: String,
    val temperature: Float,
    val isDefault: Boolean,
    val preferredProviderId: String? = null,
    val preferredModelId: String? = null,
    val createdAt: Long
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val content: String,
    val category: String,
    val isEnabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "spaces",
    indices = [
        Index(value = ["repoId"]),
        Index(value = ["directUrl"])
    ]
)
data class SpaceEntity(
    @PrimaryKey val id: String,
    val repoId: String,
    val directUrl: String,
    val name: String,
    val description: String,
    val emoji: String = "",
    val sdk: String = "",
    val mode: String = "WEBVIEW",
    val userForcedWebView: Boolean = false,
    val gradioEndpoint: String? = null,
    val gradioApiPrefix: String? = null,
    val gradioInputSchemaJson: String? = null,
    val openaiModelId: String? = null,
    val encryptedApiKey: String = "",
    val pinned: Boolean = false,
    val supportsAttachments: Boolean = false,
    val supportsThinking: Boolean = false,
    val supportsSearch: Boolean = false,
    val lastUrl: String? = null,
    val lastScrollY: Int = 0,
    val hasShownPrivacyNotice: Boolean = false,
    val createdAt: Long,
    val lastCheckedAt: Long? = null
)

@Entity(
    tableName = "arena_votes",
    indices = [Index(value = ["createdAt"])]
)
data class ArenaVoteEntity(
    @PrimaryKey val roundKey: String,
    val leftProviderId: String,
    val leftProviderName: String,
    val leftModelId: String,
    val rightProviderId: String,
    val rightProviderName: String,
    val rightModelId: String,
    val choice: String,
    val leftLatencyMs: Long? = null,
    val rightLatencyMs: Long? = null,
    val leftTokensPerSecond: Float? = null,
    val rightTokensPerSecond: Float? = null,
    val createdAt: Long,
    val updatedAt: Long
)
