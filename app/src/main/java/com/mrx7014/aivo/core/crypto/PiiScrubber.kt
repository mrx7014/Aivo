package com.mrx7014.aivo.core.crypto

/**
 * Optional client-side PII & secret scrubber for Uncensored Mode before sending prompts
 * to an external third-party endpoint.
 */
object PiiScrubber {
    data class ScrubResult(
        val text: String,
        val redactionCounts: Map<String, Int>
    ) {
        val hasRedactions: Boolean get() = redactionCounts.isNotEmpty()
    }

    private val RULES: List<Pair<Regex, String>> = listOf(
        Regex("""\b\d{15}\b""") to "[IMEI]",
        Regex("""[\w.+-]+@[\w-]+\.[\w.-]+""") to "[EMAIL]",
        Regex("""\b(?:[0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}\b""") to "[MAC]",
        Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""") to "[IP]",
        Regex("""\b(?:nvapi-|hf_|sk-|ghp_|github_pat_|gsk_|AIza)[\w-]{10,}""") to "[KEY]",
        Regex("""Bearer\s+[\w.-]{10,}""") to "Bearer [KEY]"
    )

    fun scrub(input: String): ScrubResult {
        if (input.isEmpty()) return ScrubResult(input, emptyMap())
        var result = input
        val counts = linkedMapOf<String, Int>()
        for ((regex, replacement) in RULES) {
            result = regex.replace(result) {
                counts[replacement] = (counts[replacement] ?: 0) + 1
                replacement
            }
        }
        return ScrubResult(result, counts)
    }
}
