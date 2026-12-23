package de.jamdevlab.sensorium.ui.tools

import android.os.VibrationEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.device.vibrator
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.FullScreen
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.num
import kotlin.math.roundToInt

@Composable
fun DisplayTestTool() {
    var step by remember { mutableStateOf<Int?>(null) }
    val colors = listOf(Color.Red, Color.Green, Color.Blue, Color.White, Color.Black, Color(0xFF808080))
    Section {
        Hint(R.string.display_hint)
        Button({ step = 0 }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start)) }
    }
    val next = stringResource(R.string.display_next)
    step?.let { s ->
        FullScreen({ step = null }, 1f) {
            Canvas(Modifier.fillMaxSize().clickable(onClickLabel = next) { step = (s + 1).takeIf { it < colors.size + 2 } }) {
                when {
                    s < colors.size -> drawRect(colors[s])
                    s == colors.size -> drawRect(Brush.verticalGradient(listOf(Color.Black, Color.White)))
                    else -> {
                        drawRect(Color.White)
                        // Lines of one pixel: uneven gray shows scaling or damaged rows.
                        for (x in 0 until size.width.toInt() step 2) drawLine(Color.Black, Offset(x + 0.5f, 0f), Offset(x + 0.5f, size.height), 1f)
                    }
                }
            }
        }
    }
}

@Composable
fun TouchTestTool() {
    var open by remember { mutableStateOf(false) }
    var max by remember { mutableIntStateOf(0) }
    Section {
        Hint(R.string.touch_hint)
        if (max > 0) KeyValue(stringResource(R.string.touch_max), "$max")
        Button({ open = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start)) }
    }
    if (open) FullScreen({ open = false }) {
        val cols = 12; val rows = 24
        val touched = remember { mutableStateListOf<Boolean>().apply { repeat(cols * rows) { add(false) } } }
        var points by remember { mutableStateOf<List<Offset>>(emptyList()) }
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val changes = awaitPointerEvent().changes
                    points = changes.filter { it.pressed }.map { it.position }
                    max = maxOf(max, points.size)
                    // Fast swipes are bundled into one event; the history holds the points in between.
                    changes.filter { it.pressed }.flatMap { c -> c.historical.map { it.position } + c.position }.forEach { p ->
                        val c = (p.x / size.width * cols).toInt(); val r = (p.y / size.height * rows).toInt()
                        if (c in 0 until cols && r in 0 until rows) touched[r * cols + c] = true
                    }
                    changes.forEach { it.consume() }
                }
            }
        }) {
            val w = size.width / cols; val h = size.height / rows
            for (i in touched.indices) drawRect(if (touched[i]) Color(0xFF2E7D32) else Color(0xFF303030), Offset(i % cols * w + 1, i / cols * h + 1), Size(w - 2, h - 2))
            points.forEach { drawCircle(Color.White, 36.dp.toPx(), it, style = Stroke(3.dp.toPx())) }
        }
        Text("${points.size}", Modifier.align(Alignment.Center), color = Color.White, style = MaterialTheme.typography.displayLarge)
        Text(stringResource(if (touched.all { it }) R.string.touch_done else R.string.touch_exit), Modifier.align(Alignment.Center).padding(top = 96.dp), color = Color.White)
    }
}

@Composable
fun HapticsTool() {
    val context = LocalContext.current
    val vibrator = remember { context.vibrator }
    if (!vibrator.hasVibrator()) return Missing()
    var strength by rememberSaveable { mutableFloatStateOf(1f) }
    var length by rememberSaveable { mutableFloatStateOf(300f) }
    DisposableEffect(Unit) { onDispose { vibrator.cancel() } }
    Section(R.string.haptics_effects) {
        Choice(
            listOf(VibrationEffect.EFFECT_TICK to R.string.haptics_tick, VibrationEffect.EFFECT_CLICK to R.string.haptics_click, VibrationEffect.EFFECT_HEAVY_CLICK to R.string.haptics_heavy, VibrationEffect.EFFECT_DOUBLE_CLICK to R.string.haptics_double),
            null, { stringResource(it.second) },
        ) { vibrator.vibrate(VibrationEffect.createPredefined(it.first)) }
    }
    Section(R.string.haptics_custom) {
        if (vibrator.hasAmplitudeControl()) LabeledSlider(R.string.haptics_strength, "${num(strength * 100, 0)} %", strength, 0.05f..1f) { strength = it }
        LabeledSlider(R.string.haptics_length, "${num(length, 0)} ms", length, 20f..3000f) { length = it }
        val amplitude = (strength * 255).roundToInt().coerceIn(1, 255)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ vibrator.vibrate(VibrationEffect.createOneShot(length.toLong(), amplitude)) }) { Text(stringResource(R.string.start)) }
            FilledTonalButton({ vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 200, 200), intArrayOf(0, amplitude, 0), 1)) }) { Text(stringResource(R.string.haptics_repeat)) }
            OutlinedButton({ vibrator.cancel() }) { Text(stringResource(R.string.stop)) }
        }
        Hint(R.string.haptics_hint)
    }
}
