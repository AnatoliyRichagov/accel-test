package com.example.acceltest.data.mapper

import com.example.acceltest.data.local.db.dao.TestRunWithResults
import com.example.acceltest.data.local.db.entity.IntervalResultEntity
import com.example.acceltest.data.local.db.entity.TestRunEntity
import com.example.acceltest.domain.model.IntervalResult
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the entity/domain mappers.
 */
class MappersTest {

    private val interval = SpeedInterval(startSpeed = 0.0, targetSpeed = 100.0)
    private val result = IntervalResult(interval = interval, timeMillis = 3_250L)
    private val run = TestRun(
        id = 7L,
        timestampMillis = 1_700_000_000_000L,
        topSpeedReached = 120.5,
        results = listOf(result),
    )

    @Test
    fun runEntityMapsToTheDomainModel() {
        val entity = TestRunWithResults(
            run = TestRunEntity(
                id = 7L,
                timestamp = 1_700_000_000_000L,
                topSpeedReached = 120.5,
            ),
            results = listOf(
                IntervalResultEntity(
                    id = 1L,
                    runId = 7L,
                    startSpeed = 0.0,
                    targetSpeed = 100.0,
                    timeMillis = 3_250L,
                ),
            ),
        )

        val mapped = Mappers.toDomain(entity)

        assertEquals(7L, mapped.id)
        assertEquals(1_700_000_000_000L, mapped.timestampMillis)
        assertEquals(120.5, mapped.topSpeedReached, 0.001)
        assertEquals(1, mapped.results.size)
        assertEquals(interval, mapped.results.first().interval)
        assertEquals(3_250L, mapped.results.first().timeMillis)
    }

    @Test
    fun domainRunMapsToItsEntity() {
        val entity = Mappers.toEntity(run)

        assertEquals(1_700_000_000_000L, entity.timestamp)
        assertEquals(120.5, entity.topSpeedReached, 0.001)
    }

    @Test
    fun domainResultMapsToItsEntityWithTheRunId() {
        val entity = Mappers.toEntity(result, runId = 42L)

        assertEquals(42L, entity.runId)
        assertEquals(0.0, entity.startSpeed, 0.001)
        assertEquals(100.0, entity.targetSpeed, 0.001)
        assertEquals(3_250L, entity.timeMillis)
    }

    @Test
    fun entityRoundTripKeepsTheDomainValues() {
        val entity = Mappers.toEntity(result, runId = 42L)

        val restored = Mappers.toDomain(entity)

        assertEquals(result.interval, restored.interval)
        assertEquals(result.timeMillis, restored.timeMillis)
    }
}
