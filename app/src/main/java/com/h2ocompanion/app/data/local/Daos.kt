package com.h2ocompanion.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterEntryDao {
    @Query("SELECT * FROM water_entries WHERE epochDay = :epochDay ORDER BY timestampMillis DESC")
    fun entriesForDay(epochDay: Long): Flow<List<WaterEntryEntity>>

    @Query("SELECT * FROM water_entries ORDER BY timestampMillis DESC")
    fun allEntriesFlow(): Flow<List<WaterEntryEntity>>

    @Query("SELECT * FROM water_entries ORDER BY timestampMillis DESC")
    suspend fun getAllEntries(): List<WaterEntryEntity>

    @Query("SELECT * FROM water_entries WHERE epochDay = :epochDay ORDER BY timestampMillis DESC")
    suspend fun getEntriesForDay(epochDay: Long): List<WaterEntryEntity>

    @Query(
        "SELECT epochDay, SUM(amountMl) AS totalMl FROM water_entries " +
            "WHERE epochDay BETWEEN :startDay AND :endDay GROUP BY epochDay",
    )
    fun totalsBetween(startDay: Long, endDay: Long): Flow<List<DailyTotalRow>>

    @Insert
    suspend fun insert(entry: WaterEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<WaterEntryEntity>)

    @Query("DELETE FROM water_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT MAX(timestampMillis) FROM water_entries")
    suspend fun lastIntakeMillis(): Long?

    @Query("DELETE FROM water_entries")
    suspend fun clearAll()
}

@Dao
interface DailyGoalDao {
    @Query("SELECT * FROM daily_goals WHERE epochDay = :epochDay LIMIT 1")
    fun goalForDay(epochDay: Long): Flow<DailyGoalEntity?>

    @Query("SELECT * FROM daily_goals WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getGoalForDay(epochDay: Long): DailyGoalEntity?

    @Query("SELECT * FROM daily_goals WHERE epochDay BETWEEN :startDay AND :endDay")
    fun goalsBetween(startDay: Long, endDay: Long): Flow<List<DailyGoalEntity>>

    @Query("SELECT * FROM daily_goals ORDER BY epochDay")
    suspend fun getAllGoals(): List<DailyGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: DailyGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<DailyGoalEntity>)

    @Query("DELETE FROM daily_goals")
    suspend fun clearAll()
}
