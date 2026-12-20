package com.example.acceltest.domain.usecase

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.repository.SettingsRepository
import kotlin.math.roundToInt

/**
 * Persists the measurement-start sensitivity in km/h.
 *
 * The value is clamped to the supported range and snapped to the slider's step size so that the
 * stored threshold always matches what the settings screen shows. The applied value is
 * returned so the caller can display the effective setting.
 */
class SetStartSensitivityUseCase(
    private val settingsRepository: SettingsRepository,
) {
    suspend fun invoke(kmh: Double): Double {
        val applied = snapToStep(kmh.coerceIn(
            Constants.MIN_START_SENSITIVITY_KMH,
            Constants.MAX_START_SENSITIVITY_KMH,
        ))
        settingsRepository.setStartSensitivityKmh(applied)
        return applied
    }

    /** Snaps a threshold to the nearest supported step. */
    private fun snapToStep(kmh: Double): Double {
        val steps = (kmh / Constants.START_SENSITIVITY_STEP_KMH).roundToInt()
        val snapped = steps * Constants.START_SENSITIVITY_STEP_KMH
        return snapped.coerceIn(
            Constants.MIN_START_SENSITIVITY_KMH,
            Constants.MAX_START_SENSITIVITY_KMH,
        )
    }
}
