package de.jamdevlab.sensorium.ui.tools

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Net
import de.jamdevlab.sensorium.core.NetKind
import de.jamdevlab.sensorium.core.bitPattern
import de.jamdevlab.sensorium.core.expandIp
import de.jamdevlab.sensorium.core.formatInteger
import de.jamdevlab.sensorium.core.grouped
import de.jamdevlab.sensorium.core.parseInteger
import de.jamdevlab.sensorium.core.parseNet
import de.jamdevlab.sensorium.core.prefixForHosts
import de.jamdevlab.sensorium.core.signedValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.copyText
import java.math.BigInteger
import java.text.NumberFormat
import kotlin.math.roundToInt

/** Long value under its label. A tap copies it. */
@Composable
private fun CopyRow(label: String, value: String) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.copy)) { context.copyText(value.replace(" ", "")) }.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace))
    }
}

/** Without autocorrect, on a keyboard that has letters, colons and slashes. */
@Composable
private fun CodeField(label: Int, text: String, error: Boolean, onText: (String) -> Unit) = OutlinedTextField(
    text, { onText(it.take(100)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(label)) }, singleLine = true, isError = error,
    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri),
)

/** Exact up to about a trillion, above that as a power of two. */
private fun count(n: BigInteger, power: Int?) = if (power != null && power > 40) "2^$power" else NumberFormat.getIntegerInstance().format(n)

private const val SHOWN_SUBNETS = 64

@Composable
fun NetworkTool() {
    var text by rememberSaveable { mutableStateOf("192.168.1.10/24") }
    val net = parseNet(text)
    Section {
        CodeField(R.string.net_address, text, net == null) { text = it }
        if (net == null) Hint(R.string.net_hint)
        else LabeledSlider(R.string.net_prefix, "/${net.prefix}", net.prefix.toFloat(), 0f..net.bits.toFloat()) { text = "${net.text(net.address)}/${it.roundToInt()}" }
    }
    if (net != null) {
        NetResult(net)
        Membership(net)
        Subnets(net)
    }
    HostCount()
}

@Composable
private fun NetResult(net: Net) = Section(R.string.result) {
    KeyValue(stringResource(R.string.net_kind), stringResource(when (net.kind) {
        NetKind.PUBLIC -> R.string.net_public; NetKind.PRIVATE -> R.string.net_private; NetKind.LOOPBACK -> R.string.net_loopback; NetKind.LINK_LOCAL -> R.string.net_link_local; NetKind.CGNAT -> R.string.net_cgnat
        NetKind.MULTICAST -> R.string.net_multicast; NetKind.DOCUMENTATION -> R.string.net_documentation; NetKind.MAPPED -> R.string.net_mapped; NetKind.RESERVED -> R.string.net_reserved
    }))
    KeyValue(stringResource(if (net.v4) R.string.net_hosts else R.string.net_addresses), count(net.hosts, if (net.v4) null else net.bits - net.prefix))
    CopyRow(stringResource(R.string.net_network), "${net.text(net.first)}/${net.prefix}")
    if (net.v4) {
        CopyRow(stringResource(R.string.net_mask), net.text(net.mask))
        CopyRow(stringResource(R.string.net_wildcard), net.text(net.wildcard))
        if (net.prefix < 31) CopyRow(stringResource(R.string.net_broadcast), net.text(net.last))
    } else {
        CopyRow(stringResource(R.string.net_short), net.text(net.address))
        CopyRow(stringResource(R.string.net_long), expandIp(net.address))
    }
    CopyRow(stringResource(R.string.net_first), net.text(net.hostMin))
    CopyRow(stringResource(R.string.net_last), net.text(net.hostMax))
    CopyRow(stringResource(R.string.net_reverse), net.reverseName)
    Hint(R.string.tap_to_copy)
}

@Composable
private fun Membership(net: Net) = Section(R.string.net_member) {
    var other by rememberSaveable { mutableStateOf("") }
    val o = parseNet(other)
    CodeField(R.string.net_other, other, other.isNotEmpty() && o == null) { other = it }
    if (o != null) Text(stringResource(if (o in net) R.string.net_inside else R.string.net_outside, "${net.text(net.first)}/${net.prefix}"))
}

@Composable
private fun Subnets(net: Net) {
    if (net.prefix == net.bits) return
    var step by rememberSaveable { mutableIntStateOf(1) }
    val most = (net.bits - net.prefix).coerceAtMost(16)
    val extra = step.coerceAtMost(most)
    val prefix = net.prefix + extra
    val total = 1 shl extra
    Section(R.string.net_split) {
        if (most > 1) LabeledSlider(R.string.net_new_prefix, "/$prefix", extra.toFloat(), 1f..most.toFloat()) { step = it.roundToInt() }
        KeyValue(stringResource(R.string.net_subnets), count(total.toBigInteger(), null))
        KeyValue(stringResource(if (net.v4) R.string.net_hosts else R.string.net_addresses), count(net.subnet(prefix, 0).hosts, if (net.v4) null else net.bits - prefix))
        SelectionContainer {
            Text(List(total.coerceAtMost(SHOWN_SUBNETS)) { "${net.text(net.subnet(prefix, it).first)}/$prefix" }.joinToString("\n"), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
        }
        if (total > SHOWN_SUBNETS) Text(stringResource(R.string.net_more, SHOWN_SUBNETS), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HostCount() = Section(R.string.net_size) {
    var text by rememberSaveable { mutableStateOf("50") }
    val hosts = text.toLongOrNull()?.takeIf { it > 0 }
    val prefix = hosts?.let { prefixForHosts(it) }
    NumberField(R.string.net_devices, text, error = prefix == null) { text = it }
    if (prefix != null) {
        val fit = parseNet("0.0.0.0/$prefix")!!
        KeyValue(stringResource(R.string.net_smallest), "/$prefix · ${fit.text(fit.mask)}")
        KeyValue(stringResource(R.string.net_hosts), count(fit.hosts, null))
    }
}

private val BASES = mapOf(10 to R.string.base_dec, 16 to R.string.base_hex, 2 to R.string.base_bin, 8 to R.string.base_oct)

@Composable
fun NumberSystemTool() {
    var text by rememberSaveable { mutableStateOf("42") }
    var base by rememberSaveable { mutableIntStateOf(10) }
    var width by rememberSaveable { mutableIntStateOf(8) }
    val v = parseInteger(text, base)
    Section {
        // A new base keeps the number.
        Choice(BASES.keys.toList(), base, { stringResource(BASES.getValue(it)) }) { if (v != null) text = formatInteger(v, it); base = it }
        CodeField(R.string.value, text, text.isNotEmpty() && v == null) { text = it }
    }
    if (v == null) return
    Section(R.string.result) {
        BASES.forEach { (b, name) -> CopyRow("${stringResource(name)} ($b)", formatInteger(v.abs(), b).let { d -> (if (v.signum() < 0) "-" else "") + if (b == 2 || b == 16) grouped(d) else d }) }
        Hint(R.string.tap_to_copy)
    }
    Section(R.string.bits_title) {
        Choice(listOf(8, 16, 32, 64), width, { "$it bit" }) { width = it }
        val pattern = bitPattern(v, width)
        if (pattern == null) WarningText(R.string.bits_too_small)
        else {
            CopyRow(stringResource(R.string.base_bin), grouped(formatInteger(pattern, 2).padStart(width, '0')))
            CopyRow(stringResource(R.string.base_hex), grouped(formatInteger(pattern, 16).padStart(width / 4, '0')))
            KeyValue(stringResource(R.string.bits_unsigned), pattern.toString())
            KeyValue(stringResource(R.string.bits_signed), signedValue(pattern, width).toString())
            Hint(R.string.bits_hint)
        }
    }
}
