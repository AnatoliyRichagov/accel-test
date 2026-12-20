package com.example.acceltest.core

/**
 * Central place for tunable thresholds: motion start/stop speeds, acceleration noise floor,
 * sensor rates, and GPS accuracy limits.
 */
object Constants {

    // --- Units and gravity ----------------------------------------------------
    const val DEFAULT_GRAVITY = 9.80665f
    const val MS_TO_KMH = 3.6f
    const val KMH_TO_MS = 1f / 3.6f

    // --- Motion thresholds ----------------------------------------------------
    /** Below this speed the vehicle counts as stationary. */
    const val STATIONARY_SPEED_THRESHOLD_KMH = 1.0

    /** Default speed above which the vehicle counts as moving and a measurement may start. */
    const val MOTION_START_THRESHOLD_KMH = 1.5

    /** Lowest configurable measurement-start threshold (most sensitive setting). */
    const val MIN_START_SENSITIVITY_KMH = 0.5

    /** Highest configurable measurement-start threshold (least sensitive setting). */
    const val MAX_START_SENSITIVITY_KMH = 5.0

    /** Step size of the measurement-start sensitivity slider (km/h). */
    const val START_SENSITIVITY_STEP_KMH = 0.25

    /**
     * Minimum gap between the configured measurement-start threshold and the speed below which
     * a standstill interval is considered stopped (km/h).
     *
     * The gap keeps a lowered sensitivity from starting an interval that would be aborted
     * immediately by the stop threshold.
     */
    const val START_SENSITIVITY_STOP_GAP_KMH = 0.25

    // --- Orientation / gravity compensation -----------------------------------
    /** Time constant of the low-pass gravity estimator (seconds). */
    const val GRAVITY_TIME_CONSTANT_SEC = 0.5

    /** Minimum horizontal acceleration (m/s^2) required to infer the travel direction. */
    const val MIN_FORWARD_ACCEL_MPS2 = 0.8f

    /** Minimum speed (km/h) at which the GNSS course over ground is trusted for heading. */
    const val GPS_HEADING_MIN_SPEED_KMH = 2.0

    /** Blend factor used when smoothing the inferred forward direction. */
    const val FORWARD_DIRECTION_SMOOTHING = 0.25f

    /** Upper speed bound (km/h) for which the travel direction may be inferred from the IMU. */
    const val FORWARD_INFERENCE_MAX_SPEED_KMH = 15.0

    /**
     * Horizontal acceleration at or below this value is treated as accelerometer noise.
     * Without this deadband, a small static bias is integrated forever and eventually starts
     * a standstill timer even though the phone has not moved.
     */
    const val ACCELERATION_DEADBAND_MPS2 = 0.12

    /** Maximum horizontal residual captured as a static accelerometer bias (m/s²). */
    const val HORIZONTAL_BIAS_INITIAL_CAPTURE_THRESHOLD_MPS2 = 0.15

    /** Maximum corrected horizontal residual learned as accelerometer bias (m/s²). */
    const val HORIZONTAL_BIAS_CAPTURE_THRESHOLD_MPS2 = 0.10

    /** Time constant used to adapt the horizontal accelerometer-bias estimate (seconds). */
    const val HORIZONTAL_BIAS_TIME_CONSTANT_SEC = 1.5

    /** Maximum vertical error from gravity for a sample to be eligible for bias learning. */
    const val REST_VERTICAL_TOLERANCE_MPS2 = 0.75

    /** Horizontal acceleration at or below this value is considered quiet (m/s²). */
    const val REST_ACCELERATION_THRESHOLD_MPS2 = 0.15

    /** Time the IMU must remain quiet before the vehicle is classified as stationary (ms). */
    const val REST_CONFIRMATION_MS = 500L

    /**
     * Maximum estimated speed that may be reset to zero after the IMU confirms rest.
     * A higher value is preserved when no GNSS fix is available, avoiding a false reset
     * while the car is cruising at constant speed.
     */
    const val REST_RESET_MAX_SPEED_KMH = 5.0

    /** Age after which a GNSS speed sample is no longer trusted as a current speed (ms). */
    const val GPS_STALE_AFTER_MS = 3_000L

    /**
     * How far below an in-gear interval's start speed the vehicle must decelerate before the
     * incomplete interval is aborted and re-armed (km/h).
     */
    const val DECELERATION_ABORT_MARGIN_KMH = 3.0

    // --- Velocity fusion filter ----------------------------------------------
    /** Standard deviation of the accelerometer noise used by the fusion filter (m/s^2). */
    const val ACCEL_NOISE_STD_MPS2 = 0.35

    /** Process noise of the velocity state ((m/s)^2 per second). */
    const val VELOCITY_PROCESS_NOISE = 0.05

    /** Initial variance of the velocity estimate ((m/s)^2). */
    const val INITIAL_VELOCITY_VARIANCE = 4.0

    /** Divisor converting the GNSS position accuracy (m) into a speed uncertainty (m/s). */
    const val GPS_ACCURACY_TO_SPEED_STD = 0.1

    /** Lower bound for the GNSS speed uncertainty (m/s). */
    const val MIN_GPS_SPEED_STD_MPS = 0.2

    /** Upper bound for the GNSS speed uncertainty (m/s). */
    const val MAX_GPS_SPEED_STD_MPS = 5.0

    /** Largest time gap between two IMU samples that is still integrated (seconds). */
    const val MAX_IMU_DT_SEC = 0.5

    /** Speed change (km/h) below which a GNSS speed trend is considered noise. */
    const val GPS_SPEED_TREND_EPSILON_KMH = 0.2

    // --- Sensor / location sampling ------------------------------------------
    /** Requested location update interval (milliseconds). */
    const val LOCATION_UPDATE_INTERVAL_MS = 500L

    /** Fastest requested location update interval (milliseconds). */
    const val LOCATION_FASTEST_INTERVAL_MS = 250L
}
