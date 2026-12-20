package com.example.acceltest.domain.model

/**
 * Snapshot of the GNSS receiver's satellite constellation.
 *
 * The fused location provider does not expose the number of satellites, so the count is taken
 * from the platform GNSS status callbacks. Both values change over time: [visible] is the
 * number of satellites the receiver currently tracks, [usedInFix] the number of satellites that
 * contributed to the current position fix.
 */
data class SatelliteStatus(
    /** Number of satellites currently tracked by the receiver (in view). */
    val visible: Int = 0,
    /** Number of satellites used for the current fix. */
    val usedInFix: Int = 0,
) {
    companion object {
        /** The unknown / not-yet-reported state. */
        val UNKNOWN = SatelliteStatus()
    }
}
