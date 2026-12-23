package de.jamdevlab.sensorium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.util.Random

class CalcTest {
    private fun check(expected: Double, e: String) = assertEquals(e, expected, evaluate(e)!!, 1e-9)

    @Test fun expressions() {
        check(14.0, "2+3×4"); check(20.0, "(2+3)*4"); check(512.0, "2^3^2"); check(-4.0, "-2^2"); check(0.25, "2^-2")
        check(2.5, "5÷2"); check(1.5, "1,5"); check(220.0, "200+10%"); check(180.0, "200-10%"); check(20.0, "200×10%"); check(0.5, "50%")
        check(120.0, "5!"); check(3.0, "√9"); check(5.0, "√(9+16)"); check(2 * Math.PI, "2π"); check(15.0, "3(4+1)"); check(5.0, "10-3-2")
        check(0.5, "sin(30)"); check(0.0, "cos(90)"); check(1.0, "tan(45)"); check(2.0, "log(100)"); check(1.0, "ln(e)"); check(6.0, "(2+4"); check(3e20, "1.5E20×2"); check(2 * Math.E, "2e")
        assertEquals(1.0, evaluate("sin(π÷2)", radians = true)!!, 1e-12)
    }

    @Test fun invalidExpressions() {
        for (e in listOf("", "2+", "1÷0", "tan(90)", "√-1", "2..3", "abc", "3.5!", "171!", "()", "2)", "9^9^9^9", "(".repeat(50_000), "-".repeat(50_000), "√".repeat(50_000)))
            assertNull(e.take(20), evaluate(e))
    }

    @Test fun numberText() {
        assertEquals("0.3", formatNumber(0.1 + 0.2)); assertEquals("0", formatNumber(-0.0)); assertEquals("1200", formatNumber(1200.0))
        assertEquals("1E20", formatNumber(1e20)); assertEquals("–", formatNumber(Double.NaN))
        assertEquals(1.5, parseNumber(" 1,5 ")!!, 0.0); assertNull(parseNumber("")); assertNull(parseNumber("1f")); assertNull(parseNumber("1e999"))
    }

    private fun conv(q: Quantity, v: Double, from: String, to: String) = convert(v, q.units.first { it.symbol == from }, q.units.first { it.symbol == to })

    @Test fun units() {
        assertEquals(212.0, conv(Quantity.TEMPERATURE, 100.0, "°C", "°F")!!, 1e-9)
        assertEquals(-40.0, conv(Quantity.TEMPERATURE, -40.0, "°F", "°C")!!, 1e-9)
        assertNull(conv(Quantity.TEMPERATURE, -300.0, "°C", "K"))
        assertEquals(1.609344, conv(Quantity.LENGTH, 1.0, "mi", "km")!!, 1e-12)
        assertEquals(33.6, conv(Quantity.FUEL, 7.0, "l/100 km", "mpg (US)")!!, 0.01)
        assertEquals(7.0, conv(Quantity.FUEL, 33.6021, "mpg (US)", "l/100 km")!!, 0.001)
        assertNull(conv(Quantity.FUEL, 0.0, "l/100 km", "km/l"))
        assertEquals(3.6, conv(Quantity.SPEED, 1.0, "m/s", "km/h")!!, 1e-12)
        for (q in Quantity.entries) for (u in q.units) assertEquals(u.symbol, 5.0, convert(convert(5.0, u, q.units[0])!!, q.units[0], u)!!, 1e-9)
    }

    @Test fun sunInBerlin() {
        val s = sunDay(LocalDate.of(2026, 6, 21), 52.52, 13.405)
        assertEquals(Instant.parse("2026-06-21T02:43:00Z").epochSecond.toDouble(), s.rise!!.epochSecond.toDouble(), 150.0)
        assertEquals(Instant.parse("2026-06-21T19:33:00Z").epochSecond.toDouble(), s.set!!.epochSecond.toDouble(), 150.0)
        val north = sunDay(LocalDate.of(2026, 6, 21), 78.2, 15.6)
        assertNull(north.rise); assertTrue(north.alwaysUp)
        assertTrue(!sunDay(LocalDate.of(2026, 12, 21), 78.2, 15.6).alwaysUp)
    }

    @Test fun moon() {
        assertEquals(0.5, moonPhase(Instant.parse("2026-01-03T10:03:00Z")), 0.01)
        val new = moonPhase(Instant.parse("2026-02-17T12:01:00Z"))
        assertTrue("$new", new < 0.01 || new > 0.99)
        assertEquals(1.0, moonLight(0.5), 1e-9)
    }

    @Test fun altitudeRoundTrip() {
        assertEquals(0.0, altitude(1013.25), 1e-9)
        assertEquals(1000.0, altitude(898.75), 3.0)
        assertEquals(500.0, altitude(950.0, seaLevelPressure(950.0, 500.0)), 1e-6)
    }

    @Test fun sprint() {
        val t = SprintTimer(100 / 3.6)
        t.add(0, 0.0); t.add(1000, 0.0)
        for (i in 1..12) t.add(1000 + i * 1000L, i * 2.7778)
        // 10 s for the ramp minus the part below the movement threshold.
        assertEquals(9.7, t.resultSeconds!!, 0.1)
        val rolling = SprintTimer(10.0).apply { add(0, 5.0); add(1000, 12.0) }
        assertNull(rolling.resultSeconds)
    }

    @Test fun bmiValues() {
        assertEquals(24.69, bmi(180.0, 80.0)!!, 0.01); assertNull(bmi(1.8, 80.0)); assertNull(bmi(180.0, Double.NaN))
        assertEquals(BmiClass.UNDER, bmiClass(18.4)); assertEquals(BmiClass.OVER, bmiClass(25.0)); assertEquals(BmiClass.OBESE, bmiClass(30.0))
    }

    @Test fun durations() {
        assertEquals("00:01.23", formatDuration(1234)); assertEquals("1:02:03", formatDuration(3_723_999, false))
    }

    @Test fun morse() {
        assertEquals("... --- ...", toMorse("SOS")); assertEquals(".- / -...", toMorse(" a  b "))
        assertEquals("SOS HELP", fromMorse("... --- ... / .... . .-.. .--.")); assertEquals("?", fromMorse("........"))
        assertEquals("GRÖßE 7".replace("ß", "SS"), fromMorse(toMorse("Größe 7")))
        assertEquals(listOf(true to 1, false to 1, true to 3, false to 7, true to 1), morseSteps(".- / ."))
    }

    @Test fun wifi() {
        assertEquals("WIFI:T:WPA;S:a\\;b;P:p\\\\w;;", wifiQr("a;b", "p\\w")); assertEquals("WIFI:T:nopass;S:x;H:true;;", wifiQr("x", "", true))
    }

    @Test fun passwords() {
        val r = Random(3)
        repeat(200) {
            val p = password(4, CharSet.entries.toSet(), r, true)
            assertEquals(4, p.length)
            assertTrue(CharSet.entries.all { s -> p.any { it in s.chars } } && p.none { it in "Il1O0o" })
        }
        assertEquals(129, passwordBits(20, CharSet.entries.toSet()))
    }

    @Test fun randomIncludesBothEnds() {
        val r = kotlin.random.Random(1)
        assertEquals(setOf(1L, 2L, 3L), List(200) { randomBetween(3, 1, r) }.toSet())
        assertEquals(5L, randomBetween(5, 5, r))
    }

    @Test fun colorNames() {
        assertEquals(BasicColor.RED, nearestColor(0xE01010)); assertEquals(BasicColor.WHITE, nearestColor(0xF8F8F8)); assertEquals(BasicColor.BLUE, nearestColor(0x1040C0))
    }
}
