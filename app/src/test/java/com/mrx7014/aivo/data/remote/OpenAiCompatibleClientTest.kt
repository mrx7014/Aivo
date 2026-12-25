package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.data.remote.dto.ChatCompletionRequestDto
import com.mrx7014.aivo.data.remote.dto.ChatMessageDto
import com.mrx7014.aivo.data.remote.dto.UncensoredChatRequestDto
import com.mrx7014.aivo.domain.model.HealthStatus
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OpenAiCompatibleClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OpenAiCompatibleClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
            explicitNulls = false
        }
        client = OpenAiCompatibleClient(OkHttpClient(), json)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun streamsSseDeltasReasoningAndCompletion() = runTest {
        val sseBody = buildString {
            appendLine("""data: {"choices":[{"delta":{"reasoning_content":"Thinking..."}}]}""")
            appendLine()
            appendLine("""data: {"choices":[{"delta":{"content":"Hello "}}]}""")
            appendLine()
            appendLine("""data: {"choices":[{"delta":{"content":"Aivo!"},"finish_reason":"stop"}],"usage":{"prompt_tokens":10,"completion_tokens":4,"total_tokens":14}}""")
            appendLine()
            appendLine("data: [DONE]")
        }
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "text/event-stream")
                .setBody(sseBody)
        )

        val events = client.streamChat(
            baseUrl = server.url("/v1").toString(),
            apiKey = "sk-test-secret-1234567890",
            requestDto = ChatCompletionRequestDto(
                model = "test-model",
                messages = listOf(ChatMessageDto("user", JsonPrimitive("Hi")))
            )
        ).toList()

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertEquals("Bearer sk-test-secret-1234567890", recorded.getHeader("Authorization"))

        val content = events.filterIsInstance<ChatStreamEvent.ContentDelta>().joinToString("") { it.text }
        val reasoning = events.filterIsInstance<ChatStreamEvent.ReasoningDelta>().joinToString("") { it.text }
        val completed = events.filterIsInstance<ChatStreamEvent.Completed>().single()

        assertEquals("Hello Aivo!", content)
        assertEquals("Thinking...", reasoning)
        assertEquals("stop", completed.finishReason)
        assertEquals(14, completed.usage?.totalTokens)
    }

    @Test
    fun streamsUncensoredChatWithQueueStatusAndNoAuthHeader() = runTest {
        val sseBody = buildString {
            appendLine("""data: {"queue_status": {"state": "processing", "position": 0}}""")
            appendLine()
            appendLine("""data: {"choices":[{"delta":{"content":"dark "}}]}""")
            appendLine()
            appendLine("""data: {"choices":[{"delta":{"content":"online"}}]}""")
            appendLine()
            appendLine("data: [DONE]")
        }
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "text/event-stream")
                .setBody(sseBody)
        )

        val events = client.streamUncensoredChat(
            requestDto = UncensoredChatRequestDto(
                messages = listOf(ChatMessageDto("user", JsonPrimitive("ping"))),
                stream = true,
                web = true
            ),
            endpointUrl = server.url("/v1/chat/completions").toString()
        ).toList()

        val recorded = server.takeRequest()
        assertEquals("/v1/chat/completions", recorded.path)
        assertNull(recorded.getHeader("Authorization"))
        val sentBody = recorded.body.readUtf8()
        assertTrue(sentBody.contains("\"stream\":true"))
        assertTrue(sentBody.contains("\"web\":true"))

        val queueEvent = events.filterIsInstance<ChatStreamEvent.QueueStatus>().single()
        assertEquals("processing", queueEvent.state)
        assertEquals(0, queueEvent.position)

        val content = events.filterIsInstance<ChatStreamEvent.ContentDelta>().joinToString("") { it.text }
        assertEquals("dark online", content)
        assertEquals(1, events.filterIsInstance<ChatStreamEvent.Completed>().size)
    }

    @Test
    fun redactsApiKeyFromHttpErrorMessages() = runTest {
        val secret = "sk-super-secret-value-99999"
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"error":{"message":"Quota exceeded for $secret"}}""")
        )

        val events = client.streamChat(
            baseUrl = server.url("/v1").toString(),
            apiKey = secret,
            requestDto = ChatCompletionRequestDto(
                model = "test-model",
                messages = listOf(ChatMessageDto("user", JsonPrimitive("Hi")))
            )
        ).toList()

        val failed = events.filterIsInstance<ChatStreamEvent.Failed>().single()
        assertEquals(429, failed.httpStatus)
        assertTrue(failed.isRetryable)
        assertFalse(failed.message.contains(secret))
        assertTrue(failed.message.contains("[REDACTED]"))
    }

    @Test
    fun checkHealthReportsHealthyAndLatency() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"id":"model-a"},{"id":"model-b"}]}""")
        )

        val result = client.checkHealth(server.url("/v1").toString(), "sk-123456789012")
        assertEquals(HealthStatus.HEALTHY, result.status)
        assertEquals(200, result.httpStatus)
        assertEquals(2, result.modelCount)
        assertTrue(result.latencyMs >= 0L)
    }

    @Test
    fun fetchModelsParsesOpenRouterPricingAndArchitecture() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "data": [
                        {
                          "id": "nvidia/nemotron-3.5-super-vl:free",
                          "name": "Nemotron 3.5 Super VL (free)",
                          "context_length": 1000000,
                          "pricing": {"prompt": "0", "completion": "0"},
                          "architecture": {"modality": "text+image->text"},
                          "supported_parameters": ["tools", "reasoning"]
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val fetched = client.fetchModels(server.url("/v1").toString(), "").getOrThrow()
        assertEquals(1, fetched.models.size)
        val model = fetched.models.first()
        assertEquals("0", model.pricing?.prompt)
        assertEquals("0", model.pricing?.completion)
        assertEquals("text+image->text", model.architecture?.modality)
    }
}
