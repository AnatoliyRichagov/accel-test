package com.example.acceltest.domain.model

/** Final measured time for one interval within a completed [TestRun]. */
data class IntervalResult(
    val interval: SpeedInterval,
    val timeMillis: Long,
)