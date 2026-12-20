package com.example.acceltest.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.SpeedInterval
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for the DataStore backed interval preferences.
 */
class IntervalPreferencesTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private fun createDataStore(): DataStore<Preferences> {
        val file: File = File(temporaryFolder.root, "test.preferences_pb")
        return PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        ) {
            file
        }
    }

    @Test
    fun freshInstallationReportsTheDefaultIntervals() = runTest {
        val preferences = IntervalPreferences(createDataStore())

        assertEquals(IntervalSerializer.defaultIntervals, preferences.intervals.first())
    }

    @Test
    fun writtenIntervalsArePersisted() = runTest {
        val dataStore = createDataStore()
        val preferences = IntervalPreferences(dataStore)
        val intervals = listOf(SpeedInterval(startSpeed = 0.0, targetSpeed = 50.0))

        preferences.setIntervals(intervals)

        assertEquals(intervals, preferences.intervals.first())
    }

    @Test
    fun persistedIntervalsAreVisibleToANewReaderInstance() = runTest {
        val dataStore = createDataStore()
        val intervals = listOf(SpeedInterval(startSpeed = 10.0, targetSpeed = 120.0))

        IntervalPreferences(dataStore).setIntervals(intervals)

        // A freshly built reader observes the value that was written to the store.
        val newReader = IntervalPreferences(dataStore)
        assertEquals(intervals, newReader.intervals.first())
    }

    @Test
    fun anEmptyListIsStoredAsAnEmptySelection() = runTest {
        val preferences = IntervalPreferences(createDataStore())

        preferences.setIntervals(emptyList())

        assertEquals(emptyList<SpeedInterval>(), preferences.intervals.first())
    }

    @Test
    fun freshInstallationReportsTheDefaultStartSensitivity() = runTest {
        val preferences = IntervalPreferences(createDataStore())

        assertEquals(
            Constants.MOTION_START_THRESHOLD_KMH,
            preferences.startSensitivityKmh.first(),
            0.0,
        )
    }

    @Test
    fun writtenStartSensitivityIsPersisted() = runTest {
        val dataStore = createDataStore()
        val preferences = IntervalPreferences(dataStore)

        preferences.setStartSensitivityKmh(2.75)

        assertEquals(2.75, preferences.startSensitivityKmh.first(), 0.0)
        // A freshly built reader observes the value that was written to the store.
        assertEquals(2.75, IntervalPreferences(dataStore).startSensitivityKmh.first(), 0.0)
    }
}
