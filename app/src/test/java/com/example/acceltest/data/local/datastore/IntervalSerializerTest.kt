package com.example.acceltest.data.local.datastore

import com.example.acceltest.domain.model.SpeedInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the interval JSON serializer used by the DataStore preferences.
 */
class IntervalSerializerTest {

    private val interval0To100 = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)
    private val interval60To100 = SpeedInterval(startSpeed = 60.0, targetSpeed = 100.0)

    @Test
    fun serializeProducesAJsonArray() {
        val json = IntervalSerializer.serialize(listOf(interval0To100, interval60To100))

        assertEquals(
            "[{\"startSpeed\":0.0,\"targetSpeed\":100.0},{\"startSpeed\":60.0,\"targetSpeed\":100.0}]",
            json,
        )
    }

    @Test
    fun serializeOfAnEmptyListProducesAnEmptyArray() {
        assertEquals("[]", IntervalSerializer.serialize(emptyList()))
    }

    @Test
    fun deserializeReadsBackWhatWasSerialized() {
        val intervals = listOf(interval0To100, interval60To100)

        val restored = IntervalSerializer.deserialize(IntervalSerializer.serialize(intervals))

        assertEquals(intervals, restored)
    }

    @Test
    fun deserializeOfAnEmptyArrayReturnsAnEmptyList() {
        assertTrue(IntervalSerializer.deserialize("[]").isEmpty())
        assertTrue(IntervalSerializer.deserialize("").isEmpty())
        assertTrue(IntervalSerializer.deserialize("   ").isEmpty())
    }

    @Test
    fun deserializeSkipsMalformedEntriesInsteadOfFailing() {
        val json = """[{"startSpeed":0.0,"targetSpeed":100.0},{"broken":true},{"startSpeed":60.0}]"""

        val restored = IntervalSerializer.deserialize(json)

        assertEquals(listOf(interval0To100), restored)
    }

    @Test
    fun deserializeRejectsInputThatIsNotAJsonArray() {
        assertTrue(IntervalSerializer.deserialize("not json").isEmpty())
        assertTrue(IntervalSerializer.deserialize("{\"startSpeed\":0.0}").isEmpty())
    }

    @Test
    fun deserializeSkipsEntriesWithAnImpossibleRange() {
        val json = """[{"startSpeed":100.0,"targetSpeed":60.0}]"""

        assertTrue(IntervalSerializer.deserialize(json).isEmpty())
    }

    @Test
    fun defaultIntervalsContainTheDocumentedStarterSet() {
        assertEquals(4, IntervalSerializer.defaultIntervals.size)
        assertTrue(IntervalSerializer.defaultIntervals.any { it.label == "0 - 100 km/h" })
        assertTrue(IntervalSerializer.defaultIntervals.any { it.label == "60 - 100 km/h" })
    }
}
