package com.h2ocompanion.app.domain

import java.time.LocalDateTime
import java.time.LocalTime

data class ReminderPlan(
    val nextReminder: LocalDateTime?,
    val nextSummary: LocalDateTime?,
)

object ReminderPlanner {
    const val MIN_INTERVAL_MINUTES = 30
    const val MAX_INTERVAL_MINUTES = 120

    /**
     * Returns the next reminder inside the active window. The first reminder of a
     * day is one interval after the window opens. Outside the window, the next
     * day's first reminder is used.
     */
    fun nextReminder(
        now: LocalDateTime,
        start: LocalTime,
        end: LocalTime,
        intervalMinutes: Int,
    ): LocalDateTime {
        val interval = intervalMinutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
        val startAt = currentWindowStart(now, start)
        val endAt = startAt.plusMinutes(windowMinutes(start, end).toLong())
        val firstInWindow = startAt.plusMinutes(interval.toLong())

        if (now.isBefore(firstInWindow) && firstInWindow.isBefore(endAt)) {
            return firstInWindow
        }

        val candidate = now.plusMinutes(interval.toLong())
        if (!candidate.isBefore(startAt) && candidate.isAfter(now) && candidate.isBefore(endAt)) {
            return candidate
        }

        return startAt.plusDays(1).plusMinutes(interval.toLong())
    }

    /**
     * Used after the daily goal is reached: skip the rest of the current window
     * and return the first reminder in the following window.
     */
    fun firstReminderOfNextWindow(
        now: LocalDateTime,
        start: LocalTime,
        end: LocalTime,
        intervalMinutes: Int,
    ): LocalDateTime {
        val interval = intervalMinutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
        return currentWindowStart(now, start)
            .plusDays(1)
            .plusMinutes(interval.toLong())
    }

    fun nextSummary(now: LocalDateTime, summaryTime: LocalTime): LocalDateTime {
        val candidate = now.toLocalDate().atTime(summaryTime)
        return if (candidate.isAfter(now)) candidate else candidate.plusDays(1)
    }

    fun isWithinWindow(time: LocalDateTime, start: LocalTime, end: LocalTime): Boolean {
        val startAt = currentWindowStart(time, start)
        val endAt = startAt.plusMinutes(windowMinutes(start, end).toLong())
        return !time.isBefore(startAt) && !time.isAfter(endAt)
    }

    private fun currentWindowStart(now: LocalDateTime, start: LocalTime): LocalDateTime {
        val todayStart = now.toLocalDate().atTime(start)
        return if (now.isBefore(todayStart)) todayStart.minusDays(1) else todayStart
    }

    private fun windowMinutes(start: LocalTime, end: LocalTime): Int =
        ReminderWindow.durationMinutes(
            startMinute = start.hour * 60 + start.minute,
            endMinute = end.hour * 60 + end.minute,
        ) ?: UserSettings.DEFAULT_WAKE_WINDOW_MINUTES
}
