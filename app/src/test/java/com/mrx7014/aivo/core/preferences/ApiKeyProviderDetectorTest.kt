package com.mrx7014.aivo.core.preferences

import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiKeyProviderDetectorTest {

    @Test
    fun detectsOpenRouterCurrentAndLegacyPrefixes() {
        assertEquals(
            ProviderPreset.OPENROUTER,
            ApiKeyProviderDetector.detect("sk-or-v1-0123456789abcdef0123456789abcdef")
        )
        assertEquals(
            ProviderPreset.OPENROUTER,
            ApiKeyProviderDetector.detect("  sk-or-legacy123456789  ")
        )
    }

    @Test
    fun detectsGroqPrefix() {
        assertEquals(
            ProviderPreset.GROQ,
            ApiKeyProviderDetector.detect("gsk_AbCdEfGhIjKlMnOpQrStUvWxYz012345")
        )
    }

    @Test
    fun detectsGoogleLegacyAnd2026AuthKeyPrefixes() {
        assertEquals(
            ProviderPreset.GOOGLE,
            ApiKeyProviderDetector.detect("AIzaSyDummyKeyValueForUnitTest123456")
        )
        assertEquals(
            ProviderPreset.GOOGLE,
            ApiKeyProviderDetector.detect("AQ.Ab8RN6DummyAuthKeyFormat2026")
        )
    }

    @Test
    fun detectsHuggingFaceAndNvidiaPrefixes() {
        assertEquals(
            ProviderPreset.HUGGINGFACE,
            ApiKeyProviderDetector.detect("hf_abcdefghijklmnopqrstuvwxyz123456")
        )
        assertEquals(
            ProviderPreset.NVIDIA,
            ApiKeyProviderDetector.detect("nvapi-abcdefghijklmnopqrstuvwxyz123456")
        )
    }

    @Test
    fun returnsNullForUnknownShortOrWhitespaceContainingValues() {
        assertNull(ApiKeyProviderDetector.detect(""))
        assertNull(ApiKeyProviderDetector.detect("sk-or-"))
        assertNull(ApiKeyProviderDetector.detect("sk-proj-openai-custom-key-123456"))
        assertNull(ApiKeyProviderDetector.detect("gsk_has space inside"))
    }
}
