package de.jamdevlab.sensorium.core

import java.util.Random
import kotlin.math.log2

private val MORSE = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.", 'G' to "--.", 'H' to "....",
    'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.",
    'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
    'Y' to "-.--", 'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.", 'Ä' to ".-.-", 'Ö' to "---.",
    'Ü' to "..--", '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '!' to "-.-.--", '/' to "-..-.", '-' to "-....-",
    ':' to "---...", '=' to "-...-", '+' to ".-.-.", '@' to ".--.-.", '(' to "-.--.", ')' to "-.--.-", '\'' to ".----.", '"' to ".-..-.",
)
private val FROM_MORSE = MORSE.entries.associate { it.value to it.key }

/** Letters are separated by a space, words by " / ". Characters without a code are left out. */
fun toMorse(text: String): String = text.uppercase(java.util.Locale.ROOT).replace("ẞ", "SS").split(Regex("\\s+")).map { word ->
    word.mapNotNull { MORSE[it] }.joinToString(" ")
}.filter { it.isNotEmpty() }.joinToString(" / ")

/** Unknown codes become "?" so that errors stay visible. */
fun fromMorse(code: String): String = code.trim().replace('·', '.').replace('–', '-').replace('−', '-').split(Regex("\\s*/\\s*|\\s{2,}")).joinToString(" ") { word ->
    word.split(' ').filter { it.isNotEmpty() }.joinToString("") { (FROM_MORSE[it] ?: '?').toString() }
}

/** On/off steps in units of one dot: (on, length). A dash has 3 units, letters are 3 apart, words 7. */
fun morseSteps(code: String): List<Pair<Boolean, Int>> {
    val steps = mutableListOf<Pair<Boolean, Int>>()
    code.split(" / ").forEachIndexed { w, word ->
        if (w > 0) steps += false to 7
        word.split(' ').filter { it.isNotEmpty() }.forEachIndexed { l, letter ->
            if (l > 0) steps += false to 3
            letter.forEachIndexed { i, c ->
                if (i > 0) steps += false to 1
                steps += true to if (c == '-') 3 else 1
            }
        }
    }
    return steps
}

/** Escapes text for the Wi-Fi QR format. */
fun wifiQr(ssid: String, password: String, hidden: Boolean = false): String {
    fun esc(s: String) = s.replace(Regex("([\\\\;,:\"])"), "\\\\$1")
    val type = if (password.isEmpty()) "nopass" else "WPA"
    return "WIFI:T:$type;S:${esc(ssid)};" + (if (password.isEmpty()) "" else "P:${esc(password)};") + (if (hidden) "H:true;" else "") + ";"
}

enum class CharSet(val chars: String) {
    LOWER("abcdefghijklmnopqrstuvwxyz"),
    UPPER("ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
    DIGITS("0123456789"),
    SYMBOLS("!#$%&()*+,-./:;<=>?@[]_{}~"),
}

private const val LOOKALIKES = "Il1O0o"

/** Every chosen set occurs at least once. Pass a SecureRandom. */
fun password(length: Int, sets: Set<CharSet>, random: Random, avoidLookalikes: Boolean = false): String {
    require(sets.isNotEmpty() && length >= sets.size)
    val pools = sets.map { set -> set.chars.filterNot { avoidLookalikes && it in LOOKALIKES } }
    val all = pools.joinToString("")
    // Drawing until every set occurs keeps all valid passwords equally likely.
    while (true) {
        val p = String(CharArray(length) { all[random.nextInt(all.length)] })
        if (pools.all { pool -> p.any { it in pool } }) return p
    }
}

/** Strength of a random password in bits. */
fun passwordBits(length: Int, sets: Set<CharSet>, avoidLookalikes: Boolean = false): Int {
    val n = sets.sumOf { set -> set.chars.count { !avoidLookalikes || it !in LOOKALIKES } }
    return if (n == 0) 0 else (length * log2(n.toDouble())).toInt()
}

/** Whole number in from..to, both included and in any order. */
fun randomBetween(a: Long, b: Long, random: kotlin.random.Random): Long {
    val (lo, hi) = if (a <= b) a to b else b to a
    return if (hi == Long.MAX_VALUE) random.nextLong(lo - 1, hi) + 1 else random.nextLong(lo, hi + 1)
}

enum class BasicColor(val rgb: Int) {
    BLACK(0x000000), WHITE(0xFFFFFF), GRAY(0x808080), RED(0xD02020), ORANGE(0xF08020), YELLOW(0xF0E030), GREEN(0x30A040),
    TURQUOISE(0x30C0C0), BLUE(0x2050D0), PURPLE(0x8030B0), PINK(0xF080B0), BROWN(0x805030), BEIGE(0xE0D0B0),
}

/** Closest everyday color name, compared with the weighted "redmean" distance. */
fun nearestColor(rgb: Int): BasicColor = BasicColor.entries.minBy { c ->
    val r1 = rgb shr 16 and 255; val r2 = c.rgb shr 16 and 255
    val dr = r1 - r2; val dg = (rgb shr 8 and 255) - (c.rgb shr 8 and 255); val db = (rgb and 255) - (c.rgb and 255)
    val mean = (r1 + r2) / 2.0
    (2 + mean / 256) * dr * dr + 4.0 * dg * dg + (2 + (255 - mean) / 256) * db * db
}
