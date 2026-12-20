package com.example.acceltest.ui.main

import com.example.acceltest.domain.engine.MotionDetector
import com.example.acceltest.domain.model.GpsFix
import com.example.acceltest.domain.model.IntervalTimer
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRunState

/**
 * Immutable UI state for the main screen.
 */
data class MainUiState(
    val intervals: List<SpeedInterval> = emptyList(),
    val intervalTimers: List<IntervalTimer> = emptyList(),
    val testRunState: TestRunState = TestRunState.Stationary,
    val isAddIntervalDialogOpen: Boolean = false,
    val motionStatus: MotionDetector.Status = MotionDetector.Status.Stopped,
    val gpsFix: GpsFix = GpsFix.UNKNOWN,
    val currentSpeedKmh: Double = 0.0,
    val errorMessage: String? = null,
)
