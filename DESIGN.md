# Architecture & Design Specification: High-Precision Car Acceleration Measurement App

## 1. Executive Overview

This document specifies the technical architecture, sensor fusion algorithms, UI/UX design, data persistence, and implementation plan for an Android application designed to measure automotive acceleration performance across customizable speed ranges (e.g., 0–30 km/h, 0–60 km/h, 0–100 km/h, 60–100 km/h, 100–200 km/h).

### Core Problem & Solution
Standard smartphone GPS receivers update at a low frequency (typically 1 Hz to 5 Hz with variable latency). Relying solely on raw GPS readouts produces imprecise acceleration timings (errors up to 0.5–1.0 seconds).
To achieve high-precision timings down to milliseconds (`mm:ss.SSS`), the app fuses high-frequency IMU sensor data (Accelerometer + Rotation Vector at 50–100 Hz) with GPS speed and location updates using sensor fusion algorithms, dynamic gravity vector compensation (allowing arbitrary phone orientation), and continuous sub-sample temporal interpolation.

---

## 2. Technical Architecture & Stack

### Target Platform & Libraries
- **Language**: Kotlin 1.9+
- **Min SDK**: API 24 (Android 7.0) / **Target SDK**: API 34 (Android 14)
- **UI Framework**: Jetpack Compose (Modern, text-based UI)
- **Architecture Pattern**: MVVM + Clean Architecture / Unidirectional Data Flow (UDF)
- **Asynchronous Execution**: Kotlin Coroutines & `Flow` for continuous sensor streams
- **Persistence**: Room Database (for test run history) & Jetpack DataStore (for custom interval configuration)
- **Location Services**: FusedLocationProviderClient / LocationManager API

### System Architecture Diagram

```
[ Hardware Sensors ]
  ├── GPS / GNSS Location (1 Hz - 5 Hz)
  └── Linear Accelerometer & Rotation Vector (50 Hz - 100 Hz)
           │
           ▼
[ Dynamic Orientation & Gravity Extraction ]
  ├── Device Rotation Matrix R (Rotation Vector)
  ├── Gravity Vector Identification & Removal
  └── Longitudinal Vehicle Acceleration Extraction
           │
           ▼
[ Sensor Fusion Engine ]
  ├── Fused Velocity Estimator (GPS Drift Correction + Accel Integration)
  └── Speed Threshold Interpolator (Millisecond Timestamps)
           │
           ▼
[ Acceleration Test State Engine ]
  ├── Motion & Rolling-Start Detector
  ├── Multi-Interval Timers (0-X, X-Y km/h)
  ├── Auto-Reset & Stop Detector
  └── Room DB History Logger
           │
           ▼
[ Jetpack Compose Text-Based UI ]
```

---

## 3. Detailed Sensor Fusion & Mathematics Strategy

### 3.1 Dynamic Phone Orientation & Gravity Removal ("Any Orientation" Support)
Because the phone may be placed in any orientation (lying flat, mounted angled, on passenger seat, etc.), static axis assumptions ($a_z = \text{gravity}$) cannot be used.

1. **Rotation Matrix Computation**:
   Continuously query `Sensor.TYPE_ROTATION_VECTOR` (or combine `Sensor.TYPE_ACCELEROMETER` + `Sensor.TYPE_MAGNETIC_FIELD`) to compute the device-to-world rotation matrix $R$:
   $$\mathbf{a}_{world} = R \cdot \mathbf{a}_{device} - \begin{bmatrix} 0 \\ 0 \\ g \end{bmatrix}$$

2. **Vehicle Forward Vector Alignment**:
   - When the car begins accelerating forward, determine the principal direction of acceleration in the horizontal world plane.
   - Project world-frame horizontal acceleration vectors onto the vehicle's forward travel vector $\mathbf{u}_{forward}$:
     $$a_{long}(t) = \mathbf{a}_{world\_horizontal} \cdot \mathbf{u}_{forward}$$
   - This isolates pure longitudinal forward vehicle acceleration while ignoring side-to-side cornering and vertical road bumps.

### 3.2 Sensor Fusion Model (Extended Kalman Filter / Complementary Filter)
- **Prediction Step (IMU @ 50 Hz - 100 Hz)**:
  $$v_{est}(t_k) = v_{est}(t_{k-1}) + a_{long}(t_k) \cdot \Delta t$$
- **Correction Step (GPS @ 1 Hz - 5 Hz)**:
  When a GPS velocity update $v_{gps}$ arrives with accuracy estimate $\sigma_{gps}$:
  $$\text{Innovation } y = v_{gps} - v_{est}(t_{gps})$$
  $$v_{fused} = v_{est} + K \cdot y$$
  where $K$ is calculated dynamically based on accelerometer variance and GPS signal quality metrics.

### 3.3 Sub-Sample Millisecond Speed Threshold Interpolation
To determine the exact millisecond timestamp when vehicle speed crosses start threshold $V_{start}$ or target threshold $V_{target}$ between discrete sample points $(t_a, v_a)$ and $(t_b, v_b)$ with $v_a < V_{target} \le v_b$:
$$t_{exact} = t_a + (t_b - t_a) \times \frac{V_{target} - v_a}{v_b - v_a}$$

This guarantees millisecond precision (`mm:ss.SSS`) irrespective of GPS update frequency.

---

## 4. Acceleration Test Lifecycle & Dynamic Interval Support

### 4.1 Interval Types
1. **From Stationary (0 to $X$ km/h)**:
   - Starts timer when motion/acceleration is detected from stationary speed ($< 1.0 \text{ km/h}$).
   - Stops when target speed $X$ is reached.
2. **In-Gear Acceleration ($X$ to $Y$ km/h)**:
   - Example: 60–100 km/h or 100–200 km/h.
   - Start timestamp $T_{start}$ is registered when fused speed reaches $X$ km/h.
   - Stop timestamp $T_{end}$ is registered when fused speed reaches $Y$ km/h.
   - Result interval time = $T_{end} - T_{start}$.

### 4.2 State Machine & Auto-Reset

```
      +-------------------------------------------------------------+
      |                                                             |
      v                                                             |
┌───────────┐    Accel / Speed > 1.5 km/h             ┌───────────┐ | Auto-Reset / Car Stops
│ STATIONARY│ ──────────────────────────────────────> │ TEST RUN  │ | (Speed drops before reaching target)
└───────────┘                                         └─────┬─────┘ |
      ^                                                     │       |
      │                   All Active Targets Reached /      │       |
      │                   Manual Reset / Full Stop          │       |
      └─────────────────────────────────────────────────────┴───────+
```

- **Auto-Reset Condition**:
  If the car stops or decelerates significantly below the start speed of an interval before reaching its target speed (e.g. car slows down back to 0 km/h without reaching 100 km/h), the affected interval timer auto-resets to `00:00.000`. An interval that already reached its target speed keeps its measured time on screen until the user taps **RESET**; a vehicle stop does not reset a completed interval.
- **Manual Reset**:
  Tapping the **RESET** button immediately resets all interval timers to `00:00.000` and prepares for the next run.
- **Run Persistence**:
  Upon successful completion of a set of intervals during a run, the run parameters and completed times are automatically saved to the local Room database history log.

### 4.3 Engine Rules (IMPLEMENTATION_PLAN.md Step 5)

The `AccelerationTestEngine` is the single owner of the test lifecycle. Its rules are:

1. **Motion Gating**:
   - The engine owns one `MotionDetector`; its hysteresis decides "stationary" vs. "moving" once for every interval.
   - An interval that starts from standstill (`0 → X`) only arms once the vehicle exceeds the motion threshold (1.5 km/h by default), so GPS noise at 0 km/h can never start a timer.
   - The motion threshold is the **measurement-start sensitivity** configured in the settings screen (0.5–5.0 km/h). It is persisted in DataStore and applied to the engine at runtime, so lowering it starts the measurement earlier and raising it requires more speed before the timer is armed.
   - An in-gear interval (`X → Y`) arms when the fused speed crosses `X`.

2. **Live Timer**:
   - While an interval is running, the elapsed time is recomputed on every fused sample, so the UI shows a continuously advancing `mm:ss.SSS` value instead of a frozen `00:00.000`.
   - The timer is zeroed and the interval is re-armed when the vehicle stops before the target is reached, allowing the same interval to be retried.
   - Rest is confirmed from sustained quiet IMU acceleration and does not require a GNSS fix. The explicit stationary signal remains authoritative even if a stale speed value is still non-zero.
   - An in-gear interval is also aborted when the vehicle decelerates significantly below its configured start speed.

3. **Lifecycle States**:
   - `STATIONARY`: no interval is running and the vehicle is stopped.
   - `TEST RUN` (`TestRunState.Running`): at least one interval is timing.
   - `FINISHED` (`TestRunState.Finished`): a run was completed and is emitted **exactly once** per attempt. It carries the measured time of every completed interval and the top speed observed during the attempt.
   - Returning to `STATIONARY` re-arms the intervals that did not reach their target; completed intervals keep their timers until the user taps **RESET**, which clears every interval and returns the engine to `STATIONARY`. The last completed run stays available in `lastRun`.

4. **Top Speed**:
   - The engine tracks the maximum fused speed since the last reset and stores it in `TestRun.topSpeedReached`; it is shown in the history log.

5. **Interval Configuration**:
   - The engine owns the interval trackers, so the persisted interval list is mirrored into the engine (`setIntervals`) whenever it changes. Adding, deleting or replacing an interval updates the armed trackers immediately, and intervals that remain configured keep their live timer state.

---

## 5. UI & UX Specifications (Text-Based & Minimalist)

### 5.1 Main Screen Wireframe

```
+----------------------------------------------------+
|  ☰  ACCELERATION TESTER                       ↻    |
+----------------------------------------------------+
|  0 - 30 km/h                    00:02.145   X     |
|  --------------------------------------------------|
|  0 - 60 km/h                    00:04.890   X     |
|  --------------------------------------------------|
|  0 - 100 km/h                   00:09.312   X     |
|  --------------------------------------------------|
|  60 - 100 km/h                  00:04.422   X     |
|                                                    |
|                  [ + ADD INTERVAL ]                |
|                                                    |
|  -------------------------------------------------- |
| GPS: 3D Fix (High Acc) | Sat: 14 | Acc: ±1.1m       |
+----------------------------------------------------+
```

### 5.2 UI Principles & Features

1. **Text-Based High-Contrast Design**:
   - Light background (`#FFFFFF`) with a dark, high-contrast text palette.
   - App title and interval labels are **black** (`#000000`); the burger menu button and body
     text are **dark grey** (`#212121`).
   - Timer numbers (`mm:ss.SSS`) use a dark green accent (`#007A33`) in a monospace font so the
     digits do not jitter while they update.
   - Clean text list layout suitable for high visibility while driving.

2. **Typography Balance**:
   - Interval label text slightly larger than timer text (22 sp vs. 20 sp) for visual hierarchy.
   - Timer text slightly smaller than label but still highly legible in `mm:ss.SSS` monospace.
   - Both label and timer on the same horizontal row with generous spacing.

3. **Interval Management (`+` Add / `X` Delete)**:
   - `+` Button opens a modal dialog to add target intervals:
     - Start speed and target speed are always shown; a standstill interval is entered with `0` as the start speed.
     - Input speed values in km/h (decimals are supported).
   - `X` Button next to each interval deletes it from the active screen.
   - A thin horizontal separator line is drawn **between** consecutive interval rows.

4. **Reset Button**:
   - Counterclockwise circular arrow icon (↻) placed on the same level as the title, at the top-right corner.
   - Compact icon button instead of a full-width text button.

5. **Menu Access (History & Settings)**:
   - Accessible via a hamburger (☰) menu icon at the top-left corner next to the title.
   - Clicking the hamburger opens a menu with two entries: **History** and **Settings**.
   - The history log lists timestamped past runs with recorded times for each interval.
   - The settings screen configures the measurement-start sensitivity.
   - Both secondary screens are left with the on-screen back action **and** the system back
     button, which returns to the test screen instead of closing the app.

6. **Settings Screen**:
   - Reached from the hamburger menu; a back action returns to the test screen.
   - Contains a slider for the **measurement-start sensitivity** (0.5–5.0 km/h, 1.5 km/h by default) with a plain-text explanation: lower values react sooner, higher values require more speed before the measurement starts.
   - The value is persisted in DataStore and applied to the engine immediately, including while a measurement is running.

7. **Add Interval Button**:
   - Full-width primary button below the interval list (unchanged from previous design).

8. **GPS Connection Status Bar (Bottom)**:
   - Text display showing live status: `GPS Status: [Fix Type] | Satellites: [Count] | Accuracy: [±X.X m]`.
   - The satellite count comes from the platform GNSS status callbacks: satellites used in the current fix, or the satellites in view while no fix is available.

9. **No Audio**:
   - Quiet text-only operation as requested (no audio beeps).

---

## 6. Database & Persistence Architecture

### 6.1 Room Database Schema (`acceleration_history`)

#### Table: `test_runs`
- `id`: Long (Primary Key, AutoGen)
- `timestamp`: Long (Epoch millis)
- `topSpeedReached`: Double (km/h)

#### Table: `test_interval_results`
- `id`: Long (Primary Key, AutoGen)
- `runId`: Long (Foreign Key -> `test_runs.id`)
- `startSpeed`: Double (km/h, e.g. 0.0 or 60.0)
- `targetSpeed`: Double (km/h, e.g. 100.0)
- `timeMillis`: Long (Elapsed duration in ms)

### 6.2 DataStore Schema (`user_preferences`)
- Saved active intervals list (JSON string or protobuf array of `Interval(startSpeed, targetSpeed)`).
- Measurement-start sensitivity in km/h (`measurement_start_sensitivity_kmh`), default 1.5 km/h.

---

## 7. Implementation Roadmap for Subsequent Agents

### Phase 1: Core Foundation & Data Models
- Setup Gradle dependencies (Jetpack Compose, Room, DataStore, Coroutines, Location Services).
- Create domain data structures (`SpeedInterval`, `TestResult`, `SensorReading`, `GPSFixStatus`).

### Phase 2: Orientation-Aware Sensor Fusion Service
- Implement dynamic rotation matrix alignment to extract forward longitudinal acceleration regardless of phone orientation.
- Implement complementary / Kalman filter combining IMU readings with `FusedLocationProviderClient` GPS updates.
- Write unit tests for timestamp threshold interpolation.

### Phase 3: Test Engine & State Management
- Implement state machine handling multi-interval timers (0-X and X-Y km/h).
- Handle start trigger, threshold crossing, auto-reset on deceleration/stop, and manual reset.
- Save run results to Room database on completion.

### Phase 4: Jetpack Compose Minimalist UI
- Build main screen with dynamic interval text rows, timer display in `mm:ss.SSS`, `+` add dialog, `X` remove action, reset button, and status bar.
- Build history log screen.

---

## 8. Summary of Technical Requirements Compliance

| Requirement | Design Specification |
|---|---|
| Sensor Fusion | Fusion of 50-100Hz Accelerometer/Rotation Vector with 1-5Hz GPS |
| Arbitrary Phone Position | Rotation matrix projection onto vehicle motion vector |
| Millisecond Accuracy | Linear sub-sample interpolation at target speed crossing |
| Minimalist UI | Text-focused Jetpack Compose interface with high-contrast light styling |
| Dynamic Testing Intervals | Custom start/target km/h range creation (+) and deletion (X) |
| Auto-Reset | Resets incomplete interval timers when vehicle comes to a stop |
| Manual Reset | Immediate reset button for timers & state |
| GPS Status | Bottom text bar displaying fix status, accuracy, and live satellite stats |
| Menu | Hamburger menu with the History log and the Settings screen |
| Start Sensitivity | Configurable measurement-start threshold (0.5–5.0 km/h) persisted in DataStore |
| Data Persistence | Saved run history in Room DB + Saved intervals and settings in DataStore |
