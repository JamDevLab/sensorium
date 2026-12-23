package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.SkyPoint
import de.jamdevlab.sensorium.core.cameraHeading
import de.jamdevlab.sensorium.core.compassPoint
import de.jamdevlab.sensorium.core.normalizeDegrees
import de.jamdevlab.sensorium.core.project
import de.jamdevlab.sensorium.core.sunPosition
import de.jamdevlab.sensorium.core.turn
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.device.sensorState
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Inset
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.catch

/** Focal length of the main rear camera as a fraction of the longer picture side. */
private fun focalFraction(context: Context): Double {
    val fallback = 0.72 // 26 mm on small format, a common main camera
    return try {
        val cameras = context.getSystemService(CameraManager::class.java)
        val c = cameras.cameraIdList.map { cameras.getCameraCharacteristics(it) }.firstOrNull { it[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK } ?: return fallback
        val focal = c[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull() ?: return fallback
        val sensor = c[CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE] ?: return fallback
        (focal / maxOf(sensor.width, sensor.height)).toDouble().takeIf { it in 0.3..5.0 } ?: fallback
    } catch (_: CameraAccessException) {
        fallback
    }
}

private enum class SunDate(val label: Int) { TODAY(R.string.sunfinder_today), SUMMER(R.string.sunfinder_june), WINTER(R.string.sunfinder_december) }

@Composable
fun SunFinderTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_ROTATION_VECTOR)) return Missing()
    var latText by rememberPref("sun_lat", "")
    var lonText by rememberPref("sun_lon", "")
    var placed by remember { mutableStateOf(latitude(latText) != null && longitude(lonText) != null) }
    val lat = latitude(latText); val lon = longitude(lonText)
    // Typing "5" of "52" is a valid place already, so the user says when it is done.
    if (!placed || lat == null || lon == null) return Inset {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
            PlaceSection(latText, lonText) { a, b -> latText = a; lonText = b }
            Button({ placed = true }, Modifier.fillMaxWidth(), enabled = lat != null && lon != null) { Text(stringResource(R.string.done)) }
        }
    }
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
        val reading by sensorState(Sensor.TYPE_ROTATION_VECTOR)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        var day by rememberSaveable { mutableStateOf(SunDate.TODAY) }
        var minute by rememberSaveable { mutableIntStateOf(LocalTime.now().toSecondOfDay() / 60) }
        val date = when (day) { SunDate.TODAY -> today; SunDate.SUMMER -> today.withMonth(6).withDayOfMonth(21); SunDate.WINTER -> today.withMonth(12).withDayOfMonth(21) }
        fun at(m: Int): SkyPoint = sunPosition(date.atStartOfDay(zone).toLocalDate().atTime(m / 60 % 24, m % 60).atZone(zone).toInstant(), lat, lon)
        val path = remember(date, lat, lon) { (0 until 1440 step 10).map { it to at(it) } }
        val sun = at(minute)
        val declination = remember(lat, lon) { GeomagneticField(lat.toFloat(), lon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble() }
        val focal = remember { focalFraction(context) }
        val matrix = remember { FloatArray(9) }
        val r = reading
        if (r != null) SensorManager.getRotationMatrixFromVector(matrix, r.values)
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize())
            if (r != null) SunOverlay(path, sun, matrix.copyOf(), declination, focal)
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                val points = stringArrayResource(R.array.compass_points)
                Choice(SunDate.entries, day, { stringResource(it.label) }) { day = it }
                LabeledSlider(R.string.sunfinder_time, LocalTime.of(minute / 60, minute % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)), minute.toFloat(), 0f..1435f) { minute = (it / 5).roundToInt() * 5 }
                KeyValue(stringResource(R.string.sunfinder_direction), "${sun.azimuth.roundToInt() % 360}° ${points[compassPoint(sun.azimuth)]}")
                KeyValue(stringResource(R.string.sunfinder_height), if (sun.elevation < 0) stringResource(R.string.sunfinder_below) else "${num(sun.elevation, 0)}°")
                if (r != null) {
                    val off = turn(normalizeDegrees(cameraHeading(matrix) + declination), sun.azimuth).roundToInt()
                    Text(if (abs(off) < 5) stringResource(R.string.sunfinder_ahead) else stringResource(if (off > 0) R.string.sunfinder_right else R.string.sunfinder_left, abs(off)), style = MaterialTheme.typography.titleMedium)
                    if (r.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) WarningText(R.string.compass_calibrate)
                }
                WarningText(R.string.sunfinder_warning)
            }
        }
    }
}

@Composable
private fun SunOverlay(path: List<Pair<Int, SkyPoint>>, sun: SkyPoint, matrix: FloatArray, declination: Double, focal: Double) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium.copy(color = Color.White)
    val yellow = Color(0xFFFFC53D)
    Canvas(Modifier.fillMaxSize()) {
        // The preview is a 4:3 picture that fills the view, so parts of it are cut off.
        val f = maxOf(size.width / 3, size.height / 4) * 4 * focal
        fun place(p: SkyPoint): Offset? = project(p, matrix, declination)?.let { (x, y) -> Offset((size.width / 2 + x * f).toFloat(), (size.height / 2 + y * f).toFloat()) }
        fun line(points: List<Offset?>, color: Color) = points.zipWithNext { a, b -> if (a != null && b != null) drawLine(color, a, b, 3.dp.toPx()) }
        line((0..360 step 5).map { place(SkyPoint(it.toDouble(), 0.0)) }, Color.White.copy(alpha = 0.6f))
        line(path.map { (_, p) -> if (p.elevation > -1) place(p) else null }, yellow)
        for ((minute, p) in path) if (minute % 60 == 0 && p.elevation > 0) place(p)?.let { o ->
            if (o.x !in 0f..size.width || o.y !in 0f..size.height) return@let
            drawCircle(yellow, 5.dp.toPx(), o)
            drawText(measurer.measure("${minute / 60}", style), topLeft = o + Offset(8.dp.toPx(), 4.dp.toPx()))
        }
        place(sun)?.let { drawCircle(yellow.copy(alpha = 0.4f), 26.dp.toPx(), it); drawCircle(yellow, 16.dp.toPx(), it) }
    }
}
