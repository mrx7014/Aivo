package com.mrx7014.aivo.core.chat

import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextWindowEstimatorTest {

    @Test
    fun usesLiveModelContextLengthWhenAvailable() {
        val live = listOf(
            AiModel(
                id = "custom/model-256k",
                displayName = "Model 256K",
                providerPreset = ProviderPreset.OPENROUTER,
                contextLength = 256_000
            )
        )
        val (ctx, isEstimated) = ContextWindowEstimator.resolveContextLength(
            preset = ProviderPreset.OPENROUTER,
            modelId = "custom/model-256k",
            liveModels = live
        )
        assertEquals(256_000, ctx)
        assertFalse(isEstimated)
    }

    @Test
    fun marksFallbackHeuristicContextLengthAsEstimated() {
        val (ctx, isEstimated) = ContextWindowEstimator.resolveContextLength(
            preset = ProviderPreset.CUSTOM,
            modelId = "unknown-local-model"
        )
        assertEquals(ContextWindowEstimator.DEFAULT_FALLBACK_CONTEXT_TOKENS, ctx)
        assertTrue(isEstimated)
    }

    @Test
    fun estimatesConversationFillAndFlagsNearLimit() {
        val longBody = "a".repeat(30_000) // ~8,800 tokens
        val msgs = listOf(
            ChatMessage(id = "1", conversationId = "c1", role = MessageRole.USER, content = longBody, createdAt = 1L),
            ChatMessage(id = "2", conversationId = "c1", role = MessageRole.ASSISTANT, content = longBody, createdAt = 2L)
        )
        val live = listOf(
            AiModel(
                id = "small/ctx",
                displayName = "Small",
                providerPreset = ProviderPreset.CUSTOM,
                contextLength = 20_000
            )
        )
        val est = ContextWindowEstimator.estimateConversation(
            messages = msgs,
            preset = ProviderPreset.CUSTOM,
            modelId = "small/ctx",
            liveModels = live
        )
        assertTrue(est.isEstimated)
        assertFalse(est.isContextLengthEstimated)
        assertTrue(est.fillFraction >= 0.70f)
        assertTrue(est.isNearLimit)
    }
}
