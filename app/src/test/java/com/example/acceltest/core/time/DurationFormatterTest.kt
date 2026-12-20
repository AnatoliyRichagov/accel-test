package com.example.acceltest.core.time

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {

    @Test
    fun testFormatZero() {
        assertEquals("00:00.000", DurationFormatter.formatMillis(0L))
    }

    @Test
    fun testFormatStandard() {
        // 2 minutes, 14 seconds, 591 milliseconds = 134591 ms
        assertEquals("02:14.591", DurationFormatter.formatMillis(134591L))
    }

    @Test
    fun testFormatSubSecond() {
        assertEquals("00:02.145", DurationFormatter.formatMillis(2145L))
    }
}
