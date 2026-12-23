package de.jamdevlab.sensorium.core

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Resistor colors in the order of their digits 0..9, then gold and silver. */
enum class Band(val rgb: Int, val tolerance: Double?) {
    BLACK(0x202020, null), BROWN(0x7A4A20, 1.0), RED(0xD02020, 2.0), ORANGE(0xF08020, null), YELLOW(0xF0E030, null),
    GREEN(0x30A040, 0.5), BLUE(0x2050D0, 0.25), VIOLET(0x8030B0, 0.1), GRAY(0x909090, 0.05), WHITE(0xFFFFFF, null),
    GOLD(0xC9A227, 5.0), SILVER(0xBFC3C7, 10.0);

    val exponent: Int get() = when (this) { GOLD -> -1; SILVER -> -2; else -> ordinal }

    companion object {
        val DIGITS = entries.take(10)
        val TOLERANCES = entries.filter { it.tolerance != null }
    }
}

/** Value in ohms of the digit bands followed by the multiplier band. */
fun resistance(digits: List<Band>, multiplier: Band): Double {
    val value = digits.fold(0) { n, b -> n * 10 + b.ordinal }
    // Dividing keeps 4.7 exact, multiplying with 0.1 does not.
    return if (multiplier.exponent < 0) value / 10.0.pow(-multiplier.exponent) else value * 10.0.pow(multiplier.exponent)
}

/** Digit bands and multiplier closest to [ohms], or null when no color code reaches it. */
fun resistorBands(ohms: Double, digits: Int): Pair<List<Band>, Band>? {
    if (!(ohms > 0) || ohms.isInfinite()) return null
    var exponent = floor(log10(ohms)).toInt() - (digits - 1)
    var value = (ohms / 10.0.pow(exponent)).roundToInt()
    if (value >= 10.0.pow(digits)) { value /= 10; exponent++ }
    // Small values need leading zeros, because silver (0.01) is the smallest multiplier.
    while (exponent < -2) { value = (value / 10.0).roundToInt(); exponent++ }
    val multiplier = Band.entries.firstOrNull { it.exponent == exponent } ?: return null
    if (value == 0) return null
    return value.toString().padStart(digits, '0').map { Band.DIGITS[it - '0'] } to multiplier
}

private val E24 = listOf(1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0, 3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1)

/** Smallest E24 value that is not below [ohms]: the safe choice for a series resistor. */
fun nextE24(ohms: Double): Double {
    val decade = 10.0.pow(floor(log10(ohms)))
    val step = E24.firstOrNull { it * decade >= ohms * (1 - 1e-9) } ?: 10.0
    return step * decade
}

class Circuit(val volts: Double, val amps: Double, val ohms: Double, val watts: Double)

/** Completes Ohm's law from exactly two positive values. Null otherwise. */
fun ohm(volts: Double?, amps: Double?, ohms: Double?, watts: Double?): Circuit? {
    val given = listOf(volts, amps, ohms, watts)
    if (given.count { it != null } != 2 || given.any { it != null && !(it > 0) }) return null
    val u: Double; val i: Double
    when {
        volts != null && amps != null -> { u = volts; i = amps }
        volts != null && ohms != null -> { u = volts; i = volts / ohms }
        volts != null -> { u = volts; i = watts!! / volts }
        amps != null && ohms != null -> { u = amps * ohms; i = amps }
        amps != null -> { u = watts!! / amps; i = amps }
        else -> { u = sqrt(watts!! * ohms!!); i = sqrt(watts / ohms) }
    }
    return Circuit(u, i, u / i, u * i).takeIf { c -> listOf(c.volts, c.amps, c.ohms, c.watts).all { it.isFinite() && it > 0 } }
}

/** Series resistor for [count] LEDs in a row, or null when the supply is too low. */
fun ledResistor(supply: Double, forward: Double, amps: Double, count: Int): Double? =
    ((supply - forward * count) / amps).takeIf { it.isFinite() && it > 0 && forward > 0 && amps > 0 && count > 0 }

/** Voltage across [r2]; a [load] sits parallel to it. */
fun divider(volts: Double, r1: Double, r2: Double, load: Double? = null): Double {
    val lower = if (load == null) r2 else r2 * load / (r2 + load)
    return volts * lower / (r1 + lower)
}

enum class Metal(val resistivity: Double) { COPPER(0.0175), ALUMINIUM(0.0282) }

/** Voltage lost on both wires of a cable at 20 °C. [metres] is the one-way length, [area] in mm². */
fun voltageDrop(metres: Double, amps: Double, area: Double, metal: Metal = Metal.COPPER): Double = 2 * metres * amps * metal.resistivity / area

val CABLE_AREAS = listOf(0.14, 0.25, 0.5, 0.75, 1.0, 1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0)

fun wireDiameter(area: Double): Double = 2 * sqrt(area / PI)

/** Nearest American wire gauge; 1/0 is -0 there and shown as "1/0". */
fun awg(area: Double): String {
    val n = (36 - 39 * kotlin.math.ln(wireDiameter(area) / 0.127) / kotlin.math.ln(92.0)).roundToInt()
    return if (n > 0) "$n" else "${1 - n}/0"
}

/** ISO metric coarse thread in mm: [clearance] is the medium series of ISO 273, [wrench] the hex head of ISO 4014 / 4017. */
class MetricThread(val size: Double, val pitch: Double, val clearance: Double, val wrench: Double) {
    /** Usual tap drill: nominal diameter minus pitch. */
    val tapDrill: Double get() = size - pitch
}

val THREADS = listOf(
    MetricThread(2.0, 0.4, 2.4, 4.0), MetricThread(2.5, 0.45, 2.9, 5.0), MetricThread(3.0, 0.5, 3.4, 5.5), MetricThread(4.0, 0.7, 4.5, 7.0),
    MetricThread(5.0, 0.8, 5.5, 8.0), MetricThread(6.0, 1.0, 6.6, 10.0), MetricThread(8.0, 1.25, 9.0, 13.0), MetricThread(10.0, 1.5, 11.0, 16.0),
    MetricThread(12.0, 1.75, 13.5, 18.0), MetricThread(14.0, 2.0, 15.5, 21.0), MetricThread(16.0, 2.0, 17.5, 24.0), MetricThread(18.0, 2.5, 20.0, 27.0),
    MetricThread(20.0, 2.5, 22.0, 30.0), MetricThread(22.0, 2.5, 24.0, 34.0), MetricThread(24.0, 3.0, 26.0, 36.0),
)

/** Reads "4.7k", "20m" or "2,2 M" with the usual prefixes. Case matters: m is milli, M is mega. */
fun parseSi(s: String): Double? {
    val t = s.trim()
    val factor = when (t.lastOrNull()) { 'µ', 'u' -> 1e-6; 'm' -> 1e-3; 'k', 'K' -> 1e3; 'M' -> 1e6; else -> null }
    return parseNumber(if (factor == null) t else t.dropLast(1).trim())?.let { it * (factor ?: 1.0) }
}
