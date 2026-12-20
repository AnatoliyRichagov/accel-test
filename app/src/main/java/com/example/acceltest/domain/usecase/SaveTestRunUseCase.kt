package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.repository.TestHistoryRepository

/** Maps a completed run to the data layer and stores it in history. */
class SaveTestRunUseCase(
    private val historyRepository: TestHistoryRepository,
) {
    suspend fun invoke(run: TestRun): Long = historyRepository.saveRun(run)
}