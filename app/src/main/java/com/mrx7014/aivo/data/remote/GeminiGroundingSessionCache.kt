package com.mrx7014.aivo.data.remote

import com.mrx7014.aivo.domain.model.SearchSource
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

data class GeminiLiveGroundingData(
    val sources: List<SearchSource> = emptyList(),
    val searchSuggestionsHtml: String? = null,
    val webSearchQueries: List<String> = emptyList()
)

/**
 * Strictly IN-MEMORY session store for transient Gemini Grounding with Google Search data
 * (`groundingChunks` links and `searchEntryPoint.renderedContent` Search Suggestions HTML).
 *
 * Compliance with Gemini API Additional Terms of Service (effective March 23, 2026):
 * - Grounding Links and Search Suggestions are NEVER written to Room, SharedPreferences,
 *   disk caches, Markdown/JSON exports, or `.aivo-backup` archives.
 * - Grounded reply TEXT ONLY may be retained in user chat history for up to 2 years
 *   ([GEMINI_GROUNDING_MAX_RETENTION_MS]).
 */
@Singleton
class GeminiGroundingSessionCache @Inject constructor() {

    private val lock = Any()
    private val cache: LinkedHashMap<String, GeminiLiveGroundingData> =
        object : LinkedHashMap<String, GeminiLiveGroundingData>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GeminiLiveGroundingData>?): Boolean =
                size > MAX_ENTRIES
        }

    fun put(messageId: String, data: GeminiLiveGroundingData) {
        if (messageId.isBlank()) return
        if (data.sources.isEmpty() && data.searchSuggestionsHtml.isNullOrBlank()) return
        synchronized(lock) {
            cache[messageId] = data
        }
    }

    fun get(messageId: String): GeminiLiveGroundingData? = synchronized(lock) {
        cache[messageId]
    }

    fun remove(messageId: String) {
        synchronized(lock) {
            cache.remove(messageId)
        }
    }

    fun clear() {
        synchronized(lock) {
            cache.clear()
        }
    }

    companion object {
        private const val MAX_ENTRIES = 200

        /**
         * Maximum permitted chat history retention for Gemini Search-grounded reply text:
         * 2 years (730 days) per Gemini API Additional Terms of Service (March 23, 2026).
         */
        const val GEMINI_GROUNDING_MAX_RETENTION_MS: Long = 730L * 24L * 60L * 60L * 1000L

        fun computeExpiryTimestamp(createdAtMs: Long): Long =
            createdAtMs + GEMINI_GROUNDING_MAX_RETENTION_MS

        fun isExpired(expiresAtMs: Long?, nowMs: Long = System.currentTimeMillis()): Boolean =
            expiresAtMs != null && expiresAtMs <= nowMs
    }
}
