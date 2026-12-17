package com.h2ocompanion.app.data

import androidx.room.withTransaction
import com.h2ocompanion.app.data.local.AppDatabase
import com.h2ocompanion.app.data.local.DailyGoalEntity
import com.h2ocompanion.app.data.local.WaterEntryEntity
import com.h2ocompanion.app.data.local.toDomain
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.domain.DaySummary
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.HydrationStats
import com.h2ocompanion.app.domain.StatisticsCalculator
import com.h2ocompanion.app.domain.TodayData
import com.h2ocompanion.app.domain.WaterEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class HydrationRepository(
    private val database: AppDatabase,
    private val preferences: UserPreferences,
) {
    private val entryDao = database.waterEntryDao()
    private val goalDao = database.dailyGoalDao()

    fun todayFlow(): Flow<TodayData> = dateTicker().flatMapLatest { date ->
        ensureGoal(date)
        val epochDay = date.toEpochDay()
        kotlinx.coroutines.flow.combine(
            entryDao.entriesForDay(epochDay),
            goalDao.goalForDay(epochDay),
        ) { entries, goal ->
            val settings = preferences.settingsOnce()
            val fallbackGoal = if (settings.onboardingComplete) GoalCalculator.resolveGoal(settings) else 0
            TodayData(
                date = date,
                entries = entries.map { it.toDomain() },
                goalMl = goal?.targetMl ?: fallbackGoal,
                consumedMl = entries.sumOf { it.amountMl },
            )
        }
    }

    fun historyFlow(days: Int): Flow<List<DaySummary>> {
        val safeDays = days.coerceIn(2, 366)
        return dateTicker().flatMapLatest { today ->
            val start = today.minusDays((safeDays - 1).toLong())
            kotlinx.coroutines.flow.combine(
                entryDao.totalsBetween(start.toEpochDay(), today.toEpochDay()),
                goalDao.goalsBetween(start.toEpochDay(), today.toEpochDay()),
            ) { totals, goals ->
                val settings = preferences.settingsOnce()
                val fallbackGoal = if (settings.onboardingComplete) GoalCalculator.resolveGoal(settings) else 0
                val totalsByDay = totals.associate { it.epochDay to it.totalMl }
                val goalsByDay = goals.associate { it.epochDay to it.targetMl }
                (0 until safeDays).map { offset ->
                    val date = start.plusDays(offset.toLong())
                    val epochDay = date.toEpochDay()
                    DaySummary(
                        date = date,
                        totalMl = totalsByDay[epochDay] ?: 0,
                        goalMl = goalsByDay[epochDay] ?: fallbackGoal,
                    )
                }
            }
        }
    }

    fun statsFlow(days: Int): Flow<HydrationStats> = historyFlow(days).map {
        StatisticsCalculator.calculate(it, LocalDate.now())
    }

    fun allEntriesFlow(): Flow<List<WaterEntry>> = entryDao.allEntriesFlow().map { entries ->
        entries.map { it.toDomain() }
    }

    suspend fun ensureTodayGoal() = ensureGoal(LocalDate.now())

    suspend fun refreshTodayGoal() {
        val settings = preferences.settingsOnce()
        if (!settings.onboardingComplete) return
        val desired = GoalCalculator.resolveGoal(settings)
        val manual = settings.goalOverrideMl != null
        val today = LocalDate.now().toEpochDay()
        val existing = goalDao.getGoalForDay(today)
        if (existing == null || existing.targetMl != desired || existing.isManual != manual) {
            goalDao.upsert(DailyGoalEntity(today, desired, manual))
        }
    }

    suspend fun addWater(
        amountMl: Int,
        source: String = "manual",
        timestampMillis: Long = System.currentTimeMillis(),
    ): Long {
        val safeAmount = amountMl.coerceIn(1, 5_000)
        val date = Instant.ofEpochMilli(timestampMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        if (date == LocalDate.now()) ensureGoal(date)
        return entryDao.insert(
            WaterEntryEntity(
                amountMl = safeAmount,
                timestampMillis = timestampMillis,
                epochDay = date.toEpochDay(),
                source = source,
            ),
        )
    }

    suspend fun deleteEntry(entry: WaterEntry) {
        entryDao.deleteById(entry.id)
    }

    suspend fun restoreEntry(entry: WaterEntry) {
        if (entry.date == LocalDate.now()) ensureTodayGoal()
        entryDao.insert(
            WaterEntryEntity(
                amountMl = entry.amountMl,
                timestampMillis = entry.timestampMillis,
                epochDay = entry.epochDay,
                source = "undo",
            ),
        )
    }

    suspend fun todayDataOnce(): TodayData {
        val date = LocalDate.now()
        ensureGoal(date)
        val epochDay = date.toEpochDay()
        val entries = entryDao.getEntriesForDay(epochDay)
        val goal = goalDao.getGoalForDay(epochDay)
        val settings = preferences.settingsOnce()
        val fallbackGoal = if (settings.onboardingComplete) GoalCalculator.resolveGoal(settings) else 0
        return TodayData(
            date = date,
            entries = entries.map { it.toDomain() },
            goalMl = goal?.targetMl ?: fallbackGoal,
            consumedMl = entries.sumOf { it.amountMl },
        )
    }

    suspend fun isTodayGoalReached(): Boolean {
        val today = todayDataOnce()
        return today.goalMl > 0 && today.consumedMl >= today.goalMl
    }

    suspend fun lastIntakeMillis(): Long? = entryDao.lastIntakeMillis()

    suspend fun allEntries(): List<WaterEntry> = entryDao.getAllEntries().map { it.toDomain() }

    suspend fun allGoals(): List<DailyGoalEntity> = goalDao.getAllGoals()

    suspend fun replaceAll(entries: List<WaterEntryEntity>, goals: List<DailyGoalEntity>) {
        database.withTransaction {
            entryDao.clearAll()
            goalDao.clearAll()
            entryDao.insertAll(entries)
            goalDao.insertAll(goals)
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            entryDao.clearAll()
            goalDao.clearAll()
        }
    }

    private suspend fun ensureGoal(date: LocalDate) {
        val settings = preferences.settingsOnce()
        if (!settings.onboardingComplete) return
        val desired = GoalCalculator.resolveGoal(settings)
        val manual = settings.goalOverrideMl != null
        val epochDay = date.toEpochDay()
        val existing = goalDao.getGoalForDay(epochDay)
        if (existing == null || existing.targetMl != desired || existing.isManual != manual) {
            goalDao.upsert(DailyGoalEntity(epochDay, desired, manual))
        }
    }

    private fun dateTicker(): Flow<LocalDate> = flow {
        while (true) {
            val now = ZonedDateTime.now()
            emit(now.toLocalDate())
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            val waitMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
            delay(waitMillis)
        }
    }
}
