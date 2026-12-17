package com.h2ocompanion.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.h2ocompanion.app.AppContainer
import com.h2ocompanion.app.ui.insights.InsightsViewModel
import com.h2ocompanion.app.ui.learn.LearnViewModel
import com.h2ocompanion.app.ui.settings.SettingsViewModel
import com.h2ocompanion.app.ui.today.TodayViewModel

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(TodayViewModel::class.java) -> TodayViewModel(
            container.hydrationRepository,
            container.userPreferences,
            container.reminderScheduler,
        )

        modelClass.isAssignableFrom(InsightsViewModel::class.java) -> InsightsViewModel(
            container.hydrationRepository,
            container.userPreferences,
        )

        modelClass.isAssignableFrom(LearnViewModel::class.java) -> LearnViewModel(
            container.contentRepository,
            container.userPreferences,
        )

        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container)

        else -> error("Unknown ViewModel class: ${modelClass.name}")
    } as T
}
