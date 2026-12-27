package de.jamdevlab.sensorium.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.Icons
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.shareText
import de.jamdevlab.sensorium.ui.theme.Spacing
import org.json.JSONArray
import org.json.JSONObject

class CheckItem(val text: String, val done: Boolean)
class Checklist(val name: String, val items: List<CheckItem>)

fun readChecklists(s: String): List<Checklist> = JSONArray(s).let { a ->
    List(a.length()) { i ->
        val o = a.getJSONObject(i); val items = o.getJSONArray("items")
        Checklist(o.getString("name"), List(items.length()) { n -> items.getJSONObject(n).run { CheckItem(getString("text"), getBoolean("done")) } })
    }
}

private fun writeChecklists(lists: List<Checklist>) =
    JSONArray(lists.map { l -> JSONObject().put("name", l.name).put("items", JSONArray(l.items.map { JSONObject().put("text", it.text).put("done", it.done) })) }).toString()

@Composable
fun ChecklistTool() {
    var stored by rememberPref("checklists", "[]")
    val lists = remember(stored) { readChecklists(stored) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val i = open?.takeIf { it < lists.size }
    val unnamed = stringResource(R.string.check_unnamed)
    /** Lists without a name and items disappear when they are left. */
    fun leave() { stored = writeChecklists(lists.filter { it.name.isNotBlank() || it.items.isNotEmpty() }); open = null }
    if (i != null) {
        BackHandler { leave() }
        ListPage(lists[i], unnamed, { l -> stored = writeChecklists(lists.toMutableList().also { it[i] = l }) }, { leave() }) { deleting = true }
        if (deleting) ConfirmDelete({ deleting = false }) { stored = writeChecklists(lists.filterIndexed { n, _ -> n != i }); open = null }
        return
    }
    Button({ stored = writeChecklists(listOf(Checklist("", emptyList())) + lists); open = 0 }) { Text(stringResource(R.string.check_new)) }
    if (lists.isEmpty()) Hint(R.string.check_empty)
    lists.forEachIndexed { n, l ->
        Card({ open = n }, Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.padding(Spacing.Card), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(l.name.ifBlank { unnamed }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${l.items.count { it.done }} / ${l.items.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ListPage(list: Checklist, unnamed: String, change: (Checklist) -> Unit, leave: () -> Unit, delete: () -> Unit) {
    val context = LocalContext.current
    var entry by rememberSaveable { mutableStateOf("") }
    var editing by rememberSaveable { mutableStateOf(false) }
    fun items(new: List<CheckItem>) = change(Checklist(list.name, new))
    fun add() { if (entry.isNotBlank()) { items(list.items + CheckItem(entry.trim(), false)); entry = "" } }
    OutlinedTextField(list.name, { change(Checklist(it.take(60), list.items)) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.check_name)) }, singleLine = true)
    Section {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                entry, { entry = it.take(200) }, Modifier.weight(1f), label = { Text(stringResource(R.string.check_item)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { add() },
            )
            FilledTonalButton({ add() }, enabled = entry.isNotBlank()) { Text(stringResource(R.string.check_add)) }
        }
        list.items.forEachIndexed { n, item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).toggleable(item.done, role = Role.Checkbox) { on -> items(list.items.toMutableList().also { it[n] = CheckItem(item.text, on) }) },
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    Checkbox(item.done, null)
                    Text(item.text, color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface, textDecoration = if (item.done) TextDecoration.LineThrough else null)
                }
                if (editing) IconButton({ items(list.items.filterIndexed { x, _ -> x != n }) }) { Icon(Icons.Close, stringResource(R.string.remove_item, item.text)) }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(leave) { Text(stringResource(R.string.done)) }
        FilledTonalButton({ items(list.items.map { CheckItem(it.text, false) }) }, enabled = list.items.any { it.done }) { Text(stringResource(R.string.check_reset)) }
        if (list.items.isNotEmpty()) {
            FilledTonalButton({ editing = !editing }) { Text(stringResource(if (editing) R.string.check_edit_done else R.string.edit)) }
            FilledTonalButton({ context.shareText(list.items.joinToString("\n", list.name.ifBlank { unnamed } + "\n") { (if (it.done) "[x] " else "[ ] ") + it.text }) }) { Text(stringResource(R.string.share)) }
        }
        TextButton(delete) { Text(stringResource(R.string.delete)) }
    }
}
