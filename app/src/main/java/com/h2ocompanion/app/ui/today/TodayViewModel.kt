package com.h2ocompanion.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.h2ocompanion.app.data.HydrationRepository
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.domain.DailyTips
import com.h2ocompanion.app.domain.HydrationStats
import com.h2ocompanion.app.domain.TodayData
import com.h2ocompanion.app.domain.UserSettings
import com.h2ocompanion.app.domain.WaterEntry
import com.h2ocompanion.app.reminders.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val loading: Boolean = true,
    val today: TodayData = TodayData(),
    val settings: UserSettings = UserSettings(),
    val stats: HydrationStats = HydrationStats(),
    val tip: String = DailyTips.forDate(LocalDate.now()),
)

class TodayViewModel(
    private val repository: HydrationRepository,
    private val preferences: UserPreferences,
    private val scheduler: ReminderScheduler,
) : ViewModel() {

    val uiState: StateFlow<TodayUiState> = combine(
        repository.todayFlow(),
        preferences.settings,
        repository.statsFlow(60),
    ) { today, settings, stats ->
        TodayUiState(
            loading = false,
            today = today,
            settings = settings,
            stats = stats,
            tip = DailyTips.forDate(today.date),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch { repository.ensureTodayGoal() }
    }

    fun addWater(amountMl: Int) {
        if (amountMl <= 0) return
        viewModelScope.launch {
            repository.addWater(amountMl, "manual")
            scheduler.rescheduleAfterIntake(preferences.settingsOnce())
        }
    }

    fun deleteEntry(entry: WaterEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
            scheduler.rescheduleAfterIntake(preferences.settingsOnce())
        }
    }

    fun restoreEntry(entry: WaterEntry) {
        viewModelScope.launch {
            repository.restoreEntry(entry)
            scheduler.rescheduleAfterIntake(preferences.settingsOnce())
        }
    }

    fun refresh() {
        viewModelScope.launch { repository.ensureTodayGoal() }
    }
}
