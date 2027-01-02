package com.mrx7014.aivo.domain.model

enum class ModelUseCase {
    GENERAL,
    CODING,
    REASONING,
    VISION,
    FAST
}

enum class ModelPricingTier {
    FREE,
    PAID,
    UNKNOWN
}

data class AiModel(
    val id: String,
    val displayName: String,
    val providerPreset: ProviderPreset,
    val providerId: String? = null,
    val contextLength: Int? = null,
    val supportsVision: Boolean = false,
    val supportsTools: Boolean = false,
    val supportsReasoning: Boolean = false,
    val isFreeConfirmed: Boolean = false,
    val pricingTier: ModelPricingTier = if (isFreeConfirmed) ModelPricingTier.FREE else ModelPricingTier.UNKNOWN,
    val pricingSummary: String? = null,
    val verifiedDate: String? = null,
    val freeTierNote: String? = null,
    val modelPageUrl: String = "",
    val isFavorite: Boolean = false
)

data class VerifiedFreeModel(
    val id: String,
    val displayName: String,
    val providerPreset: ProviderPreset,
    val useCases: Set<ModelUseCase>,
    val contextLength: Int?,
    val supportsVision: Boolean,
    val supportsTools: Boolean,
    val supportsReasoning: Boolean,
    val verifiedDate: String,
    val freeTierNote: String,
    val verificationSource: String,
    val modelPageUrl: String
)

data class MemoryEntry(
    val id: String,
    val content: String,
    val category: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)
