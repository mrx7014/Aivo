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

    @Test
    fun `parses DuckDuckGo Lite HTML regardless of href and class attribute order and unwraps uddg`() {
        val html = """
            <table>
              <tr><td><a rel="nofollow" href="https://kotlinlang.org/docs/coroutines-overview.html" class='result-link'>Coroutines | Kotlin Docs</a></td></tr>
              <tr><td class='result-snippet'><b>Kotlin</b> coroutines guide for async code.</td></tr>
              <tr><td><a class="result-link" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fdeveloper.android.com%2Fkotlin%2Fcoroutines&amp;rut=abc">Android Coroutines</a></td></tr>
              <tr><td class="result-snippet">Official Android documentation for coroutines.</td></tr>
              <tr><td><a rel="nofollow" href="https://duckduckgo.com/y.js?ad_provider=bing" class='result-link'>Sponsored Ad</a></td></tr>
            </table>
        """.trimIndent()

        val hits = WebSearchParsers.parseDuckDuckGoLiteHtml(html)
        assertEquals(2, hits.size)
        assertEquals("Coroutines | Kotlin Docs", hits[0].title)
        assertEquals("https://kotlinlang.org/docs/coroutines-overview.html", hits[0].url)
        assertEquals("Kotlin coroutines guide for async code.", hits[0].snippet)
        assertEquals("Android Coroutines", hits[1].title)
        assertEquals("https://developer.android.com/kotlin/coroutines", hits[1].url)
        assertEquals("Official Android documentation for coroutines.", hits[1].snippet)
    }

    @Test
    fun `parses DuckDuckGo HTML endpoint markup and strips entities`() {
        val html = """
            <div class="result">
              <a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fdeveloper.android.com%2Fcompose">Jetpack Compose &amp; Android</a>
              <a class="result__snippet" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fdeveloper.android.com%2Fcompose">Build modern UIs with <b>Jetpack</b> Compose.</a>
            </div>
        """.trimIndent()

        val hits = WebSearchParsers.parseDuckDuckGoHtml(html)
        assertEquals(1, hits.size)
        assertEquals("Jetpack Compose & Android", hits[0].title)
        assertEquals("https://developer.android.com/compose", hits[0].url)
        assertEquals("Build modern UIs with Jetpack Compose.", hits[0].snippet)
    }

    @Test
    fun `parses Wikipedia Arabic and English search JSON`() {
        val body = """
            {
              "query": {
                "search": [
                  {"title": "الذكاء الاصطناعي", "snippet": "<span class=\"searchmatch\">الذكاء</span> الاصطناعي هو مجال في علوم الحاسوب"}
                ]
              }
            }
        """.trimIndent()

        val hits = WebSearchParsers.parseWikipediaSearchJson(body, lang = "ar")
        assertEquals(1, hits.size)
        assertEquals("الذكاء الاصطناعي", hits[0].title)
        assertTrue(hits[0].url.startsWith("https://ar.wikipedia.org/wiki/"))
        assertEquals("الذكاء الاصطناعي هو مجال في علوم الحاسوب", hits[0].snippet)
    }

    @Test
    fun `parses DuckDuckGo Instant Answer JSON`() {
        val body = """
            {
              "Heading": "Kotlin",
              "AbstractText": "Kotlin is a cross-platform programming language.",
              "AbstractURL": "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
              "RelatedTopics": [
                {"Text": "JetBrains - Creators of Kotlin", "FirstURL": "https://duckduckgo.com/JetBrains"}
              ]
            }
        """.trimIndent()

        val hits = WebSearchParsers.parseDuckDuckGoInstantAnswerJson(body)
        assertEquals(2, hits.size)
        assertEquals("Kotlin", hits[0].title)
        assertEquals("https://en.wikipedia.org/wiki/Kotlin_(programming_language)", hits[0].url)
        assertEquals("JetBrains", hits[1].title)
    }

    @Test
    fun `parses News RSS XML with Arabic title and source publisher`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"><channel>
              <item>
                <title>سعر الدولار اليوم في البنوك - اليوم السابع</title>
                <link>https://news.google.com/rss/articles/test123</link>
                <pubDate>Thu, 31 Dec 2026 07:43:00 GMT</pubDate>
                <source url="https://www.youm7.com">اليوم السابع</source>
              </item>
            </channel></rss>
        """.trimIndent()

        val hits = WebSearchParsers.parseRssSearchXml(xml, maxResults = 5)
        assertEquals(1, hits.size)
        assertEquals("سعر الدولار اليوم في البنوك - اليوم السابع", hits[0].title)
        assertEquals("https://news.google.com/rss/articles/test123", hits[0].url)
        assertTrue(hits[0].snippet.contains("اليوم السابع"))
        assertTrue(hits[0].snippet.contains("31 Dec 2026"))
    }

    @Test
    fun `merges fallback outcomes deduplicating URLs and selecting clean tag`() {
        val wiki = WebSearchOutcome(
            query = "kotlin",
            hits = listOf(
                SearchHit("Kotlin", "https://en.wikipedia.org/wiki/Kotlin", "Language"),
                SearchHit("Coroutines", "https://en.wikipedia.org/wiki/Coroutines", "Concurrency")
            ),
            providerTag = WikipediaSearchProvider.VIA_WIKIPEDIA,
            formattedForPrompt = ""
        )
        val news = WebSearchOutcome(
            query = "kotlin",
            hits = listOf(
                SearchHit("Kotlin 2.3 released", "https://news.example.com/kotlin", "Release"),
                SearchHit("Duplicate", "https://en.wikipedia.org/wiki/Kotlin/", "Dup")
            ),
            providerTag = NewsRssSearchProvider.VIA_NEWS,
            formattedForPrompt = ""
        )

        val merged = WebSearchTool.mergeFallbackOutcomes("kotlin", 5, instant = null, news = news, wiki = wiki)!!
        assertEquals(3, merged.hits.size)
        assertEquals(WebSearchTool.VIA_WEB_SEARCH, merged.providerTag)

        val wikiOnly = WebSearchTool.mergeFallbackOutcomes("kotlin", 5, instant = null, news = null, wiki = wiki)!!
        assertEquals(WikipediaSearchProvider.VIA_WIKIPEDIA, wikiOnly.providerTag)
    }
}
