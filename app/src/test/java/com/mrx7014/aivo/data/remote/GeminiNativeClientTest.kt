package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.domain.model.ChatMessage
import com.mrx7014.aivo.domain.model.MessageRole
import com.mrx7014.aivo.domain.model.ProviderConfig
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.SearchSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeminiNativeClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: GeminiNativeClient
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        client = GeminiNativeClient(OkHttpClient(), json).apply {
            overrideNativeApiBaseUrl = server.url("/v1beta").toString().trimEnd('/')
        }
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun detectsOnlyDirectOfficialGeminiApiHost() {
        val directGoogle = ProviderConfig(
            id = "p-google",
            name = "Google Gemini",
            preset = ProviderPreset.GOOGLE,
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai/",
            defaultModel = "gemini-2.5-flash",
            hasApiKey = true
        )
        val openRouterGemini = ProviderConfig(
            id = "p-or",
            name = "OpenRouter",
            preset = ProviderPreset.OPENROUTER,
            baseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "google/gemini-2.5-flash",
            hasApiKey = true
        )
        val customProxy = ProviderConfig(
            id = "p-proxy",
            name = "Proxy",
            preset = ProviderPreset.GOOGLE,
            baseUrl = "https://my-gemini-proxy.example.com/v1beta/openai",
            defaultModel = "gemini-2.5-flash",
            hasApiKey = true
        )
        val httpDirect = directGoogle.copy(baseUrl = "http://generativelanguage.googleapis.com/v1beta")

        assertTrue(GeminiNativeClient.isDirectGeminiProvider(directGoogle))
        assertFalse(GeminiNativeClient.isDirectGeminiProvider(openRouterGemini))
        assertFalse(GeminiNativeClient.isDirectGeminiProvider(customProxy))
        assertFalse(GeminiNativeClient.isDirectGeminiProvider(httpDirect))
        assertFalse(GeminiNativeClient.isDirectGeminiProvider(null))
    }

    @Test
    fun streamsGroundedReplyAndParsesChunksAndVerbatimSuggestions() = runTest {
        val renderedHtml = """<div class="container"><a class="chip" href="https://www.google.com/search?q=aivo">Aivo Android</a></div>"""
        val sseBody = buildString {
            appendLine(
                """data: {"candidates":[{"content":{"parts":[{"text":"Checking live info...","thought":true},{"text":"Hello "}]}}]}"""
            )
            appendLine()
            appendLine(
                """data: {"candidates":[{"content":{"parts":[{"text":"world!"}]},"finishReason":"STOP","groundingMetadata":{"webSearchQueries":["latest android news"],"searchEntryPoint":{"renderedContent":${json.encodeToString(kotlinx.serialization.serializer<String>(), renderedHtml)}},"groundingChunks":[{"web":{"uri":"https://developer.android.com/news","title":"Android Developers"}}]}}],"usageMetadata":{"promptTokenCount":15,"candidatesTokenCount":8,"totalTokenCount":23}}"""
            )
            appendLine()
        }

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(sseBody)
        )

        val history = listOf(
            ChatMessage(
                id = "u1",
                conversationId = "c1",
                role = MessageRole.USER,
                content = "What is the latest Android news?",
                createdAt = 1000L
            )
        )

        val events = client.streamGroundedGenerateContent(
            apiKey = "AIzaTestKey123",
            modelId = "models/gemini-2.5-flash",
            systemPrompt = "You are Aivo.",
            historyMessages = history,
            enableThinking = true
        ).toList()

        val recorded = server.takeRequest()
        assertEquals("/v1beta/models/gemini-2.5-flash:streamGenerateContent?alt=sse", recorded.path)
        assertEquals("AIzaTestKey123", recorded.getHeader("x-goog-api-key"))
        val reqBody = recorded.body.readUtf8()
        assertTrue("Request must enable native google_search tool", reqBody.contains(""""google_search""""))
        assertTrue("Request must include systemInstruction", reqBody.contains(""""systemInstruction""""))

        val reasoning = events.filterIsInstance<GeminiStreamEvent.ReasoningDelta>().joinToString("") { it.text }
        val text = events.filterIsInstance<GeminiStreamEvent.ContentDelta>().joinToString("") { it.text }
        val grounding = events.filterIsInstance<GeminiStreamEvent.GroundingUpdate>().lastOrNull()
        val completed = events.filterIsInstance<GeminiStreamEvent.Completed>().lastOrNull()

        assertEquals("Checking live info...", reasoning)
        assertEquals("Hello world!", text)
        assertNotNull(grounding)
        assertEquals(renderedHtml, grounding?.searchSuggestionsHtml)
        assertEquals(1, grounding?.sources?.size)
        assertEquals("https://developer.android.com/news", grounding?.sources?.first()?.url)
        assertEquals("Android Developers", grounding?.sources?.first()?.title)
        assertNotNull(completed)
        assertEquals(8, completed?.usage?.completionTokens)
    }

    @Test
    fun emitsExplicitFailureWithoutSilentFallbackOnQuotaOrUnsupportedModel() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"error":{"code":429,"message":"Grounding quota exceeded for key","status":"RESOURCE_EXHAUSTED"}}""")
        )

        val events = client.streamGroundedGenerateContent(
            apiKey = "AIzaKey",
            modelId = "gemini-2.5-flash",
            systemPrompt = "",
            historyMessages = listOf(
                ChatMessage("u1", "c1", MessageRole.USER, "Test", createdAt = 100L)
            )
        ).toList()

        val failed = events.filterIsInstance<GeminiStreamEvent.Failed>().firstOrNull()
        assertNotNull(failed)
        assertEquals(429, failed?.httpStatus)
        assertTrue(failed?.message?.contains("Grounding quota exceeded") == true)
        assertFalse(failed?.isThinkingConfigRejected == true)
    }

    @Test
    fun sessionCacheAndTwoYearRetentionHelperBehaveCorrectly() {
        val created = 1_700_000_000_000L
        val expiresAt = GeminiGroundingSessionCache.computeExpiryTimestamp(created)
        assertEquals(created + 730L * 24L * 60L * 60L * 1000L, expiresAt)
        assertFalse(GeminiGroundingSessionCache.isExpired(expiresAt, created + 1000L))
        assertTrue(GeminiGroundingSessionCache.isExpired(expiresAt, expiresAt))
        assertTrue(GeminiGroundingSessionCache.isExpired(expiresAt, expiresAt + 1L))

        val cache = GeminiGroundingSessionCache()
        cache.put(
            "m1",
            GeminiLiveGroundingData(
                sources = listOf(SearchSource("Test", "https://example.com", "Google Search")),
                searchSuggestionsHtml = "<div>chips</div>"
            )
        )
        assertEquals("<div>chips</div>", cache.get("m1")?.searchSuggestionsHtml)
        cache.clear()
        assertNull(cache.get("m1"))
    }
}
