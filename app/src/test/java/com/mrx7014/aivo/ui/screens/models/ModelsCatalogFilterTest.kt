package com.mrx7014.aivo.ui.screens.models

import com.mrx7014.aivo.data.remote.dto.RemoteModelDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelPricingDto
import com.mrx7014.aivo.data.repository.ModelMapper
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ModelPricingTier
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsCatalogFilterTest {

    @Test
    fun unknownPricingIsNeverGuessedAsFreeAndOnlyAppearsUnderAll() {
        val unknownDto = RemoteModelDto(
            id = "custom/mystery-model",
            name = "Mystery Model",
            pricing = null
        )
        val paidDto = RemoteModelDto(
            id = "openai/gpt-5",
            name = "GPT-5",
            pricing = RemoteModelPricingDto(prompt = "0.0000025", completion = "0.000010")
        )
        val freeDto = RemoteModelDto(
            id = "meta/llama-free:free",
            name = "Llama Free",
            pricing = RemoteModelPricingDto(prompt = "0", completion = "0")
        )

        val unknownModel = ModelMapper.mapRemoteModel(unknownDto, ProviderPreset.CUSTOM, "p1", emptySet())
        val paidModel = ModelMapper.mapRemoteModel(paidDto, ProviderPreset.OPENROUTER, "p2", emptySet())
        val freeModel = ModelMapper.mapRemoteModel(freeDto, ProviderPreset.OPENROUTER, "p2", emptySet())

        assertEquals(ModelPricingTier.UNKNOWN, unknownModel.pricingTier)
        assertFalse(unknownModel.isFreeConfirmed)
        assertNull(unknownModel.pricingSummary)

        assertEquals(ModelPricingTier.PAID, paidModel.pricingTier)
        assertFalse(paidModel.isFreeConfirmed)
        assertTrue(paidModel.pricingSummary?.contains("$2.50") == true)

        assertEquals(ModelPricingTier.FREE, freeModel.pricingTier)
        assertTrue(freeModel.isFreeConfirmed)

        val live = mapOf("p" to listOf(unknownModel, paidModel, freeModel))

        val all = ModelsCatalogFilter.mergeAndFilter(emptyList(), live, emptySet(), ModelsPriceFilter.ALL, "")
        val freeOnly = ModelsCatalogFilter.mergeAndFilter(emptyList(), live, emptySet(), ModelsPriceFilter.FREE, "")
        val paidOnly = ModelsCatalogFilter.mergeAndFilter(emptyList(), live, emptySet(), ModelsPriceFilter.PAID, "")

        assertEquals(3, all.size)
        assertEquals(listOf("meta/llama-free:free"), freeOnly.map { it.id })
        assertEquals(listOf("openai/gpt-5"), paidOnly.map { it.id })
    }

    @Test
    fun livePaidPricingOverridesCuratedFreeEntry() {
        val curated = com.mrx7014.aivo.data.VerifiedFreeModels.ALL.take(1)
        val first = curated.first()
        val liveNowPaid = AiModel(
            id = first.id,
            displayName = first.displayName,
            providerPreset = first.providerPreset,
            providerId = "prov-1",
            isFreeConfirmed = false,
            pricingTier = ModelPricingTier.PAID,
            pricingSummary = "$0.50 / $1.50 per 1M"
        )

        val freeOnly = ModelsCatalogFilter.mergeAndFilter(
            verified = curated,
            liveByProvider = mapOf("prov-1" to listOf(liveNowPaid)),
            favoriteKeys = emptySet(),
            priceFilter = ModelsPriceFilter.FREE,
            query = ""
        )
        val paidOnly = ModelsCatalogFilter.mergeAndFilter(
            verified = curated,
            liveByProvider = mapOf("prov-1" to listOf(liveNowPaid)),
            favoriteKeys = emptySet(),
            priceFilter = ModelsPriceFilter.PAID,
            query = ""
        )

        assertTrue(freeOnly.isEmpty())
        assertEquals(1, paidOnly.size)
        assertEquals(ModelPricingTier.PAID, paidOnly.first().pricingTier)
    }
}
