package io.github.dhritishkalita.digit.engine

import java.math.BigDecimal
import java.util.Locale

class CalcMathEngine {
    fun evaluate(
        expression: String,
        angleUnit: AngleUnit = AngleUnit.DEG,
        locale: Locale = Locale.getDefault()
    ): EvalOutcome {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalOutcome.Empty

        val tokens = try {
            CalcTokenizer.tokenize(trimmed, locale)
        } catch (e: CalcMathException) {
            return EvalOutcome.Failure(e.code, e.message ?: "Syntax error")
        }
        if (tokens.isEmpty()) return EvalOutcome.Empty

        return try {
            val parser = RecursiveParser(autoCloseParens(tokens), angleUnit)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalOutcome.Failure(MathErrorCode.SYNTAX_ERROR, "Unexpected trailing input")
            }
            val normalized = BigDecimalMath.normalizeZero(result).round(CalcPrecision.PUBLIC_CONTEXT)
            val exceeds = normalized.abs() > CalcPrecision.MAX_DISPLAY_ABS
            EvalOutcome.Success(
                value = normalized,
                formatted = CalcNumberFormatter.format(normalized, locale),
                compactFormatted = CalcNumberFormatter.formatFor3D(normalized),
                exceedsShowcaseLimit = exceeds
            )
        } catch (e: CalcMathException) {
            EvalOutcome.Failure(e.code, e.message ?: "Math error")
        } catch (_: ArithmeticException) {
            EvalOutcome.Failure(MathErrorCode.OVERFLOW, "Number too large")
        }
    }

    fun smartParen(expression: String, cursor: Int): Char {
        val prefix = expression.substring(0, cursor.coerceIn(0, expression.length))
        val open = prefix.count { it == '(' } - prefix.count { it == ')' }
        val prev = prefix.lastOrNull { !it.isWhitespace() }
        val canClose = open > 0 && prev != null && (
            prev.isDigit() || prev == ')' || prev == '!' || prev == '%' || prev == 'π' || prev == 'e'
        )
        return if (canClose) ')' else '('
    }

    /** Secret unlock trigger: evaluate 500 to unlock the Toybox style! */
    fun isToyboxUnlockTrigger(expression: String, outcome: EvalOutcome): Boolean {
        val compact = expression.replace(" ", "").replace(",", "")
        if (compact == "500") return true
        return outcome is EvalOutcome.Success && outcome.value.compareTo(BigDecimal.valueOf(500)) == 0
    }

    private fun autoCloseParens(tokens: List<CalcToken>): List<CalcToken> {
        var open = 0
        for (t in tokens) {
            when (t) {
                CalcToken.LParen -> open++
                CalcToken.RParen -> if (open > 0) open--
                else -> {}
            }
        }
        if (open == 0) return tokens
        return ArrayList<CalcToken>(tokens.size + open).apply {
            addAll(tokens)
            repeat(open) { add(CalcToken.RParen) }
        }
    }

    private class RecursiveParser(
        private val tokens: List<CalcToken>,
        private val angleUnit: AngleUnit
    ) {
        private val mc = CalcPrecision.WORK_CONTEXT
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): CalcToken? = tokens.getOrNull(pos)
        private fun advance(): CalcToken = tokens[pos++]

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                val opToken = peek() as? CalcToken.OperatorToken ?: break
                if (opToken.op != '+' && opToken.op != '-') break
                advance()
                val rightInfo = parseTermWithPercentFlag()
                val rhs = if (rightInfo.isDirectPercent) left.multiply(rightInfo.value, mc) else rightInfo.value
                left = if (opToken.op == '+') left.add(rhs, mc) else left.subtract(rhs, mc)
            }
            return left
        }

        private data class TermResult(val value: BigDecimal, val isDirectPercent: Boolean)
        private fun parseTerm(): BigDecimal = parseTermWithPercentFlag().value

        private fun parseTermWithPercentFlag(): TermResult {
            var (left, isPercent) = parsePowerWithPercentFlag()
            while (true) {
                val next = peek()
                when {
                    next is CalcToken.OperatorToken && (next.op == '*' || next.op == '/') -> {
                        advance()
                        val right = parsePowerWithPercentFlag().value
                        left = if (next.op == '*') {
                            left.multiply(right, mc)
                        } else {
                            if (right.compareTo(BigDecimal.ZERO) == 0) {
                                throw CalcMathException(MathErrorCode.DIVIDE_BY_ZERO, "Division by zero")
                            }
                            left.divide(right, mc)
                        }
                        isPercent = false
                    }
                    next is CalcToken.LParen || next is CalcToken.FunctionToken ||
                        next is CalcToken.ConstantToken || next is CalcToken.NumberToken -> {
                        left = left.multiply(parsePowerWithPercentFlag().value, mc)
                        isPercent = false
                    }
                    else -> break
                }
            }
            return TermResult(left, isPercent)
        }

        private fun parsePowerWithPercentFlag(): TermResult {
            val opToken = peek() as? CalcToken.OperatorToken
            if (opToken != null && (opToken.op == '+' || opToken.op == '-')) {
                advance()
                val inner = parsePowerWithPercentFlag()
                return TermResult(if (opToken.op == '-') inner.value.negate() else inner.value, inner.isDirectPercent)
            }
            val base = parsePostfix()
            val next = peek() as? CalcToken.OperatorToken
            if (next != null && next.op == '^') {
                advance()
                return TermResult(BigDecimalMath.pow(base.value, parsePowerWithPercentFlag().value), false)
            }
            return base
        }

        private fun parsePostfix(): TermResult {
            var value = parsePrimary()
            var directPercent = false
            while (true) {
                when (peek()) {
                    CalcToken.PercentToken -> {
                        advance()
                        value = value.divide(BigDecimal.valueOf(100), mc)
                        directPercent = true
                    }
                    CalcToken.FactorialToken -> {
                        advance()
                        value = BigDecimalMath.factorial(value)
                        directPercent = false
                    }
                    else -> break
                }
            }
            return TermResult(value, directPercent)
        }

        private fun parsePrimary(): BigDecimal {
            val token = peek() ?: throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Incomplete expression")
            return when (token) {
                is CalcToken.NumberToken -> { advance(); token.value }
                is CalcToken.ConstantToken -> {
                    advance()
                    if (token.name == "pi") BigDecimalMath.PI else BigDecimalMath.E
                }
                is CalcToken.FunctionToken -> {
                    advance()
                    val arg = if (peek() == CalcToken.LParen) {
                        advance()
                        val inside = parseExpression()
                        if (peek() == CalcToken.RParen) advance()
                        inside
                    } else parsePowerWithPercentFlag().value
                    when (token.name) {
                        "sin" -> BigDecimalMath.sin(arg, angleUnit)
                        "cos" -> BigDecimalMath.cos(arg, angleUnit)
                        "tan" -> BigDecimalMath.tan(arg, angleUnit)
                        "ln" -> BigDecimalMath.ln(arg)
                        "log" -> BigDecimalMath.log10(arg)
                        "sqrt" -> BigDecimalMath.sqrt(arg)
                        "abs" -> arg.abs()
                        else -> throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Unknown function")
                    }
                }
                CalcToken.LParen -> {
                    advance()
                    val v = parseExpression()
                    if (peek() == CalcToken.RParen) advance()
                    v
                }
                else -> throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Unexpected token")
            }
        }
    }
}
