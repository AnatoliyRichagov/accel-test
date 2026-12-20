package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.core.math.Interpolation
import com.example.acceltest.domain.model.FusedSpeedSample

/**
 * Computes the exact millisecond at which a speed threshold is crossed.
 *
 * The fused speed stream is sampled at the IMU rate, but the timers must report millisecond
 * precision, so the crossing time is interpolated between the two samples that bracket the
 * threshold (see DESIGN.md section 3.3).
 */
class ThresholdInterpolator {

    /**
     * Returns the timestamp of the threshold crossing between [previous] and [current].
     *
     * @return the interpolated crossing timestamp, or null when the threshold is not crossed
     *   within this sample pair.
     */
    fun crossingTimestamp(
        previous: FusedSpeedSample,
        current: FusedSpeedSample,
        thresholdKmh: Double,
    ): Long? {
        val previousSpeed = previous.speedKmh
        val currentSpeed = current.speedKmh

        // A threshold is only crossed upwards, so a falling speed can never cross it.
        if (currentSpeed < previousSpeed) return null

        // The speed is still below the threshold.
        if (currentSpeed < thresholdKmh) return null

        // The threshold was already exceeded before this sample pair.
        if (previousSpeed >= thresholdKmh) return previous.timestampMillis

        // The speed did not change, so the threshold was reached exactly at the current sample.
        if (currentSpeed == previousSpeed) return current.timestampMillis

        return Interpolation.interpolateTime(
            timeA = previous.timestampMillis,
            speedA = previousSpeed,
            timeB = current.timestampMillis,
            speedB = currentSpeed,
            targetSpeed = thresholdKmh,
        )
    }

    /**
     * Scans [samples] (oldest first) for the first crossing of [thresholdKmh].
     *
     * @return the crossing timestamp, or null when the threshold is never reached.
     */
    fun firstCrossingTimestamp(
        samples: List<FusedSpeedSample>,
        thresholdKmh: Double,
    ): Long? {
        if (samples.isEmpty()) return null
        samples.first().takeIf { it.speedKmh >= thresholdKmh }?.let { return it.timestampMillis }
        for (index in 1 until samples.size) {
            crossingTimestamp(samples[index - 1], samples[index], thresholdKmh)?.let { return it }
        }
        return null
    }
}
