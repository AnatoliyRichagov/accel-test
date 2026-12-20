package com.example.acceltest.di

import android.content.Context
import com.example.acceltest.data.local.TestHistoryRepositoryImpl
import com.example.acceltest.data.local.db.AccelTestDatabase
import com.example.acceltest.data.sensor.SensorRepositoryImpl
import com.example.acceltest.domain.engine.AccelerationTestEngine
import com.example.acceltest.domain.repository.SettingsRepository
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
 * Manual dependency-injection container and composition root.
 *
 * Every dependency is a lazily created singleton, so the engine, the database, the DataStore
 * and the repositories keep their identity for the whole process lifetime. This is essential
 * for the engine: it owns the live interval trackers, and recreating it on every recomposition
 * would wipe the running timers.
 *
 * The container is owned by [com.example.acceltest.AccelTestApplication].
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    // --- Persistence ---------------------------------------------------------
    val database: AccelTestDatabase by lazy {
        DataModule.provideDatabase(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        DataModule.provideSettingsRepository(appContext, AppModule.applicationScope)
    }

    val testHistoryRepository: TestHistoryRepositoryImpl by lazy {
        TestHistoryRepositoryImpl(
            database = database,
        )
    }

    // --- Sensors -------------------------------------------------------------
    val sensorRepository: SensorRepositoryImpl by lazy {
        SensorModule.provideSensorRepository(appContext)
    }

    // --- Domain --------------------------------------------------------------
    val engine: AccelerationTestEngine by lazy {
        DomainModule.provideTestEngine()
    }

    val observeIntervalsUseCase: ObserveIntervalsUseCase by lazy {
        DomainModule.provideObserveIntervalsUseCase(settingsRepository)
    }

    val addIntervalUseCase: AddIntervalUseCase by lazy {
        DomainModule.provideAddIntervalUseCase(settingsRepository)
    }

    val deleteIntervalUseCase: DeleteIntervalUseCase by lazy {
        DomainModule.provideDeleteIntervalUseCase(settingsRepository)
    }

    val resetTestUseCase: ResetTestUseCase by lazy {
        DomainModule.provideResetTestUseCase(engine)
    }

    val saveTestRunUseCase: SaveTestRunUseCase by lazy {
        DomainModule.provideSaveTestRunUseCase(testHistoryRepository)
    }

    val observeHistoryUseCase: ObserveHistoryUseCase by lazy {
        DomainModule.provideObserveHistoryUseCase(testHistoryRepository)
    }

    val observeTestStateUseCase: ObserveTestStateUseCase by lazy {
        DomainModule.provideObserveTestStateUseCase(engine)
    }

    val syncIntervalsUseCase: SyncIntervalsUseCase by lazy {
        DomainModule.provideSyncIntervalsUseCase(settingsRepository, engine)
    }

    val observeStartSensitivityUseCase: ObserveStartSensitivityUseCase by lazy {
        DomainModule.provideObserveStartSensitivityUseCase(settingsRepository)
    }

    val setStartSensitivityUseCase: SetStartSensitivityUseCase by lazy {
        DomainModule.provideSetStartSensitivityUseCase(settingsRepository)
    }
}
