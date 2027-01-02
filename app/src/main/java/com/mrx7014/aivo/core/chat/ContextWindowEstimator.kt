package com.mrx7014.aivo.core.chat

import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.ProviderPreset

data class ContextWindowEstimate(
    val usedTokens: Int,
    val maxContextTokens: Int,
    val fillFraction: Float,
    val isEstimated: Boolean,
    val isContextLengthEstimated: Boolean
) {
    val percentFull: Int
        get() = (fillFraction * 100f).toInt().coerceIn(0, 100)

    val isNearLimit: Boolean
        get() = fillFraction >= 0.70f
}

/**
 * Estimates how full the current conversation's context window is.
 * Always labels estimates transparently when exact token counts or model context sizes are unknown.
 */
object ContextWindowEstimator {

    const val DEFAULT_FALLBACK_CONTEXT_TOKENS = 128_000
    private const val SYSTEM_PROMPT_OVERHEAD_TOKENS = 320

    fun resolveContextLength(
        preset: ProviderPreset?,
        modelId: String,
        liveModels: List<AiModel> = emptyList()
    ): Pair<Int, Boolean> {
        val clean = modelId.trim()
        if (clean.isNotEmpty()) {
            liveModels.firstOrNull { it.id.equals(clean, ignoreCase = true) }
                ?.contextLength
                ?.takeIf { it >= 1024 }
                ?.let { return it to false }

            if (preset != null) {
                VerifiedFreeModels.find(preset, clean)
                    ?.contextLength
                    ?.takeIf { it >= 1024 }
                    ?.let { return it to false }
            }
            VerifiedFreeModels.ALL.firstOrNull { it.id.equals(clean, ignoreCase = true) }
                ?.contextLength
                ?.takeIf { it >= 1024 }
                ?.let { return it to false }
        }

        val lower = clean.lowercase()
        val heuristic = when {
            lower.contains("gemini-2") || lower.contains("gemini-3") || lower.contains("gemini-helium") -> 1_048_576
            lower.contains("claude-3") || lower.contains("claude-4") -> 200_000
            lower.contains("gpt-4o") || lower.contains("gpt-5") || lower.contains("llama-3.3") -> 128_000
            lower.contains("qwen") || lower.contains("deepseek") -> 128_000
            else -> DEFAULT_FALLBACK_CONTEXT_TOKENS
        }
        return heuristic to true
    }

    /**
     * Conservative multilingual token estimator (~3.4 chars per token across English & Arabic).
     */
    fun estimateTextTokens(text: String): Int {
        if (text.isBlank()) return 0
        val chars = text.length
        return ((chars / 3.4) + 1).toInt().coerceAtLeast(1)
    }

    fun estimateConversation(
        messages: List<ChatMessage>,
        preset: ProviderPreset?,
        modelId: String,
        liveModels: List<AiModel> = emptyList()
    ): ContextWindowEstimate {
        val (maxCtx, ctxEstimated) = resolveContextLength(preset, modelId, liveModels)
        if (messages.isEmpty()) {
            return ContextWindowEstimate(
                usedTokens = 0,
                maxContextTokens = maxCtx,
                fillFraction = 0f,
                isEstimated = true,
                isContextLengthEstimated = ctxEstimated
            )
        }

        var totalTokens = SYSTEM_PROMPT_OVERHEAD_TOKENS
        var anyEstimated = true
        for (msg in messages) {
            if (msg.isError) continue
            val contentTokens = msg.tokenCount?.takeIf { it > 0 } ?: estimateTextTokens(msg.content)
            val reasoningTokens = estimateTextTokens(msg.reasoning.orEmpty())
            val attachmentTokens = msg.attachments.sumOf { att ->
                if (att.textContent.isNotBlank()) estimateTextTokens(att.textContent)
                else if (att.base64Data.isNotBlank()) 768 // typical vision tile token cost
                else 32
            }
            totalTokens += contentTokens + reasoningTokens + attachmentTokens + 8
        }

        val fraction = (totalTokens.toFloat() / maxCtx.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        return ContextWindowEstimate(
            usedTokens = totalTokens,
            maxContextTokens = maxCtx,
            fillFraction = fraction,
            isEstimated = anyEstimated,
            isContextLengthEstimated = ctxEstimated
        )
    }
}
