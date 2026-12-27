package de.jamdevlab.sensorium.core

import java.math.BigInteger

/** Reads a whole number in [base]. Spaces, underscores and the prefixes 0x, 0b and 0o are allowed. */
fun parseInteger(text: String, base: Int): BigInteger? {
    val clean = text.filterNot { it.isWhitespace() || it == '_' }.lowercase()
    val negative = clean.startsWith('-')
    val digits = clean.removePrefix("-").removePrefix(when (base) { 16 -> "0x"; 2 -> "0b"; 8 -> "0o"; else -> "" })
    if (digits.isEmpty() || digits.any { it !in "0123456789abcdef".take(base) }) return null
    return BigInteger(digits, base).let { if (negative) -it else it }
}

fun formatInteger(v: BigInteger, base: Int): String = v.toString(base).uppercase()

/** Digits in groups of four from the right: 101101 becomes "10 1101". */
fun grouped(digits: String): String = digits.reversed().chunked(4).joinToString(" ").reversed()

/** The bit pattern of [v] in [width] bits, negative numbers as two's complement. Null when it does not fit. */
fun bitPattern(v: BigInteger, width: Int): BigInteger? {
    val range = BigInteger.ONE shl width
    return if (v < -(range shr 1) || v >= range) null else v.mod(range)
}

/** Reads a bit pattern as a signed number. */
fun signedValue(pattern: BigInteger, width: Int): BigInteger = if (pattern.testBit(width - 1)) pattern - (BigInteger.ONE shl width) else pattern
