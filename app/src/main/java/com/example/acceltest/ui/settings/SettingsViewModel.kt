package com.example.acceltest.ui.settings

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.acceltest.domain.usecase.ObserveStartSensitivityUseCase
import com.example.acceltest.domain.usecase.SetStartSensitivityUseCase
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Drives the settings screen: observes the persisted measurement-start sensitivity and stores
 * the user's changes.
 */
class SettingsViewModel(
    observeStartSensitivityUseCase: ObserveStartSensitivityUseCase,
    private val setStartSensitivityUseCase: SetStartSensitivityUseCase,
) : ViewModel() {

    var uiState: MutableState<SettingsUiState> = mutableStateOf(SettingsUiState())

    init {
        observeStartSensitivityUseCase().onEach { sensitivityKmh ->
            uiState.value = uiState.value.copy(startSensitivityKmh = sensitivityKmh)
        }.launchIn(viewModelScope)
    }

    /** Persists a new measurement-start sensitivity (km/h). */
    fun setStartSensitivity(kmh: Double) {
        viewModelScope.launch {
            val applied = setStartSensitivityUseCase.invoke(kmh)
            uiState.value = uiState.value.copy(startSensitivityKmh = applied)
        }
    }
}
