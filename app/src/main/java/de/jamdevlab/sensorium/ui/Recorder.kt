package de.jamdevlab.sensorium.ui

import android.content.ClipData
import android.content.Intent
import android.os.VibrationEffect
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Sample
import de.jamdevlab.sensorium.core.Sampler
import de.jamdevlab.sensorium.core.csvHeader
import de.jamdevlab.sensorium.core.csvLine
import de.jamdevlab.sensorium.core.parseCsvLine
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.device.rememberBeeper
import de.jamdevlab.sensorium.device.vibrator
import de.jamdevlab.sensorium.ui.tools.ConfirmDelete
import java.io.File
import java.io.IOException
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private suspend fun readRecording(file: File): List<Sample> = withContext(Dispatchers.IO) {
    if (file.exists()) file.readLines().mapNotNull { parseCsvLine(it) } else emptyList()
}

/**
 * Records [value] to a CSV file and watches a limit, both while the tool is on screen.
 * [key] names the file. Starting again continues it, so nothing is lost until the user deletes it.
 */
@Composable
fun RecordSection(key: String, unit: String, value: Double?, decimals: Int, quietAlarm: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = remember { File(context.filesDir, "recordings/$key.csv") }
    val current by rememberUpdatedState(value)
    val samples = remember { mutableStateListOf<Sample>() }
    var loaded by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf(false) }
    var interval by rememberPref("record_interval", 1)
    var ask by remember { mutableStateOf(false) }
    fun failed() = Toast.makeText(context, R.string.save_failed, Toast.LENGTH_LONG).show()
    LaunchedEffect(Unit) { try { samples += readRecording(file) } catch (_: IOException) { failed() }; loaded = true }
    WhileVisible(recording, interval) {
        if (!recording) return@WhileVisible
        val sampler = Sampler(interval * 1000L)
        // Polling also counts readings that do not change, which would not trigger anything.
        while (true) {
            delay(100)
            val sample = sampler.add(System.currentTimeMillis(), current ?: continue) ?: continue
            try {
                withContext(Dispatchers.IO) {
                    file.parentFile?.mkdirs()
                    if (!file.exists()) file.writeText(csvHeader(unit) + "\n")
                    file.appendText(csvLine(sample, ZoneId.systemDefault()) + "\n")
                }
                samples += sample
            } catch (_: IOException) {
                recording = false; failed()
            }
        }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            val ok = try { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri, "wt")?.use { out -> file.inputStream().use { it.copyTo(out) } } != null } } catch (_: IOException) { false }
            Toast.makeText(context, if (ok) R.string.saved else R.string.save_failed, Toast.LENGTH_SHORT).show()
        }
    }
    Section(R.string.record) {
        if (samples.isNotEmpty()) {
            Stats(R.string.min to num(samples.minOf { it.min }, decimals), R.string.average to num(samples.map { it.average }.average(), decimals), R.string.max to num(samples.maxOf { it.max }, decimals))
            // More points than the chart has pixels only cost time.
            HistoryChart(samples.chunked(samples.size / 200 + 1) { part -> part.map { it.average }.average().toFloat() }, 0.1f, unit, decimals)
            KeyValue(stringResource(R.string.record_lines), "${samples.size}")
        }
        if (!recording) Choice(listOf(1, 10, 60), interval, { "$it s" }) { interval = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ recording = !recording }, enabled = loaded) { Text(stringResource(if (recording) R.string.stop else if (samples.isEmpty()) R.string.start else R.string.resume)) }
            if (samples.isNotEmpty() && !recording) {
                FilledTonalButton({ saver.launch("sensorium-$key.csv") }) { Text(stringResource(R.string.save)) }
                IconButton({
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                    val send = Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    send.clipData = ClipData.newRawUri(null, uri)
                    context.startOther(Intent.createChooser(send, null))
                }) { Icon(Icons.Share, stringResource(R.string.share)) }
                IconButton({ ask = true }) { Icon(Icons.Trash, stringResource(R.string.delete)) }
            }
        }
        Hint(R.string.record_hint)
    }
    if (ask) ConfirmDelete({ ask = false }) { if (file.delete()) samples.clear() else failed() }
    AlarmSection(key, unit, value, quietAlarm)
}

@Composable
private fun AlarmSection(key: String, unit: String, value: Double?, quiet: Boolean) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(false) }
    var above by rememberPref("alarm_above_$key", true)
    var limitText by rememberPref("alarm_limit_$key", "")
    val limit = parseNumber(limitText)
    val alarm = on && limit != null && value != null && if (above) value > limit else value < limit
    val beeper = rememberBeeper()
    WhileVisible(alarm) {
        while (alarm) {
            if (quiet) context.vibrator.vibrate(VibrationEffect.createOneShot(400, VibrationEffect.DEFAULT_AMPLITUDE)) else beeper.high()
            delay(2000)
        }
    }
    Section(R.string.alarm) {
        SwitchRow(R.string.alarm_on, on) { on = it }
        if (on) {
            Choice(listOf(true, false), above, { stringResource(if (it) R.string.alarm_above else R.string.alarm_below) }) { above = it }
            NumberField(R.string.alarm_limit, limitText, suffix = unit, error = limitText.isNotEmpty() && limit == null, signed = true) { limitText = it }
            if (alarm) WarningText(R.string.alarm_now)
            Hint(if (quiet) R.string.alarm_hint_quiet else R.string.alarm_hint)
        }
    }
}
