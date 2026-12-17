package com.h2ocompanion.app

import android.content.Context
import androidx.room.Room
import com.h2ocompanion.app.data.ContentRepository
import com.h2ocompanion.app.data.HydrationRepository
import com.h2ocompanion.app.data.backup.BackupManager
import com.h2ocompanion.app.data.local.AppDatabase
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.reminders.NotificationHelper
import com.h2ocompanion.app.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "h2o_companion.db",
    ).build()

    val userPreferences = UserPreferences(appContext)
    val hydrationRepository = HydrationRepository(database, userPreferences)
    val contentRepository = ContentRepository(appContext)
    val notificationHelper = NotificationHelper(appContext)
    val reminderScheduler = ReminderScheduler(appContext, userPreferences, hydrationRepository, notificationHelper)
    val backupManager = BackupManager(appContext, hydrationRepository, userPreferences)
}
