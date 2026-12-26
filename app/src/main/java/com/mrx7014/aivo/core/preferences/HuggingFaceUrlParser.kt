package com.mrx7014.aivo.core.preferences

import java.net.URI
import java.util.Locale

data class ParsedHuggingFaceLink(
    val suggestedName: String,
    val sourceUrl: String,
    val endpointUrl: String,
    val description: String
)

/**
 * Parses Hugging Face Space links (`https://huggingface.co/spaces/owner/space`,
 * `https://owner-space.hf.space/`), Hugging Face model URLs, or OpenAI-compatible
 * dark-link endpoints into a clean name + normalized chat completions endpoint.
 */
object HuggingFaceUrlParser {

    fun parse(rawInput: String, customName: String = ""): ParsedHuggingFaceLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val withScheme = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://")
            else -> "https://$trimmed"
        }

        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.contains('.') } ?: return null
        val pathSegments = (uri.path ?: "")
            .split('/')
            .filter { it.isNotBlank() }

        // Case 1: https://huggingface.co/spaces/<owner>/<space> (or hf.co/spaces/<owner>/<space>)
        if ((host == "huggingface.co" || host == "www.huggingface.co" || host == "hf.co") &&
            pathSegments.size >= 3 &&
            pathSegments[0].equals("spaces", ignoreCase = true)
        ) {
            val owner = pathSegments[1]
            val space = pathSegments[2]
            val spaceHost = "${sanitizeSubdomain(owner)}-${sanitizeSubdomain(space)}.hf.space"
            val sourceUrl = "https://huggingface.co/spaces/$owner/$space"
            val endpointUrl = "https://$spaceHost/v1/chat/completions"
            val autoName = customName.trim().ifBlank { prettifySlug(space) }
            return ParsedHuggingFaceLink(
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                endpointUrl = endpointUrl,
                description = "Hugging Face Space ($owner/$space) routed via $spaceHost."
            )
        }

        // Case 2: https://<space>.hf.space[/v1/chat/completions]
        if (host.endsWith(".hf.space")) {
            val subdomain = host.removeSuffix(".hf.space")
            val sourceUrl = "https://$host/"
            val endpointUrl = normalizeCompletionsEndpoint(withScheme, host, uri.path ?: "")
            val autoName = customName.trim().ifBlank { prettifySlug(subdomain) }
            return ParsedHuggingFaceLink(
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                endpointUrl = endpointUrl,
                description = "Hugging Face Space endpoint hosted on $host."
            )
        }

        // Case 3: https://huggingface.co/<owner>/<model> (or hf.co/<owner>/<model>)
        if ((host == "huggingface.co" || host == "www.huggingface.co" || host == "hf.co") &&
            pathSegments.size >= 2
        ) {
            val owner = pathSegments[0]
            val repo = pathSegments[1]
            val sourceUrl = "https://huggingface.co/$owner/$repo"
            val spaceHost = "${sanitizeSubdomain(owner)}-${sanitizeSubdomain(repo)}.hf.space"
            val endpointUrl = "https://$spaceHost/v1/chat/completions"
            val autoName = customName.trim().ifBlank { prettifySlug(repo) }
            return ParsedHuggingFaceLink(
                suggestedName = autoName,
                sourceUrl = sourceUrl,
                endpointUrl = endpointUrl,
                description = "Hugging Face model/space ($owner/$repo)."
            )
        }

        // Case 4: Any direct HTTPS OpenAI-compatible URL
        val cleanSource = withScheme.trimEnd('/')
        val endpointUrl = normalizeCompletionsEndpoint(withScheme, host, uri.path ?: "")
        val slug = pathSegments.lastOrNull()
            ?.takeUnless { it.equals("completions", ignoreCase = true) || it.equals("chat", ignoreCase = true) || it.equals("v1", ignoreCase = true) }
            ?: host.substringBefore('.')
        val autoName = customName.trim().ifBlank { prettifySlug(slug) }
        return ParsedHuggingFaceLink(
            suggestedName = autoName,
            sourceUrl = cleanSource,
            endpointUrl = endpointUrl,
            description = "Custom uncensored endpoint hosted on $host."
        )
    }

    private fun normalizeCompletionsEndpoint(fullUrl: String, host: String, path: String): String {
        val cleanPath = path.trimEnd('/')
        return when {
            cleanPath.endsWith("/chat/completions", ignoreCase = true) -> fullUrl.trimEnd('/')
            cleanPath.endsWith("/v1", ignoreCase = true) -> "${fullUrl.trimEnd('/')}/chat/completions"
            cleanPath.isBlank() -> "https://$host/v1/chat/completions"
            else -> "${fullUrl.trimEnd('/')}/v1/chat/completions"
        }
    }

    private fun sanitizeSubdomain(segment: String): String =
        segment.lowercase(Locale.US).replace(Regex("[^a-z0-9-]"), "-").replace(Regex("-+"), "-").trim('-')

    private fun prettifySlug(slug: String): String =
        slug.split('-', '_', '.')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
            .ifBlank { "Custom Model" }
}
