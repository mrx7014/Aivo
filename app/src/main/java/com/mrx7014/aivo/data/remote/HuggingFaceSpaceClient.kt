package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.BuildConfig
import com.mrx7014.aivo.core.crypto.SecretRedactor
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.ParsedSpaceLink
import com.mrx7014.aivo.domain.model.SpaceAvailabilityState
import com.mrx7014.aivo.domain.model.SpaceErrorKind
import com.mrx7014.aivo.domain.model.SpaceHubMetadata
import com.mrx7014.aivo.domain.model.SpaceHubSearchItem
import com.mrx7014.aivo.domain.model.SpaceMetadataOutcome
import com.mrx7014.aivo.domain.model.SpaceMode
import com.mrx7014.aivo.domain.model.SpaceModeDetectionResult
import com.mrx7014.aivo.domain.model.SpaceSearchPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Communicates with the Hugging Face Hub API for Space metadata & search, and performs
 * ordered non-invasive 3-mode capability detection (`OPENAI` -> `GRADIO_NATIVE` -> `WEBVIEW`).
 *
 * Security invariant: NEVER reads or sends the user's saved Hugging Face provider API token.
 * Only an explicit optional per-Space [spaceApiKey] is attached when the user specifically
 * configures one for a Space.
 */
@Singleton
class HuggingFaceSpaceClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val probeClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Fetches Space metadata from `https://huggingface.co/api/spaces/{owner}/{name}`
     * (or resolves a pasted `*.hf.space` subdomain via Hub search if repoId is not yet known).
     */
    suspend fun fetchSpaceMetadata(
        link: ParsedSpaceLink,
        spaceApiKey: String = ""
    ): SpaceMetadataOutcome = withContext(Dispatchers.IO) {
        val secrets = listOf(spaceApiKey).filter { it.isNotBlank() }
        val resolvedRepoId = link.repoId ?: resolveRepoIdBySubdomain(link.subdomain, spaceApiKey)

        if (resolvedRepoId.isNullOrBlank()) {
            // Valid direct *.hf.space host whose repoId was not found via Hub search:
            // treat as direct host with minimal metadata so user can still inspect & add it.
            return@withContext SpaceMetadataOutcome.Success(
                SpaceHubMetadata(
                    repoId = "${link.subdomain}.hf.space",
                    directUrl = link.directUrl,
                    title = link.suggestedName,
                    shortDescription = link.suggestedName,
                    emoji = "",
                    sdk = "",
                    runtimeStage = "UNKNOWN"
                )
            )
        }

        val url = "https://huggingface.co/api/spaces/$resolvedRepoId"
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
            .build()

        try {
            probeClient.newCall(req).execute().use { resp ->
                val body = resp.body.string()
                when (resp.code) {
                    200 -> {
                        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                            ?: return@withContext SpaceMetadataOutcome.Failed(
                                errorKind = SpaceErrorKind.UNKNOWN,
                                message = "Unexpected metadata response from Hugging Face.",
                                httpStatus = resp.code
                            )
                        val isPrivate = root["private"]?.jsonPrimitive?.booleanOrNull == true
                        val gatedEl = root["gated"]
                        val isGated = when (gatedEl) {
                            is JsonPrimitive -> gatedEl.booleanOrNull == true ||
                                (gatedEl.isString && gatedEl.content.isNotBlank() && !gatedEl.content.equals("false", true))
                            else -> false
                        }
                        val isDisabled = root["disabled"]?.jsonPrimitive?.booleanOrNull == true
                        val card = root["cardData"] as? JsonObject
                        val runtime = root["runtime"] as? JsonObject
                        val runtimeStage = runtime?.get("stage")?.jsonPrimitive?.contentOrNull?.uppercase() ?: "UNKNOWN"

                        val host = root["host"]?.jsonPrimitive?.contentOrNull?.trimEnd('/')
                            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                            ?: extractDomainFromRuntime(runtime)
                            ?: link.directUrl

                        val id = root["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: resolvedRepoId
                        val title = card?.get("title")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                            ?: root["title"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                            ?: HuggingFaceUrlParser.prettifySlug(id.substringAfterLast('/'))
                        val shortDesc = card?.get("short_description")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                            ?: root["ai_short_description"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                            ?: title
                        val emoji = card?.get("emoji")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val sdk = root["sdk"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?: card?.get("sdk")?.jsonPrimitive?.contentOrNull?.trim()
                            ?: ""
                        val likes = root["likes"]?.jsonPrimitive?.intOrNull ?: 0

                        SpaceMetadataOutcome.Success(
                            SpaceHubMetadata(
                                repoId = id,
                                directUrl = host,
                                title = title,
                                shortDescription = shortDesc,
                                emoji = emoji,
                                sdk = sdk,
                                runtimeStage = runtimeStage,
                                likes = likes,
                                isPrivate = isPrivate,
                                isGated = isGated,
                                isDisabled = isDisabled
                            )
                        )
                    }
                    404 -> SpaceMetadataOutcome.Failed(
                        errorKind = SpaceErrorKind.NOT_FOUND,
                        message = "Space not found on Hugging Face.",
                        httpStatus = 404
                    )
                    401, 403 -> SpaceMetadataOutcome.Failed(
                        errorKind = SpaceErrorKind.PRIVATE_OR_GATED,
                        message = "This Space is private or gated and requires a per-Space access token.",
                        httpStatus = resp.code
                    )
                    429 -> SpaceMetadataOutcome.Failed(
                        errorKind = SpaceErrorKind.RATE_LIMITED,
                        message = "Hugging Face rate limit reached. Try again shortly.",
                        httpStatus = 429
                    )
                    else -> SpaceMetadataOutcome.Failed(
                        errorKind = SpaceErrorKind.UNKNOWN,
                        message = SecretRedactor.redact("HTTP ${resp.code}: ${body.take(180)}", secrets),
                        httpStatus = resp.code
                    )
                }
            }
        } catch (e: Exception) {
            SpaceMetadataOutcome.Failed(
                errorKind = SpaceErrorKind.OFFLINE,
                message = SecretRedactor.redact(e.message ?: "Offline or unreachable", secrets)
            )
        }
    }

    /**
     * Runs ordered, non-invasive capability detection against [directUrl]:
     * 1. Check runtime stage (sleeping/building/paused -> keep `PENDING`, never assume no API).
     * 2. Check `OPENAI`: `GET {directUrl}/v1/models` and validate response shape (never triggers generation).
     * 3. Check `GRADIO_NATIVE`: read `/gradio_api/info`, `/info`, `/config`, or `/gradio_api/openapi.json`
     *    and accept only unambiguous chat endpoints.
     * 4. Fallback to `WEBVIEW` when the Space is online and exposes neither OpenAI nor a clean Gradio chat API.
     */
    @androidx.annotation.VisibleForTesting
    internal var allowHttpForTests: Boolean = false

    suspend fun detectSpaceMode(
        directUrl: String,
        runtimeStage: String? = null,
        sdk: String? = null,
        spaceApiKey: String = ""
    ): SpaceModeDetectionResult = withContext(Dispatchers.IO) {
        val cleanHost = directUrl.trim().trimEnd('/')
        val validScheme = cleanHost.startsWith("https://", ignoreCase = true) ||
            (allowHttpForTests && cleanHost.startsWith("http://", ignoreCase = true))
        if (!validScheme) {
            return@withContext SpaceModeDetectionResult(
                mode = SpaceMode.WEBVIEW,
                detailMessage = "Invalid non-HTTPS Space host."
            )
        }

        // Sleeping/paused/building Space is NOT evidence that it has no API -> keep PENDING
        val stageUpper = runtimeStage?.uppercase().orEmpty()
        if (stageUpper in SLEEPING_OR_STARTING_STAGES) {
            return@withContext SpaceModeDetectionResult(
                mode = SpaceMode.PENDING,
                availability = SpaceAvailabilityState.SLEEPING_OR_STARTING,
                detailMessage = "Space is currently $stageUpper. Detection will retry when it wakes up."
            )
        }

        // Step 1: Probe OPENAI via non-invasive GET {directUrl}/v1/models
        val openAiProbe = probeOpenAiModels(cleanHost, spaceApiKey)
        when (openAiProbe) {
            is OpenAiProbeOutcome.Compatible -> {
                return@withContext SpaceModeDetectionResult(
                    mode = SpaceMode.OPENAI,
                    availability = SpaceAvailabilityState.READY,
                    openaiModelId = openAiProbe.defaultModelId,
                    supportsAttachments = false,
                    supportsThinking = false,
                    supportsSearch = false,
                    detailMessage = "OpenAI-compatible /v1 API detected (${openAiProbe.modelCount} model(s))."
                )
            }
            is OpenAiProbeOutcome.Pending -> {
                return@withContext SpaceModeDetectionResult(
                    mode = SpaceMode.PENDING,
                    availability = openAiProbe.state,
                    detailMessage = openAiProbe.reason
                )
            }
            OpenAiProbeOutcome.NotOpenAi -> Unit
        }

        // Step 2: Probe GRADIO_NATIVE via non-invasive schema endpoints
        val gradioProbe = probeGradioChatSchema(cleanHost, spaceApiKey)
        when (gradioProbe) {
            is GradioProbeOutcome.Compatible -> {
                val spec = gradioProbe.spec
                val supportsFiles = spec.promptIsMultimodal || spec.fileParamIndex != null
                return@withContext SpaceModeDetectionResult(
                    mode = SpaceMode.GRADIO_NATIVE,
                    availability = SpaceAvailabilityState.READY,
                    gradioSpec = spec,
                    supportsAttachments = supportsFiles,
                    supportsThinking = false,
                    supportsSearch = false,
                    detailMessage = "Gradio chat endpoint detected (${spec.endpointName})."
                )
            }
            is GradioProbeOutcome.Pending -> {
                return@withContext SpaceModeDetectionResult(
                    mode = SpaceMode.PENDING,
                    availability = gradioProbe.state,
                    detailMessage = gradioProbe.reason
                )
            }
            GradioProbeOutcome.NotGradioChat -> Unit
        }

        // Step 3: Everything else opens as WEBVIEW
        SpaceModeDetectionResult(
            mode = SpaceMode.WEBVIEW,
            availability = SpaceAvailabilityState.READY,
            detailMessage = if (!sdk.isNullOrBlank()) {
                "No direct OpenAI or Gradio chat API detected (SDK: $sdk). Opens in WebView."
            } else {
                "Opens Space web page directly in WebView."
            }
        )
    }

    /**
     * Searches Spaces on Hugging Face Hub (semantic or regular Hub search) with paging.
     */
    suspend fun searchSpaces(
        query: String,
        page: Int = 0,
        pageSize: Int = 20,
        useSemantic: Boolean = true
    ): Result<SpaceSearchPage> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            val items = if (trimmed.isNotEmpty() && useSemantic && page == 0) {
                fetchSemanticSpaces(trimmed)
            } else {
                fetchRegularSpaces(trimmed, page, pageSize)
            }
            if (trimmed.isNotEmpty() && useSemantic && page == 0) {
                val slice = items.take(pageSize)
                SpaceSearchPage(
                    items = slice,
                    hasMore = items.size > pageSize || slice.size >= pageSize
                )
            } else {
                val startIdx = page * pageSize
                val paged = if (items.size > startIdx) {
                    items.subList(startIdx, minOf(items.size, startIdx + pageSize))
                } else {
                    emptyList()
                }
                SpaceSearchPage(
                    items = paged,
                    hasMore = items.size > startIdx + pageSize
                )
            }
        }
    }

    private fun fetchSemanticSpaces(query: String): List<SpaceHubSearchItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://huggingface.co/api/spaces/semantic-search?q=$encoded"
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                // Gracefully fall back to standard Hub search if semantic endpoint is busy
                return fetchRegularSpaces(query, page = 0, pageSize = 20)
            }
            val arr = runCatching { json.parseToJsonElement(resp.body.string()) as? JsonArray }.getOrNull()
                ?: return emptyList()
            return arr.mapNotNull { parseSearchItem(it as? JsonObject) }
        }
    }

    private fun fetchRegularSpaces(query: String, page: Int, pageSize: Int): List<SpaceHubSearchItem> {
        val limit = ((page + 1) * pageSize + 1).coerceAtMost(100)
        val url = buildString {
            append("https://huggingface.co/api/spaces?sort=likes&direction=-1&full=true&limit=")
            append(limit)
            if (query.isNotBlank()) {
                append("&search=")
                append(URLEncoder.encode(query, "UTF-8"))
            }
        }
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .build()
        probeClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw java.io.IOException("Hugging Face Hub search HTTP ${resp.code}")
            }
            val arr = runCatching { json.parseToJsonElement(resp.body.string()) as? JsonArray }.getOrNull()
                ?: return emptyList()
            return arr.mapNotNull { parseSearchItem(it as? JsonObject) }
        }
    }

    private fun parseSearchItem(obj: JsonObject?): SpaceHubSearchItem? {
        if (obj == null) return null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.contains('/') } ?: return null
        val owner = obj["author"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: id.substringBefore('/')
        val card = obj["cardData"] as? JsonObject
        val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: card?.get("title")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: HuggingFaceUrlParser.prettifySlug(id.substringAfter('/'))
        val shortDesc = obj["ai_short_description"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: card?.get("short_description")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: ""
        val emoji = obj["emoji"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: card?.get("emoji")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val sdk = obj["sdk"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: card?.get("sdk")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val likes = obj["likes"]?.jsonPrimitive?.intOrNull ?: 0
        val runtime = obj["runtime"] as? JsonObject
        val stage = runtime?.get("stage")?.jsonPrimitive?.contentOrNull?.uppercase().orEmpty()
        val directUrl = obj["host"]?.jsonPrimitive?.contentOrNull?.trimEnd('/')
            ?: extractDomainFromRuntime(runtime)
            ?: HuggingFaceUrlParser.parseSpaceLink(id)?.directUrl.orEmpty()

        return SpaceHubSearchItem(
            repoId = id,
            owner = owner,
            name = title,
            shortDescription = shortDesc,
            emoji = emoji,
            sdk = sdk,
            likes = likes,
            runtimeStage = stage,
            directUrl = directUrl
        )
    }

    private fun resolveRepoIdBySubdomain(subdomain: String, spaceApiKey: String): String? {
        val encoded = URLEncoder.encode(subdomain.replace('-', ' '), "UTF-8")
        val req = Request.Builder()
            .url("https://huggingface.co/api/spaces?search=$encoded&limit=10&full=true")
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
            .build()
        return runCatching {
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = json.parseToJsonElement(resp.body.string()) as? JsonArray ?: return@use null
                for (el in arr) {
                    val obj = el as? JsonObject ?: continue
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: continue
                    val sub = obj["subdomain"]?.jsonPrimitive?.contentOrNull
                    val host = obj["host"]?.jsonPrimitive?.contentOrNull
                    val runtimeDomain = extractDomainFromRuntime(obj["runtime"] as? JsonObject)
                    if (sub.equals(subdomain, ignoreCase = true) ||
                        host?.contains("$subdomain.hf.space", ignoreCase = true) == true ||
                        runtimeDomain?.contains("$subdomain.hf.space", ignoreCase = true) == true
                    ) {
                        return@use id
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun extractDomainFromRuntime(runtime: JsonObject?): String? {
        val domains = runtime?.get("domains") as? JsonArray ?: return null
        val first = domains.firstOrNull() as? JsonObject ?: return null
        val domain = first["domain"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return if (domain.startsWith("https://", ignoreCase = true)) domain.trimEnd('/') else "https://$domain"
    }

    private sealed interface OpenAiProbeOutcome {
        data class Compatible(val defaultModelId: String, val modelCount: Int) : OpenAiProbeOutcome
        data class Pending(val state: SpaceAvailabilityState, val reason: String) : OpenAiProbeOutcome
        data object NotOpenAi : OpenAiProbeOutcome
    }

    private fun probeOpenAiModels(spaceHost: String, spaceApiKey: String): OpenAiProbeOutcome {
        val url = "$spaceHost/v1/models"
        val req = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
            .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
            .build()

        return try {
            probeClient.newCall(req).execute().use { resp ->
                val body = resp.body.string().take(MAX_PROBE_BODY_CHARS)
                when {
                    resp.code == 401 || resp.code == 403 -> {
                        OpenAiProbeOutcome.Pending(
                            SpaceAvailabilityState.AUTH_REQUIRED,
                            "Space requires authentication (HTTP ${resp.code})."
                        )
                    }
                    resp.code == 429 -> {
                        OpenAiProbeOutcome.Pending(
                            SpaceAvailabilityState.RATE_LIMITED,
                            "Space is rate-limited (HTTP 429)."
                        )
                    }
                    resp.code in listOf(502, 503, 504) || looksLikeSleepingHtml(body) -> {
                        OpenAiProbeOutcome.Pending(
                            SpaceAvailabilityState.SLEEPING_OR_STARTING,
                            "Space is waking up or temporarily unavailable (HTTP ${resp.code})."
                        )
                    }
                    resp.isSuccessful -> {
                        val parsed = validateOpenAiModelsShape(body)
                        if (parsed != null) {
                            OpenAiProbeOutcome.Compatible(parsed.first, parsed.second)
                        } else {
                            OpenAiProbeOutcome.NotOpenAi
                        }
                    }
                    else -> OpenAiProbeOutcome.NotOpenAi
                }
            }
        } catch (e: java.io.IOException) {
            OpenAiProbeOutcome.Pending(
                SpaceAvailabilityState.OFFLINE,
                e.message ?: "Network error while checking Space."
            )
        }
    }

    /**
     * Validates that a `/v1/models` payload matches the OpenAI Models List response shape:
     * a JSON object containing a `data` array of model objects with non-empty `id` strings
     * (or `object == "list"` with a valid `data` array).
     */
    internal fun validateOpenAiModelsShape(body: String): Pair<String, Int>? {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        val data = root["data"] as? JsonArray ?: return null
        val ids = data.mapNotNull { el ->
            (el as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        }
        val objField = root["object"]?.jsonPrimitive?.contentOrNull
        if (ids.isEmpty() && !objField.equals("list", ignoreCase = true)) return null
        if (ids.isEmpty()) return null
        return ids.first() to ids.size
    }

    private sealed interface GradioProbeOutcome {
        data class Compatible(val spec: com.mrx7014.aivo.domain.model.GradioChatEndpointSpec) : GradioProbeOutcome
        data class Pending(val state: SpaceAvailabilityState, val reason: String) : GradioProbeOutcome
        data object NotGradioChat : GradioProbeOutcome
    }

    private fun probeGradioChatSchema(spaceHost: String, spaceApiKey: String): GradioProbeOutcome {
        val endpoints = listOf(
            Triple("$spaceHost/gradio_api/info", "/gradio_api", "info"),
            Triple("$spaceHost/info", "", "info"),
            Triple("$spaceHost/config", "/gradio_api", "config"),
            Triple("$spaceHost/gradio_api/openapi.json", "/gradio_api", "openapi")
        )
        var pendingOutcome: GradioProbeOutcome.Pending? = null

        for ((url, prefix, kind) in endpoints) {
            val req = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", "Aivo/${BuildConfig.VERSION_NAME}")
                .apply { if (spaceApiKey.isNotBlank()) header("Authorization", "Bearer $spaceApiKey") }
                .build()

            try {
                probeClient.newCall(req).execute().use { resp ->
                    val body = resp.body.string().take(MAX_PROBE_BODY_CHARS)
                    when {
                        resp.code == 401 || resp.code == 403 -> {
                            if (pendingOutcome == null) {
                                pendingOutcome = GradioProbeOutcome.Pending(
                                    SpaceAvailabilityState.AUTH_REQUIRED,
                                    "Space requires authentication (HTTP ${resp.code})."
                                )
                            }
                        }
                        resp.code == 429 -> {
                            if (pendingOutcome == null) {
                                pendingOutcome = GradioProbeOutcome.Pending(
                                    SpaceAvailabilityState.RATE_LIMITED,
                                    "Space is rate-limited (HTTP 429)."
                                )
                            }
                        }
                        resp.code in listOf(502, 503, 504) || looksLikeSleepingHtml(body) -> {
                            if (pendingOutcome == null) {
                                pendingOutcome = GradioProbeOutcome.Pending(
                                    SpaceAvailabilityState.SLEEPING_OR_STARTING,
                                    "Space is waking up or starting (HTTP ${resp.code})."
                                )
                            }
                        }
                        resp.isSuccessful -> {
                            val spec = when (kind) {
                                "info" -> GradioSchemaAnalyzer.analyzeInfoJson(body, prefix, json)
                                "config" -> GradioSchemaAnalyzer.analyzeConfigJson(body, prefix, json)
                                "openapi" -> GradioSchemaAnalyzer.analyzeOpenApiJson(body, prefix, json)
                                else -> null
                            }
                            if (spec != null) {
                                return GradioProbeOutcome.Compatible(spec)
                            }
                        }
                    }
                }
            } catch (e: java.io.IOException) {
                if (pendingOutcome == null) {
                    pendingOutcome = GradioProbeOutcome.Pending(
                        SpaceAvailabilityState.OFFLINE,
                        e.message ?: "Network error while probing Gradio API."
                    )
                }
            }
        }

        return pendingOutcome ?: GradioProbeOutcome.NotGradioChat
    }

    private fun looksLikeSleepingHtml(body: String): Boolean {
        if (body.isBlank()) return false
        val lower = body.lowercase()
        if (!lower.contains("<html") && !lower.contains("<!doctype")) return false
        return lower.contains("space is sleeping") ||
            lower.contains("waking up") ||
            lower.contains("building") ||
            lower.contains("preparing space") ||
            lower.contains("starting up")
    }

    companion object {
        private const val MAX_PROBE_BODY_CHARS = 512_000
        private val SLEEPING_OR_STARTING_STAGES = setOf(
            "SLEEPING",
            "PAUSED",
            "BUILDING",
            "APP_STARTING",
            "STOPPED"
        )
    }
}
