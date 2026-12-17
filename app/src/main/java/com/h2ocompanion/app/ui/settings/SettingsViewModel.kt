package com.h2ocompanion.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.h2ocompanion.app.AppContainer
import com.h2ocompanion.app.data.backup.ImportPreview
import com.h2ocompanion.app.domain.ActivityLevel
import com.h2ocompanion.app.domain.Climate
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.QuickAddOption
import com.h2ocompanion.app.domain.ReminderPlanner
import com.h2ocompanion.app.domain.ReminderWindow
import com.h2ocompanion.app.domain.ThemeMode
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsUiState(
    val loading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val todayGoalMl: Int = 0,
    val notificationsEnabled: Boolean = false,
    val exactAlarmsEnabled: Boolean = true,
    val importPreview: ImportPreview? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                container.hydrationRepository.todayFlow(),
                container.userPreferences.settings,
            ) { today, settings -> today to settings }
                .collect { (today, settings) ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            settings = settings,
                            todayGoalMl = today.goalMl,
                        )
                    }
                }
        }
        refreshPermissions()
    }

    fun refreshPermissions() {
        val context = container.appContext
        val notifications = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)
        val exact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        } else {
            true
        }
        _uiState.update {
            it.copy(notificationsEnabled = notifications, exactAlarmsEnabled = exact)
        }
    }

    fun updateProfile(
        name: String,
        weightKg: Double,
        activity: ActivityLevel,
        climate: Climate,
        unitSystem: UnitSystem,
    ) {
        applyChange {
            it.copy(
                name = name.take(60),
                weightKg = weightKg.coerceIn(30.0, 250.0),
                activity = activity,
                climate = climate,
                unitSystem = unitSystem,
            )
        }
    }

    fun setGoalOverride(goalMl: Int?) {
        applyChange {
            it.copy(goalOverrideMl = goalMl?.let(GoalCalculator::normalizeManualGoal))
        }
    }

    fun setUnits(units: UnitSystem) {
        applyChange { it.copy(unitSystem = units) }
    }

    fun updateQuickAddOptions(options: List<QuickAddOption>, notificationQuickMl: Int) {
        applyUiChange {
            it.copy(
                quickAddOptions = QuickAddDefaults.sanitize(options),
                notificationQuickMl = notificationQuickMl
                    .coerceIn(QuickAddDefaults.MIN_ML, QuickAddDefaults.MAX_ML),
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        applyUiChange { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        applyUiChange { it.copy(dynamicColor = enabled) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        applyChange { it.copy(reminderEnabled = enabled) }
    }

    fun setReminderInterval(minutes: Int) {
        applyChange {
            it.copy(
                reminderIntervalMinutes = minutes.coerceIn(
                    ReminderPlanner.MIN_INTERVAL_MINUTES,
                    ReminderPlanner.MAX_INTERVAL_MINUTES,
                ),
            )
        }
    }

    fun setReminderWindow(startMinute: Int, endMinute: Int) {
        val safeStart = startMinute.coerceIn(0, 1_439)
        var safeEnd = endMinute.coerceIn(0, 1_439)
        if (safeEnd == safeStart) {
            safeEnd = (safeStart + 60) % ReminderWindow.MINUTES_PER_DAY
        }
        applyChange {
            it.copy(
                reminderStartMinute = safeStart,
                reminderEndMinute = safeEnd,
            )
        }
    }

    fun setSummaryEnabled(enabled: Boolean) {
        applyChange { it.copy(dailySummaryEnabled = enabled) }
    }

    fun setSummaryTime(minuteOfDay: Int) {
        applyChange { it.copy(dailySummaryMinute = minuteOfDay.coerceIn(0, 1_439)) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            container.backupManager.export(uri)
                .onSuccess { _uiState.update { it.copy(message = "Backup exported successfully.") } }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(message = error.message ?: "The backup could not be exported.")
                    }
                }
            _uiState.update { it.copy(isWorking = false) }
        }
    }

    fun inspectImport(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            container.backupManager.inspect(uri)
                .onSuccess { preview ->
                    _uiState.update { it.copy(importPreview = preview) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(message = error.message ?: "This backup could not be read.")
                    }
                }
            _uiState.update { it.copy(isWorking = false) }
        }
    }

    fun dismissImport() {
        _uiState.update { it.copy(importPreview = null) }
    }

    fun confirmImport() {
        val preview = _uiState.value.importPreview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true, importPreview = null) }
            container.backupManager.apply(preview.uri)
                .onSuccess {
                    container.reminderScheduler.scheduleAll()
                    _uiState.update { state ->
                        state.copy(
                            message = "Backup imported. Local data has been replaced.",
                            isWorking = false,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            message = error.message ?: "This backup could not be imported.",
                            isWorking = false,
                        )
                    }
                }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            runCatching {
                withContext(NonCancellable) {
                    container.reminderScheduler.cancelAll()
                    container.notificationHelper.cancelAll()
                    container.hydrationRepository.clearAllData()
                    container.userPreferences.reset()
                }
            }.onSuccess {
                _uiState.update { it.copy(message = "All local data has been erased.", isWorking = false) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        message = error.message ?: "The data could not be erased.",
                        isWorking = false,
                    )
                }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun applyChange(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            container.userPreferences.update(transform)
            container.hydrationRepository.refreshTodayGoal()
            container.reminderScheduler.scheduleAll()
        }
    }

    private fun applyUiChange(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            container.userPreferences.update(transform)
        }
    }
}
