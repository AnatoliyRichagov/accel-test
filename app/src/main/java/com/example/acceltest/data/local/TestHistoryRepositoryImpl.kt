package com.example.acceltest.data.local

import androidx.room.withTransaction
import com.example.acceltest.data.local.db.AccelTestDatabase
import com.example.acceltest.data.mapper.Mappers
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.repository.TestHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Room backed implementation of [TestHistoryRepository].
 *
 * Completed runs are stored in the `test_runs` table and their interval results in the
 * `test_interval_results` table (see DESIGN.md §6.1). The run and its results are written in a
 * single transaction, so the history can never contain a run without its results.
 */
class TestHistoryRepositoryImpl(
    private val database: AccelTestDatabase,
) : TestHistoryRepository {

    private val testRunDao = database.testRunDao()

    /** Insert a completed run. Returns the generated row id. */
    override suspend fun saveRun(run: TestRun): Long = withContext(Dispatchers.IO) {
        database.withTransaction {
            val runId = testRunDao.insertRun(Mappers.toEntity(run))
            if (run.results.isNotEmpty()) {
                testRunDao.insertResults(run.results.map { Mappers.toEntity(it, runId) })
            }
            runId
        }
    }

    /** Observe the run history, newest first. */
    override fun observeHistory(): Flow<List<TestRun>> =
        testRunDao.observeRunsWithResults()
            .map { runs -> runs.map { Mappers.toDomain(it) } }
            .flowOn(Dispatchers.IO)

    /** Read the run history once, newest first. */
    suspend fun getHistory(): List<TestRun> = withContext(Dispatchers.IO) {
        testRunDao.getRunsWithResults().map { Mappers.toDomain(it) }
    }

    /** Delete every stored run. */
    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        testRunDao.deleteAllRuns()
    }
}
