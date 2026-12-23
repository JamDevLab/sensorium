package de.jamdevlab.sensorium.core

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.pow

/**
 * Evaluates expressions such as `2+3×4`, `√(9)^2`, `sin(30)`, `5!`, `200+10%`.
 * Returns null for anything incomplete, undefined or infinite. Angles are in degrees unless [radians].
 */
fun evaluate(expression: String, radians: Boolean = false): Double? =
    try {
        Parser(expression.replace(" ", ""), radians).parse().takeIf { it.isFinite() }
    } catch (_: IllegalArgumentException) {
        null
    }

private class Parser(private val s: String, private val radians: Boolean) {
    private var pos = 0
    private var depth = 0

    fun parse(): Double {
        val v = sum()
        require(pos == s.length)
        return v
    }

    private fun eat(vararg options: Char): Char? =
        s.getOrNull(pos)?.takeIf { it in options }?.also { pos++ }

    private fun sum(): Double {
        require(++depth < 200)
        var left = product().value
        while (true) {
            val op = eat('+', '-', '−') ?: break
            val right = product()
            // 200 + 10% means 10% of 200, as on pocket calculators.
            val r = if (right.percent) left * right.value else right.value
            left = if (op == '+') left + r else left - r
        }
        depth--
        return left
    }

    private class Term(val value: Double, val percent: Boolean)

    private fun product(): Term {
        val first = unary()
        var v = first.value
        var percent = first.percent
        while (true) {
            val op = eat('×', '*', '÷', '/')
            // 2π and 3(4+1) multiply without a sign.
            if (op == null && !startsValue()) break
            val r = unary().value
            v = if (op == '÷' || op == '/') { require(r != 0.0); v / r } else v * r
            percent = false
        }
        return Term(v, percent)
    }

    private fun startsValue() = s.getOrNull(pos)?.let { it == '(' || it == 'π' || it == '√' || it.isLetter() } == true

    private fun unary(): Term {
        require(depth < 200)
        if (eat('-', '−') != null) { depth++; val t = unary(); depth--; return Term(-t.value, t.percent) }
        if (eat('+') != null) { depth++; val t = unary(); depth--; return t }
        val base = postfix()
        if (eat('^') != null) return Term(base.value.pow(unary().value), false)
        return base
    }

    private fun postfix(): Term {
        var v = atom()
        var percent = false
        while (true) {
            when (eat('!', '%')) {
                '!' -> v = factorial(v)
                '%' -> { v /= 100; percent = true }
                else -> return Term(v, percent)
            }
        }
    }

    private fun atom(): Double {
        if (eat('(') != null) return sum().also { require(eat(')') != null || pos == s.length) }
        if (eat('π') != null) return Math.PI
        if (eat('√') != null) return Math.sqrt(argument())
        val start = pos
        while (s.getOrNull(pos)?.let { it.isDigit() || it == '.' || it == ',' } == true) pos++
        // Results such as 1.5E20 can be used again; a small e is Euler's number.
        if (pos > start && Regex("E[+-]?\\d+").matchAt(s, pos)?.also { pos = it.range.last + 1 } != null) Unit
        if (pos > start) return requireNotNull(s.substring(start, pos).replace(',', '.').toDoubleOrNull())
        while (s.getOrNull(pos)?.isLetter() == true && s[pos] != 'π') pos++
        return when (s.substring(start, pos)) {
            "e" -> Math.E
            "sin" -> sine(argument())
            "cos" -> if (radians) Math.cos(argument()) else sine(argument() + 90)
            "tan" -> {
                val a = argument()
                if (radians) Math.tan(a) else {
                    val c = sine(a + 90)
                    require(c != 0.0)
                    sine(a) / c
                }
            }
            "ln" -> Math.log(argument())
            "log" -> Math.log10(argument())
            else -> throw IllegalArgumentException()
        }
    }

    /** Argument of a function: `sin(30)` or `√9`. */
    private fun argument(): Double {
        require(++depth < 200)
        return postfix().value.also { depth-- }
    }

    private fun sine(a: Double): Double {
        if (radians) return Math.sin(a)
        // Exact zeros at multiples of 180 degrees, so that tan(90) is undefined instead of 1.6e16.
        return if (a % 180 == 0.0) 0.0 else Math.sin(Math.toRadians(a))
    }

    private fun factorial(v: Double): Double {
        require(v >= 0 && v <= 170 && v == Math.floor(v))
        var r = 1.0
        for (i in 2..v.toInt()) r *= i
        return r
    }
}

/** Up to 12 significant digits without trailing zeros, very large or small values with an exponent. */
fun formatNumber(v: Double, digits: Int = 12): String {
    if (!v.isFinite()) return "–"
    val r = BigDecimal(v).round(MathContext(digits)).stripTrailingZeros()
    if (r.signum() == 0) return "0"
    val a = abs(v)
    return if (a >= 1e15 || a < 1e-9) r.toString().replace("E+", "E") else r.toPlainString()
}

/** Accepts both decimal separators. */
fun parseNumber(s: String): Double? =
    s.trim().replace(',', '.').takeIf { t -> t.isNotEmpty() && t.all { it.isDigit() || it in ".-+eE" } }
        ?.toDoubleOrNull()?.takeIf { it.isFinite() }
