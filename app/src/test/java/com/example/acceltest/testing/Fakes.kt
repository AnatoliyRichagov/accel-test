package com.example.acceltest.testing

import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.IntervalResult
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.repository.SettingsRepository
import com.example.acceltest.domain.repository.TestHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [SettingsRepository] used by the use case tests.
 */
class FakeSettingsRepository(
    initialIntervals: List<SpeedInterval> = emptyList(),
    initialStartSensitivityKmh: Double = Constants.MOTION_START_THRESHOLD_KMH,
) : SettingsRepository {

    private val state = MutableStateFlow(initialIntervals)
    private val sensitivityState = MutableStateFlow(initialStartSensitivityKmh)

    override fun observeIntervals(): Flow<List<SpeedInterval>> = state

    override suspend fun setIntervals(intervals: List<SpeedInterval>) {
        state.value = intervals
    }

    override fun observeStartSensitivityKmh(): Flow<Double> = sensitivityState

    override suspend fun setStartSensitivityKmh(kmh: Double) {
        sensitivityState.value = kmh
    }

    /** Current persisted intervals. */
    val intervals: List<SpeedInterval> get() = state.value

    /** Current persisted measurement-start sensitivity in km/h. */
    val startSensitivityKmh: Double get() = sensitivityState.value
}

/**
 * In-memory [TestHistoryRepository] used by the use case tests.
 */
class FakeTestHistoryRepository : TestHistoryRepository {

    private val state = MutableStateFlow<List<TestRun>>(emptyList())
    private var nextId = 1L

    override suspend fun saveRun(run: TestRun): Long {
        val id = nextId++
        state.value = listOf(run.copy(id = id)) + state.value
        return id
    }

    override fun observeHistory(): Flow<List<TestRun>> = state
}

/** Builds an [IntervalResult] for tests. */
fun result(start: Double, target: Double, millis: Long): IntervalResult =
    IntervalResult(interval = SpeedInterval(start, target), timeMillis = millis)
