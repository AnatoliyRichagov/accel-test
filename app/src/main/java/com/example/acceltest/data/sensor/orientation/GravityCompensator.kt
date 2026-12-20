package com.example.acceltest.data.sensor.orientation

import com.example.acceltest.core.Constants
import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import kotlin.math.abs

/**
 * Removes gravity from the device-frame accelerometer signal and extracts the longitudinal
 * (forward) acceleration, supporting arbitrary phone mounting.
 *
 * The accelerometer measures the specific force, i.e. the gravity reaction is included. Rotating
 * the sample into the world frame (X = East, Y = North, Z = Up) places gravity on the vertical
 * axis only, so gravity can be removed independently of how the phone is oriented.
 *
 * The vertical component is tracked with a low-pass filter so that sensor bias and short road
 * bumps do not leak into the longitudinal signal.
 */
class GravityCompensator(
    private val timeConstantSeconds: Double = Constants.GRAVITY_TIME_CONSTANT_SEC.toDouble(),
) {

    private var gravityEstimate: Double = Constants.DEFAULT_GRAVITY.toDouble()
    private var lastTimestampNanos: Long = 0L
    private var hasTimestamp: Boolean = false

    /** Static horizontal bias observed while the phone is at rest, in world coordinates. */
    private var horizontalBias: Vector3 = Vector3.ZERO
    private var hasHorizontalBias: Boolean = false
    private var lastBiasTimestampNanos: Long = 0L

    /**
     * Transforms a device-frame sample into world-frame linear acceleration (gravity removed).
     *
     * @param acceleration Raw device-frame acceleration including gravity (m/s^2).
     * @param rotation Device-to-world rotation matrix.
     * @param timestampNanos Monotonic sample timestamp in nanoseconds.
     */
    fun compensate(
        acceleration: Vector3,
        rotation: RotationMatrix,
        timestampNanos: Long,
    ): Vector3 {
        val world = rotation.transformVector(acceleration)
        gravityEstimate = smoothGravity(world.z.toDouble(), timestampNanos)

        val measuredHorizontal = world.horizontal()
        updateHorizontalBias(measuredHorizontal, world.z, timestampNanos)
        val correctedHorizontal = measuredHorizontal - horizontalBias

        return Vector3(
            x = correctedHorizontal.x,
            y = correctedHorizontal.y,
            z = (world.z - gravityEstimate).toFloat(),
        )
    }

    /**
     * Projects world-frame linear acceleration onto the horizontal forward axis.
     *
     * @return Longitudinal acceleration in m/s^2, positive while accelerating forward.
     */
    fun longitudinalAcceleration(worldLinear: Vector3, forward: Vector3): Float =
        worldLinear.horizontal().dot(forward.horizontal().normalized())

    /** Current gravity estimate in m/s^2. */
    fun gravity(): Double = gravityEstimate

    /** Restores the initial gravity estimate and clears the filter history. */
    /** Current learned horizontal accelerometer bias in world coordinates. */
    fun horizontalBias(): Vector3 = horizontalBias

    /** Restores the initial gravity estimate and clears the filter history. */
    fun reset() {
        gravityEstimate = Constants.DEFAULT_GRAVITY.toDouble()
        lastTimestampNanos = 0L
        hasTimestamp = false
        horizontalBias = Vector3.ZERO
        hasHorizontalBias = false
        lastBiasTimestampNanos = 0L
    }

    /**
     * Learns the small horizontal accelerometer bias that remains after gravity removal.
     *
     * Bias learning is only allowed while the vertical reading is consistent with gravity and
     * the corrected horizontal signal is quiet. This prevents a real acceleration from being
     * mistaken for sensor bias.
     */
    private fun updateHorizontalBias(
        measuredHorizontal: Vector3,
        worldZ: Float,
        timestampNanos: Long,
    ) {
        val verticalLooksLikeGravity =
            abs(worldZ - Constants.DEFAULT_GRAVITY) <= Constants.REST_VERTICAL_TOLERANCE_MPS2
        if (!verticalLooksLikeGravity) return

        if (!hasHorizontalBias) {
            if (measuredHorizontal.length() <= Constants.HORIZONTAL_BIAS_INITIAL_CAPTURE_THRESHOLD_MPS2) {
                horizontalBias = measuredHorizontal
                hasHorizontalBias = true
                lastBiasTimestampNanos = timestampNanos
            }
            return
        }

        val correctedMagnitude = (measuredHorizontal - horizontalBias).length()
        if (correctedMagnitude > Constants.HORIZONTAL_BIAS_CAPTURE_THRESHOLD_MPS2) return

        val dt = if (lastBiasTimestampNanos <= 0L) {
            0.0
        } else {
            (timestampNanos - lastBiasTimestampNanos) / 1_000_000_000.0
        }
        lastBiasTimestampNanos = timestampNanos
        if (dt <= 0.0) return

        val alpha = (dt / (Constants.HORIZONTAL_BIAS_TIME_CONSTANT_SEC + dt)).coerceIn(0.0, 1.0)
        horizontalBias = horizontalBias * (1f - alpha.toFloat()) + measuredHorizontal * alpha.toFloat()
    }

    private fun smoothGravity(measurement: Double, timestampNanos: Long): Double {
        if (!hasTimestamp) {
            lastTimestampNanos = timestampNanos
            hasTimestamp = true
            return measurement
        }
        val dt = (timestampNanos - lastTimestampNanos) / 1_000_000_000.0
        lastTimestampNanos = timestampNanos
        if (dt <= 0.0) return gravityEstimate
        val alpha = (dt / (timeConstantSeconds + dt)).coerceIn(0.0, 1.0)
        return alpha * measurement + (1.0 - alpha) * gravityEstimate
    }
}
