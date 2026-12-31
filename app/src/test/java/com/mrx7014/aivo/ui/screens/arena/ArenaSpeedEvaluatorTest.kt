package com.mrx7014.aivo.ui.screens.arena

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArenaSpeedEvaluatorTest {

    @Test
    fun `declares overall winner when one model wins both response time and tokens per second`() {
        val left = ArenaSideState(content = "Hello", latencyMs = 1200L, tokensPerSecond = 85f)
        val right = ArenaSideState(content = "World", latencyMs = 3000L, tokensPerSecond = 34f)

        val verdict = ArenaSpeedEvaluator.evaluate(left, right, isRunning = false)
        assertEquals(ArenaSide.LEFT, verdict.overallWinner)
        assertEquals(ArenaSide.LEFT, verdict.fastestReplySide)
        assertEquals(ArenaSide.LEFT, verdict.highestSpeedSide)
        assertEquals("2.5×", ArenaSpeedEvaluator.formatRatio(verdict.timeMarginRatio))
    }

    @Test
    fun `assigns split badges with no overall winner when models split time and speed`() {
        val left = ArenaSideState(content = "Short fast", latencyMs = 1000L, tokensPerSecond = 40f)
        val right = ArenaSideState(content = "Longer high throughput", latencyMs = 2200L, tokensPerSecond = 95f)

        val verdict = ArenaSpeedEvaluator.evaluate(left, right, isRunning = false)
        assertNull(verdict.overallWinner)
        assertEquals(ArenaSide.LEFT, verdict.fastestReplySide)
        assertEquals(ArenaSide.RIGHT, verdict.highestSpeedSide)
    }

    @Test
    fun `returns empty verdict when running or either side errored`() {
        val ok = ArenaSideState(content = "Valid", latencyMs = 1000L, tokensPerSecond = 50f)
        val failed = ArenaSideState(content = "Timeout", latencyMs = 500L, tokensPerSecond = null, isError = true)

        assertNull(ArenaSpeedEvaluator.evaluate(ok, failed, isRunning = false).overallWinner)
        assertNull(ArenaSpeedEvaluator.evaluate(ok, ok, isRunning = true).overallWinner)
    }
}
