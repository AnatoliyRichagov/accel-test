package com.example.acceltest.data.sensor.orientation

import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unit tests for the device-to-world rotation and the inferred travel direction.
 */
class OrientationTrackerTest {

    @Test
    fun `rotation matrix transforms device vectors into the world frame`() {
        val half = PI / 4.0
        val rotation = RotationMatrix.fromQuaternion(
            w = cos(half).toFloat(),
            x = 0f,
            y = 0f,
            z = sin(half).toFloat(),
        )

        // The device X axis points 90 degrees east after a 90 degree rotation around Z.
        val world = rotation.transformVector(Vector3(1f, 0f, 0f))

        assertEquals(0f, world.x, 1e-5f)
        assertEquals(1f, world.y, 1e-5f)
        assertEquals(0f, world.z, 1e-5f)
    }

    @Test
    fun `rotation vector payload is converted into a rotation matrix`() {
        val half = PI / 4.0
        val rotation = RotationMatrix.fromRotationVector(
            floatArrayOf(0f, 0f, sin(half).toFloat(), cos(half).toFloat(), 0f),
        )

        assertTrue(rotation != null)
        val world = rotation!!.transformVector(Vector3(1f, 0f, 0f))
        assertEquals(0f, world.x, 1e-5f)
        assertEquals(1f, world.y, 1e-5f)
    }

    @Test
    fun `bearing defines the forward direction`() {
        val tracker = OrientationTracker()

        assertTrue(tracker.updateFromBearing(bearingDegrees = 90.0, speedKmh = 30.0))
        val east = tracker.forwardVector()
        assertEquals(1f, east.x, 1e-5f)
        assertEquals(0f, east.y, 1e-5f)

        assertTrue(tracker.updateFromBearing(bearingDegrees = 0.0, speedKmh = 30.0))
        val north = tracker.forwardVector()
        assertEquals(0f, north.x, 1e-5f)
        assertEquals(1f, north.y, 1e-5f)

        assertTrue(tracker.updateFromBearing(bearingDegrees = 180.0, speedKmh = 30.0))
        val south = tracker.forwardVector()
        assertEquals(0f, south.x, 1e-5f)
        assertEquals(-1f, south.y, 1e-5f)
    }

    @Test
    fun `bearing is ignored while the vehicle is too slow`() {
        val tracker = OrientationTracker()

        assertFalse(tracker.updateFromBearing(bearingDegrees = 90.0, speedKmh = 0.5))
        assertEquals(OrientationTracker.ForwardSource.DEFAULT, tracker.forwardSource())
    }

    @Test
    fun `acceleration defines the forward direction while speeding up`() {
        val tracker = OrientationTracker()

        // 2 m/s^2 towards the south east.
        val acceleration = Vector3(1.4f, -1.4f, 0f)
        assertTrue(tracker.updateFromAcceleration(acceleration, speedingUp = true))

        val forward = tracker.forwardVector()
        assertTrue("the forward vector must point south east", forward.x > 0.69f && forward.y < -0.69f)
        assertEquals(OrientationTracker.ForwardSource.ACCELERATION, tracker.forwardSource())
    }

    @Test
    fun `acceleration is ignored while braking`() {
        val tracker = OrientationTracker()
        tracker.updateFromAcceleration(Vector3(1f, 0f, 0f), speedingUp = true)
        val before = tracker.forwardVector()

        assertFalse(tracker.updateFromAcceleration(Vector3(-1f, 0f, 0f), speedingUp = false))
        assertEquals(before.x, tracker.forwardVector().x, 1e-6f)
    }

    @Test
    fun `weak acceleration is ignored`() {
        val tracker = OrientationTracker()

        assertFalse(tracker.updateFromAcceleration(Vector3(0.1f, 0f, 0f), speedingUp = true))
        assertEquals(OrientationTracker.ForwardSource.DEFAULT, tracker.forwardSource())
    }

    @Test
    fun `the gps bearing overrides the inferred direction`() {
        val tracker = OrientationTracker()
        tracker.updateFromAcceleration(Vector3(1f, 0f, 0f), speedingUp = true)

        tracker.updateFromBearing(bearingDegrees = 270.0, speedKmh = 40.0)

        assertEquals(OrientationTracker.ForwardSource.GPS_BEARING, tracker.forwardSource())
        val forward = tracker.forwardVector()
        assertEquals(-1f, forward.x, 1e-5f)
        assertTrue(abs(forward.y) < 1e-5f)

        // The IMU must not overwrite the GNSS direction anymore.
        assertFalse(tracker.updateFromAcceleration(Vector3(1f, 0f, 0f), speedingUp = true))
    }
}
