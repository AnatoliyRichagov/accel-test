package com.example.acceltest.data.local.datastore

import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

/**
 * DataStore backed implementation of [SettingsRepository].
 */
class SettingsRepositoryImpl(
    private val intervalPreferences: IntervalPreferences,
) : SettingsRepository {

    /** Observe the currently configured intervals. */
    override fun observeIntervals(): Flow<List<SpeedInterval>> = intervalPreferences.intervals

    /** Replace the persisted interval list. */
    override suspend fun setIntervals(intervals: List<SpeedInterval>) {
        intervalPreferences.setIntervals(intervals)
    }

    /** Observe the persisted measurement-start sensitivity in km/h. */
    override fun observeStartSensitivityKmh(): Flow<Double> = intervalPreferences.startSensitivityKmh

    /** Persist the measurement-start sensitivity in km/h. */
    override suspend fun setStartSensitivityKmh(kmh: Double) {
        intervalPreferences.setStartSensitivityKmh(kmh)
    }
}
