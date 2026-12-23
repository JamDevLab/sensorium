package de.jamdevlab.sensorium.ui.tools

import android.content.Intent
import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.WSC_TYPE
import de.jamdevlab.sensorium.core.wifiConfig
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.startOther
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.flow.catch

private class TagInfo(val id: String, val techs: String, val size: String?, val writable: Boolean?, val records: List<String>)

private fun readTag(tag: Tag): TagInfo {
    val ndef = Ndef.get(tag)
    val records = ndef?.cachedNdefMessage?.records.orEmpty().map { r ->
        val uri = r.toUri()
        when {
            uri != null -> uri.toString()
            r.tnf == NdefRecord.TNF_WELL_KNOWN && r.type.contentEquals(NdefRecord.RTD_TEXT) && r.payload.isNotEmpty() -> {
                // The first byte holds the charset flag and the length of the language code.
                val status = r.payload[0].toInt()
                val skip = (1 + (status and 0x3F)).coerceAtMost(r.payload.size)
                String(r.payload, skip, r.payload.size - skip, if (status and 0x80 == 0) Charsets.UTF_8 else Charsets.UTF_16)
            }
            else -> "${String(r.type, Charsets.US_ASCII)}: ${String(r.payload, Charsets.UTF_8).filter { !it.isISOControl() }}"
        }
    }
    return TagInfo(tag.id.joinToString(":") { "%02X".format(Locale.ROOT, it) }, tag.techList.joinToString(", ") { it.substringAfterLast('.') }, ndef?.let { "${it.cachedNdefMessage?.byteArrayLength ?: 0} / ${it.maxSize} B" }, ndef?.isWritable, records)
}

@Composable
fun NfcTool() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val adapter = remember { NfcAdapter.getDefaultAdapter(context) } ?: return Missing(R.string.missing_nfc)
    var enabled by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf<TagInfo?>(null) }
    var writing by rememberSaveable { mutableStateOf(false) }
    // Set by the button and used once, so that no tag is overwritten by accident.
    var message by remember { mutableStateOf<NdefMessage?>(null) }
    var result by remember { mutableStateOf<Int?>(null) }
    val current by rememberUpdatedState(message)
    LifecycleResumeEffect(adapter) {
        enabled = adapter.isEnabled
        if (activity != null) adapter.enableReaderMode(
            activity, { tag ->
                val m = current
                if (m != null) { message = null; result = writeTag(tag, m) } else { result = null; info = readTag(tag) }
            },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V, null,
        )
        onPauseOrDispose { if (activity != null) adapter.disableReaderMode(activity) }
    }
    if (!enabled) return Section {
        Hint(R.string.nfc_off)
        Button({ context.startOther(Intent(Settings.ACTION_NFC_SETTINGS)) }) { Text(stringResource(R.string.nfc_settings)) }
    }
    Choice(listOf(false, true), writing, { stringResource(if (it) R.string.nfc_write else R.string.nfc_read) }) { writing = it; message = null; result = null }
    if (writing) return NfcWriter(message != null, result) { message = it; result = null }
    Section { Hint(R.string.nfc_hint) }
    info?.let { t ->
        Section(R.string.nfc_tag) {
            KeyValue("ID", t.id)
            KeyValue(stringResource(R.string.nfc_tech), t.techs)
            if (t.size != null) KeyValue(stringResource(R.string.nfc_memory), t.size)
            if (t.writable != null) KeyValue(stringResource(R.string.nfc_writable), stringResource(if (t.writable) R.string.yes else R.string.no))
        }
        if (t.records.isNotEmpty()) Section(R.string.nfc_content) {
            SelectionContainer { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { t.records.forEach { Text(it) } } }
            FilledTonalButton({ context.copyText(t.records.joinToString("\n")) }) { Text(stringResource(R.string.copy)) }
        }
    }
}

/** Writes [message] and returns the text that tells how it went. */
private fun writeTag(tag: Tag, message: NdefMessage): Int = try {
    val ndef = Ndef.get(tag)
    val blank = NdefFormatable.get(tag)
    if (ndef != null) ndef.use {
        it.connect()
        when {
            !it.isWritable -> R.string.nfc_locked
            it.maxSize < message.byteArrayLength -> R.string.nfc_small
            else -> { it.writeNdefMessage(message); R.string.nfc_written }
        }
    } else if (blank != null) blank.use { it.connect(); it.format(message); R.string.nfc_written }
    else R.string.nfc_unsupported
} catch (_: IOException) {
    R.string.nfc_failed
} catch (_: FormatException) {
    R.string.nfc_failed
} catch (_: SecurityException) {
    // The tag was taken away and another one came in between.
    R.string.nfc_failed
}

private enum class TagContent(val label: Int) { LINK(R.string.nfc_link), TEXT(R.string.text), WIFI(R.string.qr_wifi) }

@Composable
private fun NfcWriter(waiting: Boolean, result: Int?, onWrite: (NdefMessage?) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(TagContent.LINK) }
    var text by rememberSaveable { mutableStateOf("https://") }
    var ssid by rememberSaveable { mutableStateOf("") }
    // Not rememberSaveable: that would write the password to disk.
    var secret by remember { mutableStateOf("") }
    val record = when (kind) {
        TagContent.LINK -> text.trim().toUri().takeIf { !it.scheme.isNullOrEmpty() && it.schemeSpecificPart.trim('/').isNotEmpty() }?.let { NdefRecord.createUri(it) }
        TagContent.TEXT -> text.takeIf { it.isNotBlank() }?.let { NdefRecord.createTextRecord(null, it) }
        TagContent.WIFI -> if (ssid.isEmpty() || secret.isNotEmpty() && secret.length < 8) null else NdefRecord.createMime(WSC_TYPE, wifiConfig(ssid, secret))
    }
    Section {
        Choice(TagContent.entries, kind, { stringResource(it.label) }) { kind = it; onWrite(null) }
        if (kind == TagContent.WIFI) {
            OutlinedTextField(ssid, { ssid = it.take(32); onWrite(null) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qr_ssid)) }, singleLine = true)
            OutlinedTextField(secret, { secret = it.take(63); onWrite(null) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qr_password)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            Hint(R.string.nfc_wifi_hint)
        } else OutlinedTextField(text, { text = it.take(800); onWrite(null) }, Modifier.fillMaxWidth(), label = { Text(stringResource(kind.label)) })
        if (record != null) KeyValue(stringResource(R.string.nfc_size), "${NdefMessage(record).byteArrayLength} B")
        Button({ onWrite(if (waiting) null else NdefMessage(record)) }, Modifier.fillMaxWidth(), enabled = record != null) { Text(stringResource(if (waiting) R.string.cancel else R.string.nfc_write)) }
        if (waiting) { LinearProgressIndicator(Modifier.fillMaxWidth()); WarningText(R.string.nfc_wait) }
        if (result == R.string.nfc_written) Hint(result) else if (result != null) WarningText(result)
    }
}
