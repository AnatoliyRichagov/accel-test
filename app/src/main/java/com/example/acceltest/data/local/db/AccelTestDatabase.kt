package com.example.acceltest.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.acceltest.data.local.db.dao.TestRunDao
import com.example.acceltest.data.local.db.entity.IntervalResultEntity
import com.example.acceltest.data.local.db.entity.TestRunEntity

/**
 * Room database storing completed test runs and their interval results.
 *
 * Schema per DESIGN.md §6.1. The database name matches the documented `acceleration_history`
 * schema.
 */
@Database(
    entities = [TestRunEntity::class, IntervalResultEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AccelTestDatabase : RoomDatabase() {

    /** DAO for the test run history. */
    abstract fun testRunDao(): TestRunDao

    companion object {
        /** File name of the database. */
        const val DATABASE_NAME = "acceleration_history.db"
    }
}
