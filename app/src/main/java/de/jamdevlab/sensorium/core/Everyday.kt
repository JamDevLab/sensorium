package de.jamdevlab.sensorium.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Relative change from [from] to [to] in percent. */
fun percentChange(from: Double, to: Double): Double? = if (from == 0.0) null else (to - from) / abs(from) * 100

class Bill(val total: Double, val tip: Double, val each: Double)

fun splitBill(amount: Double, tipPercent: Double, people: Int): Bill {
    val tip = amount * tipPercent / 100
    return Bill(amount + tip, tip, (amount + tip) / people)
}

class DateSpan(val days: Long, val workdays: Long, val period: Period)

/** Distance between two dates in any order. The later day itself is not counted. */
fun dateSpan(a: LocalDate, b: LocalDate): DateSpan {
    val from = minOf(a, b); val to = maxOf(a, b)
    val days = ChronoUnit.DAYS.between(from, to)
    val rest = (0 until days % 7).count { from.plusDays(it).dayOfWeek < DayOfWeek.SATURDAY }
    return DateSpan(days, days / 7 * 5 + rest, Period.between(from, to))
}

class FuelCost(val litres: Double, val cost: Double)

fun fuelCost(km: Double, per100: Double, price: Double) = (km * per100 / 100).let { FuelCost(it, it * price) }

enum class Phase { PREPARE, WORK, REST, DONE }

class IntervalState(val phase: Phase, val round: Int, val left: Long)

/** State of an interval timer after [elapsed] ms; all lengths in ms. There is no rest after the last round. */
fun intervalAt(elapsed: Long, prepare: Long, work: Long, rest: Long, rounds: Int): IntervalState {
    if (elapsed < prepare) return IntervalState(Phase.PREPARE, 1, prepare - elapsed)
    val t = elapsed - prepare
    val round = (t / (work + rest)).toInt()
    val inside = t % (work + rest)
    return when {
        t >= rounds * (work + rest) - rest -> IntervalState(Phase.DONE, rounds, 0)
        inside < work -> IntervalState(Phase.WORK, round + 1, work - inside)
        else -> IntervalState(Phase.REST, round + 1, work + rest - inside)
    }
}
