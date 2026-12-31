package com.mrx7014.aivo.ui.screens.spaces

import android.annotation.SuppressLint
import android.content.Context
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import com.mrx7014.aivo.core.preferences.HuggingFaceUrlParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.LinkedHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class PooledSpaceWebView(
    val spaceId: String,
    val directUrl: String,
    val webView: WebView,
    var hasLoadedInitialUrl: Boolean = false,
    var activeConversationId: String? = null
)

/**
 * Application-scoped LRU pool keeping at most [MAX_POOLED_WEBVIEWS] (3) Space WebViews
 * alive across tab switches and configuration/rotation changes.
 *
 * - Persists URL & scroll position via [onEvictSaveState] before evicting the least-recently-used WebView.
 * - Configures strict WebView security settings (no file/content URL access, no JS interface).
 */
@Singleton
class SpaceWebViewPool @Inject constructor(
    @ApplicationContext private val appContext: Context
) {
    private val lock = Any()
    private val pool = LinkedHashMap<String, PooledSpaceWebView>(4, 0.75f, true)

    fun getOrCreate(
        spaceId: String,
        directUrl: String,
        onEvictSaveState: (evictedSpaceId: String, lastUrl: String?, scrollY: Int) -> Unit
    ): PooledSpaceWebView = synchronized(lock) {
        val existing = pool[spaceId]
        if (existing != null) {
            detachFromParent(existing.webView)
            return existing
        }

        // Enforce max 3 WebViews in memory, saving state before evicting LRU
        while (pool.size >= MAX_POOLED_WEBVIEWS) {
            val oldestKey = pool.keys.firstOrNull() ?: break
            val oldest = pool.remove(oldestKey) ?: break
            val savedUrl = runCatching { oldest.webView.url }.getOrNull()
            val savedScrollY = runCatching { oldest.webView.scrollY }.getOrDefault(0)
            onEvictSaveState(oldest.spaceId, savedUrl, savedScrollY)
            destroySafely(oldest.webView)
        }

        val webView = createHardenedWebView(appContext)
        val entry = PooledSpaceWebView(
            spaceId = spaceId,
            directUrl = directUrl,
            webView = webView
        )
        pool[spaceId] = entry
        entry
    }

    fun peek(spaceId: String): PooledSpaceWebView? = synchronized(lock) {
        pool[spaceId]
    }

    fun detachIfAttached(spaceId: String) = synchronized(lock) {
        pool[spaceId]?.let { detachFromParent(it.webView) }
    }

    fun evictAndDestroy(
        spaceId: String,
        onSaveState: ((lastUrl: String?, scrollY: Int) -> Unit)? = null
    ) {
        synchronized(lock) {
            val entry = pool.remove(spaceId) ?: return
            val savedUrl = runCatching { entry.webView.url }.getOrNull()
            val savedScrollY = runCatching { entry.webView.scrollY }.getOrDefault(0)
            onSaveState?.invoke(savedUrl, savedScrollY)
            destroySafely(entry.webView)
        }
    }

    /**
     * Clears origin storage and cookies for a specific Space without affecting other Spaces.
     */
    fun clearSpaceWebData(spaceId: String, directUrl: String) {
        val origin = HuggingFaceUrlParser.extractHttpsOrigin(directUrl)
        if (!origin.isNullOrBlank()) {
            runCatching { WebStorage.getInstance().deleteOrigin(origin) }
            runCatching {
                val cm = CookieManager.getInstance()
                val rawCookies = cm.getCookie(origin)
                if (!rawCookies.isNullOrBlank()) {
                    rawCookies.split(';').forEach { pair ->
                        val name = pair.substringBefore('=').trim()
                        if (name.isNotEmpty()) {
                            cm.setCookie(origin, "$name=; Max-Age=0; path=/; Secure")
                        }
                    }
                    cm.flush()
                }
            }
        }
        synchronized(lock) {
            pool[spaceId]?.webView?.let { wv ->
                runCatching { wv.clearCache(false) }
                runCatching { wv.clearHistory() }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun createHardenedWebView(context: Context): WebView = WebView(context).apply {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            // Strict security invariants (Task 2.7): no file/content URL access
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
    }

    private fun detachFromParent(webView: WebView) {
        val parent = webView.parent as? ViewGroup
        parent?.removeView(webView)
    }

    private fun destroySafely(webView: WebView) {
        detachFromParent(webView)
        runCatching { webView.stopLoading() }
        runCatching { webView.loadUrl("about:blank") }
        runCatching { webView.destroy() }
    }

    companion object {
        const val MAX_POOLED_WEBVIEWS = 3
    }
}
