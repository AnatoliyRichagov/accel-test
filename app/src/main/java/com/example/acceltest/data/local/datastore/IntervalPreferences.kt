package com.example.acceltest.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.acceltest.core.Constants
import com.example.acceltest.domain.model.SpeedInterval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Key under which the serialized interval list is stored. */
val KEY_INTERVALS_JSON = stringPreferencesKey("intervals_json")

/** Key under which the measurement-start sensitivity (km/h) is stored. */
val KEY_START_SENSITIVITY_KMH = doublePreferencesKey("measurement_start_sensitivity_kmh")

/**
 * DataStore backed storage of the user's configuration.
 *
 * Schema per DESIGN.md §6.2: the interval list is stored as a JSON string. When no value has
 * been written yet (fresh installation), the default intervals are reported so the screen is
 * never empty. The measurement-start sensitivity is stored next to the intervals and falls back
 * to the default motion threshold until the user changes it in the settings screen.
 */
class IntervalPreferences(
    private val dataStore: DataStore<Preferences>,
) {

    /** Observes the persisted interval list. */
    val intervals: Flow<List<SpeedInterval>> = dataStore.data
        .catch { throwable ->
            // A corrupted file must not crash the app; fall back to an empty snapshot.
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            val json = preferences[KEY_INTERVALS_JSON]
            if (json == null) {
                IntervalSerializer.defaultIntervals
            } else {
                IntervalSerializer.deserialize(json)
            }
        }

    /** Observes the persisted measurement-start sensitivity in km/h. */
    val startSensitivityKmh: Flow<Double> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            preferences[KEY_START_SENSITIVITY_KMH] ?: Constants.MOTION_START_THRESHOLD_KMH
        }

    /** Replaces the persisted interval list. */
    suspend fun setIntervals(intervals: List<SpeedInterval>) {
        dataStore.edit { preferences ->
            preferences[KEY_INTERVALS_JSON] = IntervalSerializer.serialize(intervals)
        }
    }

    /** Persists the measurement-start sensitivity in km/h. */
    suspend fun setStartSensitivityKmh(kmh: Double) {
        dataStore.edit { preferences ->
            preferences[KEY_START_SENSITIVITY_KMH] = kmh
        }
    }
}
