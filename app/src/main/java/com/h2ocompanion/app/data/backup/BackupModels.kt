package com.h2ocompanion.app.data.backup

import android.net.Uri
import com.h2ocompanion.app.domain.ActivityLevel
import com.h2ocompanion.app.domain.Climate
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.QuickAddOption
import com.h2ocompanion.app.domain.ThemeMode
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.UserSettings
import kotlinx.serialization.Serializable

const val BACKUP_SCHEMA_VERSION = 1

@Serializable
data class BackupEnvelope(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val app: String = "H2O Companion",
    val exportedAt: String,
    val settings: BackupSettings,
    val entries: List<BackupEntry>,
    val goals: List<BackupGoal>,
)

@Serializable
data class BackupSettings(
    val onboardingComplete: Boolean = true,
    val name: String = "",
    val weightKg: Double = 70.0,
    val activity: String = "MODERATE",
    val climate: String = "TEMPERATE",
    val unitSystem: String = "METRIC",
    val goalOverrideMl: Int? = null,
    val quickAddOptions: List<QuickAddOption> = QuickAddDefaults.OPTIONS,
    val notificationQuickMl: Int = QuickAddDefaults.NOTIFICATION_ML,
    val reminderEnabled: Boolean = false,
    val reminderIntervalMinutes: Int = 60,
    val reminderStartMinute: Int = 480,
    val reminderEndMinute: Int = 1_260,
    val snoozeMinutes: Int = 15,
    val dailySummaryEnabled: Boolean = true,
    val dailySummaryMinute: Int = 1_230,
    val themeMode: String = "SYSTEM",
    val dynamicColor: Boolean = true,
    val readArticleIds: List<String> = emptyList(),
)

@Serializable
data class BackupEntry(
    val amountMl: Int,
    val timestampMillis: Long,
    val epochDay: Long,
    val source: String = "manual",
)

@Serializable
data class BackupGoal(
    val epochDay: Long,
    val targetMl: Int,
    val isManual: Boolean = false,
)

data class ImportPreview(
    val uri: Uri,
    val entryCount: Int,
    val goalCount: Int,
    val exportedAt: String,
    val name: String,
    val firstDay: String?,
    val lastDay: String?,
)

fun BackupSettings.toUserSettings(): UserSettings = UserSettings(
    onboardingComplete = onboardingComplete,
    name = name.take(60),
    weightKg = weightKg.coerceIn(30.0, 250.0),
    activity = runCatching { ActivityLevel.valueOf(activity) }.getOrDefault(ActivityLevel.MODERATE),
    climate = runCatching { Climate.valueOf(climate) }.getOrDefault(Climate.TEMPERATE),
    unitSystem = runCatching { UnitSystem.valueOf(unitSystem) }.getOrDefault(UnitSystem.METRIC),
    goalOverrideMl = goalOverrideMl?.let(GoalCalculator::normalizeManualGoal),
    quickAddOptions = QuickAddDefaults.sanitize(quickAddOptions),
    notificationQuickMl = notificationQuickMl
        .coerceIn(QuickAddDefaults.MIN_ML, QuickAddDefaults.MAX_ML),
    reminderEnabled = reminderEnabled,
    reminderIntervalMinutes = reminderIntervalMinutes.coerceIn(30, 120),
    reminderStartMinute = reminderStartMinute.coerceIn(0, 1_439),
    reminderEndMinute = reminderEndMinute.coerceIn(0, 1_439),
    snoozeMinutes = UserSettings.SNOOZE_MINUTES,
    dailySummaryEnabled = dailySummaryEnabled,
    dailySummaryMinute = dailySummaryMinute.coerceIn(0, 1_439),
    themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
    dynamicColor = dynamicColor,
    readArticleIds = readArticleIds.take(500).toSet(),
)

fun UserSettings.toBackupSettings(): BackupSettings = BackupSettings(
    onboardingComplete = onboardingComplete,
    name = name,
    weightKg = weightKg,
    activity = activity.name,
    climate = climate.name,
    unitSystem = unitSystem.name,
    goalOverrideMl = goalOverrideMl,
    quickAddOptions = QuickAddDefaults.sanitize(quickAddOptions),
    notificationQuickMl = notificationQuickMl,
    reminderEnabled = reminderEnabled,
    reminderIntervalMinutes = reminderIntervalMinutes,
    reminderStartMinute = reminderStartMinute,
    reminderEndMinute = reminderEndMinute,
    snoozeMinutes = snoozeMinutes,
    dailySummaryEnabled = dailySummaryEnabled,
    dailySummaryMinute = dailySummaryMinute,
    themeMode = themeMode.name,
    dynamicColor = dynamicColor,
    readArticleIds = readArticleIds.sorted(),
)
