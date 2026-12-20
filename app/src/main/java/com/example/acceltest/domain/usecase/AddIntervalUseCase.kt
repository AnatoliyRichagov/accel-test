package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** Outcome of an [AddIntervalUseCase] invocation. */
sealed interface AddIntervalResult {
    /** The interval was validated and persisted. */
    data object Added : AddIntervalResult

    /** The interval was rejected; [reason] explains why. */
    data class Rejected(val reason: String) : AddIntervalResult
}

/**
 * Validates and adds a new speed interval, then persists the updated list.
 *
 * An interval is rejected when the target speed is not above the start speed or when an
 * identical interval is already configured.
 */
class AddIntervalUseCase(
    private val settingsRepository: SettingsRepository,
) {
    suspend fun invoke(interval: SpeedInterval): AddIntervalResult {
        if (interval.targetSpeed <= interval.startSpeed) {
            return AddIntervalResult.Rejected("Target speed must be greater than start speed")
        }
        val current = settingsRepository.observeIntervals().first()
        if (current.any { it.label == interval.label }) {
            return AddIntervalResult.Rejected("Interval ${interval.label} already exists")
        }
        settingsRepository.setIntervals(current + interval)
        return AddIntervalResult.Added
    }
}
