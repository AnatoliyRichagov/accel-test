package com.example.acceltest.data.local.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.acceltest.data.local.db.entity.IntervalResultEntity
import com.example.acceltest.data.local.db.entity.TestRunEntity
import kotlinx.coroutines.flow.Flow

/**
 * A test run together with the interval results it contains.
 */
data class TestRunWithResults(
    @Embedded
    val run: TestRunEntity,

    @Relation(parentColumn = "id", entityColumn = "runId")
    val results: List<IntervalResultEntity>,
)

/**
 * DAO for the `test_runs` and `test_interval_results` tables.
 */
@Dao
interface TestRunDao {

    /** Inserts a run and returns its generated row id. */
    @Insert
    suspend fun insertRun(run: TestRunEntity): Long

    /** Inserts the interval results of a run. */
    @Insert
    suspend fun insertResults(results: List<IntervalResultEntity>)

    /** Observes every run with its results, newest first. */
    @Transaction
    @Query("SELECT * FROM test_runs ORDER BY timestamp DESC, id DESC")
    fun observeRunsWithResults(): Flow<List<TestRunWithResults>>

    /** Reads every run with its results, newest first. */
    @Transaction
    @Query("SELECT * FROM test_runs ORDER BY timestamp DESC, id DESC")
    suspend fun getRunsWithResults(): List<TestRunWithResults>

    /** Deletes every run (and, by cascade, every interval result). */
    @Query("DELETE FROM test_runs")
    suspend fun deleteAllRuns()
}
