package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.angleBetween
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.NumberField
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Bank cards are 85.60 mm long (ISO/IEC 7810 ID-1). */
private const val CARD_MM = 85.6f

@Composable
fun RulerTool() {
    val metrics = LocalContext.current.resources.displayMetrics
    var scale by rememberPref("ruler_scale", 1f)
    var calibrating by remember { mutableStateOf(false) }
    var inches by rememberPref("ruler_inches", false)
    val pxPerMm = metrics.ydpi / 25.4f * scale
    var a by remember { mutableFloatStateOf(20f) }
    var b by remember { mutableFloatStateOf(70f) }
    val ink = MaterialTheme.colorScheme.onSurface
    val mark = MaterialTheme.colorScheme.primary
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(color = ink)
    val distance = abs(b - a)
    val text = if (inches) "${num(distance / 25.4f, 2)} in" else "${num(distance)} mm"
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().semantics { contentDescription = text }.pointerInput(pxPerMm) {
                var first = true
                detectDragGestures(onDragStart = { first = abs(it.y / pxPerMm - a) <= abs(it.y / pxPerMm - b) }) { change, drag ->
                    change.consume()
                    val limit = size.height / pxPerMm
                    if (first) a = (a + drag.y / pxPerMm).coerceIn(0f, limit) else b = (b + drag.y / pxPerMm).coerceIn(0f, limit)
                }
            },
        ) {
            if (calibrating) {
                drawRect(mark.copy(alpha = 0.25f), size = Size(size.width * 0.6f, CARD_MM * pxPerMm))
                drawLine(mark, Offset(0f, CARD_MM * pxPerMm), Offset(size.width, CARD_MM * pxPerMm), 2.dp.toPx())
                return@Canvas
            }
            val step = if (inches) 25.4f / 16 else 1f
            val major = if (inches) 16 else 10
            val half = if (inches) 8 else 5
            for (i in 0..(size.height / pxPerMm / step).toInt()) {
                val y = i * step * pxPerMm
                val length = when { i % major == 0 -> 40.dp; i % half == 0 -> 28.dp; else -> 16.dp }
                drawLine(ink, Offset(0f, y), Offset(length.toPx(), y), 1.dp.toPx())
                if (i % major == 0) drawText(measurer, "${i / major}", Offset(46.dp.toPx(), (y - 10.dp.toPx()).coerceAtLeast(0f)), style)
            }
            drawRect(mark.copy(alpha = 0.12f), Offset(0f, minOf(a, b) * pxPerMm), Size(size.width, distance * pxPerMm))
            for (m in listOf(a, b)) {
                drawLine(mark, Offset(0f, m * pxPerMm), Offset(size.width, m * pxPerMm), 2.dp.toPx())
                drawCircle(mark, 12.dp.toPx(), Offset(size.width - 28.dp.toPx(), m * pxPerMm))
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(start = 72.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (calibrating) Section(R.string.calibrate) {
                Hint(R.string.ruler_calibrate_hint)
                LabeledSlider(R.string.ruler_scale, "${num(scale * 100)} %", scale, 0.8f..1.2f) { scale = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ scale -= 0.001f }) { Text("−") }
                    FilledTonalButton({ scale += 0.001f }) { Text("+") }
                    Button({ calibrating = false }) { Text(stringResource(R.string.done)) }
                }
            } else Section {
                BigValue(num(if (inches) distance / 25.4f else distance, if (inches) 2 else 1), if (inches) "in" else "mm")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ inches = !inches }) { Text(if (inches) "cm" else "in") }
                    TextButton({ calibrating = true }) { Text(stringResource(R.string.calibrate)) }
                }
            }
        }
    }
}

@Composable
fun ProtractorTool() {
    var camera by rememberSaveable { mutableStateOf(false) }
    // Arm ends relative to the vertex, in fractions of the width.
    var a by remember { mutableStateOf(Offset(0.36f, 0f)) }
    var b by remember { mutableStateOf(Offset(0.2f, -0.32f)) }
    val angle = angleBetween(a.x, a.y, b.x, b.y)
    var typed by rememberSaveable { mutableStateOf("") }
    val wanted = parseNumber(typed)?.takeIf { it in 0.0..360.0 }
    Box(Modifier.fillMaxSize()) {
        if (camera) PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) { CameraPreview(Modifier.fillMaxSize()) }
        val ink = if (camera) Color.White else MaterialTheme.colorScheme.onSurface
        val arm = if (camera) Color(0xFFFFD54F) else MaterialTheme.colorScheme.primary
        val text = "${num(angle)}°"
        Canvas(
            Modifier.fillMaxWidth().fillMaxHeight(0.7f).semantics { contentDescription = text }.pointerInput(Unit) {
                var first = true
                fun rel(p: Offset) = (p - Offset(size.width / 2f, size.height / 2f)) / size.width.toFloat()
                detectDragGestures(onDragStart = { val p = rel(it); first = (p - a).getDistance() <= (p - b).getDistance() }) { change, _ ->
                    change.consume()
                    // The vertex itself has no direction.
                    val p = rel(change.position).takeIf { it.getDistance() > 0.05f } ?: return@detectDragGestures
                    typed = ""
                    if (first) a = p else b = p
                }
            },
        ) {
            for (i in 0 until 360 step 10) rotate(i.toFloat()) {
                val r = size.width * 0.42f
                drawLine(ink, center + Offset(r, 0f), center + Offset(r + (if (i % 30 == 0) 14 else 8).dp.toPx(), 0f), 1.dp.toPx())
            }
            for (p in listOf(a, b)) {
                val end = center + p * size.width
                drawLine(arm, center, end, 3.dp.toPx(), StrokeCap.Round)
                drawCircle(arm, 14.dp.toPx(), end)
            }
            drawCircle(ink, 5.dp.toPx())
        }
        Overlay(Modifier.align(Alignment.BottomCenter)) {
            BigValue(num(angle), "°")
            Stats(R.string.protractor_supplement to "${num(180 - angle)}°", R.string.protractor_reflex to "${num(360 - angle)}°")
            NumberField(R.string.protractor_set, typed, suffix = "°", error = typed.isNotEmpty() && wanted == null) { t ->
                typed = t
                parseNumber(t)?.takeIf { it in 0.0..360.0 }?.let { degrees ->
                    // Turns the second arm away from the first, counterclockwise as on paper.
                    val direction = atan2(a.y, a.x) - Math.toRadians(degrees).toFloat()
                    b = Offset(cos(direction), sin(direction)) * 0.36f
                }
            }
            SwitchRow(R.string.protractor_camera, camera) { camera = it }
        }
    }
}
