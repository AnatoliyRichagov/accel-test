package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.engine.AccelerationTestEngine

/** Resets all timers and returns the engine to the stationary state. */
class ResetTestUseCase(
    private val engine: AccelerationTestEngine,
) {
    operator fun invoke() {
        engine.reset()
    }
}