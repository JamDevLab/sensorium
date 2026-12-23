package de.jamdevlab.sensorium.ui

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.jamdevlab.sensorium.R
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.catch

/**
 * Live camera picture. Needs the camera permission.
 * [analyze] gets images on a background thread, as RGBA when [rgba], otherwise YUV; it must not keep them.
 */
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    front: Boolean = false,
    rgba: Boolean = false,
    analyze: ((ImageProxy) -> Unit)? = null,
    onView: (PreviewView) -> Unit = {},
    onCamera: (Camera) -> Unit = {},
) {
    // Previews and screenshot tests have no camera.
    if (LocalInspectionMode.current) return Box(modifier.background(Color.DarkGray))
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    // COMPATIBLE draws into a TextureView, which respects clipping and can be read for the still picture.
    val view = remember { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }
    var failed by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(analyze)
    LaunchedEffect(front, owner) {
        val worker = Executors.newSingleThreadExecutor()
        val useCases = mutableListOf<UseCase>()
        var provider: ProcessCameraProvider? = null
        try {
            provider = ProcessCameraProvider.awaitInstance(context)
            useCases += Preview.Builder().build().apply { surfaceProvider = view.surfaceProvider }
            if (analyze != null) useCases += ImageAnalysis.Builder()
                .setOutputImageFormat(if (rgba) ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888 else ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build().apply { setAnalyzer(worker) { image -> image.use { current?.invoke(it) } } }
            val camera = provider.bindToLifecycle(owner, if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA, *useCases.toTypedArray())
            onView(view)
            onCamera(camera)
            awaitCancellation()
        } catch (e: InitializationException) {
            failed = true
        } catch (e: IllegalArgumentException) {
            // No camera on this side.
            failed = true
        } catch (e: IllegalStateException) {
            // CancellationException is an IllegalStateException too and has to pass.
            if (e is kotlinx.coroutines.CancellationException) throw e
            failed = true
        } finally {
            provider?.unbind(*useCases.toTypedArray())
            worker.shutdown()
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (failed) Missing(R.string.missing_camera) else AndroidView({ view }, Modifier.matchParentSize())
    }
}
