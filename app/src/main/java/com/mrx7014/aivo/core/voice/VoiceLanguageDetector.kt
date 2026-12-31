package com.mrx7014.aivo.core.voice

import java.util.Locale

data class SpeechSegment(
    val text: String,
    val locale: Locale,
    val isArabic: Boolean
)

/**
 * Pure language detection, mixed-script segmentation, TTS chunking, and Markdown-to-speech
 * sanitization for bilingual Arabic / English voice features.
 */
object VoiceLanguageDetector {

    val LOCALE_ARABIC: Locale = Locale.forLanguageTag("ar-EG")
    val LOCALE_ENGLISH: Locale = Locale.US

    fun isArabicChar(c: Char): Boolean {
        val code = c.code
        return (code in 0x0600..0x06FF) ||
            (code in 0x0750..0x077F) ||
            (code in 0x08A0..0x08FF) ||
            (code in 0xFB50..0xFDFF) ||
            (code in 0xFE70..0xFEFF)
    }

    fun isLatinChar(c: Char): Boolean = c in 'A'..'Z' || c in 'a'..'z'

    /**
     * Detects whether a text passage is predominantly Arabic or English for TTS voice selection.
     */
    fun detectSpeechLocale(text: String, preferredLanguage: String = "auto"): Locale {
        if (preferredLanguage.equals("ar", ignoreCase = true) || preferredLanguage.startsWith("ar-", ignoreCase = true)) {
            return LOCALE_ARABIC
        }
        if (preferredLanguage.equals("en", ignoreCase = true) || preferredLanguage.startsWith("en-", ignoreCase = true)) {
            return LOCALE_ENGLISH
        }
        var arabicCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                isArabicChar(ch) -> arabicCount++
                isLatinChar(ch) -> latinCount++
            }
        }
        val total = arabicCount + latinCount
        return if (total > 0 && arabicCount.toFloat() / total >= 0.20f) {
            LOCALE_ARABIC
        } else {
            LOCALE_ENGLISH
        }
    }

    /**
     * Splits mixed Arabic/English text into contiguous language-matched segments so each
     * segment can be spoken with the appropriate TTS voice. Short neutral punctuation/numbers
     * stay attached to the active segment to avoid choppy pauses.
     */
    fun splitIntoLanguageSegments(cleanText: String): List<SpeechSegment> {
        val trimmed = cleanText.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Tokenize by whitespace while keeping words intact
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val initialIsArabic = tokens.firstNotNullOfOrNull { tokenScriptIsArabic(it) }
            ?: (detectSpeechLocale(trimmed, "auto").language == "ar")

        val rawSegments = mutableListOf<Pair<Boolean, MutableList<String>>>()
        var currentIsArabic = initialIsArabic
        var currentWords = mutableListOf<String>()

        for (token in tokens) {
            val script = tokenScriptIsArabic(token)
            if (script != null && script != currentIsArabic && currentWords.isNotEmpty()) {
                rawSegments.add(currentIsArabic to currentWords)
                currentIsArabic = script
                currentWords = mutableListOf(token)
            } else {
                currentWords.add(token)
            }
        }
        if (currentWords.isNotEmpty()) {
            rawSegments.add(currentIsArabic to currentWords)
        }

        // Merge consecutive segments with the same script and materialize SpeechSegments
        val result = mutableListOf<SpeechSegment>()
        for ((isAr, words) in rawSegments) {
            val segText = words.joinToString(" ").trim()
            if (segText.isEmpty()) continue
            val last = result.lastOrNull()
            if (last != null && last.isArabic == isAr) {
                result[result.lastIndex] = last.copy(text = "${last.text} $segText")
            } else {
                result.add(
                    SpeechSegment(
                        text = segText,
                        locale = if (isAr) LOCALE_ARABIC else LOCALE_ENGLISH,
                        isArabic = isAr
                    )
                )
            }
        }
        return result
    }

    private fun tokenScriptIsArabic(token: String): Boolean? {
        var ar = 0
        var lat = 0
        for (ch in token) {
            when {
                isArabicChar(ch) -> ar++
                isLatinChar(ch) -> lat++
            }
        }
        return when {
            ar == 0 && lat == 0 -> null
            ar >= lat -> true
            else -> false
        }
    }

    /**
     * Splits a text segment into chunks each strictly <= [maxLength] characters, preferring
     * sentence boundaries (`.` `?` `!` `؟` newline), then commas/semicolons, then spaces.
     */
    fun chunkTextForTts(text: String, maxLength: Int): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        val limit = maxLength.coerceAtLeast(100)
        if (clean.length <= limit) return listOf(clean)

        val chunks = mutableListOf<String>()
        var start = 0
        while (start < clean.length) {
            val remaining = clean.length - start
            if (remaining <= limit) {
                val tail = clean.substring(start).trim()
                if (tail.isNotEmpty()) chunks.add(tail)
                break
            }
            val endLimit = start + limit
            val window = clean.substring(start, endLimit)

            // Prefer sentence break in the latter half of the window
            val minSplit = (limit * 0.45f).toInt()
            var splitIdx = -1
            for (i in window.lastIndex downTo minSplit) {
                val c = window[i]
                if (c == '.' || c == '!' || c == '?' || c == '؟' || c == '\n') {
                    splitIdx = i + 1
                    break
                }
            }
            if (splitIdx < 0) {
                for (i in window.lastIndex downTo minSplit) {
                    val c = window[i]
                    if (c == ',' || c == '،' || c == ';' || c == '؛') {
                        splitIdx = i + 1
                        break
                    }
                }
            }
            if (splitIdx < 0) {
                val spaceIdx = window.lastIndexOf(' ')
                splitIdx = if (spaceIdx > 0) spaceIdx + 1 else limit
            }

            val piece = clean.substring(start, start + splitIdx).trim()
            if (piece.isNotEmpty()) chunks.add(piece)
            start += splitIdx
            while (start < clean.length && clean[start].isWhitespace()) start++
        }
        return chunks
    }

    /**
     * Resolves the BCP-47 tag passed to Android SpeechRecognizer.
     */
    fun resolveRecognitionLanguageTag(voiceLanguageSetting: String, appLocale: Locale): String =
        when (voiceLanguageSetting.lowercase(Locale.ROOT)) {
            "ar", "ar-eg", "ar-sa" -> "ar-EG"
            "en", "en-us", "en-gb" -> "en-US"
            else -> if (appLocale.language.equals("ar", ignoreCase = true)) "ar-EG" else "en-US"
        }

    /**
     * Chooses the best recognition hypothesis from multiple candidates. When Arabic is requested,
     * prefers the highest-ranked hypothesis that contains Arabic script if one is available.
     */
    fun selectBestRecognitionCandidate(matches: List<String>, requestedLangTag: String): String {
        val cleaned = matches.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return ""
        if (requestedLangTag.startsWith("ar", ignoreCase = true)) {
            val arabicCandidate = cleaned.firstOrNull { cand -> cand.any { isArabicChar(it) } }
            if (arabicCandidate != null) return arabicCandidate
        }
        return cleaned.first()
    }

    /**
     * Strips Markdown formatting and fenced code blocks so TTS speaks natural prose.
     */
    fun toPlainSpeechText(markdown: String): String {
        if (markdown.isBlank()) return ""
        return markdown
            // Replace fenced code blocks with a brief pause
            .replace(Regex("```[\\s\\S]*?```"), " ")
            // Images ![alt](url) -> alt
            .replace(Regex("!\\[([^\\]]*)]\\([^)]+\\)"), "$1")
            // Inline links [label](url) -> label
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            // Headings, blockquotes, list markers
            .replace(Regex("(?m)^\\s{0,3}(?:#{1,6}|>|[-*+]|\\d+\\.)\\s+"), "")
            // Bold / italic / strike / inline code markers
            .replace(Regex("[*_~`]+"), "")
            // Collapse whitespace
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
