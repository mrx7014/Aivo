package com.mrx7014.aivo.core.network

import java.net.URI

/**
 * Pure URL helper for fetching site favicons directly from each source's own origin
 * (never via third-party favicon proxy trackers) and deriving clean domain labels & fallback initials.
 */
object FaviconUrlResolver {

    /**
     * Returns the direct `{scheme}://{host}/favicon.ico` URL for an `http`/`https` page URL,
     * or null if the URL is invalid or uses an unsupported scheme.
     */
    fun resolveFaviconUrl(pageUrl: String): String? {
        val uri = parseSafeHttpUri(pageUrl) ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val portPart = if (uri.port != -1 &&
            !((scheme == "https" && uri.port == 443) || (scheme == "http" && uri.port == 80))
        ) {
            ":${uri.port}"
        } else {
            ""
        }
        return "$scheme://$host$portPart/favicon.ico"
    }

    /**
     * Extracts a clean display domain (without leading `www.`).
     */
    fun extractDomain(pageUrl: String): String {
        val host = parseSafeHttpUri(pageUrl)?.host?.trim()?.lowercase().orEmpty()
        return host.removePrefix("www.")
    }

    /**
     * Returns a single uppercase fallback letter derived from the domain (e.g. `G` for `github.com`),
     * or `?` if no domain can be extracted.
     */
    fun fallbackInitial(pageUrl: String): String {
        val domain = extractDomain(pageUrl)
        val firstAlphaNum = domain.firstOrNull { it.isLetterOrDigit() }
        return firstAlphaNum?.uppercaseChar()?.toString() ?: "?"
    }

    private fun parseSafeHttpUri(raw: String): URI? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return null
        }
        return runCatching { URI(trimmed) }.getOrNull()
    }
}
