package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.domain.model.SearchSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class ParsedToolCallDelta(
    val index: Int,
    val id: String? = null,
    val name: String? = null,
    val argumentsDelta: String? = null
)

data class ParsedUsage(
    val promptTokens: Int? = null,
    val completionTokens: Int? = null,
    val totalTokens: Int? = null
)

sealed interface SseParsedEvent {
    data class Delta(
        val content: String? = null,
        val reasoning: String? = null,
        val toolCallDeltas: List<ParsedToolCallDelta> = emptyList(),
        val urlCitations: List<SearchSource> = emptyList(),
        val finishReason: String? = null,
        val usage: ParsedUsage? = null
    ) : SseParsedEvent

    data class QueueStatus(
        val state: String,
        val position: Int? = null
    ) : SseParsedEvent

    data class Error(val message: String) : SseParsedEvent
    data object Done : SseParsedEvent
    data object Ignore : SseParsedEvent
}

class ToolCallAccumulator {
    data class AccumulatedToolCall(
        val index: Int,
        var id: String = "",
        var name: String = "",
        val arguments: StringBuilder = StringBuilder()
    )

    private val calls = linkedMapOf<Int, AccumulatedToolCall>()

    fun append(delta: ParsedToolCallDelta) {
        val entry = calls.getOrPut(delta.index) { AccumulatedToolCall(index = delta.index) }
        if (!delta.id.isNullOrEmpty()) entry.id = delta.id
        if (!delta.name.isNullOrEmpty()) entry.name += delta.name
        if (!delta.argumentsDelta.isNullOrEmpty()) entry.arguments.append(delta.argumentsDelta)
    }

    fun buildList(): List<AccumulatedToolCall> =
        calls.values.sortedBy { it.index }.filter { it.name.isNotBlank() }

    fun hasAny(): Boolean = calls.values.any { it.name.isNotBlank() }
}

/**
 * Splits inline `<think>...</think>` blocks emitted inside `content` by some
 * open-weight reasoning models so reasoning is routed separately from visible text.
 */
class ThinkTagSplitter {
    private var inThink = false
    private val pending = StringBuilder()

    data class SplitResult(val visible: String, val reasoning: String)

    fun push(chunk: String): SplitResult {
        if (chunk.isEmpty()) return SplitResult("", "")
        pending.append(chunk)
        val visible = StringBuilder()
        val reasoning = StringBuilder()

        while (pending.isNotEmpty()) {
            val current = pending.toString()
            if (!inThink) {
                val startIdx = current.indexOf("<think>")
                if (startIdx >= 0) {
                    visible.append(current, 0, startIdx)
                    pending.delete(0, startIdx + "<think>".length)
                    inThink = true
                } else {
                    val safeLen = safeFlushLength(current, "<think>")
                    if (safeLen == 0) break
                    visible.append(current, 0, safeLen)
                    pending.delete(0, safeLen)
                }
            } else {
                val endIdx = current.indexOf("</think>")
                if (endIdx >= 0) {
                    reasoning.append(current, 0, endIdx)
                    pending.delete(0, endIdx + "</think>".length)
                    inThink = false
                } else {
                    val safeLen = safeFlushLength(current, "</think>")
                    if (safeLen == 0) break
                    reasoning.append(current, 0, safeLen)
                    pending.delete(0, safeLen)
                }
            }
        }
        return SplitResult(visible.toString(), reasoning.toString())
    }

    fun flush(): SplitResult {
        if (pending.isEmpty()) return SplitResult("", "")
        val leftover = pending.toString()
        pending.clear()
        return if (inThink) SplitResult("", leftover) else SplitResult(leftover, "")
    }

    private fun safeFlushLength(text: String, tag: String): Int {
        val maxPartial = minOf(text.length, tag.length - 1)
        for (len in maxPartial downTo 1) {
            if (tag.startsWith(text.substring(text.length - len))) {
                return text.length - len
            }
        }
        return text.length
    }
}

object SseStreamParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseLine(rawLine: String): SseParsedEvent {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith(":")) return SseParsedEvent.Ignore
        val payload = when {
            line.startsWith("data:") -> line.removePrefix("data:").trim()
            line.startsWith("{") -> line
            else -> return SseParsedEvent.Ignore
        }
        if (payload.isEmpty()) return SseParsedEvent.Ignore
        if (payload == "[DONE]") return SseParsedEvent.Done
        return parseJsonPayload(payload)
    }

    fun parseJsonPayload(payload: String): SseParsedEvent {
        val root = try {
            json.parseToJsonElement(payload).jsonObject
        } catch (_: Exception) {
            return SseParsedEvent.Ignore
        }

        root["error"]?.let { errEl ->
            val msg = when (errEl) {
                is JsonObject -> errEl["message"]?.jsonPrimitive?.contentOrNull ?: errEl.toString()
                is JsonPrimitive -> errEl.contentOrNull ?: errEl.toString()
                else -> errEl.toString()
            }
            return SseParsedEvent.Error(msg)
        }

        root["queue_status"]?.takeIf { it is JsonObject }?.jsonObject?.let { qs ->
            val state = qs["state"]?.takeIf { it is JsonPrimitive }?.jsonPrimitive?.contentOrNull
                ?: return@let
            val position = qs["position"]?.takeIf { it is JsonPrimitive }?.jsonPrimitive?.intOrNull
            return SseParsedEvent.QueueStatus(state = state, position = position)
        }

        val usage = root["usage"]?.takeIf { it is JsonObject }?.jsonObject?.let { u ->
            ParsedUsage(
                promptTokens = u["prompt_tokens"]?.jsonPrimitive?.intOrNull,
                completionTokens = u["completion_tokens"]?.jsonPrimitive?.intOrNull,
                totalTokens = u["total_tokens"]?.jsonPrimitive?.intOrNull
            )
        }

        val choices = root["choices"]?.jsonArray
        if (choices.isNullOrEmpty()) {
            return if (usage != null) SseParsedEvent.Delta(usage = usage) else SseParsedEvent.Ignore
        }

        val firstChoice = choices[0].jsonObject
        val finishReason = firstChoice["finish_reason"]?.jsonPrimitive?.contentOrNull
        // Support streaming (`delta`) and non-streaming fallback (`message`)
        val container = firstChoice["delta"]?.takeIf { it is JsonObject }?.jsonObject
            ?: firstChoice["message"]?.takeIf { it is JsonObject }?.jsonObject

        if (container == null) {
            return SseParsedEvent.Delta(finishReason = finishReason, usage = usage)
        }

        val content = container["content"]?.takeIf { it is JsonPrimitive }?.jsonPrimitive?.contentOrNull
        val reasoning = container["reasoning_content"]?.takeIf { it is JsonPrimitive }?.jsonPrimitive?.contentOrNull
            ?: container["reasoning"]?.takeIf { it is JsonPrimitive }?.jsonPrimitive?.contentOrNull

        val toolDeltas = mutableListOf<ParsedToolCallDelta>()
        container["tool_calls"]?.jsonArray?.forEachIndexed { fallbackIdx, element ->
            val obj = element.jsonObject
            val idx = obj["index"]?.jsonPrimitive?.intOrNull ?: fallbackIdx
            val id = obj["id"]?.jsonPrimitive?.contentOrNull
            val fn = obj["function"]?.takeIf { it is JsonObject }?.jsonObject
            val name = fn?.get("name")?.jsonPrimitive?.contentOrNull
            val args = fn?.get("arguments")?.jsonPrimitive?.contentOrNull
            toolDeltas.add(
                ParsedToolCallDelta(
                    index = idx,
                    id = id,
                    name = name,
                    argumentsDelta = args
                )
            )
        }

        val citations = parseCitations(root, container)

        return SseParsedEvent.Delta(
            content = content,
            reasoning = reasoning,
            toolCallDeltas = toolDeltas,
            urlCitations = citations,
            finishReason = finishReason,
            usage = usage
        )
    }

    private fun parseCitations(root: JsonObject, container: JsonObject): List<SearchSource> {
        val out = mutableListOf<SearchSource>()
        val seen = LinkedHashSet<String>()

        fun addUrl(url: String?, title: String?) {
            val cleanUrl = url?.trim().orEmpty()
            if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
                return
            }
            if (!seen.add(cleanUrl.trimEnd('/').lowercase())) return
            out.add(
                SearchSource(
                    title = title?.trim().takeIf { !it.isNullOrBlank() } ?: cleanUrl,
                    url = cleanUrl
                )
            )
        }

        // OpenRouter standardized format: delta/message.annotations[{type:"url_citation", url_citation:{url, title}}]
        (container["annotations"] as? JsonArray)?.forEach { el ->
            val obj = el as? JsonObject ?: return@forEach
            val nested = obj["url_citation"] as? JsonObject
            if (nested != null) {
                addUrl(
                    url = nested["url"]?.jsonPrimitive?.contentOrNull,
                    title = nested["title"]?.jsonPrimitive?.contentOrNull
                )
            } else if (obj["type"]?.jsonPrimitive?.contentOrNull == "url_citation") {
                addUrl(
                    url = obj["url"]?.jsonPrimitive?.contentOrNull,
                    title = obj["title"]?.jsonPrimitive?.contentOrNull
                )
            }
        }

        // Perplexity / compatible format: top-level citations: ["https://..."]
        (root["citations"] as? JsonArray)?.forEach { el ->
            val prim = el as? JsonPrimitive ?: return@forEach
            addUrl(url = prim.contentOrNull, title = null)
        }

        return out
    }

    fun parseErrorMessage(body: String, httpCode: Int): String {
        if (body.isBlank()) return "HTTP $httpCode"
        return try {
            val root = json.parseToJsonElement(body).jsonObject
            val err = root["error"]
            when (err) {
                is JsonObject -> err["message"]?.jsonPrimitive?.contentOrNull ?: "HTTP $httpCode"
                is JsonPrimitive -> err.contentOrNull ?: "HTTP $httpCode"
                else -> root["message"]?.jsonPrimitive?.contentOrNull ?: "HTTP $httpCode: ${body.take(240)}"
            }
        } catch (_: Exception) {
            "HTTP $httpCode: ${body.take(240)}"
        }
    }
}
