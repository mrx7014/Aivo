package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.remote.dto.RemoteModelArchitectureDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelPricingDto
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelMapperTest {

    @Test
    fun `isPricingZero requires both prompt and completion to be numeric zero`() {
        assertTrue(ModelMapper.isPricingZero(RemoteModelPricingDto("0", "0")))
        assertTrue(ModelMapper.isPricingZero(RemoteModelPricingDto("0.0", "0.0000")))
        assertFalse(ModelMapper.isPricingZero(RemoteModelPricingDto("0", "0.000001")))
        assertFalse(ModelMapper.isPricingZero(RemoteModelPricingDto("0.000001", "0")))
        assertFalse(ModelMapper.isPricingZero(RemoteModelPricingDto(null, "0")))
        assertFalse(ModelMapper.isPricingZero(RemoteModelPricingDto("free", "0")))
        assertFalse(ModelMapper.isPricingZero(null))
    }

    @Test
    fun `mapRemoteModel trusts live non-zero pricing over free suffix`() {
        val dto = RemoteModelDto(
            id = "particle-ai/particle-1:free",
            name = "Particle 1",
            pricing = RemoteModelPricingDto(prompt = "0.000001", completion = "0.000002")
        )
        val mapped = ModelMapper.mapRemoteModel(dto, ProviderPreset.OPENROUTER, "p1", emptySet())
        assertFalse(mapped.isFreeConfirmed)
        assertNull(mapped.verifiedDate)
    }

    @Test
    fun `mapRemoteModel marks OpenRouter zero-priced model free with capabilities`() {
        val dto = RemoteModelDto(
            id = "nvidia/nemotron-3.5-super-vl:free",
            name = "Nemotron VL",
            contextLength = 262144,
            pricing = RemoteModelPricingDto(prompt = "0", completion = "0"),
            architecture = RemoteModelArchitectureDto(
                modality = "text+image->text",
                inputModalities = listOf("text", "image")
            ),
            supportedParameters = listOf("tools", "reasoning")
        )
        val favKey = ModelMapper.favoriteKey(ProviderPreset.OPENROUTER, dto.id)
        val mapped = ModelMapper.mapRemoteModel(dto, ProviderPreset.OPENROUTER, "p1", setOf(favKey))
        assertTrue(mapped.isFreeConfirmed)
        assertEquals("live", mapped.verifiedDate)
        assertTrue(mapped.supportsVision)
        assertTrue(mapped.supportsTools)
        assertTrue(mapped.supportsReasoning)
        assertTrue(mapped.isFavorite)
        assertEquals("https://openrouter.ai/nvidia/nemotron-3.5-super-vl:free", mapped.modelPageUrl)
    }

    @Test
    fun `supportsVision checks input modalities and ignores image output only`() {
        val outputOnlyImage = RemoteModelDto(
            id = "img-gen",
            architecture = RemoteModelArchitectureDto(modality = "text->image")
        )
        assertFalse(ModelMapper.supportsVision(outputOnlyImage))

        val inputImage = RemoteModelDto(
            id = "vlm",
            architecture = RemoteModelArchitectureDto(modality = "text+image->text")
        )
        assertTrue(ModelMapper.supportsVision(inputImage))
    }

    @Test
    fun `mapRemoteModel matches Google models prefix against verified free list`() {
        val dto = RemoteModelDto(id = "models/gemini-helium")
        val mapped = ModelMapper.mapRemoteModel(dto, ProviderPreset.GOOGLE, "g1", emptySet())
        assertTrue(mapped.isFreeConfirmed)
        assertEquals(VerifiedFreeModels.VERIFIED_DATE, mapped.verifiedDate)
        assertTrue(mapped.supportsVision)
        assertEquals("https://aistudio.google.com/docs/models/gemini-helium", mapped.modelPageUrl)
    }

    @Test
    fun `mapRemoteModel never guesses free for unverified Groq model`() {
        val dto = RemoteModelDto(id = "llama-3.3-70b-versatile")
        val mapped = ModelMapper.mapRemoteModel(dto, ProviderPreset.GROQ, "q1", emptySet())
        assertFalse(mapped.isFreeConfirmed)
        assertNull(mapped.verifiedDate)
        assertEquals("https://console.groq.com/docs/model/llama-3.3-70b-versatile", mapped.modelPageUrl)
    }
}
