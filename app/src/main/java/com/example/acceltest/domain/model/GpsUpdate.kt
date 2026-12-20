package com.example.acceltest.domain.model

/**
 * One GNSS speed update consumed by the fusion filter.
 *
 * @param timestampMillis Monotonic timestamp (elapsed realtime based) of the fix.
 * @param speedKmh Ground speed reported by the receiver.
 * @param hasSpeed False when the platform did not provide a speed value.
 * @param bearingDegrees Course over ground in degrees (0 = North, 90 = East).
 * @param accuracyMeters Estimated horizontal accuracy in meters.
 * @param satelliteCount Number of satellites used for the fix (0 when unknown).
 * @param provider Name of the platform location provider ("gps", "fused", ...).
 */
data class GpsUpdate(
    val timestampMillis: Long,
    val speedKmh: Double,
    val hasSpeed: Boolean,
    val bearingDegrees: Double,
    val accuracyMeters: Double,
    val satelliteCount: Int,
    val provider: String = "",
)
