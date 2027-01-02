package com.mrx7014.aivo.data.repository

import com.mrx7014.aivo.core.backup.AivoBackupPayload
import com.mrx7014.aivo.core.backup.BackupUsageLimitDto
import com.mrx7014.aivo.core.backup.BackupUsageRecordDto
import com.mrx7014.aivo.data.local.entity.UsageLimitEntity
import com.mrx7014.aivo.data.local.entity.UsageRecordEntity
import com.mrx7014.aivo.data.remote.RateLimitHeaderParser
import com.mrx7014.aivo.data.remote.UsageLimitMetric
import com.mrx7014.aivo.data.remote.UsageLimitSeverity
import com.mrx7014.aivo.data.remote.UsageLimitSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageTrackerTest {

    @Test
    fun parsesOpenAiGroqAndStandardRateLimitHeaders() {
        val snap = RateLimitHeaderParser.parseMap(
            mapOf(
                "X-RateLimit-Limit-Requests" to "100",
                "X-RateLimit-Remaining-Requests" to "15",
                "X-RateLimit-Limit-Tokens" to "50000",
                "X-RateLimit-Remaining-Tokens" to "12000",
                "X-RateLimit-Reset-Requests" to "2m30s"
            )
        )
        assertNotNull(snap)
        assertEquals(100, snap!!.requestsLimit)
        assertEquals(15, snap.requestsRemaining)
        assertEquals(50_000L, snap.tokensLimit)
        assertEquals(12_000L, snap.tokensRemaining)
        assertEquals("2m30s", snap.resetText)

        val ietf = RateLimitHeaderParser.parseMap(
            mapOf(
                "RateLimit-Limit" to "50;w=86400",
                "RateLimit-Remaining" to "0",
                "Retry-After" to "60"
            )
        )
        assertNotNull(ietf)
        assertEquals(50, ietf!!.requestsLimit)
        assertEquals(0, ietf.requestsRemaining)
        assertEquals("60", ietf.resetText)

        assertNull(RateLimitHeaderParser.parseMap(mapOf("Content-Type" to "application/json")))
    }

    @Test
    fun evaluates80PercentWarningAndReachedWithoutHardcodedLimits() {
        val now = 1_750_000_000_000L

        // No headers & no custom limit -> null (never hardcode limits)
        val none = RateLimitHeaderParser.evaluateLimit(
            providerId = "p1",
            providerName = "OpenRouter",
            todayRequests = 999,
            todayTotalTokens = 999_999,
            headerRequestsLimit = null,
            headerRequestsRemaining = null,
            headerTokensLimit = null,
            headerTokensRemaining = null,
            headerResetText = null,
            headerUpdatedAt = null,
            userDailyRequestLimit = null,
            userDailyTokenLimit = null,
            nowMs = now
        )
        assertNull(none)

        // Fresh header at 85% -> WARNING_80 from API_HEADER
        val warnHeader = RateLimitHeaderParser.evaluateLimit(
            providerId = "p1",
            providerName = "Groq",
            todayRequests = 5,
            todayTotalTokens = 1000,
            headerRequestsLimit = 100,
            headerRequestsRemaining = 15,
            headerTokensLimit = null,
            headerTokensRemaining = null,
            headerResetText = "5m",
            headerUpdatedAt = now - 60_000L,
            userDailyRequestLimit = 500,
            userDailyTokenLimit = null,
            nowMs = now
        )
        assertNotNull(warnHeader)
        assertEquals(UsageLimitSeverity.WARNING_80, warnHeader!!.severity)
        assertEquals(UsageLimitSource.API_HEADER, warnHeader.source)
        assertEquals(85, warnHeader.percentUsed)

        // Stale header falls back to user custom daily limit at 100% -> REACHED
        val reachedCustom = RateLimitHeaderParser.evaluateLimit(
            providerId = "p2",
            providerName = "Gemini",
            todayRequests = 50,
            todayTotalTokens = 12_000,
            headerRequestsLimit = 100,
            headerRequestsRemaining = 99,
            headerTokensLimit = null,
            headerTokensRemaining = null,
            headerResetText = null,
            headerUpdatedAt = now - RateLimitHeaderParser.HEADER_FRESHNESS_MS - 1_000L,
            userDailyRequestLimit = 50,
            userDailyTokenLimit = null,
            nowMs = now
        )
        assertNotNull(reachedCustom)
        assertEquals(UsageLimitSeverity.REACHED, reachedCustom!!.severity)
        assertEquals(UsageLimitSource.CUSTOM_DAILY, reachedCustom.source)
        assertEquals(UsageLimitMetric.REQUESTS, reachedCustom.metric)
        assertEquals(100, reachedCustom.percentUsed)
    }

    @Test
    fun aggregatesApiReportedVsEstimatedTokensAccurately() {
        val records = listOf(
            UsageRecordEntity(
                dateKey = "2027-01-01",
                providerId = "p-gem",
                modelId = "gemini-3.8-flash",
                providerName = "Google Gemini",
                requestCount = 3,
                reportedRequestCount = 3,
                estimatedRequestCount = 0,
                inputTokens = 1200,
                outputTokens = 800,
                estimatedInputTokens = 0,
                estimatedOutputTokens = 0
            ),
            UsageRecordEntity(
                dateKey = "2026-12-31",
                providerId = "p-gem",
                modelId = "gemini-3.8-flash",
                providerName = "Google Gemini",
                requestCount = 2,
                reportedRequestCount = 2,
                estimatedRequestCount = 0,
                inputTokens = 800,
                outputTokens = 400,
                estimatedInputTokens = 0,
                estimatedOutputTokens = 0
            ),
            UsageRecordEntity(
                dateKey = "2027-01-01",
                providerId = "p-custom",
                modelId = "local-llama",
                providerName = "Local Ollama",
                requestCount = 1,
                reportedRequestCount = 0,
                estimatedRequestCount = 1,
                inputTokens = 0,
                outputTokens = 0,
                estimatedInputTokens = 250,
                estimatedOutputTokens = 150
            )
        )
        val limits = listOf(
            UsageLimitEntity(
                providerId = "p-gem",
                providerName = "Google Gemini",
                userDailyRequestLimit = 10
            )
        )

        val summary = UsageRepository.buildSummary(
            range = UsageTimeRange.LAST_7_DAYS,
            rangeRecords = records,
            todayRecords = records.filter { it.dateKey == "2027-01-01" },
            allLimits = limits
        )

        assertEquals(6, summary.totalRequests)
        assertEquals(2_250L, summary.totalInputTokens)
        assertEquals(1_350L, summary.totalOutputTokens)
        assertEquals(2_000L, summary.apiInputTokens)
        assertEquals(250L, summary.estimatedInputTokens)
        assertTrue(summary.hasAnyEstimates)
        assertFalse(summary.isPurelyEstimated)
        assertEquals(2, summary.breakdowns.size)

        val geminiRow = summary.breakdowns.first { it.providerId == "p-gem" }
        assertFalse(geminiRow.hasEstimates)
        assertEquals(5, geminiRow.requestCount)
        assertEquals(2_000L, geminiRow.totalInputTokens)

        val localRow = summary.breakdowns.first { it.providerId == "p-custom" }
        assertTrue(localRow.isPureEstimate)
    }

    @Test
    fun backupPayloadV5SerializesUsageAndReadsLegacyV4() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = AivoBackupPayload(
            usageRecords = listOf(
                BackupUsageRecordDto(
                    dateKey = "2027-01-01",
                    providerId = "p1",
                    modelId = "m1",
                    providerName = "OpenRouter",
                    requestCount = 4,
                    reportedRequestCount = 4,
                    inputTokens = 500,
                    outputTokens = 300
                )
            ),
            usageLimits = listOf(
                BackupUsageLimitDto(
                    providerId = "p1",
                    providerName = "OpenRouter",
                    userDailyRequestLimit = 50
                )
            )
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<AivoBackupPayload>(encoded)
        assertEquals(6, decoded.formatVersion)
        assertEquals(1, decoded.usageRecords.size)
        assertEquals(50, decoded.usageLimits.first().userDailyRequestLimit)

        // Legacy v4 backup without usage/bookmarks fields still decodes cleanly
        val legacyJson = """{"formatVersion":4,"exportedAt":1700000000000,"folders":[],"conversations":[],"messages":[]}"""
        val decodedLegacy = json.decodeFromString<AivoBackupPayload>(legacyJson)
        assertEquals(4, decodedLegacy.formatVersion)
        assertTrue(decodedLegacy.usageRecords.isEmpty())
        assertTrue(decodedLegacy.usageLimits.isEmpty())
        assertTrue(decodedLegacy.savedBookmarks.isEmpty())
    }
}
