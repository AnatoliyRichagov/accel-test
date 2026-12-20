package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.repository.TestHistoryRepository
import kotlinx.coroutines.flow.Flow

/** Exposes saved test runs for the history screen. */
class ObserveHistoryUseCase(
    private val historyRepository: TestHistoryRepository,
) {
    operator fun invoke(): Flow<List<TestRun>> = historyRepository.observeHistory()
}