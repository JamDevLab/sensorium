package de.jamdevlab.sensorium.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** In-place radix-2 FFT. The size must be a power of two. */
fun fft(re: DoubleArray, im: DoubleArray) {
    val n = re.size
    require(n > 0 && n and (n - 1) == 0 && im.size == n) { "size must be a power of two" }
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
        j = j or bit
        if (i < j) {
            re[i] = re[j].also { re[j] = re[i] }
            im[i] = im[j].also { im[j] = im[i] }
        }
    }
    var len = 2
    while (len <= n) {
        val half = len / 2
        val cosT = DoubleArray(half) { cos(-2 * PI * it / len) }
        val sinT = DoubleArray(half) { sin(-2 * PI * it / len) }
        for (start in 0 until n step len) for (k in 0 until half) {
            val a = start + k
            val b = a + half
            val tr = re[b] * cosT[k] - im[b] * sinT[k]
            val ti = re[b] * sinT[k] + im[b] * cosT[k]
            re[b] = re[a] - tr; im[b] = im[a] - ti
            re[a] += tr; im[a] += ti
        }
        len *= 2
    }
}

/** Mean-square power per FFT bin (Hann window, energy corrected): the sum equals the mean square of the signal. */
fun powerSpectrum(samples: FloatArray): DoubleArray {
    val n = samples.size
    val mean = samples.average()
    val re = DoubleArray(n) { (samples[it] - mean) * (0.5 - 0.5 * cos(2 * PI * it / n)) }
    val im = DoubleArray(n)
    fft(re, im)
    // 0.375 is the mean square of the Hann window; the factor 2 adds the mirrored half of the spectrum.
    val scale = 2.0 / (n.toDouble() * n * 0.375)
    return DoubleArray(n / 2) { (re[it] * re[it] + im[it] * im[it]) * scale }
}

/** Strongest frequency at or above [minHz], refined between bins. Null for silence. */
fun peakFrequency(power: DoubleArray, sampleRate: Double, minHz: Double = 0.0): Double? {
    val binHz = sampleRate / (power.size * 2)
    val from = (minHz / binHz).toInt().coerceAtLeast(1)
    val i = (from until power.size - 1).maxByOrNull { power[it] } ?: return null
    if (power[i] <= 0.0) return null
    val (a, b, c) = Triple(power[i - 1], power[i], power[i + 1]).let { t ->
        Triple(sqrt(t.first), sqrt(t.second), sqrt(t.third))
    }
    val d = a - 2 * b + c
    return (i + if (d == 0.0) 0.0 else 0.5 * (a - c) / d) * binHz
}

/** A-weighting as a linear power factor (IEC 61672). */
fun aWeightPower(f: Double): Double {
    val f2 = f * f
    val r = 12194.0.pow(2) * f2 * f2 /
        ((f2 + 20.6 * 20.6) * sqrt((f2 + 107.7 * 107.7) * (f2 + 737.9 * 737.9)) * (f2 + 12194.0.pow(2)))
    return (r * 1.2589).pow(2)
}

/**
 * dB SPL for full scale (mean square 1.0). The Android compatibility definition asks for an RMS of 2500
 * (16 bit) at 90 dB SPL for the voice recognition source: 90 - 20 * log10(2500 / 32768).
 */
const val FULL_SCALE_DB = 112.35

/** Sound level in dB(A) from a power spectrum of samples in -1..1. */
fun soundLevel(power: DoubleArray, sampleRate: Int, correction: Double = 0.0): Double {
    val binHz = sampleRate.toDouble() / (power.size * 2)
    var sum = 0.0
    for (i in 1 until power.size) sum += power[i] * aWeightPower(i * binHz)
    return (10 * log10(sum.coerceAtLeast(1e-12)) + FULL_SCALE_DB + correction).coerceAtLeast(0.0)
}

/** Energy average of sound levels (Leq): 80 dB and silence average to 77 dB, not to 40. */
class LevelStats {
    var min = Double.MAX_VALUE; private set
    var max = 0.0; private set
    private var energy = 0.0
    var count = 0; private set
    val average: Double get() = if (count == 0) 0.0 else 10 * log10(energy / count)

    fun add(db: Double) {
        min = minOf(min, db); max = maxOf(max, db)
        energy += 10.0.pow(db / 10); count++
    }
}

/** Fundamental frequency with the YIN method, null when there is no clear tone. */
fun detectPitch(x: FloatArray, sampleRate: Int, minHz: Double = 50.0, maxHz: Double = 1500.0): Double? {
    var energy = 0.0
    for (s in x) energy += s * s
    if (energy / x.size < 1e-7) return null
    val maxLag = minOf((sampleRate / minHz).toInt(), x.size / 2)
    val minLag = (sampleRate / maxHz).toInt().coerceAtLeast(2)
    val window = x.size - maxLag
    val d = DoubleArray(maxLag + 1)
    var running = 0.0
    d[0] = 1.0
    for (lag in 1..maxLag) {
        var sum = 0.0
        for (i in 0 until window) { val v = x[i] - x[i + lag]; sum += v * v }
        running += sum
        d[lag] = if (running == 0.0) 1.0 else sum * lag / running
    }
    var lag = minLag
    while (lag < maxLag && d[lag] >= 0.15) lag++
    if (lag >= maxLag) return null
    while (lag + 1 < maxLag && d[lag + 1] < d[lag]) lag++
    val curve = d[lag - 1] - 2 * d[lag] + d[lag + 1]
    val shift = if (curve == 0.0) 0.0 else 0.5 * (d[lag - 1] - d[lag + 1]) / curve
    return sampleRate / (lag + shift)
}

/** Nearest note of the equal temperament. [midi] 69 is A4, [cents] is the deviation -50..50. */
data class Note(val midi: Int, val cents: Double, val targetHz: Double) {
    val index: Int get() = midi.mod(12)
    val octave: Int get() = midi.floorDiv(12) - 1
}

fun noteOf(hz: Double, a4: Double = 440.0): Note {
    val exact = 69 + 12 * log2(hz / a4)
    val midi = exact.roundToInt()
    return Note(midi, (exact - midi) * 100, a4 * 2.0.pow((midi - 69) / 12.0))
}

/** Tempo from tap times in milliseconds, null until there are two taps. A pause of over 2 s starts again. */
fun tapTempo(taps: List<Long>): Int? {
    val start = (taps.size - 1 downTo 1).firstOrNull { taps[it] - taps[it - 1] > 2000 } ?: 0
    val run = taps.drop(start).takeLast(8)
    if (run.size < 2 || run.last() == run.first()) return null
    return (60_000.0 * (run.size - 1) / (run.last() - run.first())).roundToInt()
}

/**
 * Pulse in beats per minute from brightness samples of a finger on the camera.
 * Resamples to a fixed rate, removes the slow drift and looks for the strongest repetition (autocorrelation).
 * Null when the signal is too short or not periodic enough.
 */
fun detectPulse(timesMs: List<Long>, values: List<Double>): Int? {
    if (timesMs.size != values.size || timesMs.size < 60) return null
    val duration = timesMs.last() - timesMs.first()
    if (duration < 5000) return null
    val stepMs = 20
    val n = (duration / stepMs).toInt()
    var k = 0
    val even = DoubleArray(n) {
        val t = timesMs.first() + it * stepMs
        while (k < timesMs.size - 2 && timesMs[k + 1] < t) k++
        val span = (timesMs[k + 1] - timesMs[k]).coerceAtLeast(1)
        values[k] + (values[k + 1] - values[k]) * (t - timesMs[k]) / span
    }
    val half = 1000 / stepMs / 2
    val x = DoubleArray(n) { i ->
        var sum = 0.0
        val a = maxOf(0, i - half); val b = minOf(n - 1, i + half)
        for (j in a..b) sum += even[j]
        even[i] - sum / (b - a + 1)
    }
    fun correlation(lag: Int): Double {
        var xy = 0.0; var xx = 0.0; var yy = 0.0
        for (i in 0 until n - lag) { xy += x[i] * x[i + lag]; xx += x[i] * x[i]; yy += x[i + lag] * x[i + lag] }
        return if (xx == 0.0 || yy == 0.0) 0.0 else xy / sqrt(xx * yy)
    }
    val lags = (60_000 / 200 / stepMs)..(60_000 / 40 / stepMs)
    val c = (lags.first - 1..lags.last + 1).associateWith { correlation(it) }
    val best = lags.maxOf { c.getValue(it) }
    if (best < 0.5) return null
    // The first strong peak is the beat; later ones are two or more beats.
    val lag = lags.firstOrNull { c.getValue(it) > best * 0.85 && c.getValue(it) >= c.getValue(it - 1) && c.getValue(it) >= c.getValue(it + 1) } ?: return null
    return (60_000.0 / (lag * stepMs)).roundToInt()
}
