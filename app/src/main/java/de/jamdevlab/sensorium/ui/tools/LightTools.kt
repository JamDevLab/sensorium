package de.jamdevlab.sensorium.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.BasicColor
import de.jamdevlab.sensorium.core.fromMorse
import de.jamdevlab.sensorium.core.morseSteps
import de.jamdevlab.sensorium.core.toMorse
import de.jamdevlab.sensorium.device.Oscillator
import de.jamdevlab.sensorium.device.Torch
import de.jamdevlab.sensorium.device.playAudio
import de.jamdevlab.sensorium.device.runSteps
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.FullScreen
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.SwitchRow
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LampMode { STEADY, STROBE, SOS }

@Composable
fun FlashlightTool() {
    val context = LocalContext.current
    val torch = remember { Torch(context) }
    if (!torch.available) return Missing(R.string.missing_flash)
    var on by remember { mutableStateOf(false) }
    var mode by rememberSaveable { mutableStateOf(LampMode.STEADY) }
    var level by remember { mutableIntStateOf(torch.maxLevel) }
    var hz by rememberSaveable { mutableFloatStateOf(2f) }
    var failed by remember { mutableStateOf(false) }
    val nowHz by rememberUpdatedState(hz)
    val nowLevel by rememberUpdatedState(level)
    LaunchedEffect(level) { if (on && mode == LampMode.STEADY) torch.set(true, level) }
    if (on) WhileVisible(mode) {
        try {
            failed = !torch.set(true, nowLevel)
            when (mode) {
                LampMode.STEADY -> kotlinx.coroutines.awaitCancellation()
                LampMode.STROBE -> while (true) { torch.set(true, nowLevel); delay((500 / nowHz).toLong()); torch.set(false); delay((500 / nowHz).toLong()) }
                LampMode.SOS -> while (true) { runSteps(morseSteps(toMorse("SOS")), 200) { torch.set(it, nowLevel) }; delay(1400) }
            }
        } finally { torch.set(false) }
    }
    Button({ on = !on }, Modifier.fillMaxWidth().height(96.dp)) { Text(stringResource(if (on) R.string.turn_off else R.string.turn_on), style = MaterialTheme.typography.headlineSmall) }
    if (on && failed) WarningText(R.string.flash_busy)
    Section {
        Choice(LampMode.entries, mode, { when (it) { LampMode.STEADY -> stringResource(R.string.lamp_steady); LampMode.STROBE -> stringResource(R.string.lamp_strobe); LampMode.SOS -> "SOS" } }) { mode = it }
        if (torch.maxLevel > 1) LabeledSlider(R.string.brightness, "$level / ${torch.maxLevel}", level.toFloat(), 1f..torch.maxLevel.toFloat(), (torch.maxLevel - 2).coerceIn(0, 100)) { level = it.roundToInt() }
        if (mode == LampMode.STROBE) {
            LabeledSlider(R.string.frequency, "${num(hz)} Hz", hz, 0.5f..15f) { hz = it }
            WarningText(R.string.strobe_warning)
        }
    }
    Hint(R.string.lamp_hint)
}

@Composable
fun MorseTool() {
    val context = LocalContext.current
    val torch = remember { Torch(context) }
    var text by rememberSaveable { mutableStateOf("SOS") }
    var decode by rememberSaveable { mutableStateOf(false) }
    var light by rememberSaveable { mutableStateOf(torch.available) }
    var sound by rememberSaveable { mutableStateOf(true) }
    var wpm by rememberSaveable { mutableFloatStateOf(10f) }
    var sending by remember { mutableStateOf(false) }
    val code = if (decode) text else toMorse(text)
    if (sending) WhileVisible {
        val key = java.util.concurrent.atomic.AtomicBoolean()
        val player = if (sound) launch {
            val osc = Oscillator(); var gain = 0f
            // The gain moves in 5 ms, hard switching would click.
            playAudio { b -> for (i in b.indices) { gain += ((if (key.get()) 0.5f else 0f) - gain).coerceIn(-0.002f, 0.002f); b[i] = osc.next(700.0) * gain } }
        } else null
        // The word PARIS has 50 units: a dot lasts 1200 ms / words per minute.
        try { runSteps(morseSteps(code), (1200 / wpm).toLong()) { key.set(it); if (light) torch.set(it) } } finally { player?.cancel() }
        sending = false
    }
    Section {
        Choice(listOf(false, true), decode, { stringResource(if (it) R.string.morse_to_text else R.string.morse_to_code) }) { decode = it; text = ""; sending = false }
        OutlinedTextField(text, { text = it.take(500); sending = false }, Modifier.fillMaxWidth(), label = { Text(stringResource(if (decode) R.string.morse_code else R.string.text)) })
        SelectionContainer { Text(if (decode) fromMorse(text) else code, style = MaterialTheme.typography.headlineSmall) }
        if (decode) Hint(R.string.morse_hint)
    }
    if (!decode) Section {
        if (torch.available) SwitchRow(R.string.morse_light, light) { light = it; sending = false }
        SwitchRow(R.string.morse_sound, sound) { sound = it; sending = false }
        LabeledSlider(R.string.morse_speed, stringResource(R.string.morse_wpm, wpm.roundToInt()), wpm, 3f..20f) { wpm = it; sending = false }
        Button({ sending = !sending }, Modifier.fillMaxWidth(), enabled = code.isNotEmpty() && (light || sound)) { Text(stringResource(if (sending) R.string.stop else R.string.send)) }
    }
}

@Composable
fun ScreenLightTool() {
    var warmth by rememberPref("light_warmth", 0.3f)
    var brightness by rememberPref("light_brightness", 1f)
    var color by rememberSaveable { mutableStateOf<Int?>(null) }
    var open by remember { mutableStateOf(false) }
    val white = androidx.compose.ui.graphics.lerp(Color.White, Color(0xFFFF9A3C), warmth)
    val shown = color?.let { Color(it) } ?: white
    Section {
        Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(12.dp)).background(shown))
        LabeledSlider(R.string.light_warmth, "${num(warmth * 100, 0)} %", warmth, 0f..1f) { warmth = it; color = null }
        LabeledSlider(R.string.brightness, "${num(brightness * 100, 0)} %", brightness, 0.01f..1f) { brightness = it }
        Choice(listOf(BasicColor.RED, BasicColor.GREEN, BasicColor.BLUE, BasicColor.PURPLE, BasicColor.ORANGE), BasicColor.entries.firstOrNull { it.rgb or (0xFF shl 24) == color }, { stringArrayResource(R.array.color_names)[it.ordinal] }) { color = it.rgb or (0xFF shl 24) }
        Button({ open = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.turn_on)) }
        Hint(R.string.light_hint)
    }
    val close = stringResource(R.string.close)
    if (open) FullScreen({ open = false }, brightness) { Box(Modifier.fillMaxSize().background(shown).clickable(onClickLabel = close) { open = false }) }
}
