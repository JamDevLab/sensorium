package de.jamdevlab.sensorium.core

import kotlin.math.pow

/** Altitude in metres for a pressure and the sea level pressure (international barometric formula). */
fun altitude(hPa: Double, seaLevel: Double = 1013.25): Double = 44_330 * (1 - (hPa / seaLevel).pow(1 / 5.255))

/** Sea level pressure for a known altitude: calibrates the altimeter. */
fun seaLevelPressure(hPa: Double, altitude: Double): Double = hPa / (1 - altitude / 44_330).pow(5.255)

/** Speed in m/s of something that passes at [distance] metres while the phone follows it at [radPerSecond]. */
fun passingSpeed(distance: Double, radPerSecond: Double): Double = distance * radPerSecond

/**
 * Measures a standing start: starts at the first movement after a standstill and stops at [target] (m/s).
 * GPS reports about once a second, so both moments are interpolated between two readings.
 */
class SprintTimer(val target: Double) {
    private var last: Pair<Long, Double>? = null
    private var start: Double? = null
    var resultSeconds: Double? = null; private set
    val running: Boolean get() = start != null && resultSeconds == null

    fun add(timeMs: Long, speed: Double) {
        val prev = last
        last = timeMs to speed
        if (prev == null || resultSeconds != null) return
        if (speed < STILL) { start = null; return }
        if (start == null && prev.second < STILL) start = cross(prev, timeMs, speed, STILL)
        val s = start ?: return
        if (speed >= target) resultSeconds = (cross(prev, timeMs, speed, target) - s) / 1000
    }

    private fun cross(prev: Pair<Long, Double>, t: Long, v: Double, level: Double): Double =
        if (v == prev.second) t.toDouble() else prev.first + (t - prev.first) * ((level - prev.second) / (v - prev.second)).coerceIn(0.0, 1.0)

    private companion object { const val STILL = 0.8 }
}

/** WHO classes for adults. */
enum class BmiClass { UNDER, NORMAL, OVER, OBESE }

fun bmi(heightCm: Double, weightKg: Double): Double? =
    if (heightCm !in 50.0..272.0 || weightKg !in 2.0..650.0) null else weightKg / (heightCm / 100).pow(2)

fun bmiClass(bmi: Double) = when {
    bmi < 18.5 -> BmiClass.UNDER
    bmi < 25 -> BmiClass.NORMAL
    bmi < 30 -> BmiClass.OVER
    else -> BmiClass.OBESE
}

/** Stopwatch text: 1:02:03.45. */
fun formatDuration(ms: Long, hundredths: Boolean = true): String {
    val s = ms / 1000
    val base = if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.ROOT, s / 3600, s / 60 % 60, s % 60)
    else "%02d:%02d".format(java.util.Locale.ROOT, s / 60, s % 60)
    return if (hundredths) base + ".%02d".format(java.util.Locale.ROOT, ms % 1000 / 10) else base
}
