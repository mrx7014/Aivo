package com.mrx7014.aivo.tools

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Safe recursive-descent mathematical expression evaluator (no eval/script engine).
 */
object CalculatorTool {
    private const val MAX_EXPR_LENGTH = 512
    private const val MAX_DEPTH = 64

    fun evaluate(expression: String): Result<String> {
        val clean = expression.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Expression is empty"))
        if (clean.length > MAX_EXPR_LENGTH) {
            return Result.failure(IllegalArgumentException("Expression exceeds $MAX_EXPR_LENGTH characters"))
        }
        return runCatching {
            val parser = Parser(clean)
            val value = parser.parseExpression(0)
            parser.expectEnd()
            if (value.isNaN() || value.isInfinite()) {
                throw ArithmeticException("Result is undefined ($value)")
            }
            formatResult(value)
        }
    }

    private fun formatResult(value: Double): String {
        val normalized = if (value == -0.0) 0.0 else value
        val bd = BigDecimal.valueOf(normalized).stripTrailingZeros()
        return if (bd.scale() <= 0) bd.toPlainString() else bd.toPlainString()
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parseExpression(depth: Int): Double {
            checkDepth(depth)
            var left = parseTerm(depth + 1)
            while (true) {
                skipSpaces()
                left = when {
                    match('+') -> left + parseTerm(depth + 1)
                    match('-') -> left - parseTerm(depth + 1)
                    else -> return left
                }
            }
        }

        private fun parseTerm(depth: Int): Double {
            checkDepth(depth)
            var left = parsePower(depth + 1)
            while (true) {
                skipSpaces()
                left = when {
                    match('*') -> left * parsePower(depth + 1)
                    match('/') -> {
                        val right = parsePower(depth + 1)
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left / right
                    }
                    match('%') -> {
                        val right = parsePower(depth + 1)
                        if (right == 0.0) throw ArithmeticException("Modulo by zero")
                        left % right
                    }
                    else -> return left
                }
            }
        }

        private fun parsePower(depth: Int): Double {
            checkDepth(depth)
            val base = parseUnary(depth + 1)
            skipSpaces()
            return if (match('^')) {
                val exponent = parsePower(depth + 1)
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parseUnary(depth: Int): Double {
            checkDepth(depth)
            skipSpaces()
            return when {
                match('+') -> parseUnary(depth + 1)
                match('-') -> -parseUnary(depth + 1)
                else -> parsePrimary(depth + 1)
            }
        }

        private fun parsePrimary(depth: Int): Double {
            checkDepth(depth)
            skipSpaces()
            if (match('(')) {
                val inner = parseExpression(depth + 1)
                skipSpaces()
                if (!match(')')) throw IllegalArgumentException("Missing closing parenthesis at $pos")
                return inner
            }

            if (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                return parseNumber()
            }

            if (pos < input.length && input[pos].isLetter()) {
                val ident = parseIdentifier().lowercase()
                skipSpaces()
                if (match('(')) {
                    val args = mutableListOf<Double>()
                    skipSpaces()
                    if (!match(')')) {
                        while (true) {
                            args.add(parseExpression(depth + 1))
                            skipSpaces()
                            if (match(')')) break
                            if (!match(',')) throw IllegalArgumentException("Expected ',' or ')' at $pos")
                        }
                    }
                    return evalFunction(ident, args)
                }
                return when (ident) {
                    "pi" -> Math.PI
                    "e" -> Math.E
                    else -> throw IllegalArgumentException("Unknown identifier: $ident")
                }
            }

            throw IllegalArgumentException("Unexpected token at position $pos")
        }

        private fun evalFunction(name: String, args: List<Double>): Double {
            fun requireArgs(count: Int) {
                if (args.size != count) {
                    throw IllegalArgumentException("$name expects $count argument(s), got ${args.size}")
                }
            }
            return when (name) {
                "sqrt" -> { requireArgs(1); sqrt(args[0]) }
                "abs" -> { requireArgs(1); abs(args[0]) }
                "sin" -> { requireArgs(1); sin(args[0]) }
                "cos" -> { requireArgs(1); cos(args[0]) }
                "tan" -> { requireArgs(1); tan(args[0]) }
                "asin" -> { requireArgs(1); asin(args[0]) }
                "acos" -> { requireArgs(1); acos(args[0]) }
                "atan" -> { requireArgs(1); atan(args[0]) }
                "ln" -> { requireArgs(1); ln(args[0]) }
                "log", "log10" -> { requireArgs(1); log10(args[0]) }
                "exp" -> { requireArgs(1); exp(args[0]) }
                "floor" -> { requireArgs(1); floor(args[0]) }
                "ceil" -> { requireArgs(1); ceil(args[0]) }
                "round" -> { requireArgs(1); round(args[0]) }
                "pow" -> { requireArgs(2); args[0].pow(args[1]) }
                "min" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("min expects at least 1 argument")
                    args.reduce { acc, v -> min(acc, v) }
                }
                "max" -> {
                    if (args.isEmpty()) throw IllegalArgumentException("max expects at least 1 argument")
                    args.reduce { acc, v -> max(acc, v) }
                }
                else -> throw IllegalArgumentException("Unknown function: $name")
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            var hasDot = false
            while (pos < input.length) {
                val c = input[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                val expStart = pos
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                val digitsStart = pos
                while (pos < input.length && input[pos].isDigit()) pos++
                if (pos == digitsStart) pos = expStart
            }
            val token = input.substring(start, pos)
            return token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number: $token")
        }

        private fun parseIdentifier(): String {
            val start = pos
            while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) {
                pos++
            }
            return input.substring(start, pos)
        }

        private fun skipSpaces() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun match(expected: Char): Boolean {
            if (pos < input.length && input[pos] == expected) {
                pos++
                return true
            }
            return false
        }

        private fun checkDepth(depth: Int) {
            if (depth > MAX_DEPTH) throw IllegalArgumentException("Expression nesting too deep")
        }

        fun expectEnd() {
            skipSpaces()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected trailing character '${input[pos]}' at position $pos")
            }
        }
    }
}
