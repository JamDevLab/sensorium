package de.jamdevlab.sensorium.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Band
import de.jamdevlab.sensorium.core.CABLE_AREAS
import de.jamdevlab.sensorium.core.Metal
import de.jamdevlab.sensorium.core.THREADS
import de.jamdevlab.sensorium.core.awg
import de.jamdevlab.sensorium.core.divider
import de.jamdevlab.sensorium.core.ledResistor
import de.jamdevlab.sensorium.core.nextE24
import de.jamdevlab.sensorium.core.ohm
import de.jamdevlab.sensorium.core.outline
import de.jamdevlab.sensorium.core.parseSi
import de.jamdevlab.sensorium.core.resistance
import de.jamdevlab.sensorium.core.resistorBands
import de.jamdevlab.sensorium.core.voltageDrop
import de.jamdevlab.sensorium.core.wireDiameter
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.theme.LocalWarning
import kotlin.math.abs

/** Value with a fitting prefix: 4700 ohms become "4.7 kΩ". */
private fun si(v: Double, unit: String): String {
    val (factor, prefix) = when { v >= 1e9 -> 1e9 to "G"; v >= 1e6 -> 1e6 to "M"; v >= 1e3 -> 1e3 to "k"; v >= 1 || v == 0.0 -> 1.0 to ""; v >= 1e-3 -> 1e-3 to "m"; else -> 1e-6 to "µ" }
    return "${localized(Math.round(v / factor * 1000) / 1000.0)} $prefix$unit"
}

@Composable
fun ResistorTool() {
    val names = stringArrayResource(R.array.band_names)
    var rings by rememberSaveable { mutableIntStateOf(4) }
    var digits by rememberSaveable { mutableStateOf(listOf(4, 7, 0)) }
    var multiplier by rememberSaveable { mutableStateOf(Band.RED) }
    var tolerance by rememberSaveable { mutableStateOf(Band.GOLD) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("") }
    val count = rings - 2
    val shown = digits.take(count).map { Band.DIGITS[it] }
    val bands = shown + multiplier + tolerance
    val ohms = resistance(shown, multiplier)
    val percent = tolerance.tolerance ?: 0.0
    BigValue(si(ohms, "Ω"), caption = "± ${localized(percent)} %: ${si(ohms * (1 - percent / 100), "Ω")} … ${si(ohms * (1 + percent / 100), "Ω")}")
    Section {
        ResistorPicture(bands, selected, stringResource(R.string.tool_resistor) + ": " + bands.joinToString { names[it.ordinal] }) { selected = it }
        Choice(listOf(4, 5), rings, { stringResource(R.string.resistor_rings, it) }) {
            // Keeps the value: a third digit is a zero with a multiplier one step lower.
            resistorBands(ohms, it - 2)?.let { (d, m) -> digits = d.map { b -> b.ordinal } + List(5 - it) { 0 }; multiplier = m }
            rings = it; selected = 0
        }
    }
    Section {
        Text(stringResource(when (selected) { rings - 1 -> R.string.resistor_tolerance; rings - 2 -> R.string.resistor_multiplier; else -> R.string.resistor_digit }, selected + 1), style = MaterialTheme.typography.titleSmall)
        val options = when (selected) { rings - 1 -> Band.TOLERANCES; rings - 2 -> Band.entries; else -> Band.DIGITS }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { b ->
                FilterChip(bands[selected] == b, {
                    when (selected) { rings - 1 -> tolerance = b; rings - 2 -> multiplier = b; else -> digits = digits.toMutableList().also { it[selected] = b.ordinal } }
                    text = ""
                    if (selected < rings - 1) selected++
                }, { Text(names[b.ordinal]) }, leadingIcon = { Box(Modifier.size(18.dp).clip(CircleShape).background(Color(b.rgb or (0xFF shl 24))).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)) })
            }
        }
    }
    Section {
        val value = parseSi(text)?.let { resistorBands(it, count) }
        NumberField(R.string.resistor_value, text, suffix = "Ω", error = text.isNotEmpty() && value == null, signed = true) { t ->
            text = t
            parseSi(t)?.let { resistorBands(it, count) }?.let { (d, m) -> digits = d.map { it.ordinal } + List(3 - count) { 0 }; multiplier = m }
        }
        Hint(R.string.si_hint)
    }
}

@Composable
private fun ResistorPicture(bands: List<Band>, selected: Int, description: String, onSelect: (Int) -> Unit) {
    val mark = MaterialTheme.colorScheme.primary
    // Tolerance stands apart, as on the real part.
    fun center(i: Int) = if (i == bands.lastIndex) 0.8f else 0.24f + i * 0.4f / (bands.size - 2)
    Canvas(Modifier.fillMaxWidth().height(88.dp).semantics { contentDescription = description }.pointerInput(bands.size) {
        detectTapGestures { p -> onSelect(bands.indices.minBy { abs(center(it) - p.x / size.width) }) }
    }) {
        val w = size.width; val h = size.height
        drawLine(Color(0xFF9A9A9A), Offset(0f, h * 0.42f), Offset(w, h * 0.42f), 4.dp.toPx())
        drawRoundRect(Color(0xFFE3CFA4), Offset(w * 0.12f, h * 0.08f), Size(w * 0.76f, h * 0.68f), CornerRadius(h * 0.24f))
        bands.forEachIndexed { i, b ->
            val half = w * 0.026f; val x = center(i) * w
            drawRect(Color(b.rgb or (0xFF shl 24)), Offset(x - half, h * 0.08f), Size(half * 2, h * 0.68f))
            if (i == selected) drawRoundRect(mark, Offset(x - half * 1.4f, h * 0.88f), Size(half * 2.8f, 4.dp.toPx()), CornerRadius(4f))
        }
    }
}

@Composable
private fun SiField(label: Int, unit: String, text: String, onText: (String) -> Unit) =
    NumberField(label, text, suffix = unit, error = text.isNotEmpty() && (parseSi(text) ?: 0.0) <= 0, signed = true, onChange = onText)

private enum class Sum(val title: Int) { OHM(R.string.electro_ohm), LED(R.string.electro_led), DIVIDER(R.string.electro_divider) }

@Composable
fun ElectronicsTool() {
    var sum by rememberSaveable { mutableStateOf(Sum.OHM) }
    Choice(Sum.entries, sum, { stringResource(it.title) }) { sum = it }
    when (sum) { Sum.OHM -> OhmSum(); Sum.LED -> LedSum(); Sum.DIVIDER -> DividerSum() }
    Section { Hint(R.string.si_hint) }
}

@Composable
private fun OhmSum() {
    var u by rememberSaveable { mutableStateOf("12") }
    var i by rememberSaveable { mutableStateOf("") }
    var r by rememberSaveable { mutableStateOf("100") }
    var p by rememberSaveable { mutableStateOf("") }
    val c = ohm(parseSi(u), parseSi(i), parseSi(r), parseSi(p))
    Section {
        Hint(R.string.ohm_hint)
        SiField(R.string.battery_voltage, "V", u) { u = it }
        SiField(R.string.battery_current, "A", i) { i = it }
        SiField(R.string.ohm_resistance, "Ω", r) { r = it }
        SiField(R.string.battery_power, "W", p) { p = it }
    }
    if (c != null) Section(R.string.result) {
        KeyValue(stringResource(R.string.battery_voltage), si(c.volts, "V"))
        KeyValue(stringResource(R.string.battery_current), si(c.amps, "A"))
        KeyValue(stringResource(R.string.ohm_resistance), si(c.ohms, "Ω"))
        KeyValue(stringResource(R.string.battery_power), si(c.watts, "W"))
    }
}

@Composable
private fun LedSum() {
    var supply by rememberSaveable { mutableStateOf("5") }
    var forward by rememberSaveable { mutableStateOf("2") }
    var current by rememberSaveable { mutableStateOf("20m") }
    var count by rememberSaveable { mutableIntStateOf(1) }
    val amps = parseSi(current) ?: 0.0
    val r = ledResistor(parseSi(supply) ?: 0.0, parseSi(forward) ?: 0.0, amps, count)
    Section {
        SiField(R.string.led_supply, "V", supply) { supply = it }
        SiField(R.string.led_forward, "V", forward) { forward = it }
        SiField(R.string.battery_current, "A", current) { current = it }
        Text(stringResource(R.string.led_count), style = MaterialTheme.typography.bodyMedium)
        Choice((1..6).toList(), count, { "$it" }) { count = it }
        Hint(R.string.led_hint)
    }
    if (r == null) return WarningText(R.string.led_low)
    val part = nextE24(r)
    val real = amps * r / part
    BigValue(si(part, "Ω"), caption = stringResource(R.string.led_part))
    Section {
        KeyValue(stringResource(R.string.led_exact), si(r, "Ω"))
        KeyValue(stringResource(R.string.led_real), si(real, "A"))
        KeyValue(stringResource(R.string.led_heat), si(real * real * part, "W"))
    }
}

@Composable
private fun DividerSum() {
    var u by rememberSaveable { mutableStateOf("5") }
    var r1 by rememberSaveable { mutableStateOf("10k") }
    var r2 by rememberSaveable { mutableStateOf("20k") }
    var load by rememberSaveable { mutableStateOf("") }
    Section {
        SiField(R.string.divider_in, "V", u) { u = it }
        SiField(R.string.divider_r1, "Ω", r1) { r1 = it }
        SiField(R.string.divider_r2, "Ω", r2) { r2 = it }
        SiField(R.string.divider_load, "Ω", load) { load = it }
    }
    val v = listOf(u, r1, r2).map { parseSi(it)?.takeIf { x -> x > 0 } ?: return }
    val l = parseSi(load)?.takeIf { it > 0 }
    if (load.isNotEmpty() && l == null) return
    val out = divider(v[0], v[1], v[2], l)
    BigValue(si(out, "V"), caption = stringResource(R.string.divider_out))
    Section { KeyValue(stringResource(R.string.divider_current), si((v[0] - out) / v[1], "A")) }
}

/** Plain table; the first row is the head. With [text], a wide second column holds words. */
@Composable
fun Table(rows: List<List<String>>, text: Boolean = false) = Column {
    rows.forEachIndexed { i, row ->
        if (i > 0) HorizontalDivider()
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            row.forEachIndexed { c, cell ->
                Text(
                    cell, Modifier.weight(if (text && c == 0) 0.4f else 1f), textAlign = if (text || c == 0) TextAlign.Start else TextAlign.End,
                    style = if (i == 0) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (i == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (c == 0 && i > 0) FontWeight.Bold else null,
                )
            }
        }
    }
}

@Composable
fun ThreadTool() {
    val head = listOf(R.string.thread_name, R.string.thread_pitch, R.string.thread_core, R.string.thread_hole, R.string.thread_wrench).map { stringResource(it) }
    Section { Table(listOf(head) + THREADS.map { listOf("M${localized(it.size)}", localized(it.pitch), localized(Math.round(it.tapDrill * 100) / 100.0), localized(it.clearance), localized(it.wrench)) }) }
    Section { Hint(R.string.thread_hint) }
}

@Composable
fun CableTool() {
    var length by rememberSaveable { mutableStateOf("10") }
    var amps by rememberSaveable { mutableStateOf("5") }
    var volts by rememberSaveable { mutableStateOf("12") }
    var area by rememberSaveable { mutableStateOf(1.5) }
    var metal by rememberSaveable { mutableStateOf(Metal.COPPER) }
    val v = listOf(length, amps, volts).map { t -> parseSi(t)?.takeIf { it > 0 } }
    if (v.all { it != null }) {
        val drop = voltageDrop(v[0]!!, v[1]!!, area, metal)
        val percent = drop / v[2]!! * 100
        if (percent < 100) BigValue(num(drop, 2), "V", stringResource(R.string.cable_result, num(percent, 1), num(v[2]!! - drop, 2)), if (percent > 3) LocalWarning.current else MaterialTheme.colorScheme.onSurface)
        else WarningText(R.string.cable_impossible)
    }
    Section(R.string.cable_drop) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(R.string.cable_length, length, Modifier.weight(1f), "m", v[0] == null) { length = it }
            NumberField(R.string.battery_current, amps, Modifier.weight(1f), "A", v[1] == null) { amps = it }
            NumberField(R.string.battery_voltage, volts, Modifier.weight(1f), "V", v[2] == null) { volts = it }
        }
        Choice(CABLE_AREAS, area, { "${localized(it)} mm²" }) { area = it }
        Choice(Metal.entries, metal, { stringResource(if (it == Metal.COPPER) R.string.cable_copper else R.string.cable_aluminium) }) { metal = it }
        Hint(R.string.cable_hint)
    }
    Section { WarningText(R.string.cable_warning) }
    Section(R.string.cable_table) {
        Table(listOf(listOf("mm²", "AWG", stringResource(R.string.cable_diameter), "Ω/km")) + CABLE_AREAS.map { listOf(localized(it), awg(it), num(wireDiameter(it), 2), num(metal.resistivity * 1000 / it, 2)) })
    }
}
