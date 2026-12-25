package com.mrx7014.aivo.core.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PiiScrubberTest {

    @Test
    fun scrubsEmailsIpsMacsImeisAndKeys() {
        val raw = buildString {
            append("Email: alice.dev@example.com, ")
            append("IP: 192.168.1.42, ")
            append("MAC: AA:BB:CC:DD:EE:FF, ")
            append("IMEI: 356938035643809, ")
            append("Key: nvapi-AbCdEfGhIjKlMnOpQrSt, ")
            append("Auth: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
        }

        val result = PiiScrubber.scrub(raw)

        assertTrue(result.hasRedactions)
        assertFalse(result.text.contains("alice.dev@example.com"))
        assertFalse(result.text.contains("192.168.1.42"))
        assertFalse(result.text.contains("AA:BB:CC:DD:EE:FF"))
        assertFalse(result.text.contains("356938035643809"))
        assertFalse(result.text.contains("nvapi-AbCdEfGhIjKlMnOpQrSt"))
        assertFalse(result.text.contains("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9"))

        assertTrue(result.text.contains("[EMAIL]"))
        assertTrue(result.text.contains("[IP]"))
        assertTrue(result.text.contains("[MAC]"))
        assertTrue(result.text.contains("[IMEI]"))
        assertTrue(result.text.contains("[KEY]"))
        assertTrue(result.text.contains("Bearer [KEY]"))
        assertEquals(1, result.redactionCounts["[EMAIL]"])
        assertEquals(1, result.redactionCounts["[IP]"])
        assertEquals(1, result.redactionCounts["[MAC]"])
        assertEquals(1, result.redactionCounts["[IMEI]"])
    }

    @Test
    fun leavesCleanTextUntouched() {
        val prompt = "Explain how TCP handshakes work in plain Arabic and English."
        val result = PiiScrubber.scrub(prompt)
        assertFalse(result.hasRedactions)
        assertEquals(prompt, result.text)
        assertTrue(result.redactionCounts.isEmpty())
    }
}
