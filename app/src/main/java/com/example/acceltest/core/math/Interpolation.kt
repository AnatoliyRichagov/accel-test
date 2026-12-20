package com.example.acceltest.core.math

object Interpolation {
    /**
     * Computes the exact millisecond timestamp when target speed is crossed between two sample points.
     * 
     * @param timeA Timestamp of first sample in milliseconds
     * @param speedA Speed of first sample (km/h)
     * @param timeB Timestamp of second sample in milliseconds
     * @param speedB Speed of second sample (km/h)
     * @param targetSpeed Target speed to cross (km/h)
     * @return Exact interpolated timestamp in milliseconds
     */
    fun interpolateTime(
        timeA: Long,
        speedA: Double,
        timeB: Long,
        speedB: Double,
        targetSpeed: Double
    ): Long {
        if (speedB == speedA) return timeA
        val fraction = (targetSpeed - speedA) / (speedB - speedA)
        val clampedFraction = fraction.coerceIn(0.0, 1.0)
        // Round to the nearest millisecond so that the reported crossing time is not biased
        // towards the earlier sample.
        return timeA + Math.round((timeB - timeA) * clampedFraction)
    }
}
