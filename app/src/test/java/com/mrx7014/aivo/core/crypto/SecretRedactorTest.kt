package com.mrx7014.aivo.core.crypto

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretRedactorTest {

    @Test
    fun redactsCommonApiKeyPrefixesAndBearerHeaders() {
        val sample = "Authorization: Bearer sk-or-v1-abcdef1234567890 failed with nvapi-xyz987654321000 and AIzaSyD123456789012345678901"
        val redacted = SecretRedactor.redact(sample)
        assertFalse(redacted.contains("sk-or-v1"))
        assertFalse(redacted.contains("nvapi-xyz"))
        assertFalse(redacted.contains("AIzaSyD"))
        assertTrue(redacted.contains("[REDACTED]"))
    }
}
