package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class ReminderPlannerTest {
    private val start = LocalTime.of(8, 0)
    private val end = LocalTime.of(21, 0)

    @Test
    fun beforeWindowUsesFirstIntervalAfterStart() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 7, 30),
            start = start,
            end = end,
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 9, 0), next)
    }

    @Test
    fun insideWindowUsesNextInterval() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 9, 30),
            start = start,
            end = end,
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 30), next)
    }

    @Test
    fun afterLastPossibleReminderRollsToNextDay() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 20, 45),
            start = start,
            end = end,
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 9, 0), next)
    }

    @Test
    fun afterWindowRollsToNextDay() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 22, 0),
            start = start,
            end = end,
            intervalMinutes = 30,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 30), next)
    }

    @Test
    fun shortWindowNeverSchedulesBeforeTheWindow() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 7, 0),
            start = LocalTime.of(8, 0),
            end = LocalTime.of(8, 20),
            intervalMinutes = 30,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 30), next)
    }

    @Test
    fun intervalIsClampedToThirtyMinutes() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 7, 0),
            start = LocalTime.of(8, 0),
            end = LocalTime.of(9, 0),
            intervalMinutes = 5,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 30), next)
    }

    @Test
    fun customIntervalIsUsedExactly() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 9, 30),
            start = start,
            end = end,
            intervalMinutes = 75,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 45), next)
    }

    @Test
    fun intervalIsClampedToTwoHours() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 9, 30),
            start = start,
            end = end,
            intervalMinutes = 999,
        )
        assertEquals(LocalDateTime.of(2026, 1, 1, 10, 0), next)
    }

    @Test
    fun firstReminderAfterGoalUsesNextWindow() {
        val next = ReminderPlanner.firstReminderOfNextWindow(
            now = LocalDateTime.of(2026, 1, 1, 20, 0),
            start = start,
            end = end,
            intervalMinutes = 90,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 9, 30), next)
    }

    @Test
    fun overnightWindowSchedulesAfterMidnight() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 1, 23, 30),
            start = LocalTime.of(22, 0),
            end = LocalTime.of(6, 0),
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 0, 30), next)
    }

    @Test
    fun afterOvernightWindowRollsToNextEvening() {
        val next = ReminderPlanner.nextReminder(
            now = LocalDateTime.of(2026, 1, 2, 6, 30),
            start = LocalTime.of(22, 0),
            end = LocalTime.of(6, 0),
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 23, 0), next)
    }

    @Test
    fun goalReachedAfterOvernightWindowKeepsTheNextEvening() {
        val next = ReminderPlanner.firstReminderOfNextWindow(
            now = LocalDateTime.of(2026, 1, 2, 7, 0),
            start = LocalTime.of(22, 0),
            end = LocalTime.of(6, 0),
            intervalMinutes = 60,
        )
        assertEquals(LocalDateTime.of(2026, 1, 2, 23, 0), next)
    }

    @Test
    fun overnightWindowCheckIncludesAfterMidnight() {
        assertTrue(
            ReminderPlanner.isWithinWindow(
                LocalDateTime.of(2026, 1, 2, 0, 30),
                LocalTime.of(22, 0),
                LocalTime.of(6, 0),
            ),
        )
        assertFalse(
            ReminderPlanner.isWithinWindow(
                LocalDateTime.of(2026, 1, 2, 21, 0),
                LocalTime.of(22, 0),
                LocalTime.of(6, 0),
            ),
        )
    }

    @Test
    fun summaryTimeRollsForwardWhenAlreadyPassed() {
        val before = ReminderPlanner.nextSummary(
            now = LocalDateTime.of(2026, 1, 1, 20, 0),
            summaryTime = LocalTime.of(20, 30),
        )
        val after = ReminderPlanner.nextSummary(
            now = LocalDateTime.of(2026, 1, 1, 21, 0),
            summaryTime = LocalTime.of(20, 30),
        )

        assertEquals(LocalDateTime.of(2026, 1, 1, 20, 30), before)
        assertEquals(LocalDateTime.of(2026, 1, 2, 20, 30), after)
    }

    @Test
    fun windowCheckIncludesBoundaries() {
        assertTrue(
            ReminderPlanner.isWithinWindow(
                LocalDateTime.of(2026, 1, 1, 8, 0),
                start,
                end,
            ),
        )
        assertTrue(
            ReminderPlanner.isWithinWindow(
                LocalDateTime.of(2026, 1, 1, 21, 0),
                start,
                end,
            ),
        )
        assertFalse(
            ReminderPlanner.isWithinWindow(
                LocalDateTime.of(2026, 1, 1, 21, 1),
                start,
                end,
            ),
        )
    }
}
