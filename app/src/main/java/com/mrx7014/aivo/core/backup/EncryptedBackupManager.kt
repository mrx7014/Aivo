package com.mrx7014.aivo.core.backup

import com.mrx7014.aivo.core.preferences.AppPreferences
import com.mrx7014.aivo.core.preferences.PromptTemplate
import com.mrx7014.aivo.data.local.dao.ArenaVoteDao
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.FolderDao
import com.mrx7014.aivo.data.local.dao.MemoryDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.dao.PersonaDao
import com.mrx7014.aivo.data.local.dao.SavedBookmarkDao
import com.mrx7014.aivo.data.local.dao.SpaceDao
import com.mrx7014.aivo.data.local.dao.UsageDao
import com.mrx7014.aivo.data.local.entity.ArenaVoteEntity
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.FolderEntity
import com.mrx7014.aivo.data.local.entity.MemoryEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import com.mrx7014.aivo.data.local.entity.PersonaEntity
import com.mrx7014.aivo.data.local.entity.SavedBookmarkEntity
import com.mrx7014.aivo.data.local.entity.SpaceEntity
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.local.entity.UsageRecordEntity
import com.mrx7014.aivo.data.remote.GeminiGroundingSessionCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupFolderDto(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF00A896L,
    val isUncensored: Boolean = false,
    val systemPrompt: String = "",
    val defaultProviderId: String? = null,
    val defaultModelId: String? = null,
    val createdAt: Long
)

@Serializable
data class BackupSpaceDto(
    val id: String,
    val repoId: String,
    val directUrl: String,
    val name: String,
    val description: String,
    val emoji: String = "",
    val sdk: String = "",
    val mode: String = "WEBVIEW",
    val userForcedWebView: Boolean = false,
    val gradioEndpoint: String? = null,
    val gradioApiPrefix: String? = null,
    val gradioInputSchemaJson: String? = null,
    val openaiModelId: String? = null,
    val pinned: Boolean = false,
    val supportsAttachments: Boolean = false,
    val supportsThinking: Boolean = false,
    val supportsSearch: Boolean = false,
    val createdAt: Long,
    val lastCheckedAt: Long? = null
)

@Serializable
data class BackupArenaVoteDto(
    val roundKey: String,
    val leftProviderId: String,
    val leftProviderName: String,
    val leftModelId: String,
    val rightProviderId: String,
    val rightProviderName: String,
    val rightModelId: String,
    val choice: String,
    val leftLatencyMs: Long? = null,
    val rightLatencyMs: Long? = null,
    val leftTokensPerSecond: Float? = null,
    val rightTokensPerSecond: Float? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupConversationDto(
    val id: String,
    val title: String,
    val providerId: String? = null,
    val modelId: String? = null,
    val personaId: String? = null,
    val folderId: String? = null,
    val isPinned: Boolean = false,
    val isUncensored: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessagePreview: String = "",
    val lastModelProviderName: String? = null,
    val conversationType: String = "API",
    val spaceId: String? = null
)

@Serializable
data class BackupMessageDto(
    val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val reasoning: String? = null,
    val providerName: String? = null,
    val modelId: String? = null,
    val latencyMs: Long? = null,
    val tokenCount: Int? = null,
    val tokensPerSecond: Float? = null,
    val branchGroupId: String? = null,
    val branchIndex: Int = 0,
    val isSelectedBranch: Boolean = true,
    val attachmentsJson: String = "[]",
    val toolCallsJson: String = "[]",
    val termuxProposalsJson: String = "[]",
    val memoryProposalsJson: String = "[]",
    val searchSourcesJson: String = "[]",
    val fallbackNoticeJson: String? = null,
    val isGeminiGrounded: Boolean = false,
    val groundingExpiresAt: Long? = null,
    val isInterrupted: Boolean = false,
    val isTruncated: Boolean = false,
    val isPendingOffline: Boolean = false,
    val isPinned: Boolean = false,
    val isError: Boolean = false,
    val createdAt: Long
)

@Serializable
data class BackupMemoryDto(
    val id: String,
    val content: String,
    val category: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupUsageRecordDto(
    val dateKey: String,
    val providerId: String,
    val modelId: String,
    val providerName: String,
    val requestCount: Int = 0,
    val reportedRequestCount: Int = 0,
    val estimatedRequestCount: Int = 0,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val estimatedInputTokens: Long = 0L,
    val estimatedOutputTokens: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class BackupUsageLimitDto(
    val providerId: String,
    val providerName: String,
    val userDailyRequestLimit: Int? = null,
    val userDailyTokenLimit: Long? = null
)

@Serializable
data class BackupBookmarkDto(
    val id: String,
    val conversationId: String,
    val conversationTitle: String,
    val messageId: String,
    val kind: String,
    val title: String,
    val content: String,
    val codeLanguage: String = "",
    val modelId: String? = null,
    val providerName: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class BackupPersonaDto(
    val id: String,
    val name: String,
    val avatar: String = "✦",
    val identity: String = "",
    val userInfo: String = "",
    val abilities: String = "",
    val allowedToolsCsv: String = "",
    val temperature: Float = 0.7f,
    val isDefault: Boolean = false,
    val preferredProviderId: String? = null,
    val preferredModelId: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class AivoBackupPayload(
    val formatVersion: Int = 6,
    val exportedAt: Long = System.currentTimeMillis(),
    val folders: List<BackupFolderDto> = emptyList(),
    val spaces: List<BackupSpaceDto> = emptyList(),
    val arenaVotes: List<BackupArenaVoteDto> = emptyList(),
    val conversations: List<BackupConversationDto> = emptyList(),
    val messages: List<BackupMessageDto> = emptyList(),
    val memories: List<BackupMemoryDto> = emptyList(),
    val customPromptTemplates: List<PromptTemplate> = emptyList(),
    val usageRecords: List<BackupUsageRecordDto> = emptyList(),
    val usageLimits: List<BackupUsageLimitDto> = emptyList(),
    val savedBookmarks: List<BackupBookmarkDto> = emptyList(),
    val personas: List<BackupPersonaDto> = emptyList()
)

data class BackupImportSummary(
    val foldersCount: Int,
    val conversationsCount: Int,
    val messagesCount: Int,
    val memoriesCount: Int,
    val templatesCount: Int,
    val spacesCount: Int = 0,
    val arenaVotesCount: Int = 0,
    val usageRecordsCount: Int = 0,
    val bookmarksCount: Int = 0,
    val personasCount: Int = 0
)

/**
 * Pure JVM PBKDF2-SHA256 + AES-256-GCM authenticated encryption for `.aivo-backup` archives.
 * Header format: "AIVO" (4 bytes) | version (1 byte = 1) | salt (16 bytes) | iv (12 bytes) | ciphertext+tag
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf('A'.code.toByte(), 'I'.code.toByte(), 'V'.code.toByte(), 'O'.code.toByte())
    private const val VERSION: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encrypt(plaintextUtf8: String, passphrase: String): ByteArray {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val ciphertext = cipher.doFinal(plaintextUtf8.toByteArray(Charsets.UTF_8))

        val out = ByteArrayOutputStream(MAGIC.size + 1 + SALT_LEN + IV_LEN + ciphertext.size)
        out.write(MAGIC)
        out.write(VERSION.toInt())
        out.write(salt)
        out.write(iv)
        out.write(ciphertext)
        return out.toByteArray()
    }

    fun decrypt(archiveBytes: ByteArray, passphrase: String): String {
        val minSize = MAGIC.size + 1 + SALT_LEN + IV_LEN + 16
        require(archiveBytes.size >= minSize) { "Invalid or truncated Aivo backup file." }
        val buf = ByteBuffer.wrap(archiveBytes)
        val magic = ByteArray(MAGIC.size).also { buf.get(it) }
        require(magic.contentEquals(MAGIC)) { "Not a valid .aivo-backup archive." }
        val ver = buf.get()
        require(ver == VERSION) { "Unsupported backup format version ($ver)." }
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        val ciphertext = ByteArray(buf.remaining()).also { buf.get(it) }

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val plainBytes = cipher.doFinal(ciphertext)
        return plainBytes.toString(Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val raw = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }
}

/**
 * Exports and imports password-encrypted `.aivo-backup` files.
 * Security & Terms invariants:
 * - API keys (including per-Space keys), WebView cookies, and Uncensored password hashes are NEVER exported.
 * - Per Gemini API Grounding Terms (March 23, 2026): Gemini Search Suggestions and Grounding Links
 *   are NEVER exported, expired grounded messages (> 2 years) are skipped on export and import, and
 *   restoring preserves the original 2-year expiry timestamp without resetting the clock.
 */
@Singleton
class EncryptedBackupManager @Inject constructor(
    private val folderDao: FolderDao,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val memoryDao: MemoryDao,
    private val spaceDao: SpaceDao,
    private val arenaVoteDao: ArenaVoteDao,
    private val usageDao: UsageDao,
    private val savedBookmarkDao: SavedBookmarkDao,
    private val personaDao: PersonaDao,
    private val preferences: AppPreferences,
    private val json: Json
) {
    suspend fun exportEncrypted(passphrase: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            messageDao.deleteExpiredGroundedMessages(now)

            val settings = preferences.settingsFlow.first()
            val folders = folderDao.getAll().map {
                BackupFolderDto(
                    id = it.id,
                    name = it.name,
                    colorHex = it.colorHex,
                    isUncensored = it.isUncensored,
                    systemPrompt = it.systemPrompt,
                    defaultProviderId = it.defaultProviderId,
                    defaultModelId = it.defaultModelId,
                    createdAt = it.createdAt
                )
            }
            val spaces = spaceDao.getAll().map { s ->
                BackupSpaceDto(
                    id = s.id,
                    repoId = s.repoId,
                    directUrl = s.directUrl,
                    name = s.name,
                    description = s.description,
                    emoji = s.emoji,
                    sdk = s.sdk,
                    mode = s.mode,
                    userForcedWebView = s.userForcedWebView,
                    gradioEndpoint = s.gradioEndpoint,
                    gradioApiPrefix = s.gradioApiPrefix,
                    gradioInputSchemaJson = s.gradioInputSchemaJson,
                    openaiModelId = s.openaiModelId,
                    pinned = s.pinned,
                    supportsAttachments = s.supportsAttachments,
                    supportsThinking = s.supportsThinking,
                    supportsSearch = s.supportsSearch,
                    createdAt = s.createdAt,
                    lastCheckedAt = s.lastCheckedAt
                )
            }
            val arenaVotes = arenaVoteDao.getAllOrdered().map { v ->
                BackupArenaVoteDto(
                    roundKey = v.roundKey,
                    leftProviderId = v.leftProviderId,
                    leftProviderName = v.leftProviderName,
                    leftModelId = v.leftModelId,
                    rightProviderId = v.rightProviderId,
                    rightProviderName = v.rightProviderName,
                    rightModelId = v.rightModelId,
                    choice = v.choice,
                    leftLatencyMs = v.leftLatencyMs,
                    rightLatencyMs = v.rightLatencyMs,
                    leftTokensPerSecond = v.leftTokensPerSecond,
                    rightTokensPerSecond = v.rightTokensPerSecond,
                    createdAt = v.createdAt,
                    updatedAt = v.updatedAt
                )
            }
            val conversations = conversationDao.getAll().map {
                BackupConversationDto(
                    id = it.id,
                    title = it.title,
                    providerId = it.providerId,
                    modelId = it.modelId,
                    personaId = it.personaId,
                    folderId = it.folderId,
                    isPinned = it.isPinned,
                    isUncensored = it.isUncensored,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    lastMessagePreview = it.lastMessagePreview,
                    lastModelProviderName = it.lastModelProviderName,
                    conversationType = it.conversationType,
                    spaceId = it.spaceId
                )
            }
            val messages = messageDao.getAll()
                .filterNot { it.isGeminiGrounded && GeminiGroundingSessionCache.isExpired(it.groundingExpiresAt, now) }
                .map {
                    val cappedExpiry = if (it.isGeminiGrounded) {
                        val maxAllowed = GeminiGroundingSessionCache.computeExpiryTimestamp(it.createdAt)
                        minOf(it.groundingExpiresAt ?: maxAllowed, maxAllowed)
                    } else {
                        null
                    }
                    BackupMessageDto(
                        id = it.id,
                        conversationId = it.conversationId,
                        role = it.role,
                        content = it.content,
                        reasoning = it.reasoning,
                        providerName = it.providerName,
                        modelId = it.modelId,
                        latencyMs = it.latencyMs,
                        tokenCount = it.tokenCount,
                        tokensPerSecond = it.tokensPerSecond,
                        branchGroupId = it.branchGroupId,
                        branchIndex = it.branchIndex,
                        isSelectedBranch = it.isSelectedBranch,
                        attachmentsJson = it.attachmentsJson,
                        toolCallsJson = it.toolCallsJson,
                        termuxProposalsJson = it.termuxProposalsJson,
                        memoryProposalsJson = it.memoryProposalsJson,
                        // Never back up Gemini grounding Links or Search Suggestions
                        searchSourcesJson = if (it.isGeminiGrounded) "[]" else it.searchSourcesJson,
                        fallbackNoticeJson = it.fallbackNoticeJson,
                        isGeminiGrounded = it.isGeminiGrounded,
                        groundingExpiresAt = cappedExpiry,
                        isInterrupted = it.isInterrupted,
                        isTruncated = it.isTruncated,
                        isPendingOffline = it.isPendingOffline,
                        isPinned = it.isPinned,
                        isError = it.isError,
                        createdAt = it.createdAt
                    )
                }
            val memories = memoryDao.getAll().map {
                BackupMemoryDto(it.id, it.content, it.category, it.isEnabled, it.createdAt, it.updatedAt)
            }
            val customTemplates = settings.promptTemplates.filterNot { it.isBuiltIn }
            val usageRecords = usageDao.getAllRecords().map { u ->
                BackupUsageRecordDto(
                    dateKey = u.dateKey,
                    providerId = u.providerId,
                    modelId = u.modelId,
                    providerName = u.providerName,
                    requestCount = u.requestCount,
                    reportedRequestCount = u.reportedRequestCount,
                    estimatedRequestCount = u.estimatedRequestCount,
                    inputTokens = u.inputTokens,
                    outputTokens = u.outputTokens,
                    estimatedInputTokens = u.estimatedInputTokens,
                    estimatedOutputTokens = u.estimatedOutputTokens,
                    updatedAt = u.updatedAt
                )
            }
            val usageLimits = usageDao.getAllLimits().map { l ->
                BackupUsageLimitDto(
                    providerId = l.providerId,
                    providerName = l.providerName,
                    userDailyRequestLimit = l.userDailyRequestLimit,
                    userDailyTokenLimit = l.userDailyTokenLimit
                )
            }
            val savedBookmarks = savedBookmarkDao.getAll().map { b ->
                BackupBookmarkDto(
                    id = b.id,
                    conversationId = b.conversationId,
                    conversationTitle = b.conversationTitle,
                    messageId = b.messageId,
                    kind = b.kind,
                    title = b.title,
                    content = b.content,
                    codeLanguage = b.codeLanguage,
                    modelId = b.modelId,
                    providerName = b.providerName,
                    createdAt = b.createdAt
                )
            }
            val personas = personaDao.getAll().map { p ->
                BackupPersonaDto(
                    id = p.id,
                    name = p.name,
                    avatar = p.avatar,
                    identity = p.identity,
                    userInfo = p.userInfo,
                    abilities = p.abilities,
                    allowedToolsCsv = p.allowedToolsCsv,
                    temperature = p.temperature,
                    isDefault = p.isDefault,
                    preferredProviderId = p.preferredProviderId,
                    preferredModelId = p.preferredModelId,
                    createdAt = p.createdAt
                )
            }
            val payload = AivoBackupPayload(
                folders = folders,
                spaces = spaces,
                arenaVotes = arenaVotes,
                conversations = conversations,
                messages = messages,
                memories = memories,
                customPromptTemplates = customTemplates,
                usageRecords = usageRecords,
                usageLimits = usageLimits,
                savedBookmarks = savedBookmarks,
                personas = personas
            )
            val serialized = json.encodeToString(payload)
            BackupCrypto.encrypt(serialized, passphrase)
        }
    }

    suspend fun importEncrypted(
        archiveBytes: ByteArray,
        passphrase: String
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val decryptedJson = BackupCrypto.decrypt(archiveBytes, passphrase)
            val payload = json.decodeFromString<AivoBackupPayload>(decryptedJson)

            payload.folders.forEach { f ->
                folderDao.upsert(
                    FolderEntity(
                        id = f.id,
                        name = f.name,
                        colorHex = f.colorHex,
                        isUncensored = f.isUncensored,
                        systemPrompt = f.systemPrompt,
                        defaultProviderId = f.defaultProviderId,
                        defaultModelId = f.defaultModelId,
                        createdAt = f.createdAt
                    )
                )
            }
            payload.spaces.forEach { s ->
                val existing = spaceDao.getById(s.id)
                spaceDao.upsert(
                    SpaceEntity(
                        id = s.id,
                        repoId = s.repoId,
                        directUrl = s.directUrl,
                        name = s.name,
                        description = s.description,
                        emoji = s.emoji,
                        sdk = s.sdk,
                        mode = s.mode,
                        userForcedWebView = s.userForcedWebView,
                        gradioEndpoint = s.gradioEndpoint,
                        gradioApiPrefix = s.gradioApiPrefix,
                        gradioInputSchemaJson = s.gradioInputSchemaJson,
                        openaiModelId = s.openaiModelId,
                        encryptedApiKey = existing?.encryptedApiKey.orEmpty(),
                        pinned = s.pinned,
                        supportsAttachments = s.supportsAttachments,
                        supportsThinking = s.supportsThinking,
                        supportsSearch = s.supportsSearch,
                        lastUrl = existing?.lastUrl,
                        lastScrollY = existing?.lastScrollY ?: 0,
                        hasShownPrivacyNotice = existing?.hasShownPrivacyNotice ?: false,
                        createdAt = s.createdAt,
                        lastCheckedAt = s.lastCheckedAt
                    )
                )
            }
            payload.arenaVotes.forEach { v ->
                arenaVoteDao.upsert(
                    ArenaVoteEntity(
                        roundKey = v.roundKey,
                        leftProviderId = v.leftProviderId,
                        leftProviderName = v.leftProviderName,
                        leftModelId = v.leftModelId,
                        rightProviderId = v.rightProviderId,
                        rightProviderName = v.rightProviderName,
                        rightModelId = v.rightModelId,
                        choice = v.choice,
                        leftLatencyMs = v.leftLatencyMs,
                        rightLatencyMs = v.rightLatencyMs,
                        leftTokensPerSecond = v.leftTokensPerSecond,
                        rightTokensPerSecond = v.rightTokensPerSecond,
                        createdAt = v.createdAt,
                        updatedAt = v.updatedAt
                    )
                )
            }
            payload.conversations.forEach { c ->
                conversationDao.upsert(
                    ConversationEntity(
                        id = c.id,
                        title = c.title,
                        providerId = c.providerId,
                        modelId = c.modelId,
                        personaId = c.personaId,
                        folderId = c.folderId,
                        isPinned = c.isPinned,
                        isUncensored = c.isUncensored,
                        createdAt = c.createdAt,
                        updatedAt = c.updatedAt,
                        lastMessagePreview = c.lastMessagePreview,
                        lastModelProviderName = c.lastModelProviderName,
                        conversationType = c.conversationType,
                        spaceId = c.spaceId
                    )
                )
            }
            var importedMessagesCount = 0
            payload.messages.forEach { m ->
                val effectiveExpiry = if (m.isGeminiGrounded) {
                    val maxAllowed = GeminiGroundingSessionCache.computeExpiryTimestamp(m.createdAt)
                    minOf(m.groundingExpiresAt ?: maxAllowed, maxAllowed)
                } else {
                    null
                }
                if (m.isGeminiGrounded && GeminiGroundingSessionCache.isExpired(effectiveExpiry, now)) {
                    return@forEach
                }
                messageDao.upsert(
                    MessageEntity(
                        id = m.id,
                        conversationId = m.conversationId,
                        role = m.role,
                        content = m.content,
                        reasoning = m.reasoning,
                        providerName = m.providerName,
                        modelId = m.modelId,
                        latencyMs = m.latencyMs,
                        tokenCount = m.tokenCount,
                        tokensPerSecond = m.tokensPerSecond,
                        branchGroupId = m.branchGroupId,
                        branchIndex = m.branchIndex,
                        isSelectedBranch = m.isSelectedBranch,
                        attachmentsJson = m.attachmentsJson,
                        toolCallsJson = m.toolCallsJson,
                        termuxProposalsJson = m.termuxProposalsJson,
                        memoryProposalsJson = m.memoryProposalsJson,
                        searchSourcesJson = if (m.isGeminiGrounded) "[]" else m.searchSourcesJson,
                        fallbackNoticeJson = m.fallbackNoticeJson,
                        isGeminiGrounded = m.isGeminiGrounded,
                        groundingExpiresAt = effectiveExpiry,
                        isInterrupted = m.isInterrupted,
                        isTruncated = m.isTruncated,
                        isPendingOffline = m.isPendingOffline,
                        isPinned = m.isPinned,
                        isError = m.isError,
                        createdAt = m.createdAt
                    )
                )
                importedMessagesCount++
            }
            payload.memories.forEach { mem ->
                memoryDao.upsert(
                    MemoryEntity(
                        id = mem.id,
                        content = mem.content,
                        category = mem.category,
                        isEnabled = mem.isEnabled,
                        createdAt = mem.createdAt,
                        updatedAt = mem.updatedAt
                    )
                )
            }
            payload.customPromptTemplates.forEach { tpl ->
                preferences.addPromptTemplate(tpl.command, tpl.title, tpl.promptText)
            }
            if (payload.usageRecords.isNotEmpty()) {
                usageDao.upsertRecords(
                    payload.usageRecords.map { u ->
                        UsageRecordEntity(
                            dateKey = u.dateKey,
                            providerId = u.providerId,
                            modelId = u.modelId,
                            providerName = u.providerName,
                            requestCount = u.requestCount,
                            reportedRequestCount = u.reportedRequestCount,
                            estimatedRequestCount = u.estimatedRequestCount,
                            inputTokens = u.inputTokens,
                            outputTokens = u.outputTokens,
                            estimatedInputTokens = u.estimatedInputTokens,
                            estimatedOutputTokens = u.estimatedOutputTokens,
                            updatedAt = u.updatedAt
                        )
                    }
                )
            }
            payload.usageLimits.forEach { l ->
                val existing = usageDao.getLimit(l.providerId)
                usageDao.upsertLimit(
                    (existing ?: UsageLimitEntity(providerId = l.providerId, providerName = l.providerName)).copy(
                        providerName = l.providerName,
                        userDailyRequestLimit = l.userDailyRequestLimit ?: existing?.userDailyRequestLimit,
                        userDailyTokenLimit = l.userDailyTokenLimit ?: existing?.userDailyTokenLimit
                    )
                )
            }

            if (payload.savedBookmarks.isNotEmpty()) {
                savedBookmarkDao.upsertAll(
                    payload.savedBookmarks.map { b ->
                        SavedBookmarkEntity(
                            id = b.id,
                            conversationId = b.conversationId,
                            conversationTitle = b.conversationTitle,
                            messageId = b.messageId,
                            kind = b.kind,
                            title = b.title,
                            content = b.content,
                            codeLanguage = b.codeLanguage,
                            modelId = b.modelId,
                            providerName = b.providerName,
                            createdAt = b.createdAt
                        )
                    }
                )
            }

            payload.personas.forEach { p ->
                personaDao.upsert(
                    PersonaEntity(
                        id = p.id,
                        name = p.name,
                        avatar = p.avatar,
                        identity = p.identity,
                        userInfo = p.userInfo,
                        abilities = p.abilities,
                        allowedToolsCsv = p.allowedToolsCsv,
                        temperature = p.temperature,
                        isDefault = p.isDefault,
                        preferredProviderId = p.preferredProviderId,
                        preferredModelId = p.preferredModelId,
                        createdAt = p.createdAt
                    )
                )
            }

            BackupImportSummary(
                foldersCount = payload.folders.size,
                conversationsCount = payload.conversations.size,
                messagesCount = importedMessagesCount,
                memoriesCount = payload.memories.size,
                templatesCount = payload.customPromptTemplates.size,
                spacesCount = payload.spaces.size,
                arenaVotesCount = payload.arenaVotes.size,
                usageRecordsCount = payload.usageRecords.size,
                bookmarksCount = payload.savedBookmarks.size,
                personasCount = payload.personas.size
            )
        }
    }
}
