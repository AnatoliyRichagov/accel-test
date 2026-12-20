package com.example.acceltest.data.local.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.acceltest.data.local.db.dao.TestRunDao
import com.example.acceltest.data.local.db.entity.IntervalResultEntity
import com.example.acceltest.data.local.db.entity.TestRunEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation tests for the Room test run history.
 *
 * The database is created in memory, so the tests do not touch the device's storage.
 */
@RunWith(AndroidJUnit4::class)
class TestRunDaoTest {

    private lateinit var database: AccelTestDatabase
    private lateinit var dao: TestRunDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AccelTestDatabase::class.java,
        )
            .allowMainThreadQueries()
            .build()
        dao = database.testRunDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertingARunStoresItsIntervalResults() = runTest {
        val runId = dao.insertRun(
            TestRunEntity(timestamp = 1_700_000_000_000L, topSpeedReached = 120.5),
        )
        dao.insertResults(
            listOf(
                IntervalResultEntity(
                    runId = runId,
                    startSpeed = 0.0,
                    targetSpeed = 100.0,
                    timeMillis = 3_250L,
                ),
                IntervalResultEntity(
                    runId = runId,
                    startSpeed = 60.0,
                    targetSpeed = 100.0,
                    timeMillis = 1_400L,
                ),
            ),
        )

        val stored = dao.getRunsWithResults()

        assertEquals(1, stored.size)
        assertEquals(runId, stored.first().run.id)
        assertEquals(120.5, stored.first().run.topSpeedReached, 0.001)
        assertEquals(2, stored.first().results.size)
        assertEquals(3_250L, stored.first().results.first().timeMillis)
    }

    @Test
    fun observedHistoryIsOrderedNewestFirst() = runTest {
        dao.insertRun(TestRunEntity(timestamp = 1_000L, topSpeedReached = 100.0))
        dao.insertRun(TestRunEntity(timestamp = 2_000L, topSpeedReached = 110.0))

        val runs = dao.observeRunsWithResults().first()

        assertEquals(2, runs.size)
        assertEquals(2_000L, runs.first().run.timestamp)
        assertEquals(1_000L, runs.last().run.timestamp)
    }

    @Test
    fun deletingTheRunsAlsoRemovesTheirResults() = runTest {
        val runId = dao.insertRun(TestRunEntity(timestamp = 1_000L, topSpeedReached = 100.0))
        dao.insertResults(
            listOf(
                IntervalResultEntity(
                    runId = runId,
                    startSpeed = 0.0,
                    targetSpeed = 100.0,
                    timeMillis = 3_250L,
                ),
            ),
        )

        dao.deleteAllRuns()

        assertEquals(0, dao.getRunsWithResults().size)
    }

    @Test
    fun aRunWithoutResultsIsStoredAndReadBack() = runTest {
        dao.insertRun(TestRunEntity(timestamp = 1_000L, topSpeedReached = 100.0))

        val stored = dao.getRunsWithResults()

        assertEquals(1, stored.size)
        assertEquals(0, stored.first().results.size)
    }
}
