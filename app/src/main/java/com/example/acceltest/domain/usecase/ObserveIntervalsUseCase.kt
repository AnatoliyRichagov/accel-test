package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

/** Exposes the persisted interval list for rendering and editing. */
class ObserveIntervalsUseCase(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<List<SpeedInterval>> = settingsRepository.observeIntervals()
}