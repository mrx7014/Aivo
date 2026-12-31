package com.mrx7014.aivo.core.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTitleGeneratorTest {

    @Test
    fun stripsEnglishConversationalFillers() {
        val title = ChatTitleGenerator.generateTitle(
            userPrompt = "Hi! Could you please explain how Kotlin coroutines work in Android?",
            assistantReply = "Kotlin coroutines are lightweight threads..."
        )
        assertTrue("Expected meaningful title, got: $title", title.startsWith("Kotlin coroutines"))
        assertTrue(title.length <= 43)
        assertFalse(title.lowercase().startsWith("hi"))
        assertFalse(title.lowercase().contains("could you"))
    }

    @Test
    fun stripsArabicConversationalFillers() {
        val title = ChatTitleGenerator.generateTitle(
            userPrompt = "السلام عليكم، ممكن تشرحلي الذكاء الاصطناعي التوليدي ببساطة؟",
            assistantReply = "الذكاء الاصطناعي التوليدي هو فرع من التعلم العميق..."
        )
        assertTrue("Expected Arabic topic title, got: $title", title.contains("الذكاء الاصطناعي"))
        assertFalse(title.startsWith("السلام عليكم"))
        assertFalse(title.startsWith("ممكن"))
    }

    @Test
    fun usesAssistantHeadingWhenUserPromptIsGeneric() {
        val title = ChatTitleGenerator.generateTitle(
            userPrompt = "Explain this",
            assistantReply = "Sure! Here is a breakdown:\n\n## OAuth 2.0 PKCE Flow\nPKCE protects mobile apps from code interception."
        )
        assertEquals("OAuth 2.0 PKCE Flow", title)
    }

    @Test
    fun usesAssistantTopicForArabicGenericPromptWithAttachment() {
        val title = ChatTitleGenerator.generateTitle(
            userPrompt = "لخص ده",
            assistantReply = "بالتأكيد!\n# خطة التسويق للربع الثالث\nتتضمن الخطة ثلاث مراحل رئيسية.",
            attachmentName = "report_q3_final.pdf"
        )
        assertEquals("خطة التسويق للربع الثالث", title)
    }

    @Test
    fun fallsBackToCleanAttachmentNameWhenPromptEmptyAndReplyHasNoHeading() {
        val title = ChatTitleGenerator.draftTitle(
            userPrompt = "",
            attachmentName = "quarterly_budget_2026.xlsx"
        )
        assertEquals("Quarterly budget 2026", title)
    }

    @Test
    fun stripsMarkdownAndUrlsAndBoundsLength() {
        val title = ChatTitleGenerator.generateTitle(
            userPrompt = "Check **Jetpack Compose** performance tips at https://developer.android.com/compose/perf for very long lists and animations",
            assistantReply = "Here are performance tips..."
        )
        assertFalse(title.contains("**"))
        assertFalse(title.contains("https://"))
        assertTrue("Expected bounded title <= 43 chars, got ${title.length}: $title", title.length <= 43)
    }
}
