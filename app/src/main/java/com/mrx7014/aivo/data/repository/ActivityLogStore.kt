package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.domain.model.ActivityEvent
import com.mrx7014.aivo.domain.model.ActivityEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityLogStore @Inject constructor() {
    private val _events = MutableStateFlow<List<ActivityEvent>>(emptyList())
    val events: StateFlow<List<ActivityEvent>> = _events.asStateFlow()

    private companion object {
        const val MAX_EVENTS = 250
    }

    fun record(
        type: ActivityEventType,
        title: String,
        detail: String = "",
        conversationId: String? = null,
        statusCode: Int? = null,
        durationMs: Long? = null,
        knownSecrets: Collection<String> = emptyList()
    ) {
        val event = ActivityEvent(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            timestamp = System.currentTimeMillis(),
            type = type,
            title = SecretRedactor.redact(title, knownSecrets),
            statusCode = statusCode,
            durationMs = durationMs,
            detail = SecretRedactor.redact(detail, knownSecrets)
        )
        _events.update { current ->
            (listOf(event) + current).take(MAX_EVENTS)
        }
    }

    fun clear() {
        _events.value = emptyList()
    }

    fun formatSanitizedLog(): String =
        events.value.reversed().joinToString("\n") { ev ->
            val status = ev.statusCode?.let { " HTTP=$it" }.orEmpty()
            val dur = ev.durationMs?.let { " ${it}ms" }.orEmpty()
            val detailPart = if (ev.detail.isNotBlank()) "\n  ${ev.detail}" else ""
            "[${ev.type.name}]$status$dur ${ev.title}$detailPart"
        }
}
