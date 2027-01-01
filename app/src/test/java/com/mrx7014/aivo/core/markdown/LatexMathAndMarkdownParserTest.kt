package com.mrx7014.aivo.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LatexMathAndMarkdownParserTest {

    @Test
    fun parsesInlineDollarAndParenMath() {
        val spansDollar = MarkdownParser.parseInline("Energy is \$E = mc^2\$ in physics.")
        assertTrue(spansDollar.any { it is InlineSpan.Math && it.latex == "E = mc^2" })

        val spansParen = MarkdownParser.parseInline("Euler: \\(e^{i\\pi} + 1 = 0\\).")
        assertTrue(spansParen.any { it is InlineSpan.Math && it.latex == "e^{i\\pi} + 1 = 0" })
    }

    @Test
    fun parsesDisplayBlockMathDollarAndBracket() {
        val md = """
            Intro paragraph.

            $$
            \frac{-b \pm \sqrt{b^2 - 4ac}}{2a}
            $$

            \[
            \sum_{i=1}^{n} i = \frac{n(n+1)}{2}
            \]
        """.trimIndent()

        val blocks = MarkdownParser.parse(md)
        val mathBlocks = blocks.filterIsInstance<MarkdownBlock.MathBlock>()
        assertEquals(2, mathBlocks.size)
        assertTrue(mathBlocks[0].latex.contains("\\frac"))
        assertTrue(mathBlocks[1].latex.contains("\\sum"))
    }

    @Test
    fun doesNotTreatPricesAsMath() {
        val cases = listOf(
            "This costs \$5.",
            "Budget is \$5 and \$10 for snacks.",
            "Price range: \$5-\$10 per user.",
            "Discount from \$100 to \$49.99 today.",
            "Options: \$5/\$10/\$20.",
            "Total is \$5.00 (was \$8.50)."
        )
        for (text in cases) {
            val spans = MarkdownParser.parseInline(text)
            assertFalse("Price text should not produce InlineSpan.Math: $text -> $spans", spans.any { it is InlineSpan.Math })
        }
    }

    @Test
    fun doesNotTreatShellVariablesInCodeAsMath() {
        val inlineCode = MarkdownParser.parseInline("Run `echo \$HOME and \$1` in bash.")
        assertFalse(inlineCode.any { it is InlineSpan.Math })
        assertTrue(inlineCode.any { it is InlineSpan.Code && it.code == "echo \$HOME and \$1" })

        val fenced = """
            ```bash
            echo ${'$'}HOME
            echo ${'$'}${'$'}
            ```
        """.trimIndent()
        val blocks = MarkdownParser.parse(fenced)
        assertEquals(1, blocks.size)
        assertTrue(blocks[0] is MarkdownBlock.CodeBlock)

        val proseShellPath = MarkdownParser.parseInline("Path \$HOME/\$USER/bin is used.")
        assertFalse(proseShellPath.any { it is InlineSpan.Math })
    }

    @Test
    fun preservesUnderscoresInsideInlineMathWithoutTriggeringItalics() {
        val spans = MarkdownParser.parseInline("Compute \$x_1 + x_2\$ now.")
        assertTrue(spans.any { it is InlineSpan.Math && it.latex == "x_1 + x_2" })
        assertFalse(spans.any { it is InlineSpan.Italic })
    }

    @Test
    fun parsesComplexLatexStructuresOffline() {
        val validFormulas = listOf(
            "\\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}",
            "\\sqrt[3]{x + y}",
            "\\sum_{k=1}^{n} k^2 = \\frac{n(n+1)(2n+1)}{6}",
            "\\int_0^\\infty e^{-x^2} dx = \\frac{\\sqrt{\\pi}}{2}",
            "\\begin{pmatrix} 1 & 2 \\\\ 3 & 4 \\end{pmatrix}",
            "f(x) = \\begin{cases} x^2 & x \\ge 0 \\\\ -x & x < 0 \\end{cases}",
            "\\left( \\frac{a}{b} \\right)^n",
            "\\vec{F} = m \\cdot \\vec{a}, \\quad \\alpha, \\beta \\in \\mathbb{R}"
        )
        for (formula in validFormulas) {
            val result = LatexMathParser.parse(formula)
            assertTrue("Expected Success for $formula but got $result", result is MathParseResult.Success)
            assertNotNull("Expected inline formatting for $formula", LatexMathParser.formatInline(formula))
        }
    }

    @Test
    fun failsCleanlyOnMalformedLatexSoUiShowsRawText() {
        val invalidFormulas = listOf(
            "",
            "\\frac{a}",
            "\\frac{a}{b",
            "x^",
            "\\left( a + b",
            "\\begin{pmatrix} 1 & 2 \\end{bmatrix}",
            "\\begin{pmatrix} 1 & 2",
            "\\unknowncommand{x}"
        )
        for (formula in invalidFormulas) {
            val result = LatexMathParser.parse(formula)
            assertTrue("Expected Failure for malformed '$formula' but got $result", result is MathParseResult.Failure)
            assertNull("Expected null inline runs for malformed '$formula'", LatexMathParser.formatInline(formula))
        }
    }
}
