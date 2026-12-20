package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

/**
 * Exposes the persisted measurement-start sensitivity in km/h.
 *
 * The value is the speed threshold above which the vehicle counts as moving and a measurement
 * may start; lower values make the measurement start earlier.
 */
class ObserveStartSensitivityUseCase(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<Double> = settingsRepository.observeStartSensitivityKmh()
}
