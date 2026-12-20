package com.example.acceltest.di

import android.content.Context
import android.hardware.SensorManager
import com.example.acceltest.data.sensor.AndroidLocationDataSource
import com.example.acceltest.data.sensor.AndroidSensorDataSource
import com.example.acceltest.data.sensor.SensorRepositoryImpl
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices

/**
 * Provides the sensor layer: the platform sensor manager, the IMU and GNSS data sources and
 * the repository that fuses them.
 */
object SensorModule {

    /** Platform sensor manager. */
    fun provideSensorManager(context: Context): SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    /** IMU data source (accelerometer + rotation vector). */
    fun provideSensorDataSource(context: Context): AndroidSensorDataSource =
        AndroidSensorDataSource(provideSensorManager(context))

    /** GNSS data source backed by the fused location provider. */
    fun provideLocationDataSource(context: Context): AndroidLocationDataSource {
        val fusedClient: FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
        return AndroidLocationDataSource(context, fusedClient)
    }

    /** Repository that fuses the IMU and GNSS streams into fused speed samples. */
    fun provideSensorRepository(context: Context): SensorRepositoryImpl =
        SensorRepositoryImpl(
            sensorDataSource = provideSensorDataSource(context),
            locationDataSource = provideLocationDataSource(context),
            scope = AppModule.ioScope,
        )
}
