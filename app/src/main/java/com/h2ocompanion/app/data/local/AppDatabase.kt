package com.h2ocompanion.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [WaterEntryEntity::class, DailyGoalEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun waterEntryDao(): WaterEntryDao
    abstract fun dailyGoalDao(): DailyGoalDao
}
