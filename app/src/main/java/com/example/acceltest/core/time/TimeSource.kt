package com.example.acceltest.core.time

interface TimeSource {
    fun currentTimeMillis(): Long
    fun elapsedRealtimeNanos(): Long
}

class SystemTimeSource : TimeSource {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
    override fun elapsedRealtimeNanos(): Long = android.os.SystemClock.elapsedRealtimeNanos()
}
