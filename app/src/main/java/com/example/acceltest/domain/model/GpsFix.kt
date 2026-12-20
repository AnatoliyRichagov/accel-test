package com.example.acceltest.domain.model

/** Latest GPS quality snapshot shown in the status bar. */
data class GpsFix(
    /** Android Location fix type (e.g. GPS fix, fused provider). */
    val fixType: Int,
    /** Estimated horizontal accuracy in meters. */
    val accuracyMeters: Double,
    /** Number of satellites used in the fix (0 when unknown). */
    val satelliteCount: Int,
    /** Age of the last GPS update in milliseconds. */
    val updateAgeMillis: Long,
    /** Number of satellites the GNSS receiver currently tracks (in view). */
    val satellitesInView: Int = 0,
) {
    /**
     * The satellite count displayed in the status bar.
     *
     * Satellites used in the fix are preferred; while no fix is available the number of
     * satellites in view is shown so the indicator still reflects the live constellation.
     */
    val displayedSatelliteCount: Int
        get() = if (satelliteCount > 0) satelliteCount else satellitesInView

    /** Short status text for the bottom bar. */
    val statusLabel: String
        get() = when {
            satelliteCount <= 0 && fixType == FIX_TYPE_UNKNOWN -> "No Fix"
            accuracyMeters > 10.0 -> "Low Acc"
            else -> "High Acc"
        }

    companion object {
        const val FIX_TYPE_UNKNOWN = 0
        const val FIX_TYPE_GPS = 1
        const val FIX_TYPE_FUSED = 2
        const val FIX_TYPE_NETWORK = 3

        /** Placeholder used before the first fix arrives. */
        val UNKNOWN = GpsFix(
            fixType = FIX_TYPE_UNKNOWN,
            accuracyMeters = 0.0,
            satelliteCount = 0,
            updateAgeMillis = 0L,
        )
    }
}
