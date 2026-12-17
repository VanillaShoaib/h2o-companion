package com.h2ocompanion.app.domain

import kotlin.math.roundToInt

object GoalCalculator {
    const val MIN_ML = 1_500
    const val MAX_ML = 4_000
    const val MIN_MANUAL_ML = 1_000
    const val MAX_MANUAL_ML = 6_000
    const val DEFAULT_WEIGHT_KG = 70.0
    const val WAKE_BASELINE_MINUTES = 13 * 60

    fun breakdown(
        weightKg: Double,
        activity: ActivityLevel,
        climate: Climate,
        wakeWindowMinutes: Int = UserSettings.DEFAULT_WAKE_WINDOW_MINUTES,
    ): GoalBreakdown {
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        val safeWakeMinutes = wakeWindowMinutes.coerceIn(0, 24 * 60)
        val wakeAdjustment = if (safeWakeMinutes == 0) {
            0
        } else {
            val hours = safeWakeMinutes / 60.0
            ((hours - WAKE_BASELINE_MINUTES / 60.0) * 50.0)
                .roundToInt()
                .coerceIn(-200, 200)
        }
        val rawBase = safeWeight * 35.0
        val rawTotal = rawBase + activity.adjustmentMl + climate.adjustmentMl + wakeAdjustment
        val clamped = rawTotal.coerceIn(MIN_ML.toDouble(), MAX_ML.toDouble())
        val rounded = ((clamped / 50.0).roundToInt() * 50).coerceIn(MIN_ML, MAX_ML)
        return GoalBreakdown(
            baseMl = (rawBase / 50.0).roundToInt() * 50,
            activityAdjustmentMl = activity.adjustmentMl,
            climateAdjustmentMl = climate.adjustmentMl,
            wakeAdjustmentMl = wakeAdjustment,
            calculatedMl = rounded,
            wasClamped = rawTotal < MIN_ML || rawTotal > MAX_ML,
        )
    }

    fun calculate(
        weightKg: Double,
        activity: ActivityLevel,
        climate: Climate,
        wakeWindowMinutes: Int = UserSettings.DEFAULT_WAKE_WINDOW_MINUTES,
    ): Int = breakdown(weightKg, activity, climate, wakeWindowMinutes).calculatedMl

    fun resolveGoal(settings: UserSettings): Int =
        settings.goalOverrideMl?.coerceIn(MIN_MANUAL_ML, MAX_MANUAL_ML)
            ?: calculate(
                settings.weightKg,
                settings.activity,
                settings.climate,
                settings.wakeWindowMinutes,
            )

    fun normalizeManualGoal(value: Int): Int =
        (value.coerceIn(MIN_MANUAL_ML, MAX_MANUAL_ML) / 50) * 50
}
