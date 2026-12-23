package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.GeoPoint
import de.jamdevlab.sensorium.core.SprintTimer
import de.jamdevlab.sensorium.core.altitude
import de.jamdevlab.sensorium.core.bearing
import de.jamdevlab.sensorium.core.compassPoint
import de.jamdevlab.sensorium.core.distanceMeters
import de.jamdevlab.sensorium.core.heading
import de.jamdevlab.sensorium.core.localMetres
import de.jamdevlab.sensorium.core.outline
import de.jamdevlab.sensorium.core.polygonArea
import de.jamdevlab.sensorium.core.toDms
import de.jamdevlab.sensorium.core.turn
import de.jamdevlab.sensorium.device.gpsFlow
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.device.locations
import de.jamdevlab.sensorium.device.satelliteFlow
import de.jamdevlab.sensorium.device.sensorState
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.shareText
import de.jamdevlab.sensorium.ui.startOther
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun GpsGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)) return Missing(R.string.missing_gps)
    PermissionGate(Manifest.permission.ACCESS_FINE_LOCATION, R.string.why_location) {
        var on by remember { mutableStateOf(true) }
        LifecycleResumeEffect(Unit) { on = context.locations.isProviderEnabled(LocationManager.GPS_PROVIDER); onPauseOrDispose { } }
        if (on) content() else Section {
            Hint(R.string.gps_off)
            Button({ context.startOther(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text(stringResource(R.string.gps_settings)) }
        }
    }
}

@Composable
fun LocationTool() = GpsGate {
    val context = LocalContext.current
    val position by remember { context.gpsFlow() }.collectAsStateWithLifecycle(null)
    val satellites by remember { context.satelliteFlow() }.collectAsStateWithLifecycle(null)
    var saved by rememberPref("saved_place", "")
    val p = position
    val target = saved.split(' ').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }
    if (p == null) Section { LinearProgressIndicator(Modifier.fillMaxWidth()); Hint(R.string.gps_wait) }
    else {
        val decimal = String.format(Locale.ROOT, "%.6f, %.6f", p.latitude, p.longitude)
        Section(R.string.location_position) {
            SelectionContainer {
                Column {
                    Text(decimal, style = MaterialTheme.typography.headlineSmall)
                    Text(toDms(p.latitude, "N", "S"), style = MaterialTheme.typography.bodyLarge)
                    Text(toDms(p.longitude, stringResource(R.string.east_letter), "W"), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ context.copyText(decimal) }) { Text(stringResource(R.string.copy)) }
                FilledTonalButton({ context.shareText("geo:${decimal.replace(" ", "")}") }) { Text(stringResource(R.string.share)) }
                FilledTonalButton({ context.startOther(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${decimal.replace(" ", "")}?q=${decimal.replace(" ", "")}"))) }) { Text(stringResource(R.string.map)) }
            }
        }
        Section {
            KeyValue(stringResource(R.string.accuracy), "± ${num(p.accuracy, 0)} m")
            if (p.hasAltitude()) KeyValue(stringResource(R.string.location_altitude), "${num(p.altitude, 0)} m")
            if (p.hasSpeed()) KeyValue(stringResource(R.string.speed), "${num(p.speed * 3.6)} km/h")
        }
    }
    satellites?.let { (used, visible) -> Section { KeyValue(stringResource(R.string.location_satellites), stringResource(R.string.location_satellites_value, used, visible)) } }
    Section(R.string.place_title) {
        if (target == null) Hint(R.string.place_hint)
        else if (p != null) {
            val meters = distanceMeters(p.latitude, p.longitude, target[0], target[1])
            val direction = bearing(p.latitude, p.longitude, target[0], target[1])
            BigValue(if (meters < 1000) num(meters, 0) else num(meters / 1000, 2), if (meters < 1000) "m" else "km", "${direction.roundToInt() % 360}° ${stringArrayResource(R.array.compass_points)[compassPoint(direction)]}")
            if (context.hasSensor(Sensor.TYPE_ROTATION_VECTOR)) DirectionArrow(direction, p)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ if (p != null) saved = "${p.latitude} ${p.longitude}" }, enabled = p != null) { Text(stringResource(R.string.place_save)) }
            if (target != null) TextButton({ saved = "" }) { Text(stringResource(R.string.delete)) }
        }
    }
}

/** Arrow to the saved place, relative to the way the phone points. */
@Composable
private fun DirectionArrow(bearing: Double, at: Location) {
    val reading by sensorState(Sensor.TYPE_ROTATION_VECTOR)
    val r = reading ?: return
    val matrix = remember { FloatArray(9) }
    SensorManager.getRotationMatrixFromVector(matrix, r.values)
    val declination = remember(at) { GeomagneticField(at.latitude.toFloat(), at.longitude.toFloat(), at.altitude.toFloat(), at.time).declination }
    val angle = turn(heading(matrix) + declination, bearing).toFloat()
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(120.dp)) {
            rotate(angle) {
                drawPath(Path().apply { moveTo(center.x, 0f); lineTo(size.width * 0.8f, size.height * 0.9f); lineTo(center.x, size.height * 0.7f); lineTo(size.width * 0.2f, size.height * 0.9f); close() }, color)
            }
        }
    }
}

@Composable
fun SpeedometerTool() = GpsGate {
    val context = LocalContext.current
    var miles by rememberPref("speed_mph", false)
    var last by remember { mutableStateOf<Location?>(null) }
    var top by remember { mutableFloatStateOf(0f) }
    var distance by remember { mutableDoubleStateOf(0.0) }
    var movingMs by remember { mutableLongStateOf(0L) }
    var sprint by remember { mutableStateOf(SprintTimer(100 / 3.6)) }
    WhileVisible {
        last = null
        context.gpsFlow().collect { p ->
            val prev = last
            last = p
            if (!p.hasSpeed()) return@collect
            top = maxOf(top, p.speed)
            sprint.add(p.elapsedRealtimeNanos / 1_000_000, p.speed.toDouble())
            // Below 0.5 m/s the position only jitters; adding that up would invent a distance.
            if (prev != null && p.speed > 0.5f && p.accuracy < 30) {
                distance += prev.distanceTo(p)
                movingMs += (p.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1_000_000
            }
        }
    }
    val factor = if (miles) 2.236936 else 3.6
    val unit = if (miles) "mph" else "km/h"
    val p = last
    if (p == null || !p.hasSpeed()) Section { LinearProgressIndicator(Modifier.fillMaxWidth()); Hint(R.string.gps_wait) }
    else BigValue(num(p.speed * factor, 0), unit, "± ${num(p.accuracy, 0)} m")
    Stats(
        R.string.max to num(top * factor, 0),
        R.string.average to (if (movingMs > 0) num(distance / (movingMs / 1000.0) * factor, 0) else "–"),
        R.string.distance_short to if (miles) "${num(distance / 1609.344, 2)} mi" else "${num(distance / 1000, 2)} km",
    )
    Section(R.string.sprint_title) {
        BigValue(sprint.resultSeconds?.let { num(it) } ?: "–", "s", stringResource(if (sprint.resultSeconds != null) R.string.sprint_done else if (sprint.running) R.string.sprint_running else R.string.sprint_ready))
        Hint(R.string.sprint_hint)
    }
    Choice(listOf(false, true), miles, { if (it) "mph" else "km/h" }) { miles = it }
    OutlinedButton({ top = 0f; distance = 0.0; movingMs = 0; sprint = SprintTimer(100 / 3.6) }) { Text(stringResource(R.string.reset)) }
}

@Composable
fun AreaTool() = GpsGate {
    val context = LocalContext.current
    val position by remember { context.gpsFlow() }.collectAsStateWithLifecycle(null)
    // Stored, so that a call or a restart in the middle of a walk loses nothing.
    var stored by rememberPref("area_points", "")
    var auto by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    val points = remember(stored) { stored.split(';').mapNotNull { p -> p.split(' ').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 2 }?.let { GeoPoint(it[0], it[1]) } } }
    val p = position
    val good = p != null && p.accuracy <= 15
    fun add(l: Location) { stored = (stored.split(';').filter { it.isNotEmpty() } + "${l.latitude} ${l.longitude}").joinToString(";") }
    LaunchedEffect(p, auto) {
        val last = points.lastOrNull()
        if (auto && p != null && good && (last == null || distanceMeters(last.lat, last.lon, p.latitude, p.longitude) >= maxOf(3f, p.accuracy))) add(p)
    }
    val area = polygonArea(points)
    if (points.size >= 3) BigValue(if (area < 10_000) num(area, 0) else num(area / 10_000, 2), if (area < 10_000) "m²" else "ha")
    if (p == null) Section { LinearProgressIndicator(Modifier.fillMaxWidth()); Hint(R.string.gps_wait) }
    else Stats(R.string.area_points to "${points.size}", R.string.area_outline to "${num(outline(points), 0)} m", R.string.accuracy to "± ${num(p.accuracy, 0)} m")
    if (points.size >= 2) Section { AreaMap(points) }
    Section {
        if (p != null && !good) WarningText(R.string.area_inaccurate)
        SwitchRow(R.string.area_auto, auto) { auto = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ if (p != null) add(p) }, enabled = good) { Text(stringResource(R.string.area_add)) }
            if (points.isNotEmpty()) {
                FilledTonalButton({ stored = stored.substringBeforeLast(';', "") }) { Text(stringResource(R.string.area_undo)) }
                TextButton({ ask = true }) { Text(stringResource(R.string.delete)) }
            }
        }
        Hint(R.string.area_hint)
    }
    if (ask) ConfirmDelete({ ask = false }) { stored = ""; auto = false }
}

@Composable
private fun AreaMap(points: List<GeoPoint>) {
    val line = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.area_map, points.size)
    Canvas(Modifier.fillMaxWidth().height(200.dp).semantics { contentDescription = description }) {
        val m = localMetres(points)
        val x0 = m.minOf { it.first }; val y0 = m.minOf { it.second }
        val w = m.maxOf { it.first } - x0; val h = m.maxOf { it.second } - y0
        val pad = 12.dp.toPx()
        val scale = minOf((size.width - 2 * pad) / w.coerceAtLeast(1.0), (size.height - 2 * pad) / h.coerceAtLeast(1.0))
        fun at(p: Pair<Double, Double>) = Offset((size.width / 2 + (p.first - x0 - w / 2) * scale).toFloat(), (size.height / 2 - (p.second - y0 - h / 2) * scale).toFloat())
        val path = Path().apply { m.forEachIndexed { i, p -> at(p).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }; close() }
        drawPath(path, line.copy(alpha = 0.2f))
        drawPath(path, line, style = Stroke(2.dp.toPx()))
        m.forEach { drawCircle(line, 4.dp.toPx(), at(it)) }
    }
}
