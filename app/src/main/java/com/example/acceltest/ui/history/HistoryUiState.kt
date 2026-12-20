package com.example.acceltest.ui.history

import com.example.acceltest.domain.model.TestRun

/**
 * Immutable UI state for the history screen.
 */
data class HistoryUiState(
    val runs: List<TestRun> = emptyList(),
    val isLoading: Boolean = false,
)
