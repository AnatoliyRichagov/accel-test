package com.example.acceltest.domain.model

/** Lifecycle of a single interval timer within a run. */
enum class IntervalStatus {
    /** Waiting for the start threshold to be crossed. */
    Idle,

    /** Start threshold crossed, timing in progress. */
    Running,

    /** Target threshold crossed and the interval is complete. */
    Completed,

    /** The run was aborted / reset before completion. */
    Aborted,
}