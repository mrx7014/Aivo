package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.domain.model.SpaceAvailabilityState
import com.mrx7014.aivo.domain.model.SpaceMode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class HuggingFaceSpaceClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: HuggingFaceSpaceClient
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        client = HuggingFaceSpaceClient(OkHttpClient(), json).apply {
            allowHttpForTests = true
        }
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun detectsOpenAiModeViaV1ModelsWithoutAuthHeaderByDefault() = runTest {
        val recordedHeaders = mutableListOf<String?>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                recordedHeaders.add(request.getHeader("Authorization"))
                return when (request.path) {
                    "/v1/models" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"object":"list","data":[{"id":"qwen-space-model","object":"model"}]}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val result = client.detectSpaceMode(
            directUrl = server.url("").toString().trimEnd('/'),
            runtimeStage = "RUNNING"
        )

        assertEquals(SpaceMode.OPENAI, result.mode)
        assertEquals("qwen-space-model", result.openaiModelId)
        assertNull("User HF API token must never be sent automatically", recordedHeaders.firstOrNull())
    }

    @Test
    fun detectsGradioNativeWhenV1NotAvailable() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/v1/models" -> MockResponse().setResponseCode(404)
                    "/gradio_api/info" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "named_endpoints": {
                                "/chat": {
                                  "api_visibility": "public",
                                  "parameters": [
                                    {"parameter_name": "message", "component": "Textbox", "python_type": {"type": "str"}, "parameter_has_default": false}
                                  ],
                                  "returns": [
                                    {"component": "Textbox", "python_type": {"type": "str"}}
                                  ]
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val result = client.detectSpaceMode(
            directUrl = server.url("").toString().trimEnd('/'),
            runtimeStage = "RUNNING"
        )

        assertEquals(SpaceMode.GRADIO_NATIVE, result.mode)
        assertNotNull(result.gradioSpec)
        assertEquals("/chat", result.gradioSpec?.endpointName)
    }

    @Test
    fun fallsBackToWebViewWhenSpaceIsOnlineWithNoSupportedApi() = runTest {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return MockResponse().setResponseCode(404).setBody("Not found")
            }
        }

        val result = client.detectSpaceMode(
            directUrl = server.url("").toString().trimEnd('/'),
            runtimeStage = "RUNNING"
        )

        assertEquals(SpaceMode.WEBVIEW, result.mode)
    }

    @Test
    fun keepsDetectionPendingWhenSpaceIsSleepingOrBuilding() = runTest {
        val result = client.detectSpaceMode(
            directUrl = server.url("").toString().trimEnd('/'),
            runtimeStage = "SLEEPING"
        )

        assertEquals(SpaceMode.PENDING, result.mode)
        assertEquals(SpaceAvailabilityState.SLEEPING_OR_STARTING, result.availability)
    }

    @Test
    fun attachesOnlyExplicitPerSpaceTokenWhenProvided() = runTest {
        var authHeader: String? = null
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                authHeader = request.getHeader("Authorization")
                return MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"object":"list","data":[{"id":"private-model"}]}""")
            }
        }

        val result = client.detectSpaceMode(
            directUrl = server.url("").toString().trimEnd('/'),
            runtimeStage = "RUNNING",
            spaceApiKey = "hf_per_space_test_token"
        )

        assertEquals(SpaceMode.OPENAI, result.mode)
        assertEquals("Bearer hf_per_space_test_token", authHeader)
    }
}
