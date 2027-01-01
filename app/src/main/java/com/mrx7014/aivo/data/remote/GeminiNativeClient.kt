package com.mrx7014.aivo.data.remote

import androidx.annotation.VisibleForTesting
import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.domain.model.AttachmentType
import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed interface GeminiStreamEvent {
    data class Connected(
        val httpStatus: Int,
        val ttfbMs: Long,
        val rateLimit: RateLimitHeaderSnapshot? = null
    ) : GeminiStreamEvent
    data class ContentDelta(val text: String) : GeminiStreamEvent
    data class ReasoningDelta(val text: String) : GeminiStreamEvent
    data class GroundingUpdate(
        val sources: List<SearchSource>,
        val searchSuggestionsHtml: String?,
        val webSearchQueries: List<String>
    ) : GeminiStreamEvent
    data class Completed(
        val totalLatencyMs: Long,
        val finishReason: String?,
        val usage: ParsedUsage?
    ) : GeminiStreamEvent
    data class Failed(
        val httpStatus: Int?,
        val message: String,
        val isThinkingConfigRejected: Boolean = false,
        val latencyMs: Long = 0L,
        val rateLimit: RateLimitHeaderSnapshot? = null
    ) : GeminiStreamEvent
}

/**
 * Native Gemini REST streaming client (`streamGenerateContent?alt=sse`) dedicated to
 * Grounding with Google Search (`tools: [{"google_search": {}}]`) when the selected model
 * is served directly by Google's Gemini API (`generativelanguage.googleapis.com`).
 *
 * All other providers — including Gemini models routed through OpenRouter or any third-party
 * host — continue using the standard OpenAI-compatible path + WebView search.
 */
@Singleton
class GeminiNativeClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @VisibleForTesting
    internal var overrideNativeApiBaseUrl: String? = null

    fun streamGroundedGenerateContent(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        historyMessages: List<ChatMessage>,
        temperature: Double? = null,
        enableThinking: Boolean = false
    ): Flow<GeminiStreamEvent> = callbackFlow {
        val knownSecrets = listOf(apiKey).filter { it.isNotBlank() }
        val normalizedModel = normalizeModelId(modelId)
        val encodedModel = URLEncoder.encode(normalizedModel, "UTF-8").replace("+", "%20")
        val base = overrideNativeApiBaseUrl?.trimEnd('/') ?: NATIVE_GEMINI_V1BETA_BASE
        val endpointUrl = "$base/models/$encodedModel:streamGenerateContent?alt=sse"

        val payload = buildRequestPayload(
            systemPrompt = systemPrompt,
            historyMessages = historyMessages,
            temperature = temperature,
            enableThinking = enableThinking
        ).toString()

        val request = Request.Builder()
            .url(endpointUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .header("x-goog-api-key", apiKey.trim())
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()

        val startNs = System.nanoTime()
        val call = okHttpClient.newCall(request)

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (call.isCanceled()) {
                    close()
                    return
                }
                val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                val safeMsg = SecretRedactor.redact(e.message ?: e.javaClass.simpleName, knownSecrets)
                trySend(
                    GeminiStreamEvent.Failed(
                        httpStatus = null,
                        message = safeMsg,
                        latencyMs = elapsedMs
                    )
                )
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    val ttfbMs = (System.nanoTime() - startNs) / 1_000_000L
                    val rateLimit = RateLimitHeaderParser.parse(resp.headers)
                    if (!resp.isSuccessful) {
                        val errorBody = runCatching { resp.body.string() }.getOrDefault("")
                        val parsedErr = parseGeminiErrorMessage(errorBody, resp.code)
                        val safeMsg = SecretRedactor.redact(parsedErr, knownSecrets)
                        val lowerErr = safeMsg.lowercase(Locale.US)
                        val isThinkingRejected = resp.code == 400 &&
                            (lowerErr.contains("thinkingconfig") || lowerErr.contains("thinking_config") || lowerErr.contains("includethoughts")) &&
                            !lowerErr.contains("google_search")
                        trySend(
                            GeminiStreamEvent.Failed(
                                httpStatus = resp.code,
                                message = safeMsg,
                                isThinkingConfigRejected = isThinkingRejected,
                                latencyMs = ttfbMs,
                                rateLimit = rateLimit
                            )
                        )
                        close()
                        return
                    }

                    trySend(GeminiStreamEvent.Connected(resp.code, ttfbMs, rateLimit))
                    val reader = resp.body.charStream().buffered()
                    var latestUsage: ParsedUsage? = null
                    var latestFinishReason: String? = null
                    val collectedSources = LinkedHashMap<String, SearchSource>()
                    var latestSuggestionsHtml: String? = null
                    val collectedQueries = LinkedHashSet<String>()

                    try {
                        val dataBuffer = StringBuilder()

                        fun flushEvent() {
                            val rawData = dataBuffer.toString().trim()
                            dataBuffer.setLength(0)
                            if (rawData.isEmpty() || rawData == "[DONE]") return
                            val chunk = parseSseChunk(rawData, json) ?: return

                            if (chunk.thoughtText.isNotEmpty()) {
                                trySend(GeminiStreamEvent.ReasoningDelta(chunk.thoughtText))
                            }
                            if (chunk.contentText.isNotEmpty()) {
                                trySend(GeminiStreamEvent.ContentDelta(chunk.contentText))
                            }
                            if (chunk.finishReason != null) {
                                latestFinishReason = chunk.finishReason
                            }
                            if (chunk.usage != null) {
                                latestUsage = chunk.usage
                            }
                            var groundingChanged = false
                            for (src in chunk.sources) {
                                if (src.url.isNotBlank() && !collectedSources.containsKey(src.url)) {
                                    collectedSources[src.url] = src
                                    groundingChanged = true
                                }
                            }
                            if (!chunk.searchSuggestionsHtml.isNullOrBlank() &&
                                chunk.searchSuggestionsHtml != latestSuggestionsHtml
                            ) {
                                latestSuggestionsHtml = chunk.searchSuggestionsHtml
                                groundingChanged = true
                            }
                            for (q in chunk.webSearchQueries) {
                                if (q.isNotBlank() && collectedQueries.add(q)) {
                                    groundingChanged = true
                                }
                            }
                            if (groundingChanged) {
                                trySend(
                                    GeminiStreamEvent.GroundingUpdate(
                                        sources = collectedSources.values.toList(),
                                        searchSuggestionsHtml = latestSuggestionsHtml,
                                        webSearchQueries = collectedQueries.toList()
                                    )
                                )
                            }
                        }

                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            if (call.isCanceled()) break
                            val l = line ?: continue
                            when {
                                l.isEmpty() -> flushEvent()
                                l.startsWith("data:") -> {
                                    val payloadLine = l.removePrefix("data:").trimStart()
                                    if (dataBuffer.isNotEmpty()) dataBuffer.append('\n')
                                    dataBuffer.append(payloadLine)
                                }
                            }
                        }
                        if (dataBuffer.isNotEmpty() && !call.isCanceled()) {
                            flushEvent()
                        }

                        if (!call.isCanceled()) {
                            val totalMs = (System.nanoTime() - startNs) / 1_000_000L
                            trySend(
                                GeminiStreamEvent.Completed(
                                    totalLatencyMs = totalMs,
                                    finishReason = latestFinishReason,
                                    usage = latestUsage
                                )
                            )
                        }
                    } catch (e: Exception) {
                        if (!call.isCanceled()) {
                            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                            val safeMsg = SecretRedactor.redact(e.message ?: "Gemini stream interrupted", knownSecrets)
                            trySend(
                                GeminiStreamEvent.Failed(
                                    httpStatus = null,
                                    message = safeMsg,
                                    latencyMs = elapsedMs
                                )
                            )
                        }
                    } finally {
                        close()
                    }
                }
            }
        })

        awaitClose {
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)

    internal fun buildRequestPayload(
        systemPrompt: String,
        historyMessages: List<ChatMessage>,
        temperature: Double?,
        enableThinking: Boolean
    ): JsonObject = buildJsonObject {
        if (systemPrompt.isNotBlank()) {
            put(
                "systemInstruction",
                buildJsonObject {
                    put(
                        "parts",
                        buildJsonArray {
                            add(buildJsonObject { put("text", systemPrompt) })
                        }
                    )
                }
            )
        }

        // Convert conversation history to Gemini contents (alternating user/model turns)
        val normalizedTurns = mutableListOf<Pair<String, MutableList<JsonObject>>>()
        for (msg in historyMessages) {
            val geminiRole = when (msg.role) {
                MessageRole.USER -> "user"
                MessageRole.ASSISTANT -> "model"
                else -> continue
            }
            val parts = buildPartsForMessage(msg)
            if (parts.isEmpty()) continue
            val prev = normalizedTurns.lastOrNull()
            if (prev != null && prev.first == geminiRole) {
                prev.second.addAll(parts)
            } else {
                normalizedTurns.add(geminiRole to parts.toMutableList())
            }
        }
        // Gemini requires the first content entry to have role "user"
        while (normalizedTurns.isNotEmpty() && normalizedTurns.first().first != "user") {
            normalizedTurns.removeAt(0)
        }

        put(
            "contents",
            buildJsonArray {
                for ((role, parts) in normalizedTurns) {
                    add(
                        buildJsonObject {
                            put("role", role)
                            put("parts", JsonArray(parts))
                        }
                    )
                }
            }
        )

        // Native Grounding with Google Search tool
        put(
            "tools",
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("google_search", buildJsonObject { })
                    }
                )
            }
        )

        if (temperature != null || enableThinking) {
            put(
                "generationConfig",
                buildJsonObject {
                    if (temperature != null) {
                        put("temperature", temperature)
                    }
                    if (enableThinking) {
                        put(
                            "thinkingConfig",
                            buildJsonObject {
                                put("includeThoughts", true)
                            }
                        )
                    }
                }
            )
        }
    }

    private fun buildPartsForMessage(msg: ChatMessage): List<JsonObject> {
        val parts = mutableListOf<JsonObject>()
        val textParts = buildString {
            if (msg.content.isNotBlank()) append(msg.content)
            for (att in msg.attachments) {
                if (att.type == AttachmentType.FILE) {
                    if (att.isMetadataOnly || att.textContent.isBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append("[Attached file metadata only: ${att.displayName} (${att.mimeType}, ${att.sizeBytes} bytes)]")
                    } else {
                        if (isNotEmpty()) append("\n\n")
                        append("[Attached file: ${att.displayName}]\n")
                        append(att.textContent)
                    }
                }
            }
        }
        if (textParts.isNotBlank()) {
            parts.add(buildJsonObject { put("text", textParts) })
        }
        for (att in msg.attachments) {
            if (att.type == AttachmentType.IMAGE && att.base64Data.isNotBlank()) {
                parts.add(
                    buildJsonObject {
                        put(
                            "inlineData",
                            buildJsonObject {
                                put("mimeType", att.mimeType.ifBlank { "image/jpeg" })
                                put("data", att.base64Data)
                            }
                        )
                    }
                )
            }
        }
        return parts
    }

    private fun parseGeminiErrorMessage(rawBody: String, httpCode: Int): String {
        val parsed = runCatching {
            val root = json.parseToJsonElement(rawBody) as? JsonObject
            val errObj = root?.get("error") as? JsonObject
            val msg = errObj?.get("message")?.jsonPrimitive?.contentOrNull?.trim()
            val status = errObj?.get("status")?.jsonPrimitive?.contentOrNull?.trim()
            when {
                !msg.isNullOrBlank() && !status.isNullOrBlank() -> "$status ($httpCode): $msg"
                !msg.isNullOrBlank() -> "HTTP $httpCode: $msg"
                else -> null
            }
        }.getOrNull()
        return parsed ?: "Gemini API error (HTTP $httpCode)"
    }

    internal data class ParsedGeminiChunk(
        val contentText: String = "",
        val thoughtText: String = "",
        val sources: List<SearchSource> = emptyList(),
        val searchSuggestionsHtml: String? = null,
        val webSearchQueries: List<String> = emptyList(),
        val finishReason: String? = null,
        val usage: ParsedUsage? = null
    )

    companion object {
        const val NATIVE_GEMINI_V1BETA_BASE = "https://generativelanguage.googleapis.com/v1beta"
        const val GEMINI_API_HOST = "generativelanguage.googleapis.com"
        const val PROVIDER_TAG_GOOGLE_SEARCH = "Google Search"

        /**
         * Returns true ONLY when the configured provider talks directly to Google's official
         * Gemini API host (`https://generativelanguage.googleapis.com`).
         * Gemini models served via OpenRouter, Groq, NVIDIA, Hugging Face, or custom proxies
         * return false and keep the standard WebView search.
         */
        fun isDirectGeminiProvider(provider: ProviderConfig?): Boolean {
            if (provider == null) return false
            return isDirectGeminiHost(provider.baseUrl)
        }

        fun isDirectGeminiHost(baseUrl: String): Boolean {
            val trimmed = baseUrl.trim()
            if (!trimmed.startsWith("https://", ignoreCase = true)) return false
            val host = runCatching { URI(trimmed).host?.lowercase(Locale.US) }.getOrNull() ?: return false
            return host == GEMINI_API_HOST
        }

        fun normalizeModelId(modelId: String): String {
            val clean = modelId.trim()
            return if (clean.startsWith("models/", ignoreCase = true)) {
                clean.substringAfter("models/")
            } else {
                clean
            }
        }

        internal fun parseSseChunk(rawJson: String, json: Json): ParsedGeminiChunk? {
            val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
                ?: return null
            val candidates = root["candidates"] as? JsonArray
            val firstCandidate = candidates?.firstOrNull() as? JsonObject

            val contentSb = StringBuilder()
            val thoughtSb = StringBuilder()
            val parts = (firstCandidate?.get("content") as? JsonObject)?.get("parts") as? JsonArray
            if (parts != null) {
                for (el in parts) {
                    val partObj = el as? JsonObject ?: continue
                    val text = partObj["text"]?.jsonPrimitive?.contentOrNull ?: continue
                    val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                    if (isThought) thoughtSb.append(text) else contentSb.append(text)
                }
            }

            val finishReason = firstCandidate?.get("finishReason")?.jsonPrimitive?.contentOrNull

            val groundingMeta = firstCandidate?.get("groundingMetadata") as? JsonObject
            val suggestionsHtml = (groundingMeta?.get("searchEntryPoint") as? JsonObject)
                ?.get("renderedContent")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.takeIf { it.isNotBlank() }

            val webQueries = (groundingMeta?.get("webSearchQueries") as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf { q -> q.isNotBlank() } }
                .orEmpty()

            val sources = mutableListOf<SearchSource>()
            val chunks = groundingMeta?.get("groundingChunks") as? JsonArray
            if (chunks != null) {
                for (chEl in chunks) {
                    val chObj = chEl as? JsonObject ?: continue
                    val webObj = chObj["web"] as? JsonObject ?: continue
                    val uri = webObj["uri"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf {
                        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
                    } ?: continue
                    val title = webObj["title"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                        ?: runCatching { URI(uri).host ?: uri }.getOrDefault(uri)
                    sources.add(
                        SearchSource(
                            title = title,
                            url = uri,
                            providerTag = PROVIDER_TAG_GOOGLE_SEARCH
                        )
                    )
                }
            }

            val usageObj = root["usageMetadata"] as? JsonObject
            val usage = usageObj?.let { u ->
                val prompt = u["promptTokenCount"]?.jsonPrimitive?.intOrNull
                val completion = u["candidatesTokenCount"]?.jsonPrimitive?.intOrNull
                val total = u["totalTokenCount"]?.jsonPrimitive?.intOrNull
                if (prompt != null || completion != null || total != null) {
                    ParsedUsage(
                        promptTokens = prompt,
                        completionTokens = completion,
                        totalTokens = total
                    )
                } else {
                    null
                }
            }

            return ParsedGeminiChunk(
                contentText = contentSb.toString(),
                thoughtText = thoughtSb.toString(),
                sources = sources,
                searchSuggestionsHtml = suggestionsHtml,
                webSearchQueries = webQueries,
                finishReason = finishReason,
                usage = usage
            )
        }
    }
}
