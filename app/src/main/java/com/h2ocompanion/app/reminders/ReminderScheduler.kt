package com.h2ocompanion.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.h2ocompanion.app.data.HydrationRepository
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.domain.ReminderPlanner
import com.h2ocompanion.app.domain.UserSettings
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderScheduler(
    private val context: Context,
    private val preferences: UserPreferences,
    private val repository: HydrationRepository,
    private val notificationHelper: NotificationHelper,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    suspend fun scheduleAll() {
        val settings = preferences.settingsOnce()
        if (!settings.onboardingComplete) {
            cancelAll()
            return
        }
        if (settings.reminderEnabled) {
            if (repository.isTodayGoalReached()) {
                onGoalReached(settings)
            } else {
                scheduleNextReminder(settings)
            }
        } else {
            cancelReminder()
        }
        if (settings.dailySummaryEnabled) {
            scheduleSummary(settings)
        } else {
            cancelSummary()
        }
    }

    suspend fun scheduleNextReminder(settings: UserSettings, now: LocalDateTime = LocalDateTime.now()) {
        if (!settings.reminderEnabled) {
            cancelReminder()
            return
        }
        val next = ReminderPlanner.nextReminder(
            now = now,
            start = settings.reminderStart,
            end = settings.reminderEnd,
            intervalMinutes = settings.reminderIntervalMinutes,
        )
        setAlarm(
            receiver = ReminderReceiver::class.java,
            requestCode = REQUEST_REMINDER,
            action = ACTION_REMINDER,
            triggerAtMillis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            extraSnooze = false,
        )
    }

    suspend fun scheduleSummary(settings: UserSettings, now: LocalDateTime = LocalDateTime.now()) {
        if (!settings.dailySummaryEnabled) {
            cancelSummary()
            return
        }
        val next = ReminderPlanner.nextSummary(now, settings.dailySummaryTime)
        setAlarm(
            receiver = DailySummaryReceiver::class.java,
            requestCode = REQUEST_SUMMARY,
            action = ACTION_SUMMARY,
            triggerAtMillis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            extraSnooze = false,
        )
    }

    suspend fun scheduleSnooze() {
        val trigger = LocalDateTime.now().plusMinutes(UserSettings.SNOOZE_MINUTES.toLong())
        setAlarm(
            receiver = ReminderReceiver::class.java,
            requestCode = REQUEST_REMINDER,
            action = ACTION_REMINDER,
            triggerAtMillis = trigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            extraSnooze = true,
        )
    }

    suspend fun onGoalReached(settings: UserSettings) {
        notificationHelper.cancelReminder()
        cancelReminder()
        if (!settings.reminderEnabled) return
        val next = ReminderPlanner.firstReminderOfNextWindow(
            now = LocalDateTime.now(),
            start = settings.reminderStart,
            end = settings.reminderEnd,
            intervalMinutes = settings.reminderIntervalMinutes,
        )
        setAlarm(
            receiver = ReminderReceiver::class.java,
            requestCode = REQUEST_REMINDER,
            action = ACTION_REMINDER,
            triggerAtMillis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            extraSnooze = false,
        )
    }

    suspend fun rescheduleAfterIntake(settings: UserSettings) {
        if (repository.isTodayGoalReached()) {
            onGoalReached(settings)
        } else {
            scheduleNextReminder(settings)
        }
    }

    fun cancelReminder() {
        cancel(ReminderReceiver::class.java, REQUEST_REMINDER, ACTION_REMINDER)
        notificationHelper.cancelReminder()
    }

    fun cancelSummary() {
        cancel(DailySummaryReceiver::class.java, REQUEST_SUMMARY, ACTION_SUMMARY)
        notificationHelper.cancelSummary()
    }

    fun cancelAll() {
        cancelReminder()
        cancelSummary()
    }

    private fun setAlarm(
        receiver: Class<*>,
        requestCode: Int,
        action: String,
        triggerAtMillis: Long,
        extraSnooze: Boolean,
    ) {
        val intent = Intent(context, receiver).apply {
            this.action = action
            putExtra(EXTRA_SNOOZE, extraSnooze)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val canExact = alarmManager.canScheduleExactAlarms()
            if (canExact) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancel(receiver: Class<*>, requestCode: Int, action: String) {
        val intent = Intent(context, receiver).setAction(action)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    companion object {
        const val ACTION_REMINDER = "com.h2ocompanion.app.action.REMINDER"
        const val ACTION_SUMMARY = "com.h2ocompanion.app.action.SUMMARY"
        const val EXTRA_SNOOZE = "extra_snooze"
        const val REQUEST_REMINDER = 1001
        private const val REQUEST_SUMMARY = 1002
    }
}
