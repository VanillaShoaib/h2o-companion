package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StatisticsCalculatorTest {
    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun computesAverageGoalDaysAndStreaks() {
        val days = listOf(
            DaySummary(start, totalMl = 2_000, goalMl = 2_000),
            DaySummary(start.plusDays(1), totalMl = 2_500, goalMl = 2_000),
            DaySummary(start.plusDays(2), totalMl = 1_000, goalMl = 2_000),
            DaySummary(start.plusDays(3), totalMl = 2_100, goalMl = 2_000),
            DaySummary(start.plusDays(4), totalMl = 0, goalMl = 2_000),
        )

        val stats = StatisticsCalculator.calculate(days, today = start.plusDays(4))

        assertEquals(1_520, stats.averageMl)
        assertEquals(3, stats.goalDays)
        assertEquals(1, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
        assertEquals(5, stats.totalDays)
    }

    @Test
    fun currentStreakIncludesTodayWhenGoalIsMet() {
        val days = listOf(
            DaySummary(start, totalMl = 2_000, goalMl = 2_000),
            DaySummary(start.plusDays(1), totalMl = 2_200, goalMl = 2_000),
        )

        val stats = StatisticsCalculator.calculate(days, today = start.plusDays(1))

        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.bestStreak)
    }

    @Test
    fun emptyHistoryReturnsZeros() {
        val stats = StatisticsCalculator.calculate(emptyList(), today = start)
        assertEquals(0, stats.averageMl)
        assertEquals(0, stats.goalDays)
        assertEquals(0, stats.currentStreak)
        assertEquals(0, stats.bestStreak)
    }
}
