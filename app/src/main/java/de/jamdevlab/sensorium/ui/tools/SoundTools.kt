package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.LevelStats
import de.jamdevlab.sensorium.core.detectPitch
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.core.noteOf
import de.jamdevlab.sensorium.core.outline
import de.jamdevlab.sensorium.core.parseNumber
import de.jamdevlab.sensorium.core.peakFrequency
import de.jamdevlab.sensorium.core.powerSpectrum
import de.jamdevlab.sensorium.core.soundLevel
import de.jamdevlab.sensorium.core.tapTempo
import de.jamdevlab.sensorium.device.NoiseColor
import de.jamdevlab.sensorium.device.NoiseSource
import de.jamdevlab.sensorium.device.Oscillator
import de.jamdevlab.sensorium.device.SAMPLE_RATE
import de.jamdevlab.sensorium.device.Wave
import de.jamdevlab.sensorium.device.micFlow
import de.jamdevlab.sensorium.device.playAudio
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Choice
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
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.push
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.smooth
import de.jamdevlab.sensorium.ui.theme.LocalGood
import de.jamdevlab.sensorium.ui.theme.LocalWarning
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.catch

/** Asks for the microphone, then calls [onBlock] with samples while the screen is visible. */
@Composable
fun Microphone(blockSize: Int, onBlock: (FloatArray) -> Unit, content: @Composable () -> Unit) {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) return Missing()
    PermissionGate(Manifest.permission.RECORD_AUDIO, R.string.why_microphone) {
        var busy by remember { mutableStateOf(false) }
        WhileVisible {
            busy = false
            // Another app, such as a phone call, can hold the microphone.
            micFlow(blockSize).catch { busy = true }.collect { onBlock(it) }
        }
        if (busy) WarningText(R.string.microphone_busy) else content()
    }
}

@Composable
fun SoundLevelTool() {
    var correction by rememberPref("sound_correction", 0f)
    val current by rememberUpdatedState(correction)
    var db by remember { mutableStateOf<Double?>(null) }
    var stats by remember { mutableStateOf(LevelStats()) }
    val history = remember { mutableStateListOf<Float>() }
    Microphone(4096, { block ->
        val v = soundLevel(powerSpectrum(block), SAMPLE_RATE, current.toDouble())
        stats.add(v); db = v; history.push(v.toFloat())
    }) {
        val v = db
        if (v == null) return@Microphone Hint(R.string.waiting)
        BigValue(num(v, 0), "dB(A)", stringResource(
            when { v < 30 -> R.string.sound_silent; v < 50 -> R.string.sound_quiet; v < 65 -> R.string.sound_talk; v < 85 -> R.string.sound_loud; else -> R.string.sound_harmful },
        ), if (v >= 85) LocalWarning.current else MaterialTheme.colorScheme.onSurface)
        LinearProgressIndicator({ (v / 120).toFloat().coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
        Stats(R.string.min to num(stats.min, 0), R.string.average to num(stats.average, 0), R.string.max to num(stats.max, 0))
        Section { HistoryChart(history, 20f, stringResource(R.string.tool_sound)) }
        OutlinedButton({ stats = LevelStats(); history.clear() }) { Text(stringResource(R.string.reset)) }
        // A beep would reach the microphone and keep the alarm going.
        RecordSection("sound", "dB(A)", v, 0, quietAlarm = true)
        Section(R.string.calibrate) {
            LabeledSlider(R.string.sound_correction, "${num(correction)} dB", correction, -20f..20f) { correction = (it * 2).roundToInt() / 2f }
            Hint(R.string.sound_hint)
        }
    }
}

@Composable
fun SpectrumTool() {
    val bars = 48
    val minHz = 40.0; val maxHz = 20_000.0
    var levels by remember { mutableStateOf(FloatArray(bars)) }
    var peak by remember { mutableStateOf<Double?>(null) }
    Microphone(4096, { block ->
        val p = powerSpectrum(block)
        val binHz = SAMPLE_RATE / 2.0 / p.size
        val old = levels
        levels = FloatArray(bars) { b ->
            val from = minHz * (maxHz / minHz).pow(b.toDouble() / bars)
            val to = minHz * (maxHz / minHz).pow((b + 1.0) / bars)
            val i0 = (from / binHz).toInt().coerceIn(1, p.size - 1)
            val i1 = (to / binHz).toInt().coerceIn(i0, p.size - 1)
            var m = 0.0
            for (i in i0..i1) m = maxOf(m, p[i])
            // -100..-10 dB of full scale fill the height; bars fall slowly so that short sounds stay visible.
            maxOf(((10 * log10(m + 1e-12) + 100) / 90).toFloat().coerceIn(0f, 1f), old[b] - 0.05f)
        }
        peak = if (p.sum() > 1e-7) peakFrequency(p, SAMPLE_RATE.toDouble(), minHz) else null
    }) {
        BigValue(peak?.let { num(it, 0) } ?: "–", "Hz", stringResource(R.string.spectrum_peak))
        val color = MaterialTheme.colorScheme.primary
        val grid = MaterialTheme.colorScheme.outlineVariant
        val style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
        val measurer = rememberTextMeasurer()
        val text = stringResource(R.string.tool_spectrum)
        Section {
            Canvas(Modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = text }) {
                val h = size.height - 20.dp.toPx()
                for ((hz, label) in listOf(100.0 to "100", 1000.0 to "1k", 10_000.0 to "10k")) {
                    val x = (size.width * ln(hz / minHz) / ln(maxHz / minHz)).toFloat()
                    drawLine(grid, Offset(x, 0f), Offset(x, h), 1f)
                    drawText(measurer, label, Offset(x - 8.dp.toPx(), h + 4.dp.toPx()), style)
                }
                val w = size.width / bars
                levels.forEachIndexed { i, v -> drawRect(color, Offset(i * w + 1, h * (1 - v)), Size(w - 2, h * v)) }
            }
        }
        peak?.let { hz -> if (hz in 27.0..5000.0) KeyValue(stringResource(R.string.note), noteOf(hz).let { "${stringArrayResource(R.array.notes)[it.index]}${it.octave}" }) }
        Hint(R.string.spectrum_hint)
    }
}

@Composable
fun TunerTool() {
    var a4 by rememberPref("tuner_a4", 440f)
    var hz by remember { mutableStateOf<Double?>(null) }
    var misses by remember { mutableIntStateOf(0) }
    Microphone(4096, { block ->
        val found = detectPitch(block, SAMPLE_RATE)
        if (found != null) {
            // Smooth small changes, follow a new note at once.
            hz = hz?.takeIf { abs(it - found) < found * 0.03 }?.let { it + (found - it) * 0.4 } ?: found
            misses = 0
        } else if (++misses > 12) hz = null
    }) {
        val names = stringArrayResource(R.array.notes)
        val note = hz?.let { noteOf(it, a4.toDouble()) }
        val good = note != null && abs(note.cents) < 5
        val color = if (note == null) MaterialTheme.colorScheme.outline else if (good) LocalGood.current else LocalWarning.current
        BigValue(note?.let { names[it.index] } ?: "–", note?.octave?.toString() ?: "", when {
            note == null -> stringResource(R.string.tuner_play)
            good -> stringResource(R.string.tuner_ok)
            note.cents < 0 -> stringResource(R.string.tuner_low)
            else -> stringResource(R.string.tuner_high)
        }, color)
        val ink = MaterialTheme.colorScheme.outline
        val cents by smooth(note?.cents?.toFloat() ?: 0f)
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            for (c in -50..50 step 10) {
                val x = size.width * (0.5f + c / 110f)
                drawLine(ink, Offset(x, size.height * (if (c == 0) 0.1f else 0.4f)), Offset(x, size.height * 0.9f), (if (c == 0) 3 else 1).dp.toPx())
            }
            if (note != null) {
                val x = size.width * (0.5f + cents / 110f)
                drawLine(color, Offset(x, 0f), Offset(x, size.height), 5.dp.toPx(), StrokeCap.Round)
            }
        }
        Stats(R.string.frequency to (hz?.let { "${num(it)} Hz" } ?: "–"), R.string.tuner_target to (note?.let { "${num(it.targetHz)} Hz" } ?: "–"), R.string.tuner_cents to (note?.let { num(it.cents, 0) } ?: "–"))
        Section {
            LabeledSlider(R.string.tuner_reference, "${num(a4, 0)} Hz", a4, 415f..466f) { a4 = it.roundToInt().toFloat() }
            Hint(R.string.tuner_strings)
        }
    }
}

@Composable
fun ToneTool() {
    var hz by rememberSaveable { mutableDoubleStateOf(440.0) }
    var text by rememberSaveable { mutableStateOf("440") }
    var wave by rememberSaveable { mutableStateOf(Wave.SINE) }
    var volume by rememberSaveable { mutableFloatStateOf(0.3f) }
    var playing by remember { mutableStateOf(false) }
    val nowHz by rememberUpdatedState(hz); val nowWave by rememberUpdatedState(wave); val nowVolume by rememberUpdatedState(volume)
    if (playing) WhileVisible {
        val osc = Oscillator()
        playAudio { block -> for (i in block.indices) block[i] = osc.next(nowHz, nowWave) * nowVolume }
    }
    fun set(v: Double) { hz = v.coerceIn(20.0, 20_000.0); text = formatNumber(Math.round(hz * 10) / 10.0) }
    BigValue(num(hz, if (hz < 1000) 1 else 0), "Hz")
    Button({ playing = !playing }, Modifier.fillMaxWidth()) { Text(stringResource(if (playing) R.string.stop else R.string.play)) }
    Section {
        // Logarithmic: each octave gets the same length.
        LabeledSlider(R.string.frequency, "${num(hz, 0)} Hz", (ln(hz / 20) / ln(1000.0)).toFloat(), 0f..1f) { set(20 * 1000.0.pow(it.toDouble())) }
        NumberField(R.string.frequency, text, suffix = "Hz", error = parseNumber(text)?.let { it in 20.0..20_000.0 } != true) { t ->
            text = t; parseNumber(t)?.takeIf { it in 20.0..20_000.0 }?.let { hz = it }
        }
        LabeledSlider(R.string.volume, "${num(volume * 100, 0)} %", volume, 0f..1f) { volume = it }
        Choice(Wave.entries, wave, { stringResource(when (it) { Wave.SINE -> R.string.wave_sine; Wave.TRIANGLE -> R.string.wave_triangle; Wave.SQUARE -> R.string.wave_square; Wave.SAW -> R.string.wave_saw }) }) { wave = it }
    }
    Section(R.string.tone_presets) {
        Choice(listOf(100.0, 440.0, 1000.0, 8000.0, 12_000.0, 15_000.0, 18_000.0), hz, { "${num(it, 0)} Hz" }) { set(it) }
        Hint(R.string.tone_hint)
    }
    WarningText(R.string.volume_warning)
}

@Composable
fun NoiseTool() {
    var color by rememberSaveable { mutableStateOf(NoiseColor.PINK) }
    var volume by rememberSaveable { mutableFloatStateOf(0.4f) }
    var playing by remember { mutableStateOf(false) }
    val nowVolume by rememberUpdatedState(volume)
    if (playing) WhileVisible(color) {
        val source = NoiseSource(color)
        playAudio { block -> for (i in block.indices) block[i] = source.next() * nowVolume }
    }
    Section {
        Choice(NoiseColor.entries, color, { stringResource(when (it) { NoiseColor.WHITE -> R.string.noise_white; NoiseColor.PINK -> R.string.noise_pink; NoiseColor.BROWN -> R.string.noise_brown }) }) { color = it }
        LabeledSlider(R.string.volume, "${num(volume * 100, 0)} %", volume, 0f..1f) { volume = it }
        Button({ playing = !playing }, Modifier.fillMaxWidth()) { Text(stringResource(if (playing) R.string.stop else R.string.play)) }
        Hint(R.string.noise_hint)
    }
}

@Composable
fun MetronomeTool() {
    var bpm by rememberPref("metronome_bpm", 100)
    var beats by rememberPref("metronome_beats", 4)
    var playing by remember { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(-1) }
    // Separate from the beat: with one beat per bar its number never changes.
    var heardBeats by remember { mutableIntStateOf(0) }
    val flash = remember { Animatable(0f) }
    val taps = remember { mutableStateListOf<Long>() }
    val nowBpm by rememberUpdatedState(bpm); val nowBeats by rememberUpdatedState(beats)
    if (playing) WhileVisible {
        val queue = java.util.concurrent.ConcurrentLinkedQueue<Pair<Long, Int>>()
        var frame = 0L; var next = 0.0; var index = 0; var clickStart = -1L; var accent = false
        try {
            // Beats are counted in samples, so the tempo does not drift. The lamp waits until a beat is really heard.
            playAudio({ heard -> while (queue.peek()?.let { it.first <= heard } == true) { beat = queue.poll()!!.second; heardBeats++ } }) { block ->
                for (i in block.indices) {
                    if (frame >= next) {
                        if (index >= nowBeats) index = 0
                        accent = index == 0; clickStart = frame; queue += frame to index
                        index = (index + 1) % nowBeats
                        next += SAMPLE_RATE * 60.0 / nowBpm
                    }
                    val t = (frame - clickStart) / SAMPLE_RATE.toDouble()
                    block[i] = if (clickStart < 0 || t > 0.05) 0f else (0.8 * exp(-t * 90) * sin(2 * PI * (if (accent) 1760 else 1175) * t)).toFloat()
                    frame++
                }
            }
        } finally { beat = -1 }
    }
    LaunchedEffect(heardBeats) { if (heardBeats > 0) { flash.snapTo(1f); flash.animateTo(0f, tween(60_000 / bpm)) } }
    BigValue("$bpm", "BPM")
    val on = MaterialTheme.colorScheme.primary; val off = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.fillMaxWidth().height(40.dp)) {
        val gap = size.width / beats
        for (i in 0 until beats) drawCircle(if (i == beat) lerp(off, on, 0.4f + 0.6f * flash.value) else off, ((if (i == 0) 15 else 11).dp.toPx() * (if (i == beat) 1 + 0.3f * flash.value else 1f)).coerceAtMost(gap * 0.45f), Offset(gap * (i + 0.5f), center.y))
    }
    Button({ playing = !playing }, Modifier.fillMaxWidth()) { Text(stringResource(if (playing) R.string.stop else R.string.start)) }
    Section {
        LabeledSlider(R.string.metronome_tempo, "$bpm BPM", bpm.toFloat(), 30f..240f) { bpm = it.roundToInt() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ bpm = (bpm - 1).coerceAtLeast(30) }) { Text("−1") }
            FilledTonalButton({ bpm = (bpm + 1).coerceAtMost(240) }) { Text("+1") }
            FilledTonalButton({
                taps.add(SystemClock.elapsedRealtime()); if (taps.size > 9) taps.removeAt(0)
                tapTempo(taps)?.let { bpm = it.coerceIn(30, 240) }
            }) { Text(stringResource(R.string.metronome_tap)) }
        }
        Text(stringResource(R.string.metronome_beats))
        Choice((1..8).toList(), beats, { "$it" }) { beats = it }
    }
}
