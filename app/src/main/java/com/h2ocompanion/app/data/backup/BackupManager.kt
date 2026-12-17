package com.h2ocompanion.app.data.backup

import android.content.Context
import android.net.Uri
import com.h2ocompanion.app.data.HydrationRepository
import com.h2ocompanion.app.data.local.DailyGoalEntity
import com.h2ocompanion.app.data.local.WaterEntryEntity
import com.h2ocompanion.app.data.prefs.UserPreferences
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BackupManager(
    private val context: Context,
    private val repository: HydrationRepository,
    private val preferences: UserPreferences,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun export(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = preferences.settingsOnce()
            val entries = repository.allEntries().map {
                BackupEntry(
                    amountMl = it.amountMl,
                    timestampMillis = it.timestampMillis,
                    epochDay = it.epochDay,
                    source = it.source,
                )
            }
            val goals = repository.allGoals().map {
                BackupGoal(
                    epochDay = it.epochDay,
                    targetMl = it.targetMl,
                    isManual = it.isManual,
                )
            }
            require(entries.size <= MAX_ENTRIES) { "There is too much history for a single backup file." }
            require(goals.size <= MAX_GOALS) { "There are too many daily goals for a single backup file." }
            val backup = BackupEnvelope(
                exportedAt = Instant.now().toString(),
                settings = settings.toBackupSettings(),
                entries = entries,
                goals = goals,
            )
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("Could not open the selected file for writing.")
            output.bufferedWriter().use { it.write(json.encodeToString(BackupEnvelope.serializer(), backup)) }
        }
    }

    suspend fun inspect(uri: Uri): Result<ImportPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = read(uri)
            val dates = backup.entries.map { it.epochDay }
            ImportPreview(
                uri = uri,
                entryCount = backup.entries.size,
                goalCount = backup.goals.size,
                exportedAt = formatExportedAt(backup.exportedAt),
                name = backup.settings.name.ifBlank { "Unnamed profile" }.take(60),
                firstDay = dates.minOrNull()?.let { LocalDate.ofEpochDay(it).toString() },
                lastDay = dates.maxOrNull()?.let { LocalDate.ofEpochDay(it).toString() },
            )
        }
    }

    suspend fun apply(uri: Uri): Result<ImportPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val backup = read(uri)
            val entries = backup.entries.map {
                WaterEntryEntity(
                    amountMl = it.amountMl,
                    timestampMillis = it.timestampMillis,
                    epochDay = it.epochDay,
                    source = it.source.take(30),
                )
            }
            val goals = backup.goals.map {
                DailyGoalEntity(
                    epochDay = it.epochDay,
                    targetMl = it.targetMl,
                    isManual = it.isManual,
                )
            }
            repository.replaceAll(entries, goals)
            preferences.replaceAll(backup.settings.toUserSettings())
            repository.refreshTodayGoal()
            val dates = backup.entries.map { it.epochDay }
            ImportPreview(
                uri = uri,
                entryCount = backup.entries.size,
                goalCount = backup.goals.size,
                exportedAt = formatExportedAt(backup.exportedAt),
                name = backup.settings.name.ifBlank { "Unnamed profile" }.take(60),
                firstDay = dates.minOrNull()?.let { LocalDate.ofEpochDay(it).toString() },
                lastDay = dates.maxOrNull()?.let { LocalDate.ofEpochDay(it).toString() },
            )
        }
    }

    private fun read(uri: Uri): BackupEnvelope {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("Could not open the selected file.")
        val text = input.bufferedReader().use { reader ->
            val buffer = CharArray(8_192)
            val builder = StringBuilder()
            var read: Int
            while (reader.read(buffer).also { read = it } > 0) {
                builder.append(buffer, 0, read)
                if (builder.length > 12_000_000) error("This backup is too large to import.")
            }
            builder.toString()
        }
        val backup = json.decodeFromString(BackupEnvelope.serializer(), text)
        validate(backup)
        return backup
    }

    private fun validate(backup: BackupEnvelope) {
        require(backup.schemaVersion in 1..BACKUP_SCHEMA_VERSION) {
            "This backup was created by a newer version of H2O Companion."
        }
        require(backup.entries.size <= MAX_ENTRIES) { "This backup contains too many entries." }
        require(backup.goals.size <= MAX_GOALS) { "This backup contains too many goals." }
        backup.entries.forEach { entry ->
            require(entry.amountMl in 1..5_000) { "A water entry has an invalid amount." }
            require(entry.epochDay in 0..100_000) { "A water entry has an invalid date." }
            require(entry.timestampMillis > 0) { "A water entry has an invalid timestamp." }
        }
        backup.goals.forEach { goal ->
            require(goal.targetMl in 500..8_000) { "A daily goal has an invalid amount." }
            require(goal.epochDay in 0..100_000) { "A daily goal has an invalid date." }
        }
        require(backup.settings.weightKg in 20.0..300.0) { "The profile weight is out of range." }
        require(backup.settings.quickAddOptions.size in 1..QuickAddDefaults.MAX_OPTIONS) {
            "The quick add list is invalid."
        }
        backup.settings.quickAddOptions.forEach { option ->
            require(
                option.label.isNotBlank() &&
                    option.label.length <= QuickAddDefaults.MAX_LABEL_LENGTH,
            ) { "A quick add label is invalid." }
            require(option.amountMl in QuickAddDefaults.MIN_ML..QuickAddDefaults.MAX_ML) {
                "A quick add amount is invalid."
            }
        }
        require(backup.settings.notificationQuickMl in QuickAddDefaults.MIN_ML..QuickAddDefaults.MAX_ML) {
            "The notification quick log amount is invalid."
        }
        require(backup.settings.reminderIntervalMinutes in 30..120) { "The reminder interval is invalid." }
        require(backup.settings.reminderStartMinute in 0..1_439) { "The reminder start time is invalid." }
        require(backup.settings.reminderEndMinute in 0..1_439) { "The reminder end time is invalid." }
        require(backup.settings.reminderEndMinute != backup.settings.reminderStartMinute) {
            "The reminder window must use two different times."
        }
        require(runCatching { ThemeMode.valueOf(backup.settings.themeMode) }.isSuccess) {
            "The theme setting is invalid."
        }
    }

    private companion object {
        const val MAX_ENTRIES = 50_000
        const val MAX_GOALS = 10_000
    }

    private fun formatExportedAt(value: String): String = runCatching {
        Instant.parse(value)
            .atZone(ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a"))
    }.getOrDefault(value.take(40))
}
