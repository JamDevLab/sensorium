package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.altitude
import de.jamdevlab.sensorium.core.compassPoint
import de.jamdevlab.sensorium.core.formatDuration
import de.jamdevlab.sensorium.core.heading
import de.jamdevlab.sensorium.core.norm
import de.jamdevlab.sensorium.core.normalizeDegrees
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.peakFrequency
import de.jamdevlab.sensorium.core.powerSpectrum
import de.jamdevlab.sensorium.core.seaLevelPressure
import de.jamdevlab.sensorium.core.turn
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.device.lastPosition
import de.jamdevlab.sensorium.device.sensorFlow
import de.jamdevlab.sensorium.device.sensorState
import de.jamdevlab.sensorium.device.sensors
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.HistoryChart
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.RecordSection
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.push
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.smooth
import de.jamdevlab.sensorium.ui.smoothAngle
import de.jamdevlab.sensorium.ui.theme.LocalWarning
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun CompassTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_ROTATION_VECTOR)) return Missing()
    val reading by sensorState(Sensor.TYPE_ROTATION_VECTOR)
    var trueNorth by rememberPref("compass_true_north", false)
    // Difference between magnetic and true north at the current place.
    var position by remember { mutableStateOf<Location?>(null) }
    val declination = position?.takeIf { trueNorth }?.let { GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), it.altitude.toFloat(), System.currentTimeMillis()).declination } ?: 0f
    val r = reading ?: return
    val matrix = remember { FloatArray(9) }
    SensorManager.getRotationMatrixFromVector(matrix, r.values)
    val heading = normalizeDegrees(heading(matrix) + declination)
    val points = stringArrayResource(R.array.compass_points)
    BigValue("${heading.roundToInt() % 360}", "°", points[compassPoint(heading)])
    Dial(heading, points)
    if (r.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) WarningText(R.string.compass_calibrate)
    Section {
        SwitchRow(R.string.compass_true_north, trueNorth) { trueNorth = it }
        if (trueNorth) PermissionGate(Manifest.permission.ACCESS_FINE_LOCATION, R.string.why_location_north) {
            LaunchedEffect(Unit) { position = context.lastPosition() }
            if (position == null) Hint(R.string.no_position)
            else KeyValue(stringResource(R.string.compass_declination), "${num(declination)}°")
        }
        Hint(R.string.compass_hint)
    }
}

@Composable
private fun Dial(heading: Double, points: Array<String>) {
    val ink = MaterialTheme.colorScheme.onSurface
    val north = MaterialTheme.colorScheme.error
    val plate = MaterialTheme.colorScheme.surfaceContainer
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.titleLarge
    val turn by smoothAngle(heading.toFloat())
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth(0.72f).aspectRatio(1f)) {
            val r = size.minDimension / 2
            drawCircle(plate, r)
            rotate(-turn) {
                for (d in 0 until 360 step 5) rotate(d.toFloat()) {
                    val len = (if (d % 90 == 0) 18 else if (d % 30 == 0) 14 else 7).dp.toPx()
                    drawLine(if (d == 0) north else ink, Offset(r, 4.dp.toPx()), Offset(r, 4.dp.toPx() + len), (if (d % 30 == 0) 2 else 1).dp.toPx())
                }
                for (i in 0..3) rotate(i * 90f) {
                    val t = measurer.measure(points[i * 4], style.copy(color = if (i == 0) north else ink))
                    drawText(t, topLeft = Offset(r - t.size.width / 2, 26.dp.toPx()))
                }
                val needle = Path().apply { moveTo(r, r * 0.45f); lineTo(r - 9.dp.toPx(), r); lineTo(r + 9.dp.toPx(), r); close() }
                drawPath(needle, north)
                rotate(180f) { drawPath(needle, ink.copy(alpha = 0.5f)) }
            }
            // Fixed mark: the direction the phone points to.
            drawPath(Path().apply { moveTo(r, 10.dp.toPx()); lineTo(r - 8.dp.toPx(), -6.dp.toPx()); lineTo(r + 8.dp.toPx(), -6.dp.toPx()); close() }, ink)
        }
    }
}

@Composable
fun BarometerTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_PRESSURE)) return Missing()
    var pressure by remember { mutableStateOf<Double?>(null) }
    val history = remember { mutableStateListOf<Float>() }
    var seaLevel by rememberPref("baro_sea_level", 1013.25f)
    var zero by remember { mutableStateOf<Double?>(null) }
    var known by rememberSaveable { mutableStateOf("") }
    WhileVisible {
        var lastPoint = 0L
        context.sensorFlow(context.sensors.getDefaultSensor(Sensor.TYPE_PRESSURE)!!).collect {
            // Smoothing: a single reading jumps by about half a metre.
            val p = pressure?.let { old -> old + (it.values[0] - old) * 0.1 } ?: it.values[0].toDouble()
            pressure = p
            if (it.timeNs - lastPoint > 1_000_000_000) { history.push(p.toFloat(), 600); lastPoint = it.timeNs }
        }
    }
    val p = pressure ?: return
    val height = altitude(p, seaLevel.toDouble())
    BigValue(num(p, 1), "hPa")
    Stats(R.string.baro_altitude to "${num(height, 0)} m", R.string.baro_relative to (zero?.let { "${num(height - it, 1)} m" } ?: "–"))
    Section {
        HistoryChart(history, 0.5f, stringResource(R.string.tool_barometer), 1)
        Button({ zero = height }) { Text(stringResource(R.string.baro_set_relative)) }
    }
    RecordSection("barometer", "hPa", p, 1)
    Section(R.string.calibrate) {
        Hint(R.string.baro_hint)
        val h = parseNumber(known)?.takeIf { it in -430.0..9000.0 }
        NumberField(R.string.baro_known, known, suffix = "m", error = known.isNotEmpty() && h == null, signed = true) { known = it }
        KeyValue(stringResource(R.string.baro_sea_level), "${num(seaLevel, 1)} hPa")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ seaLevel = seaLevelPressure(p, h!!).toFloat() }, enabled = h != null) { Text(stringResource(R.string.calibrate)) }
            TextButton({ seaLevel = 1013.25f }) { Text(stringResource(R.string.reset)) }
        }
    }
}

@Composable
fun LightMeterTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_LIGHT)) return Missing()
    var lux by remember { mutableStateOf<Float?>(null) }
    var min by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var max by remember { mutableFloatStateOf(0f) }
    val history = remember { mutableStateListOf<Float>() }
    WhileVisible {
        context.sensorFlow(context.sensors.getDefaultSensor(Sensor.TYPE_LIGHT)!!).collect {
            val v = it.values[0]
            lux = v; min = minOf(min, v); max = maxOf(max, v); history.push(v)
        }
    }
    val v = lux
    if (v == null) return Hint(R.string.waiting)
    BigValue(num(v, if (v < 10) 1 else 0), "lx", stringResource(
        when { v < 5 -> R.string.lux_dark; v < 100 -> R.string.lux_dim; v < 500 -> R.string.lux_room; v < 2000 -> R.string.lux_office; v < 20000 -> R.string.lux_shade; else -> R.string.lux_sun },
    ))
    Stats(R.string.min to num(min, 0), R.string.max to num(max, 0))
    Section { HistoryChart(history, 10f, stringResource(R.string.tool_lux)) }
    RecordSection("lux", "lx", v.toDouble(), 0)
    Section { Hint(R.string.lux_hint) }
    OutlinedButton({ min = v; max = v; history.clear() }) { Text(stringResource(R.string.reset)) }
}

@Composable
fun MagnetTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_MAGNETIC_FIELD)) return Missing()
    var field by remember { mutableStateOf<FloatArray?>(null) }
    var smooth by remember { mutableDoubleStateOf(0.0) }
    var zero by remember { mutableDoubleStateOf(0.0) }
    val history = remember { mutableStateListOf<Float>() }
    WhileVisible {
        context.sensorFlow(context.sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)!!).collect {
            val b = norm(it.values[0], it.values[1], it.values[2])
            smooth = if (field == null) b else smooth + (b - smooth) * 0.3
            field = it.values
            history.push(smooth.toFloat())
        }
    }
    val f = field ?: return
    val difference = abs(smooth - zero)
    val found = zero > 0 && difference > 15
    BigValue(num(smooth, 0), "µT", when { zero == 0.0 -> null; found -> stringResource(R.string.magnet_found); else -> stringResource(R.string.magnet_nothing) }, if (found) LocalWarning.current else MaterialTheme.colorScheme.onSurface)
    if (zero > 0) LinearProgressIndicator({ (difference / 100).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
    Stats(R.string.axis_x to num(f[0], 0), R.string.axis_y to num(f[1], 0), R.string.axis_z to num(f[2], 0))
    Section { HistoryChart(history, 20f, stringResource(R.string.tool_magnet)) }
    Section {
        Hint(R.string.magnet_hint)
        Button({ zero = smooth }) { Text(stringResource(R.string.magnet_zero)) }
    }
    RecordSection("magnet", "µT", smooth, 1)
}

@Composable
fun VibrationTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_LINEAR_ACCELERATION)) return Missing()
    var now by remember { mutableDoubleStateOf(0.0) }
    var peak by remember { mutableDoubleStateOf(0.0) }
    var hz by remember { mutableStateOf<Double?>(null) }
    val history = remember { mutableStateListOf<Float>() }
    WhileVisible {
        val n = 256
        val axes = List(3) { ArrayDeque<Float>() }
        val times = ArrayDeque<Long>()
        var count = 0
        // 200 Hz is the fastest rate without an extra permission, so vibrations up to about 100 Hz show up.
        context.sensorFlow(context.sensors.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)!!, 5000).collect { r ->
            for (i in 0..2) axes[i].addLast(r.values[i])
            times.addLast(r.timeNs)
            if (times.size > n) { axes.forEach { it.removeFirst() }; times.removeFirst() }
            peak = maxOf(peak, norm(r.values[0], r.values[1], r.values[2]))
            if (++count % 20 != 0) return@collect
            now = sqrt(axes.sumOf { a -> a.takeLast(40).sumOf { (it * it).toDouble() } } / minOf(40, times.size))
            history.push(now.toFloat())
            if (times.size == n && times.last() > times.first()) {
                // One axis only: the total acceleration would show twice the frequency.
                val spectrum = axes.map { powerSpectrum(it.toFloatArray()) }.maxBy { it.sum() }
                val rate = (n - 1) * 1e9 / (times.last() - times.first())
                hz = if (spectrum.sum() > 0.001) peakFrequency(spectrum, rate, 1.0) else null
            }
        }
    }
    BigValue(num(now, 2), "m/s²", stringResource(R.string.vibration_caption))
    Stats(R.string.max to num(peak, 1), R.string.vibration_g to "${num(peak / 9.80665, 2)} g", R.string.frequency to (hz?.let { "${num(it)} Hz" } ?: "–"), R.string.vibration_rpm to (hz?.let { num(it * 60, 0) } ?: "–"))
    Section { HistoryChart(history, 0.5f, stringResource(R.string.tool_vibration), 1) }
    RecordSection("vibration", "m/s²", if (history.isEmpty()) null else now, 2)
    Section { Hint(R.string.vibration_hint) }
    OutlinedButton({ peak = 0.0; history.clear() }) { Text(stringResource(R.string.reset)) }
}

@Composable
fun StepsTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_STEP_COUNTER)) return Missing()
    PermissionGate(Manifest.permission.ACTIVITY_RECOGNITION, R.string.why_steps) {
        val reading by sensorState(Sensor.TYPE_STEP_COUNTER)
        // The chip counts since the last restart, also while the app is closed.
        var zero by rememberPref("steps_zero", -1L)
        var since by rememberPref("steps_since", 0L)
        var stride by rememberPref("steps_stride_cm", 75f)
        val total = reading?.values?.get(0)?.toLong()
        LaunchedEffect(total) {
            if (total != null && (zero < 0 || total < zero)) { zero = if (zero < 0) total else 0L; since = System.currentTimeMillis() }
        }
        val steps = if (total == null || zero < 0) 0 else (total - zero).coerceAtLeast(0)
        BigValue("$steps", caption = stringResource(R.string.steps_unit))
        val minutes = (System.currentTimeMillis() - since) / 60_000
        Stats(R.string.steps_distance to "${num(steps * stride / 100_000.0, 2)} km", R.string.steps_since to (if (since == 0L) "–" else formatDuration(minutes * 60_000, false).dropLast(3)))
        if (total == null) Hint(R.string.steps_wait)
        Section {
            LabeledSlider(R.string.steps_stride, "${num(stride, 0)} cm", stride, 40f..120f) { stride = it }
            Hint(R.string.steps_hint)
            Button({ if (total != null) { zero = total; since = System.currentTimeMillis() } }, enabled = total != null) { Text(stringResource(R.string.reset)) }
        }
    }
}
