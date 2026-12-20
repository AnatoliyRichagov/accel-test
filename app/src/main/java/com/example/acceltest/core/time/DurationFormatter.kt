package com.example.acceltest.core.time

object DurationFormatter {
    /**
     * Formats elapsed milliseconds into mm:ss.SSS format.
     */
    fun formatMillis(millis: Long): String {
        if (millis < 0) return "00:00.000"
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val remainingMillis = millis % 1000
        return String.format("%02d:%02d.%03d", minutes, seconds, remainingMillis)
    }
}
