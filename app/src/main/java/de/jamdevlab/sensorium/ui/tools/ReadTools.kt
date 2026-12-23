package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.googlecode.tesseract.android.TessBaseAPI
import de.jamdevlab.sensorium.BuildConfig
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.LevelSwitch
import de.jamdevlab.sensorium.core.MorseReader
import de.jamdevlab.sensorium.core.fromMorse
import de.jamdevlab.sensorium.core.powerSpectrum
import de.jamdevlab.sensorium.device.SAMPLE_RATE
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.shareText
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.math.log10
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MorseReadTool() {
    var sound by rememberSaveable { mutableStateOf(false) }
    Choice(listOf(false, true), sound, { stringResource(if (it) R.string.morseread_sound else R.string.morseread_light) }) { sound = it }
    key(sound) { if (sound) SoundReader() else LightReader() }
}

@Composable
private fun LightReader() = PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
    val reader = remember { MorseReader() }
    val light = remember { LevelSwitch(30.0) }
    var code by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp))) {
        CameraPreview(Modifier.fillMaxSize(), rgba = true, analyze = { image ->
            val (r, g, b) = centerColor(image, 0.08)
            val time = image.imageInfo.timestamp / 1_000_000
            scope.launch { on = light.add((r + g + b) / 3); reader.add(time, on); code = reader.code() }
        })
        Crosshair()
    }
    Decoded(code, on, R.string.morseread_light_hint) { reader.clear(); code = "" }
}

@Composable
private fun SoundReader() {
    val reader = remember { MorseReader() }
    val tone = remember { LevelSwitch(12.0) }
    var blocks by remember { mutableLongStateOf(0L) }
    var code by remember { mutableStateOf("") }
    var on by remember { mutableStateOf(false) }
    val size = 1024
    Microphone(size, { block ->
        // The loudest single tone in the usual range: speech and noise spread over many of them.
        val power = powerSpectrum(block)
        val hz = SAMPLE_RATE.toDouble() / size
        val peak = (300 / hz).toInt().rangeTo((2500 / hz).toInt()).maxOf { power[it] }
        on = tone.add(10 * log10(peak + 1e-12))
        blocks++
        reader.add(blocks * size * 1000 / SAMPLE_RATE, on)
        code = reader.code()
    }) { Decoded(code, on, R.string.morseread_sound_hint) { reader.clear(); code = "" } }
}

@Composable
private fun Decoded(code: String, on: Boolean, hint: Int, clear: () -> Unit) {
    val context = LocalContext.current
    val lamp by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest, tween(60), label = "signal")
    val text = fromMorse(code)
    Section {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(lamp))
            Text(stringResource(if (on) R.string.morseread_signal else R.string.morseread_pause))
        }
        SelectionContainer { Text(text.ifEmpty { "–" }, style = MaterialTheme.typography.headlineSmall) }
        Text(code.takeLast(200), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (code.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ context.copyText(text) }) { Text(stringResource(R.string.copy)) }
            TextButton(clear) { Text(stringResource(R.string.clear)) }
        }
        Hint(hint)
    }
}

/** Tesseract reads its language data from files, so the assets are unpacked once per app version. */
private fun languageData(context: Context): File {
    val root = File(context.noBackupFilesDir, "ocr-${BuildConfig.VERSION_CODE}")
    val folder = File(root, "tessdata").apply { mkdirs() }
    for (name in context.assets.list("tessdata").orEmpty()) {
        val target = File(folder, name)
        if (target.exists()) continue
        // Renamed when complete: a half-written file would stay broken for good.
        val part = File(folder, "$name.part")
        context.assets.open("tessdata/$name").use { input -> part.outputStream().use { input.copyTo(it) } }
        if (!part.renameTo(target)) throw IOException("cannot unpack $name")
    }
    return root
}

private fun recognize(context: Context, picture: Bitmap): String {
    val tesseract = TessBaseAPI()
    try {
        if (!tesseract.init(languageData(context).path, if (Locale.getDefault().language == "de") "deu+eng" else "eng+deu")) throw IOException("no language data")
        tesseract.setImage(if (picture.config == Bitmap.Config.ARGB_8888) picture else picture.copy(Bitmap.Config.ARGB_8888, false))
        return tesseract.utF8Text.orEmpty().trim()
    } finally {
        tesseract.recycle()
    }
}

@Composable
fun TextScanTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf<PreviewView?>(null) }
    var busy by remember { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    fun read(load: () -> Bitmap) = scope.launch {
        busy = true; message = null
        try {
            val found = withContext(Dispatchers.Default) { recognize(context, load()) }
            if (found.isEmpty()) message = R.string.textscan_nothing else text = found
        } catch (_: IOException) {
            message = R.string.textscan_failed
        } finally {
            busy = false
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) read { loadPicture(context, uri, 2000) } }
    val t = text
    if (t != null) {
        BackHandler { text = null }
        return Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.Edge), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) {
            Section {
                SelectionContainer { Text(t) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ context.copyText(t) }) { Text(stringResource(R.string.copy)) }
                    FilledTonalButton({ context.shareText(t) }) { Text(stringResource(R.string.share)) }
                }
                Hint(R.string.textscan_check)
            }
            Button({ text = null }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan_again)) }
        }
    }
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_view) {
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize(), onView = { view = it })
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (message != null) WarningText(message!!) else Hint(R.string.textscan_hint)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ view?.bitmap?.let { read { it } } }, enabled = !busy) { Text(stringResource(R.string.textscan_read)) }
                    FilledTonalButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy) { Text(stringResource(R.string.scan_picture)) }
                }
            }
        }
    }
}
