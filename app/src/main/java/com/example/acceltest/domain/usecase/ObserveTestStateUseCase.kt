package com.example.acceltest.domain.usecase

import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.model.TestRunState
import kotlinx.coroutines.flow.Flow

/**
 * Exposes the engine [TestRunState] as a Flow for the main screen.
 *
 * The engine keeps the state in a `StateFlow`, so late subscribers immediately receive the
 * current lifecycle state and every subsequent transition.
 */
class ObserveTestStateUseCase(
    private val engine: AccelerationTestEngine,
) {
    operator fun invoke(): Flow<TestRunState> = engine.state
}
