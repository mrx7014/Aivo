package com.mrx7014.aivo.core.markdown

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val spans: List<InlineSpan>) : MarkdownBlock
    data class Paragraph(val spans: List<InlineSpan>) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class BlockQuote(val spans: List<InlineSpan>) : MarkdownBlock
    data class BulletList(val items: List<List<InlineSpan>>) : MarkdownBlock
    data class NumberedList(val items: List<Pair<Int, List<InlineSpan>>>) : MarkdownBlock
    data class Table(val headers: List<List<InlineSpan>>, val rows: List<List<List<InlineSpan>>>) : MarkdownBlock
    data class Image(val alt: String, val url: String) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
}

sealed interface InlineSpan {
    data class Text(val text: String) : InlineSpan
    data class Bold(val text: String) : InlineSpan
    data class Italic(val text: String) : InlineSpan
    data class BoldItalic(val text: String) : InlineSpan
    data class Strikethrough(val text: String) : InlineSpan
    data class Code(val code: String) : InlineSpan
    data class Link(val label: String, val url: String) : InlineSpan
}

object MarkdownParser {

    private val headingRegex = Regex("""^(#{1,6})\s+(.+)$""")
    private val hrRegex = Regex("""^(\s*[-*_]\s*){3,}$""")
    private val bulletRegex = Regex("""^\s*[-*+]\s+(.+)$""")
    private val numberedRegex = Regex("""^\s*(\d+)\.\s+(.+)$""")
    private val imageRegex = Regex("""^!\[([^\]]*)\]\(([^)\s]+)(?:\s+"[^"]*")?\)$""")
    private val tableDividerRegex = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?\s*$""")

    fun parse(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Fenced code block (``` or ~~~)
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                val fence = if (trimmed.startsWith("```")) "```" else "~~~"
                val lang = trimmed.removePrefix(fence).trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith(fence)) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++ // skip closing fence
                blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                continue
            }

            // Standalone Markdown image: ![alt](url)
            val imageMatch = imageRegex.matchEntire(trimmed)
            if (imageMatch != null) {
                val alt = imageMatch.groupValues[1].trim()
                val url = imageMatch.groupValues[2].trim()
                if (url.startsWith("https://", ignoreCase = true) ||
                    url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("data:image/", ignoreCase = true)
                ) {
                    blocks.add(MarkdownBlock.Image(alt = alt, url = url))
                    i++
                    continue
                }
            }

            // Horizontal rule
            if (hrRegex.matches(trimmed)) {
                blocks.add(MarkdownBlock.HorizontalRule)
                i++
                continue
            }

            // Heading
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                val level = headingMatch.groupValues[1].length
                val content = headingMatch.groupValues[2].trim()
                blocks.add(MarkdownBlock.Heading(level, parseInline(content)))
                i++
                continue
            }

            // Table (header | divider | rows)
            if (trimmed.contains("|") && i + 1 < lines.size && tableDividerRegex.matches(lines[i + 1])) {
                val headers = splitTableRow(trimmed).map { parseInline(it) }
                i += 2
                val rows = mutableListOf<List<List<InlineSpan>>>()
                while (i < lines.size && lines[i].trim().contains("|") && lines[i].isNotBlank()) {
                    rows.add(splitTableRow(lines[i].trim()).map { parseInline(it) })
                    i++
                }
                blocks.add(MarkdownBlock.Table(headers, rows))
                continue
            }

            // Blockquote
            if (trimmed.startsWith(">")) {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                    i++
                }
                blocks.add(MarkdownBlock.BlockQuote(parseInline(quoteLines.joinToString("\n"))))
                continue
            }

            // Bullet list
            if (bulletRegex.matches(line)) {
                val items = mutableListOf<List<InlineSpan>>()
                while (i < lines.size) {
                    val m = bulletRegex.matchEntire(lines[i]) ?: break
                    items.add(parseInline(m.groupValues[1]))
                    i++
                }
                blocks.add(MarkdownBlock.BulletList(items))
                continue
            }

            // Numbered list
            if (numberedRegex.matches(line)) {
                val items = mutableListOf<Pair<Int, List<InlineSpan>>>()
                while (i < lines.size) {
                    val m = numberedRegex.matchEntire(lines[i]) ?: break
                    val number = m.groupValues[1].toIntOrNull() ?: (items.size + 1)
                    items.add(number to parseInline(m.groupValues[2]))
                    i++
                }
                blocks.add(MarkdownBlock.NumberedList(items))
                continue
            }

            // Paragraph
            val paraLines = mutableListOf<String>()
            while (i < lines.size) {
                val l = lines[i]
                val t = l.trim()
                if (t.isEmpty() ||
                    t.startsWith("```") ||
                    t.startsWith("~~~") ||
                    t.startsWith(">") ||
                    imageRegex.matches(t) ||
                    headingRegex.matches(t) ||
                    hrRegex.matches(t) ||
                    bulletRegex.matches(l) ||
                    numberedRegex.matches(l) ||
                    (t.contains("|") && i + 1 < lines.size && tableDividerRegex.matches(lines[i + 1]))
                ) {
                    break
                }
                paraLines.add(l)
                i++
            }
            if (paraLines.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(parseInline(paraLines.joinToString("\n"))))
            }
        }

        return blocks
    }

    private fun splitTableRow(row: String): List<String> {
        val stripped = row.trim().removePrefix("|").removeSuffix("|")
        return stripped.split("|").map { it.trim() }
    }

    private val inlineRegex = Regex(
        """(`[^`]+`)|(\*\*\*[^*]+\*\*\*)|(\*\*[^*]+\*\*)|(__[^_]+__)|(\*[^*\n]+\*)|(_[^_\n]+_)|(~~[^~]+~~)|(\[[^\]]+\]\([^)]+\))"""
    )

    fun parseInline(text: String): List<InlineSpan> {
        if (text.isEmpty()) return emptyList()
        val spans = mutableListOf<InlineSpan>()
        var cursor = 0

        for (match in inlineRegex.findAll(text)) {
            if (match.range.first > cursor) {
                spans.add(InlineSpan.Text(text.substring(cursor, match.range.first)))
            }
            val token = match.value
            when {
                token.startsWith("`") && token.endsWith("`") ->
                    spans.add(InlineSpan.Code(token.substring(1, token.length - 1)))
                token.startsWith("***") && token.endsWith("***") ->
                    spans.add(InlineSpan.BoldItalic(token.substring(3, token.length - 3)))
                (token.startsWith("**") && token.endsWith("**")) ||
                    (token.startsWith("__") && token.endsWith("__")) ->
                    spans.add(InlineSpan.Bold(token.substring(2, token.length - 2)))
                (token.startsWith("*") && token.endsWith("*")) ||
                    (token.startsWith("_") && token.endsWith("_")) ->
                    spans.add(InlineSpan.Italic(token.substring(1, token.length - 1)))
                token.startsWith("~~") && token.endsWith("~~") ->
                    spans.add(InlineSpan.Strikethrough(token.substring(2, token.length - 2)))
                token.startsWith("[") -> {
                    val closeBracket = token.indexOf("](")
                    if (closeBracket > 0) {
                        val label = token.substring(1, closeBracket)
                        val url = token.substring(closeBracket + 2, token.length - 1)
                        spans.add(InlineSpan.Link(label, url))
                    } else {
                        spans.add(InlineSpan.Text(token))
                    }
                }
                else -> spans.add(InlineSpan.Text(token))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            spans.add(InlineSpan.Text(text.substring(cursor)))
        }
        return spans
    }
}
