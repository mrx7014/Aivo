package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.data.remote.dto.ChatCompletionRequestDto
import com.mrx7014.aivo.data.remote.dto.ModelsListResponseDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelDto
import com.mrx7014.aivo.data.remote.dto.UncensoredChatRequestDto
import com.mrx7014.aivo.domain.model.HealthStatus
import com.mrx7014.aivo.domain.model.SearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class HealthCheckResult(
    val status: HealthStatus,
    val httpStatus: Int?,
    val latencyMs: Long,
    val modelCount: Int? = null,
    val errorMessage: String? = null
)

data class ModelsFetchResult(
    val models: List<RemoteModelDto>,
    val httpStatus: Int,
    val latencyMs: Long
)

sealed interface ChatStreamEvent {
    data class Connected(
        val httpStatus: Int,
        val ttfbMs: Long,
        val rateLimit: RateLimitHeaderSnapshot? = null
    ) : ChatStreamEvent
    data class QueueStatus(val state: String, val position: Int? = null) : ChatStreamEvent
    data class ContentDelta(val text: String) : ChatStreamEvent
    data class ReasoningDelta(val text: String) : ChatStreamEvent
    data class ToolCallsReady(val toolCalls: List<ToolCallAccumulator.AccumulatedToolCall>) : ChatStreamEvent
    data class Citations(val sources: List<SearchSource>) : ChatStreamEvent
    data class Completed(
        val totalLatencyMs: Long,
        val finishReason: String?,
        val usage: ParsedUsage?
    ) : ChatStreamEvent
    data class Failed(
        val httpStatus: Int?,
        val message: String,
        val isRetryable: Boolean,
        val latencyMs: Long,
        val rateLimit: RateLimitHeaderSnapshot? = null
    ) : ChatStreamEvent
}

@Singleton
class OpenAiCompatibleClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    companion object {
        const val UNCENSORED_CHAT_URL = "https://darkc0de-chat.hf.space/v1/chat/completions"
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun buildEndpoint(baseUrl: String, path: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanPath = path.trimStart('/')
        val full = "$cleanBase/$cleanPath"
        if (full.startsWith("http://", ignoreCase = true)) {
            val host = runCatching { java.net.URI(full).host.orEmpty() }.getOrDefault("")
            require(LocalNetworkScanner.isPrivateOrLoopbackHost(host)) {
                "Cleartext HTTP is only allowed for local LAN servers (Ollama / LM Studio). Use HTTPS for public hosts."
            }
        }
        return full
    }

    private fun Request.Builder.applyAuth(apiKey: String): Request.Builder {
        if (apiKey.isNotBlank()) {
            header("Authorization", "Bearer $apiKey")
        }
        return this
    }

    suspend fun checkHealth(baseUrl: String, apiKey: String): HealthCheckResult =
        withContext(Dispatchers.IO) {
            val startNs = System.nanoTime()
            val url = buildEndpoint(baseUrl, "models")
            val request = Request.Builder()
                .url(url)
                .get()
                .applyAuth(apiKey)
                .header("Accept", "application/json")
                .build()

            val shortClient = okHttpClient.newBuilder()
                .callTimeout(15, TimeUnit.SECONDS)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            try {
                shortClient.newCall(request).execute().use { response ->
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    val bodyStr = response.body.string()
                    when {
                        response.isSuccessful -> {
                            val count = runCatching {
                                json.decodeFromString<ModelsListResponseDto>(bodyStr).data.size
                            }.getOrNull()
                            HealthCheckResult(
                                status = HealthStatus.HEALTHY,
                                httpStatus = response.code,
                                latencyMs = latencyMs,
                                modelCount = count
                            )
                        }
                        response.code == 429 || response.code in 500..599 -> {
                            val msg = SecretRedactor.redact(
                                SseStreamParser.parseErrorMessage(bodyStr, response.code),
                                listOf(apiKey)
                            )
                            HealthCheckResult(
                                status = HealthStatus.DEGRADED,
                                httpStatus = response.code,
                                latencyMs = latencyMs,
                                errorMessage = msg
                            )
                        }
                        else -> {
                            val msg = SecretRedactor.redact(
                                SseStreamParser.parseErrorMessage(bodyStr, response.code),
                                listOf(apiKey)
                            )
                            HealthCheckResult(
                                status = HealthStatus.ERROR,
                                httpStatus = response.code,
                                latencyMs = latencyMs,
                                errorMessage = msg
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                val safeMsg = SecretRedactor.redact(e.message ?: e.javaClass.simpleName, listOf(apiKey))
                HealthCheckResult(
                    status = HealthStatus.ERROR,
                    httpStatus = null,
                    latencyMs = latencyMs,
                    errorMessage = safeMsg
                )
            }
        }

    suspend fun fetchModels(baseUrl: String, apiKey: String): Result<ModelsFetchResult> =
        withContext(Dispatchers.IO) {
            val startNs = System.nanoTime()
            val url = buildEndpoint(baseUrl, "models")
            val request = Request.Builder()
                .url(url)
                .get()
                .applyAuth(apiKey)
                .header("Accept", "application/json")
                .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                    val bodyStr = response.body.string()
                    if (!response.isSuccessful) {
                        val msg = SecretRedactor.redact(
                            SseStreamParser.parseErrorMessage(bodyStr, response.code),
                            listOf(apiKey)
                        )
                        return@withContext Result.failure(IOException(msg))
                    }
                    val parsed = json.decodeFromString<ModelsListResponseDto>(bodyStr)
                    Result.success(
                        ModelsFetchResult(
                            models = parsed.data,
                            httpStatus = response.code,
                            latencyMs = latencyMs
                        )
                    )
                }
            } catch (e: Exception) {
                val safeMsg = SecretRedactor.redact(e.message ?: "Failed to fetch models", listOf(apiKey))
                Result.failure(IOException(safeMsg, e))
            }
        }

    fun streamChat(
        baseUrl: String,
        apiKey: String,
        requestDto: ChatCompletionRequestDto
    ): Flow<ChatStreamEvent> {
        val url = buildEndpoint(baseUrl, "chat/completions")
        return streamOpenAiDirectEndpoint(url, apiKey, requestDto)
    }

    /**
     * Streams an OpenAI-compatible completion directly to a fully-qualified `/chat/completions` URL.
     */
    fun streamOpenAiDirectEndpoint(
        endpointUrl: String,
        apiKey: String,
        requestDto: ChatCompletionRequestDto
    ): Flow<ChatStreamEvent> {
        val payload = json.encodeToString(requestDto)

        val request = Request.Builder()
            .url(endpointUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .applyAuth(apiKey)
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()

        return streamSseRequest(request = request, knownSecrets = listOf(apiKey).filter { it.isNotBlank() })
    }

    /**
     * Streams directly from an Uncensored Darklink endpoint (e.g. `darkc0de-chat.hf.space/v1/chat/completions`),
     * which accepts `{messages, stream, web}` and emits `queue_status` + OpenAI SSE deltas.
     */
    fun streamUncensoredChat(
        requestDto: UncensoredChatRequestDto,
        endpointUrl: String = UNCENSORED_CHAT_URL,
        apiKey: String = ""
    ): Flow<ChatStreamEvent> {
        val payload = json.encodeToString(requestDto)

        val request = Request.Builder()
            .url(endpointUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .applyAuth(apiKey)
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()

        return streamSseRequest(request = request, knownSecrets = listOf(apiKey).filter { it.isNotBlank() })
    }

    /**
     * Invokes a standard Gradio 4/5/6 Hugging Face Space (`/gradio_api/info` + `/gradio_api/call/<fn>`)
     * and streams text or generated image Markdown back as standard [ChatStreamEvent]s.
     */
    fun streamGradioSpaceChat(
        spaceBaseUrl: String,
        prompt: String,
        apiKey: String = "",
        preferredEndpoint: String? = null
    ): Flow<ChatStreamEvent> = callbackFlow {
        val startNs = System.nanoTime()
        val secrets = listOf(apiKey).filter { it.isNotBlank() }
        val host = spaceBaseUrl.trim().trimEnd('/')
            .removeSuffix("/v1/chat/completions")
            .removeSuffix("/v1")
            .substringBefore("/gradio_api/")
            .trimEnd('/')

        val client = okHttpClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()

        try {
            // 1. Discover Gradio API schema
            val infoUrls = listOf("$host/gradio_api/info", "$host/info")
            var schemaRoot: kotlinx.serialization.json.JsonObject? = null
            var apiPrefix = "/gradio_api"
            for (u in infoUrls) {
                val req = Request.Builder()
                    .url(u)
                    .get()
                    .applyAuth(apiKey)
                    .header("Accept", "application/json")
                    .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                    .build()
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            schemaRoot = json.parseToJsonElement(resp.body.string()) as? kotlinx.serialization.json.JsonObject
                            apiPrefix = if (u.contains("/gradio_api/")) "/gradio_api" else ""
                        }
                    }
                }
                if (schemaRoot != null) break
            }

            val named = schemaRoot?.get("named_endpoints") as? kotlinx.serialization.json.JsonObject
            if (named.isNullOrEmpty()) {
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                trySend(
                    ChatStreamEvent.Failed(
                        httpStatus = 404,
                        message = "This Hugging Face Space does not expose a compatible OpenAI /v1/chat/completions or Gradio API.",
                        isRetryable = false,
                        latencyMs = ms
                    )
                )
                close()
                return@callbackFlow
            }

            // 2. Pick best callable endpoint accepting text input
            val chosenName = preferredEndpoint?.takeIf { named.containsKey(it) }
                ?: listOf("/chat", "/respond", "/generate", "/infer", "/predict", "/run", "/submit")
                    .firstNotNullOfOrNull { pref ->
                        named.keys.firstOrNull { key ->
                            key.equals(pref, ignoreCase = true) || key.lowercase().contains(pref.removePrefix("/"))
                        }
                    }
                ?: named.keys.first()

            val endpointSchema = named[chosenName] as? kotlinx.serialization.json.JsonObject
            val paramsArr = endpointSchema?.get("parameters") as? kotlinx.serialization.json.JsonArray
            val dataArray = kotlinx.serialization.json.buildJsonArray {
                var promptInjected = false
                paramsArr?.forEach { el ->
                    val pObj = el as? kotlinx.serialization.json.JsonObject
                    val comp = (pObj?.get("component") as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty().lowercase()
                    val pName = (pObj?.get("parameter_name") as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty().lowercase()
                    val isPromptCandidate = !promptInjected && (
                        comp.contains("textbox") || comp.contains("multimodal") ||
                            pName.contains("prompt") || pName.contains("message") || pName == "text"
                        )
                    if (isPromptCandidate) {
                        add(kotlinx.serialization.json.JsonPrimitive(prompt))
                        promptInjected = true
                    } else if (pObj?.get("parameter_has_default")?.toString() == "true" && pObj["parameter_default"] != null) {
                        add(pObj["parameter_default"]!!)
                    } else {
                        add(kotlinx.serialization.json.JsonNull)
                    }
                }
                if (!promptInjected && paramsArr.isNullOrEmpty()) {
                    add(kotlinx.serialization.json.JsonPrimitive(prompt))
                }
            }

            // 3. Submit job to POST {host}{apiPrefix}/call{chosenName}
            val callUrl = "$host$apiPrefix/call$chosenName"
            val callPayload = kotlinx.serialization.json.buildJsonObject {
                put("data", dataArray)
            }.toString()

            val postReq = Request.Builder()
                .url(callUrl)
                .post(callPayload.toRequestBody(jsonMediaType))
                .applyAuth(apiKey)
                .header("Accept", "application/json")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .build()

            var eventId: String? = null
            client.newCall(postReq).execute().use { resp ->
                val body = resp.body.string()
                if (!resp.isSuccessful) {
                    val ms = (System.nanoTime() - startNs) / 1_000_000L
                    trySend(
                        ChatStreamEvent.Failed(
                            httpStatus = resp.code,
                            message = SecretRedactor.redact("Gradio call HTTP ${resp.code}: ${body.take(220)}", secrets),
                            isRetryable = resp.code >= 500 || resp.code == 429,
                            latencyMs = ms
                        )
                    )
                    close()
                    return@callbackFlow
                }
                val root = runCatching { json.parseToJsonElement(body) as? kotlinx.serialization.json.JsonObject }.getOrNull()
                eventId = (root?.get("event_id") as? kotlinx.serialization.json.JsonPrimitive)?.content
            }

            if (eventId.isNullOrBlank()) {
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                trySend(
                    ChatStreamEvent.Failed(
                        httpStatus = 502,
                        message = "Gradio Space did not return an event_id.",
                        isRetryable = true,
                        latencyMs = ms
                    )
                )
                close()
                return@callbackFlow
            }

            trySend(ChatStreamEvent.QueueStatus("running"))

            // 4. Stream SSE from GET {host}{apiPrefix}/call{chosenName}/{eventId}
            val streamReq = Request.Builder()
                .url("$callUrl/$eventId")
                .get()
                .applyAuth(apiKey)
                .header("Accept", "text/event-stream")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .build()

            val streamCall = client.newCall(streamReq)
            streamCall.execute().use { resp ->
                val ttfbMs = (System.nanoTime() - startNs) / 1_000_000L
                if (!resp.isSuccessful) {
                    val err = SecretRedactor.redact(resp.body.string().take(240), secrets)
                    trySend(ChatStreamEvent.Failed(resp.code, "Gradio stream HTTP ${resp.code}: $err", true, ttfbMs))
                    close()
                    return@callbackFlow
                }
                trySend(ChatStreamEvent.Connected(resp.code, ttfbMs))
                val source = resp.body.source()
                var currentEvent = ""
                val emitted = StringBuilder()

                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    when {
                        line.startsWith("event:") -> currentEvent = line.removePrefix("event:").trim()
                        line.startsWith("data:") -> {
                            val dataStr = line.removePrefix("data:").trim()
                            if (currentEvent.equals("error", ignoreCase = true)) {
                                val ms = (System.nanoTime() - startNs) / 1_000_000L
                                trySend(
                                    ChatStreamEvent.Failed(
                                        httpStatus = 500,
                                        message = SecretRedactor.redact("Space error: ${dataStr.take(260)}", secrets),
                                        isRetryable = false,
                                        latencyMs = ms
                                    )
                                )
                                close()
                                return@callbackFlow
                            }
                            if (currentEvent.equals("heartbeat", ignoreCase = true)) continue
                            val parsedText = extractGradioOutputText(dataStr, host)
                            if (parsedText.isNotBlank()) {
                                val delta = if (parsedText.startsWith(emitted.toString())) {
                                    parsedText.substring(emitted.length)
                                } else {
                                    if (emitted.isNotEmpty()) "\n\n$parsedText" else parsedText
                                }
                                if (delta.isNotEmpty()) {
                                    emitted.append(delta)
                                    trySend(ChatStreamEvent.ContentDelta(delta))
                                }
                            }
                            if (currentEvent.equals("complete", ignoreCase = true)) break
                        }
                    }
                }

                val totalMs = (System.nanoTime() - startNs) / 1_000_000L
                trySend(ChatStreamEvent.Completed(totalLatencyMs = totalMs, finishReason = "stop", usage = null))
            }
        } catch (e: Exception) {
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            trySend(
                ChatStreamEvent.Failed(
                    httpStatus = null,
                    message = SecretRedactor.redact(e.message ?: "Gradio request failed", secrets),
                    isRetryable = true,
                    latencyMs = ms
                )
            )
        } finally {
            close()
        }
        awaitClose {}
    }.flowOn(Dispatchers.IO)

    private fun extractGradioOutputText(dataJson: String, spaceHost: String): String {
        val el = runCatching { json.parseToJsonElement(dataJson) }.getOrNull() ?: return ""
        val parts = mutableListOf<String>()

        fun walk(node: kotlinx.serialization.json.JsonElement) {
            when (node) {
                is kotlinx.serialization.json.JsonPrimitive -> {
                    if (node.isString) {
                        val s = node.content.trim()
                        if (s.isNotEmpty() && !s.startsWith("/tmp/")) parts.add(s)
                    }
                }
                is kotlinx.serialization.json.JsonObject -> {
                    val url = (node["url"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim()
                    val path = (node["path"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.trim()
                    if (!url.isNullOrBlank() && (url.startsWith("http://") || url.startsWith("https://"))) {
                        parts.add("![Generated output]($url)\n\n$url")
                    } else if (!path.isNullOrBlank() && (path.endsWith(".png", true) || path.endsWith(".jpg", true) || path.endsWith(".webp", true))) {
                        val resolved = "$spaceHost/gradio_api/file=$path"
                        parts.add("![Generated output]($resolved)\n\n$resolved")
                    } else {
                        node["value"]?.let { walk(it) }
                    }
                }
                is kotlinx.serialization.json.JsonArray -> {
                    node.forEach { walk(it) }
                }
            }
        }

        walk(el)
        return parts.distinct().joinToString("\n\n").trim()
    }

    private fun streamSseRequest(
        request: Request,
        knownSecrets: List<String>
    ): Flow<ChatStreamEvent> = callbackFlow {
        val startNs = System.nanoTime()

        val streamingClient = okHttpClient.newBuilder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()

        val call = streamingClient.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (call.isCanceled()) {
                    close()
                    return
                }
                val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                val safeMsg = SecretRedactor.redact(e.message ?: "Network error", knownSecrets)
                trySend(
                    ChatStreamEvent.Failed(
                        httpStatus = null,
                        message = safeMsg,
                        isRetryable = true,
                        latencyMs = latencyMs
                    )
                )
                close()
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    val ttfbMs = (System.nanoTime() - startNs) / 1_000_000L
                    val rateLimit = RateLimitHeaderParser.parse(resp.headers)
                    if (!resp.isSuccessful) {
                        val errBody = runCatching { resp.body.string() }.getOrDefault("")
                        val safeMsg = SecretRedactor.redact(
                            SseStreamParser.parseErrorMessage(errBody, resp.code),
                            knownSecrets
                        )
                        val retryable = resp.code == 408 || resp.code == 429 || resp.code in 500..599
                        trySend(
                            ChatStreamEvent.Failed(
                                httpStatus = resp.code,
                                message = safeMsg,
                                isRetryable = retryable,
                                latencyMs = ttfbMs,
                                rateLimit = rateLimit
                            )
                        )
                        close()
                        return
                    }

                    trySend(ChatStreamEvent.Connected(resp.code, ttfbMs, rateLimit))
                    val body = resp.body

                    val contentType = resp.header("Content-Type").orEmpty()
                    val toolAccumulator = ToolCallAccumulator()
                    val thinkSplitter = ThinkTagSplitter()
                    var lastFinishReason: String? = null
                    var lastUsage: ParsedUsage? = null

                    try {
                        if (contentType.contains("application/json", ignoreCase = true) &&
                            !contentType.contains("text/event-stream", ignoreCase = true)
                        ) {
                            val raw = body.string()
                            when (val parsed = SseStreamParser.parseJsonPayload(raw)) {
                                is SseParsedEvent.QueueStatus -> {
                                    trySend(ChatStreamEvent.QueueStatus(parsed.state, parsed.position))
                                }
                                is SseParsedEvent.Delta -> {
                                    parsed.reasoning?.takeIf { it.isNotEmpty() }?.let {
                                        trySend(ChatStreamEvent.ReasoningDelta(it))
                                    }
                                    parsed.content?.let { rawContent ->
                                        val split = thinkSplitter.push(rawContent)
                                        if (split.reasoning.isNotEmpty()) trySend(ChatStreamEvent.ReasoningDelta(split.reasoning))
                                        if (split.visible.isNotEmpty()) trySend(ChatStreamEvent.ContentDelta(split.visible))
                                    }
                                    parsed.toolCallDeltas.forEach { toolAccumulator.append(it) }
                                    if (parsed.urlCitations.isNotEmpty()) {
                                        trySend(ChatStreamEvent.Citations(parsed.urlCitations))
                                    }
                                    lastFinishReason = parsed.finishReason
                                    lastUsage = parsed.usage
                                }
                                is SseParsedEvent.Error -> {
                                    val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                                    trySend(
                                        ChatStreamEvent.Failed(
                                            httpStatus = resp.code,
                                            message = SecretRedactor.redact(parsed.message, knownSecrets),
                                            isRetryable = true,
                                            latencyMs = latencyMs
                                        )
                                    )
                                    close()
                                    return
                                }
                                else -> Unit
                            }
                        } else {
                            val source = body.source()
                            while (!source.exhausted() && !call.isCanceled()) {
                                val line = source.readUtf8Line() ?: break
                                when (val parsed = SseStreamParser.parseLine(line)) {
                                    SseParsedEvent.Ignore -> Unit
                                    SseParsedEvent.Done -> break
                                    is SseParsedEvent.QueueStatus -> {
                                        trySend(ChatStreamEvent.QueueStatus(parsed.state, parsed.position))
                                    }
                                    is SseParsedEvent.Error -> {
                                        val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                                        trySend(
                                            ChatStreamEvent.Failed(
                                                httpStatus = resp.code,
                                                message = SecretRedactor.redact(parsed.message, knownSecrets),
                                                isRetryable = true,
                                                latencyMs = latencyMs
                                            )
                                        )
                                        close()
                                        return
                                    }
                                    is SseParsedEvent.Delta -> {
                                        parsed.reasoning?.takeIf { it.isNotEmpty() }?.let {
                                            trySend(ChatStreamEvent.ReasoningDelta(it))
                                        }
                                        parsed.content?.let { rawContent ->
                                            val split = thinkSplitter.push(rawContent)
                                            if (split.reasoning.isNotEmpty()) trySend(ChatStreamEvent.ReasoningDelta(split.reasoning))
                                            if (split.visible.isNotEmpty()) trySend(ChatStreamEvent.ContentDelta(split.visible))
                                        }
                                        parsed.toolCallDeltas.forEach { toolAccumulator.append(it) }
                                        if (parsed.urlCitations.isNotEmpty()) {
                                            trySend(ChatStreamEvent.Citations(parsed.urlCitations))
                                        }
                                        if (parsed.finishReason != null) lastFinishReason = parsed.finishReason
                                        if (parsed.usage != null) lastUsage = parsed.usage
                                    }
                                }
                            }
                        }

                        val tail = thinkSplitter.flush()
                        if (tail.reasoning.isNotEmpty()) trySend(ChatStreamEvent.ReasoningDelta(tail.reasoning))
                        if (tail.visible.isNotEmpty()) trySend(ChatStreamEvent.ContentDelta(tail.visible))

                        if (toolAccumulator.hasAny()) {
                            trySend(ChatStreamEvent.ToolCallsReady(toolAccumulator.buildList()))
                        }

                        val totalMs = (System.nanoTime() - startNs) / 1_000_000L
                        trySend(
                            ChatStreamEvent.Completed(
                                totalLatencyMs = totalMs,
                                finishReason = lastFinishReason,
                                usage = lastUsage
                            )
                        )
                    } catch (e: IOException) {
                        if (!call.isCanceled()) {
                            val latencyMs = (System.nanoTime() - startNs) / 1_000_000L
                            val safeMsg = SecretRedactor.redact(e.message ?: "Stream interrupted", knownSecrets)
                            trySend(
                                ChatStreamEvent.Failed(
                                    httpStatus = resp.code,
                                    message = safeMsg,
                                    isRetryable = true,
                                    latencyMs = latencyMs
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
}
