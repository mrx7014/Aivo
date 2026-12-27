package com.mrx7014.aivo

import com.mrx7014.aivo.core.crypto.SecurityQuestion
import com.mrx7014.aivo.core.crypto.UncensoredPasswordHasher
import com.mrx7014.aivo.core.preferences.HuggingFaceLinkKind
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import com.mrx7014.aivo.core.preferences.UncensoredApiMode
import com.mrx7014.aivo.core.preferences.UncensoredModel
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.components.DarkBootVariant
import com.mrx7014.aivo.ui.components.DarkBootVariantPicker
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UncensoredFeaturesTest {

    @Test
    fun parseHuggingFaceSpacePageUrlNormalizesHostAndDots() {
        val parsed = HuggingFaceUrlParser.parse(
            "https://huggingface.co/spaces/Daankular/qwen-image-2.1-uncensored-aio-loras"
        )
        assertNotNull(parsed)
        assertEquals(HuggingFaceLinkKind.SPACE_PAGE, parsed!!.kind)
        assertEquals("Daankular/qwen-image-2.1-uncensored-aio-loras", parsed.spaceRepoId)
        assertEquals("https://daankular-qwen-image-2-1-uncensored-aio-loras.hf.space", parsed.baseUrl)
        assertEquals(
            "https://daankular-qwen-image-2-1-uncensored-aio-loras.hf.space/v1/chat/completions",
            parsed.endpointUrl
        )
        assertTrue(parsed.needsLiveDiscovery)
    }

    @Test
    fun parseHuggingFaceBlogPostAndExtractEmbeddedApiAndModel() {
        val blogUrl = "https://huggingface.co/blog/Oathbreaker-AI/uncensored-qwen4-api"
        val parsed = HuggingFaceUrlParser.parse(blogUrl)
        assertNotNull(parsed)
        assertEquals(HuggingFaceLinkKind.BLOG_POST, parsed!!.kind)
        assertTrue(parsed.needsLiveDiscovery)

        val sampleBlogHtml = """
            <html><body>
            <pre>curl https://oathbreaker.ai/v1/chat/completions \
              -d '{&quot;model&quot;: &quot;oathbreaker-qwen4-35b-a3b&quot;, &quot;messages&quot;: []}'</pre>
            </body></html>
        """.trimIndent()
        val extracted = HuggingFaceUrlParser.extractFromBlogHtml(sampleBlogHtml, blogUrl)
        assertNotNull(extracted)
        assertEquals(HuggingFaceLinkKind.OPENAI_COMPATIBLE, extracted!!.kind)
        assertEquals("https://oathbreaker.ai/v1", extracted.baseUrl)
        assertEquals("https://oathbreaker.ai/v1/chat/completions", extracted.endpointUrl)
        assertEquals("oathbreaker-qwen4-35b-a3b", extracted.suggestedModelId)
        assertEquals(UncensoredApiMode.OPENAI, extracted.apiMode)
        assertEquals(blogUrl, extracted.sourceUrl)
    }

    @Test
    fun parseHuggingFaceModelRepoRoutesThroughHfRouter() {
        val parsed = HuggingFaceUrlParser.parse("https://huggingface.co/Qwen/Qwen2.5-72B-Instruct")
        assertNotNull(parsed)
        assertEquals(HuggingFaceLinkKind.MODEL_REPO, parsed!!.kind)
        assertEquals(HuggingFaceUrlParser.HF_ROUTER_BASE_URL, parsed.baseUrl)
        assertEquals(HuggingFaceUrlParser.HF_ROUTER_CHAT_URL, parsed.endpointUrl)
        assertEquals("Qwen/Qwen2.5-72B-Instruct", parsed.suggestedModelId)
        assertEquals(UncensoredApiMode.OPENAI, parsed.apiMode)
    }

    @Test
    fun parseDirectHfSpaceUrlKeepsNameOverrideAndDarklinkMode() {
        val parsed = HuggingFaceUrlParser.parse("darkc0de-chat.hf.space/", customName = "My Xortron")
        assertNotNull(parsed)
        assertEquals(HuggingFaceLinkKind.HF_SPACE_HOST, parsed!!.kind)
        assertEquals("My Xortron", parsed.suggestedName)
        assertEquals("https://darkc0de-chat.hf.space/", parsed.sourceUrl)
        assertEquals("https://darkc0de-chat.hf.space/v1/chat/completions", parsed.endpointUrl)
        assertEquals(UncensoredApiMode.DARKLINK, parsed.apiMode)
    }

    @Test
    fun parseOpenAiCompatibleUrlNormalizesCompletionsPath() {
        val parsed = HuggingFaceUrlParser.parse(
            "https://api.example.com/v1",
            customModelId = "custom/model-7b"
        )
        assertNotNull(parsed)
        assertEquals(HuggingFaceLinkKind.OPENAI_COMPATIBLE, parsed!!.kind)
        assertEquals("https://api.example.com/v1", parsed.baseUrl)
        assertEquals("https://api.example.com/v1/chat/completions", parsed.endpointUrl)
        assertEquals("custom/model-7b", parsed.suggestedModelId)
        assertEquals(UncensoredApiMode.OPENAI, parsed.apiMode)
    }

    @Test
    fun parseInvalidUrlReturnsNull() {
        assertNull(HuggingFaceUrlParser.parse(""))
        assertNull(HuggingFaceUrlParser.parse("not a link"))
    }

    @Test
    fun legacyUncensoredModelJsonDeserializesWithDefaults() {
        val legacyJson = """
            {
              "id": "custom-1",
              "name": "Legacy Model",
              "sourceUrl": "https://darkc0de-chat.hf.space/",
              "endpointUrl": "https://darkc0de-chat.hf.space/v1/chat/completions"
            }
        """.trimIndent()
        val json = Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<UncensoredModel>(legacyJson)
        assertEquals("Legacy Model", decoded.name)
        assertEquals(ProviderPreset.HUGGINGFACE, decoded.providerPreset)
        assertEquals(UncensoredApiMode.AUTO, decoded.apiMode)
        assertFalse(decoded.hasApiKey)
    }

    @Test
    fun darkBootVariantPickerNeverRepeatsImmediately() {
        val first = DarkBootVariantPicker.nextVariant(1)
        val second = DarkBootVariantPicker.nextVariant(2)
        assertNotNull(first)
        assertNotNull(second)
        assertTrue(DarkBootVariant.entries.size >= 5)
        assertNotEquals(first, second)
    }

    @Test
    fun passwordHashingSupportsAlphanumericAndUnicodeWithSalt() {
        val h1 = UncensoredPasswordHasher.hashPassword("Xortron2026")
        val h2 = UncensoredPasswordHasher.hashPassword("Xortron2026")
        assertNotEquals(h1.saltBase64, h2.saltBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(UncensoredPasswordHasher.verifyPassword("Xortron2026", h1.hashBase64, h1.saltBase64))
        assertFalse(UncensoredPasswordHasher.verifyPassword("wrong", h1.hashBase64, h1.saltBase64))
    }

    @Test
    fun securityAnswerVerificationNormalizesCaseAndWhitespace() {
        val hashed = UncensoredPasswordHasher.hashAnswer("  Cairo   Egypt ")
        assertTrue(UncensoredPasswordHasher.verifyAnswer("cairo egypt", hashed.hashBase64, hashed.saltBase64))
        assertFalse(UncensoredPasswordHasher.verifyAnswer("alexandria", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun randomSecurityQuestionExcludesCurrent() {
        val next = SecurityQuestion.randomExcluding(SecurityQuestion.FATHER_NAME.id)
        assertNotEquals(SecurityQuestion.FATHER_NAME, next)
    }
}

