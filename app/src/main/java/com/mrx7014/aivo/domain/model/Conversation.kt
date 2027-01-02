package com.mrx7014.aivo.domain.model

import kotlinx.serialization.Serializable

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
    TOOL
}

@Serializable
enum class AttachmentType {
    IMAGE,
    FILE
}

@Serializable
data class MessageAttachment(
    val id: String,
    val type: AttachmentType,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val localPathOrUri: String = "",
    val base64Data: String = "",
    val textContent: String = "",
    val isMetadataOnly: Boolean = false
)

@Serializable
data class SearchSource(
    val title: String,
    val url: String,
    val providerTag: String = ""
)

@Serializable
enum class ProposalStatus {
    PENDING,
    APPROVED,
    EXECUTED,
    DISMISSED,
    FAILED
}

@Serializable
data class TermuxProposal(
    val id: String,
    val command: String,
    val arguments: List<String> = emptyList(),
    val workdir: String = "",
    val background: Boolean = false,
    val reason: String = "",
    val isHighRisk: Boolean = false,
    val status: ProposalStatus = ProposalStatus.PENDING,
    val exitCode: Int? = null,
    val stdout: String = "",
    val stderr: String = ""
) {
    fun fullCommandLine(): String =
        if (arguments.isEmpty()) command else "$command ${arguments.joinToString(" ")}"
}

@Serializable
data class MemoryProposal(
    val id: String,
    val content: String,
    val category: String = "",
    val status: ProposalStatus = ProposalStatus.PENDING
)

@Serializable
data class ToolCallRecord(
    val id: String,
    val name: String,
    val argumentsJson: String,
    val resultSummary: String = "",
    val durationMs: Long = 0L,
    val isError: Boolean = false
)

@Serializable
data class FallbackNotice(
    val fromProviderName: String,
    val fromModel: String,
    val toProviderName: String,
    val toModel: String,
    val reason: String
)

data class ChatFolder(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF00A896L,
    val isUncensored: Boolean = false,
    val systemPrompt: String = "",
    val defaultProviderId: String? = null,
    val defaultModelId: String? = null,
    val createdAt: Long
)

data class Conversation(
    val id: String,
    val title: String,
    val providerId: String?,
    val modelId: String?,
    val personaId: String?,
    val folderId: String? = null,
    val isPinned: Boolean = false,
    val isUncensored: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessagePreview: String = "",
    val lastModelProviderName: String? = null,
    val conversationType: ConversationType = ConversationType.API,
    val spaceId: String? = null
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val reasoning: String? = null,
    val providerName: String? = null,
    val modelId: String? = null,
    val latencyMs: Long? = null,
    val tokenCount: Int? = null,
    val tokensPerSecond: Float? = null,
    val branchGroupId: String? = null,
    val branchIndex: Int = 0,
    val branchTotal: Int = 1,
    val attachments: List<MessageAttachment> = emptyList(),
    val toolCalls: List<ToolCallRecord> = emptyList(),
    val termuxProposals: List<TermuxProposal> = emptyList(),
    val memoryProposals: List<MemoryProposal> = emptyList(),
    val searchSources: List<SearchSource> = emptyList(),
    val fallbackNotice: FallbackNotice? = null,
    val isGeminiGrounded: Boolean = false,
    val groundingExpiresAt: Long? = null,
    /** Transient in-memory Google Search Suggestions HTML — NEVER persisted to Room/export/backup. */
    val geminiSearchSuggestionsHtml: String? = null,
    val isStreaming: Boolean = false,
    val isInterrupted: Boolean = false,
    val isTruncated: Boolean = false,
    val isPendingOffline: Boolean = false,
    val isPinned: Boolean = false,
    val isError: Boolean = false,
    val createdAt: Long
)
