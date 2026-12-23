package de.jamdevlab.sensorium.ui.tools

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.jamdevlab.sensorium.R
import de.jamdevlab.sensorium.core.formatDuration
import de.jamdevlab.sensorium.core.formatNumber
import de.jamdevlab.sensorium.device.sensorFlow
import de.jamdevlab.sensorium.device.sensors
import de.jamdevlab.sensorium.ui.BigValue
import de.jamdevlab.sensorium.ui.HistoryChart
import de.jamdevlab.sensorium.ui.KeyValue
import de.jamdevlab.sensorium.ui.Section
import de.jamdevlab.sensorium.ui.WhileVisible
import de.jamdevlab.sensorium.ui.num
import de.jamdevlab.sensorium.ui.push
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch

@Composable
fun BatteryTool() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(BatteryManager::class.java) }
    var state by remember { mutableStateOf<Intent?>(null) }
    var milliamps by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<Float>() }
    WhileVisible {
        while (true) {
            // Without a receiver this returns the last battery broadcast.
            state = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val raw = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            // Android asks for microamperes, Samsung reports milliamperes. A phone in use never draws under 10 mA.
            milliamps = if (raw == Int.MIN_VALUE) 0 else if (abs(raw) < 10_000) raw else raw / 1000
            history.push(milliamps.toFloat())
            delay(1000)
        }
    }
    val s = state ?: return
    val percent = 100 * s.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / s.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val volts = s.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000.0
    val status = s.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING
    BigValue("$percent", "%", stringResource(when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> R.string.battery_charging; BatteryManager.BATTERY_STATUS_FULL -> R.string.battery_full; else -> R.string.battery_discharging
    }))
    LinearProgressIndicator({ percent / 100f }, Modifier.fillMaxWidth())
    Section {
        KeyValue(stringResource(R.string.battery_temperature), "${num(s.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0)} °C")
        KeyValue(stringResource(R.string.battery_voltage), "${num(volts, 2)} V")
        KeyValue(stringResource(R.string.battery_current), "$milliamps mA")
        KeyValue(stringResource(R.string.battery_power), "${num(abs(milliamps) / 1000.0 * volts, 2)} W")
        KeyValue(stringResource(R.string.battery_source), stringResource(when (s.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
            BatteryManager.BATTERY_PLUGGED_AC -> R.string.battery_ac; BatteryManager.BATTERY_PLUGGED_USB -> R.string.battery_usb; BatteryManager.BATTERY_PLUGGED_WIRELESS -> R.string.battery_wireless; else -> R.string.battery_none
        }))
        KeyValue(stringResource(R.string.battery_health), stringResource(when (s.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> R.string.battery_health_good; BatteryManager.BATTERY_HEALTH_OVERHEAT -> R.string.battery_health_hot; BatteryManager.BATTERY_HEALTH_COLD -> R.string.battery_health_cold; BatteryManager.BATTERY_HEALTH_DEAD, BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE, BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> R.string.battery_health_bad; else -> R.string.unknown
        }))
        if (Build.VERSION.SDK_INT >= 34) s.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1).takeIf { it > 0 }?.let { KeyValue(stringResource(R.string.battery_cycles), "$it") }
        val charge = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        // The estimate is too rough when the battery is nearly empty.
        if (charge > 0 && percent >= 20) KeyValue(stringResource(R.string.battery_capacity), "≈ ${charge / 10 / percent} mAh")
        if (charging) manager.computeChargeTimeRemaining().takeIf { it > 0 }?.let { KeyValue(stringResource(R.string.battery_remaining), formatDuration(it, false).let { t -> if (it >= 3_600_000) t.dropLast(3) + " h" else "$t min" }) }
    }
    Section(R.string.battery_current_chart) { HistoryChart(history, 100f, stringResource(R.string.battery_current)) }
}

@Composable
fun SensorsTool() {
    val context = LocalContext.current
    val all = remember { context.sensors.getSensorList(Sensor.TYPE_ALL).distinctBy { it.name + it.type } }
    var open by remember { mutableStateOf<Sensor?>(null) }
    Text(stringResource(R.string.sensors_count, all.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
    all.forEach { sensor ->
        Card({ open = if (open == sensor) null else sensor }, Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(sensor.name, style = MaterialTheme.typography.titleSmall)
                Text(sensor.stringType.substringAfterLast('.'), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (open == sensor) SensorDetails(sensor)
            }
        }
    }
}

@Composable
private fun SensorDetails(sensor: Sensor) {
    val context = LocalContext.current
    // One-shot sensors need a different API and only fire once.
    val live = sensor.reportingMode != Sensor.REPORTING_MODE_ONE_SHOT
    val reading by remember(sensor) { if (live) context.sensorFlow(sensor) else kotlinx.coroutines.flow.emptyFlow() }.collectAsStateWithLifecycle(null)
    Text(reading?.values?.take(6)?.joinToString("   ") { num(it, 3) } ?: stringResource(R.string.waiting), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    KeyValue(stringResource(R.string.sensor_vendor), sensor.vendor)
    KeyValue(stringResource(R.string.sensor_range), num(sensor.maximumRange, 2))
    KeyValue(stringResource(R.string.sensor_resolution), formatNumber(sensor.resolution.toDouble(), 3))
    KeyValue(stringResource(R.string.battery_current), "${num(sensor.power, 2)} mA")
    if (sensor.minDelay > 0) KeyValue(stringResource(R.string.sensor_rate), "${1_000_000 / sensor.minDelay} Hz")
}

@Composable
fun DeviceTool() {
    val context = LocalContext.current
    val gb = 1_000_000_000.0
    Section(R.string.device_phone) {
        KeyValue(stringResource(R.string.device_model), "${Build.MANUFACTURER} ${Build.MODEL}")
        KeyValue("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        KeyValue(stringResource(R.string.device_patch), Build.VERSION.SECURITY_PATCH)
        if (Build.VERSION.SDK_INT >= 31) KeyValue(stringResource(R.string.device_chip), "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}")
        KeyValue(stringResource(R.string.device_cores), "${Runtime.getRuntime().availableProcessors()} · ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}")
        KeyValue("Kernel", System.getProperty("os.version").orEmpty().substringBefore('-'))
        KeyValue(stringResource(R.string.device_uptime), (SystemClock.elapsedRealtime() / 60_000).let { "${it / 1440} d ${it / 60 % 24} h ${it % 60} min" })
    }
    Section(R.string.device_memory) {
        val memory = remember { ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) } }
        val disk = remember { StatFs(Environment.getDataDirectory().path) }
        KeyValue("RAM", stringResource(R.string.device_free, num(memory.availMem / gb), num(memory.totalMem / gb)))
        KeyValue(stringResource(R.string.device_storage), stringResource(R.string.device_free, num(disk.availableBytes / gb, 0), num(disk.totalBytes / gb, 0)))
    }
    Section(R.string.device_display) {
        val m = context.resources.displayMetrics
        val display = LocalView.current.display
        val mode = display?.mode
        if (mode != null) {
            KeyValue(stringResource(R.string.device_resolution), "${mode.physicalWidth} × ${mode.physicalHeight}")
            KeyValue(stringResource(R.string.device_refresh), "${num(display.refreshRate, 0)} Hz (max. ${num(display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate, 0)} Hz)")
        }
        KeyValue(stringResource(R.string.device_density), "${num(m.xdpi, 0)} ppi")
    }
    val cameras = remember { readCameras(context) }
    if (cameras.isNotEmpty()) Section(R.string.device_cameras) {
        cameras.forEach { c -> KeyValue(stringResource(if (c.front) R.string.device_front else R.string.device_back) + " ${c.id}", c.text) }
    }
}

private class CameraFacts(val id: String, val front: Boolean, val text: String)

private fun readCameras(context: Context): List<CameraFacts> = try {
    val manager = context.getSystemService(CameraManager::class.java)
    manager.cameraIdList.map { id ->
        val c = manager.getCameraCharacteristics(id)
        val pixels = c[CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE]
        CameraFacts(id, c[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_FRONT, listOfNotNull(
            pixels?.let { "${num(it.width * it.height / 1e6)} MP" },
            c[CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES]?.firstOrNull()?.let { "f/${num(it)}" },
            c[CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS]?.firstOrNull()?.let { "${num(it)} mm" },
        ).joinToString(" · "))
    }
} catch (_: CameraAccessException) {
    emptyList()
}
