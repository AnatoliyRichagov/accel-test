package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.domain.model.FusedSpeedSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for the exact sub-sample threshold crossing timestamps.
 */
class ThresholdInterpolatorTest {

    private val interpolator = ThresholdInterpolator()

    @Test
    fun `crossing is interpolated between the two samples`() {
        val previous = FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 60.0)
        val current = FusedSpeedSample(timestampMillis = 1_200L, speedKmh = 80.0)

        // 70 km/h is exactly half way between 60 and 80 km/h.
        assertEquals(1_100L, interpolator.crossingTimestamp(previous, current, 70.0))
    }

    @Test
    fun `crossing is reported with millisecond precision`() {
        val previous = FusedSpeedSample(timestampMillis = 0L, speedKmh = 0.0)
        val current = FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 100.0)

        // 33.3 km/h -> 333 ms
        assertEquals(333L, interpolator.crossingTimestamp(previous, current, 33.3))
    }

    @Test
    fun `no crossing is reported while the speed stays below the threshold`() {
        val previous = FusedSpeedSample(timestampMillis = 0L, speedKmh = 10.0)
        val current = FusedSpeedSample(timestampMillis = 100L, speedKmh = 20.0)

        assertNull(interpolator.crossingTimestamp(previous, current, 30.0))
    }

    @Test
    fun `no crossing is reported while the speed decreases`() {
        val previous = FusedSpeedSample(timestampMillis = 0L, speedKmh = 80.0)
        val current = FusedSpeedSample(timestampMillis = 100L, speedKmh = 40.0)

        assertNull(interpolator.crossingTimestamp(previous, current, 60.0))
    }

    @Test
    fun `the previous timestamp is returned when the threshold is already exceeded`() {
        val previous = FusedSpeedSample(timestampMillis = 500L, speedKmh = 90.0)
        val current = FusedSpeedSample(timestampMillis = 600L, speedKmh = 95.0)

        assertEquals(500L, interpolator.crossingTimestamp(previous, current, 80.0))
    }

    @Test
    fun `the first crossing of a sample list is found`() {
        val samples = listOf(
            FusedSpeedSample(timestampMillis = 0L, speedKmh = 0.0),
            FusedSpeedSample(timestampMillis = 500L, speedKmh = 20.0),
            FusedSpeedSample(timestampMillis = 1_000L, speedKmh = 40.0),
            FusedSpeedSample(timestampMillis = 1_500L, speedKmh = 60.0),
        )

        // 50 km/h is reached half way between 1_000 ms and 1_500 ms.
        assertEquals(1_250L, interpolator.firstCrossingTimestamp(samples, 50.0))
    }

    @Test
    fun `null is returned when the threshold is never reached`() {
        val samples = listOf(
            FusedSpeedSample(timestampMillis = 0L, speedKmh = 0.0),
            FusedSpeedSample(timestampMillis = 500L, speedKmh = 10.0),
        )

        assertNull(interpolator.firstCrossingTimestamp(samples, 100.0))
    }
}
