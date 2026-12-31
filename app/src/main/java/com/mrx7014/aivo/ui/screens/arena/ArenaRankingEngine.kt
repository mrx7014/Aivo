package com.mrx7014.aivo.ui.screens.arena

import com.mrx7014.aivo.ui.components.FriendlyModelName
import kotlin.math.pow
import kotlin.math.roundToInt

enum class ArenaVoteChoice {
    LEFT,
    RIGHT,
    TIE,
    BOTH_BAD
}

data class ArenaModelKey(
    val providerId: String,
    val modelId: String
) {
    val normalizedKey: String
        get() = "${providerId.trim().lowercase()}::${modelId.trim().lowercase()}"
}

data class ArenaVoteRecord(
    val roundKey: String,
    val leftProviderId: String,
    val leftProviderName: String,
    val leftModelId: String,
    val rightProviderId: String,
    val rightProviderName: String,
    val rightModelId: String,
    val choice: ArenaVoteChoice,
    val leftLatencyMs: Long? = null,
    val rightLatencyMs: Long? = null,
    val leftTokensPerSecond: Float? = null,
    val rightTokensPerSecond: Float? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ArenaRankedModel(
    val key: ArenaModelKey,
    val providerName: String,
    val displayName: String,
    val eloRating: Int,
    val wins: Int,
    val losses: Int,
    val ties: Int,
    val bothBadCount: Int,
    val comparisons: Int,
    val hasEnoughData: Boolean,
    val avgLatencyMs: Long?,
    val avgTokensPerSecond: Float?
)

/**
 * Pure, deterministic pairwise Elo ranking engine for personal Arena votes.
 *
 * Design invariants:
 * - Keyed by `(providerId, modelId)` so the same model on different providers or Spaces
 *   tracks its own rating and can be recalculated cleanly from persisted Room votes.
 * - `LEFT` / `RIGHT`: standard Elo update (1.0 vs 0.0, K = 32).
 * - `TIE`: standard Elo draw update (0.5 vs 0.5).
 * - `BOTH_BAD`: raises NEITHER model — both receive a non-positive score against their
 *   expected win probability (`0.0 - expected <= 0`), so neither rating can ever go up.
 * - Skipped rounds are never stored and therefore never affect ratings or counts.
 * - Speed (`avgLatencyMs`, `avgTokensPerSecond`) is tracked strictly as a separate display
 *   metric and is NEVER mixed into the quality Elo rating.
 */
object ArenaRankingEngine {
    const val INITIAL_RATING = 1500.0
    const val K_FACTOR = 32.0
    const val MIN_COMPARISONS_FOR_CONFIDENCE = 3

    private class MutableStats(
        val key: ArenaModelKey,
        var providerName: String,
        var rating: Double = INITIAL_RATING,
        var wins: Int = 0,
        var losses: Int = 0,
        var ties: Int = 0,
        var bothBad: Int = 0,
        var comparisons: Int = 0,
        var latencySumMs: Long = 0L,
        var latencySamples: Int = 0,
        var tpsSum: Double = 0.0,
        var tpsSamples: Int = 0
    ) {
        fun recordSpeed(latencyMs: Long?, tps: Float?) {
            if (latencyMs != null && latencyMs > 0L) {
                latencySumMs += latencyMs
                latencySamples++
            }
            if (tps != null && tps > 0f && !tps.isNaN() && !tps.isInfinite()) {
                tpsSum += tps.toDouble()
                tpsSamples++
            }
        }
    }

    fun computeRanking(votes: List<ArenaVoteRecord>): List<ArenaRankedModel> {
        if (votes.isEmpty()) return emptyList()

        val sortedVotes = votes.sortedWith(compareBy<ArenaVoteRecord>({ it.createdAt }, { it.roundKey }))
        val statsByKey = LinkedHashMap<String, MutableStats>()

        fun getOrCreate(providerId: String, providerName: String, modelId: String): MutableStats {
            val key = ArenaModelKey(providerId = providerId.trim(), modelId = modelId.trim())
            val existing = statsByKey[key.normalizedKey]
            if (existing != null) {
                if (providerName.isNotBlank()) existing.providerName = providerName
                return existing
            }
            return MutableStats(key = key, providerName = providerName).also {
                statsByKey[key.normalizedKey] = it
            }
        }

        for (vote in sortedVotes) {
            if (vote.leftProviderId.isBlank() || vote.leftModelId.isBlank()) continue
            if (vote.rightProviderId.isBlank() || vote.rightModelId.isBlank()) continue

            val left = getOrCreate(vote.leftProviderId, vote.leftProviderName, vote.leftModelId)
            val right = getOrCreate(vote.rightProviderId, vote.rightProviderName, vote.rightModelId)

            left.recordSpeed(vote.leftLatencyMs, vote.leftTokensPerSecond)
            right.recordSpeed(vote.rightLatencyMs, vote.rightTokensPerSecond)

            val isSameModel = left.key.normalizedKey == right.key.normalizedKey
            if (isSameModel) {
                // Self-comparison updates speed samples only; never distorts Elo against itself.
                continue
            }

            val expectedLeft = expectedScore(left.rating, right.rating)
            val expectedRight = 1.0 - expectedLeft

            left.comparisons++
            right.comparisons++

            when (vote.choice) {
                ArenaVoteChoice.LEFT -> {
                    left.wins++
                    right.losses++
                    left.rating += K_FACTOR * (1.0 - expectedLeft)
                    right.rating += K_FACTOR * (0.0 - expectedRight)
                }
                ArenaVoteChoice.RIGHT -> {
                    right.wins++
                    left.losses++
                    left.rating += K_FACTOR * (0.0 - expectedLeft)
                    right.rating += K_FACTOR * (1.0 - expectedRight)
                }
                ArenaVoteChoice.TIE -> {
                    left.ties++
                    right.ties++
                    left.rating += K_FACTOR * (0.5 - expectedLeft)
                    right.rating += K_FACTOR * (0.5 - expectedRight)
                }
                ArenaVoteChoice.BOTH_BAD -> {
                    // Neither model can gain rating when both replies are bad.
                    left.bothBad++
                    right.bothBad++
                    val leftDelta = (K_FACTOR * (0.0 - expectedLeft)).coerceAtMost(0.0)
                    val rightDelta = (K_FACTOR * (0.0 - expectedRight)).coerceAtMost(0.0)
                    left.rating += leftDelta
                    right.rating += rightDelta
                }
            }
        }

        return statsByKey.values
            .filter { it.comparisons > 0 }
            .map { st ->
                ArenaRankedModel(
                    key = st.key,
                    providerName = st.providerName,
                    displayName = FriendlyModelName.format(st.key.modelId).ifBlank { st.key.modelId },
                    eloRating = st.rating.roundToInt(),
                    wins = st.wins,
                    losses = st.losses,
                    ties = st.ties,
                    bothBadCount = st.bothBad,
                    comparisons = st.comparisons,
                    hasEnoughData = st.comparisons >= MIN_COMPARISONS_FOR_CONFIDENCE,
                    avgLatencyMs = if (st.latencySamples > 0) st.latencySumMs / st.latencySamples else null,
                    avgTokensPerSecond = if (st.tpsSamples > 0) (st.tpsSum / st.tpsSamples).toFloat() else null
                )
            }
            .sortedWith(
                compareByDescending<ArenaRankedModel> { it.hasEnoughData }
                    .thenByDescending { it.eloRating }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.comparisons }
                    .thenBy { it.displayName.lowercase() }
            )
    }

    private fun expectedScore(ratingA: Double, ratingB: Double): Double =
        1.0 / (1.0 + 10.0.pow((ratingB - ratingA) / 400.0))
}
