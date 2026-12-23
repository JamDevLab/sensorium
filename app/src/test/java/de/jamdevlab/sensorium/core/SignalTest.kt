package de.jamdevlab.sensorium.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

class SignalTest {
    private val rate = 48_000
    private fun tone(hz: Double, n: Int = 8192, amplitude: Double = 0.5) = FloatArray(n) { (amplitude * sin(2 * PI * hz * it / rate)).toFloat() }

    @Test fun spectrumFindsToneAndKeepsEnergy() {
        val p = powerSpectrum(tone(1000.0))
        assertEquals(1000.0, peakFrequency(p, rate.toDouble())!!, 1.0)
        assertEquals(0.125, p.sum(), 0.002)
        assertNull(peakFrequency(powerSpectrum(FloatArray(1024)), rate.toDouble()))
    }

    @Test fun soundLevelMatchesTheAndroidReference() {
        // 1 kHz with RMS 2500 of 32768 is 90 dB SPL, and A-weighting is neutral at 1 kHz.
        val amplitude = 2500 / 32768.0 * Math.sqrt(2.0)
        assertEquals(90.0, soundLevel(powerSpectrum(tone(1000.0, amplitude = amplitude)), rate), 0.1)
        assertEquals(70.9, soundLevel(powerSpectrum(tone(100.0, amplitude = amplitude)), rate), 0.4)
        assertEquals(0.0, soundLevel(powerSpectrum(FloatArray(4096)), rate), 0.0)
    }

    @Test fun averageIsByEnergy() {
        val s = LevelStats().apply { add(80.0); add(0.0) }
        assertEquals(77.0, s.average, 0.1)
        assertEquals(80.0, s.max, 0.0)
        assertEquals(0.0, s.min, 0.0)
    }

    @Test fun pitchOfGuitarStringsWithOvertones() {
        for (hz in listOf(82.41, 110.0, 146.83, 196.0, 246.94, 329.63, 987.77)) {
            val x = FloatArray(4096) { i -> (0.3 * sin(2 * PI * hz * i / rate) + 0.3 * sin(4 * PI * hz * i / rate) + 0.1 * sin(6 * PI * hz * i / rate)).toFloat() }
            assertEquals(hz, detectPitch(x, rate)!!, hz * 0.003)
        }
        assertNull(detectPitch(FloatArray(4096), rate))
        val r = Random(1)
        assertNull(detectPitch(FloatArray(4096) { r.nextGaussian().toFloat() * 0.1f }, rate))
    }

    @Test fun notes() {
        noteOf(440.0).let { assertEquals(69, it.midi); assertEquals(0.0, it.cents, 1e-9); assertEquals(9, it.index); assertEquals(4, it.octave) }
        noteOf(261.63).let { assertEquals(0, it.index); assertEquals(4, it.octave) }
        assertEquals(-31.8, noteOf(432.0).cents, 0.1)
        assertEquals(0.0, noteOf(432.0, 432.0).cents, 1e-9)
    }

    @Test fun tapTempo() {
        assertNull(tapTempo(listOf(0L)))
        assertEquals(120, tapTempo(listOf(0L, 500L, 1000L, 1500L)))
        assertEquals(60, tapTempo(listOf(0L, 300L, 10_000L, 11_000L, 12_000L)))
        assertNull(tapTempo(listOf(0L, 10_000L)))
    }

    @Test fun pulse() {
        val r = Random(2)
        for (bpm in listOf(50, 72, 130, 180)) {
            // 30 images per second with jitter, drift and noise; the second harmonic gives the typical pulse shape.
            val t = List(300) { it * 33L + r.nextInt(8) }
            val v = t.map { ms -> val p = 2 * PI * bpm / 60_000 * ms; 120 + ms * 0.0005 + sin(p) + 0.4 * sin(2 * p) + r.nextGaussian() * 0.15 }
            assertEquals("bpm $bpm", bpm.toDouble(), detectPulse(t, v)!!.toDouble(), bpm * 0.035)
        }
        val t = List(300) { it * 33L }
        assertNull(detectPulse(t, t.map { 100 + r.nextGaussian() }))
        assertNull(detectPulse(t, t.map { 100.0 }))
        assertNull(detectPulse(t.take(50), t.take(50).map { 1.0 }))
    }

    @Test fun fftNeedsAPowerOfTwo() {
        assertTrue(runCatching { fft(DoubleArray(3), DoubleArray(3)) }.isFailure)
    }
}
