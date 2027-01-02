package com.mrx7014.aivo.core.backup

import com.mrx7014.aivo.core.markdown.MarkdownPlainText
import com.mrx7014.aivo.data.local.dao.ConversationDao
import com.mrx7014.aivo.data.local.dao.MessageDao
import com.mrx7014.aivo.data.local.entity.ConversationEntity
import com.mrx7014.aivo.data.local.entity.MessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedChatGptMessage(
    val role: String, // "USER" or "ASSISTANT"
    val content: String,
    val createdAtMs: Long,
    val modelSlug: String?
)

data class ParsedChatGptConversation(
    val sourceId: String,
    val title: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val messages: List<ParsedChatGptMessage>,
    val signature: String,
    val isDuplicate: Boolean = false
)

data class ChatGptImportPreview(
    val conversations: List<ParsedChatGptConversation>,
    val totalMessages: Int,
    val duplicateCount: Int,
    val skippedMalformed: Int
) {
    val nonDuplicateCount: Int
        get() = conversations.count { !it.isDuplicate }
}

data class ChatGptImportResult(
    val importedConversations: Int,
    val importedMessages: Int,
    val skippedDuplicates: Int
)

/**
 * Safely extracts and parses ChatGPT export archives (ZIP containing conversations.json)
 * or direct conversations.json files with zip-bomb and path-traversal guards, previewing
 * conversations and detecting duplicates before writing to Room.
 */
@Singleton
class ChatGptExportImporter @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val json: Json
) {
    suspend fun previewExport(rawBytes: ByteArray): Result<ChatGptImportPreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = extractConversationsJson(rawBytes)
                val parsed = parseConversationsJson(jsonText, json)
                val existingSignatures = buildExistingConversationSignatures()
                val annotated = parsed.conversations.map { conv ->
                    conv.copy(isDuplicate = conv.signature in existingSignatures)
                }
                ChatGptImportPreview(
                    conversations = annotated,
                    totalMessages = annotated.sumOf { it.messages.size },
                    duplicateCount = annotated.count { it.isDuplicate },
                    skippedMalformed = parsed.skippedMalformed
                )
            }
        }

    suspend fun importPreview(
        preview: ChatGptImportPreview,
        skipDuplicates: Boolean
    ): Result<ChatGptImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val targets = if (skipDuplicates) {
                preview.conversations.filterNot { it.isDuplicate }
            } else {
                preview.conversations
            }
            var importedConvs = 0
            var importedMsgs = 0
            val skipped = preview.conversations.size - targets.size

            for (conv in targets) {
                val convId = "cgpt_${UUID.randomUUID()}"
                val lastAssistant = conv.messages.lastOrNull { it.role == "ASSISTANT" }
                val lastMsg = conv.messages.lastOrNull()
                val previewText = MarkdownPlainText.toPlainPreview(lastMsg?.content.orEmpty(), maxLen = 140)
                val modelSlug = lastAssistant?.modelSlug?.takeIf { it.isNotBlank() }

                conversationDao.upsert(
                    ConversationEntity(
                        id = convId,
                        title = conv.title.ifBlank { "ChatGPT chat" },
                        providerId = null,
                        modelId = modelSlug,
                        personaId = null,
                        folderId = null,
                        isPinned = false,
                        isUncensored = false,
                        createdAt = conv.createdAtMs,
                        updatedAt = conv.updatedAtMs,
                        lastMessagePreview = previewText,
                        lastModelProviderName = "OpenAI",
                        conversationType = "API",
                        spaceId = null
                    )
                )
                conv.messages.forEachIndexed { idx, msg ->
                    messageDao.upsert(
                        MessageEntity(
                            id = "cgptm_${UUID.randomUUID()}",
                            conversationId = convId,
                            role = msg.role,
                            content = msg.content,
                            reasoning = null,
                            providerName = if (msg.role == "ASSISTANT") "OpenAI" else null,
                            modelId = if (msg.role == "ASSISTANT") msg.modelSlug else null,
                            latencyMs = null,
                            attachmentsJson = "[]",
                            toolCallsJson = "[]",
                            termuxProposalsJson = "[]",
                            memoryProposalsJson = "[]",
                            searchSourcesJson = "[]",
                            fallbackNoticeJson = null,
                            isError = false,
                            createdAt = msg.createdAtMs + idx // preserve ordering on ties
                        )
                    )
                    importedMsgs++
                }
                importedConvs++
            }
            ChatGptImportResult(
                importedConversations = importedConvs,
                importedMessages = importedMsgs,
                skippedDuplicates = skipped
            )
        }
    }

    private suspend fun buildExistingConversationSignatures(): Set<String> {
        val signatures = mutableSetOf<String>()
        val existingConvs = conversationDao.getAll().filterNot { it.isUncensored }
        for (conv in existingConvs) {
            val msgs = messageDao.getForConversation(conv.id)
            if (msgs.isEmpty()) continue
            val firstUser = msgs.firstOrNull { it.role == "USER" }?.content.orEmpty()
            signatures += computeSignature(conv.title, firstUser, msgs.size)
        }
        return signatures
    }

    companion object {
        const val MAX_ZIP_ENTRIES = 500
        const val MAX_UNCOMPRESSED_BYTES = 50 * 1024 * 1024 // 50 MB hard cap against zip bombs

        internal data class RawParseOutcome(
            val conversations: List<ParsedChatGptConversation>,
            val skippedMalformed: Int
        )

        fun computeSignature(title: String, firstUserMessage: String, messageCount: Int): String {
            val normTitle = title.trim().lowercase().replace(Regex("\\s+"), " ").take(80)
            val normFirst = firstUserMessage.trim().lowercase().replace(Regex("\\s+"), " ").take(120)
            return "$normTitle|$normFirst|$messageCount"
        }

        fun extractConversationsJson(rawBytes: ByteArray): String {
            if (rawBytes.isEmpty()) throw IOException("Empty export file")
            // Check ZIP magic header "PK\x03\x04"
            val isZip = rawBytes.size >= 4 &&
                rawBytes[0] == 0x50.toByte() &&
                rawBytes[1] == 0x4B.toByte() &&
                rawBytes[2] == 0x03.toByte() &&
                rawBytes[3] == 0x04.toByte()

            if (!isZip) {
                if (rawBytes.size > MAX_UNCOMPRESSED_BYTES) {
                    throw IOException("JSON export exceeds maximum safe size")
                }
                return rawBytes.toString(Charsets.UTF_8)
            }

            ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                var entriesSeen = 0
                var totalRead = 0L
                val buf = ByteArray(8192)

                while (true) {
                    val entry = zis.nextEntry ?: break
                    entriesSeen++
                    if (entriesSeen > MAX_ZIP_ENTRIES) {
                        throw IOException("ZIP archive contains too many entries")
                    }
                    val name = entry.name.replace('\\', '/')
                    if (isUnsafeZipPath(name)) {
                        throw IOException("Unsafe path in ZIP archive: $name")
                    }
                    if (!entry.isDirectory && isConversationsJsonEntry(name)) {
                        val out = ByteArrayOutputStream()
                        while (true) {
                            val n = zis.read(buf)
                            if (n <= 0) break
                            totalRead += n
                            if (totalRead > MAX_UNCOMPRESSED_BYTES) {
                                throw IOException("ZIP archive exceeds maximum uncompressed size limit")
                            }
                            out.write(buf, 0, n)
                        }
                        return out.toString(Charsets.UTF_8.name())
                    }
                    zis.closeEntry()
                }
            }
            throw IOException("conversations.json not found inside ZIP archive")
        }

        internal fun isUnsafeZipPath(entryName: String): Boolean {
            if (entryName.startsWith("/") || entryName.startsWith("\\")) return true
            if (entryName.contains("\u0000")) return true
            val segments = entryName.split('/', '\\')
            return segments.any { it == ".." }
        }

        private fun isConversationsJsonEntry(name: String): Boolean {
            val clean = name.trimStart('/')
            return clean.equals("conversations.json", ignoreCase = true) ||
                clean.endsWith("/conversations.json", ignoreCase = true)
        }

        internal fun parseConversationsJson(jsonText: String, json: Json): RawParseOutcome {
            val root = runCatching { json.parseToJsonElement(jsonText) }.getOrNull()
                ?: throw IOException("Invalid conversations.json syntax")
            val array = root as? JsonArray
                ?: (root as? JsonObject)?.get("conversations") as? JsonArray
                ?: throw IOException("Expected a JSON array of conversations")

            val result = mutableListOf<ParsedChatGptConversation>()
            var skippedMalformed = 0

            for (item in array) {
                val obj = item as? JsonObject
                if (obj == null) {
                    skippedMalformed++
                    continue
                }
                val parsed = parseSingleConversation(obj)
                if (parsed == null || parsed.messages.isEmpty()) {
                    skippedMalformed++
                } else {
                    result += parsed
                }
            }
            return RawParseOutcome(result, skippedMalformed)
        }

        private fun parseSingleConversation(obj: JsonObject): ParsedChatGptConversation? {
            val title = obj["title"]?.asStringOrNull()?.trim().orEmpty().ifBlank { "ChatGPT chat" }
            val sourceId = obj["id"]?.asStringOrNull()?.trim().orEmpty().ifBlank { UUID.randomUUID().toString() }
            val nowMs = System.currentTimeMillis()
            val createdMs = obj["create_time"]?.asEpochMsOrNull() ?: nowMs
            val updatedMs = obj["update_time"]?.asEpochMsOrNull() ?: createdMs
            val mapping = obj["mapping"] as? JsonObject ?: return null

            // Walk active branch backwards from current_node to root (with cycle guard)
            val orderedNodes = mutableListOf<JsonObject>()
            val currentNodeId = obj["current_node"]?.asStringOrNull()
            if (!currentNodeId.isNullOrBlank() && mapping.containsKey(currentNodeId)) {
                val visited = mutableSetOf<String>()
                var cursor: String? = currentNodeId
                while (cursor != null && visited.add(cursor)) {
                    val node = mapping[cursor] as? JsonObject ?: break
                    orderedNodes += node
                    cursor = node["parent"]?.asStringOrNull()
                }
                orderedNodes.reverse()
            } else {
                // Fallback: sort all mapping nodes by message create_time
                val allNodes = mapping.values.mapNotNull { it as? JsonObject }
                orderedNodes += allNodes.sortedBy { node ->
                    (node["message"] as? JsonObject)?.get("create_time")?.asEpochMsOrNull() ?: Long.MAX_VALUE
                }
            }

            val messages = mutableListOf<ParsedChatGptMessage>()
            for (node in orderedNodes) {
                val msgObj = node["message"] as? JsonObject ?: continue
                val authorRole = (msgObj["author"] as? JsonObject)
                    ?.get("role")
                    ?.asStringOrNull()
                    ?.lowercase()
                    ?: continue
                val mappedRole = when (authorRole) {
                    "user" -> "USER"
                    "assistant" -> "ASSISTANT"
                    else -> continue
                }
                val contentText = extractContentText(msgObj["content"] as? JsonObject)
                if (contentText.isBlank()) continue
                val msgTime = msgObj["create_time"]?.asEpochMsOrNull() ?: createdMs
                val modelSlug = (msgObj["metadata"] as? JsonObject)
                    ?.get("model_slug")
                    ?.asStringOrNull()
                messages += ParsedChatGptMessage(
                    role = mappedRole,
                    content = contentText,
                    createdAtMs = msgTime,
                    modelSlug = modelSlug
                )
            }
            if (messages.isEmpty()) return null
            val firstUser = messages.firstOrNull { it.role == "USER" }?.content.orEmpty()
            return ParsedChatGptConversation(
                sourceId = sourceId,
                title = title,
                createdAtMs = createdMs,
                updatedAtMs = maxOf(updatedMs, messages.last().createdAtMs),
                messages = messages,
                signature = computeSignature(title, firstUser, messages.size)
            )
        }

        private fun extractContentText(contentObj: JsonObject?): String {
            if (contentObj == null) return ""
            val parts = contentObj["parts"] as? JsonArray
            if (parts != null) {
                val joined = parts.mapNotNull { part ->
                    when (part) {
                        is JsonPrimitive -> part.contentOrNull?.takeIf { it.isNotBlank() }
                        is JsonObject -> part["text"]?.asStringOrNull()?.takeIf { it.isNotBlank() }
                        else -> null
                    }
                }.joinToString("\n").trim()
                if (joined.isNotBlank()) return joined
            }
            return contentObj["text"]?.asStringOrNull()?.trim().orEmpty()
        }

        private fun JsonElement.asStringOrNull(): String? =
            (this as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

        private fun JsonElement.asEpochMsOrNull(): Long? {
            val seconds = (this as? JsonPrimitive)?.doubleOrNull ?: return null
            if (seconds <= 0.0) return null
            return if (seconds > 1e12) seconds.toLong() else (seconds * 1000.0).toLong()
        }
    }
}
