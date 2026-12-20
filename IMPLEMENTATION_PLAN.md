# Implementation & Code Generation Plan

This document outlines the step-by-step code generation and testing plan for the High-Precision Car Acceleration Measurement Android App. Each step builds incrementally upon the previous layers, ensuring that core algorithms and UI components are thoroughly verified before moving forward.

---

## Step 1: Core Utilities, Math, and Time Abstraction
**Focus**: Pure Kotlin math, time, and formatting.
- **Files**:
  - `core/Constants.kt`
  - `core/time/TimeSource.kt`
  - `core/time/DurationFormatter.kt`
  - `core/math/Vector3.kt`
  - `core/math/Rotation.kt`
  - `core/math/Interpolation.kt`
- **Testing Plan**:
  - Write unit test `InterpolationTest.kt` to verify exact sub-sample millisecond threshold crossing calculations.
  - Test duration formatter with various millisecond inputs (`00:00.000` to `05:23.891`).

---

## Step 2: Domain Models & Repository Contracts
**Focus**: Data structures and repository interfaces defining the app's domain logic.
- **Files**:
  - `domain/model/*` (SpeedInterval, IntervalStatus, IntervalTimer, TestRunState, GpsFix, SensorSample, FusedSpeedSample, TestRun, IntervalResult)
  - `domain/repository/*` (SensorRepository, SettingsRepository, TestHistoryRepository)
- **Testing Plan**:
  - Compile-time verification and data model integrity checks.

---

## Step 3: Sensor Fusion & Orientation Pipeline (Data Layer)
**Focus**: Orientation compensation, gravity removal for arbitrary phone mounting, IMU + GPS fusion, and threshold interpolation.
- **Files**:
  - `data/sensor/orientation/OrientationTracker.kt`
  - `data/sensor/orientation/GravityCompensator.kt`
  - `data/sensor/fusion/VelocityFusionFilter.kt`
  - `data/sensor/fusion/ThresholdInterpolator.kt`
  - `data/sensor/fusion/FusedSpeedEstimator.kt`
  - `data/sensor/AndroidSensorDataSource.kt`
  - `data/sensor/AndroidLocationDataSource.kt`
  - `data/sensor/SensorRepositoryImpl.kt`
- **Testing Plan**:
  - Write unit test `VelocityFusionFilterTest.kt` simulating synthetic noisy accelerometer data and GPS updates to verify velocity estimation accuracy and noise rejection.

---

## Step 4: Local Persistence & Database (Room + DataStore)
**Focus**: Storing completed test runs and persisting user-defined speed intervals.
- **Files**:
  - `data/local/db/entity/*` & `dao/*` & `AccelTestDatabase.kt`
  - `data/local/datastore/IntervalPreferences.kt` & `IntervalSerializer.kt`
  - `data/local/TestHistoryRepositoryImpl.kt`
  - `data/local/SettingsRepositoryImpl.kt`
  - `data/mapper/Mappers.kt`
- **Testing Plan**:
  - Local database insert/query tests and DataStore preference persistence validation.

---

## Step 5: Acceleration Test Engine & Use Cases
**Focus**: State machine managing stationary status, motion detection, multi-interval timers, auto-reset on stop, and use cases.
- **Files**:
  - `domain/engine/MotionDetector.kt`
  - `domain/engine/IntervalTracker.kt`
  - `domain/engine/AccelerationTestEngine.kt`
  - `domain/usecase/*` (ObserveTestState, ObserveIntervals, AddInterval, DeleteInterval, ResetTest, SaveTestRun, ObserveHistory)
- **Testing Plan**:
  - Write unit test `IntervalTrackerTest.kt` verifying start trigger, target speed completion, and auto-reset when vehicle stops prematurely.

### Status: COMPLETE

**Implementation notes**
- `MotionDetector` is owned by the engine, so the stationary/moving decision is made once per sample with hysteresis for all intervals at the same time.
- `IntervalTracker` gates standstill intervals on the motion threshold (1.5 km/h), refreshes the elapsed time on every sample while running, records the target timestamp, and zeroes + re-arms the timer on an early stop. A completed interval keeps its measured time when the vehicle stops; only the manual reset button clears it.
- Interval rows on the main screen are displayed slowest first (ascending start speed, then target speed).
- `AccelerationTestEngine` mirrors the persisted interval list into its trackers (`setIntervals`), tracks the top speed, emits `Running`/`Finished`/`Stationary` through a `StateFlow`, and finalizes a run exactly once per attempt.
- `ObserveTestStateUseCase` exposes the engine state as a `Flow`; `SyncIntervalsUseCase` keeps the engine's tracker set aligned with the persisted settings.
- `AddIntervalUseCase` returns an `AddIntervalResult` (rejects duplicates and invalid ranges) and `DeleteIntervalUseCase` addresses intervals by label.
- `AppContainer` (`di/AppContainer.kt`) holds the engine and the repositories as process-wide singletons, so the live timers survive recompositions.

**Tests added**
  - `IntervalTrackerTest.kt`: start trigger, target completion, auto-reset on premature stop, motion gating, live elapsed, timestamp bookkeeping, re-arm after reset.
  - `AccelerationTestEngineTest.kt`: interval arming, stationary/running/finished transitions, live timer, top speed, single finalization, auto-reset, manual reset, interval add/remove/replace, motion status.
  - `UseCasesTest.kt`: add/delete/sync/reset/save/observe behaviour for all seven use cases.

**Verification**: `./gradlew :app:testDebugUnitTest` → 72 tests, 0 failures.

---

## Step 6: Dependency Injection & Application Wiring
**Focus**: Wire up singletons, repositories, use cases, and the application class.
- **Files**:
  - `AccelTestApplication.kt`
  - `di/AppModule.kt`
  - `di/SensorModule.kt`
  - `di/DataModule.kt`
  - `di/DomainModule.kt`
- **Testing Plan**:
  - Build verification (`./gradlew assembleDebug`) to ensure all dependencies resolve correctly.

---

## Step 7: Jetpack Compose UI & Navigation
**Focus**: Text-based high-contrast UI, interval rows, timers, add/delete dialogs, reset button, GPS status bar, and history screen.
- **Files**:
  - `ui/theme/*` (Color, Theme, Type)
  - `ui/navigation/*` (Destinations, AccelTestNavHost)
  - `ui/main/components/*` (IntervalRow, TimerText, AddIntervalDialog, GpsStatusBar, ResetButton)
  - `ui/main/MainUiState.kt` & `MainViewModel.kt` & `MainScreen.kt`
  - `ui/history/*` (HistoryUiState, HistoryViewModel, HistoryScreen)
  - `MainActivity.kt`
- **Testing Plan**:
  - Compose instrumentation test `MainScreenTest.kt` verifying UI rendering, timer displays, and interaction flows.

### Status: COMPLETE

**Implementation notes**
- `AddIntervalDialog` is a modal Material 3 dialog with mode-aware fields: `0 -> X` requires only a target, while `X -> Y` requires start and target values.
- Numeric fields support decimals, reject blank/malformed values explicitly, and preserve decimal speed labels in DataStore and the UI.
- Compose instrumentation coverage verifies standalone mode, in-gear mode, decimal entry, and validation feedback.

---

## Step 8: Final Integration & Verification
**Focus**: End-to-end build, linting, and running all unit and instrumentation tests.
- **Commands**:
  - `./gradlew test` (Run all unit tests)
  - `./gradlew assembleDebug` (Build APK)

### Status: COMPLETE

**Verification record (2026-11-26)**
- `./gradlew :app:testDebugUnitTest` → 95 tests, 0 failures.
- `./gradlew test lintDebug` → successful, 0 lint errors.
- `./gradlew :app:connectedDebugAndroidTest` → 7 tests, 0 failures on the connected Android 16 device.
- `./gradlew :app:assembleDebug` → successful; APK installed and smoke-tested.
- A 30-second stationary device check confirmed that all timers remain at `00:00.000`.
