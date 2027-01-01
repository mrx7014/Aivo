package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.data.local.dao.UsageDao
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.local.entity.UsageRecordEntity
import com.mrx7014.aivo.data.remote.ParsedUsage
import com.mrx7014.aivo.data.remote.RateLimitHeaderParser
import com.mrx7014.aivo.data.remote.RateLimitHeaderSnapshot
import com.mrx7014.aivo.data.remote.UsageLimitEvaluation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class UsageTimeRange(val days: Int) {
    TODAY(1),
    LAST_7_DAYS(7),
    LAST_30_DAYS(30)
}

data class UsageModelBreakdown(
    val providerId: String,
    val providerName: String,
    val modelId: String,
    val requestCount: Int,
    val reportedRequestCount: Int,
    val estimatedRequestCount: Int,
    val apiInputTokens: Long,
    val apiOutputTokens: Long,
    val estimatedInputTokens: Long,
    val estimatedOutputTokens: Long
) {
    val totalInputTokens: Long get() = apiInputTokens + estimatedInputTokens
    val totalOutputTokens: Long get() = apiOutputTokens + estimatedOutputTokens
    val totalTokens: Long get() = totalInputTokens + totalOutputTokens
    val hasEstimates: Boolean get() = estimatedInputTokens > 0L || estimatedOutputTokens > 0L || estimatedRequestCount > 0
    val isPureEstimate: Boolean get() = hasEstimates && reportedRequestCount == 0 && apiInputTokens == 0L && apiOutputTokens == 0L
}

data class UsageSummarySnapshot(
    val range: UsageTimeRange,
    val totalRequests: Int = 0,
    val totalInputTokens: Long = 0L,
    val totalOutputTokens: Long = 0L,
    val apiInputTokens: Long = 0L,
    val apiOutputTokens: Long = 0L,
    val estimatedInputTokens: Long = 0L,
    val estimatedOutputTokens: Long = 0L,
    val reportedRequestCount: Int = 0,
    val estimatedRequestCount: Int = 0,
    val breakdowns: List<UsageModelBreakdown> = emptyList(),
    val providerEvaluations: Map<String, UsageLimitEvaluation> = emptyMap(),
    val limitsByProviderId: Map<String, UsageLimitEntity> = emptyMap()
) {
    val hasAnyEstimates: Boolean
        get() = estimatedInputTokens > 0L || estimatedOutputTokens > 0L || estimatedRequestCount > 0
    val isPurelyEstimated: Boolean
        get() = hasAnyEstimates && reportedRequestCount == 0 && apiInputTokens == 0L && apiOutputTokens == 0L
}

/**
 * Local-only usage counter storing per-provider, per-model daily requests and exact API vs
 * estimated input/output tokens, plus live API rate-limit headers and optional user daily limits.
 *
 * Private (Ghost) chats call [recordCompletion] with numeric counts only — zero prompt or reply
 * content is ever persisted.
 */
@Singleton
class UsageRepository @Inject constructor(
    private val usageDao: UsageDao
) {
    private val writeMutex = Mutex()

    fun todayDateKey(): String = LocalDate.now().format(DATE_FORMATTER)

    fun dateKeyDaysAgo(days: Int): String =
        LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong()).format(DATE_FORMATTER)

    suspend fun recordCompletion(
        providerId: String,
        providerName: String,
        modelId: String,
        reportedUsage: ParsedUsage?,
        estimatedPromptTokens: Int,
        estimatedOutputTokens: Int,
        rateLimit: RateLimitHeaderSnapshot? = null
    ) {
        val cleanProviderId = providerId.trim().ifEmpty { "unknown" }
        val cleanProviderName = providerName.trim().ifEmpty { cleanProviderId }
        val cleanModelId = modelId.trim().ifEmpty { "unknown" }
        val today = todayDateKey()
        val now = System.currentTimeMillis()

        val apiIn = reportedUsage?.promptTokens?.takeIf { it >= 0 }?.toLong()
        val apiOut = reportedUsage?.completionTokens?.takeIf { it >= 0 }?.toLong()
            ?: reportedUsage?.totalTokens?.let { tot ->
                if (apiIn != null && tot >= apiIn) (tot - apiIn) else null
            }

        val addApiIn = apiIn ?: 0L
        val addApiOut = apiOut ?: 0L
        val addEstIn = if (apiIn == null) estimatedPromptTokens.coerceAtLeast(0).toLong() else 0L
        val addEstOut = if (apiOut == null) estimatedOutputTokens.coerceAtLeast(0).toLong() else 0L
        val isReported = apiIn != null && apiOut != null

        writeMutex.withLock {
            val existing = usageDao.getRecord(today, cleanProviderId, cleanModelId)
            val updated = if (existing == null) {
                UsageRecordEntity(
                    dateKey = today,
                    providerId = cleanProviderId,
                    modelId = cleanModelId,
                    providerName = cleanProviderName,
                    requestCount = 1,
                    reportedRequestCount = if (isReported) 1 else 0,
                    estimatedRequestCount = if (isReported) 0 else 1,
                    inputTokens = addApiIn,
                    outputTokens = addApiOut,
                    estimatedInputTokens = addEstIn,
                    estimatedOutputTokens = addEstOut,
                    updatedAt = now
                )
            } else {
                existing.copy(
                    providerName = cleanProviderName,
                    requestCount = existing.requestCount + 1,
                    reportedRequestCount = existing.reportedRequestCount + if (isReported) 1 else 0,
                    estimatedRequestCount = existing.estimatedRequestCount + if (isReported) 0 else 1,
                    inputTokens = existing.inputTokens + addApiIn,
                    outputTokens = existing.outputTokens + addApiOut,
                    estimatedInputTokens = existing.estimatedInputTokens + addEstIn,
                    estimatedOutputTokens = existing.estimatedOutputTokens + addEstOut,
                    updatedAt = now
                )
            }
            usageDao.upsertRecord(updated)

            if (rateLimit != null) {
                updateRateLimitHeadersLocked(cleanProviderId, cleanProviderName, rateLimit, now)
            }
        }
    }

    suspend fun recordRateLimitHeaders(
        providerId: String,
        providerName: String,
        rateLimit: RateLimitHeaderSnapshot
    ) {
        val cleanId = providerId.trim().ifEmpty { return }
        val cleanName = providerName.trim().ifEmpty { cleanId }
        writeMutex.withLock {
            updateRateLimitHeadersLocked(cleanId, cleanName, rateLimit, System.currentTimeMillis())
        }
    }

    private suspend fun updateRateLimitHeadersLocked(
        providerId: String,
        providerName: String,
        rateLimit: RateLimitHeaderSnapshot,
        now: Long
    ) {
        val existing = usageDao.getLimit(providerId)
        val merged = UsageLimitEntity(
            providerId = providerId,
            providerName = providerName,
            headerRequestsLimit = rateLimit.requestsLimit ?: existing?.headerRequestsLimit,
            headerRequestsRemaining = rateLimit.requestsRemaining ?: existing?.headerRequestsRemaining,
            headerTokensLimit = rateLimit.tokensLimit ?: existing?.headerTokensLimit,
            headerTokensRemaining = rateLimit.tokensRemaining ?: existing?.headerTokensRemaining,
            headerResetText = rateLimit.resetText ?: existing?.headerResetText,
            headerUpdatedAt = now,
            userDailyRequestLimit = existing?.userDailyRequestLimit,
            userDailyTokenLimit = existing?.userDailyTokenLimit
        )
        usageDao.upsertLimit(merged)
    }

    suspend fun setUserDailyLimits(
        providerId: String,
        providerName: String,
        dailyRequestLimit: Int?,
        dailyTokenLimit: Long?
    ) {
        val cleanId = providerId.trim().ifEmpty { return }
        val cleanName = providerName.trim().ifEmpty { cleanId }
        writeMutex.withLock {
            val existing = usageDao.getLimit(cleanId)
            val updated = (existing ?: UsageLimitEntity(providerId = cleanId, providerName = cleanName)).copy(
                providerName = cleanName,
                userDailyRequestLimit = dailyRequestLimit?.takeIf { it > 0 },
                userDailyTokenLimit = dailyTokenLimit?.takeIf { it > 0L }
            )
            usageDao.upsertLimit(updated)
        }
    }

    suspend fun resetAllUsage() {
        writeMutex.withLock {
            usageDao.deleteAllRecords()
        }
    }

    fun observeSummary(range: UsageTimeRange): Flow<UsageSummarySnapshot> {
        val sinceKey = dateKeyDaysAgo(range.days)
        val todayKey = todayDateKey()
        return combine(
            usageDao.observeRecordsSince(sinceKey),
            usageDao.observeRecordsSince(todayKey),
            usageDao.observeAllLimits()
        ) { rangeRecords, todayRecords, allLimits ->
            buildSummary(
                range = range,
                rangeRecords = rangeRecords,
                todayRecords = todayRecords,
                allLimits = allLimits
            )
        }
    }

    fun observeTodayProviderEvaluations(): Flow<Map<String, UsageLimitEvaluation>> {
        val todayKey = todayDateKey()
        return combine(
            usageDao.observeRecordsSince(todayKey),
            usageDao.observeAllLimits()
        ) { todayRecords, allLimits ->
            evaluateProviders(todayRecords, allLimits)
        }
    }

    companion object {
        private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        fun buildSummary(
            range: UsageTimeRange,
            rangeRecords: List<UsageRecordEntity>,
            todayRecords: List<UsageRecordEntity>,
            allLimits: List<UsageLimitEntity>,
            nowMs: Long = System.currentTimeMillis()
        ): UsageSummarySnapshot {
            val grouped = LinkedHashMap<Pair<String, String>, UsageModelBreakdown>()
            var totalReq = 0
            var totalRepReq = 0
            var totalEstReq = 0
            var apiIn = 0L
            var apiOut = 0L
            var estIn = 0L
            var estOut = 0L

            for (r in rangeRecords) {
                totalReq += r.requestCount
                totalRepReq += r.reportedRequestCount
                totalEstReq += r.estimatedRequestCount
                apiIn += r.inputTokens
                apiOut += r.outputTokens
                estIn += r.estimatedInputTokens
                estOut += r.estimatedOutputTokens

                val key = r.providerId to r.modelId
                val cur = grouped[key]
                grouped[key] = if (cur == null) {
                    UsageModelBreakdown(
                        providerId = r.providerId,
                        providerName = r.providerName,
                        modelId = r.modelId,
                        requestCount = r.requestCount,
                        reportedRequestCount = r.reportedRequestCount,
                        estimatedRequestCount = r.estimatedRequestCount,
                        apiInputTokens = r.inputTokens,
                        apiOutputTokens = r.outputTokens,
                        estimatedInputTokens = r.estimatedInputTokens,
                        estimatedOutputTokens = r.estimatedOutputTokens
                    )
                } else {
                    cur.copy(
                        providerName = r.providerName,
                        requestCount = cur.requestCount + r.requestCount,
                        reportedRequestCount = cur.reportedRequestCount + r.reportedRequestCount,
                        estimatedRequestCount = cur.estimatedRequestCount + r.estimatedRequestCount,
                        apiInputTokens = cur.apiInputTokens + r.inputTokens,
                        apiOutputTokens = cur.apiOutputTokens + r.outputTokens,
                        estimatedInputTokens = cur.estimatedInputTokens + r.estimatedInputTokens,
                        estimatedOutputTokens = cur.estimatedOutputTokens + r.estimatedOutputTokens
                    )
                }
            }

            val breakdowns = grouped.values.sortedWith(
                compareByDescending<UsageModelBreakdown> { it.totalTokens }
                    .thenByDescending { it.requestCount }
            )
            val evaluations = evaluateProviders(todayRecords, allLimits, nowMs)
            val limitsMap = allLimits.associateBy { it.providerId }

            return UsageSummarySnapshot(
                range = range,
                totalRequests = totalReq,
                totalInputTokens = apiIn + estIn,
                totalOutputTokens = apiOut + estOut,
                apiInputTokens = apiIn,
                apiOutputTokens = apiOut,
                estimatedInputTokens = estIn,
                estimatedOutputTokens = estOut,
                reportedRequestCount = totalRepReq,
                estimatedRequestCount = totalEstReq,
                breakdowns = breakdowns,
                providerEvaluations = evaluations,
                limitsByProviderId = limitsMap
            )
        }

        fun evaluateProviders(
            todayRecords: List<UsageRecordEntity>,
            allLimits: List<UsageLimitEntity>,
            nowMs: Long = System.currentTimeMillis()
        ): Map<String, UsageLimitEvaluation> {
            val todayReqByProvider = HashMap<String, Int>()
            val todayTokByProvider = HashMap<String, Long>()
            val nameByProvider = HashMap<String, String>()

            for (r in todayRecords) {
                todayReqByProvider[r.providerId] = (todayReqByProvider[r.providerId] ?: 0) + r.requestCount
                val toks = r.inputTokens + r.outputTokens + r.estimatedInputTokens + r.estimatedOutputTokens
                todayTokByProvider[r.providerId] = (todayTokByProvider[r.providerId] ?: 0L) + toks
                nameByProvider[r.providerId] = r.providerName
            }

            val out = LinkedHashMap<String, UsageLimitEvaluation>()
            for (lim in allLimits) {
                val eval = RateLimitHeaderParser.evaluateLimit(
                    providerId = lim.providerId,
                    providerName = nameByProvider[lim.providerId] ?: lim.providerName,
                    todayRequests = todayReqByProvider[lim.providerId] ?: 0,
                    todayTotalTokens = todayTokByProvider[lim.providerId] ?: 0L,
                    headerRequestsLimit = lim.headerRequestsLimit,
                    headerRequestsRemaining = lim.headerRequestsRemaining,
                    headerTokensLimit = lim.headerTokensLimit,
                    headerTokensRemaining = lim.headerTokensRemaining,
                    headerResetText = lim.headerResetText,
                    headerUpdatedAt = lim.headerUpdatedAt,
                    userDailyRequestLimit = lim.userDailyRequestLimit,
                    userDailyTokenLimit = lim.userDailyTokenLimit,
                    nowMs = nowMs
                )
                if (eval != null) {
                    out[lim.providerId] = eval
                }
            }
            return out
        }

        fun formatTokenCount(tokens: Long): String = when {
            tokens >= 1_000_000L -> String.format(Locale.US, "%.2fM", tokens / 1_000_000.0)
            tokens >= 10_000L -> String.format(Locale.US, "%.1fK", tokens / 1_000.0)
            tokens >= 1_000L -> String.format(Locale.US, "%.2fK", tokens / 1_000.0)
            else -> tokens.toString()
        }
    }
}
