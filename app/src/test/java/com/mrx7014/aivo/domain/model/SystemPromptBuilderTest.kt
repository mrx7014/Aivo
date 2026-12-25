package com.mrx7014.aivo.domain.model

import org.junit.Assert.assertTrue
import org.junit.Test

class SystemPromptBuilderTest {

    @Test
    fun `builds structured system prompt with persona fields, memories, and untrusted data rule`() {
        val persona = Persona(
            id = "p1",
            name = "Architect",
            avatar = "⌘",
            identity = "Senior Android engineer",
            userInfo = "User prefers Kotlin and Arabic explanations",
            abilities = "Write clean Compose UI",
            allowedTools = setOf(AllowedTool.CALCULATOR, AllowedTool.URL_READER),
            temperature = 0.3f
        )
        val memories = listOf(
            MemoryEntry(
                id = "m1",
                content = "Prefers concise answers",
                category = "style",
                isEnabled = true,
                createdAt = 1L,
                updatedAt = 1L
            )
        )

        val prompt = SystemPromptBuilder.build(persona, memories)
        assertTrue(prompt.contains("Senior Android engineer"))
        assertTrue(prompt.contains("User prefers Kotlin and Arabic explanations"))
        assertTrue(prompt.contains("Write clean Compose UI"))
        assertTrue(prompt.contains("calculator"))
        assertTrue(prompt.contains("read_url"))
        assertTrue(prompt.contains("[style] Prefers concise answers"))
        assertTrue(prompt.contains(SystemPromptBuilder.UNTRUSTED_DATA_SECURITY_RULE))
    }

    @Test
    fun `null persona still includes default identity and untrusted data security rule`() {
        val prompt = SystemPromptBuilder.build(null, emptyList())
        assertTrue(prompt.contains("Aivo"))
        assertTrue(prompt.contains(SystemPromptBuilder.UNTRUSTED_DATA_SECURITY_RULE))
    }
}
