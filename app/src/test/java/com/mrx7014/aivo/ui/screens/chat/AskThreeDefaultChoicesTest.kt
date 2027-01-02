package com.mrx7014.aivo.ui.screens.chat

import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AskThreeDefaultChoicesTest {

    @Test
    fun picksThreeDistinctModelsWhenAvailableAcrossConfiguredProviders() {
        val providers = listOf(
            ProviderConfig(
                id = "p1",
                name = "OpenRouter",
                preset = ProviderPreset.OPENROUTER,
                baseUrl = ProviderPreset.OPENROUTER.defaultBaseUrl,
                hasApiKey = true,
                defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
                fallbackEnabled = true,
                priority = 0
            ),
            ProviderConfig(
                id = "p2",
                name = "Groq",
                preset = ProviderPreset.GROQ,
                baseUrl = ProviderPreset.GROQ.defaultBaseUrl,
                hasApiKey = true,
                defaultModel = "llama-3.3-70b-versatile",
                fallbackEnabled = true,
                priority = 1
            )
        )

        val choices = buildDefaultThreeChoices(
            providers = providers,
            liveModelsByProviderId = emptyMap(),
            selectedProviderId = "p1",
            selectedModelId = "meta-llama/llama-3.3-70b-instruct:free"
        )
        assertEquals(3, choices.size)
        val distinctPairs = choices.map { "${it.providerId}|${it.modelId}" }.toSet()
        assertEquals(3, distinctPairs.size)
    }

    @Test
    fun returnsEmptyWhenNoProvidersConfigured() {
        val choices = buildDefaultThreeChoices(
            providers = emptyList(),
            liveModelsByProviderId = emptyMap(),
            selectedProviderId = null,
            selectedModelId = ""
        )
        assertTrue(choices.isEmpty())
    }
}
