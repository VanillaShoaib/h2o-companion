package com.h2ocompanion.app

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class H2OApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.createChannels()
        container.applicationScope.launch {
            val settings = container.userPreferences.settings.first()
            if (settings.onboardingComplete) {
                container.hydrationRepository.ensureTodayGoal()
                container.reminderScheduler.scheduleAll()
            }
        }
    }
}
