package de.jamdevlab.sensorium.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class Reading(val values: FloatArray, val timeNs: Long, val accuracy: Int)

val Context.sensors: SensorManager get() = getSystemService(SensorManager::class.java)

fun Context.hasSensor(type: Int) = sensors.getDefaultSensor(type) != null

fun Context.sensorFlow(sensor: Sensor, periodUs: Int = SensorManager.SENSOR_DELAY_UI): Flow<Reading> = callbackFlow {
    val listener = object : SensorEventListener {
        // The system reuses the event object, so the values are copied.
        override fun onSensorChanged(e: SensorEvent) { trySend(Reading(e.values.clone(), e.timestamp, e.accuracy)) }
        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }
    sensors.registerListener(listener, sensor, periodUs)
    awaitClose { sensors.unregisterListener(listener) }
}

/** Latest reading while the screen is visible; null before the first event. Only for sensors that exist. */
@Composable
fun sensorState(type: Int, periodUs: Int = SensorManager.SENSOR_DELAY_GAME): State<Reading?> {
    val context = LocalContext.current
    val flow = remember(type) { context.sensorFlow(context.sensors.getDefaultSensor(type)!!, periodUs) }
    return flow.collectAsStateWithLifecycle(null)
}
