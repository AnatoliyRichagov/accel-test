package com.example.acceltest.data.mapper

import com.example.acceltest.data.local.db.dao.TestRunWithResults
import com.example.acceltest.data.local.db.entity.IntervalResultEntity
import com.example.acceltest.data.local.db.entity.TestRunEntity
import com.example.acceltest.domain.model.IntervalResult
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.domain.model.TestRun

/**
 * Maps between domain models and persistence entities.
 */
object Mappers {

    /** Maps a persisted run (with its results) onto the domain model. */
    fun toDomain(run: TestRunWithResults): TestRun = TestRun(
        id = run.run.id,
        timestampMillis = run.run.timestamp,
        topSpeedReached = run.run.topSpeedReached,
        results = run.results.map { toDomain(it) },
    )

    /** Maps a persisted interval result onto the domain model. */
    fun toDomain(result: IntervalResultEntity): IntervalResult = IntervalResult(
        interval = SpeedInterval(
            startSpeed = result.startSpeed,
            targetSpeed = result.targetSpeed,
        ),
        timeMillis = result.timeMillis,
    )

    /** Maps a domain run onto its persisted representation (without the id). */
    fun toEntity(run: TestRun): TestRunEntity = TestRunEntity(
        timestamp = run.timestampMillis,
        topSpeedReached = run.topSpeedReached,
    )

    /** Maps a domain interval result onto its persisted representation. */
    fun toEntity(result: IntervalResult, runId: Long): IntervalResultEntity =
        IntervalResultEntity(
            runId = runId,
            startSpeed = result.interval.startSpeed,
            targetSpeed = result.interval.targetSpeed,
            timeMillis = result.timeMillis,
        )
}
