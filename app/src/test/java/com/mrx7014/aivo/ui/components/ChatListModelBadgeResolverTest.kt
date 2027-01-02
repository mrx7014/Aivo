package com.mrx7014.aivo.ui.components

import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.DEFAULT_DPI_SCALE
import com.mrx7014.aivo.core.preferences.UserSettings
import com.mrx7014.aivo.domain.model.ProviderPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatListModelBadgeResolverTest {

    @Test
    fun resolvesProviderLogoInsteadOfModelMakerLogo() {
        val deepseekOnOpenRouter = ChatListModelBadgeResolver.resolve(
            modelId = "deepseek/deepseek-r1-0528:free",
            providerName = "OpenRouter",
            providerPreset = ProviderPreset.OPENROUTER
        )
        assertEquals(R.drawable.ic_brand_openrouter, deepseekOnOpenRouter.logoRes)
        assertTrue(deepseekOnOpenRouter.tintMonochrome)
        assertNull(deepseekOnOpenRouter.fallbackLetter)
        assertTrue(deepseekOnOpenRouter.displayName.contains("DeepSeek", ignoreCase = true))

        val llamaOnGroq = ChatListModelBadgeResolver.resolve(
            modelId = "meta-llama/llama-3.3-70b-versatile",
            providerName = "Groq",
            providerPreset = ProviderPreset.GROQ
        )
        assertEquals(R.drawable.ic_brand_groq, llamaOnGroq.logoRes)
        assertNull(llamaOnGroq.fallbackLetter)
        assertTrue(llamaOnGroq.displayName.contains("Llama", ignoreCase = true))

        val claudeOnOpenRouterByName = ChatListModelBadgeResolver.resolve(
            modelId = "anthropic/claude-3.5-sonnet",
            providerName = "OpenRouter"
        )
        assertEquals(R.drawable.ic_brand_openrouter, claudeOnOpenRouterByName.logoRes)
        assertNull(claudeOnOpenRouterByName.fallbackLetter)

        val geminiOnGoogle = ChatListModelBadgeResolver.resolve(
            modelId = "gemini-2.5-flash",
            providerName = "Google Gemini",
            providerPreset = ProviderPreset.GOOGLE
        )
        assertEquals(R.drawable.ic_brand_gemini, geminiOnGoogle.logoRes)
        assertNull(geminiOnGoogle.fallbackLetter)

        val nimLlama = ChatListModelBadgeResolver.resolve(
            modelId = "meta/llama-3.1-405b-instruct",
            providerName = "NVIDIA NIM",
            providerPreset = ProviderPreset.NVIDIA
        )
        assertEquals(R.drawable.ic_brand_nvidia, nimLlama.logoRes)
        assertNull(nimLlama.fallbackLetter)

        val openaiDirect = ChatListModelBadgeResolver.resolve(
            modelId = "gpt-4o-mini",
            providerName = "OpenAI"
        )
        assertEquals(R.drawable.ic_brand_openai, openaiDirect.logoRes)
        assertTrue(openaiDirect.tintMonochrome)
    }

    @Test
    fun usesCustomProviderFirstLetterInsteadOfModelMakerLogo() {
        val customGateway = ChatListModelBadgeResolver.resolve(
            modelId = "deepseek/deepseek-r1",
            providerName = "My Local Gateway",
            providerPreset = ProviderPreset.CUSTOM
        )
        assertNull(customGateway.logoRes)
        assertEquals("M", customGateway.fallbackLetter)
        assertTrue(customGateway.displayName.contains("DeepSeek", ignoreCase = true))

        val aivoDark = ChatListModelBadgeResolver.resolve("xortron-v2", "Aivo Dark")
        assertNull(aivoDark.logoRes)
        assertEquals("A", aivoDark.fallbackLetter)
        assertTrue(aivoDark.displayName.isNotBlank())
    }

    @Test
    fun hidesSecondLineAndUsesProviderLogoForOldChatsWithUnknownModel() {
        val oldGroq = ChatListModelBadgeResolver.resolve(modelId = null, providerName = "Groq")
        assertEquals(R.drawable.ic_brand_groq, oldGroq.logoRes)
        assertEquals("", oldGroq.displayName)
        assertNull(oldGroq.fallbackLetter)

        val customBlankModel = ChatListModelBadgeResolver.resolve(modelId = "   ", providerName = "Custom Box")
        assertNull(customBlankModel.logoRes)
        assertEquals("", customBlankModel.displayName)
        assertEquals("C", customBlankModel.fallbackLetter)
    }

    @Test
    fun handlesLegacyChatsWithMissingProviderAndArabicNames() {
        val legacyKimi = ChatListModelBadgeResolver.resolve(
            modelId = "moonshotai/kimi-k2-instruct",
            providerName = null
        )
        assertEquals(R.drawable.ic_brand_kimi, legacyKimi.logoRes)
        assertTrue(legacyKimi.needsDarkLightModeBackdrop)
        assertNotNull(legacyKimi.displayName)

        val arabicCustom = ChatListModelBadgeResolver.resolve(modelId = "نموذج مخصص", providerName = null)
        assertNull(arabicCustom.logoRes)
        assertEquals("ن", arabicCustom.fallbackLetter)
        assertEquals("نموذج مخصص", arabicCustom.displayName)

        val completelyUnknown = ChatListModelBadgeResolver.resolve(modelId = null, providerName = null)
        assertNull(completelyUnknown.logoRes)
        assertEquals("", completelyUnknown.displayName)
        assertNull(completelyUnknown.fallbackLetter)
    }

    @Test
    fun defaultRelativeUiScaleIsNinetyPercent() {
        assertEquals(0.90f, DEFAULT_DPI_SCALE, 0.0001f)
        assertEquals(0.90f, UserSettings().dpiScale, 0.0001f)
        // Relative scale: 420 dpi * 0.90 = 378 dpi
        assertEquals(378, kotlin.math.round(420 * DEFAULT_DPI_SCALE).toInt())
    }
}
