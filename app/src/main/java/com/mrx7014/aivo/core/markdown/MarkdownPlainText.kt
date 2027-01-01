package com.mrx7014.aivo.core.markdown

/**
 * Pure Kotlin helpers for stripping Markdown into clean plain-text previews
 * and detecting per-paragraph Unicode text direction for mixed Arabic/English layouts.
 */
object MarkdownPlainText {

    private val BLOCK_DOLLAR_MATH_REGEX = Regex("\\$\\$([\\s\\S]+?)\\$\\$")
    private val BLOCK_BRACKET_MATH_REGEX = Regex("\\\\\\[([\\s\\S]+?)\\\\\\]")
    private val INLINE_PAREN_MATH_REGEX = Regex("\\\\\\((.+?)\\\\\\)")
    private val FENCED_CODE_REGEX = Regex("```[^\\n]*\\n?([\\s\\S]*?)```")
    private val IMAGE_REGEX = Regex("!\\[([^\\]]*)]\\([^)]+\\)")
    private val LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val HEADING_REGEX = Regex("(?m)^\\s{0,3}#{1,6}\\s+")
    private val BLOCKQUOTE_REGEX = Regex("(?m)^\\s*>+\\s?")
    private val LIST_MARKER_REGEX = Regex("(?m)^\\s*(?:[-*+]\\s+|\\d+\\.\\s+)")
    private val HORIZONTAL_RULE_REGEX = Regex("(?m)^\\s*(?:---|\\*\\*\\*|___)\\s*$")
    private val TABLE_SEP_REGEX = Regex("(?m)^\\s*\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?\\s*$")
    private val INLINE_CODE_REGEX = Regex("`([^`]+)`")
    private val EMPHASIS_REGEX = Regex("(\\*\\*\\*|___|\\*\\*|__|~~|\\*|_|`)")
    private val WHITESPACE_REGEX = Regex("\\s+")

    /**
     * Converts Markdown text into a concise, single-line plain-text preview for chat lists.
     */
    fun toPlainPreview(markdown: String, maxLen: Int = 120): String {
        if (markdown.isBlank()) return ""
        var text = markdown
            .replace("\r\n", "\n")
            .replace(FENCED_CODE_REGEX) { match ->
                val inner = match.groupValues.getOrNull(1).orEmpty().trim()
                if (inner.isBlank()) " " else " ${inner.lineSequence().firstOrNull().orEmpty().trim()} "
            }
            .replace(BLOCK_DOLLAR_MATH_REGEX) { match ->
                " ${LatexMathParser.toPlainText(match.groupValues[1])} "
            }
            .replace(BLOCK_BRACKET_MATH_REGEX) { match ->
                " ${LatexMathParser.toPlainText(match.groupValues[1])} "
            }
            .replace(INLINE_PAREN_MATH_REGEX) { match ->
                LatexMathParser.toPlainText(match.groupValues[1])
            }
            .replace(IMAGE_REGEX) { match ->
                val alt = match.groupValues.getOrNull(1).orEmpty().trim()
                if (alt.isNotBlank()) alt else ""
            }
            .replace(LINK_REGEX, "$1")
            .replace(TABLE_SEP_REGEX, " ")
            .replace(HORIZONTAL_RULE_REGEX, " ")
            .replace(HEADING_REGEX, "")
            .replace(BLOCKQUOTE_REGEX, "")
            .replace(LIST_MARKER_REGEX, "")
            .replace(INLINE_CODE_REGEX, "$1")
            .replace("|", " ")
            .replace(EMPHASIS_REGEX, "")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        if (text.length > maxLen) {
            text = text.take(maxLen).trimEnd()
        }
        return text
    }

    /**
     * Returns `true` if the first strong Unicode directional character in [text] is RTL
     * (e.g. Arabic/Hebrew), `false` if LTR (e.g. Latin), or `null` if neutral/digits only.
     */
    fun isFirstStrongRtl(text: String): Boolean? {
        for (ch in text) {
            when (Character.getDirectionality(ch)) {
                Character.DIRECTIONALITY_RIGHT_TO_LEFT,
                Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return true
                Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return false
            }
        }
        return null
    }

    /**
     * Extracts raw text from inline Markdown spans for bidi direction analysis.
     */
    fun spansToPlainText(spans: List<InlineSpan>): String = buildString {
        for (s in spans) {
            when (s) {
                is InlineSpan.Text -> append(s.text)
                is InlineSpan.Bold -> append(s.text)
                is InlineSpan.Italic -> append(s.text)
                is InlineSpan.BoldItalic -> append(s.text)
                is InlineSpan.Strikethrough -> append(s.text)
                is InlineSpan.Code -> append(s.code)
                is InlineSpan.Math -> append(LatexMathParser.toPlainText(s.latex))
                is InlineSpan.Link -> append(s.label)
            }
        }
    }
}
