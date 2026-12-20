package com.example.acceltest.domain.repository

import com.example.acceltest.domain.model.SpeedInterval
import kotlinx.coroutines.flow.Flow

/** Domain contract for persisting the user's configuration. */
interface SettingsRepository {
    /** Observe the currently configured intervals. */
    fun observeIntervals(): Flow<List<SpeedInterval>>

    /** Replace the persisted interval list. */
    suspend fun setIntervals(intervals: List<SpeedInterval>)

    /**
     * Observe the measurement-start sensitivity in km/h.
     *
     * The value is the speed threshold above which the vehicle counts as moving and a
     * measurement may start. Lower values are more sensitive.
     */
    fun observeStartSensitivityKmh(): Flow<Double>

    /** Persist the measurement-start sensitivity in km/h. */
    suspend fun setStartSensitivityKmh(kmh: Double)
}
