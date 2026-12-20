package com.example.acceltest.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for one measured interval inside a test run.
 *
 * Schema per DESIGN.md §6.1:
 * - `id`: Long (Primary Key, AutoGen)
 * - `runId`: Long (Foreign Key -> `test_runs.id`)
 * - `startSpeed`: Double (km/h, e.g. 0.0 or 60.0)
 * - `targetSpeed`: Double (km/h, e.g. 100.0)
 * - `timeMillis`: Long (Elapsed duration in ms)
 */
@Entity(
    tableName = "test_interval_results",
    foreignKeys = [
        ForeignKey(
            entity = TestRunEntity::class,
            parentColumns = ["id"],
            childColumns = ["runId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("runId")],
)
data class IntervalResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "runId")
    val runId: Long,

    @ColumnInfo(name = "startSpeed")
    val startSpeed: Double,

    @ColumnInfo(name = "targetSpeed")
    val targetSpeed: Double,

    @ColumnInfo(name = "timeMillis")
    val timeMillis: Long,
)
