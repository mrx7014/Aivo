package com.mrx7014.aivo.core.preferences

import com.mrx7014.aivo.domain.model.ProviderPreset

/**
 * Pure prefix-based API key provider detector.
 *
 * Verified against current (2026–2027) provider key formats:
 * - OpenRouter: `sk-or-v1-...` (and legacy `sk-or-...`)
 * - Groq: `gsk_...`
 * - Google Gemini (Google AI Studio): legacy `AIza...` and 2026+ Auth Keys `AQ....`
 * - Hugging Face: `hf_...`
 * - NVIDIA NIM: `nvapi-...`
 *
 * Security invariant: never logs, prints, or stores raw key strings.
 */
object ApiKeyProviderDetector {

    private const val MIN_KEY_LENGTH = 8

    /**
     * Detects the matching [ProviderPreset] from an API key prefix, or returns null
     * when the prefix is unknown or the input is too short to be a key.
     */
    fun detect(rawInput: String): ProviderPreset? {
        val trimmed = rawInput.trim()
        if (trimmed.length < MIN_KEY_LENGTH) return null
        if (trimmed.any { it.isWhitespace() }) return null

        return when {
            trimmed.startsWith("sk-or-v1-") || trimmed.startsWith("sk-or-") -> ProviderPreset.OPENROUTER
            trimmed.startsWith("gsk_") -> ProviderPreset.GROQ
            trimmed.startsWith("AIza") || trimmed.startsWith("AQ.") -> ProviderPreset.GOOGLE
            trimmed.startsWith("hf_") -> ProviderPreset.HUGGINGFACE
            trimmed.startsWith("nvapi-") -> ProviderPreset.NVIDIA
            else -> null
        }
    }
}
