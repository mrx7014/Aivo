package com.mrx7014.aivo.core.markdown

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val spans: List<InlineSpan>) : MarkdownBlock
    data class Paragraph(val spans: List<InlineSpan>) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class MathBlock(val latex: String, val rawFallback: String = latex) : MarkdownBlock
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
    data class Math(val latex: String, val rawFallback: String = latex) : InlineSpan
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

            // Fenced code block (``` or ~~~) — always takes precedence over math delimiters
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

            // Display math block: $$ ... $$
            if (trimmed.startsWith("$$")) {
                if (trimmed.length > 4 && trimmed.endsWith("$$")) {
                    val inner = trimmed.substring(2, trimmed.length - 2).trim()
                    if (inner.isNotEmpty()) {
                        blocks.add(MarkdownBlock.MathBlock(latex = inner, rawFallback = trimmed))
                        i++
                        continue
                    }
                } else {
                    val mathLines = mutableListOf<String>()
                    val rawLines = mutableListOf(line)
                    val afterOpen = trimmed.removePrefix("$$").trim()
                    if (afterOpen.isNotEmpty()) mathLines.add(afterOpen)
                    var j = i + 1
                    var closed = false
                    while (j < lines.size) {
                        val candidate = lines[j]
                        val candidateTrimmed = candidate.trim()
                        rawLines.add(candidate)
                        if (candidateTrimmed.endsWith("$$")) {
                            val beforeClose = candidateTrimmed.removeSuffix("$$").trim()
                            if (beforeClose.isNotEmpty()) mathLines.add(beforeClose)
                            j++
                            closed = true
                            break
                        }
                        mathLines.add(candidate)
                        j++
                    }
                    val inner = mathLines.joinToString("\n").trim()
                    if (closed || inner.isNotEmpty()) {
                        if (inner.isNotEmpty()) {
                            blocks.add(
                                MarkdownBlock.MathBlock(
                                    latex = inner,
                                    rawFallback = rawLines.joinToString("\n")
                                )
                            )
                        }
                        i = j
                        continue
                    }
                }
            }

            // Display math block: \[ ... \]
            if (trimmed.startsWith("\\[")) {
                if (trimmed.length > 4 && trimmed.endsWith("\\]")) {
                    val inner = trimmed.substring(2, trimmed.length - 2).trim()
                    if (inner.isNotEmpty()) {
                        blocks.add(MarkdownBlock.MathBlock(latex = inner, rawFallback = trimmed))
                        i++
                        continue
                    }
                } else {
                    val mathLines = mutableListOf<String>()
                    val rawLines = mutableListOf(line)
                    val afterOpen = trimmed.removePrefix("\\[").trim()
                    if (afterOpen.isNotEmpty()) mathLines.add(afterOpen)
                    var j = i + 1
                    var closed = false
                    while (j < lines.size) {
                        val candidate = lines[j]
                        val candidateTrimmed = candidate.trim()
                        rawLines.add(candidate)
                        if (candidateTrimmed.endsWith("\\]")) {
                            val beforeClose = candidateTrimmed.removeSuffix("\\]").trim()
                            if (beforeClose.isNotEmpty()) mathLines.add(beforeClose)
                            j++
                            closed = true
                            break
                        }
                        mathLines.add(candidate)
                        j++
                    }
                    val inner = mathLines.joinToString("\n").trim()
                    if (closed || inner.isNotEmpty()) {
                        if (inner.isNotEmpty()) {
                            blocks.add(
                                MarkdownBlock.MathBlock(
                                    latex = inner,
                                    rawFallback = rawLines.joinToString("\n")
                                )
                            )
                        }
                        i = j
                        continue
                    }
                }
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
                    t.startsWith("$$") ||
                    t.startsWith("\\[") ||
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

    private val emphasisAndLinkRegex = Regex(
        """(\*\*\*[^*]+\*\*\*)|(\*\*[^*]+\*\*)|(__[^_]+__)|(\*[^*\n]+\*)|(_[^_\n]+_)|(~~[^~]+~~)|(\[[^\]]+\]\([^)]+\))"""
    )

    private val shellPathLikeRegex = Regex("""^[A-Z_][A-Z0-9_]*[/\\:.-]*$""")

    /**
     * Parses inline Markdown spans in two safe passes:
     * 1. Extracts inline code (`` `...` ``), escaped `\$`, and math spans (`\(...\)`, `$$...$$`,
     *    and currency-safe `$...$`) left-to-right so underscores/asterisks inside code or LaTeX
     *    never trigger Markdown emphasis, and shell variables inside backticks never become math.
     * 2. Runs standard Markdown bold/italic/strikethrough/link parsing on plain-text segments only.
     */
    fun parseInline(text: String): List<InlineSpan> {
        if (text.isEmpty()) return emptyList()
        val out = mutableListOf<InlineSpan>()
        val plainBuffer = StringBuilder()

        fun flushPlain() {
            if (plainBuffer.isEmpty()) return
            appendFormattedPlain(plainBuffer.toString(), out)
            plainBuffer.setLength(0)
        }

        val n = text.length
        var i = 0
        while (i < n) {
            val ch = text[i]

            // 1. Inline code span (`...`) takes highest precedence
            if (ch == '`') {
                val close = text.indexOf('`', i + 1)
                if (close > i + 1) {
                    flushPlain()
                    out.add(InlineSpan.Code(text.substring(i + 1, close)))
                    i = close + 1
                    continue
                }
            }

            // 2. Escaped dollar sign: \$ -> literal $
            if (ch == '\\' && i + 1 < n && text[i + 1] == '$') {
                plainBuffer.append('$')
                i += 2
                continue
            }

            // 3. Inline LaTeX \( ... \)
            if (ch == '\\' && i + 1 < n && text[i + 1] == '(') {
                val close = findClosingParenMath(text, i + 2)
                if (close > i + 2) {
                    val inner = text.substring(i + 2, close).trim()
                    if (inner.isNotEmpty()) {
                        flushPlain()
                        out.add(
                            InlineSpan.Math(
                                latex = inner,
                                rawFallback = text.substring(i, close + 2)
                            )
                        )
                        i = close + 2
                        continue
                    }
                }
            }

            // 4. Inline $$ ... $$ inside a paragraph, list item, or table cell
            if (ch == '$' && i + 1 < n && text[i + 1] == '$') {
                val close = findClosingDoubleDollar(text, i + 2)
                if (close > i + 2) {
                    val inner = text.substring(i + 2, close).trim()
                    if (inner.isNotEmpty()) {
                        flushPlain()
                        out.add(
                            InlineSpan.Math(
                                latex = inner,
                                rawFallback = text.substring(i, close + 2)
                            )
                        )
                        i = close + 2
                        continue
                    }
                }
            }

            // 5. Inline $ ... $ with strict currency and shell-variable safeguards
            if (ch == '$') {
                val mathEnd = findInlineSingleDollarMathEnd(text, i)
                if (mathEnd > i + 1) {
                    val inner = text.substring(i + 1, mathEnd)
                    flushPlain()
                    out.add(
                        InlineSpan.Math(
                            latex = inner,
                            rawFallback = text.substring(i, mathEnd + 1)
                        )
                    )
                    i = mathEnd + 1
                    continue
                }
            }

            plainBuffer.append(ch)
            i++
        }

        flushPlain()
        return out
    }

    private fun findClosingParenMath(text: String, start: Int): Int {
        var i = start
        while (i + 1 < text.length) {
            if (text[i] == '\\' && text[i + 1] == ')') return i
            if (text[i] == '\\' && i + 2 < text.length && text[i + 1] == '\\') {
                i += 2
                continue
            }
            i++
        }
        return -1
    }

    private fun findClosingDoubleDollar(text: String, start: Int): Int {
        var i = start
        while (i + 1 < text.length) {
            if (text[i] == '\\') {
                i += 2
                continue
            }
            if (text[i] == '$' && text[i + 1] == '$') return i
            i++
        }
        return -1
    }

    /**
     * Finds the closing `$` of an inline `$...$` math span, or returns -1 if the `$` looks like
     * currency (e.g. `$5`, `$5-$10`, `$5 and $10`), shell variable paths (`$HOME/$USER`),
     * or has whitespace adjacent to the delimiters.
     */
    private fun findInlineSingleDollarMathEnd(text: String, openIdx: Int): Int {
        val n = text.length
        if (openIdx + 1 >= n) return -1
        val firstAfterOpen = text[openIdx + 1]
        // Opening '$' must not be followed by whitespace, another '$', or newline
        if (firstAfterOpen.isWhitespace() || firstAfterOpen == '$') return -1

        var i = openIdx + 1
        while (i < n) {
            val c = text[i]
            if (c == '\n') return -1
            if (c == '\\') {
                i += 2
                continue
            }
            if (c == '`') return -1
            if (c == '$') {
                // Closing '$' cannot be part of '$$'
                if (i + 1 < n && text[i + 1] == '$') return -1
                // Closing '$' cannot be immediately preceded by whitespace (blocks "$5 and $10")
                if (text[i - 1].isWhitespace()) return -1
                val afterClose = if (i + 1 < n) text[i + 1] else null
                // Closing '$' cannot be followed immediately by a digit (blocks "$5-$10", "$5/$10", "$5+$10")
                if (afterClose != null && afterClose.isDigit()) return -1

                val inner = text.substring(openIdx + 1, i)
                if (inner.isBlank()) return -1

                // Block shell variable paths like $HOME/$USER when closing '$' starts another ASCII identifier
                if (afterClose != null && afterClose.code < 128 && (afterClose.isLetter() || afterClose == '_')) {
                    if (shellPathLikeRegex.matches(inner)) return -1
                }

                // Block accidental currency prose spans (e.g. digit followed by English words with no LaTeX/math ops)
                if (looksLikeCurrencySpan(inner)) return -1

                return i
            }
            i++
        }
        return -1
    }

    private fun looksLikeCurrencySpan(inner: String): Boolean {
        val trimmed = inner.trim()
        if (trimmed.isEmpty()) return true
        // Starts with a digit and contains multi-word prose without LaTeX commands or math operators
        val hasMathSyntax = trimmed.any { it == '\\' || it == '^' || it == '_' || it == '=' || it == '+' || it == '<' || it == '>' || it == '{' || it == '}' }
        if (!hasMathSyntax && trimmed[0].isDigit() && trimmed.contains(' ')) {
            val wordCount = trimmed.split(Regex("\\s+")).count { token -> token.any { it.isLetter() } }
            if (wordCount >= 1) return true
        }
        return false
    }

    private fun appendFormattedPlain(text: String, out: MutableList<InlineSpan>) {
        if (text.isEmpty()) return
        var cursor = 0
        for (match in emphasisAndLinkRegex.findAll(text)) {
            if (match.range.first > cursor) {
                out.add(InlineSpan.Text(text.substring(cursor, match.range.first)))
            }
            val token = match.value
            when {
                token.startsWith("***") && token.endsWith("***") ->
                    out.add(InlineSpan.BoldItalic(token.substring(3, token.length - 3)))
                (token.startsWith("**") && token.endsWith("**")) ||
                    (token.startsWith("__") && token.endsWith("__")) ->
                    out.add(InlineSpan.Bold(token.substring(2, token.length - 2)))
                (token.startsWith("*") && token.endsWith("*")) ||
                    (token.startsWith("_") && token.endsWith("_")) ->
                    out.add(InlineSpan.Italic(token.substring(1, token.length - 1)))
                token.startsWith("~~") && token.endsWith("~~") ->
                    out.add(InlineSpan.Strikethrough(token.substring(2, token.length - 2)))
                token.startsWith("[") -> {
                    val closeBracket = token.indexOf("](")
                    if (closeBracket > 0) {
                        val label = token.substring(1, closeBracket)
                        val url = token.substring(closeBracket + 2, token.length - 1)
                        out.add(InlineSpan.Link(label, url))
                    } else {
                        out.add(InlineSpan.Text(token))
                    }
                }
                else -> out.add(InlineSpan.Text(token))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            out.add(InlineSpan.Text(text.substring(cursor)))
        }
    }
}
