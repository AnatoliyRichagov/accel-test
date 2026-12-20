package com.example.acceltest.domain.engine

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.FusedSpeedSample
import com.example.acceltest.domain.model.IntervalStatus
import com.example.acceltest.domain.model.IntervalTimer
import com.example.acceltest.domain.model.SpeedInterval

/**
 * Tracks one acceleration interval's start and target speed crossings using
 * interpolated timestamps.
 *
 * Each interval has a [SpeedInterval] configuration and maintains its own
 * [IntervalStatus] and [IntervalTimer].
 *
 * Design per DESIGN.md §4.1–4.2 and IMPLEMENTATION_PLAN.md Step 5:
 * - Start: speed crosses [SpeedInterval.startSpeed] km/h upward from standstill (< 1.0 km/h).
 *   Intervals that start from standstill are gated on the motion threshold
 *   ([motionStartThresholdKmh]) so that GPS noise at 0 km/h cannot arm a timer.
 * - Target: speed crosses [SpeedInterval.targetSpeed] km/h upward.
 * - Live elapsed: while running, [timer] is refreshed on every sample so the UI shows a
 *   continuously advancing `mm:ss.SSS` value instead of a frozen `00:00.000`.
 * - Auto-reset: speed drops back to ≤ 1.0 km/h before target → the timer auto-resets to zero
 *   and the interval is re-armed for the next attempt. An interval that already reached its
 *   target speed (`Completed`) is **not** reset by a stop; it keeps its measured time until
 *   the user presses the manual reset button.
 * - Manual reset (handled by the engine) immediately resets all timers.
 */
class IntervalTracker(
    val interval: SpeedInterval,
) {

    /** The interval's current status. */
    @Volatile
    var status: IntervalStatus = IntervalStatus.Idle

    /** Runtime timer state. */
    @Volatile
    var timer: IntervalTimer = IntervalTimer(interval = interval)

    /** The timestamp (ms) when the start threshold was crossed, if any. */
    @Volatile
    var startTimestampMillis: Long? = null

    /** The timestamp (ms) when the target threshold was crossed, if any. */
    @Volatile
    var targetTimestampMillis: Long? = null

    /** True when this interval was aborted by a premature stop during the current attempt. */
    @Volatile
    var wasAborted: Boolean = false

    /** The interval's configured start and target speeds. */
    val startSpeedKmh: Double = interval.startSpeed
    val targetSpeedKmh: Double = interval.targetSpeed

    /**
     * The configured motion start threshold (km/h) used for intervals that begin from standstill.
     *
     * It mirrors the measurement-start sensitivity from the settings screen and is updated by
     * the engine at runtime.
     */
    @Volatile
    var motionStartThresholdKmh: Double = Constants.MOTION_START_THRESHOLD_KMH

    /**
     * Effective start threshold. Intervals that begin from standstill only start once the
     * vehicle is genuinely moving ([motionStartThresholdKmh]).
     */
    val effectiveStartSpeedKmh: Double
        get() = if (interval.isFromStandstill) motionStartThresholdKmh else interval.startSpeed

    /**
     * Speed below which a running standstill interval is considered stopped.
     *
     * It is the lower of the fixed stationary threshold and the configured motion threshold
     * minus the hysteresis gap, so a lowered sensitivity never starts an interval that would be
     * aborted again immediately.
     */
    val standstillAbortSpeedKmh: Double
        get() = minOf(
            Constants.STATIONARY_SPEED_THRESHOLD_KMH,
            motionStartThresholdKmh - Constants.START_SENSITIVITY_STOP_GAP_KMH,
        ).coerceAtLeast(0.0)

    /**
     * Speed below which a running interval is considered aborted.
     * A small margin prevents ordinary speed noise around the start threshold from resetting
     * the timer while the car is still accelerating normally.
     */
    val decelerationAbortSpeedKmh: Double
        get() = if (interval.isFromStandstill) {
            standstillAbortSpeedKmh
        } else {
            maxOf(
                Constants.STATIONARY_SPEED_THRESHOLD_KMH,
                interval.startSpeed - Constants.DECELERATION_ABORT_MARGIN_KMH,
            )
        }

    /** True when the start threshold has been crossed and timing is in progress. */
    val isRunning: Boolean
        get() = status == IntervalStatus.Running

    /** The elapsed milliseconds from start to now (or to target if completed). */
    val elapsedAtNow: Long
        get() = timer.elapsedMillis

    /** Update the tracker with a new speed value (convenient wrapper for engine). */
    @Synchronized
    fun update(speed: Double) {
        val nowMillis = System.currentTimeMillis()
        processSample(FusedSpeedSample(timestampMillis = nowMillis, speedKmh = speed))
    }

    /** Process a new fused speed sample and update the interval state. */
    @Synchronized
    fun processSample(sample: FusedSpeedSample): IntervalTimer {
        val speed = sample.speedKmh
        val nowMillis = sample.timestampMillis

        when (status) {
            IntervalStatus.Idle -> {
                if (!sample.isVehicleStationary) {
                    startIfCrossing(speed, nowMillis)
                }
            }
            IntervalStatus.Running -> runningIfCrossing(
                speed = speed,
                nowMillis = nowMillis,
                isVehicleStationary = sample.isVehicleStationary,
            )
            IntervalStatus.Completed -> {
                // The interval reached its goal: keep the measured time on screen until
                // the user presses reset. A stationary vehicle does not auto-reset a
                // completed interval.
            }
            IntervalStatus.Aborted -> {
                if (sample.isVehicleStationary ||
                    speed <= Constants.STATIONARY_SPEED_THRESHOLD_KMH
                ) {
                    resetIfStationary()
                }
            }
        }

        // Keep the displayed timer advancing while the interval is running.
        if (status == IntervalStatus.Running) {
            val startedAt = timer.startTimestampMillis
            if (startedAt != null) {
                timer = timer.copy(elapsedMillis = (nowMillis - startedAt).coerceAtLeast(0L))
            }
        }

        // After status change, recompute the timer.
        timer = timer.copy(status = status)
        return timer
    }

    /** Idle → Running when speed crosses the effective start threshold upward. */
    private fun startIfCrossing(speed: Double, nowMillis: Long): IntervalStatus {
        if (speed >= effectiveStartSpeedKmh) {
            // First crossing from stationary starts the timer immediately.
            status = IntervalStatus.Running
            wasAborted = false
            startTimestampMillis = nowMillis
            targetTimestampMillis = null
            timer = timer.copy(
                status = IntervalStatus.Running,
                startTimestampMillis = nowMillis,
                stopTimestampMillis = null,
                elapsedMillis = 0L,
            )
            return IntervalStatus.Running
        }
        return IntervalStatus.Idle
    }

    /** Running → Completed when target speed is crossed upward. */
    private fun runningIfCrossing(
        speed: Double,
        nowMillis: Long,
        isVehicleStationary: Boolean,
    ): IntervalStatus {
        // A confirmed stop always aborts the attempt, even if a stale speed value is still high.
        if (isVehicleStationary || speed <= decelerationAbortSpeedKmh) {
            abort()
            status = IntervalStatus.Idle
            return IntervalStatus.Idle
        }

        // The vehicle decelerated significantly below this interval's start speed. Abort and
        // re-arm it so the next run starts from a clean state.
        if (speed <= decelerationAbortSpeedKmh) {
            abort()
            status = IntervalStatus.Idle
            return IntervalStatus.Idle
        }

        // Target crossed upward.
        if (speed >= targetSpeedKmh) {
            val elapsed = nowMillis - (timer.startTimestampMillis ?: nowMillis)
            targetTimestampMillis = nowMillis
            timer = timer.copy(
                status = IntervalStatus.Completed,
                startTimestampMillis = timer.startTimestampMillis ?: nowMillis,
                stopTimestampMillis = nowMillis,
                elapsedMillis = elapsed.coerceAtLeast(0L),
            )
            status = IntervalStatus.Completed
            return IntervalStatus.Completed
        }

        // Still running.
        return IntervalStatus.Running
    }

    /** Aborted → Idle when the vehicle is confirmed stationary. Completed intervals keep
     *  their measured time until the user resets manually. */
    private fun resetIfStationary() {
        // A completed interval is re-armed for the next run but is not "aborted".
        abort(markAborted = status == IntervalStatus.Running)
        status = IntervalStatus.Idle
    }

    /** Abort the current attempt: zero the timer, clear timestamps, and re-arm the interval. */
    private fun abort(markAborted: Boolean = true) {
        if (markAborted) wasAborted = true
        startTimestampMillis = null
        targetTimestampMillis = null
        timer = IntervalTimer(interval = interval)
    }

    /** Reset the tracker to idle state (convenient for engine manual reset). */
    fun reset() {
        status = IntervalStatus.Idle
        timer = IntervalTimer(interval = interval)
        startTimestampMillis = null
        targetTimestampMillis = null
        wasAborted = false
    }
}
