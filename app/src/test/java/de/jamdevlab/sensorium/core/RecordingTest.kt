package de.jamdevlab.sensorium.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class RecordingTest {
    @Test fun samplerKeepsPeaks() {
        val s = Sampler(1000)
        assertNull(s.add(0, 1.0))
        assertNull(s.add(500, 9.0))
        assertNull(s.add(900, Double.NaN))
        val r = s.add(1000, 4.0)!!
        assertEquals(listOf(5.0, 1.0, 9.0), listOf(r.average, r.min, r.max))
        assertEquals(4.0, s.add(2000, 0.0)!!.average, 0.0)
    }

    @Test fun csvRoundTrip() {
        val line = csvLine(Sample(1_766_500_000_123, 1.5, -2.0, 3.25), ZoneId.of("Europe/Berlin"))
        assertTrue(line, line.endsWith("+01:00,1.500,-2.000,3.250"))
        val back = parseCsvLine(line)!!
        assertEquals(1_766_500_000_123, back.timeMs)
        assertEquals(3.25, back.max, 0.0)
        assertNull(parseCsvLine(csvHeader("hPa")))
        assertNull(parseCsvLine(line.take(20)))
    }

    private fun read(text: String, unit: Long, frame: Long = 1): String {
        val reader = MorseReader()
        val edges = mutableListOf<Pair<Long, Boolean>>()
        var t = 1000L
        for ((on, n) in morseSteps(toMorse(text))) { edges += t to on; t += n * unit }
        edges += t to false
        for (now in 0..t + 2000 step frame) reader.add(now, edges.lastOrNull { it.first <= now }?.second == true)
        return fromMorse(reader.code())
    }

    @Test fun readsMorseAtAnySpeed() {
        for (unit in listOf(60L, 120L, 400L)) assertEquals("SOS HALLO WELT 73", read("SOS Hallo Welt 73", unit))
        // Camera pictures arrive only every 33 ms.
        assertEquals("CQ DE TEST", read("CQ DE TEST", 120, 33))
        assertEquals("OO", read("OO", 100))
        assertEquals("", MorseReader().code())
    }

    @Test fun flickerIsNoSign() {
        val r = MorseReader()
        r.add(0, true); r.add(100, false); r.add(110, true); r.add(300, false)
        r.add(400, true); r.add(500, false)
        assertEquals("-.", r.code())
    }

    @Test fun switchFollowsTheLight() {
        val s = LevelSwitch(10.0)
        repeat(20) { assertFalse(s.add(50.0 + it % 3)) }
        assertTrue((1..5).map { s.add(120.0) }.last())
        assertFalse(s.add(52.0))
    }

    @Test fun wifiTagBytes() {
        val b = wifiConfig("ab", "12345678")
        assertArrayEquals(byteArrayOf(0x10, 0x0E, 0, (b.size - 4).toByte(), 0x10, 0x26, 0, 1, 1, 0x10, 0x45, 0, 2, 'a'.code.toByte(), 'b'.code.toByte()), b.copyOf(15))
    }

    @Test fun sunInTheSky() {
        // Solar noon and sunrise from sunDay must agree with the position.
        val day = java.time.LocalDate.of(2026, 6, 21)
        val sun = sunDay(day, 52.5, 13.4)
        val noon = sunPosition(sun.noon, 52.5, 13.4)
        assertEquals(180.0, noon.azimuth, 0.6)
        assertEquals(90 - 52.5 + 23.44, noon.elevation, 0.1)
        assertEquals(HORIZON, sunPosition(sun.rise!!, 52.5, 13.4).elevation, 0.3)
        assertTrue(sunPosition(sun.rise, 52.5, 13.4).azimuth in 40.0..60.0)
        assertEquals(0.0, sunPosition(sunDay(day, -33.9, 151.2).noon, -33.9, 151.2).azimuth.let { minOf(it, 360 - it) }, 0.8)
        assertTrue(sunPosition(Instant.parse("2026-06-21T23:00:00Z"), 52.5, 13.4).elevation < 0)
    }

    @Test fun skyInThePicture() {
        // Upright phone whose camera looks at azimuth a: right edge (x), top edge (y), screen normal (z) in world axes.
        fun upright(a: Double): FloatArray {
            val c = cos(a * PI / 180).toFloat(); val s = sin(a * PI / 180).toFloat()
            return floatArrayOf(c, 0f, -s, -s, 0f, -c, 0f, 1f, 0f)
        }
        val center = project(SkyPoint(180.0, 0.0), upright(180.0))!!
        assertEquals(0.0, center.first, 1e-6); assertEquals(0.0, center.second, 1e-6)
        val p = project(SkyPoint(190.0, 20.0), upright(180.0))!!
        assertTrue("right and up: $p", p.first > 0 && p.second < 0)
        assertEquals(0.0, project(SkyPoint(185.0, 0.0), upright(180.0), 5.0)!!.first, 1e-6)
        assertNull(project(SkyPoint(0.0, 0.0), upright(180.0)))
    }
}
