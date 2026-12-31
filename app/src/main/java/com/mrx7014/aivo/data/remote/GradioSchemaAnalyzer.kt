package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.domain.model.GradioChatEndpointSpec
import com.mrx7014.aivo.domain.model.GradioParamSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure, deterministic analyzer for Gradio API metadata (`/gradio_api/info`, `/info`,
 * `/config`, and `/gradio_api/openapi.json`).
 *
 * Strictly accepts ONLY endpoints whose inputs and outputs map unambiguously to chat:
 * - One clear text (or multimodal text+files) input parameter (plus optional chatbot history
 *   or optional file input)
 * - Every other parameter MUST have a declared default (`parameter_has_default == true`),
 *   so we never guess unknown required arguments.
 * - Output must clearly contain a text, markdown, or chatbot text response.
 */
object GradioSchemaAnalyzer {

    private val PREFERRED_CHAT_NAMES = listOf(
        "/chat",
        "/respond",
        "/bot",
        "/predict",
        "/generate",
        "/infer",
        "/submit",
        "/ask",
        "/message"
    )

    private val PROMPT_PARAM_HINTS = setOf(
        "message", "prompt", "text", "input", "query", "question", "user_message",
        "msg", "user_input", "chat_input"
    )

    private val HISTORY_PARAM_HINTS = setOf(
        "history", "chat_history", "chatbot", "messages", "conversation"
    )

    /**
     * Analyzes Gradio `/gradio_api/info` or `/info` JSON.
     */
    fun analyzeInfoJson(rawJson: String, apiPrefix: String, json: Json): GradioChatEndpointSpec? {
        val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val named = root["named_endpoints"] as? JsonObject ?: return null
        if (named.isEmpty()) return null

        val orderedKeys = orderEndpointKeys(named.keys)
        for (endpointName in orderedKeys) {
            val endpointObj = named[endpointName] as? JsonObject ?: continue
            val visibility = endpointObj["api_visibility"]?.jsonPrimitive?.contentOrNull
            if (visibility != null && visibility.equals("private", ignoreCase = true)) continue

            val spec = tryBuildSpecFromInfoEndpoint(endpointName, apiPrefix, endpointObj)
            if (spec != null) return spec
        }
        return null
    }

    /**
     * Analyzes Gradio `/config` JSON (used on Gradio 3/4/5/6 Spaces where `/info` is unavailable
     * or returns minimal endpoint metadata).
     */
    fun analyzeConfigJson(rawJson: String, defaultApiPrefix: String, json: Json): GradioChatEndpointSpec? {
        val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val apiPrefix = root["api_prefix"]?.jsonPrimitive?.contentOrNull?.trimEnd('/')
            ?: defaultApiPrefix
        val components = root["components"] as? JsonArray ?: return null
        val dependencies = root["dependencies"] as? JsonArray ?: return null

        val componentById = mutableMapOf<Int, JsonObject>()
        for (el in components) {
            val obj = el as? JsonObject ?: continue
            val id = obj["id"]?.jsonPrimitive?.intOrNull ?: continue
            componentById[id] = obj
        }

        val candidates = mutableListOf<Pair<String, JsonObject>>()
        for (depEl in dependencies) {
            val dep = depEl as? JsonObject ?: continue
            val showApi = dep["show_api"]?.jsonPrimitive?.booleanOrNull ?: true
            val apiVisibility = dep["api_visibility"]?.jsonPrimitive?.contentOrNull
            if (!showApi || apiVisibility.equals("private", ignoreCase = true)) continue
            val rawApiName = dep["api_name"]?.jsonPrimitive?.contentOrNull?.trim()
            if (rawApiName.isNullOrBlank() || rawApiName.equals("false", ignoreCase = true)) continue
            val apiName = if (rawApiName.startsWith("/")) rawApiName else "/$rawApiName"
            candidates.add(apiName to dep)
        }

        val ordered = candidates.sortedBy { (name, _) -> endpointPriority(name) }
        for ((endpointName, dep) in ordered) {
            val inputIds = (dep["inputs"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.intOrNull }
                .orEmpty()
            val outputIds = (dep["outputs"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.intOrNull }
                .orEmpty()
            if (inputIds.isEmpty() || outputIds.isEmpty()) continue

            val spec = tryBuildSpecFromConfigDep(
                endpointName = endpointName,
                apiPrefix = apiPrefix,
                inputIds = inputIds,
                outputIds = outputIds,
                componentById = componentById
            )
            if (spec != null) return spec
        }
        return null
    }

    /**
     * Analyzes Gradio `/gradio_api/openapi.json` (Gradio 5/6) as a fallback schema source.
     */
    fun analyzeOpenApiJson(rawJson: String, apiPrefix: String, json: Json): GradioChatEndpointSpec? {
        val root = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val paths = root["paths"] as? JsonObject ?: return null
        if (paths.isEmpty()) return null

        val orderedPaths = paths.keys.sortedBy { endpointPriority(normalizeOpenApiPath(it) ?: "") }
        for (path in orderedPaths) {
            val pathItem = paths[path] as? JsonObject ?: continue
            val postOp = pathItem["post"] as? JsonObject ?: continue
            val endpointName = normalizeOpenApiPath(path) ?: continue

            val reqSchema = (((postOp["requestBody"] as? JsonObject)
                ?.get("content") as? JsonObject)
                ?.get("application/json") as? JsonObject)
                ?.get("schema") as? JsonObject ?: continue

            val properties = reqSchema["properties"] as? JsonObject ?: continue
            val requiredSet = (reqSchema["required"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?.toSet()
                ?: emptySet()

            val respSchema = ((((postOp["responses"] as? JsonObject)
                ?.get("200") as? JsonObject)
                ?.get("content") as? JsonObject)
                ?.get("application/json") as? JsonObject)
                ?.get("schema") as? JsonObject ?: continue
            val respProps = respSchema["properties"] as? JsonObject

            // Check that response contains at least one string output
            val respTypes = respProps?.values?.mapNotNull {
                (it as? JsonObject)?.get("type")?.jsonPrimitive?.contentOrNull?.lowercase()
            }.orEmpty()
            val directRespType = respSchema["type"]?.jsonPrimitive?.contentOrNull?.lowercase()
            val hasTextOutput = directRespType == "string" || respTypes.any { it == "string" }
            if (!hasTextOutput) continue

            val params = mutableListOf<GradioParamSpec>()
            var promptIndex: Int? = null
            var ambiguousRequired = false

            properties.entries.forEachIndexed { idx, (propName, propEl) ->
                val propObj = propEl as? JsonObject
                val propType = propObj?.get("type")?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
                val hasDefault = propObj?.containsKey("default") == true
                val defaultJson = propObj?.get("default")?.toString()
                val isRequired = propName in requiredSet

                params.add(
                    GradioParamSpec(
                        index = idx,
                        name = propName,
                        component = if (propType == "string") "Textbox" else propType,
                        pythonType = if (propType == "string") "str" else propType,
                        hasDefault = hasDefault || !isRequired,
                        defaultValueJson = defaultJson
                    )
                )

                val isTextCandidate = propType == "string" && (
                    propName.lowercase() in PROMPT_PARAM_HINTS || properties.size == 1
                    )
                if (isTextCandidate && promptIndex == null) {
                    promptIndex = idx
                } else if (isRequired && !hasDefault) {
                    ambiguousRequired = true
                }
            }

            if (promptIndex != null && !ambiguousRequired) {
                return GradioChatEndpointSpec(
                    endpointName = endpointName,
                    apiPrefix = apiPrefix,
                    promptParamIndex = promptIndex!!,
                    promptIsMultimodal = false,
                    historyParamIndex = null,
                    fileParamIndex = null,
                    outputIndex = 0,
                    outputIsChatbot = false,
                    parameters = params,
                    expectsServerSession = false
                )
            }
        }
        return null
    }

    private fun tryBuildSpecFromInfoEndpoint(
        endpointName: String,
        apiPrefix: String,
        endpointObj: JsonObject
    ): GradioChatEndpointSpec? {
        val paramsArr = endpointObj["parameters"] as? JsonArray ?: return null
        val returnsArr = endpointObj["returns"] as? JsonArray ?: return null
        if (paramsArr.isEmpty() || returnsArr.isEmpty()) return null

        // Check outputs: must clearly return text, markdown, or chatbot
        var outputIndex = -1
        var outputIsChatbot = false
        for (i in returnsArr.indices) {
            val retObj = returnsArr[i] as? JsonObject ?: continue
            val comp = retObj["component"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val pyType = (retObj["python_type"] as? JsonObject)
                ?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val jsonType = (retObj["type"] as? JsonObject)
                ?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            when {
                comp.contains("chatbot") -> {
                    outputIndex = i
                    outputIsChatbot = true
                    break
                }
                comp.contains("textbox") || comp.contains("markdown") || comp.contains("text") -> {
                    if (outputIndex < 0) outputIndex = i
                }
                (pyType == "str" || jsonType == "string") && !isNonTextComponent(comp) -> {
                    if (outputIndex < 0) outputIndex = i
                }
            }
        }
        if (outputIndex < 0) return null

        val paramSpecs = mutableListOf<GradioParamSpec>()
        var promptIdx: Int? = null
        var promptIsMultimodal = false
        var historyIdx: Int? = null
        var historyUsesMessageDicts = true
        var fileIdx: Int? = null
        var requiredNonPromptCount = 0

        for (i in paramsArr.indices) {
            val pObj = paramsArr[i] as? JsonObject ?: return null
            val comp = pObj["component"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val compLower = comp.lowercase()
            val pName = pObj["parameter_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val label = pObj["label"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val pNameLower = pName.lowercase()
            val labelLower = label.lowercase()
            val pyType = (pObj["python_type"] as? JsonObject)
                ?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty()
            val pyDesc = (pObj["python_type"] as? JsonObject)
                ?.get("description")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val hasDefault = pObj["parameter_has_default"]?.jsonPrimitive?.booleanOrNull == true
            val defaultEl: JsonElement? = pObj["parameter_default"]

            paramSpecs.add(
                GradioParamSpec(
                    index = i,
                    name = pName,
                    component = comp,
                    pythonType = pyType,
                    hasDefault = hasDefault,
                    defaultValueJson = if (hasDefault && defaultEl != null && defaultEl !is JsonNull) {
                        defaultEl.toString()
                    } else {
                        null
                    }
                )
            )

            // Classify parameter role cleanly
            val isChatbotHistory = compLower.contains("chatbot") ||
                (pNameLower in HISTORY_PARAM_HINTS && (pyType.lowercase().contains("list") || compLower.isEmpty()))
            val isMultimodalPrompt = compLower.contains("multimodal")
            val isTextPrompt = compLower.contains("textbox") ||
                compLower == "text" ||
                (pyType.equals("str", ignoreCase = true) && !isNonTextComponent(compLower) &&
                    (pNameLower in PROMPT_PARAM_HINTS || labelLower in PROMPT_PARAM_HINTS || paramsArr.size == 1))
            val isFileParam = compLower.contains("file") || compLower.contains("image") ||
                compLower.contains("upload") || compLower.contains("audio")

            when {
                isChatbotHistory && historyIdx == null -> {
                    historyIdx = i
                    historyUsesMessageDicts = pyDesc.contains("role") || pyDesc.contains("dict") ||
                        !pyDesc.contains("tuple")
                }
                isMultimodalPrompt && promptIdx == null -> {
                    promptIdx = i
                    promptIsMultimodal = true
                }
                isTextPrompt && promptIdx == null -> {
                    promptIdx = i
                }
                isFileParam && fileIdx == null && (hasDefault || !isStrictRequiredImage(compLower)) -> {
                    fileIdx = i
                }
                hasDefault -> {
                    // Optional extra parameter with declared default — safe to fill with declared default
                }
                else -> {
                    // Unmapped required parameter with no default! Reject to avoid guessing.
                    requiredNonPromptCount++
                }
            }
        }

        if (promptIdx == null || requiredNonPromptCount > 0) return null

        val expectsServerSession = historyIdx == null && (
            endpointName.contains("chat", ignoreCase = true) ||
                endpointName.contains("respond", ignoreCase = true) ||
                outputIsChatbot
            )

        return GradioChatEndpointSpec(
            endpointName = endpointName,
            apiPrefix = apiPrefix,
            promptParamIndex = promptIdx,
            promptIsMultimodal = promptIsMultimodal,
            historyParamIndex = historyIdx,
            historyUsesMessageDicts = historyUsesMessageDicts,
            fileParamIndex = fileIdx,
            outputIndex = outputIndex,
            outputIsChatbot = outputIsChatbot,
            parameters = paramSpecs,
            expectsServerSession = expectsServerSession
        )
    }

    private fun tryBuildSpecFromConfigDep(
        endpointName: String,
        apiPrefix: String,
        inputIds: List<Int>,
        outputIds: List<Int>,
        componentById: Map<Int, JsonObject>
    ): GradioChatEndpointSpec? {
        var outputIdx = -1
        var outputIsChatbot = false
        outputIds.forEachIndexed { idx, cid ->
            val type = componentById[cid]?.get("type")?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            when {
                type == "chatbot" -> {
                    outputIdx = idx
                    outputIsChatbot = true
                }
                (type == "textbox" || type == "markdown") && outputIdx < 0 -> {
                    outputIdx = idx
                }
            }
        }
        if (outputIdx < 0) return null

        val paramSpecs = mutableListOf<GradioParamSpec>()
        var promptIdx: Int? = null
        var promptIsMultimodal = false
        var historyIdx: Int? = null
        var fileIdx: Int? = null
        var unmappedRequired = 0

        inputIds.forEachIndexed { idx, cid ->
            val comp = componentById[cid] ?: return null
            val type = comp["type"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
            val props = comp["props"] as? JsonObject
            val label = props?.get("label")?.jsonPrimitive?.contentOrNull.orEmpty()
            val defaultVal = props?.get("value")
            val hasDefault = defaultVal != null && defaultVal !is JsonNull

            paramSpecs.add(
                GradioParamSpec(
                    index = idx,
                    name = label,
                    component = type,
                    pythonType = if (type == "textbox") "str" else type,
                    hasDefault = hasDefault,
                    defaultValueJson = if (hasDefault) defaultVal.toString() else null
                )
            )

            when {
                type == "state" -> {
                    // Gradio server-side state component is handled internally by session_hash
                }
                type == "chatbot" && historyIdx == null -> historyIdx = idx
                type == "multimodaltextbox" && promptIdx == null -> {
                    promptIdx = idx
                    promptIsMultimodal = true
                }
                type == "textbox" && promptIdx == null -> promptIdx = idx
                (type == "file" || type == "uploadbutton") && fileIdx == null -> fileIdx = idx
                hasDefault -> Unit
                else -> unmappedRequired++
            }
        }

        if (promptIdx == null || unmappedRequired > 0) return null

        return GradioChatEndpointSpec(
            endpointName = endpointName,
            apiPrefix = apiPrefix,
            promptParamIndex = promptIdx!!,
            promptIsMultimodal = promptIsMultimodal,
            historyParamIndex = historyIdx,
            historyUsesMessageDicts = true,
            fileParamIndex = fileIdx,
            outputIndex = outputIdx,
            outputIsChatbot = outputIsChatbot,
            parameters = paramSpecs,
            expectsServerSession = historyIdx == null && (outputIsChatbot || endpointName.contains("chat", true))
        )
    }

    private fun orderEndpointKeys(keys: Set<String>): List<String> =
        keys.sortedWith(compareBy<String> { endpointPriority(it) }.thenBy { it.length })

    private fun endpointPriority(name: String): Int {
        val lower = name.lowercase()
        val exact = PREFERRED_CHAT_NAMES.indexOfFirst { lower == it }
        if (exact >= 0) return exact
        val partial = PREFERRED_CHAT_NAMES.indexOfFirst { lower.contains(it.removePrefix("/")) }
        if (partial >= 0) return PREFERRED_CHAT_NAMES.size + partial
        return 100
    }

    private fun normalizeOpenApiPath(path: String): String? {
        val clean = path.trim()
        return when {
            clean.startsWith("/run/") -> "/" + clean.removePrefix("/run/").trimStart('/')
            clean.startsWith("/call/") -> "/" + clean.removePrefix("/call/").trimStart('/')
            clean.startsWith("/gradio_api/call/") -> "/" + clean.removePrefix("/gradio_api/call/").trimStart('/')
            clean.startsWith("/gradio_api/run/") -> "/" + clean.removePrefix("/gradio_api/run/").trimStart('/')
            else -> null
        }?.takeIf { it.length > 1 }
    }

    private fun isNonTextComponent(compLower: String): Boolean =
        compLower.contains("image") ||
            compLower.contains("audio") ||
            compLower.contains("video") ||
            compLower.contains("gallery") ||
            compLower.contains("model3d") ||
            compLower.contains("plot") ||
            compLower.contains("dataframe")

    private fun isStrictRequiredImage(compLower: String): Boolean =
        compLower.contains("image") || compLower.contains("audio") || compLower.contains("video")
}
