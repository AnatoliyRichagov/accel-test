package com.example.acceltest.ui.history

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.acceltest.domain.model.TestRun
import com.example.acceltest.domain.usecase.ObserveHistoryUseCase
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class HistoryViewModel(
    private val observeHistoryUseCase: ObserveHistoryUseCase,
) : ViewModel() {

    var uiState: MutableState<HistoryUiState> = mutableStateOf(HistoryUiState())

    init {
        observeHistoryUseCase().onEach { runs ->
            uiState.value = uiState.value.copy(runs = runs)
        }.launchIn(viewModelScope)
    }
}
