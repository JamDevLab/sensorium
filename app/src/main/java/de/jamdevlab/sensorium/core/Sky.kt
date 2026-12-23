package de.jamdevlab.sensorium.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.tan
import kotlin.math.atan2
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

/** Direction to a point in the sky: [azimuth] from true north over east, [elevation] above the horizon. */
class SkyPoint(val azimuth: Double, val elevation: Double)

/** Position of the sun without refraction, good to about 0.1 degrees. */
fun sunPosition(at: Instant, lat: Double, lon: Double): SkyPoint {
    val d = (at.toEpochMilli() - J2000.toEpochMilli()) / 86_400_000.0
    val m = rad((357.5291 + 0.98560028 * d) % 360)
    val lambda = rad((280.4665 + 0.98564736 * d + 1.9148 * sin(m) + 0.02 * sin(2 * m)) % 360)
    val tilt = rad(23.4397)
    val declination = asin(sin(lambda) * sin(tilt))
    val ascension = atan2(sin(lambda) * cos(tilt), cos(lambda))
    val hour = rad((280.46062 + 360.98564737 * d + lon) % 360) - ascension
    val elevation = asin(sin(rad(lat)) * sin(declination) + cos(rad(lat)) * cos(declination) * cos(hour))
    val azimuth = atan2(-sin(hour), tan(declination) * cos(rad(lat)) - sin(rad(lat)) * cos(hour))
    return SkyPoint(normalizeDegrees(deg(azimuth)), deg(elevation))
}

/**
 * Where [p] appears in the picture of the rear camera: x to the right and y down from the center, in units of the focal length.
 * [r] is the rotation matrix described at [heading], [declination] the angle from true to magnetic north. Null behind the camera.
 */
fun project(p: SkyPoint, r: FloatArray, declination: Double = 0.0): Pair<Double, Double>? {
    val az = rad(p.azimuth - declination); val el = rad(p.elevation)
    val east = sin(az) * cos(el); val north = cos(az) * cos(el); val up = sin(el)
    val x = r[0] * east + r[3] * north + r[6] * up
    val y = r[1] * east + r[4] * north + r[7] * up
    val z = r[2] * east + r[5] * north + r[8] * up
    return if (z > -0.05) null else x / -z to y / z
}
