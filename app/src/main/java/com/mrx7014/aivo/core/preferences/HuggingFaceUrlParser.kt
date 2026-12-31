package com.mrx7014.aivo.core.preferences

import java.net.URI
import java.util.Locale

enum class HuggingFaceLinkKind {
    SPACE_PAGE,
    HF_SPACE_HOST,
    BLOG_POST,
    MODEL_REPO,
    HF_ROUTER,
    OPENAI_COMPATIBLE
}

data class ParsedHuggingFaceLink(
    val kind: HuggingFaceLinkKind,
    val suggestedName: String,
    val sourceUrl: String,
    val baseUrl: String,
    val endpointUrl: String,
    val suggestedModelId: String = "",
    val apiMode: String = UncensoredApiMode.AUTO,
    val description: String,
    val spaceRepoId: String? = null,
    val needsLiveDiscovery: Boolean = false
)

/**
 * Parses all Hugging Face URL formats:
 * - Space page: `https://huggingface.co/spaces/<owner>/<space>`
 * - Direct Space host: `https://<owner>-<space>.hf.space/`
 * - HF Blog article: `https://huggingface.co/blog/<author>/<slug>` (auto-discovers API/Space live)
 * - HF Model repo: `https://huggingface.co/<owner>/<model>` (routed via `https://router.huggingface.co/v1`)
 * - HF Inference Router: `https://router.huggingface.co/v1`
 * - Any OpenAI-compatible HTTPS URL (`https://api.example.com/v1` or `.../v1/chat/completions`)
 */
object HuggingFaceUrlParser {

    const val HF_ROUTER_BASE_URL = "https://router.huggingface.co/v1"
    const val HF_ROUTER_CHAT_URL = "https://router.huggingface.co/v1/chat/completions"

    fun parse(
        rawInput: String,
        customName: String = "",
        customModelId: String = ""
    ): ParsedHuggingFaceLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            else -> "https://$trimmed"
        }

        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.US) ?: "https"
        if (scheme != "https" && scheme != "http") return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.contains('.') || it == "localhost" } ?: return null
        val portSuffix = if (uri.port > 0) ":${uri.port}" else ""
        val origin = "$scheme://$host$portSuffix"
        val pathSegments = (uri.path ?: "")
            .split('/')
            .filter { it.isNotBlank() }

        val isHfHost = host == "huggingface.co" || host == "www.huggingface.co" || host == "hf.co"

        // Case 1: https://huggingface.co/spaces/<owner>/<space>
        if (isHfHost && pathSegments.size >= 3 && pathSegments[0].equals("spaces", ignoreCase = true)) {
            val owner = pathSegments[1]
            val space = pathSegments[2]
            val spaceHost = "${sanitizeSubdomain(owner)}-${sanitizeSubdomain(space)}.hf.space"
            val sourceUrl = "https://huggingface.co/spaces/$owner/$space"
            val baseUrl = "https://$spaceHost"
            val endpointUrl = "$baseUrl/v1/chat/completions"
            val autoName = customName.trim().ifBlank { prettifySlug(space) }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.SPACE_PAGE,
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                baseUrl = baseUrl,
                endpointUrl = endpointUrl,
                suggestedModelId = customModelId.trim(),
                apiMode = UncensoredApiMode.AUTO,
                description = "Hugging Face Space ($owner/$space) via $spaceHost.",
                spaceRepoId = "$owner/$space",
                needsLiveDiscovery = true
            )
        }

        // Case 2: https://huggingface.co/blog/<author>/<slug> or /blog/<slug>
        if (isHfHost && pathSegments.size >= 2 && pathSegments[0].equals("blog", ignoreCase = true)) {
            val slug = pathSegments.last()
            val cleanPath = pathSegments.joinToString("/")
            val sourceUrl = "https://huggingface.co/$cleanPath"
            val autoName = customName.trim().ifBlank { prettifySlug(slug) }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.BLOG_POST,
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                baseUrl = HF_ROUTER_BASE_URL,
                endpointUrl = HF_ROUTER_CHAT_URL,
                suggestedModelId = customModelId.trim(),
                apiMode = UncensoredApiMode.AUTO,
                description = "Hugging Face blog link ($cleanPath) — live discovery extracts API or Space URL.",
                needsLiveDiscovery = true
            )
        }

        // Case 3: https://<space>.hf.space[/...]
        if (host.endsWith(".hf.space")) {
            val subdomain = host.removeSuffix(".hf.space")
            val sourceUrl = "https://$host/"
            val endpointUrl = normalizeCompletionsEndpoint(withScheme, origin, uri.path ?: "")
            val baseUrl = deriveBaseUrl(endpointUrl, origin)
            val autoName = customName.trim().ifBlank { prettifySlug(subdomain) }
            val mode = if (host.equals("darkc0de-chat.hf.space", ignoreCase = true)) {
                UncensoredApiMode.DARKLINK
            } else {
                UncensoredApiMode.AUTO
            }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.HF_SPACE_HOST,
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                baseUrl = baseUrl,
                endpointUrl = endpointUrl,
                suggestedModelId = customModelId.trim(),
                apiMode = mode,
                description = "Hugging Face Space hosted on $host."
            )
        }

        // Case 4: https://router.huggingface.co[/v1...]
        if (host == "router.huggingface.co" || host == "api-inference.huggingface.co") {
            val baseUrl = HF_ROUTER_BASE_URL
            val endpointUrl = HF_ROUTER_CHAT_URL
            val modelId = customModelId.trim()
            val autoName = customName.trim().ifBlank {
                if (modelId.isNotBlank()) prettifySlug(modelId.substringAfterLast('/')) else "Hugging Face Router"
            }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.HF_ROUTER,
                suggestedName = autoName,
                sourceUrl = baseUrl,
                baseUrl = baseUrl,
                endpointUrl = endpointUrl,
                suggestedModelId = modelId,
                apiMode = UncensoredApiMode.OPENAI,
                description = "Hugging Face Inference Router (OpenAI-compatible /v1)."
            )
        }

        // Case 5: https://huggingface.co/<owner>/<model> (model repository)
        if (isHfHost && pathSegments.size >= 2) {
            val first = pathSegments[0].lowercase(Locale.US)
            if (first != "datasets" && first != "collections" && first != "docs") {
                val owner = pathSegments[0]
                val repo = pathSegments[1]
                val repoId = "$owner/$repo"
                val sourceUrl = "https://huggingface.co/$repoId"
                val autoName = customName.trim().ifBlank { prettifySlug(repo) }
                return ParsedHuggingFaceLink(
                    kind = HuggingFaceLinkKind.MODEL_REPO,
                    suggestedName = autoName,
                    sourceUrl = sourceUrl,
                    baseUrl = HF_ROUTER_BASE_URL,
                    endpointUrl = HF_ROUTER_CHAT_URL,
                    suggestedModelId = customModelId.trim().ifBlank { repoId },
                    apiMode = UncensoredApiMode.OPENAI,
                    description = "Hugging Face model ($repoId) routed via router.huggingface.co/v1."
                )
            }
        }

        // Case 6: Any direct OpenAI-compatible HTTP(S) URL
        val cleanSource = withScheme.trimEnd('/')
        val endpointUrl = normalizeCompletionsEndpoint(withScheme, origin, uri.path ?: "")
        val baseUrl = deriveBaseUrl(endpointUrl, origin)
        val slug = pathSegments.lastOrNull()
            ?.takeUnless {
                it.equals("completions", ignoreCase = true) ||
                    it.equals("chat", ignoreCase = true) ||
                    it.equals("v1", ignoreCase = true) ||
                    it.equals("openai", ignoreCase = true)
            }
            ?: host.substringBefore('.')
        val autoName = customName.trim().ifBlank {
            if (customModelId.isNotBlank()) prettifySlug(customModelId.substringAfterLast('/'))
            else prettifySlug(slug)
        }
        return ParsedHuggingFaceLink(
            kind = HuggingFaceLinkKind.OPENAI_COMPATIBLE,
            suggestedName = autoName,
            sourceUrl = cleanSource,
            baseUrl = baseUrl,
            endpointUrl = endpointUrl,
            suggestedModelId = customModelId.trim(),
            apiMode = UncensoredApiMode.OPENAI,
            description = "OpenAI-compatible endpoint hosted on $host."
        )
    }

    /**
     * Extracts OpenAI-compatible API URLs, model IDs, or embedded Hugging Face Space links
     * from the HTML/text body of a Hugging Face Blog post or documentation page.
     */
    fun extractFromBlogHtml(html: String, blogUrl: String, customName: String = ""): ParsedHuggingFaceLink? {
        val unescaped = html
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&amp;", "&")
            .replace("\\/", "/")

        val modelRegex = Regex(""""model"\s*:\s*"([A-Za-z0-9._:/-]{2,120})"""")
        val discoveredModelId = modelRegex.find(unescaped)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        // 1. Prefer explicit /v1/chat/completions or /v1 API URLs (excluding huggingface infra / stripe / cdn)
        val completionsRegex = Regex("""https://[A-Za-z0-9.-]+(?::\d+)?(?:/[A-Za-z0-9._-]+)*/v1/chat/completions""")
        val completionsUrl = completionsRegex.findAll(unescaped)
            .map { it.value }
            .firstOrNull { isCandidateApiUrl(it) }

        if (completionsUrl != null) {
            val baseUrl = completionsUrl.removeSuffix("/chat/completions")
            val host = runCatching { URI(completionsUrl).host }.getOrNull().orEmpty()
            val name = customName.trim().ifBlank {
                if (discoveredModelId.isNotBlank()) prettifySlug(discoveredModelId.substringAfterLast('/'))
                else prettifySlug(blogUrl.substringAfterLast('/'))
            }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.OPENAI_COMPATIBLE,
                suggestedName = name,
                sourceUrl = blogUrl,
                baseUrl = baseUrl,
                endpointUrl = completionsUrl,
                suggestedModelId = discoveredModelId,
                apiMode = UncensoredApiMode.OPENAI,
                description = "Auto-discovered OpenAI API ($host) from Hugging Face blog."
            )
        }

        val v1BaseRegex = Regex("""https://[A-Za-z0-9.-]+(?::\d+)?(?:/[A-Za-z0-9._-]+)*/v1(?=["'\s<),]|$)""")
        val v1BaseUrl = v1BaseRegex.findAll(unescaped)
            .map { it.value.trimEnd('/') }
            .firstOrNull { isCandidateApiUrl(it) }

        if (v1BaseUrl != null) {
            val host = runCatching { URI(v1BaseUrl).host }.getOrNull().orEmpty()
            val name = customName.trim().ifBlank {
                if (discoveredModelId.isNotBlank()) prettifySlug(discoveredModelId.substringAfterLast('/'))
                else prettifySlug(blogUrl.substringAfterLast('/'))
            }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.OPENAI_COMPATIBLE,
                suggestedName = name,
                sourceUrl = blogUrl,
                baseUrl = v1BaseUrl,
                endpointUrl = "$v1BaseUrl/chat/completions",
                suggestedModelId = discoveredModelId,
                apiMode = UncensoredApiMode.OPENAI,
                description = "Auto-discovered OpenAI API ($host) from Hugging Face blog."
            )
        }

        // 2. Check for embedded .hf.space or huggingface.co/spaces/<o>/<s>
        val hfSpaceHostRegex = Regex("""https://[a-z0-9-]+\.hf\.space""")
        hfSpaceHostRegex.find(unescaped)?.value?.let { spaceHost ->
            return parse(spaceHost, customName = customName, customModelId = discoveredModelId)
                ?.copy(sourceUrl = blogUrl)
        }

        val hfSpacePageRegex = Regex("""https://huggingface\.co/spaces/[A-Za-z0-9._-]+/[A-Za-z0-9._-]+""")
        hfSpacePageRegex.find(unescaped)?.value?.let { spacePage ->
            return parse(spacePage, customName = customName, customModelId = discoveredModelId)
                ?.copy(sourceUrl = blogUrl)
        }

        // 3. Fallback: embedded HF model repo link routed via router.huggingface.co/v1
        val hfRepoRegex = Regex("""https://huggingface\.co/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)""")
        val repoMatch = hfRepoRegex.findAll(unescaped).firstOrNull { m ->
            val seg0 = m.groupValues[1].lowercase(Locale.US)
            seg0 !in setOf("blog", "spaces", "datasets", "docs", "collections", "organizations", "models", "papers")
        }
        if (repoMatch != null) {
            val repoId = "${repoMatch.groupValues[1]}/${repoMatch.groupValues[2]}"
            val name = customName.trim().ifBlank { prettifySlug(repoMatch.groupValues[2]) }
            return ParsedHuggingFaceLink(
                kind = HuggingFaceLinkKind.MODEL_REPO,
                suggestedName = name,
                sourceUrl = blogUrl,
                baseUrl = HF_ROUTER_BASE_URL,
                endpointUrl = HF_ROUTER_CHAT_URL,
                suggestedModelId = discoveredModelId.ifBlank { repoId },
                apiMode = UncensoredApiMode.OPENAI,
                description = "Auto-discovered HF model ($repoId) from blog via router.huggingface.co/v1."
            )
        }

        return null
    }

    private fun isCandidateApiUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.US)
        if (lower.contains("cdn-avatars") || lower.contains("cdn-uploads") || lower.contains("stripe.com")) return false
        if (lower.contains("googleapis.com/css") || lower.contains("schema.org")) return false
        if (lower.contains("huggingface.co/api/")) return false
        return true
    }

    private fun normalizeCompletionsEndpoint(fullUrl: String, origin: String, path: String): String {
        val cleanFull = fullUrl.trimEnd('/')
        val cleanPath = path.trimEnd('/')
        return when {
            cleanPath.endsWith("/chat/completions", ignoreCase = true) -> cleanFull
            cleanPath.endsWith("/v1", ignoreCase = true) ||
                cleanPath.endsWith("/openai", ignoreCase = true) -> "$cleanFull/chat/completions"
            cleanPath.isBlank() -> "$origin/v1/chat/completions"
            else -> "$cleanFull/chat/completions"
        }
    }

    private fun deriveBaseUrl(endpointUrl: String, origin: String): String {
        val clean = endpointUrl.trimEnd('/')
        return when {
            clean.endsWith("/chat/completions", ignoreCase = true) -> clean.removeSuffix("/chat/completions")
            else -> origin
        }
    }

    fun sanitizeSubdomain(segment: String): String =
        segment.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9-]"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')

    fun prettifySlug(slug: String): String =
        slug.split('-', '_', '.')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
            .ifBlank { "Custom Model" }

    private val BARE_OWNER_SPACE_REGEX = Regex("""^([A-Za-z0-9][A-Za-z0-9._-]{0,95})/([A-Za-z0-9][A-Za-z0-9._-]{0,95})$""")
    private val URL_IN_TEXT_REGEX = Regex("""https?://[^\s<>()\[\]"']+""", RegexOption.IGNORE_CASE)
    private val TRAILING_URL_PUNCTUATION = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'')

    /**
     * Strictly parses a Hugging Face Space reference.
     *
     * Accepted formats ONLY:
     * 1. `https://huggingface.co/spaces/{owner}/{name}` (also `www.huggingface.co`, `hf.co`)
     * 2. `https://{subdomain}.hf.space[/...]`
     * 3. `{owner}/{name}` (bare Hugging Face owner/space slug)
     *
     * Rejects non-HTTPS schemes (`http://`, `file://`, `javascript:`), non-Hugging Face hosts,
     * and non-Space Hugging Face URLs (`/models`, `/datasets`, `/blog`, etc.).
     */
    fun parseSpaceLink(rawInput: String): ParsedSpaceLink? {
        val trimmed = rawInput.trim().trimEnd(*TRAILING_URL_PUNCTUATION)
        if (trimmed.isBlank()) return null

        // Format 3: bare `{owner}/{name}` (must not look like a URL or domain/path)
        if (!trimmed.contains("://") && !trimmed.contains(' ') && trimmed.count { it == '/' } == 1) {
            val match = BARE_OWNER_SPACE_REGEX.matchEntire(trimmed)
            if (match != null) {
                val owner = match.groupValues[1]
                val name = match.groupValues[2]
                // Reject domain-like prefixes such as `example.com/foo` or `huggingface.co/spaces`
                if (!looksLikeDomain(owner) && !owner.equals("spaces", ignoreCase = true)) {
                    val subdomain = "${sanitizeSubdomain(owner)}-${sanitizeSubdomain(name)}"
                    if (subdomain.length < 3 || subdomain.startsWith('-') || subdomain.endsWith('-')) return null
                    return ParsedSpaceLink(
                        repoId = "$owner/$name",
                        subdomain = subdomain,
                        canonicalPageUrl = "https://huggingface.co/spaces/$owner/$name",
                        directUrl = "https://$subdomain.hf.space",
                        suggestedName = prettifySlug(name)
                    )
                }
            }
            return null
        }

        // Only explicit HTTPS URLs are accepted for full URL inputs
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        if (uri.userInfo != null) return null

        val pathSegments = (uri.path ?: "")
            .split('/')
            .filter { it.isNotBlank() }

        val isHfHost = host == "huggingface.co" || host == "www.huggingface.co" || host == "hf.co"
        if (isHfHost) {
            if (pathSegments.size < 3 || !pathSegments[0].equals("spaces", ignoreCase = true)) {
                return null
            }
            val owner = pathSegments[1]
            val name = pathSegments[2]
            if (!isValidSlug(owner) || !isValidSlug(name)) return null
            val subdomain = "${sanitizeSubdomain(owner)}-${sanitizeSubdomain(name)}"
            if (subdomain.isBlank()) return null
            return ParsedSpaceLink(
                repoId = "$owner/$name",
                subdomain = subdomain,
                canonicalPageUrl = "https://huggingface.co/spaces/$owner/$name",
                directUrl = "https://$subdomain.hf.space",
                suggestedName = prettifySlug(name)
            )
        }

        if (host.endsWith(".hf.space")) {
            val subdomain = host.removeSuffix(".hf.space")
            if (subdomain.isBlank() || subdomain.contains('.') || !subdomain.matches(Regex("^[a-z0-9][a-z0-9-]{0,126}[a-z0-9]$"))) {
                return null
            }
            return ParsedSpaceLink(
                repoId = null,
                subdomain = subdomain,
                canonicalPageUrl = null,
                directUrl = "https://$subdomain.hf.space",
                suggestedName = prettifySlug(subdomain)
            )
        }

        return null
    }

    /**
     * Extracts and validates a Hugging Face Space link from browser-shared text
     * (e.g. `"Check out this Space! https://huggingface.co/spaces/abidlabs/en2fr"`).
     */
    fun extractSpaceLinkFromSharedText(sharedText: String): ParsedSpaceLink? {
        val trimmed = sharedText.trim()
        if (trimmed.isBlank()) return null

        // First scan any embedded URLs (prefer valid HTTPS Space links)
        for (match in URL_IN_TEXT_REGEX.findAll(trimmed)) {
            val candidate = match.value.trimEnd(*TRAILING_URL_PUNCTUATION)
            val parsed = parseSpaceLink(candidate)
            if (parsed != null) return parsed
        }

        // Fall back to direct parsing if the entire shared text is a bare `owner/name`
        return parseSpaceLink(trimmed)
    }

    /**
     * Extracts the first HTTP(S) URL from shared text (used to distinguish non-Space URL shares
     * from plain-text shares).
     */
    fun extractFirstUrl(text: String): String? =
        URL_IN_TEXT_REGEX.find(text)?.value?.trimEnd(*TRAILING_URL_PUNCTUATION)

    /**
     * Returns true iff [targetUrl] is permitted to stay inside the Space WebView
     * (exact Space host or `huggingface.co`). Everything else must open in a Custom Tab.
     */
    fun isAllowedSpaceNavigationUrl(targetUrl: String, spaceDirectUrl: String): Boolean {
        val targetUri = runCatching { URI(targetUrl) }.getOrNull() ?: return false
        val spaceUri = runCatching { URI(spaceDirectUrl) }.getOrNull() ?: return false
        val scheme = targetUri.scheme?.lowercase(Locale.US) ?: return false
        if (scheme == "about" && targetUrl.equals("about:blank", ignoreCase = true)) return true
        if (scheme != "https") return false
        val targetHost = targetUri.host?.lowercase(Locale.US) ?: return false
        val spaceHost = spaceUri.host?.lowercase(Locale.US) ?: return false
        return targetHost == spaceHost ||
            targetHost == "huggingface.co" ||
            targetHost == "www.huggingface.co" ||
            targetHost == "hf.co"
    }

    fun extractHttpsOrigin(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        val port = if (uri.port > 0 && uri.port != 443) ":${uri.port}" else ""
        return "https://$host$port"
    }

    private fun isValidSlug(segment: String): Boolean =
        segment.isNotBlank() &&
            segment != "." &&
            segment != ".." &&
            segment.matches(Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$"))

    private fun looksLikeDomain(segment: String): Boolean {
        val lower = segment.lowercase(Locale.US)
        if (!lower.contains('.')) return false
        val tld = lower.substringAfterLast('.')
        return tld in setOf(
            "com", "org", "net", "io", "ai", "co", "dev", "app", "space", "edu", "gov",
            "uk", "de", "fr", "jp", "cn", "ru", "eg", "me", "gg", "xyz", "info", "biz"
        )
    }
}

data class ParsedSpaceLink(
    val repoId: String?,
    val subdomain: String,
    val canonicalPageUrl: String?,
    val directUrl: String,
    val suggestedName: String
)
