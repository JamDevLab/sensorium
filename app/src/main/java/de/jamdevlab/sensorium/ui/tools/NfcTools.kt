package de.jamdevlab.sensorium.ui.tools

import android.content.Intent
import android.net.Uri
import android.nfc.FormatException
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.nfc.tech.NfcA
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import de.jamdevlab.sensorium.core.parseCoordinates
import de.jamdevlab.sensorium.core.parseWifiConfig
import de.jamdevlab.sensorium.core.password
import de.jamdevlab.sensorium.core.vCard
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

private class TagInfo(val id: String, val techs: String, val details: List<Pair<String, String>>, val size: String?, val writable: Boolean?, val lockable: Boolean, val records: List<String>, val message: NdefMessage?, val link: Uri?)

private fun Tag.hexId() = id.joinToString(":") { "%02X".format(Locale.ROOT, it) }

/** What an app may be opened for. Anything else on a foreign tag stays text. */
private val OPENABLE = setOf("http", "https", "tel", "mailto", "sms", "geo")

// First byte of a 7 byte ID, assigned by ISO/IEC 7816-6.
private val CHIP_MAKERS = mapOf(0x02 to "STMicroelectronics", 0x04 to "NXP", 0x05 to "Infineon", 0x07 to "Texas Instruments")

private fun readTag(tag: Tag): TagInfo {
    val ndef = Ndef.get(tag)
    val records = ndef?.cachedNdefMessage?.records.orEmpty().mapNotNull { r ->
        val uri = r.toUri()
        when {
            uri != null -> uri.toString()
            r.tnf == NdefRecord.TNF_EMPTY -> null
            r.toMimeType() == WSC_TYPE -> parseWifiConfig(r.payload)?.let { (name, password) -> "Wi-Fi: $name\n$password" } ?: WSC_TYPE
            r.tnf == NdefRecord.TNF_WELL_KNOWN && r.type.contentEquals(NdefRecord.RTD_TEXT) && r.payload.isNotEmpty() -> {
                // The first byte holds the charset flag and the length of the language code.
                val status = r.payload[0].toInt()
                val skip = (1 + (status and 0x3F)).coerceAtMost(r.payload.size)
                String(r.payload, skip, r.payload.size - skip, if (status and 0x80 == 0) Charsets.UTF_8 else Charsets.UTF_16)
            }
            else -> "${String(r.type, Charsets.US_ASCII)}: ${String(r.payload, Charsets.UTF_8).filter { it == '\n' || !it.isISOControl() }}"
        }
    }
    val details = listOfNotNull(
        CHIP_MAKERS[tag.id.firstOrNull()?.toInt()]?.takeIf { tag.id.size == 7 }?.let { "Chip" to it },
        NfcA.get(tag)?.let { "ATQA / SAK" to it.atqa.reversed().joinToString("") { b -> "%02X".format(Locale.ROOT, b) } + " / %02X".format(Locale.ROOT, it.sak) },
        ndef?.let { "NDEF" to it.type.substringAfterLast('.') },
    )
    val message = ndef?.cachedNdefMessage
    return TagInfo(
        tag.hexId(), tag.techList.joinToString(", ") { it.substringAfterLast('.') }, details, ndef?.let { "${message?.byteArrayLength ?: 0} / ${it.maxSize} B" },
        ndef?.isWritable, ndef?.canMakeReadOnly() == true && ndef.isWritable, records, message?.takeIf { records.isNotEmpty() },
        message?.records?.firstNotNullOfOrNull { r -> r.toUri()?.takeIf { it.scheme?.lowercase() in OPENABLE } },
    )
}

/** Something to do with the next tag. [id] limits it to the tag that was read before. */
private class Job(val id: String? = null, val run: (Tag) -> Int)

@Composable
fun NfcTool() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val adapter = remember { NfcAdapter.getDefaultAdapter(context) } ?: return Missing(R.string.missing_nfc)
    var enabled by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf<TagInfo?>(null) }
    var writing by rememberSaveable { mutableStateOf(false) }
    // Set by the button and used once, so that no tag is overwritten by accident.
    var job by remember { mutableStateOf<Job?>(null) }
    var locking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Int?>(null) }
    val current by rememberUpdatedState(job)
    LifecycleResumeEffect(adapter) {
        enabled = adapter.isEnabled
        if (activity != null) adapter.enableReaderMode(
            activity, { tag ->
                val todo = current
                job = null
                result = when {
                    todo == null -> { info = readTag(tag); null }
                    todo.id != null && todo.id != tag.hexId() -> R.string.nfc_other
                    else -> todo.run(tag)
                }
            },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V, null,
        )
        onPauseOrDispose { if (activity != null) adapter.disableReaderMode(activity) }
    }
    if (!enabled) return Section {
        Hint(R.string.nfc_off)
        Button({ context.startOther(Intent(Settings.ACTION_NFC_SETTINGS)) }) { Text(stringResource(R.string.nfc_settings)) }
    }
    Choice(listOf(false, true), writing, { stringResource(if (it) R.string.nfc_write else R.string.nfc_read) }) { writing = it; job = null; result = null }
    if (writing) NfcWriter { m -> result = null; job = m?.let { Job { tag -> writeTag(tag, it) } } }
    val r = result
    if (job != null || r != null) Section {
        if (job != null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            WarningText(R.string.nfc_wait)
            TextButton({ job = null }) { Text(stringResource(R.string.cancel)) }
        } else if (r == R.string.nfc_written || r == R.string.nfc_lock_done) Hint(r) else if (r != null) WarningText(r)
    }
    if (writing) return
    Section { Hint(R.string.nfc_hint) }
    info?.let { t ->
        Section(R.string.nfc_tag) {
            KeyValue("ID", t.id)
            KeyValue(stringResource(R.string.nfc_tech), t.techs)
            t.details.forEach { (name, value) -> KeyValue(name, value) }
            if (t.size != null) KeyValue(stringResource(R.string.nfc_memory), t.size)
            if (t.writable != null) KeyValue(stringResource(R.string.nfc_writable), stringResource(if (t.writable) R.string.yes else R.string.no))
        }
        if (t.records.isNotEmpty()) Section(R.string.nfc_content) {
            SelectionContainer { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { t.records.forEach { Text(it) } } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ context.copyText(t.records.joinToString("\n")) }) { Text(stringResource(R.string.copy)) }
                if (t.link != null) FilledTonalButton({ context.startOther(Intent(Intent.ACTION_VIEW, t.link)) }) { Text(stringResource(R.string.open)) }
            }
        }
        if (t.message != null || t.writable == true) Section(R.string.nfc_more) {
            if (t.message != null) FilledTonalButton({ result = null; job = Job { writeTag(it, t.message) } }) { Text(stringResource(R.string.nfc_clone)) }
            if (t.writable == true) FilledTonalButton({ result = null; job = Job(t.id) { writeTag(it, NdefMessage(NdefRecord(NdefRecord.TNF_EMPTY, null, null, null))) } }) { Text(stringResource(R.string.nfc_erase)) }
            if (t.lockable) TextButton({ locking = true }) { Text(stringResource(R.string.nfc_lock)) }
            Hint(R.string.nfc_more_hint)
        }
        if (locking) AlertDialog(
            { locking = false },
            confirmButton = { TextButton({ locking = false; result = null; job = Job(t.id, ::lockTag) }) { Text(stringResource(R.string.nfc_lock)) } },
            dismissButton = { TextButton({ locking = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.nfc_lock_question)) }, text = { Text(stringResource(R.string.nfc_lock_text)) },
        )
    }
}

/** Runs [work] on a tag that may be taken away at any time. */
private fun attempt(work: () -> Int): Int = try {
    work()
} catch (_: IOException) {
    R.string.nfc_failed
} catch (_: FormatException) {
    R.string.nfc_failed
} catch (_: SecurityException) {
    // The tag was taken away and another one came in between.
    R.string.nfc_failed
}

/** Writes [message] and returns the text that tells how it went. */
private fun writeTag(tag: Tag, message: NdefMessage): Int = attempt {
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
}

private fun lockTag(tag: Tag): Int = attempt {
    Ndef.get(tag)?.use { it.connect(); if (it.makeReadOnly()) R.string.nfc_lock_done else R.string.nfc_failed } ?: R.string.nfc_unsupported
}

private enum class TagContent(val label: Int, val keyboard: KeyboardType = KeyboardType.Text) {
    LINK(R.string.nfc_link, KeyboardType.Uri), TEXT(R.string.text), WIFI(R.string.qr_wifi), CONTACT(R.string.nfc_contact), PHONE(R.string.nfc_phone, KeyboardType.Phone),
    SMS(R.string.nfc_sms, KeyboardType.Phone), MAIL(R.string.nfc_mail, KeyboardType.Email), PLACE(R.string.place_title),
}

@Composable
private fun NfcWriter(onWrite: (NdefMessage?) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(TagContent.LINK) }
    var text by rememberSaveable { mutableStateOf("https://") }
    var extra by rememberSaveable { mutableStateOf("") }
    var mail by rememberSaveable { mutableStateOf("") }
    // Not rememberSaveable: that would write the password to disk.
    var secret by remember { mutableStateOf("") }
    val value = text.trim()
    val record = if (value.isEmpty()) null else when (kind) {
        TagContent.LINK -> value.toUri().takeIf { !it.scheme.isNullOrEmpty() && it.schemeSpecificPart.trim('/').isNotEmpty() }?.let { NdefRecord.createUri(it) }
        TagContent.TEXT -> NdefRecord.createTextRecord(null, text)
        TagContent.WIFI -> if (secret.isNotEmpty() && secret.length < 8) null else NdefRecord.createMime(WSC_TYPE, wifiConfig(text, secret))
        TagContent.CONTACT -> if (extra.isBlank() && mail.isBlank()) null else NdefRecord.createMime("text/vcard", vCard(value, extra, mail).toByteArray())
        TagContent.PHONE -> NdefRecord.createUri(Uri.fromParts("tel", value, null))
        TagContent.SMS -> NdefRecord.createUri("sms:${Uri.encode(value, "+")}?body=${Uri.encode(extra)}")
        TagContent.MAIL -> if ('@' !in value) null else NdefRecord.createUri("mailto:${Uri.encode(value, "@+")}")
        TagContent.PLACE -> parseCoordinates(value)?.let { NdefRecord.createUri("geo:${it.lat},${it.lon}") }
    }
    @Composable
    fun Field(content: String, label: Int, keyboard: KeyboardType, limit: Int, onChange: (String) -> Unit) = OutlinedTextField(
        content, { onChange(it.take(limit)); onWrite(null) }, Modifier.fillMaxWidth(), label = { Text(stringResource(label)) }, keyboardOptions = KeyboardOptions(keyboardType = keyboard),
    )
    Section {
        Choice(TagContent.entries, kind, { stringResource(it.label) }) { k ->
            if (k != kind) { text = if (k == TagContent.LINK) "https://" else ""; extra = ""; mail = ""; secret = "" }
            kind = k; onWrite(null)
        }
        when (kind) {
            TagContent.WIFI -> {
                Field(text, R.string.qr_ssid, KeyboardType.Text, 32) { text = it }
                Field(secret, R.string.qr_password, KeyboardType.Password, 63) { secret = it }
                Hint(R.string.nfc_wifi_hint)
            }
            TagContent.CONTACT -> {
                Field(text, R.string.name, KeyboardType.Text, 100) { text = it }
                Field(extra, R.string.nfc_phone, KeyboardType.Phone, 40) { extra = it }
                Field(mail, R.string.nfc_mail, KeyboardType.Email, 100) { mail = it }
            }
            TagContent.SMS -> {
                Field(text, R.string.nfc_phone, KeyboardType.Phone, 40) { text = it }
                Field(extra, R.string.text, KeyboardType.Text, 400) { extra = it }
            }
            TagContent.PLACE -> { Field(text, R.string.coordinates, KeyboardType.Text, 500) { text = it }; Hint(R.string.place_type_hint) }
            else -> Field(text, kind.label, kind.keyboard, 800) { text = it }
        }
        if (record != null) KeyValue(stringResource(R.string.nfc_size), "${NdefMessage(record).byteArrayLength} B")
        Button({ if (record != null) onWrite(NdefMessage(record)) }, Modifier.fillMaxWidth(), enabled = record != null) { Text(stringResource(R.string.nfc_write)) }
    }
}
