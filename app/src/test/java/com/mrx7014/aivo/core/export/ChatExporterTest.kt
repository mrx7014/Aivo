package com.mrx7014.aivo.core.export

import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.SearchSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatExporterTest {

    @Test
    fun buildMarkdownRedactsSecretsAndExcludesGeminiGroundingLinks() {
        val messages = listOf(
            ChatMessage(
                id = "1",
                conversationId = "c1",
                role = MessageRole.USER,
                content = "Check my key sk-or-v1-supersecret1234567890 and Bearer mytokensecret12345",
                createdAt = 1L
            ),
            ChatMessage(
                id = "2",
                conversationId = "c1",
                role = MessageRole.ASSISTANT,
                content = "Grounded reply text",
                modelId = "gemini-2.5-flash",
                isGeminiGrounded = true,
                searchSources = listOf(SearchSource("Secret link", "https://example.com/grounded")),
                createdAt = 2L
            ),
            ChatMessage(
                id = "3",
                conversationId = "c1",
                role = MessageRole.ASSISTANT,
                content = "Regular web search reply",
                modelId = "llama-3.3-70b",
                isGeminiGrounded = false,
                searchSources = listOf(SearchSource("Kotlin Docs", "https://kotlinlang.org")),
                createdAt = 3L
            )
        )

        val md = ChatExporter.buildMarkdown("Demo Chat", "Gemini 2.5 Flash", messages)
        assertFalse(md.contains("sk-or-v1-supersecret"))
        assertFalse(md.contains("mytokensecret12345"))
        assertTrue(md.contains("[REDACTED]"))
        assertFalse(md.contains("https://example.com/grounded"))
        assertTrue(md.contains("https://kotlinlang.org"))
    }
}
