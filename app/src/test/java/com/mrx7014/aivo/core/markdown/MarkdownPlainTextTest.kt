package com.mrx7014.aivo.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPlainTextTest {

    @Test
    fun `toPlainPreview strips markdown headings, bold, links, and bullets`() {
        val raw = """
            ## Summary
            - **First** item with [docs](https://example.com) and `inlineCode`
            > Quoted *italic* line
        """.trimIndent()

        val preview = MarkdownPlainText.toPlainPreview(raw, maxLen = 140)
        assertFalse(preview.contains("##"))
        assertFalse(preview.contains("**"))
        assertFalse(preview.contains("`"))
        assertFalse(preview.contains("https://example.com"))
        assertTrue(preview.contains("Summary"))
        assertTrue(preview.contains("First item with docs and inlineCode"))
        assertTrue(preview.contains("Quoted italic line"))
    }

    @Test
    fun `toPlainPreview strips fenced code blocks cleanly`() {
        val raw = "Here is code:\n```kotlin\nval secret = 42\n```\nDone!"
        val preview = MarkdownPlainText.toPlainPreview(raw)
        assertFalse(preview.contains("```"))
        assertTrue(preview.contains("Here is code:"))
        assertTrue(preview.contains("Done!"))
    }

    @Test
    fun `isFirstStrongRtl detects direction from first strong character`() {
        assertEquals(true, MarkdownPlainText.isFirstStrongRtl("مرحباً Android"))
        assertEquals(true, MarkdownPlainText.isFirstStrongRtl("123. أهلاً بكم"))
        assertEquals(false, MarkdownPlainText.isFirstStrongRtl("Hello مرحباً"))
        assertEquals(null, MarkdownPlainText.isFirstStrongRtl("12345 !@#"))
    }
}
