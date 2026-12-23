package de.jamdevlab.sensorium.ui.tools

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.Result
import com.google.zxing.WriterException
import com.google.zxing.client.result.ResultParser
import com.google.zxing.client.result.URIParsedResult
import com.google.zxing.client.result.WifiParsedResult
import com.google.zxing.common.HybridBinarizer
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.password
import de.jamdevlab.sensorium.core.wifiQr
import de.jamdevlab.sensorium.ui.CameraPreview
import de.jamdevlab.sensorium.ui.Choice
import de.jamdevlab.sensorium.ui.Hint
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.PermissionGate
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WarningText
import de.jamdevlab.sensorium.ui.copyText
import de.jamdevlab.sensorium.ui.shareText
import de.jamdevlab.sensorium.ui.startOther
import de.jamdevlab.sensorium.ui.theme.Spacing
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val hints = mapOf(DecodeHintType.TRY_HARDER to true)

private fun decode(source: LuminanceSource): Result? {
    for (s in listOf(source, source.invert())) {
        try {
            return MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(s)), hints)
        } catch (_: ReaderException) {
            // Nothing found in this variant.
        }
    }
    return null
}

/** Brightness plane turned upright, so that bar codes can be read with the phone held normally. */
private fun ImageProxy.luminance(): LuminanceSource {
    val plane = planes[0]
    val data = ByteArray(width * height)
    for (y in 0 until height) {
        plane.buffer.position(y * plane.rowStride)
        plane.buffer.get(data, y * width, width)
    }
    if (imageInfo.rotationDegrees % 180 == 0) return PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
    val turned = ByteArray(data.size)
    for (y in 0 until height) for (x in 0 until width) turned[x * height + height - 1 - y] = data[y * width + x]
    return PlanarYUVLuminanceSource(turned, height, width, 0, 0, height, width, false)
}

/** Loads a picture so that its longer side has at least [size] pixels, unless it is smaller. */
fun loadPicture(context: Context, uri: Uri, size: Int): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    decoder.setTargetSampleSize((maxOf(info.size.width, info.size.height) / size).coerceAtLeast(1))
}

private fun decodePicture(context: Context, uri: Uri): Result? {
    val bitmap = loadPicture(context, uri, 1600)
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return decode(RGBLuminanceSource(bitmap.width, bitmap.height, pixels))
}

@Composable
fun ScannerTool() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var result by remember { mutableStateOf<Result?>(null) }
    var message by remember { mutableStateOf<Int?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var light by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            result = try { withContext(Dispatchers.Default) { decodePicture(context, uri) } } catch (_: java.io.IOException) { null }
            message = if (result == null) R.string.scan_nothing else null
        }
    }
    val r = result
    if (r != null) {
        BackHandler { result = null }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.Edge), verticalArrangement = Arrangement.spacedBy(Spacing.Gap)) { ScanResult(r) { result = null } }
        return
    }
    PermissionGate(Manifest.permission.CAMERA, R.string.why_camera_scan) {
        LifecycleResumeEffect(camera, light) { camera?.cameraControl?.enableTorch(light); onPauseOrDispose { } }
        Box(Modifier.fillMaxSize()) {
            CameraPreview(Modifier.fillMaxSize(), onCamera = { camera = it }, analyze = { image ->
                decode(image.luminance())?.let { found ->
                    scope.launch { if (result == null) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); message = null; result = found } }
                }
            })
            Overlay(Modifier.align(Alignment.BottomCenter)) {
                Hint(message ?: R.string.scan_hint)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (camera?.cameraInfo?.hasFlashUnit() == true) FilledTonalButton({ light = !light }) { Text(stringResource(if (light) R.string.light_off else R.string.light_on)) }
                    FilledTonalButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(stringResource(R.string.scan_picture)) }
                }
            }
        }
    }
}

@Composable
private fun ScanResult(r: Result, again: () -> Unit) {
    val context = LocalContext.current
    val parsed = remember(r) { ResultParser.parseResult(r) }
    Section {
        Text("${r.barcodeFormat.name.replace('_', ' ')} · ${parsed.type.name}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        SelectionContainer {
            Text(if (parsed is WifiParsedResult) "${parsed.ssid}\n${parsed.password.orEmpty()}" else parsed.displayResult, style = MaterialTheme.typography.titleLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ context.copyText(if (parsed is WifiParsedResult) parsed.password.orEmpty() else r.text, parsed is WifiParsedResult) }) { Text(stringResource(if (parsed is WifiParsedResult) R.string.copy_password else R.string.copy)) }
            FilledTonalButton({ context.shareText(r.text) }) { Text(stringResource(R.string.share)) }
        }
    }
    // Only web addresses: codes can also hold links that make other apps act.
    if (parsed is URIParsedResult && Uri.parse(parsed.uri).scheme?.lowercase() in listOf("http", "https")) Section {
        if (parsed.isPossiblyMaliciousURI) WarningText(R.string.scan_suspicious)
        KeyValue(stringResource(R.string.scan_host), Uri.parse(parsed.uri).host.orEmpty())
        Button({ context.startOther(Intent(Intent.ACTION_VIEW, Uri.parse(parsed.uri))) }) { Text(stringResource(R.string.scan_open)) }
    }
    Button(again, Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan_again)) }
}

/** What the creator can make. [digits] formats only take numbers. */
private enum class CodeKind(val format: BarcodeFormat, val label: String?, val digits: Boolean = false) {
    TEXT(BarcodeFormat.QR_CODE, null), WIFI(BarcodeFormat.QR_CODE, null), CODE_128(BarcodeFormat.CODE_128, "Code 128"),
    EAN_13(BarcodeFormat.EAN_13, "EAN-13", true), EAN_8(BarcodeFormat.EAN_8, "EAN-8", true), UPC_A(BarcodeFormat.UPC_A, "UPC-A", true),
    CODE_39(BarcodeFormat.CODE_39, "Code 39"), ITF(BarcodeFormat.ITF, "ITF", true), DATA_MATRIX(BarcodeFormat.DATA_MATRIX, "Data Matrix"),
    PDF_417(BarcodeFormat.PDF_417, "PDF417"), AZTEC(BarcodeFormat.AZTEC, "Aztec"),
}

/** Null when the format cannot hold the text. */
fun codeBitmap(text: String, format: BarcodeFormat): Bitmap? = try {
    val matrix = MultiFormatWriter().encode(text, format, 0, 0, if (format == BarcodeFormat.QR_CODE) mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 3) else emptyMap<EncodeHintType, Any>())
    // Only the QR writer adds its own margin on all sides, scanners need one everywhere.
    val pad = if (format == BarcodeFormat.QR_CODE) 0 else 6
    val bars = matrix.height == 1
    val cols = matrix.width + 2 * pad
    val rows = (if (bars) matrix.width * 2 / 5 else matrix.height) + 2 * pad
    val scale = (1024 / maxOf(cols, rows)).coerceAtLeast(1)
    val pixels = IntArray(cols * scale * rows * scale) { i ->
        val x = i % (cols * scale) / scale - pad; val y = i / (cols * scale) / scale - pad
        val dark = x in 0 until matrix.width && y in 0 until rows - 2 * pad && matrix[x, if (bars) 0 else y]
        if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    Bitmap.createBitmap(pixels, cols * scale, rows * scale, Bitmap.Config.ARGB_8888)
} catch (_: WriterException) {
    null
} catch (_: IllegalArgumentException) {
    // Wrong length, wrong check digit or characters the format does not know.
    null
}

@Composable
fun QrCreateTool() {
    val context = LocalContext.current
    var kind by rememberSaveable { mutableStateOf(CodeKind.TEXT) }
    val wifi = kind == CodeKind.WIFI
    var text by rememberSaveable { mutableStateOf("") }
    var ssid by rememberSaveable { mutableStateOf("") }
    // Not rememberSaveable: that would write the password to disk.
    var secret by remember { mutableStateOf("") }
    val content = if (wifi) (if (ssid.isEmpty()) "" else wifiQr(ssid, secret)) else text
    val bitmap = remember(content, kind) { if (content.isEmpty()) null else codeBitmap(content, kind.format) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri == null || bitmap == null) return@rememberLauncherForActivityResult
        val ok = try { context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } == true } catch (_: java.io.IOException) { false }
        Toast.makeText(context, if (ok) R.string.saved else R.string.save_failed, Toast.LENGTH_SHORT).show()
    }
    Section {
        Choice(CodeKind.entries, kind, { it.label ?: stringResource(if (it == CodeKind.WIFI) R.string.qr_wifi else R.string.qr_text) }) { kind = it }
        if (wifi) {
            OutlinedTextField(ssid, { ssid = it.take(32) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qr_ssid)) }, singleLine = true)
            OutlinedTextField(secret, { secret = it.take(63) }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.qr_password)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        } else OutlinedTextField(text, { text = it.take(2000) }, Modifier.fillMaxWidth(), label = { Text(stringResource(if (kind == CodeKind.TEXT) R.string.qr_content else R.string.content)) }, keyboardOptions = KeyboardOptions(keyboardType = if (kind.digits) KeyboardType.Number else KeyboardType.Text))
        if (kind.digits) Hint(R.string.code_digits)
    }
    if (bitmap != null) {
        Image(bitmap.asImageBitmap(), stringResource(R.string.qr_image), Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat() / bitmap.height).clip(RoundedCornerShape(16.dp)), filterQuality = FilterQuality.None)
        Button({ saver.launch("code.png") }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
    } else if (content.isNotEmpty()) WarningText(R.string.code_invalid)
}
