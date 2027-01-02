package com.mrx7014.aivo.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadableErrorMapperTest {

    @Test
    fun classifiesAllCommonErrorCategories() {
        assertEquals(ReadableErrorCategory.AUTH, ReadableErrorMapper.classify("HTTP 401 Unauthorized: invalid_api_key").category)
        assertEquals(ReadableErrorCategory.QUOTA, ReadableErrorMapper.classify("HTTP 402 Payment Required: insufficient credits").category)
        assertEquals(ReadableErrorCategory.RATE_LIMIT, ReadableErrorMapper.classify("HTTP 429 Too Many Requests: rate_limit exceeded").category)
        assertEquals(ReadableErrorCategory.CONTEXT_LENGTH, ReadableErrorMapper.classify("maximum context length exceeded (too many tokens)").category)
        assertEquals(ReadableErrorCategory.MODEL_NOT_FOUND, ReadableErrorMapper.classify("HTTP 404 model_not_found: foo/bar").category)
        assertEquals(ReadableErrorCategory.TIMEOUT, ReadableErrorMapper.classify("SocketTimeoutException: read timed out").category)
        assertEquals(ReadableErrorCategory.NETWORK, ReadableErrorMapper.classify("UnknownHostException: Unable to resolve host").category)
        assertEquals(ReadableErrorCategory.SERVER, ReadableErrorMapper.classify("HTTP 503 Service Unavailable - overloaded").category)
        assertEquals(ReadableErrorCategory.GENERIC, ReadableErrorMapper.classify("Unexpected parsing failure").category)
    }

    @Test
    fun redactsAllProviderKeyFormatsAndBearerTokens() {
        val raw = buildString {
            appendLine("Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.secretpayload")
            appendLine("openrouter=sk-or-v1-1234567890abcdef1234567890")
            appendLine("groq=gsk_1234567890abcdef1234567890")
            appendLine("gemini=AIzaSyA1234567890abcdef1234567890")
            appendLine("geminiNew=AQ.Ab8RN6L1234567890abcdef")
            appendLine("hf=hf_abcdefghij1234567890")
            appendLine("nvidia=nvapi-1234567890abcdef123456")
        }
        val info = ReadableErrorMapper.classify(raw)
        val details = info.redactedTechnicalDetails

        assertFalse(details.contains("sk-or-v1-1234"))
        assertFalse(details.contains("gsk_1234"))
        assertFalse(details.contains("AIzaSyA1234"))
        assertFalse(details.contains("AQ.Ab8RN6L1234"))
        assertFalse(details.contains("hf_abcdefghij"))
        assertFalse(details.contains("nvapi-1234"))
        assertFalse(details.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(details.contains("[REDACTED]"))
    }
}
