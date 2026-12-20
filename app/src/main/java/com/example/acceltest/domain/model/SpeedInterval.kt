package com.example.acceltest.domain.model

/**
 * A user-configurable acceleration interval, e.g. 0 -> 100 km/h or 60 -> 100 km/h.
 *
 * Persisted in DataStore and used to drive the timer state machine.
 */
data class SpeedInterval(
    val startSpeed: Double,
    val targetSpeed: Double,
) {
    init {
        require(startSpeed >= 0.0) { "startSpeed must be >= 0" }
        require(targetSpeed > startSpeed) { "targetSpeed must be greater than startSpeed" }
    }

    /** Human-readable label such as "60 - 100 km/h" (decimal speeds are preserved). */
    val label: String
        get() = "${startSpeed.formatSpeed()} - ${targetSpeed.formatSpeed()} km/h"

    val isFromStandstill: Boolean
        get() = startSpeed <= 0.0

    fun contains(speedKmh: Double): Boolean = speedKmh in startSpeed..targetSpeed
}

/** Formats whole speeds as integers and decimal speeds without an unnecessary `.0` suffix. */
private fun Double.formatSpeed(): String =
    if (this % 1.0 == 0.0) toInt().toString() else toString()