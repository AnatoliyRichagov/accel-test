package com.example.acceltest.domain.model

/**
 * Timestamped fused speed estimate produced by the sensor-fusion pipeline.
 *
 * @param timestampMillis Interpolated timestamp in epoch/millisecond precision.
 * @param speedKmh Estimated vehicle speed in km/h.
 * @param isVehicleStationary True when the fusion pipeline has confirmed that the vehicle is
 * stationary. This is intentionally separate from [speedKmh]: a stale GNSS value or residual
 * IMU bias must not keep an interval timer running after the car has stopped.
 */
data class FusedSpeedSample(
    val timestampMillis: Long,
    val speedKmh: Double,
    val isVehicleStationary: Boolean = false,
)