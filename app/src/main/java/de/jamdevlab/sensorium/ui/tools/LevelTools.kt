package de.jamdevlab.sensorium.ui.tools

import de.jamdevlab.sensorium.ui.theme.Spacing
import de.jamdevlab.sensorium.ui.smooth
import androidx.compose.animation.animateColorAsState
import android.Manifest
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.Tilt
import de.jamdevlab.sensorium.core.cameraElevation
import de.jamdevlab.sensorium.core.edgeDeviation
import de.jamdevlab.sensorium.core.groundDistance
import de.jamdevlab.sensorium.core.isLyingFlat
import de.jamdevlab.sensorium.core.objectHeight
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.passingSpeed
import de.jamdevlab.sensorium.core.rollAngle
import de.jamdevlab.sensorium.core.surfaceTilt
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.device.sensorFlow
import de.jamdevlab.sensorium.device.sensorState
import de.jamdevlab.sensorium.device.sensors
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.theme.LocalGood
import de.jamdevlab.sensorium.ui.theme.LocalWarning
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun LevelTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_GRAVITY)) return Missing()
    val reading by sensorState(Sensor.TYPE_GRAVITY)
    var zeroX by rememberPref("level_zero_x", 0f)
    var zeroY by rememberPref("level_zero_y", 0f)
    var zeroEdge by rememberPref("level_zero_edge", 0f)
    val v = reading?.values ?: return
    val flat = isLyingFlat(v[0], v[1], v[2])
    val raw = surfaceTilt(v[0], v[1], v[2])
    val tilt = Tilt(raw.x - zeroX, raw.y - zeroY)
    val rawEdge = edgeDeviation(rollAngle(v[0], v[1]))
    val edge = rawEdge - zeroEdge
    val level = if (flat) tilt.total < 0.3 else abs(edge) < 0.3
    val color = if (level) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    BigValue(num(if (flat) tilt.total else abs(edge)), "°", stringResource(if (level) R.string.level_ok else if (flat) R.string.level_flat else R.string.level_edge), color)
    if (flat) Bubble(tilt, level) else Tube(edge, level)
    if (flat) Stats(R.string.level_x to "${num(tilt.x)}°", R.string.level_y to "${num(tilt.y)}°", R.string.level_slope to "${num(100 * kotlin.math.tan(Math.toRadians(tilt.total)))} %")
    else Stats(R.string.level_slope to "${num(100 * kotlin.math.tan(Math.toRadians(abs(edge))))} %")
    Section(R.string.calibrate) {
        Hint(R.string.level_calibrate_hint)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ if (flat) { zeroX = raw.x.toFloat(); zeroY = raw.y.toFloat() } else zeroEdge = rawEdge.toFloat() }) { Text(stringResource(R.string.set_zero)) }
            TextButton({ zeroX = 0f; zeroY = 0f; zeroEdge = 0f }) { Text(stringResource(R.string.reset)) }
        }
    }
}

/** The bubble moves to the higher side, full deflection at 15 degrees. */
@Composable
private fun Bubble(tilt: Tilt, level: Boolean) {
    val ring = MaterialTheme.colorScheme.outline
    val glass = MaterialTheme.colorScheme.surfaceContainerHigh
    val bubble by animateColorAsState(if (level) LocalGood.current else LocalWarning.current, label = "bubble")
    val x by smooth(tilt.x.toFloat()); val y by smooth(tilt.y.toFloat())
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth(0.7f).aspectRatio(1f)) {
            val r = size.minDimension / 2
            val b = r * 0.16f
            drawCircle(glass, r)
            for (f in listOf(0.2f, 0.6f, 1f)) drawCircle(ring, r * f - 1, style = Stroke(1.5.dp.toPx()))
            drawLine(ring, Offset(0f, r), Offset(size.width, r), 1f)
            drawLine(ring, Offset(r, 0f), Offset(r, size.height), 1f)
            var d = Offset(x, -y) / 15f * (r - b)
            if (d.getDistance() > r - b) d = d / d.getDistance() * (r - b)
            drawCircle(bubble, b, center + d)
        }
    }
}

/** Horizon line that stays level while the phone turns. */
@Composable
private fun Tube(deviation: Double, level: Boolean) {
    val line = if (level) LocalGood.current else LocalWarning.current
    val ring = MaterialTheme.colorScheme.outline
    val glass = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth(0.7f).aspectRatio(1f)) {
            val r = size.minDimension / 2
            drawCircle(glass, r)
            drawCircle(ring, r - 1, style = Stroke(1.5.dp.toPx()))
            drawLine(ring, Offset(0f, r), Offset(size.width, r), 1.dp.toPx())
            rotate(deviation.toFloat()) { drawLine(line, Offset(r * 0.1f, r), Offset(r * 1.9f, r), 4.dp.toPx(), StrokeCap.Round) }
        }
    }
}

/** Camera picture with a horizon, e.g. for hanging pictures at the same height. */
@Composable
fun SightTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_GRAVITY)) return Missing()
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
        val reading by sensorState(Sensor.TYPE_GRAVITY)
        val v = reading?.values ?: floatArrayOf(0f, 9.81f, 0f)
        val elevation = cameraElevation(v[0], v[1], v[2])
        val roll = edgeDeviation(rollAngle(v[0], v[1]))
        val level = abs(elevation) < 0.5
        val color = if (level) Color(0xFF7CFC8A) else Color(0xFFFFD54F)
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) {
                rotate(roll.toFloat()) {
                    drawLine(Color.Black, Offset(-size.width, center.y), Offset(size.width * 2, center.y), 5.dp.toPx())
                    drawLine(color, Offset(-size.width, center.y), Offset(size.width * 2, center.y), 2.dp.toPx())
                }
                drawCircle(Color.Black, 14.dp.toPx(), style = Stroke(4.dp.toPx()))
                drawCircle(color, 14.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                Stats(R.string.sight_elevation to "${num(elevation)}°", R.string.sight_roll to "${num(roll)}°")
                Hint(if (level) R.string.sight_level else R.string.sight_hint)
            }
        }
    }
}

/** Readable card on top of the camera picture. */
@Composable
fun Overlay(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)) {
        Column(Modifier.padding(Spacing.Card), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) { content() }
    }
}

@Composable
fun DistanceTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_GRAVITY)) return Missing()
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
        val reading by sensorState(Sensor.TYPE_GRAVITY)
        val v = reading?.values ?: floatArrayOf(0f, 9.81f, 0f)
        val elevation = cameraElevation(v[0], v[1], v[2])
        var heightText by rememberPref("distance_eye_cm", "150")
        val eye = parseNumber(heightText)?.takeIf { it in 10.0..1000.0 }?.div(100)
        var base by remember { mutableStateOf<Double?>(null) }
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize())
            Crosshair()
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                val fixed = base
                if (eye == null) NumberField(R.string.distance_eye, heightText, suffix = "cm", error = true) { heightText = it }
                else if (fixed == null) {
                    val d = groundDistance(eye, elevation)
                    BigValue(if (d == null || d > 200) "–" else num(d, 2), "m", stringResource(R.string.distance_step1))
                    NumberField(R.string.distance_eye, heightText, suffix = "cm") { heightText = it }
                    Button({ base = d }, Modifier.fillMaxWidth(), enabled = d != null && d <= 200) { Text(stringResource(R.string.distance_next)) }
                } else {
                    BigValue(num(objectHeight(eye, fixed, elevation), 2), "m", stringResource(R.string.distance_step2))
                    KeyValue(stringResource(R.string.distance_ground), "${num(fixed, 2)} m")
                    OutlinedButton({ base = null }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.distance_again)) }
                }
            }
        }
    }
}

@Composable
fun Crosshair() = Canvas(Modifier.fillMaxSize()) {
    val r = 22.dp.toPx()
    for ((c, w) in listOf(Color.Black to 4.dp.toPx(), Color.White to 2.dp.toPx())) {
        drawLine(c, center - Offset(r, 0f), center + Offset(r, 0f), w)
        drawLine(c, center - Offset(0f, r), center + Offset(0f, r), w)
    }
}

/** Speed of something that passes sideways: turn rate of the phone times distance. */
@Composable
fun SpeedGunTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_GYROSCOPE)) return Missing()
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
        var distanceText by rememberPref("speedgun_distance", "20")
        val distance = parseNumber(distanceText)?.takeIf { it > 0 && it <= 1000 }
        var rate by remember { mutableDoubleStateOf(0.0) }
        var maxRate by remember { mutableDoubleStateOf(0.0) }
        WhileVisible {
            context.sensorFlow(context.sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)!!, SensorManager.SENSOR_DELAY_GAME).collect {
                // Only turns that move the picture; a roll around the camera axis does not count.
                val w = hypot(it.values[0].toDouble(), it.values[1].toDouble())
                rate += (w - rate) * 0.15
                if (rate > maxRate) maxRate = rate
            }
        }
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize())
            Crosshair()
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                if (distance != null) {
                    BigValue(num(passingSpeed(distance, rate) * 3.6, 0), "km/h", stringResource(R.string.max) + " ${num(passingSpeed(distance, maxRate) * 3.6, 0)} km/h")
                }
                NumberField(R.string.speedgun_distance, distanceText, suffix = "m", error = distance == null) { distanceText = it }
                Hint(R.string.speedgun_hint)
                OutlinedButton({ maxRate = 0.0 }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.reset)) }
            }
        }
    }
}
