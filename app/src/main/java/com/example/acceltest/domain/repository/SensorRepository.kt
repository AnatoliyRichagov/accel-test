package com.example.acceltest.domain.repository

import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.GpsFix
import kotlinx.coroutines.flow.Flow

/** Domain contract exposing flows of fused speed samples and GPS status. */
interface SensorRepository {
    /** Continuous stream of fused speed samples (velocity estimate + timestamp). */
    fun observeFusedSpeed(): Flow<FusedSpeedSample>

    /** Continuous stream of the latest GPS quality snapshot. */
    fun observeGpsFix(): Flow<GpsFix>

    /** Start collecting sensor and location updates. Idempotent. */
    fun start()

    /** Stop collecting updates and release resources. Idempotent. */
    fun stop()
}