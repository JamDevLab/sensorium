package de.jamdevlab.sensorium.device

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import kotlinx.coroutines.delay

/** The rear flash as a lamp. Works without the camera permission. */
class Torch(context: Context) {
    private val cameras = context.getSystemService(CameraManager::class.java)
    private val id: String? = try {
        cameras.cameraIdList.firstOrNull {
            val c = cameras.getCameraCharacteristics(it)
            c[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true && c[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK
        }
    } catch (_: CameraAccessException) {
        null
    }
    val available = id != null

    /** Number of brightness steps, 1 when the phone cannot dim the flash (needs Android 13). */
    val maxLevel: Int = if (id != null && Build.VERSION.SDK_INT >= 33)
        cameras.getCameraCharacteristics(id)[CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL] ?: 1 else 1

    /** False when another app holds the camera. */
    fun set(on: Boolean, level: Int = maxLevel): Boolean {
        if (id == null) return false
        return try {
            if (on && maxLevel > 1 && Build.VERSION.SDK_INT >= 33) cameras.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, maxLevel))
            else cameras.setTorchMode(id, on)
            true
        } catch (_: CameraAccessException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}

/** Runs on/off steps from morseSteps(); [output] is always switched off at the end. */
suspend fun runSteps(steps: List<Pair<Boolean, Int>>, unitMs: Long, output: (Boolean) -> Unit) {
    try {
        for ((on, units) in steps) { output(on); delay(units * unitMs) }
    } finally {
        output(false)
    }
}
