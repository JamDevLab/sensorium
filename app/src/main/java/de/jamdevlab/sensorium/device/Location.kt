package de.jamdevlab.sensorium.device

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

val Context.locations: LocationManager get() = getSystemService(LocationManager::class.java)

/** GPS positions about once a second. Needs ACCESS_FINE_LOCATION. */
@SuppressLint("MissingPermission")
fun Context.gpsFlow(): Flow<Location> = callbackFlow {
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) { trySend(location) }
        // Without these overrides Android 10 crashes when GPS is switched off (abstract methods before API 30).
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
        @Deprecated("Only called on Android 10")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }
    if (LocationManager.GPS_PROVIDER in locations.allProviders) {
        locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500, 0f, listener, Looper.getMainLooper())
    }
    awaitClose { locations.removeUpdates(listener) }
}

/** Satellites as (used for the position, visible). Needs ACCESS_FINE_LOCATION. */
@SuppressLint("MissingPermission")
fun Context.satelliteFlow(): Flow<Pair<Int, Int>> = callbackFlow {
    val callback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            trySend((0 until status.satelliteCount).count { status.usedInFix(it) } to status.satelliteCount)
        }
    }
    locations.registerGnssStatusCallback(callback, Handler(Looper.getMainLooper()))
    awaitClose { locations.unregisterGnssStatusCallback(callback) }
}

/** Newest position any app has asked for, or null. Null without permission. */
@SuppressLint("MissingPermission")
fun Context.lastPosition(): Location? = try {
    locations.getProviders(true).mapNotNull { locations.getLastKnownLocation(it) }.maxByOrNull { it.time }
} catch (_: SecurityException) {
    null
}
