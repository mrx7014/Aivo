package com.mrx7014.aivo.data.remote

import okhttp3.Headers
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Rate-limit metadata extracted from provider HTTP response headers when available.
 */
data class RateLimitHeaderSnapshot(
    val requestsLimit: Int? = null,
    val requestsRemaining: Int? = null,
    val tokensLimit: Long? = null,
    val tokensRemaining: Long? = null,
    val resetText: String? = null
) {
    val hasAnyQuota: Boolean
        get() = (requestsLimit != null && requestsLimit > 0) ||
            (tokensLimit != null && tokensLimit > 0L) ||
            requestsRemaining != null ||
            tokensRemaining != null
}

enum class UsageLimitSeverity {
    NONE,
    OK,
    WARNING_80,
    REACHED
}

enum class UsageLimitSource {
    API_HEADER,
    CUSTOM_DAILY
}

enum class UsageLimitMetric {
    REQUESTS,
    TOKENS
}

data class UsageLimitEvaluation(
    val providerId: String,
    val providerName: String,
    val severity: UsageLimitSeverity,
    val source: UsageLimitSource,
    val metric: UsageLimitMetric,
    val used: Long,
    val limit: Long,
    val percentUsed: Int,
    val resetText: String? = null
)

/**
 * Parses provider HTTP rate-limit headers (OpenAI, Groq, OpenRouter, NVIDIA, standard IETF
 * `RateLimit-*`, and `Retry-After`) and evaluates 80% warning / 100% reached thresholds.
 */
object RateLimitHeaderParser {

    /**
     * Header snapshots older than this window fall back to the user's custom daily limit
     * so stale per-minute or yesterday's headers don't permanently block the UI.
     */
    const val HEADER_FRESHNESS_MS: Long = 6L * 60L * 60L * 1000L

    fun parse(headers: Headers): RateLimitHeaderSnapshot? {
        val lowerMap = HashMap<String, String>(headers.size)
        for (i in 0 until headers.size) {
            lowerMap[headers.name(i).lowercase(Locale.US)] = headers.value(i).trim()
        }
        return parseMap(lowerMap)
    }

    fun parseMap(rawHeaders: Map<String, String>): RateLimitHeaderSnapshot? {
        val lower = rawHeaders.entries.associate { (k, v) -> k.lowercase(Locale.US) to v.trim() }

        val reqLimit = firstPositiveInt(
            lower,
            "x-ratelimit-limit-requests",
            "x-ratelimit-limit",
            "ratelimit-limit"
        )
        val reqRemaining = firstNonNegativeInt(
            lower,
            "x-ratelimit-remaining-requests",
            "x-ratelimit-remaining",
            "ratelimit-remaining"
        )
        val tokLimit = firstPositiveLong(
            lower,
            "x-ratelimit-limit-tokens"
        )
        val tokRemaining = firstNonNegativeLong(
            lower,
            "x-ratelimit-remaining-tokens"
        )
        val resetText = firstNonBlank(
            lower,
            "x-ratelimit-reset-requests",
            "x-ratelimit-reset-tokens",
            "x-ratelimit-reset",
            "ratelimit-reset",
            "retry-after"
        )

        val snapshot = RateLimitHeaderSnapshot(
            requestsLimit = reqLimit,
            requestsRemaining = reqRemaining,
            tokensLimit = tokLimit,
            tokensRemaining = tokRemaining,
            resetText = resetText
        )
        return snapshot.takeIf { it.hasAnyQuota }
    }

    /**
     * Evaluates a provider's current usage status:
     * - Prefers fresh live API rate-limit headers when present.
     * - Otherwise evaluates today's recorded usage against the user's configured daily limit.
     * - Returns `null` when no limit is known (never hardcodes provider limits).
     */
    fun evaluateLimit(
        providerId: String,
        providerName: String,
        todayRequests: Int,
        todayTotalTokens: Long,
        headerRequestsLimit: Int?,
        headerRequestsRemaining: Int?,
        headerTokensLimit: Long?,
        headerTokensRemaining: Long?,
        headerResetText: String?,
        headerUpdatedAt: Long?,
        userDailyRequestLimit: Int?,
        userDailyTokenLimit: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): UsageLimitEvaluation? {
        val candidates = mutableListOf<UsageLimitEvaluation>()

        val headersFresh = headerUpdatedAt != null && (nowMs - headerUpdatedAt) in 0..HEADER_FRESHNESS_MS
        if (headersFresh) {
            if (headerRequestsLimit != null && headerRequestsLimit > 0 && headerRequestsRemaining != null) {
                val used = (headerRequestsLimit - headerRequestsRemaining).coerceIn(0, headerRequestsLimit).toLong()
                candidates.add(
                    buildEval(
                        providerId = providerId,
                        providerName = providerName,
                        source = UsageLimitSource.API_HEADER,
                        metric = UsageLimitMetric.REQUESTS,
                        used = used,
                        limit = headerRequestsLimit.toLong(),
                        resetText = headerResetText
                    )
                )
            }
            if (headerTokensLimit != null && headerTokensLimit > 0L && headerTokensRemaining != null) {
                val used = (headerTokensLimit - headerTokensRemaining).coerceIn(0L, headerTokensLimit)
                candidates.add(
                    buildEval(
                        providerId = providerId,
                        providerName = providerName,
                        source = UsageLimitSource.API_HEADER,
                        metric = UsageLimitMetric.TOKENS,
                        used = used,
                        limit = headerTokensLimit,
                        resetText = headerResetText
                    )
                )
            }
        }

        // Only fall back to user-configured daily limits when live headers are absent or stale
        if (candidates.isEmpty()) {
            if (userDailyRequestLimit != null && userDailyRequestLimit > 0) {
                candidates.add(
                    buildEval(
                        providerId = providerId,
                        providerName = providerName,
                        source = UsageLimitSource.CUSTOM_DAILY,
                        metric = UsageLimitMetric.REQUESTS,
                        used = todayRequests.coerceAtLeast(0).toLong(),
                        limit = userDailyRequestLimit.toLong(),
                        resetText = null
                    )
                )
            }
            if (userDailyTokenLimit != null && userDailyTokenLimit > 0L) {
                candidates.add(
                    buildEval(
                        providerId = providerId,
                        providerName = providerName,
                        source = UsageLimitSource.CUSTOM_DAILY,
                        metric = UsageLimitMetric.TOKENS,
                        used = todayTotalTokens.coerceAtLeast(0L),
                        limit = userDailyTokenLimit,
                        resetText = null
                    )
                )
            }
        }

        // Pick the most constrained metric (highest severity, then highest percent used)
        return candidates.maxWithOrNull(
            compareBy<UsageLimitEvaluation> { it.severity.ordinal }
                .thenBy { it.percentUsed }
        )
    }

    private fun buildEval(
        providerId: String,
        providerName: String,
        source: UsageLimitSource,
        metric: UsageLimitMetric,
        used: Long,
        limit: Long,
        resetText: String?
    ): UsageLimitEvaluation {
        val ratio = if (limit > 0L) used.toDouble() / limit.toDouble() else 0.0
        val pct = (ratio * 100.0).roundToInt().coerceAtLeast(0)
        val severity = when {
            used >= limit && limit > 0L -> UsageLimitSeverity.REACHED
            ratio >= 0.80 -> UsageLimitSeverity.WARNING_80
            else -> UsageLimitSeverity.OK
        }
        return UsageLimitEvaluation(
            providerId = providerId,
            providerName = providerName,
            severity = severity,
            source = source,
            metric = metric,
            used = used,
            limit = limit,
            percentUsed = pct,
            resetText = resetText?.takeIf { it.isNotBlank() }
        )
    }

    private fun firstPositiveInt(map: Map<String, String>, vararg keys: String): Int? {
        for (k in keys) {
            val v = map[k]?.substringBefore(';')?.trim()?.toIntOrNull()
            if (v != null && v > 0) return v
        }
        return null
    }

    private fun firstNonNegativeInt(map: Map<String, String>, vararg keys: String): Int? {
        for (k in keys) {
            val v = map[k]?.substringBefore(';')?.trim()?.toIntOrNull()
            if (v != null && v >= 0) return v
        }
        return null
    }

    private fun firstPositiveLong(map: Map<String, String>, vararg keys: String): Long? {
        for (k in keys) {
            val v = map[k]?.substringBefore(';')?.trim()?.toLongOrNull()
            if (v != null && v > 0L) return v
        }
        return null
    }

    private fun firstNonNegativeLong(map: Map<String, String>, vararg keys: String): Long? {
        for (k in keys) {
            val v = map[k]?.substringBefore(';')?.trim()?.toLongOrNull()
            if (v != null && v >= 0L) return v
        }
        return null
    }

    private fun firstNonBlank(map: Map<String, String>, vararg keys: String): String? {
        for (k in keys) {
            val v = map[k]?.trim()
            if (!v.isNullOrEmpty()) return v
        }
        return null
    }
}
