package com.mrx7014.aivo.core.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSearchMatcherTest {

    @Test
    fun findsAllCaseInsensitiveHitsAcrossArabicAndEnglishMessages() {
        val messages = listOf(
            ChatMessage(id = "m1", conversationId = "c1", role = MessageRole.USER, content = "Kotlin Coroutines and kotlin flow", createdAt = 1L),
            ChatMessage(id = "m2", conversationId = "c1", role = MessageRole.ASSISTANT, content = "مثال على Kotlin في أندرويد", createdAt = 2L),
            ChatMessage(id = "m3", conversationId = "c1", role = MessageRole.ASSISTANT, content = "No match here", createdAt = 3L)
        )

        val hits = ChatSearchMatcher.findHits(messages, "kotlin")
        assertEquals(3, hits.size)
        assertEquals("m1", hits[0].messageId)
        assertEquals(0, hits[0].occurrenceInMessage)
        assertEquals("m1", hits[1].messageId)
        assertEquals(1, hits[1].occurrenceInMessage)
        assertEquals("m2", hits[2].messageId)
        assertEquals(1, hits[2].messageIndex)
    }

    @Test
    fun highlightsMatchedSpansInAnnotatedString() {
        val highlighted = ChatSearchMatcher.highlightAnnotatedString(
            source = AnnotatedString("Hello Aivo and aivo!"),
            query = "aivo",
            highlightBg = Color.Yellow,
            highlightFg = Color.Black
        )
        assertEquals(2, highlighted.spanStyles.size)
        assertEquals(6, highlighted.spanStyles[0].start)
        assertEquals(10, highlighted.spanStyles[0].end)
        assertEquals(15, highlighted.spanStyles[1].start)
        assertEquals(19, highlighted.spanStyles[1].end)
    }

    @Test
    fun blankQueryReturnsEmptyHitsAndOriginalString() {
        val messages = listOf(
            ChatMessage(id = "m1", conversationId = "c1", role = MessageRole.USER, content = "Hello", createdAt = 1L)
        )
        assertTrue(ChatSearchMatcher.findHits(messages, "   ").isEmpty())
    }
}
