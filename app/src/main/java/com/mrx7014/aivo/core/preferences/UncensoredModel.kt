package com.mrx7014.aivo.core.preferences

import com.mrx7014.aivo.domain.model.ProviderPreset
import kotlinx.serialization.Serializable

object UncensoredApiMode {
    const val AUTO = "AUTO"
    const val DARKLINK = "DARKLINK"
    const val OPENAI = "OPENAI"
    const val GRADIO_SPACE = "GRADIO_SPACE"
}

@Serializable
data class UncensoredModel(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val endpointUrl: String,
    val logoUrl: String = "",
    val description: String = "",
    val isBuiltIn: Boolean = false,
    val providerPresetName: String = ProviderPreset.HUGGINGFACE.name,
    val modelId: String = "",
    val apiMode: String = UncensoredApiMode.AUTO,
    val encryptedApiKey: String = ""
) {
    val providerPreset: ProviderPreset
        get() = runCatching { ProviderPreset.valueOf(providerPresetName) }
            .getOrDefault(ProviderPreset.HUGGINGFACE)

    val hasApiKey: Boolean
        get() = encryptedApiKey.isNotBlank()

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
            .ifBlank { "aivo-dark" }
}

object UncensoredModelsDefaults {
    const val XORTRON_ID = "xortron-default"

    val XORTRON = UncensoredModel(
        id = XORTRON_ID,
        name = "Xortron",
        sourceUrl = "https://darkc0de-chat.hf.space/",
        endpointUrl = "https://darkc0de-chat.hf.space/v1/chat/completions",
        logoUrl = "",
        description = "Built-in unfiltered model with SSE streaming, live queue telemetry, and no API key required.",
        isBuiltIn = true,
        providerPresetName = ProviderPreset.HUGGINGFACE.name,
        modelId = "",
        apiMode = UncensoredApiMode.DARKLINK,
        encryptedApiKey = ""
    )

    val DEFAULT_LIST: List<UncensoredModel> = listOf(XORTRON)
}
