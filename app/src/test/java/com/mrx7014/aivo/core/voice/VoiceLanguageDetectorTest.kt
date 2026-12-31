package com.mrx7014.aivo.core.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class VoiceLanguageDetectorTest {

    @Test
    fun `detectSpeechLocale picks Arabic for Arabic and bilingual Arabic text`() {
        val arabic = VoiceLanguageDetector.detectSpeechLocale("مرحباً بك في تطبيق Aivo للدردشة")
        assertEquals("ar", arabic.language)

        val english = VoiceLanguageDetector.detectSpeechLocale("Hello from Aivo Android client")
        assertEquals("en", english.language)
    }

    @Test
    fun `detectSpeechLocale respects explicit user language override`() {
        val forcedEn = VoiceLanguageDetector.detectSpeechLocale("مرحباً بالعالم", preferredLanguage = "en")
        assertEquals("en", forcedEn.language)

        val forcedAr = VoiceLanguageDetector.detectSpeechLocale("Hello world", preferredLanguage = "ar")
        assertEquals("ar", forcedAr.language)
    }

    @Test
    fun `resolveRecognitionLanguageTag maps auto to app locale`() {
        assertEquals("ar-EG", VoiceLanguageDetector.resolveRecognitionLanguageTag("ar", Locale.US))
        assertEquals("en-US", VoiceLanguageDetector.resolveRecognitionLanguageTag("en", Locale.forLanguageTag("ar")))
        assertEquals("ar-EG", VoiceLanguageDetector.resolveRecognitionLanguageTag("auto", Locale.forLanguageTag("ar-SA")))
        assertEquals("en-US", VoiceLanguageDetector.resolveRecognitionLanguageTag("auto", Locale.US))
    }

    @Test
    fun `toPlainSpeechText removes markdown formatting and code blocks`() {
        val md = """
            ### Heading
            Here is **bold** and [a link](https://example.com).
            ```kotlin
            val x = 1
            ```
            - Bullet item
        """.trimIndent()
        val spoken = VoiceLanguageDetector.toPlainSpeechText(md)
        assertTrue(spoken.contains("Heading"))
        assertTrue(spoken.contains("bold"))
        assertTrue(spoken.contains("a link"))
        assertTrue(spoken.contains("Bullet item"))
        assertFalse(spoken.contains("**"))
        assertFalse(spoken.contains("https://example.com"))
        assertFalse(spoken.contains("val x = 1"))
    }

    @Test
    fun `splitIntoLanguageSegments separates mixed Arabic and English runs`() {
        val text = "مرحباً بك في تطبيق الذكاء الاصطناعي. Here is an English explanation about Android Compose. وأهلاً بك مرة أخرى!"
        val segments = VoiceLanguageDetector.splitIntoLanguageSegments(text)
        assertTrue(segments.size >= 3)
        assertTrue(segments.first().isArabic)
        assertTrue(segments.any { !it.isArabic && it.text.contains("Android Compose") })
        assertTrue(segments.last().isArabic)
    }

    @Test
    fun `chunkTextForTts respects maxLength limit without dropping words`() {
        val longText = (1..80).joinToString(". ") { "Sentence number $it with clear words" }
        val chunks = VoiceLanguageDetector.chunkTextForTts(longText, maxLength = 200)
        assertTrue(chunks.size > 5)
        assertTrue(chunks.all { it.length <= 200 })
        assertTrue(chunks.first().contains("Sentence number 1"))
        assertTrue(chunks.last().contains("Sentence number 80"))
    }

    @Test
    fun `selectBestRecognitionCandidate prefers Arabic script when listening in Arabic`() {
        val candidates = listOf("ahlan bek", "أهلاً بك يا صديقي", "ahlan")
        val picked = VoiceLanguageDetector.selectBestRecognitionCandidate(candidates, "ar-EG")
        assertEquals("أهلاً بك يا صديقي", picked)

        val enPicked = VoiceLanguageDetector.selectBestRecognitionCandidate(listOf("hello world", "هلو"), "en-US")
        assertEquals("hello world", enPicked)
    }
}
