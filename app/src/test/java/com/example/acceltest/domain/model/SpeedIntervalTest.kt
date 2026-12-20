package com.example.acceltest.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests for speed-interval formatting and validation. */
class SpeedIntervalTest {

    @Test
    fun `whole speeds keep the compact integer label`() {
        val interval = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)

        assertEquals("0 - 100 km/h", interval.label)
    }

    @Test
    fun `decimal speeds are preserved in the label`() {
        val interval = SpeedInterval(startSpeed = 60.5, targetSpeed = 100.25)

        assertEquals("60.5 - 100.25 km/h", interval.label)
    }
}
