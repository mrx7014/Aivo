package com.mrx7014.aivo.domain.model

enum class ActivityEventType {
    REQUEST,
    RESPONSE,
    FALLBACK,
    TOOL_CALL,
    TOOL_RESULT,
    REASONING,
    TERMUX,
    ERROR
}

data class ActivityEvent(
    val id: String,
    val conversationId: String?,
    val timestamp: Long,
    val type: ActivityEventType,
    val title: String,
    val statusCode: Int? = null,
    val durationMs: Long? = null,
    val detail: String = ""
)
