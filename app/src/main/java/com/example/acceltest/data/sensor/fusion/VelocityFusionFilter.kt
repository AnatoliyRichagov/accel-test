package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.core.Constants

/**
 * One-dimensional Kalman filter for the vehicle velocity.
 *
 * **Prediction** integrates the longitudinal acceleration reported by the IMU (50-100 Hz):
 * ```
 * v(t_k) = v(t_{k-1}) + a_long(t_k) * dt
 * ```
 *
 * **Correction** blends the dead-reckoned estimate with a GNSS speed measurement:
 * ```
 * innovation = v_gps - v_est
 * v_fused    = v_est + K * innovation
 * ```
 *
 * The gain `K` is derived from the state variance - which grows with the accelerometer noise -
 * and the GNSS measurement variance, which is computed from the reported position accuracy.
 * A precise fix therefore corrects aggressively while a degraded fix is barely trusted.
 *
 * The filter works internally in SI units (m/s, m/s^2) and exposes km/h for the UI.
 */
class VelocityFusionFilter(
    private val processNoise: Double = Constants.VELOCITY_PROCESS_NOISE,
    private val accelNoiseStd: Double = Constants.ACCEL_NOISE_STD_MPS2,
    private val initialVariance: Double = Constants.INITIAL_VELOCITY_VARIANCE,
) {

    private var velocityMps: Double = 0.0
    private var variance: Double = initialVariance
    private var lastTimestampMillis: Long = 0L
    private var hasTimestamp: Boolean = false

    /** Current velocity estimate in km/h (signed). */
    val velocityKmh: Double
        get() = velocityMps * Constants.MS_TO_KMH

    /** Current speed estimate in km/h, never negative. */
    val speedKmh: Double
        get() = velocityKmh.coerceAtLeast(0.0)

    /** Current variance of the velocity estimate ((m/s)^2). */
    fun variance(): Double = variance

    /**
     * Prediction step using the longitudinal acceleration.
     *
     * @param accelerationMps2 Longitudinal acceleration in m/s^2.
     * @param timestampMillis Monotonic timestamp of the sample in milliseconds.
     * @return the updated velocity in km/h.
     */
    fun predict(accelerationMps2: Double, timestampMillis: Long): Double {
        if (!hasTimestamp) {
            lastTimestampMillis = timestampMillis
            hasTimestamp = true
            return velocityKmh
        }
        val dt = (timestampMillis - lastTimestampMillis) / 1000.0
        lastTimestampMillis = timestampMillis
        if (dt <= 0.0) return velocityKmh

        val clampedDt = minOf(dt, Constants.MAX_IMU_DT_SEC)
        velocityMps += accelerationMps2 * clampedDt
        // The estimate gets less trustworthy the longer it is dead-reckoned.
        variance += processNoise * clampedDt + accelNoiseStd * accelNoiseStd * clampedDt * clampedDt
        return velocityKmh
    }

    /**
     * Correction step using a GNSS speed measurement.
     *
     * @param speedKmh Measured ground speed in km/h.
     * @param accuracyMeters Reported horizontal accuracy in meters.
     * @param timestampMillis Monotonic timestamp of the fix in milliseconds.
     * @return the updated velocity in km/h.
     */
    fun correct(speedKmh: Double, accuracyMeters: Double, timestampMillis: Long): Double {
        if (!hasTimestamp) {
            lastTimestampMillis = timestampMillis
            hasTimestamp = true
            velocityMps = speedKmh / Constants.MS_TO_KMH
            variance = initialVariance
            return velocityKmh
        }

        val measurementVariance = gpsSpeedStd(accuracyMeters).let { it * it }
        val innovationVariance = variance + measurementVariance
        val gain = variance / innovationVariance

        velocityMps += gain * (speedKmh / Constants.MS_TO_KMH - velocityMps)
        variance = (1.0 - gain) * variance
        return velocityKmh
    }

    /**
     * Restarts the filter, e.g. after the vehicle has come to a stop.
     */
    fun reset(initialSpeedKmh: Double = 0.0, timestampMillis: Long = 0L) {
        velocityMps = initialSpeedKmh / Constants.MS_TO_KMH
        variance = initialVariance
        lastTimestampMillis = timestampMillis
        hasTimestamp = timestampMillis > 0L
    }

    private fun gpsSpeedStd(accuracyMeters: Double): Double =
        (accuracyMeters * Constants.GPS_ACCURACY_TO_SPEED_STD)
            .coerceIn(Constants.MIN_GPS_SPEED_STD_MPS, Constants.MAX_GPS_SPEED_STD_MPS)
}
