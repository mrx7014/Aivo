package com.mrx7014.aivo.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class ChatCompletionRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double? = null,
    val stream: Boolean = true,
    val tools: List<ToolDefinitionDto>? = null,
    @SerialName("tool_choice") val toolChoice: String? = null,
    @SerialName("reasoning_effort") val reasoningEffort: String? = null
)

@Serializable
data class UncensoredChatRequestDto(
    val messages: List<ChatMessageDto>,
    val stream: Boolean = true,
    val web: Boolean = false
)

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: JsonElement? = null,
    @SerialName("tool_calls") val toolCalls: List<ToolCallDto>? = null,
    @SerialName("tool_call_id") val toolCallId: String? = null,
    val name: String? = null
)

@Serializable
data class ToolDefinitionDto(
    val type: String = "function",
    val function: ToolFunctionDefinitionDto
)

@Serializable
data class ToolFunctionDefinitionDto(
    val name: String,
    val description: String,
    val parameters: JsonObject
)

@Serializable
data class ToolCallDto(
    val id: String = "",
    val type: String = "function",
    val function: ToolCallFunctionDto
)

@Serializable
data class ToolCallFunctionDto(
    val name: String = "",
    val arguments: String = ""
)

@Serializable
data class ModelsListResponseDto(
    val data: List<RemoteModelDto> = emptyList()
)

@Serializable
data class RemoteModelDto(
    val id: String,
    val name: String? = null,
    @SerialName("owned_by") val ownedBy: String? = null,
    @SerialName("context_length") val contextLength: Int? = null,
    val pricing: RemoteModelPricingDto? = null,
    val architecture: RemoteModelArchitectureDto? = null,
    @SerialName("supported_parameters") val supportedParameters: List<String> = emptyList()
)

@Serializable
data class RemoteModelPricingDto(
    val prompt: String? = null,
    val completion: String? = null
)

@Serializable
data class RemoteModelArchitectureDto(
    val modality: String? = null,
    @SerialName("input_modalities") val inputModalities: List<String> = emptyList()
)

@Serializable
data class ApiErrorEnvelopeDto(
    val error: ApiErrorBodyDto? = null,
    val message: String? = null
)

@Serializable
data class ApiErrorBodyDto(
    val message: String? = null,
    val type: String? = null,
    val code: JsonElement? = null
)
