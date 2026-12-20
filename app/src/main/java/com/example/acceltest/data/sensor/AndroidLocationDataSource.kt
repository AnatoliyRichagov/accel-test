package com.example.acceltest.data.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.GpsUpdate
import com.example.acceltest.domain.model.SatelliteStatus
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * Wraps the [FusedLocationProviderClient] and emits location updates with speed, course and
 * quality information.
 *
 * The fused provider does not report the satellite constellation, so [satelliteStatus] uses the
 * platform GNSS status callbacks to provide the real, changing satellite count shown in the
 * status bar.
 */
class AndroidLocationDataSource(
    private val context: Context,
    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context),
    private val locationManager: LocationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager,
) {

    /**
     * Emits one [GpsUpdate] per location fix as long as the flow is collected.
     *
     * The flow completes immediately when the location permission has not been granted.
     */
    @SuppressLint("MissingPermission")
    fun updates(): Flow<GpsUpdate> = flow {
        // The app may start before the runtime-permission dialog has been answered. Keep the
        // collector alive and begin receiving fixes as soon as access is granted.
        while (!hasLocationPermission()) {
            delay(1_000L)
        }
        emitAll(requestUpdates())
    }

    /**
     * Emits the GNSS receiver's satellite constellation whenever it changes.
     *
     * The count comes from the platform GNSS status callback, so it reflects the satellites the
     * receiver actually tracks instead of a hard-coded placeholder. The callback requires the
     * location permission, so the flow waits for a late permission grant; when the registration
     * is refused (for example because only coarse location was granted), the flow keeps
     * reporting the unknown state instead of failing the app.
     */
    fun satelliteStatus(): Flow<SatelliteStatus> = flow {
        while (!hasLocationPermission()) {
            delay(1_000L)
        }
        emitAll(requestSatelliteStatus())
    }

    private fun requestSatelliteStatus(): Flow<SatelliteStatus> = callbackFlow {
        val callback = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                trySend(status.toSatelliteStatus())
            }
        }

        trySend(SatelliteStatus.UNKNOWN)

        val registered = try {
            locationManager.registerGnssStatusCallback(callback, Handler(Looper.getMainLooper()))
        } catch (securityException: SecurityException) {
            false
        }

        awaitClose {
            if (registered) {
                runCatching { locationManager.unregisterGnssStatusCallback(callback) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestUpdates(): Flow<GpsUpdate> = callbackFlow {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            Constants.LOCATION_UPDATE_INTERVAL_MS,
        )
            .setMinUpdateIntervalMillis(Constants.LOCATION_FASTEST_INTERVAL_MS)
            .setMinUpdateDistanceMeters(0f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    trySend(location.toGpsUpdate())
                }
            }
        }

        fusedClient.requestLocationUpdates(request, callback, context.mainLooper)

        awaitClose { fusedClient.removeLocationUpdates(callback) }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}

/**
 * Converts a platform [Location] into the domain [GpsUpdate].
 *
 * The timestamp is based on the monotonic elapsed realtime clock so that it can be compared with
 * the sensor timestamps of the IMU stream.
 */
fun Location.toGpsUpdate(): GpsUpdate = GpsUpdate(
    timestampMillis = elapsedRealtimeNanos / 1_000_000L,
    speedKmh = if (hasSpeed()) speed * Constants.MS_TO_KMH.toDouble() else 0.0,
    hasSpeed = hasSpeed(),
    bearingDegrees = if (hasBearing()) bearing.toDouble() else 0.0,
    accuracyMeters = if (hasAccuracy()) accuracy.toDouble() else 999.0,
    satelliteCount = extras?.getInt(EXTRA_SATELLITES, 0) ?: 0,
    provider = provider ?: "",
)

/**
 * Converts a platform [GnssStatus] into the domain [SatelliteStatus].
 *
 * [GnssStatus.satelliteCount] is the number of satellites the receiver currently tracks, while
 * [GnssStatus.usedInFix] marks the satellites that contributed to the current position fix.
 */
@Suppress("DEPRECATION")
fun GnssStatus.toSatelliteStatus(): SatelliteStatus {
    val visible = satelliteCount
    var used = 0
    for (index in 0 until visible) {
        if (usedInFix(index)) used++
    }
    return SatelliteStatus(visible = visible, usedInFix = used)
}

private const val EXTRA_SATELLITES = "satellites"
