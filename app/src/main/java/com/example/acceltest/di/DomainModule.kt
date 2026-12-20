package com.example.acceltest.di

import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.repository.SettingsRepository
import com.example.acceltest.domain.repository.TestHistoryRepository
import com.example.acceltest.domain.usecase.AddIntervalUseCase
import com.example.acceltest.domain.usecase.DeleteIntervalUseCase
import com.example.acceltest.domain.usecase.ObserveHistoryUseCase
import com.example.acceltest.domain.usecase.ObserveIntervalsUseCase
import com.example.acceltest.domain.usecase.ObserveStartSensitivityUseCase
import com.example.acceltest.domain.usecase.ObserveTestStateUseCase
import com.example.acceltest.domain.usecase.ResetTestUseCase
import com.example.acceltest.domain.usecase.SaveTestRunUseCase
import com.example.acceltest.domain.usecase.SetStartSensitivityUseCase
import com.example.acceltest.domain.usecase.SyncIntervalsUseCase

/**
 * Provides the domain layer: the acceleration test engine and the use cases.
 */
object DomainModule {

    /** The state machine that drives the test. */
    fun provideTestEngine(): AccelerationTestEngine = AccelerationTestEngine()

    fun provideObserveTestStateUseCase(engine: AccelerationTestEngine): ObserveTestStateUseCase =
        ObserveTestStateUseCase(engine)

    fun provideObserveIntervalsUseCase(settingsRepository: SettingsRepository): ObserveIntervalsUseCase =
        ObserveIntervalsUseCase(settingsRepository)

    fun provideAddIntervalUseCase(settingsRepository: SettingsRepository): AddIntervalUseCase =
        AddIntervalUseCase(settingsRepository)

    fun provideDeleteIntervalUseCase(settingsRepository: SettingsRepository): DeleteIntervalUseCase =
        DeleteIntervalUseCase(settingsRepository)

    fun provideResetTestUseCase(engine: AccelerationTestEngine): ResetTestUseCase =
        ResetTestUseCase(engine)

    fun provideSaveTestRunUseCase(historyRepository: TestHistoryRepository): SaveTestRunUseCase =
        SaveTestRunUseCase(historyRepository)

    fun provideObserveHistoryUseCase(historyRepository: TestHistoryRepository): ObserveHistoryUseCase =
        ObserveHistoryUseCase(historyRepository)

    fun provideSyncIntervalsUseCase(
        settingsRepository: SettingsRepository,
        engine: AccelerationTestEngine,
    ): SyncIntervalsUseCase = SyncIntervalsUseCase(settingsRepository, engine)

    fun provideObserveStartSensitivityUseCase(
        settingsRepository: SettingsRepository,
    ): ObserveStartSensitivityUseCase = ObserveStartSensitivityUseCase(settingsRepository)

    fun provideSetStartSensitivityUseCase(
        settingsRepository: SettingsRepository,
    ): SetStartSensitivityUseCase = SetStartSensitivityUseCase(settingsRepository)
}
