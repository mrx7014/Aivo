package com.mrx7014.aivo.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleSearchHtmlParserTest {

    @Test
    fun `parses desktop and mobile Google SERP fixture with snippets and entity decoding`() {
        val fixtureHtml = """
            <!doctype html>
            <html>
            <head><title>Jetpack Compose - Google Search</title></head>
            <body>
              <div id="search">
                <div class="g">
                  <div class="yuRUbf">
                    <a href="https://developer.android.com/compose">
                      <h3 class="LC20lb">Jetpack Compose &amp; Modern Android UI</h3>
                    </a>
                  </div>
                  <div data-sncf="1">
                    <div class="VwiC3b">Jetpack Compose is Android&#39;s recommended modern toolkit for building native UI with less code.</div>
                  </div>
                </div>
                <div class="g">
                  <div class="yuRUbf">
                    <a href="/url?q=https%3A%2F%2Fkotlinlang.org%2Fdocs%2Fhome.html&amp;sa=U&amp;ved=2ah">
                      <h3 class="LC20lb">Kotlin Documentation</h3>
                    </a>
                  </div>
                  <div class="VwiC3b">Learn Kotlin programming language syntax, coroutines, and multiplatform tooling.</div>
                </div>
                <div class="g">
                  <a href="https://accounts.google.com/ServiceLogin">
                    <h3>Sign in</h3>
                  </a>
                </div>
                <div class="g">
                  <a href="https://developer.android.com/compose/">
                    <h3>Duplicate Compose Link</h3>
                  </a>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()

        val page = GoogleSearchHtmlParser.parsePage(
            currentUrl = "https://www.google.com/search?q=jetpack+compose",
            html = fixtureHtml,
            maxResults = 5
        )

        assertEquals(SearchChallengeKind.NONE, page.challenge)
        assertEquals(2, page.hits.size)
        assertEquals("Jetpack Compose & Modern Android UI", page.hits[0].title)
        assertEquals("https://developer.android.com/compose", page.hits[0].url)
        assertTrue(page.hits[0].snippet.contains("Android's recommended modern toolkit"))

        assertEquals("Kotlin Documentation", page.hits[1].title)
        assertEquals("https://kotlinlang.org/docs/home.html", page.hits[1].url)
        assertTrue(page.hits[1].snippet.contains("coroutines"))
    }

    @Test
    fun `parses Arabic mobile SERP with role heading fallback`() {
        val arabicMobileFixture = """
            <html><body>
              <div class="MjjYud">
                <a href="https://ar.wikipedia.org/wiki/%D8%A7%D9%84%D9%82%D8%A7%D9%87%D8%B1%D8%A9">
                  <div role="heading" aria-level="3">القاهرة - ويكيبيديا</div>
                </a>
                <div class="MUxGbd">القاهرة هي عاصمة جمهورية مصر العربية وأكبر مدنها من حيث عدد السكان.</div>
              </div>
            </body></html>
        """.trimIndent()

        val hits = GoogleSearchHtmlParser.parseResults(arabicMobileFixture, maxResults = 5)
        assertEquals(1, hits.size)
        assertEquals("القاهرة - ويكيبيديا", hits[0].title)
        assertTrue(hits[0].url.startsWith("https://ar.wikipedia.org/"))
        assertTrue(hits[0].snippet.contains("عاصمة جمهورية مصر العربية"))
    }

    @Test
    fun `detects Google consent page cleanly`() {
        val consentHtml = """
            <html><body>
              <h1>Before you continue to Google</h1>
              <form action="https://consent.google.com/save" method="POST"></form>
            </body></html>
        """.trimIndent()

        val page = GoogleSearchHtmlParser.parsePage(
            currentUrl = "https://consent.google.com/m?continue=https://www.google.com/search?q=test",
            html = consentHtml
        )
        assertEquals(SearchChallengeKind.CONSENT, page.challenge)
        assertTrue(page.hits.isEmpty())
    }

    @Test
    fun `detects Google CAPTCHA or unusual traffic page cleanly`() {
        val captchaHtml = """
            <html><body>
              <form id="captcha-form" action="index" method="post">
                <div class="g-recaptcha"></div>
                Our systems have detected unusual traffic from your computer network.
              </form>
            </body></html>
        """.trimIndent()

        val page = GoogleSearchHtmlParser.parsePage(
            currentUrl = "https://www.google.com/sorry/index?continue=https://www.google.com/search?q=test",
            html = captchaHtml
        )
        assertEquals(SearchChallengeKind.CAPTCHA, page.challenge)
        assertTrue(page.hits.isEmpty())
    }

    @Test
    fun `unwrapGoogleRedirectUrl rejects internal google and non-http URLs`() {
        assertEquals(
            "https://example.com/article?a=1",
            GoogleSearchHtmlParser.unwrapGoogleRedirectUrl("/url?q=https%3A%2F%2Fexample.com%2Farticle%3Fa%3D1&sa=U")
        )
        assertNull(GoogleSearchHtmlParser.unwrapGoogleRedirectUrl("javascript:alert(1)"))
        assertNull(GoogleSearchHtmlParser.unwrapGoogleRedirectUrl("https://www.google.com/search?q=related"))
        assertNull(GoogleSearchHtmlParser.unwrapGoogleRedirectUrl("https://policies.google.com/privacy"))
    }

    @Test
    fun `WebSearchParsers formats DuckDuckGo fallback tag`() {
        val formatted = WebSearchParsers.formatUntrustedResults(
            query = "android",
            hits = listOf(SearchHit("Android", "https://android.com", "Official site")),
            providerLabel = DuckDuckGoSearchProvider.VIA_DUCKDUCKGO
        )
        assertTrue(formatted.contains("via DuckDuckGo"))
        assertFalse(formatted.contains("null"))
    }
}
