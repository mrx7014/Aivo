package com.mrx7014.aivo.core.preferences

import kotlinx.serialization.Serializable

@Serializable
data class UncensoredModel(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val endpointUrl: String,
    val logoUrl: String = "",
    val description: String = "",
    val isBuiltIn: Boolean = false
) {
    val hostLabel: String
        get() = sourceUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .trimEnd('/')

    val terminalHandle: String
        get() = name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "xortron" }
}

object UncensoredModelsDefaults {
    const val XORTRON_ID = "xortron-default"

    val XORTRON = UncensoredModel(
        id = XORTRON_ID,
        name = "Xortron",
        sourceUrl = "https://darkc0de-chat.hf.space/",
        endpointUrl = "https://darkc0de-chat.hf.space/v1/chat/completions",
        logoUrl = "",
        description = "Unfiltered dark-link model hosted on darkc0de-chat.hf.space with SSE streaming, queue telemetry, and no API key required.",
        isBuiltIn = true
    )

    val DEFAULT_LIST: List<UncensoredModel> = listOf(XORTRON)
}
