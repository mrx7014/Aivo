package com.mrx7014.aivo.tools

import java.net.URLDecoder

enum class SearchChallengeKind {
    NONE,
    CONSENT,
    CAPTCHA
}

data class GoogleParsedPage(
    val hits: List<SearchHit>,
    val challenge: SearchChallengeKind
)

/**
 * Pure, isolated HTML parser for Google web search result pages.
 *
 * Kept free of Android framework dependencies so it can be unit-tested against saved
 * HTML fixtures and swapped easily if Google changes SERP markup.
 */
object GoogleSearchHtmlParser {

    private val BLOCKED_HOSTS = setOf(
        "accounts.google.com",
        "consent.google.com",
        "policies.google.com",
        "support.google.com",
        "myaccount.google.com",
        "maps.google.com",
        "translate.google.com",
        "webcache.googleusercontent.com"
    )

    private val ANCHOR_H3_REGEX = Regex(
        pattern = """<a\b[^>]*\bhref\s*=\s*["']([^"']+)["'][^>]*>([\s\S]*?<h3\b[^>]*>([\s\S]*?)</h3>[\s\S]*?)</a>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val ANCHOR_ROLE_HEADING_REGEX = Regex(
        pattern = """<a\b[^>]*\bhref\s*=\s*["']([^"']+)["'][^>]*>([\s\S]*?role\s*=\s*["']heading["'][^>]*>([\s\S]*?)</(?:div|span)>[\s\S]*?)</a>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val SNIPPET_CLASS_REGEX = Regex(
        pattern = """<(?:div|span)\b[^>]*class\s*=\s*["'][^"']*(?:VwiC3b|yXK7lf|MUxGbd|lEBKkf|s3v9rd|aCOpRe|hgKElc)[^"']*["'][^>]*>([\s\S]*?)</(?:div|span)>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val DATA_SNCF_REGEX = Regex(
        pattern = """<div\b[^>]*data-sncf\s*=\s*["'][^"']*["'][^>]*>([\s\S]*?)</div>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val SCRIPT_STYLE_REGEX = Regex(
        pattern = """<(script|style|noscript|svg)\b[^>]*>[\s\S]*?</\1>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val TAG_REGEX = Regex("""<[^>]+>""")
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun parsePage(currentUrl: String, html: String, maxResults: Int = 6): GoogleParsedPage {
        val challenge = detectChallenge(currentUrl, html)
        if (challenge != SearchChallengeKind.NONE) {
            return GoogleParsedPage(hits = emptyList(), challenge = challenge)
        }
        val hits = parseResults(html, maxResults)
        return GoogleParsedPage(hits = hits, challenge = SearchChallengeKind.NONE)
    }

    fun detectChallenge(currentUrl: String, html: String): SearchChallengeKind {
        val lowerUrl = currentUrl.lowercase()
        val lowerHtml = html.lowercase()

        if (
            lowerUrl.contains("/sorry/") ||
            lowerUrl.contains("google.com/sorry") ||
            lowerHtml.contains("id=\"captcha-form\"") ||
            lowerHtml.contains("id='captcha-form'") ||
            lowerHtml.contains("our systems have detected unusual traffic") ||
            lowerHtml.contains("unusual traffic from your computer network") ||
            (lowerHtml.contains("g-recaptcha") && !lowerHtml.contains("<h3"))
        ) {
            return SearchChallengeKind.CAPTCHA
        }

        if (
            lowerUrl.contains("consent.google.") ||
            lowerUrl.contains("consent.youtube.") ||
            lowerHtml.contains("action=\"https://consent.google.com") ||
            lowerHtml.contains("before you continue to google") ||
            lowerHtml.contains("قبل المتابعة إلى google") ||
            lowerHtml.contains("قبل المتابعة إلى بحث google")
        ) {
            return SearchChallengeKind.CONSENT
        }

        return SearchChallengeKind.NONE
    }

    fun parseResults(html: String, maxResults: Int = 6): List<SearchHit> {
        if (html.isBlank() || maxResults <= 0) return emptyList()
        val cleanedHtml = SCRIPT_STYLE_REGEX.replace(html, "")
        val results = mutableListOf<SearchHit>()
        val seenUrls = LinkedHashSet<String>()

        fun collectMatches(matches: Sequence<MatchResult>) {
            for (match in matches) {
                if (results.size >= maxResults) break
                val rawHref = decodeHtmlEntities(match.groupValues[1].trim())
                val resolvedUrl = unwrapGoogleRedirectUrl(rawHref) ?: continue
                val normalizedKey = resolvedUrl.trimEnd('/').lowercase()
                if (!seenUrls.add(normalizedKey)) continue

                val rawTitle = match.groupValues[3]
                val title = stripHtml(rawTitle)
                if (title.length < 2) continue

                val snippetWindowStart = match.range.last + 1
                val snippetWindowEnd = minOf(cleanedHtml.length, snippetWindowStart + 2200)
                val window = if (snippetWindowStart < snippetWindowEnd) {
                    cleanedHtml.substring(snippetWindowStart, snippetWindowEnd)
                } else {
                    ""
                }
                val snippet = extractSnippet(window, title)
                results.add(
                    SearchHit(
                        title = title,
                        url = resolvedUrl,
                        snippet = snippet
                    )
                )
            }
        }

        collectMatches(ANCHOR_H3_REGEX.findAll(cleanedHtml))
        if (results.size < maxResults) {
            collectMatches(ANCHOR_ROLE_HEADING_REGEX.findAll(cleanedHtml))
        }
        return results
    }

    fun unwrapGoogleRedirectUrl(rawHref: String): String? {
        if (rawHref.isBlank()) return null
        val trimmed = rawHref.trim()
        val candidate = when {
            trimmed.startsWith("/url?", ignoreCase = true) ||
                trimmed.startsWith("https://www.google.com/url?", ignoreCase = true) ||
                trimmed.startsWith("http://www.google.com/url?", ignoreCase = true) -> {
                extractQueryParam(trimmed, "q")
                    ?: extractQueryParam(trimmed, "url")
                    ?: return null
            }
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> return null
        }

        val clean = candidate.trim()
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            return null
        }

        val host = extractHost(clean)?.lowercase() ?: return null
        if (host in BLOCKED_HOSTS) return null
        if ((host == "www.google.com" || host == "google.com") &&
            (clean.contains("/search", ignoreCase = true) ||
                clean.contains("/imgres", ignoreCase = true) ||
                clean.contains("/preferences", ignoreCase = true) ||
                clean.contains("/advanced_search", ignoreCase = true) ||
                clean.contains("/sorry", ignoreCase = true))
        ) {
            return null
        }
        return clean
    }

    private fun extractSnippet(windowAfterAnchor: String, title: String): String {
        if (windowAfterAnchor.isBlank()) return ""
        // Stop before the next result heading so snippets don't bleed into the next item
        val nextH3Idx = windowAfterAnchor.indexOf("<h3", ignoreCase = true)
        val bounded = if (nextH3Idx > 0) windowAfterAnchor.substring(0, nextH3Idx) else windowAfterAnchor

        DATA_SNCF_REGEX.findAll(bounded).forEach { m ->
            val candidate = stripHtml(m.groupValues[1])
            if (isUsefulSnippet(candidate, title)) return candidate.take(400)
        }
        SNIPPET_CLASS_REGEX.findAll(bounded).forEach { m ->
            val candidate = stripHtml(m.groupValues[1])
            if (isUsefulSnippet(candidate, title)) return candidate.take(400)
        }
        return ""
    }

    private fun isUsefulSnippet(candidate: String, title: String): Boolean {
        if (candidate.length < 24) return false
        if (candidate.equals(title, ignoreCase = true)) return false
        if (candidate.startsWith("http://") || candidate.startsWith("https://")) return false
        return true
    }

    private fun extractQueryParam(url: String, key: String): String? {
        val queryStart = url.indexOf('?')
        if (queryStart < 0 || queryStart + 1 >= url.length) return null
        val query = url.substring(queryStart + 1).substringBefore('#')
        for (pair in query.split('&')) {
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val k = pair.substring(0, idx)
            if (k.equals(key, ignoreCase = true)) {
                val rawVal = pair.substring(idx + 1)
                return runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
            }
        }
        return null
    }

    private fun extractHost(url: String): String? {
        val afterScheme = url.substringAfter("://", "")
        if (afterScheme.isBlank()) return null
        return afterScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .takeIf { it.isNotBlank() }
    }

    fun stripHtml(raw: String): String {
        val noTags = TAG_REGEX.replace(raw, " ")
        return WHITESPACE_REGEX.replace(decodeHtmlEntities(noTags), " ").trim()
    }

    fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&middot;", "·")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
        out = NUMERIC_ENTITY_REGEX.replace(out) { m ->
            val token = m.groupValues[1]
            val code = if (token.startsWith("x", ignoreCase = true)) {
                token.substring(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (code != null && code in 1..0x10FFFF) {
                String(Character.toChars(code))
            } else {
                m.value
            }
        }
        return out
    }
}
