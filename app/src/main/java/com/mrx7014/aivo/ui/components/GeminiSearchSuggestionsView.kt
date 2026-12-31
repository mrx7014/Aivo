package com.mrx7014.aivo.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Renders the **Google Search Suggestions** HTML/CSS (`groundingMetadata.searchEntryPoint.renderedContent`)
 * returned by the Gemini API **verbatim**, without modifying or interspersing content inside it,
 * as required by the Gemini API Grounding Terms of Service.
 *
 * Security & Terms invariants:
 * - JavaScript, file access, content URL access, DOM storage, and disk caching are ALL disabled.
 * - Tapped suggestion links open the exact destination URL directly in a Chrome Custom Tab
 *   (fallback standard browser) with zero interstitials, zero redirects, and zero click-tracking.
 * - Rendered content is held in memory only and never cached or persisted to disk.
 */
@Composable
fun GeminiSearchSuggestionsView(
    renderedContent: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (renderedContent.isBlank()) return

    val colorScheme = if (isDarkTheme) "dark" else "light"
    // Minimal shell strictly setting viewport, transparent backdrop, and prefers-color-scheme
    // without modifying a single byte of Google's verbatim renderedContent.
    val htmlDoc = buildString(renderedContent.length + 256) {
        append("<!DOCTYPE html><html><head>")
        append("<meta charset=\"utf-8\">")
        append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
        append("<meta name=\"color-scheme\" content=\"$colorScheme\">")
        append("<style>html,body{margin:0;padding:0;background:transparent;overflow-x:auto;}</style>")
        append("</head><body>")
        append(renderedContent)
        append("</body></html>")
    }

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp, max = 140.dp),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                settings.apply {
                    javaScriptEnabled = false
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    loadWithOverviewMode = true
                    useWideViewPort = false
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString()?.trim().orEmpty()
                        if (url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)) {
                            openUrlDirectlyInBrowser(ctx, url)
                        }
                        return true
                    }
                }
                tag = htmlDoc
                loadDataWithBaseURL(null, htmlDoc, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            if (webView.tag != htmlDoc) {
                webView.tag = htmlDoc
                webView.loadDataWithBaseURL(null, htmlDoc, "text/html", "UTF-8", null)
            }
        }
    )
}

internal fun openUrlDirectlyInBrowser(context: Context, url: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return
    val launchedCustomTab = runCatching {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, uri)
        true
    }.getOrDefault(false)
    if (!launchedCustomTab) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
