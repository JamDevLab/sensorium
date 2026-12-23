package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.graphics.Bitmap
import androidx.camera.core.Camera
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.detectPulse
import de.jamdevlab.sensorium.core.nearestColor
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.HistoryChart
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.push
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MagnifierTool() = PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) { Loupe(front = false) }

@Composable
fun MirrorTool() = PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) { Loupe(front = true) }

@Composable
private fun Loupe(front: Boolean) {
    var camera by remember { mutableStateOf<Camera?>(null) }
    var view by remember { mutableStateOf<PreviewView?>(null) }
    var still by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(if (front) 1f else 2f) }
    var exposure by remember { mutableIntStateOf(0) }
    var light by remember { mutableStateOf(false) }
    val state = camera?.cameraInfo?.zoomState?.value
    val zoomRange = (state?.minZoomRatio ?: 1f).coerceAtLeast(1f)..(state?.maxZoomRatio ?: 1f).coerceIn(1.1f, 10f)
    val exposureRange = camera?.cameraInfo?.exposureState?.takeIf { it.isExposureCompensationSupported }?.exposureCompensationRange
    // CameraX switches the lamp off when the app leaves the screen, so it is set again on return.
    LifecycleResumeEffect(camera, light) { camera?.cameraControl?.enableTorch(light); onPauseOrDispose { } }
    LaunchedEffect(camera, zoom) { camera?.cameraControl?.setZoomRatio(zoom.coerceIn(zoomRange)) }
    LaunchedEffect(camera, exposure) { if (exposureRange != null) camera?.cameraControl?.setExposureCompensationIndex(exposure) }
    Box(Modifier.fillMaxSize()) {
        CameraPreview(Modifier.fillMaxSize(), front, onView = { view = it }, onCamera = { camera = it })
        still?.let { Image(it.asImageBitmap(), stringResource(R.string.still_picture), Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (camera != null) Overlay(Modifier.align(Alignment.BottomCenter)) {
            LabeledSlider(R.string.zoom, "${num(zoom)}×", zoom, zoomRange) { zoom = it }
            if (exposureRange != null && exposureRange.lower < exposureRange.upper)
                LabeledSlider(R.string.brightness, (if (exposure > 0) "+" else "") + exposure, exposure.toFloat(), exposureRange.lower.toFloat()..exposureRange.upper.toFloat()) { exposure = it.roundToInt() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ still = if (still == null) view?.bitmap else null }) { Text(stringResource(if (still == null) R.string.freeze else R.string.resume)) }
                if (camera?.cameraInfo?.hasFlashUnit() == true) FilledTonalButton({ light = !light }) { Text(stringResource(if (light) R.string.light_off else R.string.light_on)) }
            }
        }
    }
}

/** Average color of a square in the middle of an RGBA image. */
private fun centerColor(image: ImageProxy, fraction: Double): Triple<Double, Double, Double> {
    val plane = image.planes[0]
    val half = (minOf(image.width, image.height) * fraction / 2).toInt().coerceAtLeast(1)
    val step = (half / 16).coerceAtLeast(1)
    var r = 0L; var g = 0L; var b = 0L; var n = 0
    for (y in image.height / 2 - half until image.height / 2 + half step step) for (x in image.width / 2 - half until image.width / 2 + half step step) {
        val i = y * plane.rowStride + x * plane.pixelStride
        r += plane.buffer[i].toInt() and 255; g += plane.buffer[i + 1].toInt() and 255; b += plane.buffer[i + 2].toInt() and 255; n++
    }
    return Triple(r.toDouble() / n, g.toDouble() / n, b.toDouble() / n)
}

@Composable
fun ColorTool() = PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
    val context = LocalContext.current
    var rgb by remember { mutableIntStateOf(0) }
    var held by remember { mutableStateOf<Int?>(null) }
    Box(Modifier.fillMaxSize()) {
        CameraPreview(Modifier.fillMaxSize(), rgba = true, analyze = { image ->
            val (r, g, b) = centerColor(image, 0.04)
            rgb = (r.roundToInt() shl 16) or (g.roundToInt() shl 8) or b.roundToInt()
        })
        Crosshair()
        Overlay(Modifier.align(Alignment.BottomCenter)) {
            val c = held ?: rgb
            val hex = String.format(Locale.ROOT, "#%06X", c)
            val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(c or (0xFF shl 24), it) }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(Color(c or (0xFF shl 24))))
                Column {
                    Text(stringArrayResource(R.array.color_names)[nearestColor(c).ordinal], style = MaterialTheme.typography.titleLarge)
                    Text(hex, style = MaterialTheme.typography.titleMedium)
                    Text("RGB ${c shr 16 and 255}, ${c shr 8 and 255}, ${c and 255}", style = MaterialTheme.typography.bodyMedium)
                    Text("HSV ${num(hsv[0], 0)}°, ${num(hsv[1] * 100, 0)} %, ${num(hsv[2] * 100, 0)} %", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ held = if (held == null) rgb else null }) { Text(stringResource(if (held == null) R.string.freeze else R.string.resume)) }
                FilledTonalButton({ context.copyText(hex) }) { Text(stringResource(R.string.copy)) }
            }
        }
    }
}

@Composable
fun PulseTool() = PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_pulse) {
    var camera by remember { mutableStateOf<Camera?>(null) }
    val times = remember { mutableListOf<Long>() }
    val values = remember { mutableListOf<Double>() }
    val chart = remember { mutableStateListOf<Float>() }
    var bpm by remember { mutableStateOf<Int?>(null) }
    var finger by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(camera) { camera?.cameraControl?.enableTorch(true); onPauseOrDispose { camera?.cameraControl?.enableTorch(false) } }
    if (camera?.cameraInfo?.hasFlashUnit() == false) WarningText(R.string.missing_flash)
    BigValue(bpm?.toString() ?: "–", "BPM", stringResource(if (!finger) R.string.pulse_place else if (bpm == null) R.string.pulse_measuring else R.string.pulse_result))
    LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CameraPreview(Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)), rgba = true, onCamera = { camera = it }, analyze = { image ->
            val (r, g, b) = centerColor(image, 0.5)
            val ms = image.imageInfo.timestamp / 1_000_000
            // A lit finger is clearly red.
            val covered = r > 60 && r > 1.4 * g && r > 1.4 * b
            scope.launch {
                finger = covered
                if (!covered) { times.clear(); values.clear(); chart.clear(); bpm = null; progress = 0f; return@launch }
                times += ms; values += r + g
                while (times.last() - times.first() > 12_000) { times.removeAt(0); values.removeAt(0) }
                chart.push((r + g).toFloat(), 120)
                progress = ((times.last() - times.first()) / 10_000f).coerceAtMost(1f)
                if (progress == 1f && times.size % 15 == 0 || bpm == null && progress == 1f) {
                    val t = times.toList(); val v = values.toList()
                    bpm = withContext(Dispatchers.Default) { detectPulse(t, v) }
                }
            }
        })
    }
    Section { HistoryChart(chart, 2f, stringResource(R.string.tool_pulse), 1) }
    Section { Hint(R.string.pulse_hint); WarningText(R.string.pulse_warning) }
}
