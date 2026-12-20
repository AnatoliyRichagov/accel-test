package com.example.acceltest.core.math

import kotlin.math.sqrt

/**
 * Immutable 3D vector used throughout the orientation and gravity compensation pipeline.
 *
 * Components are expressed in the device frame while sampling and in the world frame
 * (X = East, Y = North, Z = Up) after rotation.
 */
data class Vector3(val x: Float, val y: Float, val z: Float) {

    operator fun plus(other: Vector3): Vector3 = Vector3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vector3): Vector3 = Vector3(x - other.x, y - other.y, z - other.z)

    operator fun times(scalar: Float): Vector3 = Vector3(x * scalar, y * scalar, z * scalar)

    operator fun unaryMinus(): Vector3 = Vector3(-x, -y, -z)

    /** Dot product. */
    fun dot(other: Vector3): Float = x * other.x + y * other.y + z * other.z

    /** Euclidean length. */
    fun length(): Float = sqrt(dot(this))

    /** Returns a unit vector, or the zero vector when this vector has no length. */
    fun normalized(): Vector3 {
        val len = length()
        return if (len > EPSILON) this * (1f / len) else ZERO
    }

    /** Projection onto the horizontal world plane (z component dropped). */
    fun horizontal(): Vector3 = Vector3(x, y, 0f)

    /** True when every component is (numerically) zero. */
    fun isZero(): Boolean = x == 0f && y == 0f && z == 0f

    override fun toString(): String = "Vector3($x, $y, $z)"

    companion object {
        const val EPSILON = 1e-6f

        val ZERO = Vector3(0f, 0f, 0f)

        /** Unit vector pointing north in the Android world frame. */
        val NORTH = Vector3(0f, 1f, 0f)
    }
}
