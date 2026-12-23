package de.jamdevlab.sensorium.device

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

const val SAMPLE_RATE = 48_000

/** Microphone blocks with samples in -1..1. Needs RECORD_AUDIO. Throws IllegalStateException when the microphone is busy. */
@SuppressLint("MissingPermission")
fun micFlow(blockSize: Int): Flow<FloatArray> = flow {
    // VOICE_RECOGNITION has a specified sensitivity and no automatic gain, see FULL_SCALE_DB.
    val record = AudioRecord.Builder()
        .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
        .setAudioFormat(
            AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                .setChannelMask(AudioFormat.CHANNEL_IN_MONO).build(),
        )
        .setBufferSizeInBytes(blockSize * 4 * 4)
        .build()
    try {
        record.startRecording()
        check(record.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "microphone busy" }
        while (currentCoroutineContext().isActive) {
            val block = FloatArray(blockSize)
            var filled = 0
            while (filled < blockSize) {
                val n = record.read(block, filled, blockSize - filled, AudioRecord.READ_BLOCKING)
                check(n > 0) { "microphone error $n" }
                filled += n
            }
            emit(block)
        }
    } finally {
        record.release()
    }
}.buffer(2).flowOn(Dispatchers.IO)

/** Plays what [fill] produces until the coroutine is cancelled. [onPosition] gets the number of frames already heard. */
suspend fun playAudio(onPosition: (Long) -> Unit = {}, fill: (FloatArray) -> Unit) = withContext(Dispatchers.IO) {
    val format = AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
    val min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
    val track = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setAudioFormat(format).setBufferSizeInBytes(maxOf(min, 4096)).build()
    try {
        track.play()
        val block = FloatArray(480)
        var written = 0L
        while (isActive) {
            fill(block)
            // Fade in over 20 ms, otherwise the start clicks.
            if (written < 960) for (i in block.indices) block[i] *= ((written + i) / 960f).coerceAtMost(1f)
            if (track.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) break
            written += block.size
            onPosition(track.playbackHeadPosition.toLong() and 0xFFFFFFFFL)
        }
    } finally {
        track.release()
    }
}

enum class Wave { SINE, TRIANGLE, SQUARE, SAW }

/** Keeps its phase when the frequency changes, so that sliding does not crackle. */
class Oscillator {
    private var phase = 0.0
    fun next(hz: Double, wave: Wave = Wave.SINE): Float {
        phase = (phase + hz / SAMPLE_RATE) % 1.0
        return when (wave) {
            Wave.SINE -> sin(2 * PI * phase)
            Wave.TRIANGLE -> 4 * abs(phase - 0.5) - 1
            // Quieter: square and saw carry more energy at the same peak.
            Wave.SQUARE -> if (phase < 0.5) 0.6 else -0.6
            Wave.SAW -> 1.2 * phase - 0.6
        }.toFloat()
    }
}

enum class NoiseColor { WHITE, PINK, BROWN }

class NoiseSource(private val color: NoiseColor) {
    private val random = java.util.Random()
    private val b = DoubleArray(3)
    fun next(): Float {
        val white = random.nextDouble() * 2 - 1
        return when (color) {
            NoiseColor.WHITE -> white * 0.4
            // Paul Kellet's economy filter: -3 dB per octave.
            NoiseColor.PINK -> {
                b[0] = 0.99765 * b[0] + white * 0.0990460
                b[1] = 0.96300 * b[1] + white * 0.2965164
                b[2] = 0.57000 * b[2] + white * 1.0526913
                (b[0] + b[1] + b[2] + white * 0.1848) * 0.12
            }
            NoiseColor.BROWN -> {
                b[0] = (b[0] + 0.02 * white) / 1.02
                b[0] * 3.0
            }
        }.toFloat().coerceIn(-1f, 1f)
    }
}
