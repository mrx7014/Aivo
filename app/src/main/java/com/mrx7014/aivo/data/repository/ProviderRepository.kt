package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.crypto.SecretCipher
import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.data.local.dao.ProviderDao
import com.mrx7014.aivo.data.local.entity.ProviderEntity
import com.mrx7014.aivo.data.remote.HealthCheckResult
import com.mrx7014.aivo.data.remote.OpenAiCompatibleClient
import com.mrx7014.aivo.domain.model.ActivityEventType
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.NamedApiKey
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.ProviderWithSecret
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class StoredNamedApiKey(
    val id: String,
    val label: String,
    val encryptedKey: String,
    val isActive: Boolean = false,
    val createdAt: Long = 0L
)

@Singleton
class ProviderRepository @Inject constructor(
    private val providerDao: ProviderDao,
    private val secretCipher: SecretCipher,
    private val apiClient: OpenAiCompatibleClient,
    private val preferences: AppPreferences,
    private val activityLog: ActivityLogStore
) {
    private val keyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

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
        val existingKeys = decodeStoredKeys(existing?.namedApiKeysJson.orEmpty())
        val updatedKeysJson = if (newApiKey != null && newApiKey.isNotBlank() && existingKeys.isNotEmpty()) {
            // Keep active named key synced if user edited the primary key field directly
            val updated = existingKeys.map { k ->
                if (k.isActive) k.copy(encryptedKey = encryptedKey) else k
            }
            encodeStoredKeys(updated)
        } else {
            existing?.namedApiKeysJson ?: "[]"
        }

        val entity = ProviderEntity(
            id = resolvedId,
            name = name.trim().ifBlank { preset.displayName },
            preset = preset.name,
            baseUrl = baseUrl.trim().trimEnd('/'),
            encryptedApiKey = encryptedKey,
            namedApiKeysJson = updatedKeysJson,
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

    /**
     * Adds an encrypted named API key for [providerId].
     * Never rotates automatically; if [makeActive] is true, switches immediately on user action.
     */
    suspend fun addNamedApiKey(
        providerId: String,
        label: String,
        rawApiKey: String,
        makeActive: Boolean = true
    ): ProviderConfig? {
        val existing = providerDao.getById(providerId) ?: return null
        val cleanKey = rawApiKey.trim()
        if (cleanKey.isEmpty()) return existing.toDomain()
        val cleanLabel = label.trim().ifBlank { "Key" }
        val encrypted = secretCipher.encrypt(cleanKey)
        val now = System.currentTimeMillis()

        val currentList = decodeStoredKeys(existing.namedApiKeysJson).toMutableList()
        // Migrate existing unnamed primary key into the named list on first named-key addition
        if (currentList.isEmpty() && existing.encryptedApiKey.isNotBlank()) {
            currentList.add(
                StoredNamedApiKey(
                    id = "default-${UUID.randomUUID().toString().take(8)}",
                    label = "Primary",
                    encryptedKey = existing.encryptedApiKey,
                    isActive = !makeActive,
                    createdAt = now - 1L
                )
            )
        }
        val newEntry = StoredNamedApiKey(
            id = "key-${UUID.randomUUID().toString().take(12)}",
            label = cleanLabel,
            encryptedKey = encrypted,
            isActive = makeActive || currentList.isEmpty(),
            createdAt = now
        )
        val updated = if (newEntry.isActive) {
            currentList.map { it.copy(isActive = false) } + newEntry
        } else {
            currentList + newEntry
        }
        val activeEncrypted = updated.firstOrNull { it.isActive }?.encryptedKey ?: existing.encryptedApiKey
        providerDao.updateApiKeys(providerId, activeEncrypted, encodeStoredKeys(updated))
        return providerDao.getById(providerId)?.toDomain()
    }

    /**
     * Manually switches the active API key for [providerId]. Keys are NEVER rotated automatically.
     */
    suspend fun switchActiveApiKey(providerId: String, keyId: String): ProviderConfig? {
        val existing = providerDao.getById(providerId) ?: return null
        val currentList = decodeStoredKeys(existing.namedApiKeysJson)
        val target = currentList.firstOrNull { it.id == keyId } ?: return existing.toDomain()
        val updated = currentList.map { it.copy(isActive = it.id == keyId) }
        providerDao.updateApiKeys(providerId, target.encryptedKey, encodeStoredKeys(updated))
        return providerDao.getById(providerId)?.toDomain()
    }

    suspend fun deleteNamedApiKey(providerId: String, keyId: String): ProviderConfig? {
        val existing = providerDao.getById(providerId) ?: return null
        val remaining = decodeStoredKeys(existing.namedApiKeysJson).filterNot { it.id == keyId }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
            remaining.mapIndexed { idx, item -> item.copy(isActive = idx == 0) }
        } else {
            remaining
        }
        val activeEncrypted = normalized.firstOrNull { it.isActive }?.encryptedKey ?: ""
        providerDao.updateApiKeys(providerId, activeEncrypted, encodeStoredKeys(normalized))
        return providerDao.getById(providerId)?.toDomain()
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

    private fun decodeStoredKeys(rawJson: String): List<StoredNamedApiKey> =
        if (rawJson.isBlank()) emptyList()
        else runCatching { keyJson.decodeFromString<List<StoredNamedApiKey>>(rawJson) }.getOrDefault(emptyList())

    private fun encodeStoredKeys(keys: List<StoredNamedApiKey>): String =
        if (keys.isEmpty()) "[]" else keyJson.encodeToString(keys)

    private fun ProviderEntity.toDomain(): ProviderConfig = ProviderConfig(
        id = id,
        name = name,
        preset = runCatching { ProviderPreset.valueOf(preset) }.getOrDefault(ProviderPreset.CUSTOM),
        baseUrl = baseUrl,
        defaultModel = defaultModel,
        hasApiKey = encryptedApiKey.isNotEmpty(),
        namedApiKeys = decodeStoredKeys(namedApiKeysJson).map { stored ->
            NamedApiKey(
                id = stored.id,
                label = stored.label,
                isActive = stored.isActive,
                createdAt = stored.createdAt
            )
        },
        fallbackEnabled = fallbackEnabled,
        priority = priority,
        healthStatus = runCatching { HealthStatus.valueOf(healthStatus) }.getOrDefault(HealthStatus.UNKNOWN),
        lastLatencyMs = lastLatencyMs,
        lastHttpStatus = lastHttpStatus,
        lastError = lastError,
        lastCheckedAt = lastCheckedAt
    )
}
