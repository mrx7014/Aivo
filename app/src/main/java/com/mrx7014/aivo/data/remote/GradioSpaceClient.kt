package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.GradioChatEndpointSpec
import com.mrx7014.aivo.domain.model.MessageAttachment
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

sealed interface GradioStreamEvent {
    data class Connected(val httpStatus: Int, val ttfbMs: Long) : GradioStreamEvent
    data class QueueStatus(val label: String) : GradioStreamEvent
    data class ContentDelta(val delta: String) : GradioStreamEvent
    data class SessionExpiredNotice(val reason: String) : GradioStreamEvent
    data class Completed(val totalLatencyMs: Long) : GradioStreamEvent
    data class Failed(
        val errorKind: SpaceErrorKind,
        val httpStatus: Int?,
        val message: String,
        val latencyMs: Long
    ) : GradioStreamEvent
}

/**
 * Documented Gradio call-then-stream (SSE) client for `GRADIO_NATIVE` Hugging Face Spaces.
 *
 * - Keeps a per-conversation `session_hash`.
 * - Uses declared defaults from [GradioChatEndpointSpec] for extra parameters.
 * - Treats every Space response as untrusted (caps response length, validates JSON structure).
 * - Never sends the user's saved Hugging Face provider token; only uses an explicit per-Space key.
 */
@Singleton
class GradioSpaceClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun streamChat(
        directUrl: String,
        spec: GradioChatEndpointSpec,
        sessionHash: String,
        prompt: String,
        priorHistory: List<ChatMessage>,
        attachments: List<MessageAttachment>,
        spaceApiKey: String = ""
    ): Flow<GradioStreamEvent> = callbackFlow {
        val startNs = System.nanoTime()
        val secrets = listOf(spaceApiKey).filter { it.isNotBlank() }
        val host = directUrl.trim().trimEnd('/')
        val apiPrefix = spec.apiPrefix.trimEnd('/')
        val endpoint = if (spec.endpointName.startsWith("/")) spec.endpointName else "/${spec.endpointName}"

        val streamClient = okHttpClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()

        val activeCallRef = AtomicReference<Call?>(null)

        try {
            // Optional file upload when Space explicitly accepts file inputs
            val uploadedFileRefs = mutableListOf<JsonObject>()
            if (attachments.isNotEmpty() && (spec.promptIsMultimodal || spec.fileParamIndex != null)) {
                for (att in attachments.take(4)) {
                    if (att.localPathOrUri.isNotBlank()) {
                        val file = File(att.localPathOrUri)
                        if (file.exists() && file.isFile && file.length() in 1L..MAX_UPLOAD_BYTES) {
                            uploadFileToGradio(streamClient, host, apiPrefix, file, att.displayName, att.mimeType, spaceApiKey)
                                ?.let { uploadedFileRefs.add(it) }
                        }
                    }
                }
            }

            val dataArray = buildDataArray(
                spec = spec,
                prompt = prompt,
                priorHistory = priorHistory,
                uploadedFiles = uploadedFileRefs
            )

            val callUrl = "$host$apiPrefix/call$endpoint"
            val postPayload = buildJsonObject {
                put("data", dataArray)
                put("session_hash", sessionHash)
            }.toString()

            val postReq = Request.Builder()
                .url(callUrl)
                .post(postPayload.toRequestBody(jsonMediaType))
                .header("Accept", "application/json")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
                .build()

            val postCall = streamClient.newCall(postReq)
            activeCallRef.set(postCall)

            var eventId: String? = null
            postCall.execute().use { resp ->
                val body = resp.body.string().take(MAX_ERROR_BODY_CHARS)
                if (!resp.isSuccessful) {
                    val ms = (System.nanoTime() - startNs) / 1_000_000L
                    val kind = classifyHttpOrTextError(resp.code, body)
                    trySend(
                        GradioStreamEvent.Failed(
                            errorKind = kind,
                            httpStatus = resp.code,
                            message = SecretRedactor.redact(friendlyErrorMessage(kind, resp.code, body), secrets),
                            latencyMs = ms
                        )
                    )
                    close()
                    return@callbackFlow
                }
                val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                eventId = root?.get("event_id")?.jsonPrimitive?.contentOrNull?.trim()
            }

            if (eventId.isNullOrBlank()) {
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                trySend(
                    GradioStreamEvent.Failed(
                        errorKind = SpaceErrorKind.UNKNOWN,
                        httpStatus = 502,
                        message = "Gradio Space did not return an event_id.",
                        latencyMs = ms
                    )
                )
                close()
                return@callbackFlow
            }

            trySend(GradioStreamEvent.QueueStatus("Queued on Space…"))

            val sseReq = Request.Builder()
                .url("$callUrl/$eventId")
                .get()
                .header("Accept", "text/event-stream")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
                .build()

            val sseCall = streamClient.newCall(sseReq)
            activeCallRef.set(sseCall)

            sseCall.execute().use { resp ->
                val ttfbMs = (System.nanoTime() - startNs) / 1_000_000L
                if (!resp.isSuccessful) {
                    val body = resp.body.string().take(MAX_ERROR_BODY_CHARS)
                    val kind = classifyHttpOrTextError(resp.code, body)
                    trySend(
                        GradioStreamEvent.Failed(
                            errorKind = kind,
                            httpStatus = resp.code,
                            message = SecretRedactor.redact(friendlyErrorMessage(kind, resp.code, body), secrets),
                            latencyMs = ttfbMs
                        )
                    )
                    close()
                    return@callbackFlow
                }

                trySend(GradioStreamEvent.Connected(resp.code, ttfbMs))
                val source = resp.body.source()
                var currentEvent = ""
                val emitted = StringBuilder()
                var sessionExpiredDetected = false

                while (!source.exhausted() && !sseCall.isCanceled()) {
                    val line = source.readUtf8Line() ?: break
                    when {
                        line.startsWith("event:") -> {
                            currentEvent = line.removePrefix("event:").trim().lowercase()
                        }
                        line.startsWith("data:") -> {
                            val dataStr = line.removePrefix("data:").trim()
                            when (currentEvent) {
                                "heartbeat" -> continue
                                "error" -> {
                                    val ms = (System.nanoTime() - startNs) / 1_000_000L
                                    val kind = classifyHttpOrTextError(null, dataStr)
                                    trySend(
                                        GradioStreamEvent.Failed(
                                            errorKind = kind,
                                            httpStatus = null,
                                            message = SecretRedactor.redact(friendlyErrorMessage(kind, null, dataStr), secrets),
                                            latencyMs = ms
                                        )
                                    )
                                    close()
                                    return@callbackFlow
                                }
                                "generating", "complete", "" -> {
                                    val extraction = extractReplyText(dataStr, spec, priorHistory.size)
                                    if (extraction.sessionLikelyExpired && !sessionExpiredDetected && spec.expectsServerSession) {
                                        sessionExpiredDetected = true
                                        trySend(
                                            GradioStreamEvent.SessionExpiredNotice(
                                                "Server session appears to have reset; earlier turns may not be remembered by this Space."
                                            )
                                        )
                                    }
                                    val fullText = extraction.text
                                    if (fullText.isNotEmpty() && emitted.length < MAX_REPLY_CHARS) {
                                        val bounded = fullText.take(MAX_REPLY_CHARS)
                                        val delta = computeIncrementalDelta(emitted.toString(), bounded)
                                        if (delta.isNotEmpty()) {
                                            emitted.append(delta)
                                            trySend(GradioStreamEvent.ContentDelta(delta))
                                        }
                                    }
                                    if (currentEvent == "complete") break
                                }
                            }
                        }
                    }
                }

                val totalMs = (System.nanoTime() - startNs) / 1_000_000L
                trySend(GradioStreamEvent.Completed(totalLatencyMs = totalMs))
            }
        } catch (e: Exception) {
            if (activeCallRef.get()?.isCanceled() != true) {
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                val msg = e.message ?: "Space stream interrupted"
                val kind = classifyHttpOrTextError(null, msg)
                trySend(
                    GradioStreamEvent.Failed(
                        errorKind = kind,
                        httpStatus = null,
                        message = SecretRedactor.redact(friendlyErrorMessage(kind, null, msg), secrets),
                        latencyMs = ms
                    )
                )
            }
        } finally {
            close()
        }

        awaitClose {
            activeCallRef.get()?.cancel()
        }
    }.flowOn(Dispatchers.IO)

    internal fun buildDataArray(
        spec: GradioChatEndpointSpec,
        prompt: String,
        priorHistory: List<ChatMessage>,
        uploadedFiles: List<JsonObject>
    ): JsonArray = buildJsonArray {
        if (spec.parameters.isEmpty()) {
            add(JsonPrimitive(prompt))
            return@buildJsonArray
        }

        for (param in spec.parameters.sortedBy { it.index }) {
            when (param.index) {
                spec.promptParamIndex -> {
                    if (spec.promptIsMultimodal) {
                        add(
                            buildJsonObject {
                                put("text", prompt)
                                put("files", buildJsonArray { uploadedFiles.forEach { add(it) } })
                            }
                        )
                    } else {
                        add(JsonPrimitive(prompt))
                    }
                }
                spec.historyParamIndex -> {
                    add(buildGradioHistoryArray(priorHistory, spec.historyUsesMessageDicts))
                }
                spec.fileParamIndex -> {
                    if (uploadedFiles.isNotEmpty()) {
                        add(uploadedFiles.first())
                    } else if (param.hasDefault && !param.defaultValueJson.isNullOrBlank()) {
                        add(parseJsonOrNull(param.defaultValueJson))
                    } else {
                        add(JsonNull)
                    }
                }
                else -> {
                    if (param.hasDefault && !param.defaultValueJson.isNullOrBlank()) {
                        add(parseJsonOrNull(param.defaultValueJson))
                    } else {
                        add(JsonNull)
                    }
                }
            }
        }
    }

    private fun buildGradioHistoryArray(
        priorHistory: List<ChatMessage>,
        usesMessageDicts: Boolean
    ): JsonArray = buildJsonArray {
        val clean = priorHistory.filter { !it.isError && it.content.isNotBlank() }
        if (usesMessageDicts) {
            for (msg in clean) {
                val role = when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    else -> continue
                }
                add(
                    buildJsonObject {
                        put("role", role)
                        put("content", msg.content)
                    }
                )
            }
        } else {
            // Legacy Gradio 3/4 [[user, assistant], ...] pairs
            var pendingUser: String? = null
            for (msg in clean) {
                when (msg.role) {
                    MessageRole.USER -> {
                        if (pendingUser != null) {
                            add(buildJsonArray { add(JsonPrimitive(pendingUser!!)); add(JsonNull) })
                        }
                        pendingUser = msg.content
                    }
                    MessageRole.ASSISTANT -> {
                        add(
                            buildJsonArray {
                                add(pendingUser?.let { JsonPrimitive(it) } ?: JsonNull)
                                add(JsonPrimitive(msg.content))
                            }
                        )
                        pendingUser = null
                    }
                    else -> Unit
                }
            }
            if (pendingUser != null) {
                add(buildJsonArray { add(JsonPrimitive(pendingUser)); add(JsonNull) })
            }
        }
    }

    private fun uploadFileToGradio(
        client: OkHttpClient,
        host: String,
        apiPrefix: String,
        file: File,
        displayName: String,
        mimeType: String,
        spaceApiKey: String
    ): JsonObject? {
        val mediaType = runCatching { mimeType.toMediaType() }.getOrElse { "application/octet-stream".toMediaType() }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", displayName.ifBlank { file.name }, file.asRequestBody(mediaType))
            .build()
        val req = Request.Builder()
            .url("$host$apiPrefix/upload")
            .post(body)
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = json.parseToJsonElement(resp.body.string()) as? JsonArray ?: return@use null
                val path = arr.firstOrNull()?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@use null
                buildJsonObject {
                    put("path", path)
                    put("orig_name", displayName.ifBlank { file.name })
                    put("meta", buildJsonObject { put("_type", "gradio.FileData") })
                }
            }
        }.getOrNull()
    }

    internal data class GradioOutputExtraction(
        val text: String,
        val sessionLikelyExpired: Boolean = false
    )

    internal fun extractReplyText(
        dataJson: String,
        spec: GradioChatEndpointSpec,
        priorTurnCount: Int
    ): GradioOutputExtraction {
        val arr = runCatching { json.parseToJsonElement(dataJson) as? JsonArray }.getOrNull()
            ?: return GradioOutputExtraction("")
        val targetEl = arr.getOrNull(spec.outputIndex) ?: arr.firstOrNull() ?: return GradioOutputExtraction("")

        if (spec.outputIsChatbot && targetEl is JsonArray) {
            // Chatbot array: either [{role, content}, ...] or [[user, assistant], ...]
            val assistantCount = countChatbotAssistantTurns(targetEl)
            val likelyExpired = priorTurnCount >= 2 && assistantCount == 1
            val lastAssistant = extractLastAssistantFromChatbot(targetEl)
            return GradioOutputExtraction(text = lastAssistant, sessionLikelyExpired = likelyExpired)
        }

        val text = extractPlainTextElement(targetEl)
        return GradioOutputExtraction(text = text)
    }

    private fun countChatbotAssistantTurns(arr: JsonArray): Int {
        var count = 0
        for (item in arr) {
            when (item) {
                is JsonObject -> {
                    if (item["role"]?.jsonPrimitive?.contentOrNull.equals("assistant", ignoreCase = true)) {
                        count++
                    }
                }
                is JsonArray -> {
                    if (item.size >= 2 && item[1] !is JsonNull) count++
                }
                else -> Unit
            }
        }
        return count
    }

    private fun extractLastAssistantFromChatbot(arr: JsonArray): String {
        for (i in arr.indices.reversed()) {
            val item = arr[i]
            when (item) {
                is JsonObject -> {
                    if (item["role"]?.jsonPrimitive?.contentOrNull.equals("assistant", ignoreCase = true)) {
                        val content = item["content"] ?: continue
                        val text = extractPlainTextElement(content)
                        if (text.isNotEmpty()) return text
                    }
                }
                is JsonArray -> {
                    if (item.size >= 2) {
                        val text = extractPlainTextElement(item[1])
                        if (text.isNotEmpty()) return text
                    }
                }
                else -> Unit
            }
        }
        return ""
    }

    private fun extractPlainTextElement(el: JsonElement): String = when (el) {
        is JsonPrimitive -> if (el.isString) el.content else ""
        is JsonObject -> {
            el["text"]?.let { extractPlainTextElement(it) }?.takeIf { it.isNotEmpty() }
                ?: el["value"]?.let { extractPlainTextElement(it) }?.takeIf { it.isNotEmpty() }
                ?: el["content"]?.let { extractPlainTextElement(it) }.orEmpty()
        }
        is JsonArray -> {
            el.mapNotNull { extractPlainTextElement(it).takeIf { s -> s.isNotBlank() } }
                .joinToString("\n")
        }
    }

    private fun computeIncrementalDelta(alreadyEmitted: String, nextFull: String): String {
        if (nextFull == alreadyEmitted) return ""
        if (alreadyEmitted.isEmpty()) return nextFull
        if (nextFull.startsWith(alreadyEmitted)) {
            return nextFull.substring(alreadyEmitted.length)
        }
        // Gradio sometimes replaces the final chunk slightly; find longest common prefix
        var common = 0
        val limit = minOf(alreadyEmitted.length, nextFull.length)
        while (common < limit && alreadyEmitted[common] == nextFull[common]) {
            common++
        }
        return if (common >= alreadyEmitted.length - 4 && nextFull.length > common) {
            nextFull.substring(common)
        } else {
            ""
        }
    }

    private fun parseJsonOrNull(raw: String): JsonElement =
        runCatching { json.parseToJsonElement(raw) }.getOrElse { JsonNull }

    internal fun classifyHttpOrTextError(httpStatus: Int?, body: String): SpaceErrorKind {
        val lower = body.lowercase()
        return when {
            httpStatus == 401 || httpStatus == 403 || lower.contains("unauthorized") || lower.contains("invalid token") ->
                SpaceErrorKind.AUTH_REQUIRED
            lower.contains("zerogpu") || lower.contains("gpu quota") || lower.contains("exceeded your gpu") ->
                SpaceErrorKind.GPU_QUOTA_EXCEEDED
            httpStatus == 429 || lower.contains("rate limit") || lower.contains("too many requests") ->
                SpaceErrorKind.RATE_LIMITED
            httpStatus in listOf(502, 503, 504) || lower.contains("sleeping") || lower.contains("waking up") || lower.contains("building") ->
                SpaceErrorKind.SLEEPING_OR_STARTING
            lower.contains("session not found") || lower.contains("session expired") || lower.contains("invalid session") ->
                SpaceErrorKind.SESSION_EXPIRED
            httpStatus == 404 -> SpaceErrorKind.NOT_FOUND
            lower.contains("unable to resolve host") || lower.contains("failed to connect") || lower.contains("timeout") ->
                SpaceErrorKind.OFFLINE
            else -> SpaceErrorKind.UNKNOWN
        }
    }

    private fun friendlyErrorMessage(kind: SpaceErrorKind, httpStatus: Int?, raw: String): String = when (kind) {
        SpaceErrorKind.AUTH_REQUIRED -> "This Space requires authentication (HTTP ${httpStatus ?: 401}). You can add an optional per-Space token."
        SpaceErrorKind.GPU_QUOTA_EXCEEDED -> "This Space's ZeroGPU quota is currently exhausted. Try again later."
        SpaceErrorKind.RATE_LIMITED -> "This Space is rate-limiting requests right now. Please retry shortly."
        SpaceErrorKind.SLEEPING_OR_STARTING -> "This Space is sleeping or waking up. Tap Retry in a moment."
        SpaceErrorKind.SESSION_EXPIRED -> "Your session on this Space expired. Start a fresh turn or retry."
        SpaceErrorKind.OFFLINE -> "Could not reach this Space. Check your connection and retry."
        else -> raw.take(240).ifBlank { "Space request failed${httpStatus?.let { " (HTTP $it)" }.orEmpty()}." }
    }

    companion object {
        private const val MAX_REPLY_CHARS = 256_000
        private const val MAX_ERROR_BODY_CHARS = 16_000
        private const val MAX_UPLOAD_BYTES = 15L * 1024L * 1024L
    }
}
