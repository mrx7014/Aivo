package com.mrx7014.aivo.core.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale

enum class CodeLanguage(val canonicalLabel: String) {
    KOTLIN("Kotlin"),
    JAVA("Java"),
    PYTHON("Python"),
    BASH("Bash"),
    JAVASCRIPT("JavaScript"),
    TYPESCRIPT("TypeScript"),
    JSON("JSON"),
    XML("XML"),
    CPP("C++"),
    C("C"),
    SQL("SQL"),
    YAML("YAML"),
    PLAIN("Code")
}

enum class SyntaxTokenType {
    PLAIN,
    KEYWORD,
    TYPE,
    STRING,
    NUMBER,
    COMMENT,
    FUNCTION,
    ANNOTATION,
    TAG,
    PROPERTY,
    OPERATOR
}

data class SyntaxToken(
    val start: Int,
    val end: Int,
    val type: SyntaxTokenType
)

enum class CodePaletteMode {
    LIGHT,
    DARK,
    AMOLED,
    UNCENSORED
}

data class CodeHighlightPalette(
    val mode: CodePaletteMode,
    val background: Color,
    val headerBackground: Color,
    val border: Color,
    val plain: Color,
    val keyword: Color,
    val type: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val function: Color,
    val annotation: Color,
    val tag: Color,
    val property: Color,
    val operator: Color
) {
    companion object {
        val Light = CodeHighlightPalette(
            mode = CodePaletteMode.LIGHT,
            background = Color(0xFFF8FAFC),
            headerBackground = Color(0xFFEEF2F6),
            border = Color(0xFFD5DCE5),
            plain = Color(0xFF1E293B),
            keyword = Color(0xFF7C3AED),
            type = Color(0xFF0369A1),
            string = Color(0xFF047857),
            number = Color(0xFFB45309),
            comment = Color(0xFF64748B),
            function = Color(0xFF1D4ED8),
            annotation = Color(0xFFBE123C),
            tag = Color(0xFF0F766E),
            property = Color(0xFF0E7490),
            operator = Color(0xFF475569)
        )

        val Dark = CodeHighlightPalette(
            mode = CodePaletteMode.DARK,
            background = Color(0xFF11161E),
            headerBackground = Color(0xFF1A222D),
            border = Color(0xFF2B3544),
            plain = Color(0xFFE2E8F0),
            keyword = Color(0xFFC084FC),
            type = Color(0xFF38BDF8),
            string = Color(0xFF6EE7B7),
            number = Color(0xFFFBBF24),
            comment = Color(0xFF8B99AE),
            function = Color(0xFF93C5FD),
            annotation = Color(0xFFFB7185),
            tag = Color(0xFF5EEAD4),
            property = Color(0xFF67E8F9),
            operator = Color(0xFFCBD5E1)
        )

        val Amoled = CodeHighlightPalette(
            mode = CodePaletteMode.AMOLED,
            background = Color(0xFF000000),
            headerBackground = Color(0xFF0C0E12),
            border = Color(0xFF242933),
            plain = Color(0xFFF3F4F6),
            keyword = Color(0xFFD8B4FE),
            type = Color(0xFF67E8F9),
            string = Color(0xFF6EE7B7),
            number = Color(0xFFFCD34D),
            comment = Color(0xFF8B949E),
            function = Color(0xFF93C5FD),
            annotation = Color(0xFFFDA4AF),
            tag = Color(0xFF5EEAD4),
            property = Color(0xFFA5F3FC),
            operator = Color(0xFFD1D5DB)
        )

        val Uncensored = CodeHighlightPalette(
            mode = CodePaletteMode.UNCENSORED,
            background = Color(0xFF080103),
            headerBackground = Color(0xFF160409),
            border = Color(0xFF3A0D18),
            plain = Color(0xFFF3E6E8),
            keyword = Color(0xFFFF3B5C),
            type = Color(0xFFF472B6),
            string = Color(0xFFFFB284),
            number = Color(0xFFFFC15E),
            comment = Color(0xFF9C727C),
            function = Color(0xFFFF758F),
            annotation = Color(0xFFFF4D6D),
            tag = Color(0xFFFB7185),
            property = Color(0xFFF9A8D4),
            operator = Color(0xFFD9B2BA)
        )

        fun forTheme(
            isDark: Boolean,
            isAmoled: Boolean,
            isUncensored: Boolean
        ): CodeHighlightPalette = when {
            isUncensored -> Uncensored
            isAmoled -> Amoled
            isDark -> Dark
            else -> Light
        }
    }
}

/**
 * Pure Kotlin, allocation-conscious syntax highlighter with an LRU cache for finished
 * code blocks so streaming replies stay smooth without re-tokenizing unchanged blocks.
 */
object CodeSyntaxHighlighter {

    private const val MAX_CACHE_ENTRIES = 160
    private const val MAX_HIGHLIGHT_CHARS = 60_000

    private data class CacheKey(
        val language: CodeLanguage,
        val mode: CodePaletteMode,
        val length: Int,
        val hash: Int,
        val code: String
    )

    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<CacheKey, AnnotatedString>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, AnnotatedString>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    fun normalizeLanguage(raw: String): CodeLanguage {
        val token = raw.trim().lowercase(Locale.US)
            .substringBefore(' ')
            .substringBefore('{')
            .trim()
        return when (token) {
            "kotlin", "kt", "kts" -> CodeLanguage.KOTLIN
            "java" -> CodeLanguage.JAVA
            "python", "py", "python3", "py3" -> CodeLanguage.PYTHON
            "bash", "sh", "shell", "zsh", "fish", "console", "terminal" -> CodeLanguage.BASH
            "javascript", "js", "jsx", "mjs", "cjs" -> CodeLanguage.JAVASCRIPT
            "typescript", "ts", "tsx", "mts", "cts" -> CodeLanguage.TYPESCRIPT
            "json", "jsonc", "json5" -> CodeLanguage.JSON
            "xml", "html", "htm", "svg", "xhtml", "xaml", "plist" -> CodeLanguage.XML
            "cpp", "c++", "cc", "cxx", "hpp", "hh", "hxx" -> CodeLanguage.CPP
            "c", "h" -> CodeLanguage.C
            "sql", "sqlite", "mysql", "postgres", "postgresql", "plsql", "tsql" -> CodeLanguage.SQL
            "yaml", "yml" -> CodeLanguage.YAML
            else -> CodeLanguage.PLAIN
        }
    }

    fun displayLabel(raw: String): String {
        val normalized = normalizeLanguage(raw)
        if (normalized != CodeLanguage.PLAIN) {
            val trimmed = raw.trim().lowercase(Locale.US)
            if (trimmed == "html" || trimmed == "htm") return "HTML"
            if (trimmed == "svg") return "SVG"
            if (trimmed == "sh" || trimmed == "shell") return "Shell"
            return normalized.canonicalLabel
        }
        return raw.trim().takeIf { it.isNotEmpty() } ?: CodeLanguage.PLAIN.canonicalLabel
    }

    fun getCached(
        code: String,
        language: String,
        palette: CodeHighlightPalette
    ): AnnotatedString? {
        val lang = normalizeLanguage(language)
        val key = CacheKey(lang, palette.mode, code.length, code.hashCode(), code)
        synchronized(cacheLock) {
            return cache[key]
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            cache.clear()
        }
    }

    fun highlight(
        code: String,
        language: String,
        palette: CodeHighlightPalette
    ): AnnotatedString {
        val lang = normalizeLanguage(language)
        val key = CacheKey(lang, palette.mode, code.length, code.hashCode(), code)
        synchronized(cacheLock) {
            cache[key]?.let { return it }
        }

        val built = if (code.isEmpty() || lang == CodeLanguage.PLAIN || code.length > MAX_HIGHLIGHT_CHARS) {
            AnnotatedString(code)
        } else {
            val tokens = tokenize(code, lang)
            buildAnnotated(code, tokens, palette)
        }

        synchronized(cacheLock) {
            cache[key] = built
        }
        return built
    }

    fun tokenize(code: String, language: CodeLanguage): List<SyntaxToken> {
        if (code.isEmpty() || language == CodeLanguage.PLAIN) return emptyList()
        return when (language) {
            CodeLanguage.JSON -> tokenizeJson(code)
            CodeLanguage.XML -> tokenizeXml(code)
            CodeLanguage.YAML -> tokenizeYaml(code)
            CodeLanguage.SQL -> tokenizeSql(code)
            CodeLanguage.BASH -> tokenizeBash(code)
            CodeLanguage.PYTHON -> tokenizePython(code)
            CodeLanguage.KOTLIN -> tokenizeCLike(code, KOTLIN_KEYWORDS, supportsHashPreproc = false, supportsBacktickString = false, supportsTripleQuotes = true)
            CodeLanguage.JAVA -> tokenizeCLike(code, JAVA_KEYWORDS, supportsHashPreproc = false, supportsBacktickString = false, supportsTripleQuotes = true)
            CodeLanguage.JAVASCRIPT -> tokenizeCLike(code, JS_KEYWORDS, supportsHashPreproc = false, supportsBacktickString = true, supportsTripleQuotes = false)
            CodeLanguage.TYPESCRIPT -> tokenizeCLike(code, TS_KEYWORDS, supportsHashPreproc = false, supportsBacktickString = true, supportsTripleQuotes = false)
            CodeLanguage.C -> tokenizeCLike(code, C_KEYWORDS, supportsHashPreproc = true, supportsBacktickString = false, supportsTripleQuotes = false)
            CodeLanguage.CPP -> tokenizeCLike(code, CPP_KEYWORDS, supportsHashPreproc = true, supportsBacktickString = false, supportsTripleQuotes = false)
            CodeLanguage.PLAIN -> emptyList()
        }
    }

    private fun buildAnnotated(
        code: String,
        tokens: List<SyntaxToken>,
        palette: CodeHighlightPalette
    ): AnnotatedString = buildAnnotatedString {
        append(code)
        for (tok in tokens) {
            if (tok.start < 0 || tok.end > code.length || tok.start >= tok.end) continue
            val style = when (tok.type) {
                SyntaxTokenType.PLAIN -> continue
                SyntaxTokenType.KEYWORD -> SpanStyle(color = palette.keyword, fontWeight = FontWeight.SemiBold)
                SyntaxTokenType.TYPE -> SpanStyle(color = palette.type)
                SyntaxTokenType.STRING -> SpanStyle(color = palette.string)
                SyntaxTokenType.NUMBER -> SpanStyle(color = palette.number)
                SyntaxTokenType.COMMENT -> SpanStyle(color = palette.comment, fontStyle = FontStyle.Italic)
                SyntaxTokenType.FUNCTION -> SpanStyle(color = palette.function)
                SyntaxTokenType.ANNOTATION -> SpanStyle(color = palette.annotation)
                SyntaxTokenType.TAG -> SpanStyle(color = palette.tag, fontWeight = FontWeight.Medium)
                SyntaxTokenType.PROPERTY -> SpanStyle(color = palette.property)
                SyntaxTokenType.OPERATOR -> SpanStyle(color = palette.operator)
            }
            addStyle(style, tok.start, tok.end)
        }
    }

    private fun tokenizeCLike(
        code: String,
        keywords: Set<String>,
        supportsHashPreproc: Boolean,
        supportsBacktickString: Boolean,
        supportsTripleQuotes: Boolean
    ): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            // Line comment //
            if (ch == '/' && i + 1 < n && code[i + 1] == '/') {
                val start = i
                i += 2
                while (i < n && code[i] != '\n') i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            // Block comment /* ... */
            if (ch == '/' && i + 1 < n && code[i + 1] == '*') {
                val start = i
                i += 2
                while (i + 1 < n && !(code[i] == '*' && code[i + 1] == '/')) i++
                i = if (i + 1 < n) i + 2 else n
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            // C/C++ preprocessor directives (#include, #define, ...)
            if (supportsHashPreproc && ch == '#') {
                val start = i
                i++
                while (i < n && (code[i] == ' ' || code[i] == '\t')) i++
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.ANNOTATION))
                continue
            }
            // Annotations (@Composable, @Override, @Decorator)
            if (ch == '@' && i + 1 < n && (code[i + 1].isLetter() || code[i + 1] == '_')) {
                val start = i
                i++
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.ANNOTATION))
                continue
            }
            // Triple-quoted strings (Kotlin/Java text blocks)
            if (supportsTripleQuotes && ch == '"' && i + 2 < n && code[i + 1] == '"' && code[i + 2] == '"') {
                val start = i
                i += 3
                while (i + 2 < n && !(code[i] == '"' && code[i + 1] == '"' && code[i + 2] == '"')) i++
                i = if (i + 2 < n) i + 3 else n
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            // Standard strings & char literals
            if (ch == '"' || ch == '\'' || (supportsBacktickString && ch == '`')) {
                val start = i
                val quote = ch
                i++
                while (i < n) {
                    val c = code[i]
                    if (c == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (c == quote) {
                        i++
                        break
                    }
                    if (c == '\n' && quote != '`') break
                    i++
                }
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            // Numbers (hex, binary, float, int)
            if (ch.isDigit() && (i == 0 || !isIdentPart(code[i - 1]))) {
                val start = i
                i = scanNumber(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.NUMBER))
                continue
            }
            // Identifiers, keywords, types, functions
            if (isIdentStart(ch)) {
                val start = i
                i++
                while (i < n && isIdentPart(code[i])) i++
                val word = code.substring(start, i)
                val nextNonSpace = skipInlineSpaces(code, i)
                val type = when {
                    word in keywords -> SyntaxTokenType.KEYWORD
                    word[0].isUpperCase() && word.any { it.isLowerCase() } -> SyntaxTokenType.TYPE
                    nextNonSpace < n && code[nextNonSpace] == '(' -> SyntaxTokenType.FUNCTION
                    else -> SyntaxTokenType.PLAIN
                }
                if (type != SyntaxTokenType.PLAIN) {
                    out.add(SyntaxToken(start, i, type))
                }
                continue
            }
            i++
        }
        return out
    }

    private fun tokenizePython(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            if (ch == '#') {
                val start = i
                while (i < n && code[i] != '\n') i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            if (ch == '@' && i + 1 < n && (code[i + 1].isLetter() || code[i + 1] == '_')) {
                val start = i
                i++
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '.')) i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.ANNOTATION))
                continue
            }
            // String prefixes (f"...", r"...", b"...", u"...")
            if ((ch == 'f' || ch == 'r' || ch == 'b' || ch == 'u' || ch == 'F' || ch == 'R' || ch == 'B') &&
                i + 1 < n && (code[i + 1] == '"' || code[i + 1] == '\'') &&
                (i == 0 || !isIdentPart(code[i - 1]))
            ) {
                val start = i
                i = scanPythonString(code, i + 1)
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            if (ch == '"' || ch == '\'') {
                val start = i
                i = scanPythonString(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            if (ch.isDigit() && (i == 0 || !isIdentPart(code[i - 1]))) {
                val start = i
                i = scanNumber(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.NUMBER))
                continue
            }
            if (isIdentStart(ch)) {
                val start = i
                i++
                while (i < n && isIdentPart(code[i])) i++
                val word = code.substring(start, i)
                val nextNonSpace = skipInlineSpaces(code, i)
                val type = when {
                    word in PYTHON_KEYWORDS -> SyntaxTokenType.KEYWORD
                    word in PYTHON_BUILTINS -> SyntaxTokenType.TYPE
                    word[0].isUpperCase() && word.any { it.isLowerCase() } -> SyntaxTokenType.TYPE
                    nextNonSpace < n && code[nextNonSpace] == '(' -> SyntaxTokenType.FUNCTION
                    else -> SyntaxTokenType.PLAIN
                }
                if (type != SyntaxTokenType.PLAIN) {
                    out.add(SyntaxToken(start, i, type))
                }
                continue
            }
            i++
        }
        return out
    }

    private fun scanPythonString(code: String, quoteStart: Int): Int {
        val n = code.length
        val quote = code[quoteStart]
        if (quoteStart + 2 < n && code[quoteStart + 1] == quote && code[quoteStart + 2] == quote) {
            var i = quoteStart + 3
            while (i + 2 < n) {
                if (code[i] == '\\') {
                    i += 2
                    continue
                }
                if (code[i] == quote && code[i + 1] == quote && code[i + 2] == quote) {
                    return i + 3
                }
                i++
            }
            return n
        }
        var i = quoteStart + 1
        while (i < n) {
            val c = code[i]
            if (c == '\\' && i + 1 < n) {
                i += 2
                continue
            }
            if (c == quote) return i + 1
            if (c == '\n') return i
            i++
        }
        return n
    }

    private fun tokenizeBash(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            if (ch == '#' && (i == 0 || code[i - 1].isWhitespace() || code[i - 1] == ';')) {
                val start = i
                while (i < n && code[i] != '\n') i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            if (ch == '"' || ch == '\'') {
                val start = i
                val quote = ch
                i++
                while (i < n) {
                    if (quote == '"' && code[i] == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (code[i] == quote) {
                        i++
                        break
                    }
                    if (code[i] == '\n') break
                    i++
                }
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            // Shell variables ($VAR, ${VAR}, $1, $@)
            if (ch == '$' && i + 1 < n) {
                val start = i
                i++
                if (code[i] == '{') {
                    while (i < n && code[i] != '}' && code[i] != '\n') i++
                    if (i < n && code[i] == '}') i++
                } else if (code[i] == '(') {
                    out.add(SyntaxToken(start, i, SyntaxTokenType.PROPERTY))
                    continue
                } else {
                    while (i < n && (code[i].isLetterOrDigit() || code[i] == '_' || code[i] == '?' || code[i] == '@' || code[i] == '*')) i++
                }
                out.add(SyntaxToken(start, i, SyntaxTokenType.PROPERTY))
                continue
            }
            // CLI flags (--flag, -x)
            if (ch == '-' && (i == 0 || code[i - 1].isWhitespace()) && i + 1 < n && (code[i + 1] == '-' || code[i + 1].isLetter())) {
                val start = i
                i++
                while (i < n && (code[i].isLetterOrDigit() || code[i] == '-' || code[i] == '_')) i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.ANNOTATION))
                continue
            }
            if (ch.isDigit() && (i == 0 || code[i - 1].isWhitespace() || code[i - 1] == '=')) {
                val start = i
                i = scanNumber(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.NUMBER))
                continue
            }
            if (isIdentStart(ch)) {
                val start = i
                i++
                while (i < n && (isIdentPart(code[i]) || code[i] == '-')) i++
                val word = code.substring(start, i)
                val type = when {
                    word in BASH_KEYWORDS -> SyntaxTokenType.KEYWORD
                    word in BASH_BUILTINS -> SyntaxTokenType.FUNCTION
                    else -> SyntaxTokenType.PLAIN
                }
                if (type != SyntaxTokenType.PLAIN) {
                    out.add(SyntaxToken(start, i, type))
                }
                continue
            }
            i++
        }
        return out
    }

    private fun tokenizeJson(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            if (ch == '/' && i + 1 < n && code[i + 1] == '/') {
                val start = i
                while (i < n && code[i] != '\n') i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            if (ch == '"') {
                val start = i
                i++
                while (i < n) {
                    if (code[i] == '\\' && i + 1 < n) {
                        i += 2
                        continue
                    }
                    if (code[i] == '"') {
                        i++
                        break
                    }
                    if (code[i] == '\n') break
                    i++
                }
                val after = skipInlineSpaces(code, i)
                val isKey = after < n && code[after] == ':'
                out.add(SyntaxToken(start, i, if (isKey) SyntaxTokenType.PROPERTY else SyntaxTokenType.STRING))
                continue
            }
            if ((ch.isDigit() || (ch == '-' && i + 1 < n && code[i + 1].isDigit())) &&
                (i == 0 || !isIdentPart(code[i - 1]))
            ) {
                val start = i
                if (ch == '-') i++
                i = scanNumber(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.NUMBER))
                continue
            }
            if (ch.isLetter()) {
                val start = i
                while (i < n && code[i].isLetter()) i++
                val word = code.substring(start, i)
                if (word == "true" || word == "false" || word == "null") {
                    out.add(SyntaxToken(start, i, SyntaxTokenType.KEYWORD))
                }
                continue
            }
            i++
        }
        return out
    }

    private fun tokenizeXml(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            // Comment <!-- ... -->
            if (code.startsWith("<!--", i)) {
                val start = i
                val close = code.indexOf("-->", i + 4)
                i = if (close >= 0) close + 3 else n
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            // Processing instruction / DOCTYPE
            if (code.startsWith("<?", i) || code.startsWith("<!", i)) {
                val start = i
                val close = code.indexOf('>', i + 2)
                i = if (close >= 0) close + 1 else n
                out.add(SyntaxToken(start, i, SyntaxTokenType.ANNOTATION))
                continue
            }
            // Tag <tagName attr="val">
            if (code[i] == '<' && i + 1 < n && (code[i + 1] == '/' || code[i + 1].isLetter() || code[i + 1] == '_')) {
                var tagStart = i + 1
                if (code[tagStart] == '/') tagStart++
                var j = tagStart
                while (j < n && (code[j].isLetterOrDigit() || code[j] == ':' || code[j] == '-' || code[j] == '_' || code[j] == '.')) j++
                if (j > tagStart) {
                    out.add(SyntaxToken(tagStart, j, SyntaxTokenType.TAG))
                }
                i = j
                // Scan attributes until '>'
                while (i < n && code[i] != '>') {
                    val c = code[i]
                    if (c == '"' || c == '\'') {
                        val sStart = i
                        val q = c
                        i++
                        while (i < n && code[i] != q && code[i] != '\n') i++
                        if (i < n && code[i] == q) i++
                        out.add(SyntaxToken(sStart, i, SyntaxTokenType.STRING))
                        continue
                    }
                    if (c.isLetter() || c == '_') {
                        val aStart = i
                        while (i < n && (code[i].isLetterOrDigit() || code[i] == ':' || code[i] == '-' || code[i] == '_')) i++
                        out.add(SyntaxToken(aStart, i, SyntaxTokenType.PROPERTY))
                        continue
                    }
                    i++
                }
                if (i < n) i++
                continue
            }
            i++
        }
        return out
    }

    private fun tokenizeSql(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var i = 0
        while (i < n) {
            val ch = code[i]
            if (ch == '-' && i + 1 < n && code[i + 1] == '-') {
                val start = i
                while (i < n && code[i] != '\n') i++
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            if (ch == '/' && i + 1 < n && code[i + 1] == '*') {
                val start = i
                i += 2
                while (i + 1 < n && !(code[i] == '*' && code[i + 1] == '/')) i++
                i = if (i + 1 < n) i + 2 else n
                out.add(SyntaxToken(start, i, SyntaxTokenType.COMMENT))
                continue
            }
            if (ch == '\'' || ch == '"') {
                val start = i
                val q = ch
                i++
                while (i < n) {
                    if (code[i] == q) {
                        if (i + 1 < n && code[i + 1] == q) {
                            i += 2
                            continue
                        }
                        i++
                        break
                    }
                    i++
                }
                out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                continue
            }
            if (ch.isDigit() && (i == 0 || !isIdentPart(code[i - 1]))) {
                val start = i
                i = scanNumber(code, i)
                out.add(SyntaxToken(start, i, SyntaxTokenType.NUMBER))
                continue
            }
            if (isIdentStart(ch)) {
                val start = i
                i++
                while (i < n && isIdentPart(code[i])) i++
                val upper = code.substring(start, i).uppercase(Locale.US)
                val nextNonSpace = skipInlineSpaces(code, i)
                val type = when {
                    upper in SQL_KEYWORDS -> SyntaxTokenType.KEYWORD
                    upper in SQL_TYPES -> SyntaxTokenType.TYPE
                    nextNonSpace < n && code[nextNonSpace] == '(' -> SyntaxTokenType.FUNCTION
                    else -> SyntaxTokenType.PLAIN
                }
                if (type != SyntaxTokenType.PLAIN) {
                    out.add(SyntaxToken(start, i, type))
                }
                continue
            }
            i++
        }
        return out
    }

    private fun tokenizeYaml(code: String): List<SyntaxToken> {
        val out = ArrayList<SyntaxToken>(code.length / 8 + 8)
        val n = code.length
        var lineStart = 0
        while (lineStart < n) {
            var lineEnd = code.indexOf('\n', lineStart)
            if (lineEnd < 0) lineEnd = n

            var i = lineStart
            while (i < lineEnd && (code[i] == ' ' || code[i] == '\t')) i++
            if (i < lineEnd && code[i] == '#') {
                out.add(SyntaxToken(i, lineEnd, SyntaxTokenType.COMMENT))
                lineStart = lineEnd + 1
                continue
            }
            if (i < lineEnd && code[i] == '-' && (i + 1 == lineEnd || code[i + 1] == ' ')) {
                i++
                while (i < lineEnd && code[i] == ' ') i++
            }

            // Detect key: value
            var colonIdx = -1
            var k = i
            while (k < lineEnd) {
                if (code[k] == '"' || code[k] == '\'' || code[k] == '#') break
                if (code[k] == ':' && (k + 1 == lineEnd || code[k + 1] == ' ' || code[k + 1] == '\t')) {
                    colonIdx = k
                    break
                }
                k++
            }
            if (colonIdx > i) {
                out.add(SyntaxToken(i, colonIdx, SyntaxTokenType.PROPERTY))
                i = colonIdx + 1
            }

            // Scan value tokens on remainder of line
            while (i < lineEnd) {
                val ch = code[i]
                if (ch == '#' && (i == lineStart || code[i - 1].isWhitespace())) {
                    out.add(SyntaxToken(i, lineEnd, SyntaxTokenType.COMMENT))
                    break
                }
                if (ch == '"' || ch == '\'') {
                    val start = i
                    val q = ch
                    i++
                    while (i < lineEnd) {
                        if (q == '"' && code[i] == '\\' && i + 1 < lineEnd) {
                            i += 2
                            continue
                        }
                        if (code[i] == q) {
                            i++
                            break
                        }
                        i++
                    }
                    out.add(SyntaxToken(start, i, SyntaxTokenType.STRING))
                    continue
                }
                if ((ch.isDigit() || (ch == '-' && i + 1 < lineEnd && code[i + 1].isDigit())) &&
                    (i == lineStart || code[i - 1].isWhitespace() || code[i - 1] == '[' || code[i - 1] == ',')
                ) {
                    val start = i
                    if (ch == '-') i++
                    val end = scanNumber(code, i).coerceAtMost(lineEnd)
                    if (end == lineEnd || code[end].isWhitespace() || code[end] == ',' || code[end] == ']') {
                        out.add(SyntaxToken(start, end, SyntaxTokenType.NUMBER))
                        i = end
                        continue
                    }
                }
                if (ch.isLetter()) {
                    val start = i
                    while (i < lineEnd && (code[i].isLetterOrDigit() || code[i] == '_')) i++
                    val word = code.substring(start, i).lowercase(Locale.US)
                    if (word == "true" || word == "false" || word == "null" || word == "yes" || word == "no") {
                        out.add(SyntaxToken(start, i, SyntaxTokenType.KEYWORD))
                    }
                    continue
                }
                i++
            }
            lineStart = lineEnd + 1
        }
        return out
    }

    private fun scanNumber(code: String, start: Int): Int {
        val n = code.length
        var i = start
        if (i + 1 < n && code[i] == '0' && (code[i + 1] == 'x' || code[i + 1] == 'X' || code[i + 1] == 'b' || code[i + 1] == 'B')) {
            i += 2
            while (i < n && (code[i].isLetterOrDigit() || code[i] == '_')) i++
            return i
        }
        while (i < n && (code[i].isDigit() || code[i] == '_')) i++
        if (i + 1 < n && code[i] == '.' && code[i + 1].isDigit()) {
            i++
            while (i < n && (code[i].isDigit() || code[i] == '_')) i++
        }
        if (i < n && (code[i] == 'e' || code[i] == 'E')) {
            val expPos = i
            i++
            if (i < n && (code[i] == '+' || code[i] == '-')) i++
            if (i < n && code[i].isDigit()) {
                while (i < n && (code[i].isDigit() || code[i] == '_')) i++
            } else {
                i = expPos
            }
        }
        while (i < n && (code[i] == 'L' || code[i] == 'l' || code[i] == 'f' || code[i] == 'F' || code[i] == 'u' || code[i] == 'U')) i++
        return i
    }

    private fun skipInlineSpaces(code: String, from: Int): Int {
        var i = from
        while (i < code.length && (code[i] == ' ' || code[i] == '\t')) i++
        return i
    }

    private fun isIdentStart(ch: Char): Boolean = ch.isLetter() || ch == '_' || ch == '$'
    private fun isIdentPart(ch: Char): Boolean = ch.isLetterOrDigit() || ch == '_' || ch == '$'

    private val KOTLIN_KEYWORDS = setOf(
        "package", "import", "class", "interface", "object", "fun", "val", "var", "const",
        "data", "sealed", "enum", "annotation", "companion", "init", "constructor", "this", "super",
        "if", "else", "when", "for", "while", "do", "break", "continue", "return", "throw",
        "try", "catch", "finally", "in", "is", "as", "by", "where", "suspend", "inline",
        "noinline", "crossinline", "reified", "operator", "infix", "tailrec", "override", "open",
        "final", "abstract", "private", "protected", "internal", "public", "lateinit", "vararg",
        "out", "typealias", "true", "false", "null", "it"
    )

    private val JAVA_KEYWORDS = setOf(
        "package", "import", "class", "interface", "enum", "record", "extends", "implements",
        "public", "private", "protected", "static", "final", "abstract", "synchronized", "volatile",
        "transient", "native", "strictfp", "void", "boolean", "byte", "short", "int", "long",
        "float", "double", "char", "if", "else", "switch", "case", "default", "for", "while",
        "do", "break", "continue", "return", "try", "catch", "finally", "throw", "throws",
        "new", "this", "super", "instanceof", "sealed", "permits", "var", "yield", "true", "false", "null"
    )

    private val PYTHON_KEYWORDS = setOf(
        "and", "as", "assert", "async", "await", "break", "class", "continue", "def", "del",
        "elif", "else", "except", "finally", "for", "from", "global", "if", "import", "in",
        "is", "lambda", "nonlocal", "not", "or", "pass", "raise", "return", "try", "while",
        "with", "yield", "match", "case", "True", "False", "None", "self"
    )

    private val PYTHON_BUILTINS = setOf(
        "int", "float", "str", "bool", "list", "dict", "set", "tuple", "bytes", "object",
        "len", "range", "print", "enumerate", "zip", "map", "filter", "sum", "min", "max",
        "isinstance", "type", "open", "super", "Exception", "ValueError", "TypeError"
    )

    private val JS_KEYWORDS = setOf(
        "async", "await", "break", "case", "catch", "class", "const", "continue", "debugger",
        "default", "delete", "do", "else", "export", "extends", "finally", "for", "from",
        "function", "if", "import", "in", "instanceof", "let", "new", "of", "return", "static",
        "super", "switch", "this", "throw", "try", "typeof", "var", "void", "while", "with",
        "yield", "true", "false", "null", "undefined"
    )

    private val TS_KEYWORDS = JS_KEYWORDS + setOf(
        "interface", "type", "enum", "implements", "private", "protected", "public", "readonly",
        "abstract", "as", "is", "keyof", "infer", "namespace", "declare", "override", "satisfies",
        "any", "unknown", "never", "number", "string", "boolean", "bigint", "symbol"
    )

    private val C_KEYWORDS = setOf(
        "auto", "break", "case", "char", "const", "continue", "default", "do", "double", "else",
        "enum", "extern", "float", "for", "goto", "if", "inline", "int", "long", "register",
        "restrict", "return", "short", "signed", "sizeof", "static", "struct", "switch", "typedef",
        "union", "unsigned", "void", "volatile", "while", "bool", "true", "false", "NULL", "size_t"
    )

    private val CPP_KEYWORDS = C_KEYWORDS + setOf(
        "alignas", "alignof", "and", "asm", "catch", "class", "concept", "consteval", "constexpr",
        "constinit", "co_await", "co_return", "co_yield", "decltype", "delete", "explicit",
        "export", "friend", "mutable", "namespace", "new", "noexcept", "nullptr", "operator",
        "override", "private", "protected", "public", "requires", "static_assert", "static_cast",
        "dynamic_cast", "reinterpret_cast", "const_cast", "template", "this", "throw", "try",
        "typename", "using", "virtual", "std", "string", "vector", "map", "unique_ptr", "shared_ptr"
    )

    private val BASH_KEYWORDS = setOf(
        "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "while", "until",
        "case", "esac", "function", "select", "return", "exit", "break", "continue", "local",
        "export", "readonly", "declare", "typeset", "unset", "shift", "trap", "set", "source",
        "true", "false"
    )

    private val BASH_BUILTINS = setOf(
        "echo", "printf", "cd", "pwd", "ls", "cat", "grep", "rg", "sed", "awk", "find", "xargs",
        "curl", "wget", "git", "docker", "kubectl", "npm", "npx", "yarn", "pnpm", "pip", "python",
        "python3", "java", "gradle", "gradlew", "adb", "mkdir", "rm", "cp", "mv", "chmod", "chown",
        "sudo", "apt", "apt-get", "tar", "unzip", "jq", "head", "tail", "sort", "uniq", "wc", "test"
    )

    private val SQL_KEYWORDS = setOf(
        "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE",
        "CREATE", "ALTER", "DROP", "TABLE", "INDEX", "VIEW", "TRIGGER", "IF", "NOT", "EXISTS",
        "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "UNIQUE", "CHECK", "DEFAULT", "NULL",
        "AND", "OR", "IN", "IS", "LIKE", "ILIKE", "BETWEEN", "CASE", "WHEN", "THEN", "ELSE", "END",
        "JOIN", "INNER", "LEFT", "RIGHT", "FULL", "OUTER", "CROSS", "ON", "USING", "AS",
        "GROUP", "BY", "HAVING", "ORDER", "ASC", "DESC", "LIMIT", "OFFSET", "DISTINCT", "UNION",
        "ALL", "WITH", "RECURSIVE", "RETURNING", "CONFLICT", "DO", "NOTHING", "BEGIN", "COMMIT",
        "ROLLBACK", "TRANSACTION", "PRAGMA", "EXPLAIN", "ANALYZE", "TRUE", "FALSE", "ADD", "COLUMN"
    )

    private val SQL_TYPES = setOf(
        "INTEGER", "INT", "BIGINT", "SMALLINT", "TINYINT", "REAL", "FLOAT", "DOUBLE", "DECIMAL",
        "NUMERIC", "TEXT", "VARCHAR", "CHAR", "BLOB", "BOOLEAN", "BOOL", "DATE", "TIME",
        "TIMESTAMP", "DATETIME", "JSON", "JSONB", "UUID", "SERIAL"
    )
}
