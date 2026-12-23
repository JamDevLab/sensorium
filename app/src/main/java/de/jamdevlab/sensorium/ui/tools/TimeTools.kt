package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.Intent
import android.os.SystemClock
import android.provider.AlarmClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.CIVIL_TWILIGHT
import de.jamdevlab.sensorium.core.GOLDEN_HOUR
import de.jamdevlab.sensorium.core.formatDuration
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.core.moonLight
import de.jamdevlab.sensorium.core.moonPhase
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.sunDay
import de.jamdevlab.sensorium.device.lastPosition
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.Icons
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.startOther
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Stores the start time instead of counting, so it keeps running when the app is closed. */
@Composable
fun StopwatchTool() {
    // elapsedRealtime does not jump with time changes, but starts again at a reboot: then the running part is dropped.
    var startedAt by rememberPref("stopwatch_start", 0L)
    var collected by rememberPref("stopwatch_collected", 0L)
    var laps by rememberPref("stopwatch_laps", "")
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) { if (startedAt > SystemClock.elapsedRealtime()) startedAt = 0 }
    val running = startedAt > 0
    if (running) WhileVisible { while (true) withFrameMillis { now = SystemClock.elapsedRealtime() } }
    val total = collected + if (running) (now - startedAt).coerceAtLeast(0) else 0
    BigValue(formatDuration(total))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({
            val t = SystemClock.elapsedRealtime()
            if (running) { collected += t - startedAt; startedAt = 0 } else { now = t; startedAt = t }
        }, Modifier.weight(1f)) { Text(stringResource(if (running) R.string.stop else R.string.start)) }
        OutlinedButton({
            if (running) laps = (laps.split(' ').filter { it.isNotEmpty() } + "$total").joinToString(" ") else { collected = 0; laps = "" }
        }, Modifier.weight(1f), enabled = running || total > 0) { Text(stringResource(if (running) R.string.stopwatch_lap else R.string.reset)) }
    }
    val list = laps.split(' ').mapNotNull { it.toLongOrNull() }
    if (list.isNotEmpty()) Section {
        list.indices.reversed().forEach { i -> KeyValue("${i + 1}   ${formatDuration(list[i])}", "+${formatDuration(list[i] - (list.getOrNull(i - 1) ?: 0))}") }
    }
}

/** Hands over to the clock app: its alarm rings reliably, also when this app is closed. */
@Composable
fun TimerTool() {
    val context = LocalContext.current
    var minutes by rememberSaveable { mutableStateOf("5") }
    var seconds by rememberSaveable { mutableStateOf("0") }
    var label by rememberSaveable { mutableStateOf("") }
    val length = (minutes.ifEmpty { "0" }.toIntOrNull() ?: -10_000) * 60L + (seconds.ifEmpty { "0" }.toIntOrNull() ?: -1_000_000)
    val valid = length in 1..86_400
    fun start(s: Int) = context.startOther(
        Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, s).putExtra(AlarmClock.EXTRA_SKIP_UI, false).putExtra(AlarmClock.EXTRA_MESSAGE, label),
    )
    Section(R.string.timer_quick) {
        Choice(listOf(1, 3, 5, 10, 15, 20, 30, 45, 60), null, { "$it min" }) { start(it * 60) }
    }
    Section(R.string.timer_custom) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(R.string.minutes, minutes, Modifier.weight(1f), error = !valid) { minutes = it }
            NumberField(R.string.seconds, seconds, Modifier.weight(1f), error = !valid) { seconds = it }
        }
        OutlinedTextField(label, { label = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.timer_label)) }, singleLine = true)
        Button({ start(length.toInt()) }, Modifier.fillMaxWidth(), enabled = valid) { Text(stringResource(R.string.start)) }
        Hint(R.string.timer_hint)
    }
}

@Composable
fun WorldClockTool() {
    var zones by rememberPref("world_zones", "Europe/London America/New_York Asia/Tokyo")
    var search by rememberSaveable { mutableStateOf("") }
    var now by remember { mutableStateOf(Instant.now()) }
    WhileVisible { while (true) { now = Instant.now(); delay(1000 - System.currentTimeMillis() % 1000) } }
    val local = ZoneId.systemDefault()
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    fun city(id: String) = id.substringAfterLast('/').replace('_', ' ')
    BigValue(now.atZone(local).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM)), caption = "${city(local.id)} · ${now.atZone(local).format(date)}")
    val chosen = zones.split(' ').filter { it.isNotEmpty() }
    chosen.forEach { id ->
        val there = now.atZone(ZoneId.of(id))
        val difference = (there.offset.totalSeconds - now.atZone(local).offset.totalSeconds) / 3600.0
        Section {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(city(id), style = MaterialTheme.typography.titleMedium)
                    Text("${there.format(date)} · ${if (difference >= 0) "+" else ""}${formatNumber(difference)} h", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(there.format(time), style = MaterialTheme.typography.headlineSmall)
                IconButton({ zones = (chosen - id).joinToString(" ") }) { Icon(Icons.Close, stringResource(R.string.remove_item, city(id))) }
            }
        }
    }
    Section(R.string.clock_add) {
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.clock_search)) }, singleLine = true)
        if (search.length >= 2) {
            val all = remember { ZoneId.getAvailableZoneIds().filter { '/' in it && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }.sorted() }
            val hits = all.filter { it.replace('_', ' ').contains(search.trim(), true) && it !in chosen }.take(6)
            hits.forEach { id -> TextButton({ zones = (chosen + id).joinToString(" "); search = "" }) { Text(id.replace('_', ' ')) } }
            if (hits.isEmpty()) Hint(R.string.nothing_found)
        }
    }
}

@Composable
fun SunTool() {
    var lat by rememberPref("sun_lat", "")
    var lon by rememberPref("sun_lon", "")
    var day by rememberSaveable { mutableIntStateOf(0) }
    val date = LocalDate.now().plusDays(day.toLong())
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())
    fun text(i: Instant?) = i?.let { time.format(it) } ?: "–"
    val la = latitude(lat)
    val lo = longitude(lon)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton({ day-- }) { Icon(Icons.Back, stringResource(R.string.day_before)) }
        Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        FilledTonalIconButton({ day++ }) { Icon(Icons.Forward, stringResource(R.string.day_after)) }
    }
    if (la != null && lo != null) Section(R.string.sun) {
        val sun = sunDay(date, la, lo)
        val civil = sunDay(date, la, lo, CIVIL_TWILIGHT)
        val golden = sunDay(date, la, lo, GOLDEN_HOUR)
        if (sun.rise == null || sun.set == null) Hint(if (sun.alwaysUp) R.string.sun_always else R.string.sun_never)
        else {
            Stats(R.string.sun_rise to text(sun.rise), R.string.sun_noon to text(sun.noon), R.string.sun_set to text(sun.set))
            KeyValue(stringResource(R.string.sun_length), formatDuration(sun.set.toEpochMilli() - sun.rise.toEpochMilli(), false).dropLast(3) + " h")
        }
        KeyValue(stringResource(R.string.sun_twilight), "${text(civil.rise)} / ${text(civil.set)}")
        if (golden.rise != null) KeyValue(stringResource(R.string.sun_golden), "${text(golden.rise)} / ${text(golden.set)}")
    }
    Section(R.string.moon) {
        val phase = moonPhase(date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant())
        val lit = Color(0xFFF4EBCB); val dark = Color(0xFF3A3D45)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(72.dp)) {
                val r = size.minDimension / 2
                drawCircle(dark, r)
                // The terminator is half an ellipse; seen from the north the waxing moon is lit on the right.
                val waxing = phase < 0.5
                val k = cos(2 * PI * phase).toFloat()
                val path = Path()
                for (i in 0..40) { val y = -1 + i / 20f; val x = sqrt(1 - y * y) * (if (waxing) 1 else -1); if (i == 0) path.moveTo(r + x * r, r + y * r) else path.lineTo(r + x * r, r + y * r) }
                for (i in 40 downTo 0) { val y = -1 + i / 20f; val x = sqrt(1 - y * y) * k * (if (waxing) 1 else -1); path.lineTo(r + x * r, r + y * r) }
                drawPath(path, lit)
            }
            Column {
                Text(stringArrayResource(R.array.moon_phases)[((phase + 1 / 16.0) * 8).toInt() % 8], style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.moon_light, (moonLight(phase) * 100).roundToInt()))
            }
        }
    }
    PlaceSection(lat, lon) { a, b -> lat = a; lon = b }
}

fun latitude(text: String) = parseNumber(text)?.takeIf { it in -90.0..90.0 }
fun longitude(text: String) = parseNumber(text)?.takeIf { it in -180.0..180.0 }

/** Coordinates typed in or taken from the last known position. */
@Composable
fun PlaceSection(lat: String, lon: String, onPlace: (String, String) -> Unit) {
    val context = LocalContext.current
    var missing by remember { mutableStateOf(false) }
    val locate = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val p = context.lastPosition()
        missing = p == null
        if (p != null) onPlace(formatNumber(Math.round(p.latitude * 1000) / 1000.0), formatNumber(Math.round(p.longitude * 1000) / 1000.0))
    }
    Section(R.string.sun_place) {
        if (latitude(lat) == null || longitude(lon) == null) Hint(R.string.sun_place_hint)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(R.string.latitude, lat, Modifier.weight(1f), error = lat.isNotEmpty() && latitude(lat) == null, signed = true) { onPlace(it, lon) }
            NumberField(R.string.longitude, lon, Modifier.weight(1f), error = lon.isNotEmpty() && longitude(lon) == null, signed = true) { onPlace(lat, it) }
        }
        FilledTonalButton({ locate.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) }) { Text(stringResource(R.string.sun_locate)) }
        if (missing) WarningText(R.string.no_position)
    }
}
