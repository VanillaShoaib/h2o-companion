package com.h2ocompanion.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.h2ocompanion.app.H2OApplication
import com.h2ocompanion.app.domain.ReminderPlanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = (context.applicationContext as H2OApplication).container
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = container.userPreferences.settingsOnce()
                if (!settings.onboardingComplete) {
                    container.reminderScheduler.cancelAll()
                    return@launch
                }
                if (!settings.reminderEnabled) {
                    container.reminderScheduler.cancelReminder()
                    return@launch
                }
                val today = container.hydrationRepository.todayDataOnce()
                val now = LocalDateTime.now()
                val isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_SNOOZE, false)
                val withinWindow = ReminderPlanner.isWithinWindow(
                    now,
                    settings.reminderStart,
                    settings.reminderEnd,
                )
                val lastIntake = container.hydrationRepository.lastIntakeMillis()
                val drankRecently = lastIntake != null &&
                    System.currentTimeMillis() - lastIntake < 20 * 60 * 1_000L

                if (today.goalReached) {
                    container.reminderScheduler.onGoalReached(settings)
                } else {
                    if ((isSnooze || withinWindow) && !drankRecently) {
                        container.notificationHelper.showReminder(settings, today)
                    }
                    container.reminderScheduler.scheduleNextReminder(settings)
                }
                if (settings.dailySummaryEnabled) {
                    container.reminderScheduler.scheduleSummary(settings)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class DailySummaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = (context.applicationContext as H2OApplication).container
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = container.userPreferences.settingsOnce()
                if (!settings.onboardingComplete) {
                    container.reminderScheduler.cancelAll()
                    return@launch
                }
                if (!settings.dailySummaryEnabled) {
                    container.reminderScheduler.cancelSummary()
                    return@launch
                }
                val today = container.hydrationRepository.todayDataOnce()
                container.notificationHelper.showSummary(settings, today)
                container.reminderScheduler.scheduleSummary(settings)
            } finally {
                pending.finish()
            }
        }
    }
}

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val container = (context.applicationContext as H2OApplication).container
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = container.userPreferences.settingsOnce()
                if (!settings.onboardingComplete) {
                    container.reminderScheduler.cancelAll()
                    container.notificationHelper.cancelAll()
                    return@launch
                }
                when (intent.action) {
                    ACTION_LOG_WATER -> {
                        val amount = intent.getIntExtra(
                            EXTRA_AMOUNT_ML,
                            settings.notificationQuickMl,
                        ).coerceIn(1, 5_000)
                        container.hydrationRepository.addWater(amount, "notification")
                        container.notificationHelper.cancelReminder()
                        container.reminderScheduler.rescheduleAfterIntake(settings)
                    }

                    ACTION_SNOOZE -> {
                        container.notificationHelper.cancelReminder()
                        if (settings.reminderEnabled) {
                            container.reminderScheduler.scheduleSnooze()
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOG_WATER = "com.h2ocompanion.app.action.LOG_WATER"
        const val ACTION_SNOOZE = "com.h2ocompanion.app.action.SNOOZE"
        const val EXTRA_AMOUNT_ML = "extra_amount_ml"
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!supported) return

        val pending = goAsync()
        val container = (context.applicationContext as H2OApplication).container
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                container.reminderScheduler.scheduleAll()
                container.hydrationRepository.ensureTodayGoal()
            } finally {
                pending.finish()
            }
        }
    }
}
