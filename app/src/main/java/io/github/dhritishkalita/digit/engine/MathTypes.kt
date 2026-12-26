package io.github.dhritishkalita.digit.engine

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object CalcPrecision {
    val PUBLIC_CONTEXT: MathContext = MathContext(34, RoundingMode.HALF_UP)
    val WORK_CONTEXT: MathContext = MathContext(44, RoundingMode.HALF_UP)
    val DISPLAY_CONTEXT: MathContext = MathContext(16, RoundingMode.HALF_UP)
    val MAX_DISPLAY_ABS: BigDecimal = BigDecimal("999999999999999")
    const val MAX_FACTORIAL = 1000
}

enum class AngleUnit {
    DEG,
    RAD;

    fun toggled(): AngleUnit = if (this == DEG) RAD else DEG
}

enum class MathErrorCode {
    DIVIDE_BY_ZERO,
    DOMAIN_ERROR,
    OVERFLOW,
    SYNTAX_ERROR
}

sealed interface CalcToken {
    data class NumberToken(val value: BigDecimal, val raw: String) : CalcToken
    data class ConstantToken(val name: String) : CalcToken
    data class OperatorToken(val op: Char) : CalcToken
    data class FunctionToken(val name: String) : CalcToken
    data object PercentToken : CalcToken
    data object FactorialToken : CalcToken
    data object LParen : CalcToken
    data object RParen : CalcToken
}

@Immutable
sealed interface EvalOutcome {
    @Immutable
    data class Success(
        val value: BigDecimal,
        val formatted: String,
        val compactFormatted: String,
        val exceedsShowcaseLimit: Boolean = false
    ) : EvalOutcome

    @Immutable
    data class Failure(
        val code: MathErrorCode,
        val message: String
    ) : EvalOutcome

    @Immutable
    data object Empty : EvalOutcome
}
