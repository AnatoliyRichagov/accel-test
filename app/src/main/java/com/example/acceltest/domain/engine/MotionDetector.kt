package com.example.acceltest.domain.engine

import com.example.acceltest.core.Constants

/**
 * Detects launch from standstill, sustained motion, and stop or abort conditions
 * with hysteresis to filter out noise from bumps and traffic.
 *
 * Design decisions (per DESIGN.md §4.2):
 * - Stationary threshold: speed < 1.0 km/h → STATIONARY
 * - Motion start threshold: configurable, 1.5 km/h by default → READY_FOR_TEST
 * - Hysteresis gap: 0.5 km/h between start and stop to avoid flickering
 *
 * The motion start threshold is the measurement-start sensitivity configured in the settings
 * screen: a lower value reacts sooner, a higher value requires more speed before a measurement
 * is armed.
 */
class MotionDetector(
    motionStartThresholdKmh: Double = Constants.MOTION_START_THRESHOLD_KMH,
) {

    /** The current motion status inferred from the latest fused speed. */
    sealed class Status {
        /** Vehicle is effectively stopped. */
        object Stopped : Status()
        /** Vehicle is moving but the test hasn't started yet (below the start threshold). */
        object Rolling : Status()
        /** Vehicle is moving fast enough for a test to start. */
        object Ready : Status()
        /** Vehicle is actively accelerating through a test interval. */
        object InProgress : Status()
    }

    private var lastSpeedKmh: Double = 0.0
    private var lastStatus: Status = Status.Stopped

    /** The currently configured motion start threshold (km/h). */
    @Volatile
    var motionStartThresholdKmh: Double = motionStartThresholdKmh.coerceIn(
        Constants.MIN_START_SENSITIVITY_KMH,
        Constants.MAX_START_SENSITIVITY_KMH,
    )
        set(value) {
            field = value.coerceIn(
                Constants.MIN_START_SENSITIVITY_KMH,
                Constants.MAX_START_SENSITIVITY_KMH,
            )
        }

    /** Hysteresis gap between start and stop thresholds. */
    private val hysteresisGap = 0.5

    /**
     * Update the detector with a new fused speed sample and return the new status.
     *
     * [isVehicleStationary] is authoritative when the fusion pipeline has confirmed rest; it
     * prevents a stale or drifting speed value from reporting the vehicle as moving.
     */
    @Synchronized
    fun update(speedKmh: Double, isVehicleStationary: Boolean = false): Status {
        this.lastSpeedKmh = speedKmh
        val status = when {
            isVehicleStationary -> Status.Stopped
            speedKmh <= Constants.STATIONARY_SPEED_THRESHOLD_KMH - hysteresisGap -> Status.Stopped
            speedKmh < motionStartThresholdKmh ->
                // Below the configured start threshold: rolling, no test yet
                Status.Rolling
            speedKmh >= motionStartThresholdKmh -> Status.Ready
            else -> lastStatus
        }
        lastStatus = status
        return status
    }

    /** The most recent status returned by [update]. */
    fun currentStatus(): Status = lastStatus

    /** Reset the detector to stationary. */
    fun reset() {
        lastSpeedKmh = 0.0
        lastStatus = Status.Stopped
    }
}
