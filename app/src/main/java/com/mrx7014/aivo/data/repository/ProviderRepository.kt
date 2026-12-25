package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.crypto.SecretCipher
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.local.dao.ProviderDao
import com.mrx7014.aivo.data.local.entity.ProviderEntity
import com.mrx7014.aivo.data.remote.HealthCheckResult
import com.mrx7014.aivo.data.remote.OpenAiCompatibleClient
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.ProviderWithSecret
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderRepository @Inject constructor(
    private val providerDao: ProviderDao,
    private val secretCipher: SecretCipher,
    private val apiClient: OpenAiCompatibleClient,
    private val preferences: AppPreferences,
    private val activityLog: ActivityLogStore
) {
    fun observeProviders(): Flow<List<ProviderConfig>> =
        providerDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAllProviders(): List<ProviderConfig> =
        providerDao.getAll().map { it.toDomain() }

    suspend fun getProviderWithSecret(id: String): ProviderWithSecret? {
        val entity = providerDao.getById(id) ?: return null
        return ProviderWithSecret(
            config = entity.toDomain(),
            apiKey = secretCipher.decrypt(entity.encryptedApiKey)
        )
    }

    suspend fun saveProvider(
        id: String? = null,
        name: String,
        preset: ProviderPreset,
        baseUrl: String,
        newApiKey: String?,
        defaultModel: String,
        fallbackEnabled: Boolean,
        priority: Int,
        setAsActive: Boolean = false
    ): ProviderConfig {
        val existing = id?.let { providerDao.getById(it) }
        val resolvedId = existing?.id ?: UUID.randomUUID().toString()
        val encryptedKey = when {
            newApiKey == null -> existing?.encryptedApiKey.orEmpty()
            newApiKey.isBlank() -> ""
            else -> secretCipher.encrypt(newApiKey.trim())
        }

        val entity = ProviderEntity(
            id = resolvedId,
            name = name.trim().ifBlank { preset.displayName },
            preset = preset.name,
            baseUrl = baseUrl.trim().trimEnd('/'),
            encryptedApiKey = encryptedKey,
            defaultModel = defaultModel.trim(),
            fallbackEnabled = fallbackEnabled,
            priority = priority,
            healthStatus = existing?.healthStatus ?: HealthStatus.UNKNOWN.name,
            lastLatencyMs = existing?.lastLatencyMs,
            lastHttpStatus = existing?.lastHttpStatus,
            lastError = existing?.lastError,
            lastCheckedAt = existing?.lastCheckedAt
        )
        providerDao.upsert(entity)

        val currentActive = preferences.settingsFlow.first().activeProviderId
        if (setAsActive || currentActive == null) {
            preferences.setActiveProviderId(resolvedId)
        }
        return entity.toDomain()
    }

    suspend fun updateDefaultModel(providerId: String, modelId: String) {
        val existing = providerDao.getById(providerId) ?: return
        providerDao.upsert(existing.copy(defaultModel = modelId.trim()))
    }

    suspend fun deleteProvider(id: String) {
        providerDao.deleteById(id)
        val settings = preferences.settingsFlow.first()
        if (settings.activeProviderId == id) {
            val remaining = providerDao.getAll().firstOrNull()
            preferences.setActiveProviderId(remaining?.id)
        }
    }

    suspend fun setActiveProvider(id: String) {
        preferences.setActiveProviderId(id)
    }

    suspend fun checkHealth(providerId: String): HealthCheckResult {
        val withSecret = getProviderWithSecret(providerId)
            ?: return HealthCheckResult(
                status = HealthStatus.ERROR,
                httpStatus = null,
                latencyMs = 0L,
                errorMessage = "Provider not found"
            )

        activityLog.record(
            type = ActivityEventType.REQUEST,
            title = "GET ${withSecret.config.normalizedBaseUrl()}/models",
            detail = "Health check for ${withSecret.config.name}"
        )

        val result = apiClient.checkHealth(withSecret.config.normalizedBaseUrl(), withSecret.apiKey)
        providerDao.updateHealth(
            id = providerId,
            status = result.status.name,
            latencyMs = result.latencyMs,
            httpStatus = result.httpStatus,
            error = result.errorMessage,
            checkedAt = System.currentTimeMillis()
        )

        activityLog.record(
            type = if (result.status == HealthStatus.ERROR) ActivityEventType.ERROR else ActivityEventType.RESPONSE,
            title = "Health ${withSecret.config.name}: ${result.status.name}",
            statusCode = result.httpStatus,
            durationMs = result.latencyMs,
            detail = result.errorMessage ?: result.modelCount?.let { "$it models reported" }.orEmpty(),
            knownSecrets = listOf(withSecret.apiKey)
        )
        return result
    }

    suspend fun updateHealthFromChat(
        providerId: String,
        status: HealthStatus,
        latencyMs: Long?,
        httpStatus: Int?,
        error: String?
    ) {
        providerDao.updateHealth(
            id = providerId,
            status = status.name,
            latencyMs = latencyMs,
            httpStatus = httpStatus,
            error = error,
            checkedAt = System.currentTimeMillis()
        )
    }

    /**
     * Builds an ordered execution chain starting with the requested primary provider+model,
     * followed by fallback-enabled providers sorted by health and user priority.
     */
    suspend fun buildFallbackChain(
        primaryProviderId: String?,
        requestedModelId: String?
    ): List<Pair<ProviderWithSecret, String>> {
        val allEntities = providerDao.getAll()
        if (allEntities.isEmpty()) return emptyList()

        val activeId = primaryProviderId ?: preferences.settingsFlow.first().activeProviderId
        val primaryEntity = allEntities.firstOrNull { it.id == activeId } ?: allEntities.first()

        val chain = mutableListOf<Pair<ProviderWithSecret, String>>()
        val primarySecret = ProviderWithSecret(
            config = primaryEntity.toDomain(),
            apiKey = secretCipher.decrypt(primaryEntity.encryptedApiKey)
        )
        val primaryModel = requestedModelId?.takeIf { it.isNotBlank() }
            ?: primarySecret.config.defaultModel.ifBlank { primarySecret.config.preset.suggestedDefaultModel }
        if (primaryModel.isNotBlank()) {
            chain.add(primarySecret to primaryModel)
        }

        val fallbacks = allEntities
            .filter { it.id != primaryEntity.id && it.fallbackEnabled && it.defaultModel.isNotBlank() }
            .sortedWith(
                compareBy<ProviderEntity> { healthRank(it.healthStatus) }
                    .thenBy { it.priority }
                    .thenBy { it.name }
            )

        for (fb in fallbacks) {
            val secret = ProviderWithSecret(
                config = fb.toDomain(),
                apiKey = secretCipher.decrypt(fb.encryptedApiKey)
            )
            chain.add(secret to fb.defaultModel)
        }
        return chain
    }

    private fun healthRank(status: String): Int = when (runCatching { HealthStatus.valueOf(status) }.getOrNull()) {
        HealthStatus.HEALTHY -> 0
        HealthStatus.UNKNOWN -> 1
        HealthStatus.DEGRADED -> 2
        HealthStatus.ERROR -> 3
        null -> 1
    }

    private fun ProviderEntity.toDomain(): ProviderConfig = ProviderConfig(
        id = id,
        name = name,
        preset = runCatching { ProviderPreset.valueOf(preset) }.getOrDefault(ProviderPreset.CUSTOM),
        baseUrl = baseUrl,
        defaultModel = defaultModel,
        hasApiKey = encryptedApiKey.isNotEmpty(),
        fallbackEnabled = fallbackEnabled,
        priority = priority,
        healthStatus = runCatching { HealthStatus.valueOf(healthStatus) }.getOrDefault(HealthStatus.UNKNOWN),
        lastLatencyMs = lastLatencyMs,
        lastHttpStatus = lastHttpStatus,
        lastError = lastError,
        lastCheckedAt = lastCheckedAt
    )
}
