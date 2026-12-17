package com.h2ocompanion.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.h2ocompanion.app.data.HydrationRepository
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.domain.DaySummary
import com.h2ocompanion.app.domain.HydrationStats
import com.h2ocompanion.app.domain.StatisticsCalculator
import com.h2ocompanion.app.domain.UnitSystem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class InsightsUiState(
    val loading: Boolean = true,
    val rangeDays: Int = 7,
    val days: List<DaySummary> = emptyList(),
    val stats: HydrationStats = HydrationStats(),
    val units: UnitSystem = UnitSystem.METRIC,
)

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    private val repository: HydrationRepository,
    preferences: UserPreferences,
) : ViewModel() {
    private val range = MutableStateFlow(7)

    val uiState: StateFlow<InsightsUiState> = range.flatMapLatest { days ->
        combine(
            repository.historyFlow(days),
            preferences.settings,
        ) { history, settings ->
            InsightsUiState(
                loading = false,
                rangeDays = days,
                days = history,
                stats = StatisticsCalculator.calculate(history, LocalDate.now()),
                units = settings.unitSystem,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState(),
    )

    fun setRange(days: Int) {
        range.value = days
    }
}
