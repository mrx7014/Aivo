package com.mrx7014.aivo

import com.mrx7014.aivo.core.crypto.SecurityQuestion
import com.mrx7014.aivo.core.crypto.UncensoredPasswordHasher
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UncensoredFeaturesTest {

    @Test
    fun parseHuggingFaceSpacePageUrlNormalizesHostAndName() {
        val parsed = HuggingFaceUrlParser.parse("https://huggingface.co/spaces/darkc0de/chat-bot")
        assertNotNull(parsed)
        assertEquals("Chat Bot", parsed!!.suggestedName)
        assertEquals("https://huggingface.co/spaces/darkc0de/chat-bot", parsed.sourceUrl)
        assertEquals("https://darkc0de-chat-bot.hf.space/v1/chat/completions", parsed.endpointUrl)
    }

    @Test
    fun parseDirectHfSpaceUrlKeepsNameOverride() {
        val parsed = HuggingFaceUrlParser.parse("darkc0de-chat.hf.space/", customName = "My Xortron")
        assertNotNull(parsed)
        assertEquals("My Xortron", parsed!!.suggestedName)
        assertEquals("https://darkc0de-chat.hf.space/", parsed.sourceUrl)
        assertEquals("https://darkc0de-chat.hf.space/v1/chat/completions", parsed.endpointUrl)
    }

    @Test
    fun parseInvalidUrlReturnsNull() {
        assertNull(HuggingFaceUrlParser.parse(""))
        assertNull(HuggingFaceUrlParser.parse("not a link"))
    }

    @Test
    fun passwordHashingSupportsAlphanumericAndUnicodeWithSalt() {
        val h1 = UncensoredPasswordHasher.hashPassword("Xortron2026")
        val h2 = UncensoredPasswordHasher.hashPassword("Xortron2026")
        assertNotEquals(h1.saltBase64, h2.saltBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(UncensoredPasswordHasher.verifyPassword("Xortron2026", h1.hashBase64, h1.saltBase64))
        assertFalse(UncensoredPasswordHasher.verifyPassword("wrong", h1.hashBase64, h1.saltBase64))
    }

    @Test
    fun securityAnswerVerificationNormalizesCaseAndWhitespace() {
        val hashed = UncensoredPasswordHasher.hashAnswer("  Cairo   Egypt ")
        assertTrue(UncensoredPasswordHasher.verifyAnswer("cairo egypt", hashed.hashBase64, hashed.saltBase64))
        assertFalse(UncensoredPasswordHasher.verifyAnswer("alexandria", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun randomSecurityQuestionExcludesCurrent() {
        val next = SecurityQuestion.randomExcluding(SecurityQuestion.FATHER_NAME.id)
        assertNotEquals(SecurityQuestion.FATHER_NAME, next)
    }
}
