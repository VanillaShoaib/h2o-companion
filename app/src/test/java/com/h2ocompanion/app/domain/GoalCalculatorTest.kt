package com.h2ocompanion.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalCalculatorTest {
    @Test
    fun defaultProfileUsesWeightAndModerateActivity() {
        val goal = GoalCalculator.calculate(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
        )
        assertEquals(2_950, goal)
    }

    @Test
    fun activityAndClimateAdjustmentsAreAdded() {
        val goal = GoalCalculator.calculate(
            weightKg = 60.0,
            activity = ActivityLevel.LIGHT,
            climate = Climate.WARM,
        )
        assertEquals(2_550, goal)
    }

    @Test
    fun longerWakeWindowAddsASmallAdjustment() {
        val goal = GoalCalculator.calculate(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
            wakeWindowMinutes = 15 * 60,
        )
        assertEquals(3_050, goal)
    }

    @Test
    fun lowEstimateIsClampedToMinimum() {
        val breakdown = GoalCalculator.breakdown(
            weightKg = 30.0,
            activity = ActivityLevel.SEDENTARY,
            climate = Climate.TEMPERATE,
        )
        assertEquals(1_500, breakdown.calculatedMl)
        assertTrue(breakdown.wasClamped)
    }

    @Test
    fun highEstimateIsClampedToMaximum() {
        val breakdown = GoalCalculator.breakdown(
            weightKg = 200.0,
            activity = ActivityLevel.ACTIVE,
            climate = Climate.HOT_HUMID,
        )
        assertEquals(4_000, breakdown.calculatedMl)
        assertTrue(breakdown.wasClamped)
    }

    @Test
    fun settingsGoalIncludesTheAwakeWindow() {
        val settings = UserSettings(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
            reminderStartMinute = 8 * 60,
            reminderEndMinute = 19 * 60,
        )
        assertEquals(2_850, GoalCalculator.resolveGoal(settings))
    }

    @Test
    fun overnightWindowIsIncludedInTheGoal() {
        val settings = UserSettings(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
            reminderStartMinute = 7 * 60,
            reminderEndMinute = 0,
        )
        assertEquals(17 * 60, settings.wakeWindowMinutes)
        assertEquals(3_150, GoalCalculator.resolveGoal(settings))
    }

    @Test
    fun manualGoalWinsOverEstimate() {
        val settings = UserSettings(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
            goalOverrideMl = 3_200,
        )
        assertEquals(3_200, GoalCalculator.resolveGoal(settings))
    }

    @Test
    fun manualGoalIsRoundedAndClamped() {
        assertEquals(3_200, GoalCalculator.normalizeManualGoal(3_201))
        assertEquals(1_000, GoalCalculator.normalizeManualGoal(200))
        assertEquals(6_000, GoalCalculator.normalizeManualGoal(9_000))
    }

    @Test
    fun typicalBreakdownIsNotClamped() {
        val breakdown = GoalCalculator.breakdown(
            weightKg = 70.0,
            activity = ActivityLevel.MODERATE,
            climate = Climate.TEMPERATE,
        )
        assertFalse(breakdown.wasClamped)
        assertEquals(2_450, breakdown.baseMl)
        assertEquals(500, breakdown.activityAdjustmentMl)
        assertEquals(0, breakdown.climateAdjustmentMl)
        assertEquals(0, breakdown.wakeAdjustmentMl)
    }
}
