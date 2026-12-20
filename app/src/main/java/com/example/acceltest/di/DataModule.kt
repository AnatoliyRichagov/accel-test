package com.example.acceltest.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.acceltest.data.local.TestHistoryRepositoryImpl
import com.example.acceltest.data.local.db.AccelTestDatabase
import com.example.acceltest.data.local.db.dao.TestRunDao
import com.example.acceltest.data.local.datastore.IntervalPreferences
import com.example.acceltest.data.local.datastore.SettingsRepositoryImpl
import com.example.acceltest.domain.repository.SettingsRepository
import com.example.acceltest.domain.repository.TestHistoryRepository
import kotlinx.coroutines.CoroutineScope

/**
 * Provides the persistence layer: the Room database, its DAO, the DataStore preferences and
 * the repositories built on top of them.
 *
 * The database and the DataStore are expensive to create, so the [AppContainer] keeps them as
 * lazily created singletons for the whole process lifetime.
 */
object DataModule {

    /** Name of the DataStore file holding the interval configuration. */
    const val INTERVAL_PREFERENCES_NAME = "interval_preferences"

    /** Room database storing the completed test runs. */
    fun provideDatabase(context: Context): AccelTestDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            AccelTestDatabase::class.java,
            AccelTestDatabase.DATABASE_NAME,
        )
            .fallbackToDestructiveMigration()
            .build()

    /** DAO for the test run history. */
    fun provideTestRunDao(database: AccelTestDatabase): TestRunDao = database.testRunDao()

    /** DataStore holding the persisted interval configuration. */
    fun provideIntervalDataStore(
        context: Context,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) {
        context.applicationContext.preferencesDataStoreFile(INTERVAL_PREFERENCES_NAME)
    }

    /** Typed wrapper around the interval preferences. */
    fun provideIntervalPreferences(
        context: Context,
        scope: CoroutineScope,
    ): IntervalPreferences = IntervalPreferences(
        dataStore = provideIntervalDataStore(context, scope),
    )

    /** Room backed test history repository. */
    fun provideTestHistoryRepository(context: Context): TestHistoryRepository =
        TestHistoryRepositoryImpl(
            database = provideDatabase(context),
        )

    /** DataStore backed settings repository. */
    fun provideSettingsRepository(
        context: Context,
        scope: CoroutineScope,
    ): SettingsRepository = SettingsRepositoryImpl(
        intervalPreferences = provideIntervalPreferences(context, scope),
    )
}
