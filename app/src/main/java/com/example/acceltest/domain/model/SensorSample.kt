package com.example.acceltest.domain.model

import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3

/**
 * One timestamped IMU sample.
 *
 * @param timestampNanos Sensor event timestamp in nanoseconds (monotonic elapsed realtime).
 * @param acceleration Raw device-frame acceleration including the gravity reaction (m/s^2).
 * @param rotation Device-to-world rotation matrix (`v_world = R * v_device`).
 */
data class SensorSample(
    val timestampNanos: Long,
    val acceleration: Vector3,
    val rotation: RotationMatrix,
)
