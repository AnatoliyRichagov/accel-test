package com.example.acceltest.domain.repository

import com.example.acceltest.domain.model.TestRun
import kotlinx.coroutines.flow.Flow

/** Domain contract for saving completed runs and observing run history. */
interface TestHistoryRepository {
    /** Insert a completed run. Returns the generated row id. */
    suspend fun saveRun(run: TestRun): Long

    /** Observe the run history, newest first. */
    fun observeHistory(): Flow<List<TestRun>>
}