package com.example.acceltest.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for a completed acceleration test run.
 *
 * Schema per DESIGN.md §6.1:
 * - `id`: Long (Primary Key, AutoGen)
 * - `timestamp`: Long (Epoch millis)
 * - `topSpeedReached`: Double (km/h)
 */
@Entity(tableName = "test_runs")
data class TestRunEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "topSpeedReached")
    val topSpeedReached: Double,
)
