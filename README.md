# High-Precision Car Acceleration Measurement App

An advanced Android application built with Jetpack Compose that provides high-precision automotive acceleration timing (millisecond accuracy, `mm:ss.SSS`) by fusing high-frequency IMU sensor data (Accelerometer and Rotation Vector at 50–100 Hz) with GPS speed and location updates.

---

## Key Features

- **Sensor Fusion Engine**: Combines high-frequency IMU data with GPS to eliminate GPS lag and low update frequency (1–5 Hz), achieving sub-sample millisecond interpolation for precise performance timings.
- **Arbitrary Phone Orientation**: Dynamic gravity vector compensation via Rotation Matrix calculations allows the device to be mounted or placed in any orientation.
- **Customizable Speed Intervals**: Measure standard performance metrics such as 0–100 km/h, 60–100 km/h, 100–200 km/h, or custom speed ranges.
- **Automated Test Lifecycle**: Automatic motion detection, rolling start triggers, split-second interval tracking, and auto-reset on premature stopping.
- **Test History & Persistence**: Saves completed test runs using Room Database with historical analytics and custom preferences stored via Jetpack DataStore.
- **Modern Android Architecture**: Built using Kotlin Coroutines, Jetpack Compose, MVVM architecture, and Unidirectional Data Flow (UDF).

---

## Tech Stack

- **Language**: Kotlin 1.9+
- **UI Framework**: Jetpack Compose (Material 3)
- **Architecture**: MVVM + Clean Architecture / UDF
- **Concurrency**: Kotlin Coroutines & `Flow`
- **Persistence**: Room Database & Jetpack DataStore
- **Sensors**: Android Sensor Framework (Linear Accelerometer, Rotation Vector) & Location API

---

## Project Structure

- `app/src/main/java/com/acceltest/`
  - `core/` - Math, time abstraction, interpolation, and constants
  - `data/` - Sensor fusion, location data sources, local database (Room), and repositories
  - `domain/` - Business logic, acceleration test engine, interval tracker, and use cases
  - `ui/` - Jetpack Compose screens, viewmodels, and theme
- `DESIGN.md` - Complete architecture and sensor fusion mathematics specification
- `IMPLEMENTATION_PLAN.md` - Step-by-step implementation plan and test status

---

## Building and Running

1. Open the project in **Android Studio** (Koala or newer recommended).
2. Connect an Android device with location services enabled.
3. Build and deploy the `:app` module using Gradle:
   ```bash
   ./gradlew assembleDebug
   ```
