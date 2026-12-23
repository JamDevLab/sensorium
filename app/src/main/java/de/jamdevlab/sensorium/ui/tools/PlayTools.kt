package de.jamdevlab.sensorium.ui.tools

import android.hardware.Sensor
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.noteOf
import de.jamdevlab.sensorium.device.Oscillator
import de.jamdevlab.sensorium.device.SAMPLE_RATE
import de.jamdevlab.sensorium.device.Wave
import de.jamdevlab.sensorium.device.hasSensor
import de.jamdevlab.sensorium.device.playAudio
import de.jamdevlab.sensorium.device.sensorState
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.LabeledSlider
import de.jamdevlab.sensorium.ui.Missing
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.Stats
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.rememberPref
import de.jamdevlab.sensorium.ui.smooth
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.delay

private enum class Reaction { IDLE, WAIT, GO, EARLY, DONE }

@Composable
fun ReactionTool() {
    var state by remember { mutableStateOf(Reaction.IDLE) }
    var shownAt by remember { mutableLongStateOf(0L) }
    val times = remember { mutableStateListOf<Int>() }
    var best by rememberPref("reaction_best", 0)
    LaunchedEffect(state) {
        if (state != Reaction.WAIT) return@LaunchedEffect
        delay(Random.nextLong(1500, 4500))
        state = Reaction.GO
        // The color is visible from the next frame on.
        withFrameMillis { }
        shownAt = SystemClock.uptimeMillis()
    }
    // Leaving the app in the middle must not count as a slow reaction.
    LifecycleResumeEffect(Unit) { onPauseOrDispose { state = Reaction.IDLE } }
    fun tap(at: Long) {
        state = when (state) {
            Reaction.WAIT -> Reaction.EARLY
            Reaction.GO -> {
                val ms = (at - shownAt).toInt()
                // Faster than 80 ms was a guess.
                if (shownAt == 0L || ms < 80) Reaction.EARLY else { times += ms; if (best == 0 || ms < best) best = ms; Reaction.DONE }
            }
            else -> { shownAt = 0; Reaction.WAIT }
        }
    }
    val current by rememberUpdatedState(::tap)
    val label = stringResource(when (state) { Reaction.IDLE -> R.string.reaction_start; Reaction.WAIT -> R.string.reaction_wait; Reaction.GO -> R.string.reaction_go; Reaction.EARLY -> R.string.reaction_early; Reaction.DONE -> R.string.reaction_again })
    // No fade here: it would delay the signal.
    val color = when (state) { Reaction.GO -> Color(0xFF2E7D32); Reaction.WAIT -> Color(0xFFB3261E); else -> Color(0xFF3A3D45) }
    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp)).background(color).semantics { onClick { current(SystemClock.uptimeMillis()); true } }.pointerInput(Unit) {
        // Counts from touching, a click would only fire on letting go.
        awaitEachGesture { current(awaitFirstDown().uptimeMillis) }
    }, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state == Reaction.DONE) Text("${times.last()} ms", style = MaterialTheme.typography.displayLarge, color = Color.White)
            Text(label, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
        }
    }
    Stats(R.string.reaction_tries to "${times.size}", R.string.average to if (times.isEmpty()) "–" else "${times.average().roundToInt()} ms", R.string.reaction_best to if (best == 0) "–" else "$best ms")
    Section {
        Hint(R.string.reaction_hint)
        if (best > 0) OutlinedButton({ best = 0; times.clear() }) { Text(stringResource(R.string.reset)) }
    }
}

private const val SWEEP_FROM = 8000.0
private const val SWEEP_TO = 20_000.0
private const val SWEEP_SECONDS = 30.0

@Composable
fun HearingTool() {
    var playing by remember { mutableStateOf(false) }
    var hz by remember { mutableDoubleStateOf(SWEEP_FROM) }
    var result by remember { mutableStateOf<Double?>(null) }
    var volume by rememberSaveable { mutableFloatStateOf(0.3f) }
    val gain by rememberUpdatedState(volume)
    fun finish() { result = hz; playing = false }
    WhileVisible(playing) {
        if (!playing) return@WhileVisible
        val osc = Oscillator()
        var sample = 0L
        fun pitch(n: Long) = SWEEP_FROM * (SWEEP_TO / SWEEP_FROM).pow((n / SAMPLE_RATE.toDouble() / SWEEP_SECONDS).coerceAtMost(1.0))
        // The display follows what is heard, the buffer is ahead of that.
        playAudio({ heard -> hz = pitch(heard); if (hz >= SWEEP_TO) finish() }) { b -> for (i in b.indices) b[i] = osc.next(pitch(sample++)) * gain }
    }
    BigValue(num(result?.takeIf { !playing } ?: hz, 0), "Hz", stringResource(if (playing) R.string.hearing_playing else if (result != null) R.string.hearing_result else R.string.hearing_ready))
    LinearProgressIndicator({ ((hz - SWEEP_FROM) / (SWEEP_TO - SWEEP_FROM)).toFloat() }, Modifier.fillMaxWidth())
    Button({ if (playing) finish() else { hz = SWEEP_FROM; result = null; playing = true } }, Modifier.fillMaxWidth()) { Text(stringResource(if (playing) R.string.hearing_stop else R.string.start)) }
    Section {
        LabeledSlider(R.string.volume, "${num(volume * 100, 0)} %", volume, 0.05f..1f) { volume = it }
        WarningText(R.string.volume_warning)
        Hint(R.string.hearing_hint)
    }
}

@Composable
fun ThereminTool() {
    val context = LocalContext.current
    if (!context.hasSensor(Sensor.TYPE_LIGHT)) return Missing()
    val reading by sensorState(Sensor.TYPE_LIGHT)
    var playing by remember { mutableStateOf(false) }
    var low by remember { mutableStateOf<Double?>(null) }
    var high by remember { mutableStateOf<Double?>(null) }
    var volume by rememberSaveable { mutableFloatStateOf(0.3f) }
    val gain by rememberUpdatedState(volume)
    val light = reading?.values?.get(0)?.let { ln(1.0 + it) }
    // The range grows with what the sensor has seen, so it fits any room.
    LaunchedEffect(light) { if (light != null) { low = minOf(low ?: light, light); high = maxOf(high ?: light, light) } }
    val span = ((high ?: 0.0) - (low ?: 0.0)).coerceAtLeast(0.5)
    val position = if (light == null) 0.0 else ((light - (low ?: light)) / span).coerceIn(0.0, 1.0)
    // Three octaves from A3.
    val hz = 220 * 2.0.pow(position * 3)
    val target by rememberUpdatedState(hz)
    WhileVisible(playing) {
        if (!playing) return@WhileVisible
        val osc = Oscillator()
        var now = target
        // The sensor reports only a few times a second, gliding hides the steps.
        playAudio { b -> for (i in b.indices) { now += (target - now) * 0.0002; b[i] = osc.next(now, Wave.TRIANGLE) * gain } }
    }
    val note = noteOf(hz)
    BigValue(stringArrayResource(R.array.notes)[note.index] + note.octave, caption = "${num(hz, 0)} Hz")
    val bar by smooth(position.toFloat())
    LinearProgressIndicator({ bar }, Modifier.fillMaxWidth())
    Button({ playing = !playing }, Modifier.fillMaxWidth()) { Text(stringResource(if (playing) R.string.stop else R.string.play)) }
    Section {
        LabeledSlider(R.string.volume, "${num(volume * 100, 0)} %", volume, 0.05f..1f) { volume = it }
        WarningText(R.string.volume_warning)
        Hint(R.string.theremin_hint)
        OutlinedButton({ low = light; high = light }) { Text(stringResource(R.string.theremin_reset)) }
    }
}
