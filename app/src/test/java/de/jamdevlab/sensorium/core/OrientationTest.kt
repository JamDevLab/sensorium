package de.jamdevlab.sensorium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class OrientationTest {
    private val g = 9.81f

    @Test fun tiltOfAFlatPhone() {
        assertEquals(0.0, surfaceTilt(0f, 0f, g).total, 1e-9)
        val t = surfaceTilt((g * sin(rad(10.0))).toFloat(), 0f, (g * cos(rad(10.0))).toFloat())
        assertEquals(10.0, t.x, 0.01)
        assertEquals(0.0, t.y, 0.01)
        assertEquals(0.0, surfaceTilt(0f, 0f, 0f).total, 0.0)
    }

    @Test fun edgeLevelWorksOnEverySide() {
        assertEquals(0.0, edgeDeviation(rollAngle(0f, g)), 1e-9)
        assertEquals(0.0, edgeDeviation(rollAngle(g, 0f)), 1e-9)
        assertEquals(0.0, edgeDeviation(rollAngle(0f, -g)), 1e-9)
        assertEquals(2.0, edgeDeviation(92.0), 1e-9)
        assertEquals(-2.0, edgeDeviation(88.0), 1e-9)
        assertEquals(2.0, edgeDeviation(-178.0), 1e-9)
        assertTrue(isLyingFlat(0f, 1f, -9.7f))
        assertFalse(isLyingFlat(0f, 9.7f, 1f))
    }

    @Test fun distanceAndHeightFromTheCameraAngle() {
        assertEquals(-90.0, cameraElevation(0f, 0f, g), 1e-6)
        assertEquals(0.0, cameraElevation(0f, g, 0f), 1e-6)
        assertEquals(90.0, cameraElevation(0f, 0f, -g), 1e-6)
        assertEquals(1.5, groundDistance(1.5, -45.0)!!, 1e-9)
        assertEquals(0.0, groundDistance(1.5, -90.0)!!, 1e-9)
        assertNull(groundDistance(1.5, 0.0))
        assertEquals(11.5, objectHeight(1.5, 10.0, 45.0), 1e-9)
        assertEquals(0.0, objectHeight(1.5, 10.0, -80.0), 0.0)
    }

    @Test fun headingFlatAndUpright() {
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        assertEquals(0.0, heading(identity), 1e-6)
        // Top edge points east: device y maps to world x.
        assertEquals(90.0, heading(floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)), 1e-4)
        // Upright, camera looks north: device z maps to south, device y to up.
        assertEquals(0.0, heading(floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)), 1e-4)
        assertEquals(20.0, turn(350.0, 10.0), 1e-9)
        assertEquals(-20.0, turn(10.0, 350.0), 1e-9)
        assertEquals(0, compassPoint(355.0))
        assertEquals(4, compassPoint(90.0))
        assertEquals(15, compassPoint(340.0))
    }

    @Test fun anglesBetweenArms() {
        assertEquals(90.0, angleBetween(1f, 0f, 0f, 1f), 1e-4)
        assertEquals(20.0, angleBetween(cos(rad(170.0)).toFloat(), sin(rad(170.0)).toFloat(), cos(rad(-170.0)).toFloat(), sin(rad(-170.0)).toFloat()), 1e-3)
    }

    @Test fun positions() {
        // Berlin to Munich.
        assertEquals(504_000.0, distanceMeters(52.52, 13.405, 48.137, 11.575), 2_000.0)
        assertEquals(195.0, bearing(52.52, 13.405, 48.137, 11.575), 1.0)
        assertEquals("52° 30' 58.6\" N", toDms(52.51628, "N", "S"))
        assertEquals("1° 0' 0.0\" S", toDms(-0.9999999, "N", "S"))
    }

    @Test
    fun unwrappedAngleTakesTheShortWay() {
        assertEquals(361f, unwrapDegrees(359f, 1f), 1e-3f)
        assertEquals(-1f, unwrapDegrees(1f, 359f), 1e-3f)
        assertEquals(725f, unwrapDegrees(715f, 5f), 1e-3f)
        assertEquals(90f, unwrapDegrees(90f, 90f), 1e-3f)
    }
}
