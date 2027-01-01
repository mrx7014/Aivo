package com.mrx7014.aivo.core.markdown

import kotlin.math.min

sealed interface MathParseResult {
    data class Success(val root: MathNode.Row) : MathParseResult
    data class Failure(val reason: String) : MathParseResult
}

enum class MathAccentKind {
    OVERLINE,
    UNDERLINE,
    HAT,
    VEC,
    TILDE,
    DOT,
    DDOT
}

enum class MathMatrixKind {
    PLAIN,
    PARENS,
    BRACKETS,
    BRACES,
    BARS,
    DOUBLE_BARS,
    CASES,
    ALIGNED
}

sealed interface MathNode {
    data class Row(val items: List<MathNode>) : MathNode
    data class Symbol(
        val text: String,
        val isItalic: Boolean = false,
        val isBold: Boolean = false,
        val isOperator: Boolean = false
    ) : MathNode
    data class NumberLiteral(val value: String) : MathNode
    data class TextRun(
        val text: String,
        val isBold: Boolean = false,
        val isItalic: Boolean = false,
        val isMonospace: Boolean = false
    ) : MathNode
    data class Fraction(val numerator: MathNode, val denominator: MathNode) : MathNode
    data class Binomial(val top: MathNode, val bottom: MathNode) : MathNode
    data class Sqrt(val radicand: MathNode, val index: MathNode? = null) : MathNode
    data class Script(val base: MathNode, val sup: MathNode? = null, val sub: MathNode? = null) : MathNode
    data class BigOperator(
        val symbol: String,
        val lower: MathNode? = null,
        val upper: MathNode? = null,
        val isWordOperator: Boolean = false
    ) : MathNode
    data class Delimited(val left: String, val content: MathNode, val right: String) : MathNode
    data class Accent(val kind: MathAccentKind, val content: MathNode) : MathNode
    data class Matrix(val kind: MathMatrixKind, val rows: List<List<MathNode>>) : MathNode
    data class Space(val widthEm: Float) : MathNode
}

enum class InlineMathRole {
    NORMAL,
    ITALIC,
    BOLD,
    OPERATOR,
    SUPERSCRIPT,
    SUBSCRIPT
}

data class InlineMathRun(
    val text: String,
    val role: InlineMathRole = InlineMathRole.NORMAL
)

/**
 * Pure Kotlin offline LaTeX math recursive-descent parser and inline formatter.
 *
 * Returns [MathParseResult.Failure] on malformed expressions (unbalanced braces,
 * missing required arguments, unmatched `\begin`/`\end` or `\left`/`\right`, dangling
 * scripts) so callers can cleanly fall back to showing the raw text.
 */
object LatexMathParser {

    private const val MAX_INPUT_LEN = 4_000
    private const val MAX_DEPTH = 32

    fun parse(rawLatex: String): MathParseResult {
        val trimmed = rawLatex.trim()
        if (trimmed.isEmpty()) return MathParseResult.Failure("Empty expression")
        if (trimmed.length > MAX_INPUT_LEN) return MathParseResult.Failure("Expression too long")
        return try {
            val parser = Parser(trimmed)
            val root = parser.parseRoot()
            MathParseResult.Success(root)
        } catch (e: ParseException) {
            MathParseResult.Failure(e.message ?: "Parse error")
        }
    }

    /**
     * Converts valid inline LaTeX into styled runs (with italic variables, Unicode Greek/operators,
     * and baseline-shifted superscripts/subscripts). Returns `null` if parsing fails so the caller
     * can display the raw text verbatim.
     */
    fun formatInline(rawLatex: String): List<InlineMathRun>? {
        val parsed = parse(rawLatex) as? MathParseResult.Success ?: return null
        val runs = mutableListOf<InlineMathRun>()
        emitInline(parsed.root, runs, inheritedRole = null)
        return runs.takeIf { it.isNotEmpty() }
    }

    /**
     * Converts LaTeX into concise plain text for chat list previews and TTS accessibility.
     */
    fun toPlainText(rawLatex: String): String {
        val runs = formatInline(rawLatex) ?: return rawLatex.trim()
        return runs.joinToString("") { it.text }.replace(Regex("\\s+"), " ").trim()
    }

    private fun emitInline(
        node: MathNode,
        out: MutableList<InlineMathRun>,
        inheritedRole: InlineMathRole?
    ) {
        fun add(text: String, role: InlineMathRole) {
            if (text.isEmpty()) return
            val effective = inheritedRole ?: role
            val last = out.lastOrNull()
            if (last != null && last.role == effective) {
                out[out.lastIndex] = last.copy(text = last.text + text)
            } else {
                out.add(InlineMathRun(text, effective))
            }
        }

        when (node) {
            is MathNode.Row -> node.items.forEach { emitInline(it, out, inheritedRole) }
            is MathNode.Symbol -> {
                val role = when {
                    node.isBold -> InlineMathRole.BOLD
                    node.isOperator -> InlineMathRole.OPERATOR
                    node.isItalic -> InlineMathRole.ITALIC
                    else -> InlineMathRole.NORMAL
                }
                val spaced = if (node.isOperator && node.text in SPACED_OPERATORS) " ${node.text} " else node.text
                add(spaced, role)
            }
            is MathNode.NumberLiteral -> add(node.value, InlineMathRole.NORMAL)
            is MathNode.TextRun -> {
                val role = when {
                    node.isBold -> InlineMathRole.BOLD
                    node.isItalic -> InlineMathRole.ITALIC
                    else -> InlineMathRole.NORMAL
                }
                add(node.text, role)
            }
            is MathNode.Space -> add(" ", InlineMathRole.NORMAL)
            is MathNode.Fraction -> {
                val wrapNum = needsInlineParens(node.numerator)
                val wrapDen = needsInlineParens(node.denominator)
                if (wrapNum) add("(", InlineMathRole.NORMAL)
                emitInline(node.numerator, out, inheritedRole)
                if (wrapNum) add(")", InlineMathRole.NORMAL)
                add("/", InlineMathRole.OPERATOR)
                if (wrapDen) add("(", InlineMathRole.NORMAL)
                emitInline(node.denominator, out, inheritedRole)
                if (wrapDen) add(")", InlineMathRole.NORMAL)
            }
            is MathNode.Binomial -> {
                add("C(", InlineMathRole.NORMAL)
                emitInline(node.top, out, inheritedRole)
                add(", ", InlineMathRole.NORMAL)
                emitInline(node.bottom, out, inheritedRole)
                add(")", InlineMathRole.NORMAL)
            }
            is MathNode.Sqrt -> {
                node.index?.let { idx -> emitInline(idx, out, InlineMathRole.SUPERSCRIPT) }
                add("√(", InlineMathRole.OPERATOR)
                emitInline(node.radicand, out, inheritedRole)
                add(")", InlineMathRole.NORMAL)
            }
            is MathNode.Script -> {
                emitInline(node.base, out, inheritedRole)
                node.sub?.let { emitInline(it, out, inheritedRole ?: InlineMathRole.SUBSCRIPT) }
                node.sup?.let { emitInline(it, out, inheritedRole ?: InlineMathRole.SUPERSCRIPT) }
            }
            is MathNode.BigOperator -> {
                add(node.symbol, InlineMathRole.OPERATOR)
                node.lower?.let { emitInline(it, out, inheritedRole ?: InlineMathRole.SUBSCRIPT) }
                node.upper?.let { emitInline(it, out, inheritedRole ?: InlineMathRole.SUPERSCRIPT) }
                add(" ", InlineMathRole.NORMAL)
            }
            is MathNode.Delimited -> {
                if (node.left.isNotEmpty()) add(node.left, InlineMathRole.NORMAL)
                emitInline(node.content, out, inheritedRole)
                if (node.right.isNotEmpty()) add(node.right, InlineMathRole.NORMAL)
            }
            is MathNode.Accent -> {
                emitInline(node.content, out, inheritedRole)
                val combining = when (node.kind) {
                    MathAccentKind.HAT -> "\u0302"
                    MathAccentKind.VEC -> "\u20D7"
                    MathAccentKind.OVERLINE -> "\u0304"
                    MathAccentKind.TILDE -> "\u0303"
                    MathAccentKind.DOT -> "\u0307"
                    MathAccentKind.DDOT -> "\u0308"
                    MathAccentKind.UNDERLINE -> "\u0332"
                }
                add(combining, InlineMathRole.NORMAL)
            }
            is MathNode.Matrix -> {
                val (open, close) = matrixDelims(node.kind)
                add(open, InlineMathRole.NORMAL)
                node.rows.forEachIndexed { rIdx, row ->
                    if (rIdx > 0) add("; ", InlineMathRole.NORMAL)
                    row.forEachIndexed { cIdx, cell ->
                        if (cIdx > 0) add(", ", InlineMathRole.NORMAL)
                        emitInline(cell, out, inheritedRole)
                    }
                }
                add(close, InlineMathRole.NORMAL)
            }
        }
    }

    private fun needsInlineParens(node: MathNode): Boolean = when (node) {
        is MathNode.Row -> node.items.size > 1
        is MathNode.Fraction, is MathNode.BigOperator -> true
        else -> false
    }

    private fun matrixDelims(kind: MathMatrixKind): Pair<String, String> = when (kind) {
        MathMatrixKind.PARENS -> "(" to ")"
        MathMatrixKind.BRACKETS -> "[" to "]"
        MathMatrixKind.BRACES -> "{" to "}"
        MathMatrixKind.BARS -> "|" to "|"
        MathMatrixKind.DOUBLE_BARS -> "‖" to "‖"
        MathMatrixKind.CASES -> "{" to ""
        MathMatrixKind.PLAIN, MathMatrixKind.ALIGNED -> "" to ""
    }

    private class ParseException(message: String) : RuntimeException(message)

    private class Parser(private val src: String) {
        private var pos = 0
        private var depth = 0

        fun parseRoot(): MathNode.Row {
            val row = parseSequence(stopAtBrace = false, stopAtRight = false, stopAtEnvEnd = null, stopAtCellSep = false)
            skipSpaces()
            if (pos < src.length) {
                throw ParseException("Unexpected token '${src[pos]}' at $pos")
            }
            if (row.items.isEmpty()) throw ParseException("Empty formula")
            return row
        }

        private fun enterDepth() {
            depth++
            if (depth > MAX_DEPTH) throw ParseException("Nesting too deep")
        }

        private fun exitDepth() {
            depth--
        }

        private fun skipSpaces() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun startsWithCommand(cmd: String): Boolean {
            if (!src.startsWith(cmd, pos)) return false
            val after = pos + cmd.length
            return after >= src.length || !src[after].isLetter()
        }

        private fun parseSequence(
            stopAtBrace: Boolean,
            stopAtRight: Boolean,
            stopAtEnvEnd: String?,
            stopAtCellSep: Boolean
        ): MathNode.Row {
            enterDepth()
            try {
                val items = mutableListOf<MathNode>()
                while (true) {
                    skipSpaces()
                    val ch = peek() ?: break
                    if (ch == '}') {
                        if (stopAtBrace) break
                        throw ParseException("Unexpected closing brace '}'")
                    }
                    if (stopAtCellSep && (ch == '&' || src.startsWith("\\\\", pos))) {
                        break
                    }
                    if (stopAtRight && startsWithCommand("\\right")) {
                        break
                    }
                    if (stopAtEnvEnd != null && startsWithCommand("\\end")) {
                        break
                    }
                    val atom = parseAtomWithScripts()
                    items.add(atom)
                }
                return MathNode.Row(items)
            } finally {
                exitDepth()
            }
        }

        private fun parseAtomWithScripts(): MathNode {
            skipSpaces()
            val ch = peek() ?: throw ParseException("Unexpected end of input")
            if (ch == '^' || ch == '_') {
                throw ParseException("Script '$ch' missing base")
            }
            val base = parsePrimary()
            var sup: MathNode? = null
            var sub: MathNode? = null

            // Collect optional prime marks (f', f'') and ^ / _ scripts in any order
            while (true) {
                skipSpaces()
                val next = peek() ?: break
                when (next) {
                    '\'' -> {
                        var primes = 0
                        while (peek() == '\'') {
                            pos++
                            primes++
                        }
                        val primeText = "′".repeat(min(primes, 4))
                        val primeNode = MathNode.Symbol(primeText, isItalic = false)
                        sup = if (sup == null) primeNode else MathNode.Row(listOf(sup, primeNode))
                    }
                    '^' -> {
                        pos++
                        if (sup != null) throw ParseException("Double superscript")
                        sup = parseScriptArgument()
                    }
                    '_' -> {
                        pos++
                        if (sub != null) throw ParseException("Double subscript")
                        sub = parseScriptArgument()
                    }
                    else -> break
                }
            }

            return if (sup == null && sub == null) {
                base
            } else if (base is MathNode.BigOperator && base.lower == null && base.upper == null) {
                base.copy(lower = sub, upper = sup)
            } else {
                MathNode.Script(base = base, sup = sup, sub = sub)
            }
        }

        private fun parseScriptArgument(): MathNode {
            skipSpaces()
            val ch = peek() ?: throw ParseException("Missing script argument")
            if (ch == '}' || ch == '^' || ch == '_' || ch == '&') {
                throw ParseException("Invalid script argument '$ch'")
            }
            return parsePrimary()
        }

        private fun parsePrimary(): MathNode {
            skipSpaces()
            val ch = peek() ?: throw ParseException("Unexpected end of input")
            return when {
                ch == '{' -> parseBracedGroup()
                ch == '\\' -> parseCommand()
                ch.isDigit() -> parseNumber()
                ch.isLetter() -> {
                    pos++
                    MathNode.Symbol(ch.toString(), isItalic = true)
                }
                ch in BINARY_OPERATOR_CHARS -> {
                    pos++
                    val mapped = if (ch == '-') "−" else ch.toString()
                    MathNode.Symbol(mapped, isOperator = true)
                }
                else -> {
                    pos++
                    MathNode.Symbol(ch.toString(), isItalic = false)
                }
            }
        }

        private fun parseBracedGroup(): MathNode {
            skipSpaces()
            if (peek() != '{') throw ParseException("Expected '{'")
            pos++ // consume '{'
            val content = parseSequence(
                stopAtBrace = true,
                stopAtRight = false,
                stopAtEnvEnd = null,
                stopAtCellSep = false
            )
            if (peek() != '}') throw ParseException("Unclosed '{'")
            pos++ // consume '}'
            return if (content.items.size == 1) content.items[0] else content
        }

        private fun parseRequiredArg(): MathNode {
            skipSpaces()
            val ch = peek() ?: throw ParseException("Missing required argument")
            if (ch == '}' || ch == '&') throw ParseException("Missing required argument")
            return if (ch == '{') parseBracedGroup() else parsePrimary()
        }

        private fun parseOptionalBracketArg(): MathNode? {
            skipSpaces()
            if (peek() != '[') return null
            pos++ // consume '['
            val start = pos
            var bracketDepth = 1
            while (pos < src.length && bracketDepth > 0) {
                when (src[pos]) {
                    '[' -> bracketDepth++
                    ']' -> bracketDepth--
                }
                if (bracketDepth > 0) pos++
            }
            if (bracketDepth != 0) throw ParseException("Unclosed '['")
            val inner = src.substring(start, pos).trim()
            pos++ // consume ']'
            if (inner.isEmpty()) return null
            return when (val sub = parse(inner)) {
                is MathParseResult.Success -> if (sub.root.items.size == 1) sub.root.items[0] else sub.root
                is MathParseResult.Failure -> throw ParseException(sub.reason)
            }
        }

        private fun parseRawBracedText(): String {
            skipSpaces()
            if (peek() != '{') throw ParseException("Expected '{' for text argument")
            pos++
            val sb = StringBuilder()
            var braceDepth = 1
            while (pos < src.length && braceDepth > 0) {
                val c = src[pos++]
                when {
                    c == '\\' && pos < src.length -> {
                        val esc = src[pos++]
                        if (esc in setOf('{', '}', '%', '$', '&', '_', '#', '\\')) {
                            sb.append(esc)
                        } else {
                            sb.append('\\').append(esc)
                        }
                    }
                    c == '{' -> {
                        braceDepth++
                        sb.append(c)
                    }
                    c == '}' -> {
                        braceDepth--
                        if (braceDepth > 0) sb.append(c)
                    }
                    else -> sb.append(c)
                }
            }
            if (braceDepth != 0) throw ParseException("Unclosed text brace")
            return sb.toString()
        }

        private fun parseNumber(): MathNode.NumberLiteral {
            val start = pos
            while (pos < src.length && src[pos].isDigit()) pos++
            if (pos + 1 < src.length && src[pos] == '.' && src[pos + 1].isDigit()) {
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            return MathNode.NumberLiteral(src.substring(start, pos))
        }

        private fun parseCommand(): MathNode {
            pos++ // consume '\'
            if (pos >= src.length) throw ParseException("Trailing backslash")
            val first = src[pos]

            // Single-character non-letter commands (\{, \}, \,, \;, \ , \\, \!, \%, \$, ...)
            if (!first.isLetter()) {
                pos++
                return when (first) {
                    ',' -> MathNode.Space(0.18f)
                    ':' -> MathNode.Space(0.24f)
                    ';' -> MathNode.Space(0.32f)
                    ' ' -> MathNode.Space(0.35f)
                    '!' -> MathNode.Space(0f)
                    '{' -> MathNode.Symbol("{")
                    '}' -> MathNode.Symbol("}")
                    '|' -> MathNode.Symbol("‖")
                    '\\' -> MathNode.Space(0.5f)
                    '%', '$', '&', '_', '#' -> MathNode.Symbol(first.toString())
                    else -> MathNode.Symbol(first.toString())
                }
            }

            val start = pos
            while (pos < src.length && src[pos].isLetter()) pos++
            val name = src.substring(start, pos)

            return when (name) {
                "frac", "dfrac", "tfrac", "cfrac" -> {
                    val num = parseRequiredArg()
                    val den = parseRequiredArg()
                    MathNode.Fraction(num, den)
                }
                "binom", "dbinom", "tbinom" -> {
                    val top = parseRequiredArg()
                    val bottom = parseRequiredArg()
                    MathNode.Binomial(top, bottom)
                }
                "sqrt" -> {
                    val index = parseOptionalBracketArg()
                    val rad = parseRequiredArg()
                    MathNode.Sqrt(radicand = rad, index = index)
                }
                "left" -> parseDelimited()
                "right" -> throw ParseException("Unmatched \\right")
                "begin" -> parseEnvironment()
                "end" -> throw ParseException("Unmatched \\end")
                "text", "textrm", "mbox" -> MathNode.TextRun(parseRawBracedText())
                "mathrm", "operatorname" -> MathNode.TextRun(parseRawBracedText())
                "textbf", "mathbf", "boldsymbol", "bm" -> {
                    val raw = parseRawBracedText()
                    MathNode.TextRun(raw, isBold = true)
                }
                "textit", "mathit" -> MathNode.TextRun(parseRawBracedText(), isItalic = true)
                "texttt", "mathtt" -> MathNode.TextRun(parseRawBracedText(), isMonospace = true)
                "mathbb" -> {
                    val raw = parseRawBracedText()
                    val mapped = raw.map { BLACKBOARD_MAP[it] ?: it.toString() }.joinToString("")
                    MathNode.Symbol(mapped, isItalic = false, isBold = false)
                }
                "mathcal" -> {
                    val raw = parseRawBracedText()
                    MathNode.TextRun(raw, isItalic = true)
                }
                "overline", "bar" -> MathNode.Accent(MathAccentKind.OVERLINE, parseRequiredArg())
                "underline" -> MathNode.Accent(MathAccentKind.UNDERLINE, parseRequiredArg())
                "hat", "widehat" -> MathNode.Accent(MathAccentKind.HAT, parseRequiredArg())
                "vec", "overrightarrow" -> MathNode.Accent(MathAccentKind.VEC, parseRequiredArg())
                "tilde", "widetilde" -> MathNode.Accent(MathAccentKind.TILDE, parseRequiredArg())
                "dot" -> MathNode.Accent(MathAccentKind.DOT, parseRequiredArg())
                "ddot" -> MathNode.Accent(MathAccentKind.DDOT, parseRequiredArg())
                "quad" -> MathNode.Space(0.9f)
                "qquad" -> MathNode.Space(1.6f)
                "displaystyle", "textstyle", "scriptstyle", "limits", "nolimits", "big", "Big", "bigg", "Bigg", "bigl", "bigr", "Bigl", "Bigr" -> {
                    MathNode.Space(0f)
                }
                "pmod" -> {
                    val arg = parseRequiredArg()
                    MathNode.Row(
                        listOf(
                            MathNode.Space(0.4f),
                            MathNode.Symbol("(mod "),
                            arg,
                            MathNode.Symbol(")")
                        )
                    )
                }
                "color", "textcolor" -> {
                    // Consume color name then render content
                    parseRawBracedText()
                    if (name == "textcolor") parseRequiredArg() else MathNode.Space(0f)
                }
                in BIG_OPERATORS -> {
                    val sym = BIG_OPERATORS.getValue(name)
                    MathNode.BigOperator(
                        symbol = sym,
                        isWordOperator = sym.all { it.isLetter() || it == ' ' }
                    )
                }
                in WORD_FUNCTIONS -> MathNode.TextRun(name)
                in GREEK_AND_SYMBOLS -> {
                    val sym = GREEK_AND_SYMBOLS.getValue(name)
                    MathNode.Symbol(
                        text = sym,
                        isItalic = name in ITALIC_GREEK,
                        isOperator = name in OPERATOR_COMMANDS
                    )
                }
                else -> throw ParseException("Unsupported command \\$name")
            }
        }

        private fun parseDelimited(): MathNode.Delimited {
            val left = parseDelimiterToken()
            val inner = parseSequence(
                stopAtBrace = false,
                stopAtRight = true,
                stopAtEnvEnd = null,
                stopAtCellSep = false
            )
            if (!startsWithCommand("\\right")) {
                throw ParseException("Unmatched \\left without \\right")
            }
            pos += "\\right".length
            val right = parseDelimiterToken()
            return MathNode.Delimited(left = left, content = inner, right = right)
        }

        private fun parseDelimiterToken(): String {
            skipSpaces()
            val ch = peek() ?: throw ParseException("Missing delimiter")
            if (ch == '.') {
                pos++
                return ""
            }
            if (ch == '\\') {
                pos++
                if (pos >= src.length) throw ParseException("Incomplete delimiter command")
                val c = src[pos]
                if (!c.isLetter()) {
                    pos++
                    return when (c) {
                        '{' -> "{"
                        '}' -> "}"
                        '|' -> "‖"
                        else -> c.toString()
                    }
                }
                val start = pos
                while (pos < src.length && src[pos].isLetter()) pos++
                return when (val cmd = src.substring(start, pos)) {
                    "langle" -> "⟨"
                    "rangle" -> "⟩"
                    "lfloor" -> "⌊"
                    "rfloor" -> "⌋"
                    "lceil" -> "⌈"
                    "rceil" -> "⌉"
                    "lvert", "rvert", "vert" -> "|"
                    "lVert", "rVert", "Vert" -> "‖"
                    "lbrace" -> "{"
                    "rbrace" -> "}"
                    else -> throw ParseException("Unknown delimiter \\$cmd")
                }
            }
            pos++
            return ch.toString()
        }

        private fun parseEnvironment(): MathNode.Matrix {
            val envName = parseRawBracedText().trim()
            val kind = when (envName) {
                "matrix", "smallmatrix" -> MathMatrixKind.PLAIN
                "pmatrix" -> MathMatrixKind.PARENS
                "bmatrix" -> MathMatrixKind.BRACKETS
                "Bmatrix" -> MathMatrixKind.BRACES
                "vmatrix" -> MathMatrixKind.BARS
                "Vmatrix" -> MathMatrixKind.DOUBLE_BARS
                "cases", "dcases" -> MathMatrixKind.CASES
                "aligned", "align", "align*", "gathered", "gather", "gather*", "array" -> MathMatrixKind.ALIGNED
                else -> throw ParseException("Unsupported environment '$envName'")
            }
            if (envName == "array") {
                // Consume column alignment spec e.g. {cc}
                skipSpaces()
                if (peek() == '{') parseRawBracedText()
            }

            val rows = mutableListOf<List<MathNode>>()
            var currentRow = mutableListOf<MathNode>()

            while (true) {
                val cell = parseSequence(
                    stopAtBrace = false,
                    stopAtRight = false,
                    stopAtEnvEnd = envName,
                    stopAtCellSep = true
                )
                currentRow.add(cell)
                skipSpaces()
                when {
                    peek() == '&' -> {
                        pos++
                    }
                    src.startsWith("\\\\", pos) -> {
                        pos += 2
                        // Optional vertical spacing like \\[4pt]
                        skipSpaces()
                        if (peek() == '[') {
                            while (pos < src.length && src[pos] != ']') pos++
                            if (peek() == ']') pos++
                        }
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    startsWithCommand("\\end") -> {
                        pos += "\\end".length
                        val endName = parseRawBracedText().trim()
                        if (endName != envName) {
                            throw ParseException("Mismatched \\end{$endName} for \\begin{$envName}")
                        }
                        if (currentRow.any { it !is MathNode.Row || it.items.isNotEmpty() } || rows.isEmpty()) {
                            rows.add(currentRow)
                        }
                        break
                    }
                    else -> throw ParseException("Unclosed environment \\begin{$envName}")
                }
            }
            return MathNode.Matrix(kind = kind, rows = rows)
        }
    }

    private val BINARY_OPERATOR_CHARS = setOf('+', '-', '=', '<', '>', '*', '/')
    private val SPACED_OPERATORS = setOf(
        "+", "−", "=", "<", ">", "≤", "≥", "≠", "≈", "≡", "∼", "≃", "≅", "∝",
        "±", "∓", "×", "÷", "→", "←", "↔", "⇒", "⇐", "⇔", "↦", "∈", "∉",
        "⊂", "⊆", "⊃", "⊇", "∪", "∩", "∧", "∨"
    )

    private val BLACKBOARD_MAP = mapOf(
        'N' to "ℕ", 'Z' to "ℤ", 'Q' to "ℚ", 'R' to "ℝ", 'C' to "ℂ",
        'P' to "ℙ", 'E' to "𝔼", 'H' to "ℍ", 'F' to "𝔽"
    )

    private val BIG_OPERATORS = mapOf(
        "sum" to "∑",
        "prod" to "∏",
        "coprod" to "∐",
        "int" to "∫",
        "iint" to "∬",
        "iiint" to "∭",
        "oint" to "∮",
        "bigcup" to "⋃",
        "bigcap" to "⋂",
        "bigoplus" to "⨁",
        "bigotimes" to "⨂",
        "lim" to "lim",
        "limsup" to "lim sup",
        "liminf" to "lim inf",
        "sup" to "sup",
        "inf" to "inf",
        "max" to "max",
        "min" to "min"
    )

    private val WORD_FUNCTIONS = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc",
        "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh", "coth",
        "log", "ln", "lg", "exp", "det", "dim", "gcd", "lcm",
        "ker", "hom", "arg", "deg", "Pr", "mod", "bmod"
    )

    private val ITALIC_GREEK = setOf(
        "alpha", "beta", "gamma", "delta", "epsilon", "varepsilon", "zeta", "eta",
        "theta", "vartheta", "iota", "kappa", "lambda", "mu", "nu", "xi", "pi", "varpi",
        "rho", "varrho", "sigma", "varsigma", "tau", "upsilon", "phi", "varphi", "chi",
        "psi", "omega"
    )

    private val OPERATOR_COMMANDS = setOf(
        "pm", "mp", "times", "div", "cdot", "neq", "ne", "leq", "le", "geq", "ge",
        "approx", "equiv", "sim", "simeq", "cong", "propto", "in", "notin", "ni",
        "subset", "subseteq", "supset", "supseteq", "cup", "cap", "land", "lor",
        "wedge", "vee", "to", "rightarrow", "leftarrow", "leftrightarrow", "Rightarrow",
        "Leftarrow", "Leftrightarrow", "implies", "iff", "mapsto", "circ", "oplus", "otimes"
    )

    private val GREEK_AND_SYMBOLS = mapOf(
        // Lowercase Greek
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
        "epsilon" to "ϵ", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
        "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
        "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ",
        "pi" to "π", "varpi" to "ϖ", "rho" to "ρ", "varrho" to "ϱ",
        "sigma" to "σ", "varsigma" to "ς", "tau" to "τ", "upsilon" to "υ",
        "phi" to "ϕ", "varphi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω",
        // Uppercase Greek
        "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
        "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Upsilon" to "Υ",
        "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        // Operators & relations
        "pm" to "±", "mp" to "∓", "times" to "×", "div" to "÷",
        "cdot" to "·", "cdots" to "⋯", "ldots" to "…", "dots" to "…", "vdots" to "⋮", "ddots" to "⋱",
        "neq" to "≠", "ne" to "≠", "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥",
        "ll" to "≪", "gg" to "≫", "approx" to "≈", "equiv" to "≡",
        "sim" to "∼", "simeq" to "≃", "cong" to "≅", "propto" to "∝",
        "infty" to "∞", "partial" to "∂", "nabla" to "∇",
        "forall" to "∀", "exists" to "∃", "nexists" to "∄",
        "in" to "∈", "notin" to "∉", "ni" to "∋",
        "subset" to "⊂", "subseteq" to "⊆", "supset" to "⊃", "supseteq" to "⊇",
        "cup" to "∪", "cap" to "∩", "setminus" to "∖",
        "emptyset" to "∅", "varnothing" to "∅",
        "land" to "∧", "wedge" to "∧", "lor" to "∨", "vee" to "∨",
        "neg" to "¬", "lnot" to "¬",
        "to" to "→", "rightarrow" to "→", "longrightarrow" to "⟶",
        "leftarrow" to "←", "longleftarrow" to "⟵",
        "leftrightarrow" to "↔", "longleftrightarrow" to "⟷",
        "Rightarrow" to "⇒", "implies" to "⇒", "Leftarrow" to "⇐",
        "Leftrightarrow" to "⇔", "iff" to "⇔", "mapsto" to "↦",
        "uparrow" to "↑", "downarrow" to "↓",
        "circ" to "∘", "bullet" to "•", "star" to "⋆", "ast" to "∗",
        "oplus" to "⊕", "otimes" to "⊗", "odot" to "⊙",
        "degree" to "°", "angle" to "∠", "perp" to "⊥", "parallel" to "∥",
        "triangle" to "△", "therefore" to "∴", "because" to "∵",
        "hbar" to "ℏ", "ell" to "ℓ", "Re" to "ℜ", "Im" to "ℑ",
        "aleph" to "ℵ", "wp" to "℘", "dagger" to "†", "ddagger" to "‡",
        "langle" to "⟨", "rangle" to "⟩", "lfloor" to "⌊", "rfloor" to "⌋",
        "lceil" to "⌈", "rceil" to "⌉", "mid" to "|", "vert" to "|", "Vert" to "‖",
        "prime" to "′", "backslash" to "\\"
    )
}
