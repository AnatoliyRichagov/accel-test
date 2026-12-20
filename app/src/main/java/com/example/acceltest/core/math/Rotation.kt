package com.example.acceltest.core.math

import kotlin.math.sqrt

/**
 * A 3x3 rotation matrix that transforms vectors from the device frame into the world frame.
 *
 * The Android world frame is X = East, Y = North, Z = Up, and the transform is
 * `v_world = R * v_device` with the matrix stored in row-major order.
 */
class RotationMatrix(val matrix: FloatArray) {

    init {
        require(matrix.size == 9) { "Rotation matrix must have exactly 9 elements" }
    }

    operator fun get(index: Int): Float = matrix[index]

    /**
     * Transforms a device-frame vector into the world frame.
     */
    fun transformVector(v: Vector3): Vector3 = Vector3(
        matrix[0] * v.x + matrix[1] * v.y + matrix[2] * v.z,
        matrix[3] * v.x + matrix[4] * v.y + matrix[5] * v.z,
        matrix[6] * v.x + matrix[7] * v.y + matrix[8] * v.z,
    )

    /** Row-major copy of the raw matrix. */
    fun toArray(): FloatArray = matrix.copyOf()

    override fun equals(other: Any?): Boolean =
        other is RotationMatrix && matrix.contentEquals(other.matrix)

    override fun hashCode(): Int = matrix.contentHashCode()

    override fun toString(): String = "RotationMatrix(${matrix.joinToString(prefix = "[", postfix = "]")})"

    companion object {
        val IDENTITY = RotationMatrix(
            floatArrayOf(
                1f, 0f, 0f,
                0f, 1f, 0f,
                0f, 0f, 1f,
            ),
        )

        /**
         * Builds the device-to-world rotation from a normalized quaternion.
         *
         * @param w scalar part, @param x,@param y,@param z vector parts.
         */
        fun fromQuaternion(w: Float, x: Float, y: Float, z: Float): RotationMatrix {
            val norm = sqrt(w * w + x * x + y * y + z * z)
            require(norm > 0f) { "Quaternion must not be the zero quaternion" }
            val nw = w / norm
            val nx = x / norm
            val ny = y / norm
            val nz = z / norm

            val xx = nx * nx
            val yy = ny * ny
            val zz = nz * nz
            val xy = nx * ny
            val xz = nx * nz
            val yz = ny * nz
            val wx = nw * nx
            val wy = nw * ny
            val wz = nw * nz

            return RotationMatrix(
                floatArrayOf(
                    1f - 2f * (yy + zz), 2f * (xy - wz), 2f * (xz + wy),
                    2f * (xy + wz), 1f - 2f * (xx + zz), 2f * (yz - wx),
                    2f * (xz - wy), 2f * (yz + wx), 1f - 2f * (xx + yy),
                ),
            )
        }

        /**
         * Builds the device-to-world rotation from an Android rotation-vector payload.
         *
         * The payload layout is `[x, y, z, w, accuracy]`; the accuracy slot is ignored.
         * Returns null when the payload is too short to describe a rotation.
         */
        fun fromRotationVector(rotationVector: FloatArray): RotationMatrix? {
            if (rotationVector.size < 3) return null
            val x = rotationVector[0]
            val y = rotationVector[1]
            val z = rotationVector[2]
            val w = if (rotationVector.size >= 4) {
                rotationVector[3]
            } else {
                sqrt((1f - x * x - y * y - z * z).coerceAtLeast(0f))
            }
            if (w == 0f && x == 0f && y == 0f && z == 0f) return null
            return fromQuaternion(w, x, y, z)
        }
    }
}
