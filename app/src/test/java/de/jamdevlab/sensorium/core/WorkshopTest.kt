package de.jamdevlab.sensorium.core

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkshopTest {
    @Test fun resistorColors() {
        assertEquals(4700.0, resistance(listOf(Band.YELLOW, Band.VIOLET), Band.RED), 0.0)
        assertEquals(4.7, resistance(listOf(Band.YELLOW, Band.VIOLET), Band.GOLD), 0.0)
        assertEquals(10_000.0, resistance(listOf(Band.BROWN, Band.BLACK, Band.BLACK), Band.RED), 0.0)
        for (digits in 2..3) for (v in listOf(0.47, 1.0, 4.7, 10.0, 99.0, 220.0, 4700.0, 1e6, 22e6)) {
            val (bands, multiplier) = resistorBands(v, digits)!!
            assertEquals(v, resistance(bands, multiplier), v * 1e-9)
        }
        assertEquals(1000.0, resistorBands(999.9, 3)!!.let { resistance(it.first, it.second) }, 1e-9)
        assertNull(resistorBands(0.0, 2))
        assertNull(resistorBands(0.001, 2))
        assertNull(resistorBands(1e15, 2))
    }

    @Test fun ohmsLawFromAnyPair() {
        val all = listOf(12.0, 0.5, 24.0, 6.0)
        for (a in 0..3) for (b in a + 1..3) {
            val g = all.mapIndexed { i, v -> v.takeIf { i == a || i == b } }
            val c = ohm(g[0], g[1], g[2], g[3])!!
            assertEquals(all, listOf(c.volts, c.amps, c.ohms, c.watts).map { Math.round(it * 1e6) / 1e6 })
        }
        assertNull(ohm(12.0, null, null, null))
        assertNull(ohm(12.0, 1.0, 12.0, null))
        assertNull(ohm(12.0, 0.0, null, null))
    }

    @Test fun ledAndDivider() {
        assertEquals(150.0, ledResistor(5.0, 2.0, 0.02, 1)!!, 1e-9)
        assertNull(ledResistor(5.0, 3.0, 0.02, 2))
        assertEquals(150.0, nextE24(150.0), 1e-9)
        assertEquals(160.0, nextE24(151.0), 1e-9)
        assertEquals(1000.0, nextE24(920.0), 1e-9)
        assertEquals(2.5, divider(5.0, 1000.0, 1000.0), 1e-9)
        assertEquals(5.0 / 3, divider(5.0, 1000.0, 1000.0, 1000.0), 1e-9)
    }

    @Test fun cables() {
        assertEquals(2 * 20 * 10 * 0.0175 / 1.5, voltageDrop(20.0, 10.0, 1.5), 1e-9)
        assertEquals("14", awg(2.08))
        assertEquals("1/0", awg(53.5))
        assertEquals(1.38, wireDiameter(1.5), 0.01)
        assertEquals(5.0, THREADS.first { it.size == 6.0 }.tapDrill, 1e-9)
    }

    @Test fun areaOfASquare() {
        val d = Math.toDegrees(100 / 6_371_000.0)
        val k = d / Math.cos(Math.toRadians(52.0))
        val square = listOf(GeoPoint(52.0, 13.0), GeoPoint(52.0, 13 + k), GeoPoint(52 + d, 13 + k), GeoPoint(52 + d, 13.0))
        assertEquals(10_000.0, polygonArea(square), 1.0)
        assertEquals(10_000.0, polygonArea(square.reversed()), 1.0)
        assertEquals(400.0, outline(square), 0.5)
        assertEquals(0.0, polygonArea(square.take(2)), 1e-6)
        assertEquals(0.0, polygonArea(emptyList()), 0.0)
    }

    @Test fun everydaySums() {
        assertEquals(25.0, percentChange(80.0, 100.0)!!, 1e-9)
        assertEquals(50.0, percentChange(-10.0, -5.0)!!, 1e-9)
        assertNull(percentChange(0.0, 5.0))
        assertEquals(22.0, splitBill(40.0, 10.0, 2).each, 1e-9)
        assertEquals(12.6, fuelCost(100.0, 7.0, 1.8).cost, 1e-9)
    }

    @Test fun datesBetween() {
        val monday = LocalDate.of(2026, 12, 21)
        assertEquals(5, dateSpan(monday, monday.plusDays(7)).workdays)
        assertEquals(5, dateSpan(monday, monday.plusDays(6)).workdays)
        // Saturday to Tuesday: only Monday counts.
        assertEquals(1, dateSpan(monday.plusDays(5), monday.plusDays(8)).workdays)
        assertEquals(366, dateSpan(LocalDate.of(2029, 1, 1), LocalDate.of(2028, 1, 1)).days)
    }

    @Test fun intervals() {
        fun at(s: Int) = intervalAt(s * 1000L, 10_000, 20_000, 5_000, 2)
        assertEquals(Phase.PREPARE, at(9).phase)
        assertEquals(Phase.WORK, at(10).phase)
        assertEquals(Phase.REST, at(30).phase)
        assertEquals(5000, at(30).left)
        assertEquals(2, at(35).round)
        assertEquals(Phase.WORK, at(54).phase)
        assertEquals(Phase.DONE, at(55).phase)
        assertEquals(Phase.DONE, at(500).phase)
        // Without a rest the rounds follow directly.
        assertTrue(intervalAt(25_000, 0, 20_000, 0, 2).let { it.phase == Phase.WORK && it.round == 2 })
    }

    @Test fun prefixes() {
        assertEquals(0.02, parseSi("20m")!!, 1e-12)
        assertEquals(4700.0, parseSi("4,7 k")!!, 1e-9)
        assertEquals(1e6, parseSi("1M")!!, 1e-3)
        assertEquals(12.0, parseSi("12")!!, 1e-12)
        assertNull(parseSi("k"))
        assertNull(parseSi(""))
    }

    @Test fun cameraDirectionLookingUp() {
        for (up in listOf(-30.0, 0.0, 60.0)) {
            val e = Math.toRadians(up); val c = cos(e).toFloat(); val s = sin(e).toFloat()
            // Columns: right edge points south, top edge, screen normal (away from the view direction).
            val r = floatArrayOf(0f, -s, -c, -1f, 0f, 0f, 0f, c, -s)
            assertEquals(90.0, cameraHeading(r), 1e-3)
            val (x, y) = project(SkyPoint(90.0, up), r)!!
            assertEquals(0.0, x, 1e-6)
            assertEquals(0.0, y, 1e-6)
        }
    }
}
