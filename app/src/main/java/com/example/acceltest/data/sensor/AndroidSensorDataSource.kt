package com.example.acceltest.data.sensor

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.acceltest.core.math.RotationMatrix
import com.example.acceltest.core.math.Vector3
import com.example.acceltest.domain.model.SensorSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Wraps [SensorManager] and exposes accelerometer + rotation-vector samples as a [Flow].
 *
 * The raw accelerometer is used on purpose: it contains the gravity reaction, which the
 * orientation pipeline removes after rotating the sample into the world frame. When the device
 * has no rotation-vector sensor, the rotation is derived from the accelerometer and the
 * magnetometer instead.
 */
class AndroidSensorDataSource(
    private val sensorManager: SensorManager,
    private val samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_GAME,
) {

    /**
     * Emits one [SensorSample] per accelerometer event as long as the flow is collected.
     */
    fun samples(): Flow<SensorSample> = callbackFlow {
        val rotationArray = FloatArray(9)
        val inclinationArray = FloatArray(9)
        val accelerometer = FloatArray(3)
        val magnetometer = FloatArray(3)

        var hasAcceleration = false
        var hasMagneticField = false
        var latestRotation: RotationMatrix? = null

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GAME_ROTATION_VECTOR,
                    -> {
                        RotationMatrix.fromRotationVector(event.values)?.let { latestRotation = it }
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        accelerometer[0] = event.values[0]
                        accelerometer[1] = event.values[1]
                        accelerometer[2] = event.values[2]
                        hasAcceleration = true
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        magnetometer[0] = event.values[0]
                        magnetometer[1] = event.values[1]
                        magnetometer[2] = event.values[2]
                        hasMagneticField = true
                    }
                }

                if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

                val rotation = latestRotation ?: fallbackRotation(
                    rotationArray = rotationArray,
                    inclinationArray = inclinationArray,
                    accelerometer = accelerometer,
                    magnetometer = magnetometer,
                    hasAcceleration = hasAcceleration,
                    hasMagneticField = hasMagneticField,
                ) ?: return

                trySend(
                    SensorSample(
                        timestampNanos = event.timestamp,
                        acceleration = Vector3(
                            event.values[0],
                            event.values[1],
                            event.values[2],
                        ),
                        rotation = rotation,
                    ),
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        val magneticFieldSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        accelerometerSensor?.let {
            sensorManager.registerListener(listener, it, samplingPeriodUs)
        }
        rotationSensor?.let {
            sensorManager.registerListener(listener, it, samplingPeriodUs)
        }
        if (rotationSensor == null) {
            magneticFieldSensor?.let {
                sensorManager.registerListener(listener, it, samplingPeriodUs)
            }
        }

        awaitClose { sensorManager.unregisterListener(listener) }
    }

    /**
     * Builds the device-to-world rotation from the accelerometer and the magnetometer.
     *
     * [SensorManager.getRotationMatrix] expects the gravity vector (pointing down), which is the
     * negated accelerometer reading.
     */
    private fun fallbackRotation(
        rotationArray: FloatArray,
        inclinationArray: FloatArray,
        accelerometer: FloatArray,
        magnetometer: FloatArray,
        hasAcceleration: Boolean,
        hasMagneticField: Boolean,
    ): RotationMatrix? {
        if (!hasAcceleration || !hasMagneticField) return null
        val gravity = FloatArray(3) { -accelerometer[it] }
        if (!SensorManager.getRotationMatrix(rotationArray, inclinationArray, gravity, magnetometer)) {
            return null
        }
        return RotationMatrix(rotationArray.copyOf())
    }
}
