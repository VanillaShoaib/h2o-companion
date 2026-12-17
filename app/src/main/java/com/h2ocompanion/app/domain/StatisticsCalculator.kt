package com.h2ocompanion.app.domain

import java.time.LocalDate

object StatisticsCalculator {
    fun calculate(days: List<DaySummary>, today: LocalDate): HydrationStats {
        if (days.isEmpty()) return HydrationStats()

        val sorted = days.sortedBy { it.date }
        val byDate = sorted.associateBy { it.date }
        val average = sorted.sumOf { it.totalMl } / sorted.size
        val goalDays = sorted.count { it.goalReached }

        var best = 0
        var run = 0
        for (day in sorted) {
            if (day.goalReached) {
                run++
                if (run > best) best = run
            } else {
                run = 0
            }
        }

        var cursor = today
        if (byDate[cursor]?.goalReached != true) {
            cursor = cursor.minusDays(1)
        }
        var current = 0
        while (byDate[cursor]?.goalReached == true) {
            current++
            cursor = cursor.minusDays(1)
        }

        return HydrationStats(
            averageMl = average,
            goalDays = goalDays,
            currentStreak = current,
            bestStreak = best,
            totalDays = sorted.size,
        )
    }
}
