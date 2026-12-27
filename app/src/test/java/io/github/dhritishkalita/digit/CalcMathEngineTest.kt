package io.github.dhritishkalita.digit

import io.github.dhritishkalita.digit.engine.AngleUnit
import io.github.dhritishkalita.digit.engine.CalcMathEngine
import io.github.dhritishkalita.digit.engine.EvalOutcome
import io.github.dhritishkalita.digit.engine.MathErrorCode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.Locale

class CalcMathEngineTest {
    private val engine = CalcMathEngine()

    private fun evalOk(expr: String, unit: AngleUnit = AngleUnit.DEG, locale: Locale = Locale.US): EvalOutcome.Success {
        val out = engine.evaluate(expr, unit, locale)
        assertTrue(out is EvalOutcome.Success, "Expected Success for '$expr' got $out")
        return out as EvalOutcome.Success
    }

    private fun evalErr(expr: String): MathErrorCode {
        val out = engine.evaluate(expr, AngleUnit.DEG, Locale.US)
        assertTrue(out is EvalOutcome.Failure, "Expected Failure for '$expr' got $out")
        return (out as EvalOutcome.Failure).code
    }

    private fun assertNum(expected: String, expr: String, unit: AngleUnit = AngleUnit.DEG) {
        val res = evalOk(expr, unit)
        assertEquals(0, BigDecimal(expected).compareTo(res.value), "Expr '$expr': expected $expected, got ${res.value}")
    }

    private fun assertClose(expected: Double, expr: String, tol: Double = 1e-10, unit: AngleUnit = AngleUnit.DEG) {
        val res = evalOk(expr, unit)
        assertEquals(expected, res.value.toDouble(), tol, "Expr '$expr': expected ~$expected, got ${res.value}")
    }

    @Test fun basicAddition() = assertNum("5", "2+3")
    @Test fun basicSubtraction() = assertNum("-4", "3−7")
    @Test fun decimalPrecisionNoFloatDrift() = assertNum("0.3", "0.1+0.2")
    @Test fun operatorPrecedence() = assertNum("14", "2+3×4")
    @Test fun nestedParentheses() = assertNum("20", "((2+3)×(1+3))")
    @Test fun autoCloseOpenParens() = assertNum("10", "2×(2+3")
    @Test fun implicitMultiplyBeforeParen() = assertNum("14", "2(3+4)")
    @Test fun implicitMultiplyBetweenParens() = assertNum("21", "(1+2)(3+4)")
    @Test fun implicitMultiplyWithPi() = assertClose(2.0 * Math.PI, "2π")
    @Test fun implicitMultiplyWithSqrt() = assertNum("6", "3√4")
    @Test fun signedPowerNegativeBaseUnwrapped() = assertNum("-4", "-2^2")
    @Test fun signedPowerParenthesized() = assertNum("4", "(-2)^2")
    @Test fun negativeExponent() = assertNum("0.125", "2^-3")
    @Test fun rightAssociativePower() = assertNum("512", "2^3^2")
    @Test fun zeroToZeroIsOne() = assertNum("1", "0^0")
    @Test fun percentAddContextual() = assertNum("110", "100+10%")
    @Test fun percentReferenceExample() = assertClose(5.6, "5+12%")
    @Test fun percentSubContextual() = assertNum("150", "200−25%")
    @Test fun percentMultiplyContextual() = assertNum("100", "200×50%")
    @Test fun percentStandalone() = assertNum("0.5", "50%")
    @Test fun percentChainedAdd() = assertNum("121", "100+10%+10%")
    @Test fun percentInsideParens() = assertNum("100.5", "100+(50%)")

    @Test fun trigDegreesExact() {
        assertNum("0", "sin(0)", AngleUnit.DEG)
        assertNum("1", "sin(90)", AngleUnit.DEG)
        assertNum("0", "cos(90)", AngleUnit.DEG)
        assertNum("1", "cos(0)", AngleUnit.DEG)
        assertClose(0.5, "sin(30)", unit = AngleUnit.DEG)
        assertClose(1.0, "tan(45)", unit = AngleUnit.DEG)
    }

    @Test fun trigRadians() {
        assertClose(0.0, "sin(π)", unit = AngleUnit.RAD)
        assertClose(-1.0, "cos(π)", unit = AngleUnit.RAD)
    }

    @Test fun logAndLnAndExp() {
        assertClose(0.0, "ln(1)")
        assertClose(1.0, "ln(e)")
        assertClose(1.0, "log(10)")
        assertClose(3.0, "log(1000)")
        assertClose(Math.log(100.0), "ln(100)")
        assertClose(Math.pow(2.5, 1.5), "2.5^1.5")
        assertClose(5.0, "√25")
    }

    @Test fun factorialExactAndErrors() {
        assertNum("1", "0!")
        assertNum("120", "5!")
        assertEquals(MathErrorCode.DOMAIN_ERROR, evalErr("(-1)!"))
        assertEquals(MathErrorCode.DOMAIN_ERROR, evalErr("2.5!"))
    }

    @Test fun divideByZeroAndDomainErrors() {
        assertEquals(MathErrorCode.DIVIDE_BY_ZERO, evalErr("10÷0"))
        assertEquals(MathErrorCode.DOMAIN_ERROR, evalErr("√(-4)"))
        assertEquals(MathErrorCode.DOMAIN_ERROR, evalErr("ln(0)"))
        assertEquals(MathErrorCode.DOMAIN_ERROR, evalErr("tan(90)"))
    }

    @Test fun showcaseLimitFlag() {
        val out = evalOk("999999999999999+1")
        assertTrue(out.exceedsShowcaseLimit)
        assertEquals("TOO BIG!", out.compactFormatted)
    }

    @Test fun normalNumberFormatted() {
        val out = evalOk("123456")
        assertFalse(out.exceedsShowcaseLimit)
        assertEquals("123,456", out.compactFormatted)
    }

    @Test fun scientificNotation() = assertTrue(evalOk("10^15").formatted.contains("E"))

    @Test fun germanLocaleParsingAndFormatting() {
        val out = evalOk("1.000,5+2,25", locale = Locale.GERMANY)
        assertEquals(0, BigDecimal("1002.75").compareTo(out.value))
        assertEquals("1.002,75", out.formatted)
    }

    @Test fun smartParenSelection() {
        assertEquals('(', engine.smartParen("", 0))
        assertEquals('(', engine.smartParen("2+", 2))
        assertEquals(')', engine.smartParen("(2+3", 4))
        assertEquals('(', engine.smartParen("(2+3)", 5))
    }

    @Test fun emptyExpression() = assertEquals(EvalOutcome.Empty, engine.evaluate("   "))

    @Test fun toybox500Trigger() {
        assertTrue(engine.isToyboxUnlockTrigger("250×2", evalOk("250×2")))
        assertTrue(engine.isToyboxUnlockTrigger("500", evalOk("500")))
        assertFalse(engine.isToyboxUnlockTrigger("499", evalOk("499")))
    }

    @Test fun chainedOperationsWithNegation() = assertNum("15", "3×(−5)×(−1)")
    @Test fun absFunction() = assertNum("42", "abs(-42)")
    @Test fun overflowGuard() = assertEquals(MathErrorCode.OVERFLOW, evalErr("10^50000"))
    @Test fun doubleDecimalIsSyntaxError() = assertEquals(MathErrorCode.SYNTAX_ERROR, evalErr("1.2.3"))
    @Test fun scientificCarryRounding() {
        val out = evalOk("9.9999999E12")
        assertEquals("1E13", out.formatted)
    }
}
