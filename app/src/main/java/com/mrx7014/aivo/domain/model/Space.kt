package com.mrx7014.aivo.domain.model

import kotlinx.serialization.Serializable

enum class SpaceMode {
    OPENAI,
    GRADIO_NATIVE,
    WEBVIEW,
    PENDING
}

enum class ConversationType {
    API,
    SPACE
}

enum class SpaceAvailabilityState {
    READY,
    SLEEPING_OR_STARTING,
    QUEUED,
    RATE_LIMITED,
    GPU_QUOTA_EXCEEDED,
    AUTH_REQUIRED,
    OFFLINE
}

enum class SpaceErrorKind {
    NONE,
    NOT_FOUND,
    PRIVATE_OR_GATED,
    SLEEPING_OR_STARTING,
    RATE_LIMITED,
    GPU_QUOTA_EXCEEDED,
    AUTH_REQUIRED,
    OPENAI_INCOMPATIBLE,
    SESSION_EXPIRED,
    OFFLINE,
    UNKNOWN
}

@Serializable
data class GradioParamSpec(
    val index: Int,
    val name: String = "",
    val component: String = "",
    val pythonType: String = "",
    val hasDefault: Boolean = false,
    val defaultValueJson: String? = null
)

@Serializable
data class GradioChatEndpointSpec(
    val endpointName: String,
    val apiPrefix: String = "/gradio_api",
    val promptParamIndex: Int,
    val promptIsMultimodal: Boolean = false,
    val historyParamIndex: Int? = null,
    val historyUsesMessageDicts: Boolean = true,
    val fileParamIndex: Int? = null,
    val outputIndex: Int = 0,
    val outputIsChatbot: Boolean = false,
    val parameters: List<GradioParamSpec> = emptyList(),
    val expectsServerSession: Boolean = false
)

data class SpaceConfig(
    val id: String,
    val repoId: String,
    val directUrl: String,
    val name: String,
    val description: String,
    val emoji: String = "",
    val sdk: String = "",
    val mode: SpaceMode = SpaceMode.WEBVIEW,
    val userForcedWebView: Boolean = false,
    val gradioEndpoint: String? = null,
    val gradioApiPrefix: String? = null,
    val gradioSpec: GradioChatEndpointSpec? = null,
    val openaiModelId: String? = null,
    val hasApiKey: Boolean = false,
    val pinned: Boolean = false,
    val supportsAttachments: Boolean = false,
    val supportsThinking: Boolean = false,
    val supportsSearch: Boolean = false,
    val lastUrl: String? = null,
    val lastScrollY: Int = 0,
    val hasShownPrivacyNotice: Boolean = false,
    val createdAt: Long = 0L,
    val lastCheckedAt: Long? = null
) {
    val effectiveMode: SpaceMode
        get() = if (userForcedWebView) SpaceMode.WEBVIEW else mode

    val canonicalPageUrl: String?
        get() = repoId.takeIf { it.contains('/') }?.let { "https://huggingface.co/spaces/$it" }
}

data class SpaceWithSecret(
    val config: SpaceConfig,
    val apiKey: String
) {
    override fun toString(): String =
        "SpaceWithSecret(id=${config.id}, repoId=${config.repoId}, hasKey=${apiKey.isNotEmpty()})"
}

data class SpaceHubMetadata(
    val repoId: String,
    val directUrl: String,
    val title: String,
    val shortDescription: String,
    val emoji: String,
    val sdk: String,
    val runtimeStage: String,
    val likes: Int = 0,
    val isPrivate: Boolean = false,
    val isGated: Boolean = false,
    val isDisabled: Boolean = false
)

sealed interface SpaceMetadataOutcome {
    data class Success(val metadata: SpaceHubMetadata) : SpaceMetadataOutcome
    data class Failed(val errorKind: SpaceErrorKind, val message: String, val httpStatus: Int? = null) : SpaceMetadataOutcome
}

data class SpaceModeDetectionResult(
    val mode: SpaceMode,
    val availability: SpaceAvailabilityState = SpaceAvailabilityState.READY,
    val openaiModelId: String? = null,
    val gradioSpec: GradioChatEndpointSpec? = null,
    val supportsAttachments: Boolean = false,
    val supportsThinking: Boolean = false,
    val supportsSearch: Boolean = false,
    val detailMessage: String = ""
)

data class SpaceHubSearchItem(
    val repoId: String,
    val owner: String,
    val name: String,
    val shortDescription: String,
    val emoji: String,
    val sdk: String,
    val likes: Int,
    val runtimeStage: String = "",
    val directUrl: String = ""
)

data class SpaceSearchPage(
    val items: List<SpaceHubSearchItem>,
    val hasMore: Boolean,
    val nextCursor: String? = null
)
