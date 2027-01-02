package com.mrx7014.aivo.core.chat

/**
 * Pure helpers for detecting cut-off assistant responses (`length` / `MAX_TOKENS`) and
 * continuing them cleanly without repeating overlapping text at the seam.
 */
object ContinuationHelper {

    private val TRUNCATED_FINISH_REASONS = setOf(
        "length",
        "max_tokens",
        "max_output_tokens",
        "model_context_window_exceeded"
    )

    fun isTruncatedFinishReason(finishReason: String?): Boolean {
        val normalized = finishReason?.trim()?.lowercase() ?: return false
        return normalized in TRUNCATED_FINISH_REASONS
    }

    /**
     * Builds an explicit continuation instruction anchored to the exact ending of the cut-off reply.
     */
    fun buildContinuationInstruction(existingText: String): String {
        val tail = existingText.takeLast(180).trimStart()
        return buildString {
            append("Continue your previous response immediately from the exact character where it was cut off. ")
            append("Do NOT repeat any already-written text, headings, or code lines, and do NOT add introductory remarks such as 'Sure, continuing:'. ")
            if (tail.isNotEmpty()) {
                append("Resume seamlessly right after this ending:\n")
                append("<<<")
                append(tail)
                append(">>>")
            }
        }
    }

    /**
     * Appends [addition] to [existing] while removing any accidental overlapping prefix
     * that repeats the tail of [existing] (for example, if the model echoed the last sentence or line).
     */
    fun mergeContinuation(existing: String, addition: String): String {
        if (existing.isEmpty()) return addition
        if (addition.isEmpty()) return existing

        val cleanedAddition = stripLeadingPreamble(addition)
        if (cleanedAddition.isEmpty()) return existing

        // 1. Direct exact suffix/prefix overlap (checks up to 320 chars)
        val maxCheck = minOf(existing.length, cleanedAddition.length, 320)
        for (len in maxCheck downTo 8) {
            if (existing.regionMatches(existing.length - len, cleanedAddition, 0, len, ignoreCase = false)) {
                val remainder = cleanedAddition.substring(len)
                return existing + remainder
            }
        }

        // 2. Whitespace-trimmed seam overlap (handles leading newline/space before repeated words)
        val trimmedAdd = cleanedAddition.trimStart()
        val trimmedExisting = existing.trimEnd()
        val maxTrimCheck = minOf(trimmedExisting.length, trimmedAdd.length, 320)
        for (len in maxTrimCheck downTo 8) {
            if (trimmedExisting.regionMatches(trimmedExisting.length - len, trimmedAdd, 0, len, ignoreCase = false)) {
                val remainder = trimmedAdd.substring(len)
                return trimmedExisting + remainder
            }
        }

        // 3. Join cleanly without double-splitting words
        return existing + cleanedAddition
    }

    private fun stripLeadingPreamble(text: String): String {
        val leadingPatterns = listOf(
            Regex("^\\s*(?:Sure|Certainly|Of course)[,!.]?\\s+(?:here(?:'s| is) the continuation|continuing from where (?:I|we) left off)[:\\s\\n-]*", RegexOption.IGNORE_CASE),
            Regex("^\\s*Continuing from where (?:I|we) left off[:\\s\\n-]*", RegexOption.IGNORE_CASE),
            Regex("^\\s*\\.\\.\\.\\s*")
        )
        var current = text
        for (pattern in leadingPatterns) {
            val replaced = pattern.replaceFirst(current, "")
            if (replaced != current) {
                current = replaced
                break
            }
        }
        return current
    }
}
