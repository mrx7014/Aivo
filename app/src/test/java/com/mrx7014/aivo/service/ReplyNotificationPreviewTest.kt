package com.mrx7014.aivo.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyNotificationPreviewTest {

    @Test
    fun stripsMarkdownRedactsSecretsAndCapsPreviewLength() {
        val raw = "## Answer\n**Important:** Use key `sk-or-v1-secretkey1234567890` and check [docs](https://example.com) " +
            "for additional details. ".repeat(12)
        val preview = ReplyNotificationHelper.buildSafePreview(raw, maxChars = 140)
        assertFalse(preview.contains("**"))
        assertFalse(preview.contains("##"))
        assertFalse(preview.contains("sk-or-v1-secretkey"))
        assertTrue(preview.length <= 145)
        assertTrue(preview.isNotBlank())
    }
}
