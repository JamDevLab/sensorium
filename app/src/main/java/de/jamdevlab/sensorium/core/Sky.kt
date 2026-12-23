package de.jamdevlab.sensorium.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/** Sun events of one day. [rise] and [set] are null during polar day ([alwaysUp]) and polar night. */
data class SunDay(val rise: Instant?, val set: Instant?, val noon: Instant, val alwaysUp: Boolean)

/** Sunrise and sunset incl. refraction and solar radius. */
const val HORIZON = -0.833
const val CIVIL_TWILIGHT = -6.0
const val GOLDEN_HOUR = 6.0

/** Sunrise equation, accurate to a minute or two at normal latitudes. [altitude] is the sun height that counts as rise/set. */
fun sunDay(date: LocalDate, lat: Double, lon: Double, altitude: Double = HORIZON): SunDay {
    val days = date.toEpochDay() - LocalDate.of(2000, 1, 1).toEpochDay()
    // Mean solar noon in days since 2000-01-01 12:00 UTC.
    val noonMean = days - lon / 360
    val m = rad((357.5291 + 0.98560028 * noonMean) % 360)
    val center = 1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m)
    val lambda = rad((deg(m) + center + 180 + 102.9372) % 360)
    val transit = noonMean + 0.0053 * sin(m) - 0.0069 * sin(2 * lambda)
    val sinDec = sin(lambda) * sin(rad(23.4397))
    val cosDec = cos(asin(sinDec))
    val cosH = (sin(rad(altitude)) - sin(rad(lat)) * sinDec) / (cos(rad(lat)) * cosDec)
    val noon = instantOf(transit)
    if (cosH > 1 || cosH < -1) return SunDay(null, null, noon, cosH < -1)
    val h = deg(acos(cosH)) / 360
    return SunDay(instantOf(transit - h), instantOf(transit + h), noon, false)
}

private val J2000: Instant = LocalDate.of(2000, 1, 1).atTime(12, 0).toInstant(ZoneOffset.UTC)
private fun instantOf(days: Double) = J2000.plusMillis((days * 86_400_000).toLong())

/** Moon age as a fraction of the cycle: 0 new, 0.25 first quarter, 0.5 full, 0.75 last quarter. */
fun moonPhase(at: Instant): Double {
    val d = (at.toEpochMilli() - J2000.toEpochMilli()) / 86_400_000.0
    // Elongation from the mean elements plus the largest periodic terms (Meeus, chapter 48).
    val elongation = 297.8502 + 12.19074912 * d
    val sun = rad((357.5291 + 0.98560028 * d) % 360)
    val moon = rad((134.9634 + 13.06499295 * d) % 360)
    val e = rad(elongation % 360)
    val corrected = elongation + 6.289 * sin(moon) - 2.1 * sin(sun) + 1.274 * sin(2 * e - moon) + 0.658 * sin(2 * e) + 0.214 * sin(2 * moon)
    return normalizeDegrees(corrected) / 360
}

/** Lit part of the moon disc, 0..1. */
fun moonLight(phase: Double): Double = (1 - cos(2 * Math.PI * phase)) / 2
