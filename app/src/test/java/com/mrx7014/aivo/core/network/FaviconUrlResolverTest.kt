package com.mrx7014.aivo.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FaviconUrlResolverTest {

    @Test
    fun resolvesDirectFaviconUrlFromOrigin() {
        assertEquals(
            "https://docs.kotlinlang.org/favicon.ico",
            FaviconUrlResolver.resolveFaviconUrl("https://docs.kotlinlang.org/docs/home.html?lang=en")
        )
        assertEquals(
            "https://example.com:8443/favicon.ico",
            FaviconUrlResolver.resolveFaviconUrl("https://example.com:8443/path/to/article")
        )
        assertEquals(
            "http://localhost:8080/favicon.ico",
            FaviconUrlResolver.resolveFaviconUrl("http://localhost:8080/test")
        )
    }

    @Test
    fun rejectsNonHttpSchemesAndInvalidUrls() {
        assertNull(FaviconUrlResolver.resolveFaviconUrl("javascript:alert(1)"))
        assertNull(FaviconUrlResolver.resolveFaviconUrl("file:///etc/passwd"))
        assertNull(FaviconUrlResolver.resolveFaviconUrl("not a url"))
    }

    @Test
    fun extractsDomainAndFallbackInitial() {
        assertEquals("github.com", FaviconUrlResolver.extractDomain("https://www.github.com/mrx7014/Aivo"))
        assertEquals("G", FaviconUrlResolver.fallbackInitial("https://www.github.com/mrx7014/Aivo"))
        assertEquals("?", FaviconUrlResolver.fallbackInitial("invalid"))
    }
}
