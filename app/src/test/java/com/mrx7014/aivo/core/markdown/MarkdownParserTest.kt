package com.mrx7014.aivo.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun parsesHeadingsCodeBlocksListsQuotesAndTables() {
        val md = """
            # Title
            
            Hello **world** with `code` and [link](https://example.com).
            
            ```kotlin
            fun greet() = "Hi"
            ```
            
            > A calm quote
            
            - First item
            - Second item
            
            | Model | Free |
            | --- | --- |
            | Aivo | Yes |
        """.trimIndent()

        val blocks = MarkdownParser.parse(md)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)

        val para = blocks[1] as MarkdownBlock.Paragraph
        assertTrue(para.spans.any { it == InlineSpan.Bold("world") })
        assertTrue(para.spans.any { it == InlineSpan.Code("code") })
        assertTrue(para.spans.any { it == InlineSpan.Link("link", "https://example.com") })

        val code = blocks[2] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("""fun greet() = "Hi"""", code.code)

        assertTrue(blocks[3] is MarkdownBlock.BlockQuote)
        assertEquals(2, (blocks[4] as MarkdownBlock.BulletList).items.size)

        val table = blocks[5] as MarkdownBlock.Table
        assertEquals(2, table.headers.size)
        assertEquals(1, table.rows.size)
    }
}
