package com.mrx7014.aivo.domain.model

enum class ProviderPreset(
    val displayName: String,
    val defaultBaseUrl: String,
    val suggestedDefaultModel: String,
    val docsUrl: String,
    val getApiKeyUrl: String,
    val baseUrlPlaceholder: String,
    val modelPlaceholder: String,
    val apiKeyPlaceholder: String
) {
    NVIDIA(
        displayName = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        suggestedDefaultModel = "nvidia/nemotron-3-ultra-550b-a55b",
        docsUrl = "https://build.nvidia.com/models",
        getApiKeyUrl = "https://build.nvidia.com/settings/api-keys",
        baseUrlPlaceholder = "https://integrate.api.nvidia.com/v1",
        modelPlaceholder = "e.g. nvidia/nemotron-3-ultra-550b-a55b",
        apiKeyPlaceholder = "nvapi-..."
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        suggestedDefaultModel = "openrouter/free",
        docsUrl = "https://openrouter.ai/models",
        getApiKeyUrl = "https://openrouter.ai/keys",
        baseUrlPlaceholder = "https://openrouter.ai/api/v1",
        modelPlaceholder = "e.g. openrouter/free or deepseek/deepseek-r1:free",
        apiKeyPlaceholder = "sk-or-v1-..."
    ),
    GROQ(
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        suggestedDefaultModel = "openai/gpt-oss-120b",
        docsUrl = "https://console.groq.com/docs/models",
        getApiKeyUrl = "https://console.groq.com/keys",
        baseUrlPlaceholder = "https://api.groq.com/openai/v1",
        modelPlaceholder = "e.g. openai/gpt-oss-120b or llama-3.3-70b-versatile",
        apiKeyPlaceholder = "gsk_..."
    ),
    GOOGLE(
        displayName = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
        suggestedDefaultModel = "gemini-helium",
        docsUrl = "https://aistudio.google.com/docs/models",
        getApiKeyUrl = "https://aistudio.google.com/apikey",
        baseUrlPlaceholder = "https://generativelanguage.googleapis.com/v1beta/openai/",
        modelPlaceholder = "e.g. gemini-3.8-flash or gemini-helium",
        apiKeyPlaceholder = "AIza..."
    ),
    HUGGINGFACE(
        displayName = "Hugging Face",
        defaultBaseUrl = "https://router.huggingface.co/v1",
        suggestedDefaultModel = "Qwen/Qwen2.5-72B-Instruct",
        docsUrl = "https://huggingface.co/models",
        getApiKeyUrl = "https://huggingface.co/settings/tokens",
        baseUrlPlaceholder = "https://router.huggingface.co/v1 or any HF Space/Blog/Model URL",
        modelPlaceholder = "e.g. Qwen/Qwen2.5-72B-Instruct (optional for HF Space)",
        apiKeyPlaceholder = "hf_... (optional for public Spaces)"
    ),
    CUSTOM(
        displayName = "Custom OpenAI-Compatible",
        defaultBaseUrl = "https://api.openai.com/v1",
        suggestedDefaultModel = "",
        docsUrl = "",
        getApiKeyUrl = "",
        baseUrlPlaceholder = "https://api.example.com/v1 or https://space.hf.space/",
        modelPlaceholder = "e.g. gpt-4o-mini or custom-model-id",
        apiKeyPlaceholder = "sk-... (optional if public)"
    )
}

enum class HealthStatus {
    UNKNOWN,
    HEALTHY,
    DEGRADED,
    ERROR
}

data class NamedApiKey(
    val id: String,
    val label: String,
    val isActive: Boolean = false,
    val createdAt: Long = 0L
)

data class ProviderConfig(
    val id: String,
    val name: String,
    val preset: ProviderPreset,
    val baseUrl: String,
    val defaultModel: String,
    val hasApiKey: Boolean,
    val namedApiKeys: List<NamedApiKey> = emptyList(),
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
