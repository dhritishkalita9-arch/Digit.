package io.github.dhritishkalita.digit.engine

import java.math.BigDecimal
import java.math.MathContext

object BigDecimalMath {
    private val MC: MathContext = CalcPrecision.WORK_CONTEXT
    private val TWO = BigDecimal.valueOf(2)
    private val ZERO = BigDecimal.ZERO
    private val ONE = BigDecimal.ONE
    private val ONE_EIGHTY = BigDecimal.valueOf(180)
    private val EPS = BigDecimal("1E-42")
    private val MAX_EXP_ABS = BigDecimal("10000")
    private val LOG_TEN_CACHE: BigDecimal by lazy { lnNoShift(BigDecimal.TEN) }

    val PI: BigDecimal = BigDecimal(
        "3.14159265358979323846264338327950288419716939937510"
    ).round(MC)
    val TWO_PI: BigDecimal = PI.multiply(TWO, MC)
    val HALF_PI: BigDecimal = PI.divide(TWO, MC)
    val E: BigDecimal = BigDecimal(
        "2.71828182845904523536028747135266249775724709369995"
    ).round(MC)

    fun normalizeZero(x: BigDecimal): BigDecimal {
        if (x.compareTo(ZERO) == 0) return ZERO
        return if (x.abs() < BigDecimal("1E-32")) ZERO else x
    }

    fun toRadians(x: BigDecimal, unit: AngleUnit): BigDecimal =
        if (unit == AngleUnit.RAD) x else x.multiply(PI, MC).divide(ONE_EIGHTY, MC)

    fun sin(x: BigDecimal, unit: AngleUnit): BigDecimal {
        if (unit == AngleUnit.DEG) {
            val deg = reduceDegrees(x)
            when {
                deg.compareTo(ZERO) == 0 || deg.compareTo(ONE_EIGHTY) == 0 -> return ZERO
                deg.compareTo(BigDecimal.valueOf(90)) == 0 -> return ONE
                deg.compareTo(BigDecimal.valueOf(270)) == 0 -> return ONE.negate()
            }
            return normalizeZero(sinRadians(toRadians(deg, AngleUnit.DEG)))
        }
        return normalizeZero(sinRadians(x))
    }

    fun cos(x: BigDecimal, unit: AngleUnit): BigDecimal {
        if (unit == AngleUnit.DEG) {
            val deg = reduceDegrees(x)
            when {
                deg.compareTo(ZERO) == 0 -> return ONE
                deg.compareTo(BigDecimal.valueOf(90)) == 0 ||
                    deg.compareTo(BigDecimal.valueOf(270)) == 0 -> return ZERO
                deg.compareTo(ONE_EIGHTY) == 0 -> return ONE.negate()
            }
            return normalizeZero(cosRadians(toRadians(deg, AngleUnit.DEG)))
        }
        return normalizeZero(cosRadians(x))
    }

    fun tan(x: BigDecimal, unit: AngleUnit): BigDecimal {
        val c = cos(x, unit)
        if (c.compareTo(ZERO) == 0) {
            throw CalcMathException(MathErrorCode.DOMAIN_ERROR, "Undefined tangent")
        }
        return normalizeZero(sin(x, unit).divide(c, MC))
    }

    private fun reduceDegrees(deg: BigDecimal): BigDecimal {
        val mod = deg.remainder(BigDecimal.valueOf(360), MC)
        return if (mod < ZERO) mod.add(BigDecimal.valueOf(360), MC) else mod
    }

    private fun reduceRadians(rad: BigDecimal): BigDecimal {
        var r = rad.remainder(TWO_PI, MC)
        if (r > PI) r = r.subtract(TWO_PI, MC)
        if (r < PI.negate()) r = r.add(TWO_PI, MC)
        return r
    }

    private fun sinRadians(rad: BigDecimal): BigDecimal {
        var x = reduceRadians(rad)
        var sign = 1
        if (x < ZERO) { x = x.negate(); sign = -1 }
        if (x > HALF_PI) x = PI.subtract(x, MC)
        val value = if (x > HALF_PI.divide(TWO, MC)) cosTaylor(HALF_PI.subtract(x, MC)) else sinTaylor(x)
        return if (sign < 0) value.negate() else value
    }

    private fun cosRadians(rad: BigDecimal): BigDecimal {
        var x = reduceRadians(rad).abs()
        var sign = 1
        if (x > HALF_PI) { x = PI.subtract(x, MC); sign = -1 }
        val value = if (x > HALF_PI.divide(TWO, MC)) sinTaylor(HALF_PI.subtract(x, MC)) else cosTaylor(x)
        return if (sign < 0) value.negate() else value
    }

    private fun sinTaylor(x: BigDecimal): BigDecimal {
        val x2 = x.multiply(x, MC)
        var term = x
        var sum = term
        var n = 1
        while (n < 120) {
            val denom = BigDecimal.valueOf((2L * n) * (2L * n + 1L))
            term = term.multiply(x2, MC).negate().divide(denom, MC)
            if (term.abs() < EPS) break
            sum = sum.add(term, MC)
            n++
        }
        return sum
    }

    private fun cosTaylor(x: BigDecimal): BigDecimal {
        val x2 = x.multiply(x, MC)
        var term = ONE
        var sum = term
        var n = 1
        while (n < 120) {
            val denom = BigDecimal.valueOf((2L * n - 1L) * (2L * n))
            term = term.multiply(x2, MC).negate().divide(denom, MC)
            if (term.abs() < EPS) break
            sum = sum.add(term, MC)
            n++
        }
        return sum
    }

    fun sqrt(x: BigDecimal): BigDecimal {
        if (x < ZERO) throw CalcMathException(MathErrorCode.DOMAIN_ERROR, "Negative root")
        if (x.compareTo(ZERO) == 0) return ZERO
        var g = BigDecimal.valueOf(kotlin.math.sqrt(x.toDouble().coerceAtLeast(Double.MIN_VALUE)))
        if (!g.toDouble().isFinite() || g.compareTo(ZERO) == 0) {
            g = ONE.scaleByPowerOfTen((x.precision() - x.scale()) / 2)
        }
        repeat(16) {
            val next = g.add(x.divide(g, MC), MC).divide(TWO, MC)
            if (next.subtract(g, MC).abs() <= EPS.multiply(g.abs().max(ONE), MC)) return next
            g = next
        }
        return g
    }

    fun ln(x: BigDecimal): BigDecimal {
        if (x <= ZERO) throw CalcMathException(MathErrorCode.DOMAIN_ERROR, "Undefined logarithm")
        if (x.compareTo(ONE) == 0) return ZERO
        val shift10 = x.precision() - x.scale() - 1
        val scaled = if (shift10 != 0) x.scaleByPowerOfTen(-shift10) else x
        var result = lnNoShift(scaled)
        if (shift10 != 0) {
            result = result.add(LOG_TEN_CACHE.multiply(BigDecimal.valueOf(shift10.toLong()), MC), MC)
        }
        return result
    }

    private fun lnNoShift(x: BigDecimal): BigDecimal {
        var value = x
        var rootCount = 0
        while (value > BigDecimal("1.4") || value < BigDecimal("0.7")) {
            value = sqrt(value)
            rootCount++
        }
        val t = value.subtract(ONE, MC).divide(value.add(ONE, MC), MC)
        val t2 = t.multiply(t, MC)
        var term = t
        var sum = t
        var k = 1
        while (k < 200) {
            term = term.multiply(t2, MC)
            val contrib = term.divide(BigDecimal.valueOf(2L * k + 1L), MC)
            if (contrib.abs() < EPS) break
            sum = sum.add(contrib, MC)
            k++
        }
        var result = sum.multiply(TWO, MC)
        if (rootCount > 0) result = result.multiply(BigDecimal.valueOf(1L shl rootCount), MC)
        return result
    }

    fun log10(x: BigDecimal): BigDecimal = ln(x).divide(LOG_TEN_CACHE, MC)

    fun exp(x: BigDecimal): BigDecimal {
        if (x.abs() > MAX_EXP_ABS) throw CalcMathException(MathErrorCode.OVERFLOW, "Number too large")
        if (x.compareTo(ZERO) == 0) return ONE
        var r = x
        var halvings = 0
        while (r.abs() > BigDecimal("0.5")) {
            r = r.divide(TWO, MC)
            halvings++
        }
        var term = ONE
        var sum = ONE
        var n = 1
        while (n < 160) {
            term = term.multiply(r, MC).divide(BigDecimal.valueOf(n.toLong()), MC)
            if (term.abs() < EPS) break
            sum = sum.add(term, MC)
            n++
        }
        repeat(halvings) { sum = sum.multiply(sum, MC) }
        return sum
    }

    fun pow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
        if (exponent.compareTo(ZERO) == 0) return ONE
        if (base.compareTo(ZERO) == 0) {
            if (exponent < ZERO) throw CalcMathException(MathErrorCode.DIVIDE_BY_ZERO, "Division by zero")
            return ZERO
        }
        if (base.compareTo(ONE) == 0) return ONE
        if (isExactInteger(exponent)) {
            val expInt = try {
                exponent.toBigIntegerExact()
            } catch (_: ArithmeticException) {
                throw CalcMathException(MathErrorCode.OVERFLOW, "Exponent too large")
            }
            if (expInt.abs() > java.math.BigInteger.valueOf(10000L)) {
                throw CalcMathException(MathErrorCode.OVERFLOW, "Exponent too large")
            }
            val pos = try {
                powInt(base, expInt.abs().toInt())
            } catch (_: ArithmeticException) {
                throw CalcMathException(MathErrorCode.OVERFLOW, "Number too large")
            }
            return if (expInt.signum() < 0) ONE.divide(pos, MC) else pos
        }
        if (base < ZERO) throw CalcMathException(MathErrorCode.DOMAIN_ERROR, "Complex result")
        return exp(exponent.multiply(ln(base), MC))
    }

    private fun powInt(base: BigDecimal, n: Int): BigDecimal {
        var result = ONE
        var b = base
        var e = n
        while (e > 0) {
            if ((e and 1) == 1) result = result.multiply(b, MC)
            e = e ushr 1
            if (e > 0) b = b.multiply(b, MC)
        }
        return result
    }

    fun factorial(x: BigDecimal): BigDecimal {
        if (x < ZERO || !isExactInteger(x)) {
            throw CalcMathException(MathErrorCode.DOMAIN_ERROR, "Factorial needs integer ≥ 0")
        }
        val n = try {
            x.intValueExact()
        } catch (_: ArithmeticException) {
            throw CalcMathException(MathErrorCode.OVERFLOW, "Factorial too large")
        }
        if (n > CalcPrecision.MAX_FACTORIAL) {
            throw CalcMathException(MathErrorCode.OVERFLOW, "Factorial too large")
        }
        var acc = ONE
        for (i in 2..n) acc = acc.multiply(BigDecimal.valueOf(i.toLong()), MC)
        return acc
    }

    private fun isExactInteger(x: BigDecimal): Boolean = x.stripTrailingZeros().scale() <= 0
}

class CalcMathException(val code: MathErrorCode, message: String) : RuntimeException(message)
