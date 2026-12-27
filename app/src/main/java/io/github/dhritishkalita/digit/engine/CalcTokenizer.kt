package io.github.dhritishkalita.digit.engine

import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale

object CalcTokenizer {
    fun tokenize(expression: String, locale: Locale = Locale.getDefault()): List<CalcToken> {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val decimalSep = symbols.decimalSeparator
        val groupSep = symbols.groupingSeparator
        val out = ArrayList<CalcToken>(expression.length)
        var i = 0
        val n = expression.length

        while (i < n) {
            val ch = expression[i]
            when {
                ch.isWhitespace() || ch == '\u202F' || ch == '\u00A0' -> i++
                ch.isDigit() || ch == decimalSep || (ch == '.' && decimalSep != ',') -> {
                    val start = i
                    val sb = StringBuilder()
                    var seenDecimal = false
                    while (i < n) {
                        val c = expression[i]
                        when {
                            c.isDigit() -> { sb.append(c); i++ }
                            c == decimalSep || (c == '.' && decimalSep != ',') -> {
                                if (seenDecimal) throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Invalid number")
                                seenDecimal = true
                                sb.append('.')
                                i++
                            }
                            c == groupSep || c == '\u202F' || c == '\u00A0' -> {
                                val next = expression.getOrNull(i + 1)
                                if (next != null && next.isDigit()) i++ else break
                            }
                            c == 'E' || c == 'e' -> {
                                val next = expression.getOrNull(i + 1)
                                val next2 = expression.getOrNull(i + 2)
                                if (next != null && next.isDigit()) {
                                    sb.append('E'); i++
                                } else if ((next == '+' || next == '-' || next == '−') && next2 != null && next2.isDigit()) {
                                    sb.append('E').append(if (next == '−') '-' else next)
                                    i += 2
                                } else break
                            }
                            else -> break
                        }
                    }
                    val norm = sb.toString()
                    if (norm == "." || norm.isEmpty()) throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Invalid number")
                    val value = try { BigDecimal(norm) } catch (_: NumberFormatException) {
                        throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Invalid number")
                    }
                    out.add(CalcToken.NumberToken(value, expression.substring(start, i)))
                }
                ch == '+' -> { out.add(CalcToken.OperatorToken('+')); i++ }
                ch == '-' || ch == '−' || ch == '–' -> { out.add(CalcToken.OperatorToken('-')); i++ }
                ch == '*' || ch == '×' || ch == '·' -> { out.add(CalcToken.OperatorToken('*')); i++ }
                ch == '/' || ch == '÷' -> { out.add(CalcToken.OperatorToken('/')); i++ }
                ch == '^' -> { out.add(CalcToken.OperatorToken('^')); i++ }
                ch == '%' -> { out.add(CalcToken.PercentToken); i++ }
                ch == '!' -> { out.add(CalcToken.FactorialToken); i++ }
                ch == '(' -> { out.add(CalcToken.LParen); i++ }
                ch == ')' -> { out.add(CalcToken.RParen); i++ }
                ch == 'π' -> { out.add(CalcToken.ConstantToken("pi")); i++ }
                ch == '√' -> { out.add(CalcToken.FunctionToken("sqrt")); i++ }
                ch == ',' && decimalSep == '.' -> {
                    val next = expression.getOrNull(i + 1)
                    if (next != null && next.isDigit()) i++
                    else throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Unexpected comma")
                }
                ch.isLetter() -> {
                    val start = i
                    while (i < n && expression[i].isLetter()) i++
                    when (val word = expression.substring(start, i).lowercase(Locale.ROOT)) {
                        "sin", "cos", "tan", "ln", "log", "sqrt", "abs" -> out.add(CalcToken.FunctionToken(word))
                        "pi" -> out.add(CalcToken.ConstantToken("pi"))
                        "e" -> out.add(CalcToken.ConstantToken("e"))
                        "x" -> out.add(CalcToken.OperatorToken('*'))
                        else -> throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Unknown token: $word")
                    }
                }
                else -> throw CalcMathException(MathErrorCode.SYNTAX_ERROR, "Unexpected '$ch'")
            }
        }
        return out
    }
}
