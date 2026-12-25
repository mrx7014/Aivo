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
}
