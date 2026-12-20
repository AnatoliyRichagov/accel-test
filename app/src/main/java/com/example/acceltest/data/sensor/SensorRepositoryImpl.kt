package com.example.acceltest.data.sensor

import com.example.acceltest.core.time.SystemTimeSource
import com.example.acceltest.data.sensor.fusion.FusedSpeedEstimator
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.GpsFix
import com.example.acceltest.domain.model.GpsUpdate
import com.example.acceltest.domain.model.SatelliteStatus
import com.example.acceltest.domain.repository.SensorRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Combines the platform data sources with the fusion pipeline and exposes them as
 * [SensorRepository].
 *
 * [start] begins collecting the IMU and GNSS streams, [stop] cancels both jobs. The exposed
 * flows are state flows, so late subscribers immediately receive the latest values.
 */
class SensorRepositoryImpl(
    private val sensorDataSource: AndroidSensorDataSource,
    private val locationDataSource: AndroidLocationDataSource,
    private val estimator: FusedSpeedEstimator = FusedSpeedEstimator(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : SensorRepository {

    private val _fusedSpeed = MutableStateFlow(FusedSpeedSample(0L, 0.0))
    private val _gpsFix = MutableStateFlow(GpsFix.UNKNOWN)

    /** The most recent GNSS satellite constellation, used to enrich the location fixes. */
    private val satelliteStatus = MutableStateFlow(SatelliteStatus.UNKNOWN)

    private var sensorJob: Job? = null
    private var locationJob: Job? = null
    private var satelliteJob: Job? = null

    override fun observeFusedSpeed(): Flow<FusedSpeedSample> = _fusedSpeed.asStateFlow()

    override fun observeGpsFix(): Flow<GpsFix> = _gpsFix.asStateFlow()

    override fun start() {
        if (sensorJob != null) return

        sensorJob = scope.launch {
            sensorDataSource.samples().collect { sample ->
                estimator.onSensorSample(sample)?.let { _fusedSpeed.value = it }
            }
        }

        locationJob = scope.launch {
            locationDataSource.updates().collect { update ->
                val satellites = satelliteStatus.value
                _gpsFix.value = update.toGpsFix(
                    nowMillis = SystemTimeSource().elapsedRealtimeNanos() / 1_000_000L,
                    satellites = satellites,
                )
                _fusedSpeed.value = estimator.onGpsUpdate(update)
            }
        }

        // The fused provider does not report satellites, so the count comes from the platform
        // GNSS status callbacks and is applied to the status bar as it changes.
        satelliteJob = scope.launch {
            locationDataSource.satelliteStatus().collect { status ->
                satelliteStatus.value = status
                _gpsFix.value = _gpsFix.value.copy(
                    satelliteCount = status.usedInFix,
                    satellitesInView = status.visible,
                )
            }
        }
    }

    override fun stop() {
        sensorJob?.cancel()
        sensorJob = null
        locationJob?.cancel()
        locationJob = null
        satelliteJob?.cancel()
        satelliteJob = null
    }
}

/**
 * Maps a GNSS update onto the UI facing GPS status snapshot.
 *
 * @param nowMillis Current monotonic timestamp used to calculate the age of the fix.
 * @param satellites The live satellite constellation reported by the GNSS receiver.
 */
fun GpsUpdate.toGpsFix(
    nowMillis: Long,
    satellites: SatelliteStatus = SatelliteStatus.UNKNOWN,
): GpsFix = GpsFix(
    fixType = when (provider.lowercase()) {
        "gps" -> GpsFix.FIX_TYPE_GPS
        "fused" -> GpsFix.FIX_TYPE_FUSED
        "network", "passive" -> GpsFix.FIX_TYPE_NETWORK
        else -> if (hasSpeed) GpsFix.FIX_TYPE_FUSED else GpsFix.FIX_TYPE_UNKNOWN
    },
    accuracyMeters = accuracyMeters,
    // Some providers report the used-satellite count as a location extra; prefer the live
    // GNSS status count and fall back to the extra when it is larger.
    satelliteCount = maxOf(satelliteCount, satellites.usedInFix),
    updateAgeMillis = (nowMillis - timestampMillis).coerceAtLeast(0L),
    satellitesInView = satellites.visible,
)
