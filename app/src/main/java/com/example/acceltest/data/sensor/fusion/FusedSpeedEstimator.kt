package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.core.Constants
import com.example.acceltest.core.math.Vector3
import com.example.acceltest.data.sensor.orientation.GravityCompensator
import com.example.acceltest.data.sensor.orientation.OrientationTracker
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.GpsUpdate
import com.example.acceltest.domain.model.SensorSample
import kotlin.math.abs

/**
 * Orchestrates orientation tracking, gravity compensation and the velocity filter into a single
 * fused speed stream.
 *
 * Pipeline for every IMU sample (50-100 Hz):
 * 1. Rotate the raw device acceleration into the world frame.
 * 2. Remove gravity (vertical low-pass estimate) and the learned horizontal sensor bias.
 * 3. Infer or reuse the vehicle forward direction.
 * 4. Project the remaining acceleration onto the forward axis.
 * 5. Feed the longitudinal acceleration into the Kalman filter (prediction step).
 *
 * Every GNSS update (1-5 Hz) corrects the filter and refreshes the forward direction.
 *
 * The estimator also owns rest detection. A stationary phone must never integrate a tiny
 * accelerometer bias forever: doing so slowly creates a fictitious speed and eventually starts
 * a timer. Quiet accelerometer samples are therefore confirmed as rest before the velocity
 * estimate is reset, while a fresh GNSS speed is used to prevent a false reset during cruise.
 *
 * The class is not thread safe on its own; [onSensorSample] and [onGpsUpdate] are synchronized
 * because the IMU and the GNSS callbacks arrive on different threads.
 */
class FusedSpeedEstimator(
    private val orientationTracker: OrientationTracker = OrientationTracker(),
    private val gravityCompensator: GravityCompensator = GravityCompensator(),
    private val velocityFilter: VelocityFusionFilter = VelocityFusionFilter(),
) {

    private var lastTimestampMillis: Long = 0L
    private var hasTimestamp: Boolean = false

    /** Direction agnostic speed magnitude, used to bootstrap the forward direction. */
    private var magnitudeSpeedKmh: Double = 0.0
    private var previousMagnitudeSpeedKmh: Double = 0.0

    /** Last two GNSS speeds, used to detect whether the vehicle is speeding up. */
    private var previousGpsSpeedKmh: Double? = null
    private var lastGpsSpeedKmh: Double? = null
    private var lastGpsTimestampMillis: Long = 0L

    /** Last velocity reported by the filter, used as fallback trend source. */
    private var previousVelocityKmh: Double = 0.0

    /** First timestamp of the current quiet accelerometer interval. */
    private var quietSinceTimestampMillis: Long? = null

    /** True once the IMU or a GNSS fix has confirmed that the vehicle is stationary. */
    private var restDetected: Boolean = false

    /** Most recent timestamp at which meaningful vehicle motion was observed. */
    private var lastMotionTimestampMillis: Long = 0L

    /** True after the IMU or GNSS has observed motion at least once. */
    private var hasObservedMotion: Boolean = false

    /**
     * Processes one IMU sample.
     *
     * @return the new fused speed sample, or null when the sample was out of order.
     */
    @Synchronized
    fun onSensorSample(sample: SensorSample): FusedSpeedSample? {
        val timestampMillis = sample.timestampNanos / 1_000_000L
        if (hasTimestamp && timestampMillis <= lastTimestampMillis) return null

        val dtSeconds = if (!hasTimestamp) {
            0.0
        } else {
            (timestampMillis - lastTimestampMillis) / 1000.0
        }
        lastTimestampMillis = timestampMillis
        hasTimestamp = true

        val worldLinear = gravityCompensator.compensate(
            acceleration = sample.acceleration,
            rotation = sample.rotation,
            timestampNanos = sample.timestampNanos,
        )
        val horizontal = worldLinear.horizontal()
        if (horizontal.length() > Constants.REST_ACCELERATION_THRESHOLD_MPS2) {
            lastMotionTimestampMillis = timestampMillis
            hasObservedMotion = true
        }

        // A sustained quiet IMU signal is rest. Do not integrate any residual while it lasts.
        updateRestDetection(
            horizontalMagnitude = horizontal.length(),
            timestampMillis = timestampMillis,
        )
        if (restDetected) {
            magnitudeSpeedKmh = 0.0
            previousMagnitudeSpeedKmh = 0.0
            velocityFilter.reset(initialSpeedKmh = 0.0, timestampMillis = timestampMillis)
            return FusedSpeedSample(
                timestampMillis = timestampMillis,
                speedKmh = 0.0,
                isVehicleStationary = true,
            )
        }

        // Direction agnostic magnitude: always grows while the vehicle accelerates, no matter
        // which way it points. Only used to bootstrap the forward direction.
        if (dtSeconds > 0.0) {
            previousMagnitudeSpeedKmh = magnitudeSpeedKmh
            magnitudeSpeedKmh += horizontal.length() * dtSeconds * Constants.MS_TO_KMH
        }

        if (mayInferForwardDirection()) {
            orientationTracker.updateFromAcceleration(horizontal, isSpeedingUp())
        }

        val forward = orientationTracker.forwardVector()
        val longitudinal = gravityCompensator.longitudinalAcceleration(worldLinear, forward)
        val velocityKmh = velocityFilter.predict(
            accelerationMps2 = removeAccelerationNoise(longitudinal.toDouble()),
            timestampMillis = timestampMillis,
        )

        previousVelocityKmh = velocityKmh
        return FusedSpeedSample(
            timestampMillis = timestampMillis,
            speedKmh = velocityKmh.coerceAtLeast(0.0),
            isVehicleStationary = false,
        )
    }

    /**
     * Processes one GNSS update.
     *
     * @return the fused speed sample after the correction step.
     */
    @Synchronized
    fun onGpsUpdate(update: GpsUpdate): FusedSpeedSample {
        orientationTracker.updateFromBearing(update.bearingDegrees, update.speedKmh)

        if (update.hasSpeed) {
            previousGpsSpeedKmh = lastGpsSpeedKmh
            lastGpsSpeedKmh = update.speedKmh
            lastGpsTimestampMillis = update.timestampMillis
            if (update.speedKmh > Constants.STATIONARY_SPEED_THRESHOLD_KMH) {
                lastMotionTimestampMillis = update.timestampMillis
                hasObservedMotion = true
            }
            velocityFilter.correct(
                speedKmh = update.speedKmh,
                accuracyMeters = update.accuracyMeters,
                timestampMillis = update.timestampMillis,
            )
        }

        val gpsReportsStationary = update.hasSpeed &&
            update.speedKmh <= Constants.STATIONARY_SPEED_THRESHOLD_KMH
        val imuHasBeenQuiet = !hasObservedMotion ||
            (lastMotionTimestampMillis > 0L &&
                update.timestampMillis - lastMotionTimestampMillis >= Constants.REST_CONFIRMATION_MS)
        if (gpsReportsStationary && imuHasBeenQuiet) {
            // A zero-speed fix is useful only when the IMU is not showing active acceleration.
            // Indoors, stale GNSS fixes may report zero while the car is actually moving.
            restDetected = true
            quietSinceTimestampMillis = update.timestampMillis
            magnitudeSpeedKmh = 0.0
            previousMagnitudeSpeedKmh = 0.0
            velocityFilter.reset(initialSpeedKmh = 0.0, timestampMillis = update.timestampMillis)
        }

        val speedKmh = velocityFilter.speedKmh
        previousVelocityKmh = speedKmh
        return FusedSpeedSample(
            timestampMillis = update.timestampMillis,
            speedKmh = speedKmh,
            isVehicleStationary = restDetected,
        )
    }

    /** Current forward vector, exposed for diagnostics and tests. */
    fun forwardVector(): Vector3 = orientationTracker.forwardVector()

    /** Clears all internal state, e.g. after the vehicle has come to a stop. */
    @Synchronized
    fun reset() {
        orientationTracker.reset()
        gravityCompensator.reset()
        velocityFilter.reset()
        lastTimestampMillis = 0L
        hasTimestamp = false
        magnitudeSpeedKmh = 0.0
        previousMagnitudeSpeedKmh = 0.0
        previousGpsSpeedKmh = null
        lastGpsSpeedKmh = null
        lastGpsTimestampMillis = 0L
        previousVelocityKmh = 0.0
        quietSinceTimestampMillis = null
        restDetected = false
        lastMotionTimestampMillis = 0L
        hasObservedMotion = false
    }

    /**
     * The forward direction may only be inferred from the IMU while the GNSS course is still
     * unusable, i.e. at the very beginning of a run.
     */
    private fun mayInferForwardDirection(): Boolean {
        if (orientationTracker.forwardSource() == OrientationTracker.ForwardSource.GPS_BEARING) {
            return false
        }
        return magnitudeSpeedKmh <= Constants.FORWARD_INFERENCE_MAX_SPEED_KMH
    }

    /**
     * Detects whether the vehicle is speeding up. The GNSS speed trend is preferred; the fused
     * velocity trend is used while the GNSS is not updating; the direction agnostic magnitude is
     * only used for the very first samples.
     */
    private fun isSpeedingUp(): Boolean {
        val previousGps = previousGpsSpeedKmh
        val currentGps = lastGpsSpeedKmh
        if (previousGps != null && currentGps != null && lastGpsTimestampMillis > 0L) {
            return currentGps > previousGps + Constants.GPS_SPEED_TREND_EPSILON_KMH
        }
        if (lastGpsTimestampMillis > 0L) {
            return velocityFilter.velocityKmh > previousVelocityKmh + Constants.GPS_SPEED_TREND_EPSILON_KMH
        }
        return magnitudeSpeedKmh > previousMagnitudeSpeedKmh
    }

    /**
     * Updates the rest state from the current IMU sample.
     *
     * Rest requires a quiet accelerometer for [Constants.REST_CONFIRMATION_MS]. Without a fresh
     * GNSS fix, only a low estimated speed may be reset; this avoids mistaking constant-speed
     * cruise for a stop when GNSS is unavailable.
     */
    private fun updateRestDetection(
        horizontalMagnitude: Float,
        timestampMillis: Long,
    ) {
        val gpsIsFresh = hasFreshGps(timestampMillis)
        val gpsReportsMotion = gpsIsFresh &&
            (lastGpsSpeedKmh ?: 0.0) > Constants.STATIONARY_SPEED_THRESHOLD_KMH
        val quiet = horizontalMagnitude <= Constants.REST_ACCELERATION_THRESHOLD_MPS2 &&
            !gpsReportsMotion

        if (!quiet) {
            quietSinceTimestampMillis = null
            restDetected = false
            return
        }

        if (restDetected) return

        val quietSince = quietSinceTimestampMillis ?: timestampMillis.also {
            quietSinceTimestampMillis = it
        }
        val quietDuration = timestampMillis - quietSince
        val gpsReportsStop = gpsIsFresh &&
            (lastGpsSpeedKmh ?: 0.0) <= Constants.STATIONARY_SPEED_THRESHOLD_KMH
        val estimatedSpeedIsLow =
            velocityFilter.speedKmh <= Constants.REST_RESET_MAX_SPEED_KMH

        if (quietDuration >= Constants.REST_CONFIRMATION_MS &&
            (gpsReportsStop || estimatedSpeedIsLow)
        ) {
            restDetected = true
        }
    }

    /** True when the most recent GNSS speed is recent enough to describe the current motion. */
    private fun hasFreshGps(timestampMillis: Long): Boolean =
        lastGpsTimestampMillis > 0L &&
            timestampMillis >= lastGpsTimestampMillis &&
            timestampMillis - lastGpsTimestampMillis <= Constants.GPS_STALE_AFTER_MS

    /** Removes static accelerometer noise around zero before it is integrated. */
    private fun removeAccelerationNoise(accelerationMps2: Double): Double =
        if (abs(accelerationMps2) <= Constants.ACCELERATION_DEADBAND_MPS2) {
            0.0
        } else {
            accelerationMps2
        }
}
