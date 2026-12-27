package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.core.preferences.HuggingFaceLinkKind
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.UncensoredApiMode
import com.mrx7014.aivo.domain.model.ProviderPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class EndpointTestResult(
    val success: Boolean,
    val summary: String,
    val detailsLog: String,
    val httpStatus: Int? = null,
    val latencyMs: Long = 0L,
    val resolvedName: String? = null,
    val resolvedBaseUrl: String? = null,
    val resolvedEndpointUrl: String? = null,
    val resolvedModelId: String? = null,
    val resolvedApiMode: String? = null,
    val resolvedDescription: String? = null
)

/**
 * Resolves all Hugging Face link formats (Spaces, .hf.space, Blogs, Model Repos, Router)
 * and runs live diagnostic tests against any provider/model endpoint with detailed output.
 */
@Singleton
class EndpointTester @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun testClient(): OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    /**
     * Resolves a Hugging Face Space or Blog URL live if needed (e.g. querying `/api/spaces/...`
     * or scanning a `/blog/...` article for embedded API endpoints and model IDs).
     */
    suspend fun resolveInputLive(
        rawUrl: String,
        customName: String = "",
        customModelId: String = "",
        apiKey: String = ""
    ): Pair<com.mrx7014.aivo.core.preferences.ParsedHuggingFaceLink?, List<String>> =
        withContext(Dispatchers.IO) {
            val log = mutableListOf<String>()
            val initial = HuggingFaceUrlParser.parse(rawUrl, customName, customModelId)
                ?: return@withContext null to listOf("Invalid URL format: '$rawUrl'")

            val client = testClient()
            val secrets = listOf(apiKey).filter { it.isNotBlank() }

            when (initial.kind) {
                HuggingFaceLinkKind.SPACE_PAGE -> {
                    val repoId = initial.spaceRepoId
                    if (!repoId.isNullOrBlank()) {
                        val metaUrl = "https://huggingface.co/api/spaces/$repoId"
                        log.add("> Resolving HF Space metadata: $metaUrl")
                        runCatching {
                            val req = Request.Builder()
                                .url(metaUrl)
                                .get()
                                .header("Accept", "application/json")
                                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                                .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                                .build()
                            client.newCall(req).execute().use { resp ->
                                val body = resp.body.string()
                                if (resp.isSuccessful) {
                                    val root = json.parseToJsonElement(body).jsonObject
                                    val hostUrl = root["host"]?.jsonPrimitive?.contentOrNull?.trimEnd('/')
                                    val sdk = root["sdk"]?.jsonPrimitive?.contentOrNull ?: "unknown"
                                    val runtimeStage = root["runtime"]?.let { it as? JsonObject }
                                        ?.get("stage")?.jsonPrimitive?.contentOrNull ?: "UNKNOWN"
                                    val card = root["cardData"] as? JsonObject
                                    val title = card?.get("title")?.jsonPrimitive?.contentOrNull
                                    val shortDesc = card?.get("short_description")?.jsonPrimitive?.contentOrNull
                                    log.add("  ✓ Space SDK=$sdk · Runtime=$runtimeStage")
                                    if (!hostUrl.isNullOrBlank()) {
                                        log.add("  ✓ Authoritative host: $hostUrl")
                                    }
                                    val resolvedBase = hostUrl ?: initial.baseUrl
                                    val resolvedName = customName.trim().ifBlank { title ?: initial.suggestedName }
                                    val resolvedDesc = shortDesc?.takeIf { it.isNotBlank() }
                                        ?: "Hugging Face Space ($repoId) · SDK: $sdk · Stage: $runtimeStage"
                                    return@withContext initial.copy(
                                        suggestedName = resolvedName,
                                        baseUrl = resolvedBase,
                                        endpointUrl = "$resolvedBase/v1/chat/completions",
                                        description = resolvedDesc
                                    ) to log
                                } else {
                                    log.add("  ! Space metadata HTTP ${resp.code} — using deterministic host ${initial.baseUrl}")
                                }
                            }
                        }.onFailure { err ->
                            log.add("  ! Metadata lookup skipped: ${SecretRedactor.redact(err.message ?: "error", secrets)}")
                        }
                    }
                    initial to log
                }

                HuggingFaceLinkKind.BLOG_POST -> {
                    log.add("> Scanning HF Blog page for API / Space endpoints: ${initial.sourceUrl}")
                    runCatching {
                        val req = Request.Builder()
                            .url(initial.sourceUrl)
                            .get()
                            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                            .build()
                        client.newCall(req).execute().use { resp ->
                            val html = resp.body.string()
                            if (resp.isSuccessful) {
                                val extracted = HuggingFaceUrlParser.extractFromBlogHtml(
                                    html = html,
                                    blogUrl = initial.sourceUrl,
                                    customName = customName
                                )
                                if (extracted != null) {
                                    log.add("  ✓ Discovered endpoint: ${extracted.endpointUrl}")
                                    if (extracted.suggestedModelId.isNotBlank()) {
                                        log.add("  ✓ Discovered model ID: ${extracted.suggestedModelId}")
                                    }
                                    val finalModel = customModelId.trim().ifBlank { extracted.suggestedModelId }
                                    return@withContext extracted.copy(suggestedModelId = finalModel) to log
                                } else {
                                    log.add("  ! No direct OpenAI / Space endpoint found inside this blog article.")
                                }
                            } else {
                                log.add("  ✗ Failed to load blog page (HTTP ${resp.code})")
                            }
                        }
                    }.onFailure { err ->
                        log.add("  ✗ Blog fetch failed: ${SecretRedactor.redact(err.message ?: "network error", secrets)}")
                    }
                    initial to log
                }

                else -> initial to log
            }
        }

    /**
     * Tests any provider/model configuration (Hugging Face Space/Blog/Model, NVIDIA, OpenRouter,
     * Groq, Google Gemini, or Custom OpenAI-compatible URL) and returns detailed diagnostics.
     */
    suspend fun testEndpoint(
        preset: ProviderPreset,
        rawUrl: String,
        modelId: String,
        apiKey: String,
        customName: String = ""
    ): EndpointTestResult = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val secrets = listOf(apiKey).filter { it.isNotBlank() }
        val log = mutableListOf<String>()

        val effectiveRawUrl = rawUrl.trim().ifBlank { preset.defaultBaseUrl }
        val (resolved, resolveLogs) = resolveInputLive(
            rawUrl = effectiveRawUrl,
            customName = customName,
            customModelId = modelId,
            apiKey = apiKey
        )
        log.addAll(resolveLogs)

        if (resolved == null) {
            return@withContext EndpointTestResult(
                success = false,
                summary = "Invalid URL",
                detailsLog = log.joinToString("\n"),
                latencyMs = (System.nanoTime() - startNs) / 1_000_000L
            )
        }

        val effectiveModel = modelId.trim().ifBlank { resolved.suggestedModelId }
        val client = testClient()

        log.add("> Provider: ${preset.displayName}")
        log.add("> Base URL: ${resolved.baseUrl}")
        log.add("> Chat Endpoint: ${resolved.endpointUrl}")
        if (effectiveModel.isNotBlank()) log.add("> Model ID: $effectiveModel")

        // Branch A: Hugging Face Space or .hf.space — probe OpenAI /v1/chat/completions AND Gradio API
        val isSpaceCandidate = resolved.kind == HuggingFaceLinkKind.SPACE_PAGE ||
            resolved.kind == HuggingFaceLinkKind.HF_SPACE_HOST ||
            resolved.baseUrl.contains(".hf.space", ignoreCase = true)

        if (isSpaceCandidate) {
            val spaceHost = resolved.baseUrl.removeSuffix("/v1").trimEnd('/')
            // 1. Check Gradio API info first (non-invasive GET)
            val gradioInfo = probeGradioInfo(client, spaceHost, apiKey, log)

            // 2. Check OpenAI /v1/chat/completions or darklink endpoint
            val openaiOutcome = probeChatCompletion(
                client = client,
                endpointUrl = resolved.endpointUrl,
                modelId = effectiveModel,
                apiKey = apiKey,
                sendModelField = effectiveModel.isNotBlank(),
                log = log,
                secrets = secrets
            )

            val totalMs = (System.nanoTime() - startNs) / 1_000_000L

            if (openaiOutcome.success) {
                val detectedMode = if (spaceHost.contains("darkc0de-chat.hf.space", ignoreCase = true)) {
                    UncensoredApiMode.DARKLINK
                } else {
                    UncensoredApiMode.OPENAI
                }
                return@withContext EndpointTestResult(
                    success = true,
                    summary = "Connected (HTTP ${openaiOutcome.httpStatus} · ${totalMs}ms)",
                    detailsLog = log.joinToString("\n"),
                    httpStatus = openaiOutcome.httpStatus,
                    latencyMs = totalMs,
                    resolvedName = resolved.suggestedName,
                    resolvedBaseUrl = resolved.baseUrl,
                    resolvedEndpointUrl = resolved.endpointUrl,
                    resolvedModelId = effectiveModel,
                    resolvedApiMode = detectedMode,
                    resolvedDescription = resolved.description
                )
            }

            if (gradioInfo != null) {
                log.add("✓ Gradio Space API ready (${gradioInfo.endpoints.size} endpoints detected: ${gradioInfo.endpoints.take(5).joinToString(", ")})")
                if (gradioInfo.selectedEndpoint != null) {
                    log.add("  Selected callable endpoint: ${gradioInfo.selectedEndpoint} (${gradioInfo.capabilityNote})")
                }
                return@withContext EndpointTestResult(
                    success = true,
                    summary = "Gradio Space online (${gradioInfo.capabilityNote} · ${totalMs}ms)",
                    detailsLog = log.joinToString("\n"),
                    httpStatus = 200,
                    latencyMs = totalMs,
                    resolvedName = resolved.suggestedName,
                    resolvedBaseUrl = spaceHost,
                    resolvedEndpointUrl = "$spaceHost/gradio_api/call${gradioInfo.selectedEndpoint ?: "/predict"}",
                    resolvedModelId = effectiveModel,
                    resolvedApiMode = UncensoredApiMode.GRADIO_SPACE,
                    resolvedDescription = "${resolved.description} Gradio endpoint: ${gradioInfo.selectedEndpoint ?: "auto"}."
                )
            }

            // Neither OpenAI nor Gradio responded successfully
            return@withContext EndpointTestResult(
                success = false,
                summary = openaiOutcome.summary,
                detailsLog = log.joinToString("\n"),
                httpStatus = openaiOutcome.httpStatus,
                latencyMs = totalMs,
                resolvedName = resolved.suggestedName,
                resolvedBaseUrl = resolved.baseUrl,
                resolvedEndpointUrl = resolved.endpointUrl,
                resolvedModelId = effectiveModel,
                resolvedApiMode = resolved.apiMode,
                resolvedDescription = resolved.description
            )
        }

        // Branch B: Standard OpenAI-compatible API (NVIDIA, OpenRouter, Groq, Google, HF Router, Custom, Discovered Blog API)
        // Step 1: Check GET /models for catalog/auth visibility
        val modelsUrl = "${resolved.baseUrl.trimEnd('/')}/models"
        log.add("> Checking GET $modelsUrl")
        var modelsStatus: Int? = null
        var availableSampleModels = emptyList<String>()
        runCatching {
            val req = Request.Builder()
                .url(modelsUrl)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                .build()
            client.newCall(req).execute().use { resp ->
                modelsStatus = resp.code
                val body = resp.body.string()
                if (resp.isSuccessful) {
                    val ids = extractModelIds(body)
                    availableSampleModels = ids.take(5)
                    log.add("  ✓ GET /models HTTP ${resp.code} (${ids.size} models available)")
                    if (effectiveModel.isNotBlank() && ids.isNotEmpty()) {
                        val exact = ids.any { it.equals(effectiveModel, ignoreCase = true) }
                        log.add(
                            if (exact) "  ✓ Model '$effectiveModel' confirmed in catalog"
                            else "  ! Model '$effectiveModel' not listed in /models (testing chat endpoint directly…)"
                        )
                    }
                } else {
                    val err = SecretRedactor.redact(SseStreamParser.parseErrorMessage(body, resp.code), secrets)
                    log.add("  ! GET /models HTTP ${resp.code}: $err")
                }
            }
        }.onFailure { err ->
            log.add("  ! GET /models failed: ${SecretRedactor.redact(err.message ?: err.javaClass.simpleName, secrets)}")
        }

        // Step 2: Live POST /chat/completions ping (if modelId is provided, or using first catalog model)
        val testModelId = effectiveModel.ifBlank { availableSampleModels.firstOrNull().orEmpty() }
        if (testModelId.isBlank()) {
            val totalMs = (System.nanoTime() - startNs) / 1_000_000L
            val ok = modelsStatus != null && modelsStatus in 200..299
            if (!ok) {
                log.add("✗ Provide a Model ID (e.g. ${preset.modelPlaceholder}) to test chat completions.")
            } else {
                log.add("✓ Endpoint reachable via /models. Enter a Model ID to send a live completion test.")
            }
            return@withContext EndpointTestResult(
                success = ok,
                summary = if (ok) "Endpoint reachable (HTTP $modelsStatus · ${totalMs}ms)" else "Model ID required or auth failed",
                detailsLog = log.joinToString("\n"),
                httpStatus = modelsStatus,
                latencyMs = totalMs,
                resolvedName = resolved.suggestedName,
                resolvedBaseUrl = resolved.baseUrl,
                resolvedEndpointUrl = resolved.endpointUrl,
                resolvedModelId = testModelId,
                resolvedApiMode = UncensoredApiMode.OPENAI,
                resolvedDescription = resolved.description
            )
        }

        val chatOutcome = probeChatCompletion(
            client = client,
            endpointUrl = resolved.endpointUrl,
            modelId = testModelId,
            apiKey = apiKey,
            sendModelField = true,
            log = log,
            secrets = secrets
        )
        if (!chatOutcome.success && availableSampleModels.isNotEmpty() && chatOutcome.httpStatus == 404) {
            log.add("  Hint: Available models include: ${availableSampleModels.joinToString(", ")}")
        }
        val totalMs = (System.nanoTime() - startNs) / 1_000_000L
        EndpointTestResult(
            success = chatOutcome.success,
            summary = if (chatOutcome.success) {
                "Working! HTTP ${chatOutcome.httpStatus} · ${totalMs}ms"
            } else {
                chatOutcome.summary
            },
            detailsLog = log.joinToString("\n"),
            httpStatus = chatOutcome.httpStatus ?: modelsStatus,
            latencyMs = totalMs,
            resolvedName = resolved.suggestedName,
            resolvedBaseUrl = resolved.baseUrl,
            resolvedEndpointUrl = resolved.endpointUrl,
            resolvedModelId = testModelId,
            resolvedApiMode = UncensoredApiMode.OPENAI,
            resolvedDescription = resolved.description
        )
    }

    private data class ChatProbeOutcome(
        val success: Boolean,
        val httpStatus: Int?,
        val summary: String
    )

    private fun probeChatCompletion(
        client: OkHttpClient,
        endpointUrl: String,
        modelId: String,
        apiKey: String,
        sendModelField: Boolean,
        log: MutableList<String>,
        secrets: List<String>
    ): ChatProbeOutcome {
        log.add("> Testing POST $endpointUrl")
        val payload = buildJsonObject {
            if (sendModelField && modelId.isNotBlank()) {
                put("model", modelId)
            }
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", "Reply with OK")
                        }
                    )
                }
            )
            put("max_tokens", 16)
            put("stream", false)
        }.toString()

        val req = Request.Builder()
            .url(endpointUrl)
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json, text/event-stream")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                val contentType = resp.header("Content-Type").orEmpty()
                val rawBody = if (contentType.contains("text/event-stream", ignoreCase = true)) {
                    // Read only the first ~2KB of an SSE stream so test stays fast
                    val source = resp.body.source()
                    val sb = StringBuilder()
                    var lines = 0
                    while (!source.exhausted() && lines < 12 && sb.length < 2048) {
                        val line = source.readUtf8Line() ?: break
                        sb.appendLine(line)
                        lines++
                        if (line.contains("[DONE]")) break
                    }
                    sb.toString()
                } else {
                    resp.body.string()
                }

                if (resp.isSuccessful) {
                    val sample = extractSampleReply(rawBody).take(140)
                    log.add("  ✓ HTTP ${resp.code} OK")
                    if (sample.isNotBlank()) {
                        log.add("  ✓ Sample reply: \"$sample\"")
                    }
                    ChatProbeOutcome(true, resp.code, "Connected (HTTP ${resp.code})")
                } else {
                    val parsedErr = SecretRedactor.redact(
                        SseStreamParser.parseErrorMessage(rawBody, resp.code),
                        secrets
                    )
                    log.add("  ✗ HTTP ${resp.code}: $parsedErr")
                    val hint = when (resp.code) {
                        401 -> "Hint: Missing or invalid API key / token."
                        403 -> "Hint: Key lacks permission or endpoint blocked access."
                        404 -> "Hint: Path or Model ID not found on this server."
                        422 -> "Hint: Server rejected request schema or model parameter."
                        429 -> "Hint: Rate limit or quota exceeded — retry later."
                        502, 503, 504 -> "Hint: Server/Space is starting up, sleeping, or overloaded."
                        else -> ""
                    }
                    if (hint.isNotBlank()) log.add("  $hint")
                    ChatProbeOutcome(false, resp.code, "HTTP ${resp.code}: ${parsedErr.take(80)}")
                }
            }
        } catch (e: Exception) {
            val msg = SecretRedactor.redact(e.message ?: e.javaClass.simpleName, secrets)
            log.add("  ✗ Connection error: $msg")
            ChatProbeOutcome(false, null, "Error: ${msg.take(80)}")
        }
    }

    data class GradioEndpointInfo(
        val endpoints: List<String>,
        val selectedEndpoint: String?,
        val capabilityNote: String
    )

    private fun probeGradioInfo(
        client: OkHttpClient,
        spaceHost: String,
        apiKey: String,
        log: MutableList<String>
    ): GradioEndpointInfo? {
        val candidates = listOf("$spaceHost/gradio_api/info", "$spaceHost/info")
        for (url in candidates) {
            log.add("> Probing Gradio API: $url")
            val info = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json")
                    .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                    .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        log.add("  · HTTP ${resp.code} on ${url.substringAfter(spaceHost)}")
                        return@use null
                    }
                    val body = resp.body.string()
                    val root = json.parseToJsonElement(body).jsonObject
                    val named = root["named_endpoints"] as? JsonObject ?: return@use null
                    val names = named.keys.toList()
                    if (names.isEmpty()) return@use null
                    val best = pickBestGradioEndpoint(named)
                    val returnsImage = best?.let { endpointReturnsImage(named[it] as? JsonObject) } ?: false
                    val capNote = if (returnsImage) "Image generation Space" else "Chat/Text Gradio Space"
                    GradioEndpointInfo(names, best, capNote)
                }
            }.getOrNull()
            if (info != null) return info
        }
        return null
    }

    private fun pickBestGradioEndpoint(named: JsonObject): String? {
        val preferred = listOf("/chat", "/respond", "/generate", "/infer", "/predict", "/run", "/submit", "/bot")
        for (p in preferred) {
            val match = named.keys.firstOrNull { it.equals(p, ignoreCase = true) || it.lowercase().contains(p.removePrefix("/")) }
            if (match != null && acceptsTextParameter(named[match] as? JsonObject)) return match
        }
        return named.keys.firstOrNull { acceptsTextParameter(named[it] as? JsonObject) }
            ?: named.keys.firstOrNull()
    }

    private fun acceptsTextParameter(endpointObj: JsonObject?): Boolean {
        val params = endpointObj?.get("parameters") as? JsonArray ?: return false
        return params.any { el ->
            val obj = el as? JsonObject ?: return@any false
            val comp = obj["component"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val pyType = (obj["python_type"] as? JsonObject)?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            comp.contains("textbox") || comp.contains("multimodal") || pyType == "str"
        }
    }

    private fun endpointReturnsImage(endpointObj: JsonObject?): Boolean {
        val returns = endpointObj?.get("returns") as? JsonArray ?: return false
        return returns.any { el ->
            val obj = el as? JsonObject ?: return@any false
            val comp = obj["component"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            comp.contains("image") || comp.contains("gallery")
        }
    }

    private fun extractModelIds(body: String): List<String> = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        val arr = root["data"] as? JsonArray ?: return emptyList()
        arr.mapNotNull { (it as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull }
    }.getOrDefault(emptyList())

    private fun extractSampleReply(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.contains("data:")) {
            val sb = StringBuilder()
            for (line in trimmed.lineSequence()) {
                when (val ev = SseStreamParser.parseLine(line)) {
                    is SseParsedEvent.Delta -> {
                        ev.content?.let { sb.append(it) }
                    }
                    is SseParsedEvent.QueueStatus -> {
                        if (sb.isEmpty()) sb.append("Queue: ${ev.state}")
                    }
                    else -> Unit
                }
            }
            if (sb.isNotEmpty()) return sb.toString().trim()
        }
        return when (val ev = SseStreamParser.parseJsonPayload(trimmed)) {
            is SseParsedEvent.Delta -> (ev.content ?: ev.reasoning).orEmpty().trim()
            else -> ""
        }
    }
}
