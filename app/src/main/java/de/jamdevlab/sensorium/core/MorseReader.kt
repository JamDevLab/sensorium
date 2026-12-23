package de.jamdevlab.sensorium.core

/** Turns a brightness or loudness curve into on and off. The threshold follows the brightest and darkest recent values. */
class LevelSwitch(private val minContrast: Double) {
    private var low = Double.NaN
    private var high = Double.NaN
    var on = false; private set

    fun add(v: Double): Boolean {
        if (low.isNaN()) { low = v; high = v }
        // Fast towards new extremes, slowly back, so that changing daylight does not get stuck.
        low += (v - low) * if (v < low) 0.5 else 0.004
        high += (v - high) * if (v > high) 0.5 else 0.004
        val range = high - low
        on = range >= minContrast && v > low + range * if (on) 0.4 else 0.6
        return on
    }
}

/** Collects signal lengths and reads them as Morse code of any speed. */
class MorseReader {
    private val steps = mutableListOf<Pair<Boolean, Long>>()
    private var state = false
    private var since = -1L

    fun add(timeMs: Long, on: Boolean) {
        if (since < 0) { if (on) { state = true; since = timeMs }; return }
        if (on == state) return
        val length = timeMs - since
        // A flicker of a single picture or block is not a sign.
        if (length < MIN_MS && steps.isNotEmpty()) { since -= steps.removeAt(steps.lastIndex).second; state = on; return }
        steps += state to length
        if (steps.size > 600) repeat(2) { steps.removeAt(0) }
        state = on; since = timeMs
    }

    fun clear() { steps.clear(); state = false; since = -1 }

    /** Dots and dashes in the notation of [fromMorse]. */
    fun code(): String {
        val marks = steps.filter { it.first }.map { it.second }
        if (marks.isEmpty()) return ""
        val unit = unit(marks, steps.filter { !it.first }.map { it.second })
        return buildString {
            for ((on, length) in steps) when {
                on -> append(if (length < 2 * unit) '.' else '-')
                length >= 5 * unit -> append(" / ")
                length >= 2 * unit -> append(' ')
            }
        }.trim(' ', '/')
    }

    /** Length of a dot. */
    private fun unit(marks: List<Long>, gaps: List<Long>): Double {
        val shortest = marks.min(); val longest = marks.max()
        if (longest > 2 * shortest) {
            val limit = (shortest + longest) / 2.0
            return marks.sumOf { if (it < limit) it.toDouble() else it / 3.0 } / marks.size
        }
        // Only dots or only dashes so far: the pauses inside a letter are one dot long.
        val mark = marks.average()
        val gap = gaps.minOrNull() ?: return mark
        return if (mark > 2 * gap) mark / 3 else mark
    }

    private companion object { const val MIN_MS = 25 }
}
