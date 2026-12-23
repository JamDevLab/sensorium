package de.jamdevlab.sensorium.ui.tools

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Phase
import de.jamdevlab.sensorium.core.dateSpan
import de.jamdevlab.sensorium.core.formatDuration
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.core.fuelCost
import de.jamdevlab.sensorium.core.intervalAt
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.percentChange
import de.jamdevlab.sensorium.core.splitBill
import de.jamdevlab.sensorium.device.rememberBeeper
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

/** Two fields and the line that follows from them. */
@Composable
private fun TwoFields(title: Int, a: Int, b: Int, compute: (Double, Double) -> Double?, suffix: String = "") {
    var x by rememberSaveable { mutableStateOf("") }
    var y by rememberSaveable { mutableStateOf("") }
    Section(title) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(a, x, Modifier.weight(1f), error = x.isNotEmpty() && parseNumber(x) == null, signed = true) { x = it }
            NumberField(b, y, Modifier.weight(1f), error = y.isNotEmpty() && parseNumber(y) == null, signed = true) { y = it }
        }
        val r = parseNumber(x)?.let { p -> parseNumber(y)?.let { q -> compute(p, q) } }?.takeIf { it.isFinite() }
        Text("= " + (r?.let { localized(Math.round(it * 10_000) / 10_000.0) + suffix } ?: "–"), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
fun PercentTool() {
    TwoFields(R.string.percent_of, R.string.percent_percent, R.string.percent_base, { p, base -> base * p / 100 })
    TwoFields(R.string.percent_share, R.string.percent_part, R.string.percent_base, { part, base -> part / base * 100 }, " %")
    TwoFields(R.string.percent_change, R.string.percent_before, R.string.percent_after, ::percentChange, " %")
    var amount by rememberSaveable { mutableStateOf("") }
    var tip by rememberSaveable { mutableFloatStateOf(10f) }
    var people by rememberSaveable { mutableIntStateOf(1) }
    Section(R.string.tip_title) {
        val a = parseNumber(amount)?.takeIf { it >= 0 }
        NumberField(R.string.tip_amount, amount, error = amount.isNotEmpty() && a == null) { amount = it }
        LabeledSlider(R.string.tip_tip, "${num(tip, 0)} %", tip, 0f..30f) { tip = it }
        LabeledSlider(R.string.tip_people, "$people", people.toFloat(), 1f..12f, 10) { people = it.roundToInt() }
        if (a != null) splitBill(a, tip.roundToInt().toDouble(), people).let { Stats(R.string.tip_tip to num(it.tip, 2), R.string.tip_total to num(it.total, 2), R.string.tip_each to num(it.each, 2)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateButton(label: Int, date: LocalDate, modifier: Modifier, onDate: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall)
            Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)))
        }
    }
    if (open) {
        // The picker counts in UTC days.
        val state = rememberDatePickerState(date.toEpochDay() * 86_400_000)
        DatePickerDialog({ open = false }, {
            TextButton({ state.selectedDateMillis?.let { onDate(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }; open = false }) { Text(stringResource(R.string.done)) }
        }, dismissButton = { TextButton({ open = false }) { Text(stringResource(R.string.cancel)) } }) { DatePicker(state) }
    }
}

@Composable
fun DateTool() {
    var from by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var to by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(30)) }
    var days by rememberSaveable { mutableStateOf("14") }
    val span = dateSpan(from, to)
    BigValue("${span.days}", stringResource(R.string.date_days))
    Section(R.string.date_between) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateButton(R.string.from, from, Modifier.weight(1f)) { from = it }
            DateButton(R.string.to, to, Modifier.weight(1f)) { to = it }
        }
        KeyValue(stringResource(R.string.date_weeks), stringResource(R.string.date_weeks_value, span.days / 7, span.days % 7))
        KeyValue(stringResource(R.string.date_calendar), stringResource(R.string.date_calendar_value, span.period.years, span.period.months, span.period.days))
        KeyValue(stringResource(R.string.date_workdays), "${span.workdays}")
        Hint(R.string.date_hint)
    }
    Section(R.string.date_add) {
        val n = days.trim().replace('−', '-').toLongOrNull()?.takeIf { it in -400_000..400_000 }
        NumberField(R.string.date_add_days, days, error = n == null, signed = true) { days = it }
        if (n != null) Text(from.plusDays(n).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)), style = MaterialTheme.typography.titleLarge)
        Hint(R.string.date_add_hint)
    }
}

@Composable
fun FuelTool() {
    var km by rememberSaveable { mutableStateOf("100") }
    var use by rememberPref("fuel_use", "7")
    var price by rememberPref("fuel_price", formatNumber(1.8))
    var people by rememberSaveable { mutableIntStateOf(1) }
    val v = listOf(km, use, price).map { t -> parseNumber(t)?.takeIf { it >= 0 } }
    if (v.all { it != null }) fuelCost(v[0]!!, v[1]!!, v[2]!!).let {
        BigValue(num(it.cost, 2), caption = stringResource(R.string.fuel_cost))
        Stats(R.string.fuel_amount to "${num(it.litres)} l", R.string.fuel_per_100 to num(v[1]!! * v[2]!!, 2), R.string.tip_each to num(it.cost / people, 2))
    }
    Section {
        NumberField(R.string.distance_short, km, suffix = "km", error = v[0] == null) { km = it }
        NumberField(R.string.fuel_use, use, suffix = "l/100 km", error = v[1] == null) { use = it }
        NumberField(R.string.fuel_price, price, error = v[2] == null) { price = it }
        LabeledSlider(R.string.tip_people, "$people", people.toFloat(), 1f..9f, 7) { people = it.roundToInt() }
        Hint(R.string.fuel_hint)
    }
}

@Composable
fun IntervalTool() {
    var prepare by rememberPref("interval_prepare", 10)
    var work by rememberPref("interval_work", 30)
    var rest by rememberPref("interval_rest", 15)
    var rounds by rememberPref("interval_rounds", 8)
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val beeper = rememberBeeper()
    val running = startedAt > 0
    val state = intervalAt(if (running) (now - startedAt).coerceAtLeast(0) else 0, prepare * 1000L, work * 1000L, rest * 1000L, rounds)
    if (running && state.phase != Phase.DONE) WhileVisible(startedAt) { while (true) withFrameMillis { now = SystemClock.elapsedRealtime() } }
    val seconds = (state.left + 999) / 1000
    LaunchedEffect(running, state.phase, state.round) { if (running && state.phase != Phase.PREPARE) beeper.high(if (state.phase == Phase.DONE) 1200 else 500) }
    LaunchedEffect(running, seconds) { if (running && seconds in 1..3) beeper.low() }
    val color by animateColorAsState(when { !running -> MaterialTheme.colorScheme.surfaceContainer; state.phase == Phase.WORK -> MaterialTheme.colorScheme.primaryContainer; state.phase == Phase.REST -> MaterialTheme.colorScheme.tertiaryContainer; else -> MaterialTheme.colorScheme.surfaceContainerHigh }, label = "phase")
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = color) {
        Column(Modifier.padding(Spacing.Card), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
            BigValue(formatDuration(seconds * 1000, false), caption = stringResource(when (state.phase) { Phase.PREPARE -> R.string.interval_prepare; Phase.WORK -> R.string.interval_work; Phase.REST -> R.string.interval_rest; Phase.DONE -> R.string.done }))
            Text(stringResource(R.string.interval_round, state.round, rounds), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
    Button({ if (running) startedAt = 0 else { now = SystemClock.elapsedRealtime(); startedAt = now } }, Modifier.fillMaxWidth()) { Text(stringResource(if (!running) R.string.start else if (state.phase == Phase.DONE) R.string.reset else R.string.stop)) }
    if (!running) Section {
        LabeledSlider(R.string.interval_prepare, "$prepare s", prepare.toFloat(), 0f..60f) { prepare = (it / 5).roundToInt() * 5 }
        LabeledSlider(R.string.interval_work, "$work s", work.toFloat(), 5f..300f) { work = (it / 5).roundToInt() * 5 }
        LabeledSlider(R.string.interval_rest, "$rest s", rest.toFloat(), 0f..180f) { rest = (it / 5).roundToInt() * 5 }
        LabeledSlider(R.string.interval_rounds, "$rounds", rounds.toFloat(), 1f..30f) { rounds = it.roundToInt() }
        KeyValue(stringResource(R.string.interval_total), formatDuration((prepare + rounds * (work + rest) - rest) * 1000L, false))
        Hint(R.string.interval_hint)
    }
}
