package de.jamdevlab.sensorium.device

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

val Context.vibrator: Vibrator
    get() = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)

/** Short signal tones on the alarm channel, so that they are heard while the ringer is silent. */
class Beeper {
    private val tones = try { ToneGenerator(AudioManager.STREAM_ALARM, 80) } catch (_: RuntimeException) { null } // no free audio track
    fun low(ms: Int = 120) { tones?.startTone(ToneGenerator.TONE_DTMF_1, ms) }
    fun high(ms: Int = 500) { tones?.startTone(ToneGenerator.TONE_DTMF_D, ms) }
    fun release() { tones?.release() }
}

@Composable
fun rememberBeeper(): Beeper {
    val beeper = remember { Beeper() }
    DisposableEffect(Unit) { onDispose { beeper.release() } }
    return beeper
}
