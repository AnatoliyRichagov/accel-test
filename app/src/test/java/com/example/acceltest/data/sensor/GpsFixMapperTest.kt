package com.example.acceltest.data.sensor

import com.example.acceltest.domain.model.GpsFix
import com.example.acceltest.domain.model.GpsUpdate
import com.example.acceltest.domain.model.SatelliteStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the mapping of GNSS updates and satellite constellations onto the status bar's
 * [GpsFix] snapshot.
 */
class GpsFixMapperTest {

    private fun update(
        provider: String = "gps",
        satelliteExtra: Int = 0,
    ) = GpsUpdate(
        timestampMillis = 1_000L,
        speedKmh = 30.0,
        hasSpeed = true,
        bearingDegrees = 90.0,
        accuracyMeters = 4.0,
        satelliteCount = satelliteExtra,
        provider = provider,
    )

    @Test
    fun theProviderIsMappedOntoTheFixType() {
        assertEquals(GpsFix.FIX_TYPE_GPS, update(provider = "gps").toGpsFix(2_000L).fixType)
        assertEquals(GpsFix.FIX_TYPE_FUSED, update(provider = "fused").toGpsFix(2_000L).fixType)
        assertEquals(
            GpsFix.FIX_TYPE_NETWORK,
            update(provider = "network").toGpsFix(2_000L).fixType,
        )
    }

    @Test
    fun theLiveSatelliteCountIsAppliedToTheFix() {
        val fix = update().toGpsFix(
            nowMillis = 2_000L,
            satellites = SatelliteStatus(visible = 9, usedInFix = 5),
        )

        assertEquals(5, fix.satelliteCount)
        assertEquals(9, fix.satellitesInView)
        assertEquals(5, fix.displayedSatelliteCount)
    }

    @Test
    fun theSatellitesInViewAreShownWhileNoSatelliteIsUsedInTheFix() {
        val fix = update().toGpsFix(
            nowMillis = 2_000L,
            satellites = SatelliteStatus(visible = 7, usedInFix = 0),
        )

        assertEquals(0, fix.satelliteCount)
        assertEquals(7, fix.displayedSatelliteCount)
    }

    @Test
    fun aProviderReportedSatelliteCountIsUsedAsAFallback() {
        val fix = update(satelliteExtra = 4).toGpsFix(
            nowMillis = 2_000L,
            satellites = SatelliteStatus(visible = 0, usedInFix = 0),
        )

        assertEquals(4, fix.satelliteCount)
    }

    @Test
    fun theFixAgeIsCalculatedFromTheMonotonicClock() {
        val fix = update().toGpsFix(nowMillis = 3_500L)

        assertEquals(2_500L, fix.updateAgeMillis)
    }
}
