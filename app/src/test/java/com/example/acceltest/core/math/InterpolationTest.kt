package com.example.acceltest.core.math

import org.junit.Assert.assertEquals
import org.junit.Test

class InterpolationTest {

    @Test
    fun testInterpolateTimeExact() {
        val timeA = 1000L
        val speedA = 0.0
        val timeB = 2000L
        val speedB = 10.0
        
        // Target 5.0 km/h should be exactly halfway (1500ms)
        val interpolated = Interpolation.interpolateTime(timeA, speedA, timeB, speedB, 5.0)
        assertEquals(1500L, interpolated)
    }

    @Test
    fun testInterpolateTimeQuarter() {
        val timeA = 0L
        val speedA = 60.0
        val timeB = 1000L
        val speedB = 100.0
        
        // Target 70.0 km/h should be at 250ms
        val interpolated = Interpolation.interpolateTime(timeA, speedA, timeB, speedB, 70.0)
        assertEquals(250L, interpolated)
    }
}
