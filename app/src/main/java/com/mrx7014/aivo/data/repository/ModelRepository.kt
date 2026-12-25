package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.data.VerifiedFreeModels
import com.mrx7014.aivo.data.local.dao.FavoriteModelDao
import com.mrx7014.aivo.data.local.entity.FavoriteModelEntity
import com.mrx7014.aivo.data.remote.OpenAiCompatibleClient
import com.mrx7014.aivo.data.remote.dto.RemoteModelDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelPricingDto
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.AiModel
import com.mrx7014.aivo.domain.model.ProviderPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pure DTO-to-domain mapper for /models responses.
 * Never labels a model free unless pricing is confirmed zero or it matches a verified free entry.
 */
object ModelMapper {
    fun favoriteKey(preset: ProviderPreset, modelId: String): String = "${preset.name}::${modelId.trim()}"

    fun isPricingZero(pricing: RemoteModelPricingDto?): Boolean {
        if (pricing == null) return false
        val prompt = pricing.prompt?.trim()?.toBigDecimalOrNull() ?: return false
        val completion = pricing.completion?.trim()?.toBigDecimalOrNull() ?: return false
        return prompt.compareTo(BigDecimal.ZERO) == 0 && completion.compareTo(BigDecimal.ZERO) == 0
    }

    fun supportsVision(dto: RemoteModelDto): Boolean {
        val arch = dto.architecture ?: return false
        if (arch.inputModalities.any { it.equals("image", ignoreCase = true) }) {
            return true
        }
        val modality = arch.modality ?: return false
        val inputPart = modality.substringBefore("->", modality)
        return inputPart.contains("image", ignoreCase = true)
    }

    fun supportsTools(dto: RemoteModelDto): Boolean =
        dto.supportedParameters.any {
            it.equals("tools", ignoreCase = true) || it.equals("tool_choice", ignoreCase = true)
        }

    fun supportsReasoning(dto: RemoteModelDto): Boolean =
        dto.supportedParameters.any {
            it.equals("reasoning", ignoreCase = true) || it.equals("include_reasoning", ignoreCase = true)
        }

    fun mapRemoteModel(
        dto: RemoteModelDto,
        preset: ProviderPreset,
        providerId: String?,
        favoriteKeys: Set<String>
    ): AiModel {
        val verified = VerifiedFreeModels.find(preset, dto.id)
        val hasLivePricing = dto.pricing != null
        val liveFree = hasLivePricing && isPricingZero(dto.pricing)

        val isFreeConfirmed: Boolean
        val verifiedDate: String?
        val freeTierNote: String?

        if (hasLivePricing) {
            // Trust live pricing directly: never label free if live API reports non-zero cost.
            isFreeConfirmed = liveFree
            verifiedDate = if (liveFree) "live" else null
            freeTierNote = if (liveFree) {
                verified?.freeTierNote ?: "Confirmed \$0 prompt & completion pricing from live /models."
            } else {
                null
            }
        } else if (verified != null) {
            isFreeConfirmed = true
            verifiedDate = verified.verifiedDate
            freeTierNote = verified.freeTierNote
        } else {
            isFreeConfirmed = false
            verifiedDate = null
            freeTierNote = null
        }

        val vision = supportsVision(dto) || (verified?.supportsVision == true)
        val tools = supportsTools(dto) || (verified?.supportsTools == true)
        val reasoning = supportsReasoning(dto) || (verified?.supportsReasoning == true)

        return AiModel(
            id = dto.id,
            displayName = dto.name?.takeIf { it.isNotBlank() } ?: verified?.displayName ?: dto.id,
            providerPreset = preset,
            providerId = providerId,
            contextLength = dto.contextLength ?: verified?.contextLength,
            supportsVision = vision,
            supportsTools = tools,
            supportsReasoning = reasoning,
            isFreeConfirmed = isFreeConfirmed,
            verifiedDate = verifiedDate,
            freeTierNote = freeTierNote,
            modelPageUrl = verified?.modelPageUrl ?: VerifiedFreeModels.modelPageUrl(preset, dto.id),
            isFavorite = favoriteKeys.contains(favoriteKey(preset, dto.id))
        )
    }
}

data class LiveOpenRouterCheck(
    val confirmedFreeIds: Set<String>,
    val totalLiveFreeCount: Int,
    val checkedAtMillis: Long,
    val latencyMs: Long
)

@Singleton
class ModelRepository @Inject constructor(
    private val apiClient: OpenAiCompatibleClient,
    private val favoriteModelDao: FavoriteModelDao,
    private val providerRepository: ProviderRepository,
    private val activityLog: ActivityLogStore
) {
    fun observeFavorites(): Flow<List<AiModel>> =
        favoriteModelDao.observeAll().map { entities ->
            entities.map { entity ->
                val preset = runCatching { ProviderPreset.valueOf(entity.providerPreset) }
                    .getOrDefault(ProviderPreset.CUSTOM)
                val verified = VerifiedFreeModels.find(preset, entity.modelId)
                AiModel(
                    id = entity.modelId,
                    displayName = entity.displayName,
                    providerPreset = preset,
                    contextLength = verified?.contextLength,
                    supportsVision = entity.supportsVision || (verified?.supportsVision == true),
                    supportsTools = verified?.supportsTools == true,
                    supportsReasoning = verified?.supportsReasoning == true,
                    isFreeConfirmed = entity.isFreeConfirmed,
                    verifiedDate = entity.verifiedDate,
                    freeTierNote = verified?.freeTierNote,
                    modelPageUrl = entity.modelPageUrl.ifBlank {
                        VerifiedFreeModels.modelPageUrl(preset, entity.modelId)
                    },
                    isFavorite = true
                )
            }
        }

    suspend fun toggleFavorite(model: AiModel) {
        if (model.isFavorite) {
            favoriteModelDao.delete(model.providerPreset.name, model.id)
        } else {
            favoriteModelDao.upsert(
                FavoriteModelEntity(
                    providerPreset = model.providerPreset.name,
                    modelId = model.id,
                    displayName = model.displayName,
                    modelPageUrl = model.modelPageUrl.ifBlank {
                        VerifiedFreeModels.modelPageUrl(model.providerPreset, model.id)
                    },
                    supportsVision = model.supportsVision,
                    isFreeConfirmed = model.isFreeConfirmed,
                    verifiedDate = model.verifiedDate,
                    addedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun fetchModelsForProvider(
        providerId: String,
        favoriteKeys: Set<String>
    ): Result<List<AiModel>> {
        val provider = providerRepository.getProviderWithSecret(providerId)
            ?: return Result.failure(IllegalStateException("Provider not found"))

        val baseUrl = provider.config.normalizedBaseUrl()
        activityLog.record(
            type = ActivityEventType.REQUEST,
            title = "GET $baseUrl/models",
            detail = "Fetching live catalog for ${provider.config.name}",
            knownSecrets = listOf(provider.apiKey)
        )

        val res = apiClient.fetchModels(baseUrl, provider.apiKey)
        return res.fold(
            onSuccess = { fetchResult ->
                activityLog.record(
                    type = ActivityEventType.RESPONSE,
                    title = "Loaded ${fetchResult.models.size} models (${provider.config.name})",
                    statusCode = fetchResult.httpStatus,
                    durationMs = fetchResult.latencyMs,
                    knownSecrets = listOf(provider.apiKey)
                )
                val mapped = fetchResult.models
                    .map { dto ->
                        ModelMapper.mapRemoteModel(
                            dto = dto,
                            preset = provider.config.preset,
                            providerId = provider.config.id,
                            favoriteKeys = favoriteKeys
                        )
                    }
                    .sortedWith(
                        compareByDescending<AiModel> { it.isFavorite }
                            .thenByDescending { it.isFreeConfirmed }
                            .thenBy { it.displayName.lowercase() }
                    )
                Result.success(mapped)
            },
            onFailure = { err ->
                activityLog.record(
                    type = ActivityEventType.ERROR,
                    title = "Failed to fetch models (${provider.config.name})",
                    detail = err.message.orEmpty(),
                    knownSecrets = listOf(provider.apiKey)
                )
                Result.failure(err)
            }
        )
    }

    /**
     * Queries OpenRouter's public /api/v1/models endpoint (no key required) to verify
     * which curated free models currently report $0 prompt and completion pricing.
     */
    suspend fun verifyOpenRouterFreeModelsLive(): Result<LiveOpenRouterCheck> {
        val baseUrl = ProviderPreset.OPENROUTER.defaultBaseUrl
        activityLog.record(
            type = ActivityEventType.REQUEST,
            title = "GET $baseUrl/models",
            detail = "Live free-pricing verification for OpenRouter"
        )
        return apiClient.fetchModels(baseUrl, apiKey = "").fold(
            onSuccess = { result ->
                val freeIds = result.models
                    .filter { ModelMapper.isPricingZero(it.pricing) }
                    .map { it.id }
                    .toSet()
                activityLog.record(
                    type = ActivityEventType.RESPONSE,
                    title = "Verified ${freeIds.size} live \$0 OpenRouter models",
                    statusCode = result.httpStatus,
                    durationMs = result.latencyMs
                )
                Result.success(
                    LiveOpenRouterCheck(
                        confirmedFreeIds = freeIds,
                        totalLiveFreeCount = freeIds.size,
                        checkedAtMillis = System.currentTimeMillis(),
                        latencyMs = result.latencyMs
                    )
                )
            },
            onFailure = { err ->
                activityLog.record(
                    type = ActivityEventType.ERROR,
                    title = "OpenRouter live check failed",
                    detail = err.message.orEmpty()
                )
                Result.failure(err)
            }
        )
    }

    fun isModelKnownVisionCapable(preset: ProviderPreset, modelId: String, liveModels: List<AiModel> = emptyList()): Boolean {
        val clean = modelId.trim()
        if (clean.isEmpty()) return false
        liveModels.firstOrNull { it.id.equals(clean, ignoreCase = true) }?.let { return it.supportsVision }
        VerifiedFreeModels.find(preset, clean)?.let { return it.supportsVision }
        val lower = clean.lowercase()
        return lower.contains("-vl") ||
            lower.contains("vision") ||
            lower.contains("omni") ||
            lower.startsWith("gemini-") ||
            lower.startsWith("models/gemini-") ||
            lower.contains("gemma-4") ||
            lower.contains("gpt-4o") ||
            lower.contains("claude-3") ||
            lower.contains("claude-4")
    }
}
