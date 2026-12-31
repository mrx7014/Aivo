package com.mrx7014.aivo.ui.screens.arena

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class ArenaSide {
    LEFT,
    RIGHT
}

data class ArenaSpeedVerdict(
    val overallWinner: ArenaSide? = null,
    val fastestReplySide: ArenaSide? = null,
    val highestSpeedSide: ArenaSide? = null,
    val timeMarginRatio: Float? = null,
    val tpsMarginRatio: Float? = null
) {
    val hasAnyAward: Boolean
        get() = overallWinner != null || fastestReplySide != null || highestSpeedSide != null
}

/**
 * Pure evaluator comparing total response time and throughput (tokens/second)
 * once both Arena sides complete successfully.
 *
 * Strictly evaluates speed metrics — never answer quality.
 */
object ArenaSpeedEvaluator {
    private const val MIN_MARGIN_RATIO = 1.03f

    fun evaluate(
        left: ArenaSideState,
        right: ArenaSideState,
        isRunning: Boolean
    ): ArenaSpeedVerdict {
        if (isRunning || left.isStreaming || right.isStreaming) return ArenaSpeedVerdict()
        if (left.isError || right.isError) return ArenaSpeedVerdict()
        if (left.content.isBlank() || right.content.isBlank()) return ArenaSpeedVerdict()

        // 1. Compare total response time (lower latencyMs is faster)
        var fastestSide: ArenaSide? = null
        var timeRatio: Float? = null
        if (left.latencyMs > 0L && right.latencyMs > 0L) {
            val fast = min(left.latencyMs, right.latencyMs).toFloat()
            val slow = max(left.latencyMs, right.latencyMs).toFloat()
            val ratio = slow / fast
            if (ratio >= MIN_MARGIN_RATIO) {
                fastestSide = if (left.latencyMs < right.latencyMs) ArenaSide.LEFT else ArenaSide.RIGHT
                timeRatio = ratio
            }
        }

        // 2. Compare tokens/second (higher tok/s is faster)
        var highestTpsSide: ArenaSide? = null
        var tpsRatio: Float? = null
        val leftTps = left.tokensPerSecond?.takeIf { it > 0f }
        val rightTps = right.tokensPerSecond?.takeIf { it > 0f }
        if (leftTps != null && rightTps != null) {
            val high = max(leftTps, rightTps)
            val low = min(leftTps, rightTps)
            val ratio = high / low
            if (ratio >= MIN_MARGIN_RATIO) {
                highestTpsSide = if (leftTps > rightTps) ArenaSide.LEFT else ArenaSide.RIGHT
                tpsRatio = ratio
            }
        }

        // Overall winner ONLY when the same model wins BOTH total time AND tokens/second
        val overallWinner = if (fastestSide != null && fastestSide == highestTpsSide) {
            fastestSide
        } else {
            null
        }

        return ArenaSpeedVerdict(
            overallWinner = overallWinner,
            fastestReplySide = fastestSide,
            highestSpeedSide = highestTpsSide,
            timeMarginRatio = timeRatio,
            tpsMarginRatio = tpsRatio
        )
    }

    fun formatRatio(ratio: Float?): String? {
        if (ratio == null || ratio < 1.05f) return null
        return if (ratio >= 10f) {
            String.format(Locale.US, "%.0f×", ratio)
        } else {
            String.format(Locale.US, "%.1f×", ratio)
        }
    }
}
