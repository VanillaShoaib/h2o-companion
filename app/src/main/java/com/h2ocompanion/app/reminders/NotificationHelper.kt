package com.h2ocompanion.app.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.h2ocompanion.app.MainActivity
import com.h2ocompanion.app.R
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.TodayData
import com.h2ocompanion.app.domain.UserSettings

class NotificationHelper(private val context: Context) {

    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Hydration reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Gentle reminders to drink water through your active window."
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 140, 220)
            setShowBadge(true)
        }

        val summary = NotificationChannel(
            CHANNEL_SUMMARY,
            "Daily hydration summary",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "A once-a-day recap of how your hydration went."
        }

        manager.createNotificationChannels(listOf(reminders, summary))
    }

    fun showReminder(settings: UserSettings, today: TodayData): Boolean {
        if (!canNotify()) return false
        val remaining = today.remainingMl
        val units = settings.unitSystem
        val title = when {
            remaining <= 0 -> "Daily goal reached"
            remaining <= 400 -> "Almost there. A few sips to go."
            else -> "Time to hydrate"
        }
        val text = when {
            today.goalMl <= 0 -> "A glass of water now is a small win."
            remaining <= 0 -> "You reached today's goal. Keep sipping if you're thirsty."
            else -> "You're ${Formatters.formatVolume(remaining, units)} away from today's goal."
        }
        val quickMl = settings.notificationQuickMl
            .coerceIn(QuickAddDefaults.MIN_ML, QuickAddDefaults.MAX_ML)
        val quickLabel = "Log ${Formatters.formatVolume(quickMl, units)}"

        val logIntent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(NotificationActionReceiver.ACTION_LOG_WATER)
            .putExtra(NotificationActionReceiver.EXTRA_AMOUNT_ML, quickMl)
        val logPending = PendingIntent.getBroadcast(
            context,
            REQUEST_LOG,
            logIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java)
            .setAction(NotificationActionReceiver.ACTION_SNOOZE)
        val snoozePending = PendingIntent.getBroadcast(
            context,
            REQUEST_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_water)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(R.drawable.ic_stat_water, quickLabel, logPending)
            .addAction(0, "Snooze ${UserSettings.SNOOZE_MINUTES} min", snoozePending)
            .build()

        return notify(NOTIFICATION_ID_REMINDER, notification)
    }

    fun showSummary(settings: UserSettings, today: TodayData): Boolean {
        if (!canNotify()) return false
        val units = settings.unitSystem
        val goal = today.goalMl.coerceAtLeast(1)
        val percent = Formatters.percent(today.consumedMl.toFloat() / goal)
        val title = if (today.goalReached) "Daily goal reached" else "Your hydration today"
        val text = if (today.goalReached) {
            "You drank ${Formatters.formatVolume(today.consumedMl, units)}, which is ${percent}% of your goal."
        } else {
            "You drank ${Formatters.formatVolume(today.consumedMl, units)} of " +
                "${Formatters.formatVolume(today.goalMl, units)} (${percent}%)."
        }
        val tagline = context.getString(R.string.app_tagline)

        val notification = NotificationCompat.Builder(context, CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_stat_water)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(tagline)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$text\n\n$tagline"))
            .setContentIntent(contentIntent())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        return notify(NOTIFICATION_ID_SUMMARY, notification)
    }

    fun cancelReminder() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_REMINDER)
    }

    fun cancelSummary() {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_SUMMARY)
    }

    fun cancelAll() {
        NotificationManagerCompat.from(context).cancelAll()
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun notify(id: Int, notification: android.app.Notification): Boolean = try {
        NotificationManagerCompat.from(context).notify(id, notification)
        true
    } catch (_: SecurityException) {
        false
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CONTENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_REMINDERS = "hydration_reminders"
        const val CHANNEL_SUMMARY = "daily_summary"
        const val NOTIFICATION_ID_REMINDER = 101
        const val NOTIFICATION_ID_SUMMARY = 102
        private const val REQUEST_CONTENT = 501
        private const val REQUEST_LOG = 502
        private const val REQUEST_SNOOZE = 503
    }
}
