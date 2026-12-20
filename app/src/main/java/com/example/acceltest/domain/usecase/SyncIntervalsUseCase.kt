package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Keeps the engine's configured interval set in sync with the persisted settings.
 *
 * The engine owns the interval trackers, so every change to the persisted list has to be
 * mirrored into the engine; otherwise no timer would ever be armed.
 */
class SyncIntervalsUseCase(
    private val settingsRepository: SettingsRepository,
    private val engine: AccelerationTestEngine,
) {
    /** Reads the persisted intervals and applies them to the engine. */
    suspend fun sync(): List<SpeedInterval> {
        val intervals = settingsRepository.observeIntervals().first()
        engine.setIntervals(intervals)
        return intervals
    }
}
