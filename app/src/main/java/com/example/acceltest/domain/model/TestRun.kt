package com.example.acceltest.domain.model

/**
 * A completed acceleration run containing the timestamp and one [IntervalResult] per configured
 * interval that was started during the run.
 */
data class TestRun(
    val id: Long = 0L,
    val timestampMillis: Long,
    val topSpeedReached: Double,
    val results: List<IntervalResult>,
)