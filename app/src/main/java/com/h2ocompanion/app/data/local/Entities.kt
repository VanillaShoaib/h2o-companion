package com.h2ocompanion.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.h2ocompanion.app.domain.WaterEntry

@Entity(
    tableName = "water_entries",
    indices = [Index("epochDay")],
)
data class WaterEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val timestampMillis: Long,
    val epochDay: Long,
    val source: String,
)

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val epochDay: Long,
    val targetMl: Int,
    val isManual: Boolean,
)

data class DailyTotalRow(
    val epochDay: Long,
    val totalMl: Int,
)

fun WaterEntryEntity.toDomain(): WaterEntry = WaterEntry(
    id = id,
    amountMl = amountMl,
    timestampMillis = timestampMillis,
    epochDay = epochDay,
    source = source,
)
