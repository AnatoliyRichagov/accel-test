package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Removes an interval and persists the updated list.
 *
 * Intervals are addressed by label (`"60 - 100 km/h"`) so that deletion stays correct even
 * when the list is re-ordered.
 */
class DeleteIntervalUseCase(
    private val settingsRepository: SettingsRepository,
) {
    /** @return true when an interval was removed, false when the label was unknown. */
    suspend fun invoke(label: String): Boolean {
        val current = settingsRepository.observeIntervals().first()
        val updated = current.filter { it.label != label }
        if (updated.size == current.size) return false
        settingsRepository.setIntervals(updated)
        return true
    }
}
