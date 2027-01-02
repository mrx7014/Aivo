package com.mrx7014.aivo.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class FollowUpParserTest {

    @Test
    fun parsesNumberedAndBulletedSuggestionsAndCapsAtThree() {
        val raw = """
            1. Can you show a Compose example?
            2. How does this behave in RTL Arabic?
            - What are the performance trade-offs?
            4. Fourth suggestion should be ignored
        """.trimIndent()

        val parsed = ChatRepository.parseFollowUpLines(raw)
        assertEquals(
            listOf(
                "Can you show a Compose example?",
                "How does this behave in RTL Arabic?",
                "What are the performance trade-offs?"
            ),
            parsed
        )
    }

    @Test
    fun stripsQuotesAndDeduplicates() {
        val raw = """
            • "اشرح لي الخطوة الأولى بالتفصيل"
            • "اشرح لي الخطوة الأولى بالتفصيل"
            * اعطني مثال عملي بالكوتلن
            tiny
        """.trimIndent()

        val parsed = ChatRepository.parseFollowUpLines(raw)
        assertEquals(
            listOf(
                "اشرح لي الخطوة الأولى بالتفصيل",
                "اعطني مثال عملي بالكوتلن"
            ),
            parsed
        )
    }
}
