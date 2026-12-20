package com.example.acceltest.data.sensor.orientation

import com.example.acceltest.core.Constants
import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Verifies that gravity removal and longitudinal projection work for an arbitrary phone
 * orientation, which is the core requirement of DESIGN.md section 3.1.
 */
class GravityCompensatorTest {

    private val gravity = Constants.DEFAULT_GRAVITY.toDouble()

    @Test
    fun `gravity is removed for every phone orientation`() {
        val rotations = listOf(
            RotationMatrix.IDENTITY,
            rotationAroundX(90.0),
            rotationAroundY(90.0),
            rotationAroundZ(90.0),
            rotationAroundX(37.0),
            rotationAroundZ(180.0),
        )

        rotations.forEach { rotation ->
            val compensator = GravityCompensator()
            // Device frame reading of a stationary phone: the gravity reaction points up in
            // the world frame, i.e. down in the device frame.
            val deviceAcceleration = rotateToDevice(rotation, Vector3(0f, 0f, gravity.toFloat()))

            var linear = compensator.compensate(deviceAcceleration, rotation, 0L)
            repeat(50) { index ->
                linear = compensator.compensate(deviceAcceleration, rotation, (index + 1) * 20_000_000L)
            }

            assertEquals("x must be zero for $rotation", 0f, linear.x, 0.05f)
            assertEquals("y must be zero for $rotation", 0f, linear.y, 0.05f)
            assertEquals("z must be zero for $rotation", 0f, linear.z, 0.05f)
        }
    }

    @Test
    fun `forward acceleration is projected onto the travel direction`() {
        val compensator = GravityCompensator()
        val rotation = RotationMatrix.IDENTITY
        val forward = Vector3(0f, 1f, 0f) // north

        // 3 m/s^2 forward plus the gravity reaction.
        val deviceAcceleration = Vector3(0f, 3f, Constants.DEFAULT_GRAVITY)

        val world = compensator.compensate(deviceAcceleration, rotation, 0L)
        val longitudinal = compensator.longitudinalAcceleration(world, forward)

        assertEquals(3f, longitudinal, 0.05f)
    }

    @Test
    fun `forward acceleration is found for a rotated phone`() {
        val compensator = GravityCompensator()
        val rotation = rotationAroundZ(90.0)
        val forward = Vector3(1f, 0f, 0f) // east, after a 90 degree rotation around Z

        // The same world frame acceleration (3 m/s^2 east) expressed in the device frame.
        val worldAcceleration = Vector3(3f, 0f, 0f)
        val deviceAcceleration = rotateToDevice(rotation, worldAcceleration) +
            Vector3(0f, 0f, Constants.DEFAULT_GRAVITY)

        val world = compensator.compensate(deviceAcceleration, rotation, 0L)
        val longitudinal = compensator.longitudinalAcceleration(world, forward)

        assertEquals(3f, longitudinal, 0.05f)
    }

    @Test
    fun `lateral acceleration does not contribute to the longitudinal signal`() {
        val compensator = GravityCompensator()
        val rotation = RotationMatrix.IDENTITY
        val forward = Vector3(0f, 1f, 0f)

        // 2 m/s^2 sideways (cornering) must not show up in the longitudinal channel.
        val deviceAcceleration = Vector3(2f, 0f, Constants.DEFAULT_GRAVITY)
        val world = compensator.compensate(deviceAcceleration, rotation, 0L)

        assertEquals(0f, compensator.longitudinalAcceleration(world, forward), 0.05f)
    }

    private fun rotationAroundX(degrees: Double): RotationMatrix {
        val half = degrees * PI / 360.0
        return RotationMatrix.fromQuaternion(cos(half).toFloat(), sin(half).toFloat(), 0f, 0f)
    }

    private fun rotationAroundY(degrees: Double): RotationMatrix {
        val half = degrees * PI / 360.0
        return RotationMatrix.fromQuaternion(cos(half).toFloat(), 0f, sin(half).toFloat(), 0f)
    }

    private fun rotationAroundZ(degrees: Double): RotationMatrix {
        val half = degrees * PI / 360.0
        return RotationMatrix.fromQuaternion(cos(half).toFloat(), 0f, 0f, sin(half).toFloat())
    }

    /** Applies the transposed rotation, i.e. maps a world vector into the device frame. */
    private fun rotateToDevice(rotation: RotationMatrix, vector: Vector3): Vector3 = Vector3(
        rotation[0] * vector.x + rotation[3] * vector.y + rotation[6] * vector.z,
        rotation[1] * vector.x + rotation[4] * vector.y + rotation[7] * vector.z,
        rotation[2] * vector.x + rotation[5] * vector.y + rotation[8] * vector.z,
    )
}
