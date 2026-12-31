package com.mrx7014.aivo.ui.screens.arena

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArenaRankingEngineTest {

    private fun vote(
        roundKey: String,
        leftModel: String,
        rightModel: String,
        choice: ArenaVoteChoice,
        leftProvider: String = "openrouter",
        rightProvider: String = "openrouter",
        leftLatencyMs: Long = 1000L,
        rightLatencyMs: Long = 1000L,
        leftTps: Float = 40f,
        rightTps: Float = 40f,
        createdAt: Long = 1L
    ) = ArenaVoteRecord(
        roundKey = roundKey,
        leftProviderId = leftProvider,
        leftProviderName = leftProvider,
        leftModelId = leftModel,
        rightProviderId = rightProvider,
        rightProviderName = rightProvider,
        rightModelId = rightModel,
        choice = choice,
        leftLatencyMs = leftLatencyMs,
        rightLatencyMs = rightLatencyMs,
        leftTokensPerSecond = leftTps,
        rightTokensPerSecond = rightTps,
        createdAt = createdAt,
        updatedAt = createdAt
    )

    @Test
    fun ranksThreeModelsWithPairwiseEloAndConfidenceThreshold() {
        val votes = listOf(
            vote("r1", "model-a", "model-b", ArenaVoteChoice.LEFT, createdAt = 1L),
            vote("r2", "model-a", "model-c", ArenaVoteChoice.LEFT, createdAt = 2L),
            vote("r3", "model-a", "model-b", ArenaVoteChoice.LEFT, createdAt = 3L),
            vote("r4", "model-b", "model-c", ArenaVoteChoice.LEFT, createdAt = 4L),
            vote("r5", "model-b", "model-c", ArenaVoteChoice.TIE, createdAt = 5L),
            vote("r6", "model-b", "model-c", ArenaVoteChoice.LEFT, createdAt = 6L)
        )

        val ranking = ArenaRankingEngine.computeRanking(votes)
        assertEquals(3, ranking.size)
        assertEquals("model-a", ranking[0].key.modelId)
        assertEquals("model-b", ranking[1].key.modelId)
        assertEquals("model-c", ranking[2].key.modelId)

        assertTrue(ranking[0].eloRating > ranking[1].eloRating)
        assertTrue(ranking[1].eloRating > ranking[2].eloRating)
        assertEquals(3, ranking[0].wins)
        assertEquals(0, ranking[0].losses)
        assertTrue(ranking[0].hasEnoughData)
        assertEquals(1, ranking[1].ties)
        assertEquals(5, ranking[1].comparisons)
    }

    @Test
    fun bothBadNeverRaisesEitherModelRating() {
        val votes = listOf(
            vote("r1", "model-a", "model-b", ArenaVoteChoice.BOTH_BAD, createdAt = 1L)
        )
        val ranking = ArenaRankingEngine.computeRanking(votes)
        assertEquals(2, ranking.size)
        for (item in ranking) {
            assertTrue(
                "Both bad must never increase rating above 1500, got ${item.eloRating}",
                item.eloRating <= ArenaRankingEngine.INITIAL_RATING.toInt()
            )
            assertEquals(1, item.bothBadCount)
            assertEquals(1, item.comparisons)
            assertFalse("Single comparison should be marked not enough data", item.hasEnoughData)
        }
    }

    @Test
    fun speedIsKeptSeparateFromQualityElo() {
        val votes = listOf(
            // Slow model-a wins quality every time against much faster model-b
            vote("r1", "model-a", "model-b", ArenaVoteChoice.LEFT, leftLatencyMs = 5000L, rightLatencyMs = 200L, leftTps = 10f, rightTps = 120f, createdAt = 1L),
            vote("r2", "model-a", "model-b", ArenaVoteChoice.LEFT, leftLatencyMs = 4000L, rightLatencyMs = 250L, leftTps = 12f, rightTps = 110f, createdAt = 2L),
            vote("r3", "model-a", "model-b", ArenaVoteChoice.LEFT, leftLatencyMs = 4500L, rightLatencyMs = 300L, leftTps = 11f, rightTps = 100f, createdAt = 3L)
        )
        val ranking = ArenaRankingEngine.computeRanking(votes)
        assertEquals("model-a", ranking[0].key.modelId)
        assertTrue("Quality winner must rank #1 despite being slower", ranking[0].eloRating > ranking[1].eloRating)
        assertEquals(4500L, ranking[0].avgLatencyMs)
        assertEquals(250L, ranking[1].avgLatencyMs)
    }

    @Test
    fun keysModelsByProviderAndModelIdIndependently() {
        val votes = listOf(
            vote("r1", "llama-3", "llama-3", ArenaVoteChoice.LEFT, leftProvider = "groq", rightProvider = "openrouter", createdAt = 1L)
        )
        val ranking = ArenaRankingEngine.computeRanking(votes)
        assertEquals(2, ranking.size)
        assertEquals("groq", ranking[0].key.providerId)
        assertEquals("openrouter", ranking[1].key.providerId)
    }
}
