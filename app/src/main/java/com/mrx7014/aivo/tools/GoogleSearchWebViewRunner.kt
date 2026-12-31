package com.mrx7014.aivo.tools

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SearchChallengeRequest(
    val id: String,
    val url: String,
    val kind: SearchChallengeKind
)

/**
 * Coordinates showing a visible sheet to the user whenever Google presents a consent screen
 * or CAPTCHA during WebView search. The user completes the page personally; Aivo never
 * attempts to bypass consent or CAPTCHA challenges.
 */
@Singleton
class SearchChallengeCoordinator @Inject constructor() {

    private val challengeMutex = Mutex()
    private val _activeChallenge = MutableStateFlow<SearchChallengeRequest?>(null)
    val activeChallenge: StateFlow<SearchChallengeRequest?> = _activeChallenge.asStateFlow()

    @Volatile
    private var pendingDeferred: CompletableDeferred<Boolean>? = null

    suspend fun requestUserCompletion(url: String, kind: SearchChallengeKind): Boolean = challengeMutex.withLock {
        val deferred = CompletableDeferred<Boolean>()
        pendingDeferred = deferred
        val req = SearchChallengeRequest(
            id = UUID.randomUUID().toString(),
            url = url,
            kind = kind
        )
        _activeChallenge.value = req
        try {
            withTimeoutOrNull(CHALLENGE_TIMEOUT_MS) { deferred.await() } ?: false
        } finally {
            if (_activeChallenge.value?.id == req.id) {
                _activeChallenge.value = null
            }
            if (pendingDeferred === deferred) {
                pendingDeferred = null
            }
        }
    }

    fun resolveChallenge(completed: Boolean) {
        val current = pendingDeferred
        pendingDeferred = null
        _activeChallenge.value = null
        current?.complete(completed)
    }

    companion object {
        private const val CHALLENGE_TIMEOUT_MS = 120_000L
    }
}

/**
 * Loads a Google search results page in an off-screen on-device [WebView] and extracts
 * title, URL, and snippet via [GoogleSearchHtmlParser].
 *
 * If Google shows a consent screen or CAPTCHA, hands off to [SearchChallengeCoordinator]
 * so the user can complete it visibly in a sheet using the shared WebView cookie jar.
 */
@Singleton
class GoogleSearchWebViewRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val challengeCoordinator: SearchChallengeCoordinator
) {
    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    suspend fun fetchGoogleResults(query: String, maxResults: Int = 5): Result<List<SearchHit>> {
        val cleanQuery = query.trim().take(240)
        if (cleanQuery.isEmpty()) return Result.failure(IllegalArgumentException("Empty search query"))

        val searchUrl = buildGoogleSearchUrl(cleanQuery)
        val firstPass = loadAndParseOnce(searchUrl, maxResults)
            .getOrElse { return Result.failure(it) }

        if (firstPass.challenge != SearchChallengeKind.NONE) {
            val challengeUrl = firstPass.finalUrl.ifBlank { searchUrl }
            val userCompleted = challengeCoordinator.requestUserCompletion(challengeUrl, firstPass.challenge)
            if (!userCompleted) {
                return Result.failure(IllegalStateException("Google verification dismissed by user"))
            }
            val retryPass = loadAndParseOnce(searchUrl, maxResults)
                .getOrElse { return Result.failure(it) }
            if (retryPass.challenge != SearchChallengeKind.NONE || retryPass.hits.isEmpty()) {
                return Result.failure(IllegalStateException("Google search still requires verification or returned no results"))
            }
            return Result.success(retryPass.hits)
        }

        if (firstPass.hits.isEmpty()) {
            return Result.failure(IllegalStateException("Google search returned no parseable results"))
        }
        return Result.success(firstPass.hits)
    }

    private data class WebViewLoadOutcome(
        val finalUrl: String,
        val hits: List<SearchHit>,
        val challenge: SearchChallengeKind
    )

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun loadAndParseOnce(
        url: String,
        maxResults: Int
    ): Result<WebViewLoadOutcome> = withContext(Dispatchers.Main) {
        var webView: WebView? = null
        try {
            val pageFinished = CompletableDeferred<String>()
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)

            val wv = WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    loadsImagesAutomatically = false
                    blockNetworkImage = true
                    userAgentString = MOBILE_CHROME_UA
                }
                cookieManager.setAcceptThirdPartyCookies(this, true)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, finishedUrl: String?) {
                        if (!pageFinished.isCompleted && !finishedUrl.isNullOrBlank() && finishedUrl != "about:blank") {
                            pageFinished.complete(finishedUrl)
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true && !pageFinished.isCompleted) {
                            pageFinished.completeExceptionally(
                                IllegalStateException("WebView load error: ${error?.description}")
                            )
                        }
                    }
                }
                loadUrl(url)
            }
            webView = wv

            val finalUrl = withTimeoutOrNull(PAGE_LOAD_TIMEOUT_MS) { pageFinished.await() }
                ?: return@withContext Result.failure(IllegalStateException("Google search timed out"))

            // Brief settle time so client-side DOM hydrates organic snippets
            delay(650L)

            val rawHtml = evaluateOuterHtml(wv)
                ?: return@withContext Result.failure(IllegalStateException("Failed to extract search HTML"))
            val parsed = GoogleSearchHtmlParser.parsePage(finalUrl, rawHtml, maxResults)
            runCatching { cookieManager.flush() }

            Result.success(
                WebViewLoadOutcome(
                    finalUrl = finalUrl,
                    hits = parsed.hits,
                    challenge = parsed.challenge
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            webView?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    wv.removeAllViews()
                    wv.destroy()
                }
            }
        }
    }

    private suspend fun evaluateOuterHtml(webView: WebView): String? {
        val htmlDeferred = CompletableDeferred<String?>()
        webView.evaluateJavascript(
            "(function(){ return document.documentElement ? document.documentElement.outerHTML : ''; })();"
        ) { value ->
            val decoded = runCatching {
                if (value == null || value == "null") null
                else json.decodeFromString<String>(value)
            }.getOrNull()
            htmlDeferred.complete(decoded)
        }
        return withTimeoutOrNull(4_000L) { htmlDeferred.await() }
    }

    companion object {
        private const val PAGE_LOAD_TIMEOUT_MS = 14_000L
        const val MOBILE_CHROME_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        fun buildGoogleSearchUrl(query: String): String {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val lang = Locale.getDefault().language.ifBlank { "en" }
            return "https://www.google.com/search?q=$encoded&hl=$lang&num=10"
        }
    }
}
