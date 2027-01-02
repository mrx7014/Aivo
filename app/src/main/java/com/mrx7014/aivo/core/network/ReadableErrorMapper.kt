package com.mrx7014.aivo.core.network

import com.mrx7014.aivo.core.crypto.SecretRedactor

enum class ReadableErrorCategory {
    AUTH,
    RATE_LIMIT,
    QUOTA,
    MODEL_NOT_FOUND,
    CONTEXT_LENGTH,
    NETWORK,
    TIMEOUT,
    SERVER,
    GENERIC
}

data class ReadableErrorInfo(
    val category: ReadableErrorCategory,
    val redactedTechnicalDetails: String
)

/**
 * Classifies raw API / transport error messages into actionable, user-friendly categories
 * while rigorously redacting any API keys, bearer tokens, or query secrets from technical details.
 */
object ReadableErrorMapper {

    private val EXTRA_SECRET_PATTERNS = listOf(
        Regex("""sk-or-(?:v1-)?[A-Za-z0-9_\-]{8,}"""),
        Regex("""gsk_[A-Za-z0-9_\-]{8,}"""),
        Regex("""AIza[0-9A-Za-z_\-]{12,}"""),
        Regex("""AQ\.[0-9A-Za-z_\-.]{10,}"""),
        Regex("""hf_[A-Za-z0-9]{10,}"""),
        Regex("""nvapi-[A-Za-z0-9_\-]{10,}"""),
        Regex("""(?i)Bearer\s+[A-Za-z0-9._\-+/=]{8,}"""),
        Regex("""(?i)(api[_-]?key|token|authorization)\s*[:=]\s*["']?[A-Za-z0-9._\-+/=]{8,}["']?""")
    )

    fun redactTechnicalDetails(raw: String, knownSecrets: Collection<String> = emptyList()): String {
        var sanitized = SecretRedactor.redact(raw, knownSecrets)
        for (pattern in EXTRA_SECRET_PATTERNS) {
            sanitized = pattern.replace(sanitized) { match ->
                val text = match.value
                when {
                    text.startsWith("Bearer", ignoreCase = true) -> "Bearer [REDACTED]"
                    text.contains("=") -> text.substringBefore("=") + "=[REDACTED]"
                    text.contains(":") -> text.substringBefore(":") + ": [REDACTED]"
                    else -> "[REDACTED]"
                }
            }
        }
        return sanitized.trim()
    }

    fun classify(rawMessage: String, knownSecrets: Collection<String> = emptyList()): ReadableErrorInfo {
        val redacted = redactTechnicalDetails(rawMessage, knownSecrets)
        val lower = redacted.lowercase()

        val category = when {
            lower.contains("401") ||
                lower.contains("403") ||
                lower.contains("unauthorized") ||
                lower.contains("invalid api key") ||
                lower.contains("invalid_api_key") ||
                lower.contains("api_key_invalid") ||
                lower.contains("authentication") -> ReadableErrorCategory.AUTH

            lower.contains("402") ||
                lower.contains("insufficient") ||
                lower.contains("payment required") ||
                lower.contains("billing") ||
                lower.contains("credit") ||
                lower.contains("balance") -> ReadableErrorCategory.QUOTA

            lower.contains("429") ||
                lower.contains("rate limit") ||
                lower.contains("rate_limit") ||
                lower.contains("too many requests") ||
                lower.contains("quota exceeded") ||
                lower.contains("resource_exhausted") -> ReadableErrorCategory.RATE_LIMIT

            lower.contains("context length") ||
                lower.contains("context_length") ||
                lower.contains("maximum context") ||
                lower.contains("too many tokens") ||
                lower.contains("token limit") ||
                lower.contains("prompt is too long") -> ReadableErrorCategory.CONTEXT_LENGTH

            lower.contains("404") ||
                lower.contains("model_not_found") ||
                lower.contains("model not found") ||
                lower.contains("does not exist") ||
                lower.contains("not found") -> ReadableErrorCategory.MODEL_NOT_FOUND

            lower.contains("timeout") ||
                lower.contains("timed out") ||
                lower.contains("sockettimeout") -> ReadableErrorCategory.TIMEOUT

            lower.contains("unknownhost") ||
                lower.contains("unable to resolve host") ||
                lower.contains("connectexception") ||
                lower.contains("network is unreachable") ||
                lower.contains("no address associated") ||
                lower.contains("failed to connect") ||
                lower.contains("sslhandshake") -> ReadableErrorCategory.NETWORK

            lower.contains("500") ||
                lower.contains("502") ||
                lower.contains("503") ||
                lower.contains("504") ||
                lower.contains("overloaded") ||
                lower.contains("bad gateway") ||
                lower.contains("service unavailable") ||
                lower.contains("internal server error") -> ReadableErrorCategory.SERVER

            else -> ReadableErrorCategory.GENERIC
        }

        return ReadableErrorInfo(
            category = category,
            redactedTechnicalDetails = redacted
        )
    }
}
