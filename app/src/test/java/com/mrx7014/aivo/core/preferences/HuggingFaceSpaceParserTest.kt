package com.mrx7014.aivo.core.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HuggingFaceSpaceParserTest {

    @Test
    fun parsesCanonicalSpaceUrl() {
        val parsed = HuggingFaceUrlParser.parseSpaceLink("https://huggingface.co/spaces/abidlabs/en2fr")
        assertNotNull(parsed)
        assertEquals("abidlabs/en2fr", parsed?.repoId)
        assertEquals("abidlabs-en2fr", parsed?.subdomain)
        assertEquals("https://abidlabs-en2fr.hf.space", parsed?.directUrl)
        assertEquals("https://huggingface.co/spaces/abidlabs/en2fr", parsed?.canonicalPageUrl)
    }

    @Test
    fun parsesDirectHfSpaceUrl() {
        val parsed = HuggingFaceUrlParser.parseSpaceLink("https://darkc0de-chat.hf.space/some/subpath?foo=1")
        assertNotNull(parsed)
        assertNull(parsed?.repoId)
        assertEquals("darkc0de-chat", parsed?.subdomain)
        assertEquals("https://darkc0de-chat.hf.space", parsed?.directUrl)
    }

    @Test
    fun parsesOwnerSlashNameShorthand() {
        val parsed = HuggingFaceUrlParser.parseSpaceLink("Qwen/Qwen2.5-Max-Demo")
        assertNotNull(parsed)
        assertEquals("Qwen/Qwen2.5-Max-Demo", parsed?.repoId)
        assertEquals("qwen-qwen2-5-max-demo", parsed?.subdomain)
        assertEquals("https://qwen-qwen2-5-max-demo.hf.space", parsed?.directUrl)
    }

    @Test
    fun rejectsNonHttpsAndNonHuggingFaceHosts() {
        assertNull(HuggingFaceUrlParser.parseSpaceLink("http://huggingface.co/spaces/abidlabs/en2fr"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("http://abidlabs-en2fr.hf.space"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("https://evil.com/spaces/abidlabs/en2fr"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("https://evil.hf.space.attacker.com"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("https://huggingface.co/meta-llama/Llama-3"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("https://huggingface.co/datasets/squad"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("https://user:pass@abidlabs-en2fr.hf.space"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("example.com/path"))
        assertNull(HuggingFaceUrlParser.parseSpaceLink("javascript:alert(1)"))
    }

    @Test
    fun extractsSpaceLinkFromBrowserSharedText() {
        val shared = "Try this awesome demo: https://huggingface.co/spaces/abidlabs/en2fr! Looks great."
        val parsed = HuggingFaceUrlParser.extractSpaceLinkFromSharedText(shared)
        assertNotNull(parsed)
        assertEquals("abidlabs/en2fr", parsed?.repoId)

        val nonSpace = "Check https://example.com/article for details"
        assertNull(HuggingFaceUrlParser.extractSpaceLinkFromSharedText(nonSpace))
        assertEquals("https://example.com/article", HuggingFaceUrlParser.extractFirstUrl(nonSpace))
    }

    @Test
    fun restrictsWebViewNavigationToExactSpaceAndHuggingFace() {
        val direct = "https://abidlabs-en2fr.hf.space"
        assertTrue(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("https://abidlabs-en2fr.hf.space/chat", direct))
        assertTrue(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("https://huggingface.co/spaces/abidlabs/en2fr", direct))
        assertFalse(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("https://other-space.hf.space", direct))
        assertFalse(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("https://accounts.google.com/signin", direct))
        assertFalse(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("http://abidlabs-en2fr.hf.space", direct))
        assertFalse(HuggingFaceUrlParser.isAllowedSpaceNavigationUrl("file:///etc/passwd", direct))
    }
}
