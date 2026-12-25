package com.mrx7014.aivo.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebSearchParsersTest {

    @Test
    fun `parses Tavily JSON response`() {
        val body = """
            {
              "results": [
                {"title": "Kotlin Docs", "url": "https://kotlinlang.org", "content": "Official Kotlin docs"}
              ]
            }
        """.trimIndent()
        val hits = WebSearchParsers.parseTavily(body)
        assertEquals(1, hits.size)
        assertEquals("Kotlin Docs", hits[0].title)
        assertEquals("https://kotlinlang.org", hits[0].url)
        assertEquals("Official Kotlin docs", hits[0].snippet)
    }

    @Test
    fun `parses Brave JSON response`() {
        val body = """
            {
              "web": {
                "results": [
                  {"title": "Android", "url": "https://developer.android.com", "description": "Build Android apps"}
                ]
              }
            }
        """.trimIndent()
        val hits = WebSearchParsers.parseBrave(body)
        assertEquals(1, hits.size)
        assertEquals("Android", hits[0].title)
        assertEquals("Build Android apps", hits[0].snippet)
    }

    @Test
    fun `parses Serper JSON response`() {
        val body = """
            {
              "organic": [
                {"title": "Aivo", "link": "https://github.com/MRX7014/Aivo", "snippet": "Open-source Android AI client"}
              ]
            }
        """.trimIndent()
        val hits = WebSearchParsers.parseSerper(body)
        assertEquals(1, hits.size)
        assertEquals("https://github.com/MRX7014/Aivo", hits[0].url)
    }

    @Test
    fun `formats search hits inside untrusted wrapper`() {
        val formatted = WebSearchParsers.formatUntrustedResults(
            query = "aivo",
            hits = listOf(SearchHit("Aivo", "https://github.com/MRX7014/Aivo", "Android app"))
        )
        assertTrue(formatted.contains("<untrusted_web_search_results"))
        assertTrue(formatted.contains("untrusted external data"))
        assertTrue(formatted.contains("https://github.com/MRX7014/Aivo"))
    }
}
