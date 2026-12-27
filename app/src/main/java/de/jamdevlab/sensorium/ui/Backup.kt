package de.jamdevlab.sensorium.ui

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.ui.tools.readChecklists
import de.jamdevlab.sensorium.ui.tools.readCounters
import de.jamdevlab.sensorium.ui.tools.readNotes
import de.jamdevlab.sensorium.ui.tools.readPlaces
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/** Counts since the last start of the phone, wrong at any later time. */
private val NOT_SAVED = setOf("steps_zero", "steps_since", "stopwatch_start", "stopwatch_collected", "stopwatch_laps")

/** Calibration that fits only the phone it was made on. */
private val ONE_PHONE = setOf("level_zero_x", "level_zero_y", "level_zero_edge", "ruler_scale", "sound_correction")

/** Values that a tool would crash on if they were damaged. */
private val CHECKS = mapOf<String, (String) -> Unit>(
    "notes" to { readNotes(it) }, "counters" to { readCounters(it) }, "places" to { readPlaces(it) }, "checklists" to { readChecklists(it) },
    "world_zones" to { zones -> zones.split(' ').filter { it.isNotEmpty() }.forEach { ZoneId.of(it) } },
)

private const val MAX_BACKUP = 5_000_000

fun backupText(prefs: SharedPreferences): String {
    val values = JSONObject()
    for ((key, v) in prefs.all) if (key !in NOT_SAVED && v != null) values.put(key, JSONObject().put("type", v::class.simpleName).put("value", if (v is Float) v.toDouble() else v))
    return JSONObject().put("app", "sensorium").put("format", 1).put("phone", Build.MODEL).put("values", values).toString(2)
}

/** The stored values of a backup, or null when [text] is not one. Nothing is changed yet. */
fun readBackup(text: String, known: Map<String, *>): Map<String, Any>? = try {
    val root = JSONObject(text)
    val values = root.getJSONObject("values")
    val samePhone = root.getString("phone") == Build.MODEL
    if (root.getString("app") != "sensorium" || root.getInt("format") != 1) null
    else values.keys().asSequence().filter { it !in NOT_SAVED && (samePhone || it !in ONE_PHONE) }.associateWith { key ->
        val o = values.getJSONObject(key)
        val v: Any = when (o.getString("type")) {
            "String" -> o.getString("value"); "Int" -> o.getInt("value"); "Long" -> o.getLong("value"); "Float" -> o.getDouble("value").toFloat(); "Boolean" -> o.getBoolean("value")
            else -> throw JSONException("type")
        }
        CHECKS[key]?.invoke(v as? String ?: throw JSONException(key))
        if (known[key]?.let { it::class != v::class } == true) throw JSONException(key)
        v
    }
} catch (_: JSONException) { null } catch (_: DateTimeException) { null }

fun restore(prefs: SharedPreferences, values: Map<String, Any>) = prefs.edit(commit = true) {
    for ((key, v) in values) when (v) { is String -> putString(key, v); is Int -> putInt(key, v); is Long -> putLong(key, v); is Float -> putFloat(key, v); is Boolean -> putBoolean(key, v) }
}

private fun Context.readText(uri: Uri): String = contentResolver.openInputStream(uri)?.reader()?.use { r ->
    buildString {
        val part = CharArray(8192)
        // A wrongly chosen video must not fill the memory; the cut text is then refused as not a backup.
        while (length <= MAX_BACKUP) { val n = r.read(part); if (n < 0) break; append(part, 0, n) }
    }
}.orEmpty()

/** Saves what the user entered to a file and brings it back, for example on a new phone. */
@Composable
fun BackupSection() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var found by remember { mutableStateOf<Map<String, Any>?>(null) }
    fun say(text: Int) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = try { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(backupText(context.prefs()).toByteArray()) } != null } } catch (_: IOException) { false }
            say(if (ok) R.string.saved else R.string.save_failed)
        }
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            found = try { withContext(Dispatchers.IO) { readBackup(context.readText(uri), context.prefs().all) } } catch (_: IOException) { null }
            if (found == null) say(R.string.backup_invalid)
        }
    }
    Section(R.string.backup) {
        Hint(R.string.backup_hint)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ saver.launch("sensorium-${LocalDate.now()}.json") }) { Text(stringResource(R.string.backup_save)) }
            // File managers disagree about the type of .json files.
            FilledTonalButton({ opener.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.backup_restore)) }
        }
    }
    found?.let { values ->
        AlertDialog(
            { found = null },
            // Screens hold the old values, so the app starts over.
            confirmButton = { TextButton({ restore(context.prefs(), values); found = null; activity?.recreate() }) { Text(stringResource(R.string.backup_restore)) } },
            dismissButton = { TextButton({ found = null }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.backup_question)) },
            text = { Text(stringResource(R.string.backup_replace)) },
        )
    }
}
