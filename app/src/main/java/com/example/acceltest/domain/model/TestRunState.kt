package com.example.acceltest.domain.model

/** Sealed UI-facing state of the test lifecycle. */
sealed class TestRunState {
    /** Vehicle is stationary and no interval is running. */
    data object Stationary : TestRunState()

    /** A test run is in progress; [timers] mirrors the live timer state. */
    data class Running(
        val timers: List<IntervalTimer>,
    ) : TestRunState()

    /** The run finished (all intervals completed or a full stop occurred). */
    data class Finished(
        val run: TestRun,
    ) : TestRunState()
}