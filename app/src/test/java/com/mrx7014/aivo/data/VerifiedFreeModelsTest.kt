package com.mrx7014.aivo.data

import com.mrx7014.aivo.domain.model.ModelUseCase
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifiedFreeModelsTest {

    @Test
    fun `every curated free model has valid metadata and source links`() {
        assertTrue(VerifiedFreeModels.ALL.isNotEmpty())
        for (model in VerifiedFreeModels.ALL) {
            assertTrue("Model id blank", model.id.isNotBlank())
            assertTrue("Display name blank for ${model.id}", model.displayName.isNotBlank())
            assertTrue("Use cases empty for ${model.id}", model.useCases.isNotEmpty())
            assertTrue("Verified date missing for ${model.id}", model.verifiedDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
            assertTrue("Free tier note blank for ${model.id}", model.freeTierNote.isNotBlank())
            assertTrue("Source URL invalid for ${model.id}", model.verificationSource.startsWith("https://"))
            assertTrue("Model page URL invalid for ${model.id}", model.modelPageUrl.startsWith("https://"))
        }
    }

    @Test
    fun `all five use cases and four major presets are covered`() {
        val coveredUseCases = VerifiedFreeModels.ALL.flatMap { it.useCases }.toSet()
        for (uc in ModelUseCase.entries) {
            assertTrue("Missing use case $uc", uc in coveredUseCases)
        }
        val coveredPresets = VerifiedFreeModels.ALL.map { it.providerPreset }.toSet()
        assertTrue(ProviderPreset.OPENROUTER in coveredPresets)
        assertTrue(ProviderPreset.GOOGLE in coveredPresets)
        assertTrue(ProviderPreset.GROQ in coveredPresets)
        assertTrue(ProviderPreset.NVIDIA in coveredPresets)
    }

    @Test
    fun `nvidia models clearly disclose trial tier and no paid-only models are listed`() {
        val nvidiaModels = VerifiedFreeModels.ALL.filter { it.providerPreset == ProviderPreset.NVIDIA }
        assertTrue(nvidiaModels.isNotEmpty())
        nvidiaModels.forEach { m ->
            assertTrue(
                "NVIDIA model ${m.id} must disclose trial tier",
                m.freeTierNote.contains("trial", ignoreCase = true)
            )
        }

        val ids = VerifiedFreeModels.ALL.map { it.id }.toSet()
        assertFalse("gemini-4-carbon" in ids)
        assertFalse("gemini-4-neon" in ids)
        assertFalse("llama-3.3-70b-versatile" in ids)
    }
}
