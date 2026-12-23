package de.jamdevlab.sensorium.core

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

// Device axes: x to the right, y to the top edge, z out of the screen.
// The gravity sensor points up: a phone lying on its back reads (0, 0, +9.81).

/** Tilt of a phone lying on its back, in degrees. x > 0: right side is higher, y > 0: top edge is higher. */
data class Tilt(val x: Double, val y: Double) {
    val total: Double get() = sqrt(x * x + y * y)
}

fun surfaceTilt(gx: Float, gy: Float, gz: Float): Tilt {
    val g = norm(gx, gy, gz)
    if (g == 0.0) return Tilt(0.0, 0.0)
    return Tilt(deg(asin((gx / g).coerceIn(-1.0, 1.0))), deg(asin((gy / g).coerceIn(-1.0, 1.0))))
}

/** Rotation in the screen plane, 0 when upright, positive when turned counterclockwise. Range -180..180. */
fun rollAngle(gx: Float, gy: Float): Double = deg(atan2(gx.toDouble(), gy.toDouble()))

/** Deviation from the nearest edge (0, 90, 180, 270 degrees), range -45..45. */
fun edgeDeviation(roll: Double): Double {
    var d = roll % 90
    if (d > 45) d -= 90
    if (d < -45) d += 90
    return d
}

/** True when the phone lies flat enough that the bubble level makes more sense than the edge level. */
fun isLyingFlat(gx: Float, gy: Float, gz: Float): Boolean = abs(gz) > norm(gx, gy, gz) * 0.7

/** Elevation of the rear camera axis in degrees: -90 looks at the floor, 0 at the horizon, 90 at the sky. */
fun cameraElevation(gx: Float, gy: Float, gz: Float): Double {
    val g = norm(gx, gy, gz)
    return if (g == 0.0) 0.0 else deg(asin((-gz / g).coerceIn(-1.0, 1.0)))
}

/** Ground distance to a point on the floor seen at [elevation] degrees from [eyeHeight]. Null at or above the horizon. */
fun groundDistance(eyeHeight: Double, elevation: Double): Double? =
    if (elevation >= -0.5 || elevation < -90) null else eyeHeight / tan(rad(-elevation)).coerceAtLeast(1e-9)

/** Height of an object at [distance] whose top is seen at [elevation]. Never negative. */
fun objectHeight(eyeHeight: Double, distance: Double, elevation: Double): Double =
    (eyeHeight + distance * tan(rad(elevation.coerceIn(-89.0, 89.0)))).coerceAtLeast(0.0)

/**
 * Compass heading (0..360, 0 = magnetic north) from a row-major 3x3 rotation matrix that maps
 * device to world axes (x east, y north, z up), as SensorManager.getRotationMatrixFromVector returns it.
 * Lying flat it is the direction of the top edge, held upright the direction of the rear camera.
 */
fun heading(r: FloatArray): Double {
    val topIsVertical = abs(r[7]) > 0.7f
    val east = if (topIsVertical) -r[2] else r[1]
    val north = if (topIsVertical) -r[5] else r[4]
    return normalizeDegrees(deg(atan2(east.toDouble(), north.toDouble())))
}

/**
 * Direction the rear camera looks in, also when it points up at the sky, where [heading] would
 * follow the top edge and turn around. Lying flat the camera has no direction, so the top edge counts.
 */
fun cameraHeading(r: FloatArray): Double =
    if (r[8] > 0.9f) heading(r) else normalizeDegrees(deg(atan2(-r[2].toDouble(), -r[5].toDouble())))

fun normalizeDegrees(d: Double): Double = ((d % 360) + 360) % 360

/** Shortest signed turn from [from] to [to], range -180..180. */
fun turn(from: Double, to: Double): Double = normalizeDegrees(to - from + 180) - 180

/** Index 0..15 of the compass point: 0 = N, 4 = E, 8 = S, 12 = W. */
fun compassPoint(heading: Double): Int = ((normalizeDegrees(heading) + 11.25) / 22.5).toInt() % 16

/** Angle in degrees (0..180) between two arms that start at the same point. */
fun angleBetween(ax: Float, ay: Float, bx: Float, by: Float): Double =
    abs(turn(deg(atan2(ay.toDouble(), ax.toDouble())), deg(atan2(by.toDouble(), bx.toDouble()))))

/** Great-circle distance in metres. */
fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val a = sin(rad(lat2 - lat1) / 2).let { it * it } +
        cos(rad(lat1)) * cos(rad(lat2)) * sin(rad(lon2 - lon1) / 2).let { it * it }
    return 2 * 6_371_000 * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

/** Initial bearing (0..360, true north) from the first to the second point. */
fun bearing(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dl = rad(lon2 - lon1)
    val y = sin(dl) * cos(rad(lat2))
    val x = cos(rad(lat1)) * sin(rad(lat2)) - sin(rad(lat1)) * cos(rad(lat2)) * cos(dl)
    return normalizeDegrees(deg(atan2(y, x)))
}

/** 52.51628 to 52° 30' 58.6" N. */
fun toDms(value: Double, positive: String, negative: String): String {
    // Rounding first avoids results like 59' 60.0".
    val tenths = Math.round(abs(value) * 36_000)
    val d = tenths / 36_000
    val m = tenths % 36_000 / 600
    val s = tenths % 600
    return "$d° $m' ${s / 10}.${s % 10}\" ${if (value < 0) negative else positive}"
}

fun norm(x: Float, y: Float, z: Float): Double = sqrt(x.toDouble() * x + y.toDouble() * y + z.toDouble() * z)
internal fun deg(r: Double) = Math.toDegrees(r)
internal fun rad(d: Double) = Math.toRadians(d)

/** The angle equal to [next] that is closest to [previous], so 359 is followed by 361 and not by 1. */
fun unwrapDegrees(previous: Float, next: Float): Float = previous + turn(previous.toDouble(), next.toDouble()).toFloat()
