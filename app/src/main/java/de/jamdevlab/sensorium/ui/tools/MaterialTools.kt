package de.jamdevlab.sensorium.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.PLUGS
import de.jamdevlab.sensorium.core.Plug
import de.jamdevlab.sensorium.core.WOOD_SCREWS
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.pieces
import de.jamdevlab.sensorium.core.roundLitres
import de.jamdevlab.sensorium.core.screwLength
import de.jamdevlab.sensorium.core.slabLitres
import de.jamdevlab.sensorium.core.tiles
import de.jamdevlab.sensorium.core.wallArea
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.num

private enum class Material(val title: Int) { PAINT(R.string.mat_paint), TILES(R.string.mat_tiles), FLOOR(R.string.mat_floor), CONCRETE(R.string.mat_concrete) }

private fun positive(text: String) = parseNumber(text)?.takeIf { it > 0 }

@Composable
private fun RowScope.Size(label: Int, text: String, unit: String, onText: (String) -> Unit) =
    NumberField(label, text, Modifier.weight(1f), unit, positive(text) == null, onChange = onText)

@Composable
private fun Fields(content: @Composable RowScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
fun MaterialTool() {
    var job by rememberSaveable { mutableStateOf(Material.PAINT) }
    var length by rememberSaveable { mutableStateOf("5") }
    var width by rememberSaveable { mutableStateOf("4") }
    val l = positive(length); val w = positive(width)
    Choice(Material.entries, job, { stringResource(it.title) }) { job = it }
    val sizes = @Composable { Fields { Size(R.string.mat_length, length, "m") { length = it }; Size(R.string.mat_width, width, "m") { width = it } } }
    when (job) {
        Material.PAINT -> Paint(l, w, sizes)
        Material.TILES -> Tiles(l, w, sizes)
        Material.FLOOR -> Floor(l, w, sizes)
        Material.CONCRETE -> Concrete(l, w, sizes)
    }
}

@Composable
private fun Paint(l: Double?, w: Double?, sizes: @Composable () -> Unit) {
    var height by rememberSaveable { mutableStateOf("2${separator}5") }
    var openings by rememberSaveable { mutableStateOf("4") }
    var ceiling by rememberSaveable { mutableStateOf(true) }
    var coats by rememberSaveable { mutableIntStateOf(2) }
    var yield by rememberSaveable { mutableStateOf("7") }
    val h = positive(height); val y = positive(yield); val gaps = parseNumber(openings)?.takeIf { it >= 0 }
    if (l != null && w != null && h != null && y != null && gaps != null) {
        val area = (wallArea(l, w, h) + (if (ceiling) l * w else 0.0) - gaps).coerceAtLeast(0.0)
        BigValue(num(area * coats / y), "l", stringResource(R.string.mat_area_result, num(area)))
    }
    Section {
        sizes()
        Fields {
            Size(R.string.mat_height, height, "m") { height = it }
            NumberField(R.string.mat_openings, openings, Modifier.weight(1f), "m²", gaps == null) { openings = it }
        }
        SwitchRow(R.string.mat_ceiling, ceiling) { ceiling = it }
        Text(stringResource(R.string.mat_coats), style = MaterialTheme.typography.bodyMedium)
        Choice(listOf(1, 2, 3), coats, { "$it" }) { coats = it }
        NumberField(R.string.mat_yield, yield, suffix = "m²/l", error = y == null) { yield = it }
        Hint(R.string.mat_paint_hint)
    }
}

private val WASTE = listOf(0, 5, 10, 15)

@Composable
private fun Waste(waste: Int, onWaste: (Int) -> Unit) {
    Text(stringResource(R.string.mat_waste), style = MaterialTheme.typography.bodyMedium)
    Choice(WASTE, waste, { "$it %" }, onWaste)
    Hint(R.string.mat_waste_hint)
}

@Composable
private fun Tiles(l: Double?, w: Double?, sizes: @Composable () -> Unit) {
    var a by rememberSaveable { mutableStateOf("30") }
    var b by rememberSaveable { mutableStateOf("60") }
    var joint by rememberSaveable { mutableStateOf("3") }
    var waste by rememberSaveable { mutableIntStateOf(10) }
    val ta = positive(a); val tb = positive(b); val j = parseNumber(joint)?.takeIf { it >= 0 }
    if (l != null && w != null && ta != null && tb != null && j != null) {
        val n = tiles(l * w, ta, tb, j, waste.toDouble())
        BigValue("$n", stringResource(R.string.mat_pieces), stringResource(R.string.mat_tiles_result, num(l * w), num(n * ta * tb / 10_000)))
    }
    Section {
        sizes()
        Fields { Size(R.string.mat_tile_a, a, "cm") { a = it }; Size(R.string.mat_tile_b, b, "cm") { b = it } }
        NumberField(R.string.mat_joint, joint, suffix = "mm", error = j == null) { joint = it }
        Waste(waste) { waste = it }
    }
}

@Composable
private fun Floor(l: Double?, w: Double?, sizes: @Composable () -> Unit) {
    var pack by rememberSaveable { mutableStateOf("2${separator}2") }
    var waste by rememberSaveable { mutableIntStateOf(10) }
    val p = positive(pack)
    if (l != null && w != null && p != null) {
        val need = l * w * (1 + waste / 100.0)
        BigValue("${pieces(need / p)}", stringResource(R.string.mat_packs), stringResource(R.string.mat_floor_result, num(l * w), num(need)))
    }
    Section {
        sizes()
        NumberField(R.string.mat_pack, pack, suffix = "m²", error = p == null) { pack = it }
        Waste(waste) { waste = it }
    }
}

@Composable
private fun Concrete(l: Double?, w: Double?, sizes: @Composable () -> Unit) {
    var round by rememberSaveable { mutableStateOf(false) }
    var thickness by rememberSaveable { mutableStateOf("10") }
    var diameter by rememberSaveable { mutableStateOf("30") }
    var depth by rememberSaveable { mutableStateOf("80") }
    var number by rememberSaveable { mutableStateOf("1") }
    var bag by rememberSaveable { mutableStateOf("20") }
    val t = positive(thickness); val d = positive(diameter); val deep = positive(depth)
    val n = number.toIntOrNull()?.takeIf { it > 0 }; val per = positive(bag)
    val one = if (round) d?.let { x -> deep?.let { roundLitres(x, it) } } else l?.let { x -> w?.let { y -> t?.let { slabLitres(x, y, it) } } }
    if (one != null && n != null && per != null) BigValue(num(one * n, 0), "l", stringResource(R.string.mat_concrete_result, num(one * n / 1000, 2), pieces(one * n / per).toString()))
    Section {
        Choice(listOf(false, true), round, { stringResource(if (it) R.string.mat_round else R.string.mat_slab) }) { round = it }
        if (round) Fields { Size(R.string.mat_diameter, diameter, "cm") { diameter = it }; Size(R.string.mat_depth, depth, "cm") { depth = it } }
        else { sizes(); NumberField(R.string.mat_thickness, thickness, suffix = "cm", error = t == null) { thickness = it } }
        NumberField(R.string.mat_count, number, error = n == null) { number = it }
        NumberField(R.string.mat_bag, bag, suffix = "l", error = per == null) { bag = it }
        Hint(R.string.mat_concrete_hint)
    }
}

private val separator get() = java.text.DecimalFormatSymbols.getInstance().decimalSeparator

private fun range(plug: Plug) = "${localized(plug.screwFrom)} – ${localized(plug.screwTo)}"

@Composable
fun DrillTool() {
    var size by rememberSaveable { mutableIntStateOf(8) }
    var part by rememberSaveable { mutableStateOf("20") }
    val plug = PLUGS.first { it.size == size }
    val thickness = parseNumber(part)?.takeIf { it >= 0 }
    BigValue("${plug.size}", "mm", stringResource(R.string.drill_result, range(plug), plug.depth))
    Section(R.string.drill_wall) {
        Choice(PLUGS.map { it.size }, size, { "$it mm" }) { size = it }
        NumberField(R.string.drill_part, part, suffix = "mm", error = thickness == null) { part = it }
        if (thickness != null) KeyValue(stringResource(R.string.drill_length), "≥ ${num(screwLength(plug, thickness), 0)} mm")
        Hint(R.string.drill_hint)
        WarningText(R.string.drill_warning)
    }
    Section(R.string.drill_plugs) {
        Table(listOf(listOf(R.string.drill_plug, R.string.drill_screw, R.string.drill_plug_length, R.string.drill_depth).map { stringResource(it) }) + PLUGS.map { listOf("${it.size}", range(it), "${it.length}", "${it.depth}") })
    }
    Section(R.string.drill_wood) {
        Table(listOf(listOf(R.string.drill_screw, R.string.drill_soft, R.string.drill_hard, R.string.drill_through).map { stringResource(it) }) + WOOD_SCREWS.map { listOf(localized(it.size), localized(it.soft), localized(it.hard), localized(it.through)) })
        Hint(R.string.drill_wood_hint)
    }
}
