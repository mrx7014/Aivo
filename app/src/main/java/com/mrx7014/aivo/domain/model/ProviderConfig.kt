package com.mrx7014.aivo.domain.model

enum class ProviderPreset(
    val displayName: String,
    val defaultBaseUrl: String,
    val suggestedDefaultModel: String,
    val docsUrl: String
) {
    NVIDIA(
        displayName = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        suggestedDefaultModel = "nvidia/nemotron-3-ultra-550b-a55b",
        docsUrl = "https://build.nvidia.com/models"
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        suggestedDefaultModel = "openrouter/free",
        docsUrl = "https://openrouter.ai/models"
    ),
    GROQ(
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        suggestedDefaultModel = "openai/gpt-oss-120b",
        docsUrl = "https://console.groq.com/docs/models"
    ),
    GOOGLE(
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
        suggestedDefaultModel = "gemini-helium",
        docsUrl = "https://aistudio.google.com/docs/models"
    ),
    CUSTOM(
        displayName = "Custom OpenAI-Compatible",
        defaultBaseUrl = "https://api.openai.com/v1",
        suggestedDefaultModel = "",
        docsUrl = ""
    )
}

enum class HealthStatus {
    UNKNOWN,
    HEALTHY,
    DEGRADED,
    ERROR
}

data class ProviderConfig(
    val id: String,
    val name: String,
    val preset: ProviderPreset,
    val baseUrl: String,
    val defaultModel: String,
    val hasApiKey: Boolean,
    val fallbackEnabled: Boolean = true,
    val priority: Int = 0,
    val healthStatus: HealthStatus = HealthStatus.UNKNOWN,
    val lastLatencyMs: Long? = null,
    val lastHttpStatus: Int? = null,
    val lastError: String? = null,
    val lastCheckedAt: Long? = null
) {
    fun normalizedBaseUrl(): String = baseUrl.trim().trimEnd('/')
}

data class ProviderWithSecret(
    val config: ProviderConfig,
    val apiKey: String
) {
    override fun toString(): String = "ProviderWithSecret(id=${config.id}, name=${config.name}, hasKey=${apiKey.isNotEmpty()})"
}
