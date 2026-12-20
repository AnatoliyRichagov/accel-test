package com.example.acceltest.data.sensor.fusion

import com.example.acceltest.core.Constants
import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.GpsUpdate
import com.example.acceltest.domain.model.SensorSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end test of the fusion pipeline: synthetic IMU samples and GNSS updates are pushed
 * through the orientation tracker, the gravity compensator and the Kalman filter.
 *
 * The scenario is a launch to the north with the phone lying flat, which also verifies that the
 * travel direction is inferred from the accelerometer before the GNSS course becomes usable.
 */
class FusedSpeedEstimatorTest {

    private val samplePeriodNanos = 20_000_000L // 50 Hz
    private val acceleration = 2.5f // m/s^2 towards the north

    @Test
    fun `launch scenario produces the expected speed`() {
        val estimator = FusedSpeedEstimator()
        val samples = mutableListOf<FusedSpeedSample>()

        var timestampNanos = 0L
        var trueSpeedMps = 0.0
        var gpsCounter = 0

        repeat(200) { step -> // 4 s
            timestampNanos += samplePeriodNanos
            trueSpeedMps += acceleration * (samplePeriodNanos / 1_000_000_000.0)

            val sample = SensorSample(
                timestampNanos = timestampNanos,
                // Phone lying flat: the gravity reaction points along the device Z axis.
                acceleration = Vector3(0f, acceleration, Constants.DEFAULT_GRAVITY),
                rotation = RotationMatrix.IDENTITY,
            )
            estimator.onSensorSample(sample)?.let { samples.add(it) }

            // One GNSS fix per second.
            if (step % 50 == 49) {
                gpsCounter++
                estimator.onGpsUpdate(
                    GpsUpdate(
                        timestampMillis = timestampNanos / 1_000_000L,
                        speedKmh = trueSpeedMps * Constants.MS_TO_KMH,
                        hasSpeed = true,
                        bearingDegrees = 0.0, // north
                        accuracyMeters = 1.5,
                        satelliteCount = 12,
                    ),
                )
            }
        }

        assertEquals("four GNSS fixes were expected", 4, gpsCounter)

        val forward = estimator.forwardVector()
        assertEquals("the travel direction must be north", 0f, forward.x, 0.05f)
        assertEquals("the travel direction must be north", 1f, forward.y, 0.05f)

        val finalSpeed = samples.last().speedKmh
        val expectedSpeed = trueSpeedMps * Constants.MS_TO_KMH
        assertEquals("the fused speed must match the real speed", expectedSpeed, finalSpeed, 1.5)
    }

    @Test
    fun `threshold crossing is resolved with millisecond accuracy`() {
        val estimator = FusedSpeedEstimator()
        val samples = mutableListOf<FusedSpeedSample>()
        val interpolator = ThresholdInterpolator()

        val targetSpeedKmh = 20.0
        var timestampNanos = 0L
        var trueSpeedMps = 0.0

        repeat(200) { step ->
            timestampNanos += samplePeriodNanos
            trueSpeedMps += acceleration * (samplePeriodNanos / 1_000_000_000.0)

            estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, acceleration, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )?.let { samples.add(it) }

            if (step % 50 == 49) {
                estimator.onGpsUpdate(
                    GpsUpdate(
                        timestampMillis = timestampNanos / 1_000_000L,
                        speedKmh = trueSpeedMps * Constants.MS_TO_KMH,
                        hasSpeed = true,
                        bearingDegrees = 0.0,
                        accuracyMeters = 1.5,
                        satelliteCount = 12,
                    ),
                )
            }
        }

        val crossing = interpolator.firstCrossingTimestamp(samples, targetSpeedKmh)
        assertTrue("the threshold must be crossed", crossing != null)

        // Analytic crossing time: v = a * t
        val expectedCrossing = (targetSpeedKmh / Constants.MS_TO_KMH) / acceleration * 1000.0
        assertEquals(
            "the crossing timestamp must match the analytic value",
            expectedCrossing,
            crossing!!.toDouble(),
            50.0,
        )
    }

    @Test
    fun `stationary accelerometer bias does not create a fictitious speed`() {
        val estimator = FusedSpeedEstimator()
        var timestampNanos = 0L
        var latest: FusedSpeedSample? = null

        repeat(100) { // 2 s at 50 Hz
            timestampNanos += samplePeriodNanos
            latest = estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    // Small static horizontal bias on a phone lying flat.
                    acceleration = Vector3(0.07f, -0.02f, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }

        assertTrue("the stationary sample must be marked as such", latest!!.isVehicleStationary)
        assertEquals("stationary bias must not create speed", 0.0, latest!!.speedKmh, 0.001)
    }

    @Test
    fun `a full stop is detected from the imu without any gnss fix`() {
        val estimator = FusedSpeedEstimator()
        var timestampNanos = 0L

        // Accelerate north for one second.
        repeat(50) {
            timestampNanos += samplePeriodNanos
            estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, acceleration, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }

        // Brake back to zero for one second.
        repeat(50) {
            timestampNanos += samplePeriodNanos
            estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, -acceleration, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }

        // The phone is now completely quiet; no GNSS update has ever been supplied.
        var latest: FusedSpeedSample? = null
        repeat(50) {
            timestampNanos += samplePeriodNanos
            latest = estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, 0f, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }

        assertTrue("rest must be detected from the IMU alone", latest!!.isVehicleStationary)
        assertEquals("the dead-reckoned speed must be reset", 0.0, latest!!.speedKmh, 0.001)
    }

    @Test
    fun `braking does not flip the travel direction`() {
        val estimator = FusedSpeedEstimator()
        var timestampNanos = 0L

        // Accelerate north for one second.
        repeat(50) {
            timestampNanos += samplePeriodNanos
            estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, acceleration, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }
        val forwardWhileAccelerating = estimator.forwardVector()

        // Then brake hard for one second.
        repeat(50) {
            timestampNanos += samplePeriodNanos
            estimator.onSensorSample(
                SensorSample(
                    timestampNanos = timestampNanos,
                    acceleration = Vector3(0f, -acceleration, Constants.DEFAULT_GRAVITY),
                    rotation = RotationMatrix.IDENTITY,
                ),
            )
        }

        val forwardWhileBraking = estimator.forwardVector()
        assertTrue(
            "the travel direction must not flip while braking",
            forwardWhileBraking.dot(forwardWhileAccelerating) > 0.99f,
        )
    }
}
