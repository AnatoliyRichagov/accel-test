package com.example.acceltest.domain.engine

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.IntervalResult
import com.example.acceltest.domain.model.IntervalStatus
import com.example.acceltest.domain.model.IntervalTimer
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.model.TestRunState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Core state machine that consumes fused speed samples, drives multi-interval timers,
 * handles start/stop/auto-reset, and emits [TestRunState].
 *
 * Design per DESIGN.md §4.1–4.2 and IMPLEMENTATION_PLAN.md Step 5:
 * - The engine owns the list of active [SpeedInterval]s and one [IntervalTracker] each.
 * - The engine owns a [MotionDetector] so that "stationary" and "moving" are decided once,
 *   with hysteresis, for every interval at the same time.
 * - Auto-reset triggers when the vehicle slows to the stationary speed before the target is met;
 *   the affected interval is zeroed and re-armed. The stationary speed is 1.0 km/h and follows
 *   the configured measurement-start sensitivity when that is lowered.
 * - Manual reset (via [ResetTestUseCase]) immediately resets all timers and emits
 *   [TestRunState.Stationary].
 * - A run is finalized exactly once per attempt: when at least one interval completed and
 *   no interval is still running. The resulting [TestRun] carries the measured times and the
 *   top speed observed during the attempt.
 * - The current state is exposed as a [StateFlow] so the UI can observe it continuously.
 */
class AccelerationTestEngine(
    intervals: List<SpeedInterval> = emptyList(),
    private val motionDetector: MotionDetector = MotionDetector(),
) {

    /** Engine-owned trackers, keyed by their label. Insertion ordered. */
    private val trackers = LinkedHashMap<String, IntervalTracker>()

    private val _state = MutableStateFlow<TestRunState>(TestRunState.Stationary)

    /** The current high-level state exposed to the UI. */
    val state: StateFlow<TestRunState> = _state.asStateFlow()

    /** The highest speed (km/h) observed since the last manual reset. */
    @Volatile
    var topSpeedKmh: Double = 0.0
        private set

    /** The most recent completed [TestRun], if any. */
    @Volatile
    var lastRun: TestRun? = null
        private set

    /** True once a run has been finalized and before the engine is re-armed. */
    private var runFinalized: Boolean = false

    init {
        setIntervals(intervals)
    }

    /** The most recent motion status reported by the [MotionDetector]. */
    val motionStatus: MotionDetector.Status
        get() = motionDetector.currentStatus()

    /**
     * The configured measurement-start sensitivity in km/h.
     *
     * This is the speed above which the vehicle counts as moving and a standstill interval may
     * start. It is read from the settings screen at runtime.
     */
    val startSensitivityKmh: Double
        get() = motionDetector.motionStartThresholdKmh

    /**
     * Applies a new measurement-start sensitivity (km/h) to the motion detector and to every
     * configured interval tracker, so the change takes effect immediately.
     */
    @Synchronized
    fun setStartSensitivityKmh(kmh: Double) {
        motionDetector.motionStartThresholdKmh = kmh
        trackers.values.forEach { tracker ->
            tracker.motionStartThresholdKmh = motionDetector.motionStartThresholdKmh
        }
    }

    /**
     * Speed below which the vehicle counts as stopped (km/h).
     *
     * It follows the configured measurement-start sensitivity so that a lowered threshold never
     * starts an interval that is aborted again immediately. At the default sensitivity it is the
     * fixed stationary threshold of 1.0 km/h.
     */
    val stationarySpeedKmh: Double
        get() = minOf(
            Constants.STATIONARY_SPEED_THRESHOLD_KMH,
            motionDetector.motionStartThresholdKmh - Constants.START_SENSITIVITY_STOP_GAP_KMH,
        ).coerceAtLeast(0.0)

    /** True when at least one interval is running. */
    val isTestInProgress: Boolean
        get() = trackers.values.any { it.status == IntervalStatus.Running }

    /** True when the vehicle is stationary and no intervals are active. */
    val isStationary: Boolean
        get() = _state.value == TestRunState.Stationary && activeIntervalCount == 0

    /** Number of intervals still active (not yet completed or aborted). */
    val activeIntervalCount: Int
        get() = trackers.values.count {
            it.status != IntervalStatus.Completed && it.status != IntervalStatus.Aborted
        }

    /** Live timer snapshot for every configured interval, in configuration order. */
    val currentTimers: List<IntervalTimer>
        get() = trackers.values.map { it.timer }

    /**
     * Replace the configured interval set.
     *
     * Trackers for intervals that are still configured keep their live state; intervals that
     * were removed lose their tracker and newly added intervals are armed immediately.
     */
    @Synchronized
    fun setIntervals(intervals: List<SpeedInterval>) {
        val desiredLabels = intervals.map { it.label }.toSet()
        trackers.keys.filter { it !in desiredLabels }.forEach { trackers.remove(it) }
        intervals.forEach { interval ->
            if (!trackers.containsKey(interval.label)) {
                trackers[interval.label] = IntervalTracker(interval).also {
                    it.motionStartThresholdKmh = motionDetector.motionStartThresholdKmh
                }
            }
        }
    }

    /** Add a new interval to the active set. */
    @Synchronized
    fun addInterval(interval: SpeedInterval) {
        setIntervals(activeIntervals + interval)
    }

    /** Remove an interval by its label. */
    @Synchronized
    fun removeInterval(label: String) {
        setIntervals(activeIntervals.filter { it.label != label })
    }

    /** Process a new fused speed sample and update all interval trackers. */
    @Synchronized
    fun processSample(sample: FusedSpeedSample): TestRunState {
        val speed = sample.speedKmh
        val isStationary = sample.isVehicleStationary || speed <= stationarySpeedKmh

        // 1. Motion detection and top-speed tracking. A confirmed stationary sample is
        // authoritative even when a stale speed value still reports a non-zero speed.
        motionDetector.update(speed, sample.isVehicleStationary)
        if (!isStationary && speed > topSpeedKmh) topSpeedKmh = speed

        // 2. Update each interval tracker with the new speed.
        trackers.values.forEach { tracker ->
            tracker.processSample(sample)
        }

        // 3. Derive the new lifecycle state.
        val anyRunning = trackers.values.any { it.status == IntervalStatus.Running }
        val anyCompleted = trackers.values.any { it.status == IntervalStatus.Completed }

        val newState: TestRunState = when {
            anyRunning -> TestRunState.Running(currentTimers)

            anyCompleted && !runFinalized -> {
                runFinalized = true
                val run = finalizeRun()
                TestRunState.Finished(run)
            }

            // Vehicle stopped: re-arm incomplete intervals, but keep the timers of intervals
            // that reached their goal so the results stay on screen until the user resets.
            isStationary -> {
                val incomplete = trackers.values.filter { it.status != IntervalStatus.Completed }
                incomplete.forEach { it.reset() }
                topSpeedKmh = 0.0
                if (incomplete.isEmpty()) {
                    // All intervals completed: stay FINISHED so the results remain
                    // observable until the user presses reset.
                    _state.value
                } else {
                    runFinalized = false
                    TestRunState.Stationary
                }
            }

            else -> _state.value
        }

        if (newState != _state.value) {
            _state.value = newState
        }
        return _state.value
    }

    /** Collect completed intervals into a TestRun and return it. */
    private fun finalizeRun(): TestRun {
        val completed = trackers.values.filter { it.status == IntervalStatus.Completed }

        // One IntervalResult per completed interval (using the tracker's elapsed time).
        val results = completed.map { tracker ->
            IntervalResult(
                interval = tracker.interval,
                timeMillis = tracker.timer.elapsedMillis,
            )
        }

        val run = TestRun(
            timestampMillis = System.currentTimeMillis(),
            topSpeedReached = topSpeedKmh,
            results = results,
        )
        lastRun = run
        return run
    }

    /** Vehicle stopped → reset all interval timers and emit Stationary. */
    @Synchronized
    fun manualReset() {
        resetTrackers()
        motionDetector.reset()
        topSpeedKmh = 0.0
        runFinalized = false
        _state.value = TestRunState.Stationary
    }

    /** Alias for [manualReset]. */
    fun reset() = manualReset()

    /** Reset every tracker back to its armed, zeroed state. */
    private fun resetTrackers() {
        trackers.values.forEach { tracker ->
            tracker.reset()
        }
    }

    /** Return a copy of the current interval configurations. */
    val activeIntervals: List<SpeedInterval>
        get() = trackers.values.map { it.interval }
}
