package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.core.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/**
 * Unit tests for the GPS/IMU velocity fusion: convergence, noise rejection and the adaptivity
 * of the Kalman gain.
 */
class VelocityFusionFilterTest {

    private val samplePeriodMs = 20L // 50 Hz IMU

    @Test
    fun `prediction integrates constant acceleration`() {
        val filter = VelocityFusionFilter()
        filter.predict(0.0, 0L)

        var timestamp = 0L
        repeat(50) { // 50 * 20 ms = 1 s
            timestamp += samplePeriodMs
            filter.predict(2.0, timestamp)
        }

        // v = a * t = 2 m/s^2 * 1 s = 2 m/s = 7.2 km/h
        assertEquals(7.2, filter.velocityKmh, 0.05)
    }

    @Test
    fun `prediction does not integrate stale timestamps`() {
        val filter = VelocityFusionFilter()
        filter.predict(0.0, 0L)
        filter.predict(5.0, 1_000L)

        // A sample with the same timestamp must not change the estimate.
        val before = filter.velocityKmh
        filter.predict(5.0, 1_000L)
        assertEquals(before, filter.velocityKmh, 1e-9)
    }

    @Test
    fun `gps correction pulls the estimate towards the measurement`() {
        val filter = VelocityFusionFilter()
        filter.predict(0.0, 0L)

        var timestamp = 0L
        repeat(50) {
            timestamp += samplePeriodMs
            filter.predict(5.0, timestamp)
        }
        val deadReckoned = filter.velocityKmh
        assertTrue("expected a dead-reckoned speed above 0", deadReckoned > 1.0)

        filter.correct(speedKmh = 0.0, accuracyMeters = 1.0, timestampMillis = timestamp)

        assertTrue(
            "the correction must move the estimate towards the GPS value",
            filter.velocityKmh < deadReckoned,
        )
        assertTrue(
            "the correction must not overshoot the GPS value",
            filter.velocityKmh >= 0.0,
        )
    }

    @Test
    fun `precise gps fix corrects more aggressively than a degraded fix`() {
        fun correctedSpeed(accuracyMeters: Double): Double {
            val filter = VelocityFusionFilter()
            filter.predict(0.0, 0L)
            var timestamp = 0L
            repeat(50) {
                timestamp += samplePeriodMs
                filter.predict(5.0, timestamp)
            }
            filter.correct(speedKmh = 0.0, accuracyMeters = accuracyMeters, timestampMillis = timestamp)
            return filter.velocityKmh
        }

        val precise = correctedSpeed(accuracyMeters = 1.0)
        val degraded = correctedSpeed(accuracyMeters = 50.0)

        assertTrue(
            "a precise fix must correct harder (precise=$precise, degraded=$degraded)",
            precise < degraded,
        )
    }

    @Test
    fun `estimate converges to the gps speed during constant acceleration`() {
        val filter = VelocityFusionFilter()
        filter.predict(0.0, 0L)

        val acceleration = 3.0 // m/s^2
        val durationSteps = 250 // 5 s
        var timestamp = 0L
        var trueSpeedMps = 0.0

        repeat(durationSteps) { step ->
            timestamp += samplePeriodMs
            trueSpeedMps += acceleration * (samplePeriodMs / 1000.0)
            filter.predict(acceleration, timestamp)

            if (step % 50 == 49) {
                filter.correct(
                    speedKmh = trueSpeedMps * Constants.MS_TO_KMH,
                    accuracyMeters = 1.0,
                    timestampMillis = timestamp,
                )
            }
        }

        val expectedKmh = trueSpeedMps * Constants.MS_TO_KMH
        assertEquals(expectedKmh, filter.speedKmh, 1.0)
    }

    @Test
    fun `accelerometer noise is rejected when gps corrections arrive`() {
        val random = Random(42)
        val withGps = VelocityFusionFilter()
        val withoutGps = VelocityFusionFilter()
        withGps.predict(0.0, 0L)
        withoutGps.predict(0.0, 0L)

        var timestamp = 0L
        repeat(500) { step -> // 10 s at 50 Hz
            timestamp += samplePeriodMs
            val noise = random.nextDouble(-0.35, 0.35)
            withGps.predict(noise, timestamp)
            withoutGps.predict(noise, timestamp)

            if (step % 50 == 49) {
                withGps.correct(speedKmh = 0.0, accuracyMeters = 1.0, timestampMillis = timestamp)
            }
        }

        val filtered = abs(withGps.speedKmh)
        val raw = abs(withoutGps.speedKmh)

        assertTrue("the corrected estimate must stay close to zero (was $filtered)", filtered < 5.0)
        assertTrue(
            "the GNSS corrections must reduce the drift (filtered=$filtered, raw=$raw)",
            filtered < raw,
        )
    }

    @Test
    fun `reset clears the estimate`() {
        val filter = VelocityFusionFilter()
        filter.predict(0.0, 0L)
        filter.predict(5.0, 100L)
        filter.reset()

        assertEquals(0.0, filter.velocityKmh, 1e-9)
        assertEquals(0.0, filter.speedKmh, 1e-9)
    }
}
