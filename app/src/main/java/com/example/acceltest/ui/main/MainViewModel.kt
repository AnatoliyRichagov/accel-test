package com.example.acceltest.ui.main

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.model.IntervalTimer
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.model.TestRunState
import com.example.acceltest.domain.repository.SensorRepository
import com.example.acceltest.domain.usecase.AddIntervalResult
import com.example.acceltest.domain.usecase.AddIntervalUseCase
import com.example.acceltest.domain.usecase.DeleteIntervalUseCase
import com.example.acceltest.domain.usecase.ObserveIntervalsUseCase
import com.example.acceltest.domain.usecase.ObserveStartSensitivityUseCase
import com.example.acceltest.domain.usecase.ObserveTestStateUseCase
import com.example.acceltest.domain.usecase.ResetTestUseCase
import com.example.acceltest.domain.usecase.SaveTestRunUseCase
import com.example.acceltest.domain.usecase.SyncIntervalsUseCase
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Drives the main screen: feeds fused speed samples into the [AccelerationTestEngine],
 * mirrors the engine state and the persisted interval list into [MainUiState], and persists
 * completed runs to the history repository.
 */
class MainViewModel(
    private val engine: AccelerationTestEngine,
    private val sensorRepository: SensorRepository,
    private val observeIntervalsUseCase: ObserveIntervalsUseCase,
    private val addIntervalUseCase: AddIntervalUseCase,
    private val deleteIntervalUseCase: DeleteIntervalUseCase,
    private val resetTestUseCase: ResetTestUseCase,
    private val saveTestRunUseCase: SaveTestRunUseCase,
    private val observeTestStateUseCase: ObserveTestStateUseCase,
    private val syncIntervalsUseCase: SyncIntervalsUseCase,
    observeStartSensitivityUseCase: ObserveStartSensitivityUseCase,
) : ViewModel() {

    var uiState: MutableState<MainUiState> = mutableStateOf(MainUiState())

    /** The run that is currently being persisted, used to avoid saving it twice. */
    private var pendingRunSave: TestRun? = null

    init {
        // 1. Persisted interval list → UI state + engine trackers.
        observeIntervalsUseCase().onEach { intervals ->
            uiState.value = uiState.value.copy(intervals = intervals)
            engine.setIntervals(intervals)
        }.launchIn(viewModelScope)

        // 2. Engine state → UI state; completed runs are persisted automatically.
        observeTestStateUseCase().onEach { state ->
            uiState.value = uiState.value.copy(
                testRunState = state,
                intervalTimers = engine.currentTimers,
                motionStatus = engine.motionStatus,
            )
            when (state) {
                is TestRunState.Finished -> persistRun(state.run)
                TestRunState.Stationary -> pendingRunSave = null
                is TestRunState.Running -> Unit
            }
        }.launchIn(viewModelScope)

        // 3. Fused speed samples → engine + UI speed.
        sensorRepository.start()
        sensorRepository.observeFusedSpeed().onEach { sample ->
            engine.processSample(sample)
            uiState.value = uiState.value.copy(currentSpeedKmh = sample.speedKmh)
        }.launchIn(viewModelScope)

        // 4. GPS quality snapshot for the status bar.
        sensorRepository.observeGpsFix().onEach { fix ->
            uiState.value = uiState.value.copy(gpsFix = fix)
        }.launchIn(viewModelScope)

        // 5. Persisted measurement-start sensitivity → engine (applied at runtime).
        observeStartSensitivityUseCase().onEach { sensitivityKmh ->
            engine.setStartSensitivityKmh(sensitivityKmh)
        }.launchIn(viewModelScope)
    }

    /** Persist a finished run exactly once. */
    private fun persistRun(run: TestRun) {
        if (pendingRunSave != null) return
        // The flag is set synchronously so a second Finished emission cannot double-save.
        pendingRunSave = run
        viewModelScope.launch {
            saveTestRunUseCase.invoke(run)
        }
    }

    fun openAddDialog() {
        uiState.value = uiState.value.copy(isAddIntervalDialogOpen = true, errorMessage = null)
    }

    fun closeAddDialog() {
        uiState.value = uiState.value.copy(isAddIntervalDialogOpen = false)
    }

    fun addInterval(interval: SpeedInterval) {
        viewModelScope.launch {
            when (val result = addIntervalUseCase.invoke(interval)) {
                AddIntervalResult.Added -> {
                    uiState.value = uiState.value.copy(
                        isAddIntervalDialogOpen = false,
                        errorMessage = null,
                    )
                    syncIntervalsUseCase.sync()
                }
                is AddIntervalResult.Rejected -> {
                    uiState.value = uiState.value.copy(errorMessage = result.reason)
                }
            }
        }
    }

    fun deleteInterval(label: String) {
        viewModelScope.launch {
            deleteIntervalUseCase.invoke(label)
            syncIntervalsUseCase.sync()
        }
    }

    fun resetTimers() {
        resetTestUseCase.invoke()
        uiState.value = uiState.value.copy(
            testRunState = TestRunState.Stationary,
            intervalTimers = engine.currentTimers,
            errorMessage = null,
        )
    }

    fun saveRun() {
        val currentState = uiState.value.testRunState
        if (currentState is TestRunState.Finished) {
            viewModelScope.launch {
                saveTestRunUseCase.invoke(currentState.run)
            }
        }
    }

    fun clearError() {
        uiState.value = uiState.value.copy(errorMessage = null)
    }

    /** The live timer for [interval], or a fresh zeroed timer when it is not tracked yet. */
    fun timerFor(interval: SpeedInterval): IntervalTimer {
        return uiState.value.intervalTimers.firstOrNull { it.interval.label == interval.label }
            ?: IntervalTimer(interval = interval)
    }

    override fun onCleared() {
        super.onCleared()
        sensorRepository.stop()
    }
}
