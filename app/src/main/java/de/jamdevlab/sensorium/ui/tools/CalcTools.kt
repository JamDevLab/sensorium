package de.jamdevlab.sensorium.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.BmiClass
import de.jamdevlab.sensorium.core.CharSet
import de.jamdevlab.sensorium.core.Quantity
import de.jamdevlab.sensorium.core.bmi
import de.jamdevlab.sensorium.core.bmiClass
import de.jamdevlab.sensorium.core.convert
import de.jamdevlab.sensorium.core.evaluate
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.password
import de.jamdevlab.sensorium.core.passwordBits
import de.jamdevlab.sensorium.core.randomBetween
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.security.SecureRandom
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.asKotlinRandom

/** Shows results with the decimal separator of the phone language. */
private fun localized(v: Double) = formatNumber(v).replace('.', java.text.DecimalFormatSymbols.getInstance().decimalSeparator)

@Composable
fun CalculatorTool() {
    var input by rememberSaveable { mutableStateOf("") }
    var radians by rememberPref("calc_radians", false)
    var failed by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<String>() }
    val separator = remember { java.text.DecimalFormatSymbols.getInstance().decimalSeparator.toString() }
    val preview = if (input.isEmpty()) null else evaluate(input, radians)
    val scroll = rememberScrollState()
    // Keeps the end of a long input visible.
    LaunchedEffect(input, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(Spacing.Edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
            history.takeLast(3).forEach { Text(it, Modifier.clickable { input = it.substringAfter("= ") }, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(input.ifEmpty { "0" }, Modifier.horizontalScroll(scroll), style = MaterialTheme.typography.displaySmall, maxLines = 1)
            Text(if (failed) stringResource(R.string.calc_error) else preview?.let { "= ${localized(it)}" } ?: "", style = MaterialTheme.typography.headlineSmall, color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        }
        val delete = stringResource(R.string.calc_delete)
        val rows = listOf(
            listOf("sin", "cos", "tan", if (radians) "rad" else "deg"), listOf("ln", "log", "√", "^"), listOf("π", "e", "!", "%"),
            listOf("C", "(", ")", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("0", separator, "⌫", "="),
        )
        rows.forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth().height(if (i < 3) 44.dp else 60.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val c = MaterialTheme.colorScheme
                    val color = when { key == "=" -> c.primary; key.first().isDigit() || key == separator -> c.surfaceContainerHigh; else -> c.secondaryContainer }
                    Surface({
                        failed = false
                        when (key) {
                            "C" -> input = ""
                            "⌫" -> input = input.dropLast(Regex("(sin|cos|tan|ln|log)\\($").find(input)?.value?.length ?: 1)
                            "deg", "rad" -> radians = !radians
                            "=" -> if (preview == null) failed = input.isNotEmpty() else { history += "$input = ${localized(preview)}"; input = localized(preview) }
                            "sin", "cos", "tan", "ln", "log" -> input += "$key("
                            else -> if (input.length < 200) input += key
                        }
                    }, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(16.dp), color = color) {
                        Box(contentAlignment = Alignment.Center) { Text(key, Modifier.semantics { if (key == "⌫") contentDescription = delete }, style = if (i < 3) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall) }
                    }
                }
            }
        }
    }
}

@Composable
fun ConverterTool() {
    var quantity by rememberSaveable { mutableStateOf(Quantity.LENGTH) }
    var from by rememberSaveable(quantity) { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("1") }
    val names = stringArrayResource(R.array.quantities)
    val value = parseNumber(text)
    Section {
        Choice(Quantity.entries, quantity, { names[it.ordinal] }) { quantity = it }
    }
    Section {
        NumberField(R.string.value, text, suffix = quantity.units[from].symbol, error = value == null, signed = quantity == Quantity.TEMPERATURE) { text = it }
        Choice(quantity.units.indices.toList(), from, { quantity.units[it].symbol }) { from = it }
    }
    Section(R.string.result) {
        quantity.units.forEachIndexed { i, u -> if (i != from) KeyValue(u.symbol, value?.let { convert(it, quantity.units[from], u) }?.let { formatNumber(it, 8).replace('.', java.text.DecimalFormatSymbols.getInstance().decimalSeparator) } ?: "–") }
    }
}

@Composable
fun RandomTool() {
    val random = remember { SecureRandom().asKotlinRandom() }
    var low by rememberSaveable { mutableStateOf("1") }
    var high by rememberSaveable { mutableStateOf("100") }
    var number by remember { mutableStateOf<Long?>(null) }
    var dice by rememberSaveable { mutableIntStateOf(2) }
    var sides by rememberSaveable { mutableIntStateOf(6) }
    var rolls by remember { mutableStateOf<List<Int>>(emptyList()) }
    var heads by remember { mutableStateOf<Boolean?>(null) }
    var names by rememberSaveable { mutableStateOf("") }
    var draws by remember { mutableIntStateOf(0) }; var throws by remember { mutableIntStateOf(0) }; var flips by remember { mutableIntStateOf(0) }; var picks by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    // 15 digits at most, so that the range cannot overflow.
    val a = low.takeIf { it.length <= 15 }?.toLongOrNull(); val b = high.takeIf { it.length <= 15 }?.toLongOrNull()
    Section(R.string.random_number) {
        BigValue(number?.toString() ?: "–", turn = draws)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(R.string.from, low, Modifier.weight(1f), error = a == null, signed = true) { low = it }
            NumberField(R.string.to, high, Modifier.weight(1f), error = b == null, signed = true) { high = it }
        }
        Button({ number = randomBetween(a!!, b!!, random); draws++ }, enabled = a != null && b != null) { Text(stringResource(R.string.random_draw)) }
    }
    Section(R.string.random_dice) {
        BigValue(if (rolls.isEmpty()) "–" else "${rolls.sum()}", caption = rolls.joinToString(" + ").ifEmpty { null }, turn = throws)
        LabeledSlider(R.string.random_dice_count, "$dice", dice.toFloat(), 1f..10f, 8) { dice = it.roundToInt() }
        Choice(listOf(4, 6, 8, 10, 12, 20, 100), sides, { stringResource(R.string.random_die, it) }) { sides = it }
        Button({ rolls = List(dice) { random.nextInt(1, sides + 1) }; throws++ }) { Text(stringResource(R.string.random_roll)) }
    }
    Section(R.string.random_coin) {
        BigValue(heads?.let { stringResource(if (it) R.string.random_heads else R.string.random_tails) } ?: "–", turn = flips)
        Button({ heads = random.nextBoolean(); flips++ }) { Text(stringResource(R.string.random_flip)) }
    }
    Section(R.string.random_list) {
        if (picked != null) BigValue(picked!!, turn = picks)
        OutlinedTextField(names, { names = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.random_list_hint)) }, minLines = 3)
        val list = names.lines().map { it.trim() }.filter { it.isNotEmpty() }
        Button({ picked = list.random(random); picks++ }, enabled = list.isNotEmpty()) { Text(stringResource(R.string.random_pick)) }
    }
}

@Composable
fun PasswordTool() {
    val context = LocalContext.current
    val random = remember { SecureRandom() }
    var length by rememberPref("password_length", 20)
    var chosen by rememberPref("password_sets", "LOWER UPPER DIGITS SYMBOLS")
    var clear by rememberPref("password_clear", true)
    var round by remember { mutableIntStateOf(0) }
    val sets = CharSet.entries.filter { it.name in chosen.split(' ') }.toSet()
    val secret = remember(length, chosen, clear, round) { password(length, sets, random, clear) }
    val bits = passwordBits(length, sets, clear)
    Section {
        SelectionContainer { Text(secret, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace)) }
        KeyValue(stringResource(R.string.password_strength), "$bits bit · " + stringResource(if (bits < 60) R.string.password_weak else if (bits < 90) R.string.password_good else R.string.password_strong))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ round++ }) { Text(stringResource(R.string.password_new)) }
            FilledTonalButton({ context.copyText(secret, secret = true) }) { Text(stringResource(R.string.copy)) }
        }
    }
    Section {
        LabeledSlider(R.string.password_length, "$length", length.toFloat(), 8f..64f) { length = it.roundToInt() }
        CharSet.entries.forEach { set ->
            SwitchRow(when (set) { CharSet.LOWER -> R.string.set_lower; CharSet.UPPER -> R.string.set_upper; CharSet.DIGITS -> R.string.set_digits; CharSet.SYMBOLS -> R.string.set_symbols }, set in sets) { on ->
                val next = if (on) sets + set else sets - set
                if (next.isNotEmpty()) chosen = next.joinToString(" ") { it.name }
            }
        }
        SwitchRow(R.string.password_clear, clear) { clear = it }
    }
}

@Composable
fun BmiTool() {
    var height by rememberPref("bmi_height", "")
    var weight by rememberPref("bmi_weight", "")
    val h = parseNumber(height); val w = parseNumber(weight)
    val v = if (h != null && w != null) bmi(h, w) else null
    Section {
        NumberField(R.string.bmi_height, height, suffix = "cm") { height = it }
        NumberField(R.string.bmi_weight, weight, suffix = "kg") { weight = it }
    }
    if (v != null && h != null) {
        BigValue(num(v), "", stringResource(when (bmiClass(v)) { BmiClass.UNDER -> R.string.bmi_under; BmiClass.NORMAL -> R.string.bmi_normal; BmiClass.OVER -> R.string.bmi_over; BmiClass.OBESE -> R.string.bmi_obese }))
        Section { KeyValue(stringResource(R.string.bmi_range), "${num(18.5 * h * h / 10_000, 0)} – ${num(24.9 * h * h / 10_000, 0)} kg") }
    }
    Hint(R.string.bmi_hint)
}
