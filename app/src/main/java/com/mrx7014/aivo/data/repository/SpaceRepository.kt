package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.crypto.SecretCipher
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.ParsedSpaceLink
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.SpaceDao
import com.mrx7014.aivo.data.local.entity.SpaceEntity
import com.mrx7014.aivo.data.remote.HuggingFaceSpaceClient
import com.mrx7014.aivo.domain.model.GradioChatEndpointSpec
import com.mrx7014.aivo.domain.model.SpaceConfig
import com.mrx7014.aivo.domain.model.SpaceMetadataOutcome
import com.mrx7014.aivo.domain.model.SpaceMode
import com.mrx7014.aivo.domain.model.SpaceModeDetectionResult
import com.mrx7014.aivo.domain.model.SpaceSearchPage
import com.mrx7014.aivo.domain.model.SpaceWithSecret
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SpacePreviewInspection(
    val link: ParsedSpaceLink,
    val metadataOutcome: SpaceMetadataOutcome,
    val detection: SpaceModeDetectionResult?,
    val existingSpace: SpaceConfig?
)

@Singleton
class SpaceRepository @Inject constructor(
    private val spaceDao: SpaceDao,
    private val conversationDao: ConversationDao,
    private val spaceClient: HuggingFaceSpaceClient,
    private val secretCipher: SecretCipher,
    private val json: Json
) {
    fun observeSpaces(): Flow<List<SpaceConfig>> =
        spaceDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeOpenAiSpaces(): Flow<List<SpaceConfig>> =
        spaceDao.observeOpenAiSpaces().map { list -> list.map { it.toDomain() } }

    fun observeSpace(spaceId: String): Flow<SpaceConfig?> =
        spaceDao.observeById(spaceId).map { it?.toDomain() }

    suspend fun getAllSpaces(): List<SpaceConfig> =
        spaceDao.getAll().map { it.toDomain() }

    suspend fun getSpace(spaceId: String): SpaceConfig? =
        spaceDao.getById(spaceId)?.toDomain()

    suspend fun getSpaceWithSecret(spaceId: String): SpaceWithSecret? {
        val entity = spaceDao.getById(spaceId) ?: return null
        val apiKey = if (entity.encryptedApiKey.isNotBlank()) {
            secretCipher.decrypt(entity.encryptedApiKey)
        } else {
            ""
        }
        return SpaceWithSecret(config = entity.toDomain(), apiKey = apiKey)
    }

    suspend fun findDuplicate(repoId: String, directUrl: String): SpaceConfig? =
        spaceDao.findByRepoIdOrDirectUrl(repoId.trim(), directUrl.trim().trimEnd('/'))?.toDomain()

    suspend fun inspectSpaceForPreview(
        link: ParsedSpaceLink,
        perSpaceToken: String = ""
    ): SpacePreviewInspection {
        val metadataOutcome = spaceClient.fetchSpaceMetadata(link, spaceApiKey = perSpaceToken)
        return when (metadataOutcome) {
            is SpaceMetadataOutcome.Success -> {
                val meta = metadataOutcome.metadata
                val existing = findDuplicate(meta.repoId, meta.directUrl)
                val detection = spaceClient.detectSpaceMode(
                    directUrl = meta.directUrl,
                    runtimeStage = meta.runtimeStage,
                    sdk = meta.sdk,
                    spaceApiKey = perSpaceToken
                )
                SpacePreviewInspection(
                    link = link,
                    metadataOutcome = metadataOutcome,
                    detection = detection,
                    existingSpace = existing
                )
            }
            is SpaceMetadataOutcome.Failed -> {
                val existing = findDuplicate(link.repoId ?: "${link.subdomain}.hf.space", link.directUrl)
                SpacePreviewInspection(
                    link = link,
                    metadataOutcome = metadataOutcome,
                    detection = null,
                    existingSpace = existing
                )
            }
        }
    }

    suspend fun addSpace(
        repoId: String,
        directUrl: String,
        name: String,
        description: String,
        emoji: String,
        sdk: String,
        detection: SpaceModeDetectionResult,
        forceWebView: Boolean = false,
        perSpaceApiKey: String = ""
    ): SpaceConfig {
        val cleanDirectUrl = directUrl.trim().trimEnd('/')
        val cleanRepoId = repoId.trim().ifBlank { cleanDirectUrl.removePrefix("https://") }
        val cleanName = name.trim().ifBlank { HuggingFaceUrlParser.prettifySlug(cleanRepoId.substringAfterLast('/')) }
        val cleanDesc = description.trim().ifBlank { cleanName }
        val now = System.currentTimeMillis()
        val encryptedKey = perSpaceApiKey.trim().takeIf { it.isNotEmpty() }?.let { secretCipher.encrypt(it) }.orEmpty()

        val entity = SpaceEntity(
            id = "space-${UUID.randomUUID()}",
            repoId = cleanRepoId,
            directUrl = cleanDirectUrl,
            name = cleanName,
            description = cleanDesc,
            emoji = emoji.trim(),
            sdk = sdk.trim(),
            mode = detection.mode.name,
            userForcedWebView = forceWebView,
            gradioEndpoint = detection.gradioSpec?.endpointName,
            gradioApiPrefix = detection.gradioSpec?.apiPrefix,
            gradioInputSchemaJson = detection.gradioSpec?.let { json.encodeToString(it) },
            openaiModelId = detection.openaiModelId,
            encryptedApiKey = encryptedKey,
            pinned = false,
            supportsAttachments = detection.supportsAttachments,
            supportsThinking = detection.supportsThinking,
            supportsSearch = detection.supportsSearch,
            lastUrl = null,
            lastScrollY = 0,
            hasShownPrivacyNotice = false,
            createdAt = now,
            lastCheckedAt = now
        )
        spaceDao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun togglePin(spaceId: String) {
        val current = spaceDao.getById(spaceId) ?: return
        spaceDao.setPinned(spaceId, !current.pinned)
    }

    suspend fun updateDetails(spaceId: String, name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val cleanDesc = description.trim().ifBlank { cleanName }
        spaceDao.updateDetails(spaceId, cleanName, cleanDesc)
    }

    suspend fun setUserForcedWebView(spaceId: String, forced: Boolean) {
        spaceDao.setUserForcedWebView(spaceId, forced)
    }

    suspend fun updateWebViewState(spaceId: String, lastUrl: String?, lastScrollY: Int) {
        spaceDao.updateWebViewState(spaceId, lastUrl, lastScrollY)
    }

    suspend fun markPrivacyNoticeShown(spaceId: String) {
        spaceDao.markPrivacyNoticeShown(spaceId)
    }

    suspend fun setPerSpaceApiKey(spaceId: String, rawApiKey: String) {
        val encrypted = rawApiKey.trim().takeIf { it.isNotEmpty() }?.let { secretCipher.encrypt(it) }.orEmpty()
        spaceDao.updateEncryptedApiKey(spaceId, encrypted)
    }

    suspend fun refreshInfo(spaceId: String): Result<SpaceConfig> {
        val existing = getSpaceWithSecret(spaceId) ?: return Result.failure(IllegalArgumentException("Space not found"))
        val link = HuggingFaceUrlParser.parseSpaceLink(existing.config.repoId)
            ?: HuggingFaceUrlParser.parseSpaceLink(existing.config.directUrl)
            ?: return Result.failure(IllegalArgumentException("Invalid Space URL"))
        return when (val out = spaceClient.fetchSpaceMetadata(link, spaceApiKey = existing.apiKey)) {
            is SpaceMetadataOutcome.Success -> {
                val m = out.metadata
                val currentEntity = spaceDao.getById(spaceId) ?: return Result.failure(IllegalStateException("Space deleted"))
                val updated = currentEntity.copy(
                    repoId = m.repoId,
                    directUrl = m.directUrl,
                    emoji = m.emoji.ifBlank { currentEntity.emoji },
                    sdk = m.sdk.ifBlank { currentEntity.sdk },
                    lastCheckedAt = System.currentTimeMillis()
                )
                spaceDao.upsert(updated)
                Result.success(updated.toDomain())
            }
            is SpaceMetadataOutcome.Failed -> Result.failure(IllegalStateException(out.message))
        }
    }

    suspend fun redetectMode(spaceId: String): Result<SpaceModeDetectionResult> {
        val existing = getSpaceWithSecret(spaceId) ?: return Result.failure(IllegalArgumentException("Space not found"))
        val entity = spaceDao.getById(spaceId) ?: return Result.failure(IllegalArgumentException("Space not found"))

        // Refresh runtime stage first if repoId is known
        var runtimeStage: String? = null
        var directUrl = entity.directUrl
        var sdk = entity.sdk
        HuggingFaceUrlParser.parseSpaceLink(entity.repoId)?.let { link ->
            val meta = spaceClient.fetchSpaceMetadata(link, existing.apiKey)
            if (meta is SpaceMetadataOutcome.Success) {
                runtimeStage = meta.metadata.runtimeStage
                directUrl = meta.metadata.directUrl
                sdk = meta.metadata.sdk.ifBlank { sdk }
            }
        }

        val detection = spaceClient.detectSpaceMode(
            directUrl = directUrl,
            runtimeStage = runtimeStage,
            sdk = sdk,
            spaceApiKey = existing.apiKey
        )
        val now = System.currentTimeMillis()
        val updated = entity.copy(
            directUrl = directUrl,
            sdk = sdk,
            mode = detection.mode.name,
            userForcedWebView = false,
            gradioEndpoint = detection.gradioSpec?.endpointName,
            gradioApiPrefix = detection.gradioSpec?.apiPrefix,
            gradioInputSchemaJson = detection.gradioSpec?.let { json.encodeToString(it) },
            openaiModelId = detection.openaiModelId,
            supportsAttachments = detection.supportsAttachments,
            supportsThinking = detection.supportsThinking,
            supportsSearch = detection.supportsSearch,
            lastCheckedAt = now
        )
        spaceDao.upsert(updated)
        return Result.success(detection)
    }

    suspend fun deleteSpace(spaceId: String, deleteHistory: Boolean) {
        if (deleteHistory) {
            conversationDao.deleteBySpaceId(spaceId)
        }
        spaceDao.deleteById(spaceId)
    }

    suspend fun searchHubSpaces(
        query: String,
        page: Int = 0,
        pageSize: Int = 20,
        useSemantic: Boolean = true
    ): Result<SpaceSearchPage> = spaceClient.searchSpaces(
        query = query,
        page = page,
        pageSize = pageSize,
        useSemantic = useSemantic
    )

    private fun SpaceEntity.toDomain(): SpaceConfig = SpaceConfig(
        id = id,
        repoId = repoId,
        directUrl = directUrl,
        name = name,
        description = description,
        emoji = emoji,
        sdk = sdk,
        mode = runCatching { SpaceMode.valueOf(mode) }.getOrDefault(SpaceMode.WEBVIEW),
        userForcedWebView = userForcedWebView,
        gradioEndpoint = gradioEndpoint,
        gradioApiPrefix = gradioApiPrefix,
        gradioSpec = gradioInputSchemaJson?.takeIf { it.isNotBlank() }?.let {
            runCatching { json.decodeFromString<GradioChatEndpointSpec>(it) }.getOrNull()
        },
        openaiModelId = openaiModelId,
        hasApiKey = encryptedApiKey.isNotEmpty(),
        pinned = pinned,
        supportsAttachments = supportsAttachments,
        supportsThinking = supportsThinking,
        supportsSearch = supportsSearch,
        lastUrl = lastUrl,
        lastScrollY = lastScrollY,
        hasShownPrivacyNotice = hasShownPrivacyNotice,
        createdAt = createdAt,
        lastCheckedAt = lastCheckedAt
    )
}
