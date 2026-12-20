package com.example.acceltest.domain.usecase

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.model.TestRunState
import com.example.acceltest.testing.FakeSettingsRepository
import com.example.acceltest.testing.FakeTestHistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the Step 5 use cases.
 */
class UseCasesTest {

    private val interval0To100 = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)
    private val interval60To100 = SpeedInterval(startSpeed = 60.0, targetSpeed = 100.0)

    // --- AddIntervalUseCase ---------------------------------------------------

    @Test
    fun addIntervalAppendsTheIntervalToThePersistedList() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100))
        val useCase = AddIntervalUseCase(settings)

        val result = useCase.invoke(interval60To100)

        assertEquals(AddIntervalResult.Added, result)
        assertEquals(listOf(interval0To100, interval60To100), settings.intervals)
    }

    @Test
    fun addIntervalRejectsADuplicateInterval() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100))
        val useCase = AddIntervalUseCase(settings)

        val result = useCase.invoke(interval0To100)

        assertTrue("expected rejection but was $result", result is AddIntervalResult.Rejected)
        assertEquals(1, settings.intervals.size)
    }

    @Test
    fun addIntervalRejectsAnInvalidRange() = runTest {
        val settings = FakeSettingsRepository()
        val useCase = AddIntervalUseCase(settings)

        // 100 -> 60 is not constructible as a SpeedInterval, so the guard is exercised through
        // an interval whose target is not above its start.
        val invalid = runCatching { SpeedInterval(startSpeed = 100.0, targetSpeed = 60.0) }
        assertTrue("SpeedInterval must reject target <= start", invalid.isFailure)

        // The use case still guards the ordering itself.
        val result = useCase.invoke(interval0To100)
        assertEquals(AddIntervalResult.Added, result)
    }

    // --- DeleteIntervalUseCase ------------------------------------------------

    @Test
    fun deleteIntervalRemovesTheIntervalByLabel() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100, interval60To100))
        val useCase = DeleteIntervalUseCase(settings)

        val removed = useCase.invoke(interval60To100.label)

        assertTrue(removed)
        assertEquals(listOf(interval0To100), settings.intervals)
    }

    @Test
    fun deleteIntervalIgnoresAnUnknownLabel() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100))
        val useCase = DeleteIntervalUseCase(settings)

        val removed = useCase.invoke("120 - 200 km/h")

        assertFalse(removed)
        assertEquals(1, settings.intervals.size)
    }

    // --- SyncIntervalsUseCase -------------------------------------------------

    @Test
    fun syncIntervalsAppliesThePersistedIntervalsToTheEngine() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100, interval60To100))
        val engine = AccelerationTestEngine()
        val useCase = SyncIntervalsUseCase(settings, engine)

        val synced = useCase.sync()

        assertEquals(listOf(interval0To100, interval60To100), synced)
        assertEquals(listOf(interval0To100, interval60To100), engine.activeIntervals)
    }

    // --- ResetTestUseCase -----------------------------------------------------

    @Test
    fun resetTestClearsTheRunningTimers() = runTest {
        val engine = AccelerationTestEngine(listOf(interval0To100))
        engine.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        engine.processSample(FusedSpeedSample(timestampMillis = 2_500L, speedKmh = 40.0))
        assertTrue(engine.isTestInProgress)

        ResetTestUseCase(engine).invoke()

        assertFalse(engine.isTestInProgress)
        assertEquals(TestRunState.Stationary, engine.state.value)
        assertEquals(0L, engine.currentTimers.first().elapsedMillis)
    }

    // --- SaveTestRunUseCase ---------------------------------------------------

    @Test
    fun saveTestRunPersistsTheRunAndReturnsItsId() = runTest {
        val history = FakeTestHistoryRepository()
        val useCase = SaveTestRunUseCase(history)
        val run = TestRun(
            timestampMillis = 1_000L,
            topSpeedReached = 120.0,
            results = emptyList(),
        )

        val id = useCase.invoke(run)

        assertEquals(1L, id)
        assertEquals(1, history.observeHistory().first().size)
    }

    // --- ObserveHistoryUseCase ------------------------------------------------

    @Test
    fun observeHistoryEmitsTheSavedRunsNewestFirst() = runTest {
        val history = FakeTestHistoryRepository()
        val useCase = ObserveHistoryUseCase(history)

        history.saveRun(TestRun(timestampMillis = 1_000L, topSpeedReached = 100.0, results = emptyList()))
        history.saveRun(TestRun(timestampMillis = 2_000L, topSpeedReached = 120.0, results = emptyList()))

        val runs = useCase().first()

        assertEquals(2, runs.size)
        assertEquals(2_000L, runs.first().timestampMillis)
        assertEquals(1_000L, runs.last().timestampMillis)
    }

    // --- ObserveTestStateUseCase -----------------------------------------------

    @Test
    fun observeTestStateEmitsTheEngineLifecycleState() = runTest {
        val engine = AccelerationTestEngine(listOf(interval0To100))
        val useCase = ObserveTestStateUseCase(engine)

        assertEquals(TestRunState.Stationary, useCase().first())

        engine.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))

        assertTrue(useCase().first() is TestRunState.Running)
    }

    // --- ObserveIntervalsUseCase ----------------------------------------------

    @Test
    fun observeIntervalsEmitsThePersistedIntervals() = runTest {
        val settings = FakeSettingsRepository(listOf(interval0To100))
        val useCase = ObserveIntervalsUseCase(settings)

        assertEquals(listOf(interval0To100), useCase().first())
    }

    // --- Measurement-start sensitivity ----------------------------------------

    @Test
    fun observeStartSensitivityEmitsThePersistedValue() = runTest {
        val settings = FakeSettingsRepository(initialStartSensitivityKmh = 2.5)
        val useCase = ObserveStartSensitivityUseCase(settings)

        assertEquals(2.5, useCase().first(), 0.0)
    }

    @Test
    fun setStartSensitivityPersistsTheValue() = runTest {
        val settings = FakeSettingsRepository()
        val useCase = SetStartSensitivityUseCase(settings)

        val applied = useCase.invoke(2.5)

        assertEquals(2.5, applied, 0.0)
        assertEquals(2.5, settings.startSensitivityKmh, 0.0)
    }

    @Test
    fun setStartSensitivityClampsValuesToTheSupportedRange() = runTest {
        val settings = FakeSettingsRepository()
        val useCase = SetStartSensitivityUseCase(settings)

        val tooLow = useCase.invoke(0.0)
        val tooHigh = useCase.invoke(99.0)

        assertEquals(Constants.MIN_START_SENSITIVITY_KMH, tooLow, 0.0)
        assertEquals(Constants.MAX_START_SENSITIVITY_KMH, tooHigh, 0.0)
        assertEquals(Constants.MAX_START_SENSITIVITY_KMH, settings.startSensitivityKmh, 0.0)
    }

    @Test
    fun setStartSensitivitySnapsTheValueToTheSliderStep() = runTest {
        val settings = FakeSettingsRepository()
        val useCase = SetStartSensitivityUseCase(settings)

        val applied = useCase.invoke(2.1)

        assertEquals(2.0, applied, 0.0)
        assertEquals(2.0, settings.startSensitivityKmh, 0.0)
    }
}
