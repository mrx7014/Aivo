package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.data.remote.dto.ChatCompletionRequestDto
import com.mrx7014.aivo.data.remote.dto.ModelsListResponseDto
import com.mrx7014.aivo.data.remote.dto.RemoteModelDto
import com.mrx7014.aivo.data.remote.dto.UncensoredChatRequestDto
import com.mrx7014.aivo.domain.model.HealthStatus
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
    data class Connected(val httpStatus: Int, val ttfbMs: Long) : ChatStreamEvent
    data class QueueStatus(val state: String, val position: Int? = null) : ChatStreamEvent
    data class ContentDelta(val text: String) : ChatStreamEvent
    data class ReasoningDelta(val text: String) : ChatStreamEvent
    data class ToolCallsReady(val toolCalls: List<ToolCallAccumulator.AccumulatedToolCall>) : ChatStreamEvent
    data class Completed(
        val totalLatencyMs: Long,
        val finishReason: String?,
        val usage: ParsedUsage?
    ) : ChatStreamEvent
    data class Failed(
        val httpStatus: Int?,
        val message: String,
        val isRetryable: Boolean,
        val latencyMs: Long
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
        return "$cleanBase/$cleanPath"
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
        val payload = json.encodeToString(requestDto)

        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(jsonMediaType))
            .applyAuth(apiKey)
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .build()

        return streamSseRequest(request = request, knownSecrets = listOf(apiKey))
    }

    /**
     * Streams directly from the Uncensored Darkweb endpoint (`darkc0de-chat.hf.space/v1/chat/completions`),
     * which accepts `{messages, stream, web}` with no API key header and emits `queue_status` + OpenAI SSE deltas.
     */
    fun streamUncensoredChat(
        requestDto: UncensoredChatRequestDto,
        endpointUrl: String = UNCENSORED_CHAT_URL
    ): Flow<ChatStreamEvent> {
        val payload = json.encodeToString(requestDto)

        val request = Request.Builder()
            .url(endpointUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream")
            .header("Cache-Control", "no-cache")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()

        return streamSseRequest(request = request, knownSecrets = emptyList())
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
                                latencyMs = ttfbMs
                            )
                        )
                        close()
                        return
                    }

                    trySend(ChatStreamEvent.Connected(resp.code, ttfbMs))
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
