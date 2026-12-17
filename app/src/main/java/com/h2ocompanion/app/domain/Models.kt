package com.h2ocompanion.app.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ActivityLevel(
    val label: String,
    val description: String,
    val adjustmentMl: Int,
) {
    SEDENTARY("Mostly seated", "Little planned movement", 0),
    LIGHT("Lightly active", "Some walking or light exercise", 250),
    MODERATE("Moderately active", "Regular movement or exercise", 500),
    ACTIVE("Very active", "Hard training or a physical job", 750),
}

enum class Climate(
    val label: String,
    val description: String,
    val adjustmentMl: Int,
) {
    TEMPERATE("Temperate", "Mild, comfortable conditions", 0),
    WARM("Warm", "Warm days or light sweating", 200),
    HOT_HUMID("Hot & humid", "Heat, humidity, or heavy sweating", 400),
    COLD_ALTITUDE("Cold / altitude", "Cold weather or higher elevation", 300),
}

enum class UnitSystem {
    METRIC,
    IMPERIAL,
}

object ReminderWindow {
    const val MINUTES_PER_DAY = 24 * 60

    /**
     * Returns the active-window length in minutes. An end time earlier than the
     * start time is treated as continuing past midnight. A zero-length window
     * returns null because start and end must be different.
     */
    fun durationMinutes(startMinute: Int, endMinute: Int): Int? {
        val start = startMinute.coerceIn(0, MINUTES_PER_DAY - 1)
        val end = endMinute.coerceIn(0, MINUTES_PER_DAY - 1)
        return when {
            end > start -> end - start
            end < start -> MINUTES_PER_DAY - start + end
            else -> null
        }
    }
}

data class UserSettings(
    val onboardingComplete: Boolean = false,
    val name: String = "",
    val weightKg: Double = 70.0,
    val activity: ActivityLevel = ActivityLevel.MODERATE,
    val climate: Climate = Climate.TEMPERATE,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val goalOverrideMl: Int? = null,
    val reminderEnabled: Boolean = false,
    val reminderIntervalMinutes: Int = 60,
    val reminderStartMinute: Int = 8 * 60,
    val reminderEndMinute: Int = 21 * 60,
    val snoozeMinutes: Int = 15,
    val dailySummaryEnabled: Boolean = true,
    val dailySummaryMinute: Int = 20 * 60 + 30,
    val readArticleIds: Set<String> = emptySet(),
) {
    val reminderStart: LocalTime get() = LocalTime.of(reminderStartMinute / 60, reminderStartMinute % 60)
    val reminderEnd: LocalTime get() = LocalTime.of(reminderEndMinute / 60, reminderEndMinute % 60)
    val dailySummaryTime: LocalTime get() = LocalTime.of(dailySummaryMinute / 60, dailySummaryMinute % 60)
    val displayName: String get() = name.trim().ifBlank { "there" }

    /**
     * The active window is also used as the awake window for the goal estimate.
     * Windows may cross midnight. A zero-length window falls back to 13 hours.
     */
    val wakeWindowMinutes: Int
        get() = ReminderWindow.durationMinutes(reminderStartMinute, reminderEndMinute)
            ?: DEFAULT_WAKE_WINDOW_MINUTES

    companion object {
        const val DEFAULT_WAKE_WINDOW_MINUTES = 13 * 60
        const val SNOOZE_MINUTES = 15
    }
}

data class GoalBreakdown(
    val baseMl: Int,
    val activityAdjustmentMl: Int,
    val climateAdjustmentMl: Int,
    val wakeAdjustmentMl: Int,
    val calculatedMl: Int,
    val wasClamped: Boolean,
)

data class WaterEntry(
    val id: Long,
    val amountMl: Int,
    val timestampMillis: Long,
    val epochDay: Long,
    val source: String,
) {
    val dateTime: LocalDateTime
        get() = java.time.Instant.ofEpochMilli(timestampMillis)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDateTime()

    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}

data class TodayData(
    val date: LocalDate = LocalDate.now(),
    val entries: List<WaterEntry> = emptyList(),
    val goalMl: Int = 0,
    val consumedMl: Int = 0,
) {
    val remainingMl: Int get() = (goalMl - consumedMl).coerceAtLeast(0)
    val progress: Float
        get() = if (goalMl <= 0) 0f else (consumedMl.toFloat() / goalMl).coerceIn(0f, 1f)
    val goalReached: Boolean get() = goalMl > 0 && consumedMl >= goalMl
}

data class DaySummary(
    val date: LocalDate,
    val totalMl: Int,
    val goalMl: Int,
) {
    val goalReached: Boolean get() = goalMl > 0 && totalMl >= goalMl
    val progress: Float
        get() = if (goalMl <= 0) 0f else (totalMl.toFloat() / goalMl).coerceIn(0f, 1f)
}

data class HydrationStats(
    val averageMl: Int = 0,
    val goalDays: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalDays: Int = 0,
)
