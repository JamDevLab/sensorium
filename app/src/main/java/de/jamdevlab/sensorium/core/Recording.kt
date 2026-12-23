package de.jamdevlab.sensorium.core

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** One line of a recording. */
class Sample(val timeMs: Long, val average: Double, val min: Double, val max: Double)

/** Condenses readings to one [Sample] per interval, so short peaks between two lines are kept in min and max. */
class Sampler(private val intervalMs: Long) {
    private var start = 0L
    private var n = 0
    private var sum = 0.0
    private var min = 0.0
    private var max = 0.0

    fun add(timeMs: Long, value: Double): Sample? {
        if (!value.isFinite()) return null
        // An interval that began long ago means the app was in the background.
        val done = if (n > 0 && timeMs - start >= intervalMs) Sample(start, sum / n, min, max) else null
        if (n == 0 || done != null) { start = timeMs; n = 0; sum = 0.0; min = value; max = value }
        n++; sum += value; min = minOf(min, value); max = maxOf(max, value)
        return done
    }
}

fun csvHeader(unit: String) = "time,average_$unit,min_$unit,max_$unit"

/** Always with decimal points, so that Python and spreadsheets read it the same everywhere. */
fun csvLine(s: Sample, zone: ZoneId): String {
    val time = Instant.ofEpochMilli(s.timeMs).truncatedTo(ChronoUnit.MILLIS).atZone(zone).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    return "%s,%.3f,%.3f,%.3f".format(Locale.ROOT, time, s.average, s.min, s.max)
}

/** Null for the header and for a line that was cut off when the app was killed. */
fun parseCsvLine(line: String): Sample? {
    val f = line.split(',')
    if (f.size != 4) return null
    val numbers = f.drop(1).map { it.toDoubleOrNull() ?: return null }
    val time = try { OffsetDateTime.parse(f[0]) } catch (_: java.time.DateTimeException) { return null }
    return Sample(time.toInstant().toEpochMilli(), numbers[0], numbers[1], numbers[2])
}
