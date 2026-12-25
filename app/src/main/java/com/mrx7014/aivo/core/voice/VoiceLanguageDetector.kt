package com.mrx7014.aivo.core.voice

import java.util.Locale

/**
 * Pure language detection and Markdown-to-speech sanitization for bilingual Arabic / English voice features.
 */
object VoiceLanguageDetector {

    fun isArabicChar(c: Char): Boolean {
        val code = c.code
        return (code in 0x0600..0x06FF) ||
            (code in 0x0750..0x077F) ||
            (code in 0x08A0..0x08FF) ||
            (code in 0xFB50..0xFDFF) ||
            (code in 0xFE70..0xFEFF)
    }

    /**
     * Detects whether a text passage is predominantly Arabic or English for TTS voice selection.
     */
    fun detectSpeechLocale(text: String, preferredLanguage: String = "auto"): Locale {
        if (preferredLanguage.equals("ar", ignoreCase = true)) {
            return Locale.forLanguageTag("ar-EG")
        }
        if (preferredLanguage.equals("en", ignoreCase = true)) {
            return Locale.US
        }
        var arabicCount = 0
        var latinCount = 0
        for (ch in text) {
            when {
                isArabicChar(ch) -> arabicCount++
                ch in 'A'..'Z' || ch in 'a'..'z' -> latinCount++
            }
        }
        val total = arabicCount + latinCount
        return if (total > 0 && arabicCount.toFloat() / total >= 0.20f) {
            Locale.forLanguageTag("ar-EG")
        } else {
            Locale.US
        }
    }

    /**
     * Resolves the BCP-47 tag passed to Android SpeechRecognizer.
     */
    fun resolveRecognitionLanguageTag(voiceLanguageSetting: String, appLocale: Locale): String =
        when (voiceLanguageSetting.lowercase(Locale.ROOT)) {
            "ar" -> "ar-EG"
            "en" -> "en-US"
            else -> if (appLocale.language.equals("ar", ignoreCase = true)) "ar-EG" else "en-US"
        }

    /**
     * Strips Markdown formatting and fenced code blocks so TTS speaks natural prose.
     */
    fun toPlainSpeechText(markdown: String): String {
        if (markdown.isBlank()) return ""
        return markdown
            // Replace fenced code blocks with a brief pause
            .replace(Regex("```[\\s\\S]*?```"), " ")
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
