package de.jamdevlab.sensorium.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.turn
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.shareText
import org.json.JSONArray
import org.json.JSONObject

private class Counter(val name: String, val value: Int)

private fun readCounters(s: String): List<Counter> = JSONArray(s).let { a -> List(a.length()) { a.getJSONObject(it).run { Counter(getString("name"), getInt("value")) } } }
private fun writeCounters(list: List<Counter>) = JSONArray(list.map { JSONObject().put("name", it.name).put("value", it.value) }).toString()

@Composable
fun CounterTool() {
    var stored by rememberPref("counters", """[{"name":"","value":0}]""")
    val list = remember(stored) { readCounters(stored) }
    fun change(i: Int, c: Counter) { stored = writeCounters(list.toMutableList().also { it[i] = c }) }
    val haptics = LocalHapticFeedback.current
    var deleting by remember { mutableStateOf<Int?>(null) }
    list.forEachIndexed { i, c ->
        Section {
            OutlinedTextField(c.name, { change(i, Counter(it.take(40), c.value)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.counter_name)) }, singleLine = true)
            BigValue("${c.value}", turn = c.value)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ change(i, Counter(c.name, c.value - 1)) }, Modifier.height(56.dp)) { Text("−", style = MaterialTheme.typography.headlineSmall) }
                Button({ haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); change(i, Counter(c.name, c.value + 1)) }, Modifier.weight(1f).height(56.dp)) { Text("+", style = MaterialTheme.typography.headlineSmall) }
            }
            Row {
                TextButton({ change(i, Counter(c.name, 0)) }) { Text(stringResource(R.string.reset)) }
                if (list.size > 1) TextButton({ deleting = i }) { Text(stringResource(R.string.delete)) }
            }
        }
    }
    OutlinedButton({ stored = writeCounters(list + Counter("", 0)) }) { Text(stringResource(R.string.counter_add)) }
    deleting?.let { i -> ConfirmDelete({ deleting = null }) { stored = writeCounters(list.filterIndexed { j, _ -> j != i }) } }
}

@Composable
fun ConfirmDelete(close: () -> Unit, delete: () -> Unit) = AlertDialog(
    close,
    confirmButton = { TextButton({ delete(); close() }) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } },
    title = { Text(stringResource(R.string.delete_question)) },
)

private fun readNotes(s: String): List<String> = JSONArray(s).let { a -> List(a.length()) { a.getString(it) } }

@Composable
fun NotesTool() {
    var stored by rememberPref("notes", "[]")
    val notes = remember(stored) { readNotes(stored) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val i = open?.takeIf { it < notes.size }
    /** Empty notes disappear when they are left. */
    fun leave() { stored = JSONArray(notes.filter { it.isNotBlank() }).toString(); open = null }
    if (i == null) {
        Button({ stored = JSONArray(listOf("") + notes).toString(); open = 0 }) { Text(stringResource(R.string.note_new)) }
        if (notes.isEmpty()) Hint(R.string.note_empty)
        notes.forEachIndexed { n, text ->
            Card({ open = n }, Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Text(text.trim().ifEmpty { "…" }, Modifier.padding(16.dp), maxLines = 3)
            }
        }
        return
    }
    BackHandler { leave() }
    OutlinedTextField(notes[i], { t -> stored = JSONArray(notes.toMutableList().also { it[i] = t }).toString() }, Modifier.fillMaxWidth(), minLines = 10, label = { Text(stringResource(R.string.note_text)) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ leave() }) { Text(stringResource(R.string.done)) }
        FilledTonalButton({ context.shareText(notes[i]) }, enabled = notes[i].isNotBlank()) { Text(stringResource(R.string.share)) }
        TextButton({ deleting = true }) { Text(stringResource(R.string.delete)) }
    }
    if (deleting) ConfirmDelete({ deleting = false }) { stored = JSONArray(notes.filterIndexed { j, _ -> j != i }).toString(); open = null }
}
