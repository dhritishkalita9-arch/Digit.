package io.github.dhritishkalita.digit.engine

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

object CalcNumberFormatter {
    private val SCI_UPPER = BigDecimal("1E12")
    private val SCI_LOWER = BigDecimal("1E-6")

    fun format(value: BigDecimal, locale: Locale = Locale.getDefault()): String {
        val cleaned = BigDecimalMath.normalizeZero(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = cleaned.round(CalcPrecision.DISPLAY_CONTEXT).stripTrailingZeros()
        val abs = rounded.abs()
        val symbols = DecimalFormatSymbols.getInstance(locale)
        if (abs >= SCI_UPPER || (abs > BigDecimal.ZERO && abs < SCI_LOWER)) {
            return formatScientific(rounded, symbols.decimalSeparator)
        }
        return addGrouping(rounded.toPlainString(), symbols.groupingSeparator, symbols.decimalSeparator)
    }

    fun formatFor3D(value: BigDecimal): String {
        val cleaned = BigDecimalMath.normalizeZero(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = cleaned.round(CalcPrecision.DISPLAY_CONTEXT).stripTrailingZeros()
        val abs = rounded.abs()
        if (abs > CalcPrecision.MAX_DISPLAY_ABS) return "TOO BIG!"
        if (abs >= BigDecimal("1E10") || (abs > BigDecimal.ZERO && abs < BigDecimal("1E-5"))) {
            return formatScientific(rounded, '.')
        }
        return addGrouping(rounded.toPlainString(), ',', '.')
    }

    fun formatForHistoryInput(value: BigDecimal, locale: Locale = Locale.getDefault()): String {
        val cleaned = BigDecimalMath.normalizeZero(value)
        if (cleaned.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = cleaned.round(CalcPrecision.PUBLIC_CONTEXT).stripTrailingZeros()
        val decSep = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        val abs = rounded.abs()
        if (abs >= SCI_UPPER || (abs > BigDecimal.ZERO && abs < SCI_LOWER)) {
            return formatScientific(rounded, decSep)
        }
        return rounded.toPlainString().replace('.', decSep)
    }

    private fun formatScientific(value: BigDecimal, decSep: Char): String {
        val sign = if (value.signum() < 0) "−" else ""
        val abs = value.abs()
        var exponent = abs.precision() - abs.scale() - 1
        var mantissa = abs.scaleByPowerOfTen(-exponent).setScale(6, RoundingMode.HALF_UP)
        if (mantissa >= BigDecimal.TEN) {
            mantissa = mantissa.divide(BigDecimal.TEN)
            exponent += 1
        }
        mantissa = mantissa.stripTrailingZeros()
        val eStr = if (exponent < 0) "−${-exponent}" else exponent.toString()
        return "${sign}${mantissa.toPlainString().replace('.', decSep)}E${eStr}"
    }

    private fun addGrouping(plain: String, grpSep: Char, decSep: Char): String {
        val negative = plain.startsWith('-')
        val unsigned = if (negative) plain.substring(1) else plain
        val dot = unsigned.indexOf('.')
        val intPart = if (dot >= 0) unsigned.substring(0, dot) else unsigned
        val fracPart = if (dot >= 0) unsigned.substring(dot + 1) else null
        val sb = StringBuilder(unsigned.length + intPart.length / 3 + 2)
        if (negative) sb.append('−')
        for (idx in intPart.indices) {
            if (idx > 0 && (intPart.length - idx) % 3 == 0) sb.append(grpSep)
            sb.append(intPart[idx])
        }
        if (!fracPart.isNullOrEmpty()) sb.append(decSep).append(fracPart)
        return sb.toString()
    }
}
