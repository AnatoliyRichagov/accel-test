package com.example.acceltest.data.sensor.orientation

import com.example.acceltest.core.Constants
import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Maintains the device-to-world rotation and derives the vehicle forward direction.
 *
 * The phone may be mounted in any orientation, so the *device* axes cannot be used to identify
 * the direction of travel. Two independent sources are combined:
 *
 * 1. The GNSS course over ground ([updateFromBearing]) - the most reliable source and preferred
 *    as soon as the vehicle moves faster than [Constants.GPS_HEADING_MIN_SPEED_KMH].
 * 2. The observed horizontal acceleration ([updateFromAcceleration]) - used to bootstrap the
 *    direction while the vehicle is still accelerating from a standstill, before the GNSS
 *    course is meaningful.
 *
 * The forward vector always lives in the horizontal world plane (X = East, Y = North, Z = Up).
 */
class OrientationTracker(
    private val smoothing: Float = Constants.FORWARD_DIRECTION_SMOOTHING,
) {

    /** Where the current forward vector came from. */
    enum class ForwardSource {
        /** No direction known yet (defaults to north). */
        DEFAULT,

        /** Derived from the observed horizontal acceleration. */
        ACCELERATION,

        /** Derived from the GNSS course over ground. */
        GPS_BEARING,
    }

    private var rotation: RotationMatrix? = null
    private var forward: Vector3 = Vector3.NORTH
    private var source: ForwardSource = ForwardSource.DEFAULT

    /** Stores the latest device-to-world rotation. */
    fun updateRotation(rotationMatrix: RotationMatrix): RotationMatrix {
        rotation = rotationMatrix
        return rotationMatrix
    }

    /** Latest known device-to-world rotation, or null when no orientation was seen yet. */
    fun currentRotation(): RotationMatrix? = rotation

    /**
     * Updates the forward direction from the GNSS course over ground.
     *
     * @return true when the bearing was accepted.
     */
    fun updateFromBearing(bearingDegrees: Double, speedKmh: Double): Boolean {
        if (speedKmh < Constants.GPS_HEADING_MIN_SPEED_KMH) return false
        val radians = bearingDegrees * PI / 180.0
        val heading = Vector3(sin(radians).toFloat(), cos(radians).toFloat(), 0f)
        val normalized = heading.normalized()
        if (normalized.isZero()) return false
        forward = normalized
        source = ForwardSource.GPS_BEARING
        return true
    }

    /**
     * Updates the forward direction from the observed horizontal acceleration.
     *
     * The acceleration vector points along the direction of travel while the vehicle speeds up.
     * The first accepted sample snaps the direction immediately (the vehicle is accelerating from
     * a standstill), later samples only smooth it.
     *
     * @param horizontalAcceleration World-frame horizontal acceleration (m/s^2).
     * @param speedingUp true while the vehicle is accelerating, false while braking or coasting.
     * @return true when the direction was updated.
     */
    fun updateFromAcceleration(horizontalAcceleration: Vector3, speedingUp: Boolean): Boolean {
        if (source == ForwardSource.GPS_BEARING) return false
        if (!speedingUp) return false
        val magnitude = horizontalAcceleration.length()
        if (magnitude < Constants.MIN_FORWARD_ACCEL_MPS2) return false

        val direction = horizontalAcceleration * (1f / magnitude)
        forward = if (source == ForwardSource.DEFAULT) {
            direction
        } else {
            (forward * (1f - smoothing) + direction * smoothing).normalized()
        }
        source = ForwardSource.ACCELERATION
        return true
    }

    /** Current unit forward vector in the horizontal world plane. */
    fun forwardVector(): Vector3 = forward

    /** Origin of the current forward vector. */
    fun forwardSource(): ForwardSource = source

    /** Clears the rotation and the inferred direction. */
    fun reset() {
        rotation = null
        forward = Vector3.NORTH
        source = ForwardSource.DEFAULT
    }
}
