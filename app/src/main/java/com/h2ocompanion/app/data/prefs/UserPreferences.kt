package com.h2ocompanion.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.h2ocompanion.app.domain.ActivityLevel
import com.h2ocompanion.app.domain.Climate
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.QuickAddOption
import com.h2ocompanion.app.domain.ReminderPlanner
import com.h2ocompanion.app.domain.ThemeMode
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "h2o_companion_settings")

class UserPreferences(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val name = stringPreferencesKey("name")
        val weightKg = floatPreferencesKey("weight_kg")
        val activity = stringPreferencesKey("activity")
        val climate = stringPreferencesKey("climate")
        val unitSystem = stringPreferencesKey("unit_system")
        val goalOverrideMl = intPreferencesKey("goal_override_ml")
        val quickAddOptions = stringPreferencesKey("quick_add_options")
        val notificationQuickMl = intPreferencesKey("notification_quick_ml")
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val reminderIntervalMinutes = intPreferencesKey("reminder_interval_minutes")
        val reminderStartMinute = intPreferencesKey("reminder_start_minute")
        val reminderEndMinute = intPreferencesKey("reminder_end_minute")
        val snoozeMinutes = intPreferencesKey("snooze_minutes")
        val dailySummaryEnabled = booleanPreferencesKey("daily_summary_enabled")
        val dailySummaryMinute = intPreferencesKey("daily_summary_minute")
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val readArticleIds = stringSetPreferencesKey("read_article_ids")
    }

    val settings: Flow<UserSettings> = context.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::readSettings)

    suspend fun settingsOnce(): UserSettings = settings.first()

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.dataStore.edit { preferences ->
            writeSettings(preferences, transform(readSettings(preferences)))
        }
    }

    suspend fun completeOnboarding(settings: UserSettings) {
        update { settings.copy(onboardingComplete = true) }
    }

    suspend fun replaceAll(settings: UserSettings) {
        update { settings }
    }

    suspend fun markArticleRead(articleId: String) {
        update { it.copy(readArticleIds = it.readArticleIds + articleId) }
    }

    suspend fun reset() {
        context.dataStore.edit { it.clear() }
    }

    private fun readSettings(preferences: Preferences): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            onboardingComplete = preferences[Keys.onboardingComplete] ?: defaults.onboardingComplete,
            name = preferences[Keys.name] ?: defaults.name,
            weightKg = (preferences[Keys.weightKg] ?: defaults.weightKg.toFloat()).toDouble(),
            activity = preferences[Keys.activity]
                ?.let { runCatching { ActivityLevel.valueOf(it) }.getOrNull() }
                ?: defaults.activity,
            climate = preferences[Keys.climate]
                ?.let { runCatching { Climate.valueOf(it) }.getOrNull() }
                ?: defaults.climate,
            unitSystem = preferences[Keys.unitSystem]
                ?.let { runCatching { UnitSystem.valueOf(it) }.getOrNull() }
                ?: defaults.unitSystem,
            goalOverrideMl = preferences[Keys.goalOverrideMl]
                ?.takeIf { it >= 1_000 }
                ?.let(GoalCalculator::normalizeManualGoal),
            quickAddOptions = decodeQuickAddOptions(preferences[Keys.quickAddOptions]),
            notificationQuickMl = (preferences[Keys.notificationQuickMl]
                ?: defaults.notificationQuickMl)
                .coerceIn(QuickAddDefaults.MIN_ML, QuickAddDefaults.MAX_ML),
            reminderEnabled = preferences[Keys.reminderEnabled] ?: defaults.reminderEnabled,
            reminderIntervalMinutes = (preferences[Keys.reminderIntervalMinutes]
                ?: defaults.reminderIntervalMinutes)
                .coerceIn(ReminderPlanner.MIN_INTERVAL_MINUTES, ReminderPlanner.MAX_INTERVAL_MINUTES),
            reminderStartMinute = (preferences[Keys.reminderStartMinute]
                ?: defaults.reminderStartMinute).coerceIn(0, 1_439),
            reminderEndMinute = (preferences[Keys.reminderEndMinute]
                ?: defaults.reminderEndMinute).coerceIn(0, 1_439),
            snoozeMinutes = UserSettings.SNOOZE_MINUTES,
            dailySummaryEnabled = preferences[Keys.dailySummaryEnabled]
                ?: defaults.dailySummaryEnabled,
            dailySummaryMinute = (preferences[Keys.dailySummaryMinute]
                ?: defaults.dailySummaryMinute).coerceIn(0, 1_439),
            themeMode = preferences[Keys.themeMode]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: defaults.themeMode,
            dynamicColor = preferences[Keys.dynamicColor] ?: defaults.dynamicColor,
            readArticleIds = preferences[Keys.readArticleIds] ?: emptySet(),
        )
    }

    private fun writeSettings(preferences: MutablePreferences, settings: UserSettings) {
        preferences[Keys.onboardingComplete] = settings.onboardingComplete
        preferences[Keys.name] = settings.name
        preferences[Keys.weightKg] = settings.weightKg.toFloat()
        preferences[Keys.activity] = settings.activity.name
        preferences[Keys.climate] = settings.climate.name
        preferences[Keys.unitSystem] = settings.unitSystem.name
        preferences[Keys.goalOverrideMl] = settings.goalOverrideMl ?: 0
        preferences[Keys.quickAddOptions] = encodeQuickAddOptions(settings.quickAddOptions)
        preferences[Keys.notificationQuickMl] = settings.notificationQuickMl
        preferences[Keys.reminderEnabled] = settings.reminderEnabled
        preferences[Keys.reminderIntervalMinutes] = settings.reminderIntervalMinutes
        preferences[Keys.reminderStartMinute] = settings.reminderStartMinute
        preferences[Keys.reminderEndMinute] = settings.reminderEndMinute
        preferences[Keys.snoozeMinutes] = UserSettings.SNOOZE_MINUTES
        preferences[Keys.dailySummaryEnabled] = settings.dailySummaryEnabled
        preferences[Keys.dailySummaryMinute] = settings.dailySummaryMinute
        preferences[Keys.themeMode] = settings.themeMode.name
        preferences[Keys.dynamicColor] = settings.dynamicColor
        preferences[Keys.readArticleIds] = settings.readArticleIds
    }

    private fun encodeQuickAddOptions(options: List<QuickAddOption>): String =
        json.encodeToString(
            ListSerializer(QuickAddOption.serializer()),
            QuickAddDefaults.sanitize(options),
        )

    private fun decodeQuickAddOptions(raw: String?): List<QuickAddOption> {
        if (raw.isNullOrBlank()) return QuickAddDefaults.OPTIONS
        val decoded = runCatching {
            json.decodeFromString(ListSerializer(QuickAddOption.serializer()), raw)
        }.getOrNull() ?: return QuickAddDefaults.OPTIONS
        return QuickAddDefaults.sanitize(decoded)
    }
}
