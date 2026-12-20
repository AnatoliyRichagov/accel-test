package com.example.acceltest.ui.settings

import com.example.acceltest.core.Constants

/**
 * Immutable UI state for the settings screen.
 */
data class SettingsUiState(
    /**
     * The configured measurement-start sensitivity in km/h.
     *
     * It is the speed above which the vehicle counts as moving and a standstill measurement may
     * start. Lower values are more sensitive.
     */
    val startSensitivityKmh: Double = Constants.MOTION_START_THRESHOLD_KMH,
)
