package com.example.acceltest.domain.engine

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.IntervalStatus
import com.example.acceltest.domain.model.SpeedInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for interval start, stop, and abort behavior.
 */
class IntervalTrackerTest {

    private val interval0To100 = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)
    private val interval10To100 = SpeedInterval(startSpeed = 10.0, targetSpeed = 100.0)
    private val interval60To100 = SpeedInterval(startSpeed = 60.0, targetSpeed = 100.0)

    @Test
    fun idleIntervalStartsWhenSpeedCrossesStartThreshold() {
        val tracker = IntervalTracker(interval10To100)

        tracker.update(0.5)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(10.0)
        assertEquals(IntervalStatus.Running, tracker.status)
    }

    @Test
    fun runningIntervalCompletesWhenTargetSpeedIsCrossed() {
        val tracker = IntervalTracker(interval0To100)

        tracker.update(1.6)
        assertEquals(IntervalStatus.Running, tracker.status)

        tracker.update(99.0)
        assertEquals(IntervalStatus.Running, tracker.status)

        tracker.update(100.0)
        assertEquals(IntervalStatus.Completed, tracker.status)
    }

    @Test
    fun runningIntervalAutoResetsWhenVehicleStopsBeforeTarget() {
        val tracker = IntervalTracker(interval0To100)

        tracker.update(1.6)
        assertEquals(IntervalStatus.Running, tracker.status)

        tracker.update(50.0)
        assertEquals(IntervalStatus.Running, tracker.status)

        tracker.update(0.5)
        assertEquals(IntervalStatus.Idle, tracker.status)
    }

    @Test
    fun intervalFromStandstillDoesNotStartBelowMotionThreshold() {
        val tracker = IntervalTracker(interval10To100)

        tracker.update(1.0)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(9.0)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(10.0)
        assertEquals(IntervalStatus.Running, tracker.status)
    }

    @Test
    fun sixtyToHundredIntervalStartsWhenSpeedCrosses60Kmh() {
        val tracker = IntervalTracker(interval60To100)

        tracker.update(59.0)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(60.0)
        assertEquals(IntervalStatus.Running, tracker.status)

        tracker.update(100.0)
        assertEquals(IntervalStatus.Completed, tracker.status)
    }

    @Test
    fun elapsedTimeIsComputedWhenIntervalCompletes() {
        val tracker = IntervalTracker(interval0To100)

        tracker.update(1.6)

        Thread.sleep(100)
        tracker.update(100.0)

        val elapsed = tracker.elapsedAtNow
        assertTrue("elapsed time should be > 0", elapsed > 0)
        assertEquals(IntervalStatus.Completed, tracker.status)
    }

    @Test
    fun completedIntervalKeepsItsTimeWhenTheVehicleStops() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 4_250L, speedKmh = 100.0))
        assertEquals(IntervalStatus.Completed, tracker.status)

        // Stopping the vehicle must not reset a completed interval: its measured time
        // is kept on screen until the user resets manually.
        tracker.processSample(FusedSpeedSample(timestampMillis = 5_000L, speedKmh = 0.0))
        assertEquals(IntervalStatus.Completed, tracker.status)
        assertEquals(3_250L, tracker.elapsedAtNow)
        assertNotNull(tracker.targetTimestampMillis)

        tracker.reset()
        assertEquals(IntervalStatus.Idle, tracker.status)
        assertEquals(0L, tracker.elapsedAtNow)
        assertNull(tracker.targetTimestampMillis)
    }

    @Test
    fun standstillIntervalWaitsForTheMotionThresholdBeforeStarting() {
        val tracker = IntervalTracker(interval0To100)

        // GPS noise around standstill must not arm the timer.
        tracker.update(0.0)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(0.8)
        assertEquals(IntervalStatus.Idle, tracker.status)

        tracker.update(1.6)
        assertEquals(IntervalStatus.Running, tracker.status)
    }

    @Test
    fun elapsedTimeAdvancesWhileTheIntervalIsRunning() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 1_250L, speedKmh = 20.0))

        assertEquals(250L, tracker.elapsedAtNow)
        assertEquals(IntervalStatus.Running, tracker.status)
    }

    @Test
    fun targetTimestampIsRecordedWhenTheIntervalCompletes() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 4_250L, speedKmh = 100.0))

        assertEquals(1_000L, tracker.startTimestampMillis)
        assertEquals(4_250L, tracker.targetTimestampMillis)
        assertEquals(3_250L, tracker.elapsedAtNow)
    }

    @Test
    fun autoResetClearsTheTimestampsAndZeroesTheTimer() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 2_000L, speedKmh = 50.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 3_000L, speedKmh = 0.0))

        assertEquals(IntervalStatus.Idle, tracker.status)
        assertEquals(0L, tracker.elapsedAtNow)
        assertEquals(null, tracker.startTimestampMillis)
        assertEquals(null, tracker.targetTimestampMillis)
        assertTrue("the aborted attempt is recorded", tracker.wasAborted)
    }

    @Test
    fun inGearIntervalAbortsAfterTheVehicleDeceleratesBelowItsStartSpeed() {
        val tracker = IntervalTracker(interval60To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 60.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 2_000L, speedKmh = 56.0))

        assertEquals(IntervalStatus.Idle, tracker.status)
        assertEquals(0L, tracker.elapsedAtNow)
        assertNull(tracker.startTimestampMillis)
        assertTrue("the aborted attempt is recorded", tracker.wasAborted)
    }

    @Test
    fun confirmedStationarySignalAbortsEvenWithAStaleSpeedValue() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 20.0))
        tracker.processSample(
            FusedSpeedSample(
                timestampMillis = 2_000L,
                speedKmh = 20.0,
                isVehicleStationary = true,
            ),
        )

        assertEquals(IntervalStatus.Idle, tracker.status)
        assertEquals(0L, tracker.elapsedAtNow)
        assertTrue("the aborted attempt is recorded", tracker.wasAborted)
    }

    @Test
    fun intervalIsRearmedAfterAnAutoResetSoItCanBeRetried() {
        val tracker = IntervalTracker(interval0To100)

        tracker.processSample(FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 5.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 2_000L, speedKmh = 0.0))
        tracker.processSample(FusedSpeedSample(timestampMillis = 3_000L, speedKmh = 8.0))

        assertEquals(IntervalStatus.Running, tracker.status)
        assertEquals(3_000L, tracker.startTimestampMillis)
    }
}
