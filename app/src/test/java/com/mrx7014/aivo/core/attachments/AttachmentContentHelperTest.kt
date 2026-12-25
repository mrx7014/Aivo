package com.mrx7014.aivo.core.attachments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentContentHelperTest {

    @Test
    fun `decodeSafeUtf8Text handles English and Arabic plain text`() {
        val input = "Hello Aivo\nمرحباً بالملف النصي"
        val res = AttachmentContentHelper.decodeSafeUtf8Text(input.toByteArray(Charsets.UTF_8))
        assertTrue(res.isSuccess)
        assertEquals(input, res.getOrThrow())
    }

    @Test
    fun `decodeSafeUtf8Text truncates oversized files cleanly`() {
        val large = "a".repeat(5000).toByteArray(Charsets.UTF_8)
        val res = AttachmentContentHelper.decodeSafeUtf8Text(large, maxBytes = 1024)
        assertTrue(res.isSuccess)
        assertTrue(res.getOrThrow().contains("Truncated"))
    }

    @Test
    fun `isLikelyBinary rejects NUL-containing binary payloads`() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00)
        assertTrue(AttachmentContentHelper.isLikelyBinary(pngHeader))
        val res = AttachmentContentHelper.decodeSafeUtf8Text(pngHeader)
        assertTrue(res.isFailure)
        assertEquals("BINARY_UNSUPPORTED", res.exceptionOrNull()?.message)
    }

    @Test
    fun `calculateSampleSize scales large images to power of two`() {
        assertEquals(1, AttachmentContentHelper.calculateSampleSize(800, 600, maxDim = 1280))
        assertEquals(2, AttachmentContentHelper.calculateSampleSize(3000, 2000, maxDim = 1280))
        assertEquals(4, AttachmentContentHelper.calculateSampleSize(6000, 4000, maxDim = 1280))
    }

    @Test
    fun `isLikelyBinary allows normal UTF-8 text with newlines and tabs`() {
        val code = "fun main() {\n\tprintln(\"مرحباً\")\n}\n".toByteArray(Charsets.UTF_8)
        assertFalse(AttachmentContentHelper.isLikelyBinary(code))
    }
}
