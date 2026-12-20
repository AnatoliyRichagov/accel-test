package com.example.acceltest.domain.model

/**
 * Mutable runtime state for one interval timer.
 *
 * Holds the configured [SpeedInterval], the interpolated start/stop timestamps, the
 * accumulated elapsed milliseconds, and the current [IntervalStatus].
 */
data class IntervalTimer(
    val interval: SpeedInterval,
    val status: IntervalStatus = IntervalStatus.Idle,
    val startTimestampMillis: Long? = null,
    val stopTimestampMillis: Long? = null,
    val elapsedMillis: Long = 0L,
) {
    fun toResult(): IntervalResult = IntervalResult(interval = interval, timeMillis = elapsedMillis)
}