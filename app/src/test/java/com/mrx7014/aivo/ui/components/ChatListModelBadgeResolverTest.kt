package com.mrx7014.aivo.ui.components

import com.mrx7014.aivo.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatListModelBadgeResolverTest {

    @Test
    fun resolvesBundledLogosForKnownModelFamilies() {
        val gemini = ChatListModelBadgeResolver.resolve("gemini-2.5-flash", "Google")
        assertEquals(R.drawable.ic_brand_gemini, gemini.logoRes)
        assertNull(gemini.fallbackLetter)
        assertTrue(gemini.displayName.contains("Gemini", ignoreCase = true))

        val llama = ChatListModelBadgeResolver.resolve("meta-llama/llama-3.3-70b-instruct:free", "OpenRouter")
        assertEquals(R.drawable.ic_brand_meta, llama.logoRes)
        assertNull(llama.fallbackLetter)
        assertTrue(llama.displayName.contains("Llama", ignoreCase = true))

        val deepseek = ChatListModelBadgeResolver.resolve("deepseek/deepseek-r1-0528:free", "OpenRouter")
        assertEquals(R.drawable.ic_brand_deepseek, deepseek.logoRes)
        assertNull(deepseek.fallbackLetter)

        val gpt = ChatListModelBadgeResolver.resolve("openai/gpt-4o-mini", "OpenAI")
        assertEquals(R.drawable.ic_brand_openai, gpt.logoRes)
        assertTrue(gpt.tintMonochrome)
        assertNull(gpt.fallbackLetter)

        val claude = ChatListModelBadgeResolver.resolve("anthropic/claude-3.5-sonnet", "OpenRouter")
        assertEquals(R.drawable.ic_brand_anthropic, claude.logoRes)
        assertNull(claude.fallbackLetter)

        val groqCompound = ChatListModelBadgeResolver.resolve("groq/compound-mini", "Groq")
        assertEquals(R.drawable.ic_brand_groq, groqCompound.logoRes)
    }

    @Test
    fun usesModelsFirstLetterWhenModelHasNoBundledLogo() {
        val custom = ChatListModelBadgeResolver.resolve("xortron-v2", "Aivo Dark")
        assertNull(custom.logoRes)
        assertEquals("X", custom.fallbackLetter)
        assertTrue(custom.displayName.isNotBlank())

        val arcee = ChatListModelBadgeResolver.resolve("arcee-ai/trinity-mini:free", "OpenRouter")
        assertNull(arcee.logoRes)
        assertEquals("T", arcee.fallbackLetter)
        assertEquals("Trinity Mini", arcee.displayName)
    }

    @Test
    fun hidesSecondLineAndUsesProviderFirstLetterForOldChatsWithUnknownModel() {
        val oldChat = ChatListModelBadgeResolver.resolve(modelId = null, providerName = "Groq")
        assertNull(oldChat.logoRes)
        assertEquals("", oldChat.displayName)
        assertEquals("G", oldChat.fallbackLetter)

        val blankModel = ChatListModelBadgeResolver.resolve(modelId = "   ", providerName = "openrouter")
        assertNull(blankModel.logoRes)
        assertEquals("", blankModel.displayName)
        assertEquals("O", blankModel.fallbackLetter)
    }

    @Test
    fun handlesArabicModelAndProviderNamesCleanly() {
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
    fun kimiFlagsDarkBackdropForLightModeContrast() {
        val kimi = ChatListModelBadgeResolver.resolve("moonshotai/kimi-k2-instruct", "Groq")
        assertEquals(R.drawable.ic_brand_kimi, kimi.logoRes)
        assertTrue(kimi.needsDarkLightModeBackdrop)
        assertNotNull(kimi.displayName)
    }
}
