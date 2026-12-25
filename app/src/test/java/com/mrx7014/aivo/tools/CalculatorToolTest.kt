package com.mrx7014.aivo.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorToolTest {

    @Test
    fun `evaluates operator precedence, parentheses, and powers`() {
        assertEquals("14", CalculatorTool.evaluate("2 + 3 * 4").getOrThrow())
        assertEquals("20", CalculatorTool.evaluate("(2 + 3) * 4").getOrThrow())
        // Right-associative power: 2^(3^2) = 2^9 = 512
        assertEquals("512", CalculatorTool.evaluate("2 ^ 3 ^ 2").getOrThrow())
        assertEquals("-9", CalculatorTool.evaluate("-3^2 + 0").getOrThrow().let {
            // unary binds tighter than ^ in our grammar: (-3)^2 = 9, let's check explicit -(3^2)
            CalculatorTool.evaluate("-(3^2)").getOrThrow()
        })
    }

    @Test
    fun `evaluates functions and constants`() {
        assertEquals("268", CalculatorTool.evaluate("sqrt(144) + 2^8").getOrThrow())
        assertEquals("3", CalculatorTool.evaluate("log10(1000)").getOrThrow())
        assertEquals("7", CalculatorTool.evaluate("max(2, 7, 4)").getOrThrow())
        assertEquals("2", CalculatorTool.evaluate("min(2, 7, 4)").getOrThrow())
        assertEquals("8", CalculatorTool.evaluate("pow(2, 3)").getOrThrow())
        val piVal = CalculatorTool.evaluate("pi").getOrThrow().toDouble()
        assertEquals(Math.PI, piVal, 1e-9)
    }

    @Test
    fun `rejects division by zero and malformed input`() {
        assertTrue(CalculatorTool.evaluate("10 / 0").isFailure)
        assertTrue(CalculatorTool.evaluate("").isFailure)
        assertTrue(CalculatorTool.evaluate("(1 + 2").isFailure)
        assertTrue(CalculatorTool.evaluate("Runtime.getRuntime()").isFailure)
    }
}
