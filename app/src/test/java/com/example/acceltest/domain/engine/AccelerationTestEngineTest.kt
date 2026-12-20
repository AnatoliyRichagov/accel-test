package com.example.acceltest.domain.engine

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.IntervalStatus
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRunState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the acceleration test engine state machine.
 *
 * Covers the Step 5 requirements: stationary status, motion detection, multi-interval timers,
 * auto-reset on stop, manual reset, and run finalization.
 */
class AccelerationTestEngineTest {

    private val interval0To100 = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)
    private val interval60To100 = SpeedInterval(startSpeed = 60.0, targetSpeed = 100.0)

    private fun sample(timestampMillis: Long, speedKmh: Double) =
        FusedSpeedSample(timestampMillis = timestampMillis, speedKmh = speedKmh)

    @Test
    fun engineArmsATrackerForEveryConfiguredInterval() {
        val engine = AccelerationTestEngine(listOf(interval0To100, interval60To100))

        assertEquals(2, engine.activeIntervals.size)
        assertEquals(2, engine.currentTimers.size)
        assertEquals(0L, engine.currentTimers[0].elapsedMillis)
    }

    @Test
    fun engineStaysStationaryWhileTheVehicleDoesNotMove() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        val state = engine.processSample(sample(1_000L, 0.0))

        assertEquals(TestRunState.Stationary, state)
        assertEquals(IntervalStatus.Idle, engine.currentTimers.first().status)
    }

    @Test
    fun standstillIntervalDoesNotStartUntilTheVehicleActuallyMoves() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        // GPS noise around 0 km/h must not arm the timer.
        engine.processSample(sample(1_000L, 0.4))
        assertEquals(IntervalStatus.Idle, engine.currentTimers.first().status)

        engine.processSample(sample(1_100L, 1.6))
        assertEquals(IntervalStatus.Running, engine.currentTimers.first().status)
    }

    @Test
    fun engineEmitsRunningStateWhileAnIntervalIsTiming() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        val state = engine.processSample(sample(1_000L, 5.0))

        assertTrue("expected Running state but was $state", state is TestRunState.Running)
        assertTrue(engine.isTestInProgress)
    }

    @Test
    fun liveTimerAdvancesWhileTheIntervalIsRunning() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(1_250L, 20.0))

        assertEquals(250L, engine.currentTimers.first().elapsedMillis)
    }

    @Test
    fun inGearIntervalStartsOnlyWhenItsStartSpeedIsReached() {
        val engine = AccelerationTestEngine(listOf(interval60To100))

        engine.processSample(sample(1_000L, 30.0))
        assertEquals(IntervalStatus.Idle, engine.currentTimers.first().status)

        engine.processSample(sample(2_000L, 60.0))
        assertEquals(IntervalStatus.Running, engine.currentTimers.first().status)
    }

    @Test
    fun runIsFinalizedWithMeasuredTimeAndTopSpeed() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(4_250L, 120.0))

        val state = engine.state.value
        assertTrue("expected Finished state but was $state", state is TestRunState.Finished)

        val run = (state as TestRunState.Finished).run
        assertEquals(1, run.results.size)
        assertEquals("0 - 100 km/h", run.results.first().interval.label)
        assertEquals(3_250L, run.results.first().timeMillis)
        assertEquals(120.0, run.topSpeedReached, 0.001)
        assertNotNull(engine.lastRun)
    }

    @Test
    fun runIsFinalizedOnlyOncePerAttempt() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(4_250L, 120.0))
        val firstRun = (engine.state.value as TestRunState.Finished).run

        // Further samples must not emit a second Finished state for the same attempt.
        engine.processSample(sample(5_000L, 130.0))
        assertEquals(firstRun, engine.lastRun)
        assertTrue(engine.state.value is TestRunState.Finished)
    }

    @Test
    fun incompleteRunIsAutoResetWhenTheVehicleStopsBeforeTheTarget() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(2_000L, 50.0))
        assertTrue(engine.isTestInProgress)

        // The car stops before reaching 100 km/h: the timer must reset to zero.
        val state = engine.processSample(sample(3_000L, 0.0))

        assertEquals(TestRunState.Stationary, state)
        assertEquals(0L, engine.currentTimers.first().elapsedMillis)
        assertNull("an incomplete run must not be saved", engine.lastRun)
    }

    @Test
    fun stationarySignalAutoResetsEvenWhenTheSpeedValueIsStale() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(2_000L, 40.0))
        assertTrue(engine.isTestInProgress)

        // The IMU has confirmed a full stop, but a stale speed value still says 40 km/h.
        val state = engine.processSample(
            FusedSpeedSample(
                timestampMillis = 3_000L,
                speedKmh = 40.0,
                isVehicleStationary = true,
            ),
        )

        assertEquals(TestRunState.Stationary, state)
        assertEquals(0L, engine.currentTimers.first().elapsedMillis)
        assertEquals(MotionDetector.Status.Stopped, engine.motionStatus)
        assertNull("an incomplete run must not be saved", engine.lastRun)
    }

    @Test
    fun completedIntervalKeepsItsTimeUntilManualReset() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(4_250L, 120.0))
        assertTrue(engine.state.value is TestRunState.Finished)

        // Stopping the vehicle must not reset a completed interval: the results stay
        // on screen and the engine stays FINISHED until the user resets manually.
        val state = engine.processSample(sample(5_000L, 0.0))

        assertTrue("expected Finished to persist but was $state", state is TestRunState.Finished)
        assertEquals(IntervalStatus.Completed, engine.currentTimers.first().status)
        assertEquals(3_250L, engine.currentTimers.first().elapsedMillis)
        assertNotNull("the completed run is still available", engine.lastRun)

        engine.manualReset()

        assertEquals(TestRunState.Stationary, engine.state.value)
        assertEquals(IntervalStatus.Idle, engine.currentTimers.first().status)
        assertEquals(0L, engine.currentTimers.first().elapsedMillis)
    }

    @Test
    fun incompleteIntervalIsRearmedOnStopWhileCompletedIntervalKeepsItsTime() {
        val outOfReach = SpeedInterval(startSpeed = 250.0, targetSpeed = 300.0)
        val engine = AccelerationTestEngine(listOf(interval0To100, outOfReach))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(4_250L, 100.0)) // 0 - 100 completes; 250 - 300 stays idle
        assertTrue(engine.state.value is TestRunState.Finished)

        // Stop: completed interval keeps its time, incomplete interval is re-armed.
        val state = engine.processSample(sample(5_000L, 0.0))

        assertEquals(TestRunState.Stationary, state)
        val completedTimer = engine.currentTimers.first { it.interval.label == interval0To100.label }
        assertEquals(IntervalStatus.Completed, completedTimer.status)
        assertEquals(3_250L, completedTimer.elapsedMillis)
        assertEquals(IntervalStatus.Idle, engine.currentTimers.first { it.interval.label == outOfReach.label }.status)
    }

    @Test
    fun manualResetClearsTimersAndReturnsToStationary() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(2_500L, 40.0))
        assertTrue(engine.isTestInProgress)

        engine.manualReset()

        assertEquals(TestRunState.Stationary, engine.state.value)
        assertFalse(engine.isTestInProgress)
        assertEquals(0L, engine.currentTimers.first().elapsedMillis)
        assertEquals(0.0, engine.topSpeedKmh, 0.001)
    }

    @Test
    fun addingAnIntervalArmsItInTheEngine() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.addInterval(interval60To100)

        assertEquals(2, engine.activeIntervals.size)
        assertEquals(2, engine.currentTimers.size)
    }

    @Test
    fun removingAnIntervalDropsItsTracker() {
        val engine = AccelerationTestEngine(listOf(interval0To100, interval60To100))

        engine.removeInterval(interval60To100.label)

        assertEquals(1, engine.activeIntervals.size)
        assertEquals(1, engine.currentTimers.size)
    }

    @Test
    fun replacingTheIntervalSetKeepsTheTimersOfSurvivingIntervals() {
        val engine = AccelerationTestEngine(listOf(interval0To100))
        engine.processSample(sample(1_000L, 5.0))
        engine.processSample(sample(1_500L, 20.0))
        val elapsedBefore = engine.currentTimers.first().elapsedMillis

        engine.setIntervals(listOf(interval0To100, interval60To100))

        assertEquals(2, engine.currentTimers.size)
        assertEquals(elapsedBefore, engine.currentTimers.first().elapsedMillis)
    }

    @Test
    fun motionStatusFollowsTheMotionDetectorThresholds() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.processSample(sample(1_000L, 0.0))
        assertEquals(MotionDetector.Status.Stopped, engine.motionStatus)

        engine.processSample(sample(1_100L, 1.2))
        assertEquals(MotionDetector.Status.Rolling, engine.motionStatus)

        engine.processSample(sample(1_200L, 5.0))
        assertEquals(MotionDetector.Status.Ready, engine.motionStatus)
    }

    @Test
    fun startSensitivityIsAppliedToTheMotionDetectorAtRuntime() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.setStartSensitivityKmh(3.0)

        assertEquals(3.0, engine.startSensitivityKmh, 0.0)
        engine.processSample(sample(1_000L, 2.0))
        assertEquals(MotionDetector.Status.Rolling, engine.motionStatus)

        engine.processSample(sample(1_100L, 3.5))
        assertEquals(MotionDetector.Status.Ready, engine.motionStatus)
    }

    @Test
    fun aMoreSensitiveThresholdStartsAStandstillIntervalEarlier() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.setStartSensitivityKmh(0.5)
        engine.processSample(sample(1_000L, 0.8))

        assertEquals(IntervalStatus.Running, engine.currentTimers.first().status)
    }

    @Test
    fun aLessSensitiveThresholdKeepsAStandstillIntervalIdle() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.setStartSensitivityKmh(3.0)
        engine.processSample(sample(1_000L, 2.0))

        assertEquals(IntervalStatus.Idle, engine.currentTimers.first().status)
    }

    @Test
    fun theStartSensitivityIsAppliedToIntervalsAddedLater() {
        val engine = AccelerationTestEngine()

        engine.setStartSensitivityKmh(0.5)
        engine.addInterval(interval0To100)
        engine.processSample(sample(1_000L, 0.8))

        assertEquals(IntervalStatus.Running, engine.currentTimers.first().status)
    }

    @Test
    fun theStartSensitivityIsClampedToTheSupportedRange() {
        val engine = AccelerationTestEngine(listOf(interval0To100))

        engine.setStartSensitivityKmh(0.0)

        assertEquals(Constants.MIN_START_SENSITIVITY_KMH, engine.startSensitivityKmh, 0.0)
    }
}
