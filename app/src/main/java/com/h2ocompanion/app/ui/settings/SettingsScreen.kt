package com.h2ocompanion.app.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.h2ocompanion.app.BuildConfig
import com.h2ocompanion.app.R
import com.h2ocompanion.app.domain.ActivityLevel
import com.h2ocompanion.app.domain.Climate
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.QuickAddDefaults
import com.h2ocompanion.app.domain.QuickAddOption
import com.h2ocompanion.app.domain.ReminderWindow
import com.h2ocompanion.app.domain.ThemeMode
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.UserSettings
import com.h2ocompanion.app.ui.components.H2OTimePickerDialog
import com.h2ocompanion.app.ui.components.ReminderIntervalSelector
import com.h2ocompanion.app.ui.tryStartActivity
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(factory: androidx.lifecycle.ViewModelProvider.Factory) {
    val viewModel: SettingsViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showQuickAddDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshPermissions() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::inspectImport) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val settings = state.settings
    val units = settings.unitSystem

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Tune your goal, reminders, and privacy preferences.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.isWorking) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            item {
                ProfileCard(
                    settings = settings,
                    onEdit = { showProfileDialog = true },
                )
            }

            item {
                GoalCard(
                    settings = settings,
                    todayGoalMl = state.todayGoalMl,
                    onSetOverride = viewModel::setGoalOverride,
                )
            }

            item {
                RemindersCard(
                    settings = settings,
                    onEnabledChange = viewModel::setReminderEnabled,
                    onIntervalChange = viewModel::setReminderInterval,
                    onWindowChange = viewModel::setReminderWindow,
                    onSummaryEnabledChange = viewModel::setSummaryEnabled,
                    onSummaryTimeChange = viewModel::setSummaryTime,
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                    notificationsEnabled = state.notificationsEnabled,
                )
            }

            item {
                QuickAddCard(
                    settings = settings,
                    onEdit = { showQuickAddDialog = true },
                )
            }

            item {
                AppearanceCard(
                    settings = settings,
                    onThemeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                )
            }

            item {
                PermissionsCard(
                    notificationsEnabled = state.notificationsEnabled,
                    exactAlarmsEnabled = state.exactAlarmsEnabled,
                    onNotificationsClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    },
                    onExactAlarmsClick = { openExactAlarmSettings(context) },
                )
            }

            item {
                DataCard(
                    onExport = {
                        exportLauncher.launch("h2o-companion-backup-${LocalDate.now()}.json")
                    },
                    onImport = {
                        importLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                    onReset = { showResetDialog = true },
                )
            }

            item {
                AboutCard()
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showProfileDialog) {
        ProfileDialog(
            settings = settings,
            onDismiss = { showProfileDialog = false },
            onSave = { name, weight, activity, climate, unitSystem ->
                viewModel.updateProfile(name, weight, activity, climate, unitSystem)
                showProfileDialog = false
            },
        )
    }

    if (showQuickAddDialog) {
        QuickAddDialog(
            settings = settings,
            onDismiss = { showQuickAddDialog = false },
            onSave = { options, notificationQuickMl ->
                viewModel.updateQuickAddOptions(options, notificationQuickMl)
                showQuickAddDialog = false
            },
        )
    }

    state.importPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::dismissImport,
            title = { Text("Replace local data?") },
            text = {
                Column {
                    Text(
                        "Backup for ${preview.name}, exported ${preview.exportedAt}.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${preview.entryCount} water entries and ${preview.goalCount} daily goals.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    preview.firstDay?.let { first ->
                        Text(
                            "Dates: $first to ${preview.lastDay ?: first}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Your current entries, goals, and settings will be replaced. " +
                            "This cannot be undone unless you export a backup first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport) { Text("Replace data") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissImport) { Text("Cancel") }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Erase all data?") },
            text = {
                Text(
                    "This removes every water entry, daily goal, saved article, and setting. " +
                        "The app will return to onboarding. Export a backup first if you may want this data later.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllData()
                    },
                ) {
                    Text("Erase everything", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ProfileCard(settings: UserSettings, onEdit: () -> Unit) {
    SettingsSection(
        title = "Your profile",
        icon = Icons.Rounded.Person,
    ) {
        Text(
            if (settings.name.isBlank()) "No name set" else settings.name,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "${Formatters.weightValue(settings.weightKg, settings.unitSystem)} " +
                "${Formatters.weightUnit(settings.unitSystem)} · ${settings.activity.label} · ${settings.climate.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("Edit profile")
        }
    }
}

@Composable
private fun GoalCard(
    settings: UserSettings,
    todayGoalMl: Int,
    onSetOverride: (Int?) -> Unit,
) {
    val calculated = GoalCalculator.calculate(
        settings.weightKg,
        settings.activity,
        settings.climate,
        settings.wakeWindowMinutes,
    )
    val overrideEnabled = settings.goalOverrideMl != null
    val effectiveGoal = todayGoalMl.takeIf { it > 0 } ?: calculated
    val displayedGoal = if (overrideEnabled) effectiveGoal else calculated
    var draft by remember(settings.goalOverrideMl, todayGoalMl) {
        mutableFloatStateOf((settings.goalOverrideMl ?: effectiveGoal).toFloat())
    }

    SettingsSection(
        title = "Daily goal",
        icon = Icons.Rounded.WaterDrop,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    Formatters.formatVolume(displayedGoal, settings.unitSystem),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (overrideEnabled) "Custom daily goal" else "Personalized estimate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = overrideEnabled,
                onCheckedChange = { enabled ->
                    onSetOverride(if (enabled) effectiveGoal else null)
                },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Auto estimate: ${Formatters.formatVolume(calculated, settings.unitSystem)} " +
                "from ${Formatters.weightValue(settings.weightKg, settings.unitSystem)} " +
                "${Formatters.weightUnit(settings.unitSystem)}, ${settings.activity.label.lowercase()}, " +
                "${settings.climate.label.lowercase()} conditions, and a " +
                "${Formatters.formatDuration(settings.wakeWindowMinutes)} active window.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (overrideEnabled) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = Formatters.formatVolume(draft.roundToInt(), settings.unitSystem),
                style = MaterialTheme.typography.titleMedium,
            )
            Slider(
                value = draft,
                onValueChange = { draft = it },
                onValueChangeFinished = { onSetOverride(draft.roundToInt()) },
                valueRange = GoalCalculator.MIN_MANUAL_ML.toFloat()..GoalCalculator.MAX_MANUAL_ML.toFloat(),
                steps = 99,
                modifier = Modifier.semantics {
                    contentDescription = "Custom daily goal"
                    stateDescription = Formatters.formatVolume(draft.roundToInt(), settings.unitSystem)
                },
            )
            Text(
                "Changes apply today and future days. Historical days keep the goal they were logged with.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemindersCard(
    settings: UserSettings,
    onEnabledChange: (Boolean) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onWindowChange: (Int, Int) -> Unit,
    onSummaryEnabledChange: (Boolean) -> Unit,
    onSummaryTimeChange: (Int) -> Unit,
    onRequestNotifications: () -> Unit,
    notificationsEnabled: Boolean,
) {
    var pickerTarget by remember { mutableStateOf<SettingsTimePickerTarget?>(null) }
    SettingsSection(
        title = "Reminders",
        icon = Icons.Rounded.NotificationsActive,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Hydration reminders", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (notificationsEnabled) "Local alerts inside your active window."
                    else "Notifications are currently blocked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (notificationsEnabled) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
                )
            }
            Switch(checked = settings.reminderEnabled, onCheckedChange = onEnabledChange)
        }

        if (settings.reminderEnabled) {
            Spacer(Modifier.height(14.dp))
            Text("Every", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            ReminderIntervalSelector(
                selectedMinutes = settings.reminderIntervalMinutes,
                onSelect = onIntervalChange,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text("Active window", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsTimeButton(
                label = "Starts",
                minute = settings.reminderStartMinute,
                onClick = { pickerTarget = SettingsTimePickerTarget.START },
                modifier = Modifier.weight(1f),
            )
            SettingsTimeButton(
                label = "Ends",
                minute = settings.reminderEndMinute,
                onClick = { pickerTarget = SettingsTimePickerTarget.END },
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            "If the end time is earlier than the start, the window continues past midnight.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (settings.reminderEnabled &&
            settings.wakeWindowMinutes <= settings.reminderIntervalMinutes
        ) {
            Text(
                "This window is shorter than the reminder interval, so some days may have no reminder.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Text(
            "Your active window also shapes the daily goal estimate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (settings.reminderEnabled) {
            Text(
                "Notification snooze: ${UserSettings.SNOOZE_MINUTES} min.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Daily summary", style = MaterialTheme.typography.titleSmall)
                Text(
                    "A recap at ${Formatters.formatTime(settings.dailySummaryMinute)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.dailySummaryEnabled,
                onCheckedChange = onSummaryEnabledChange,
            )
        }
        if (settings.dailySummaryEnabled) {
            TextButton(
                onClick = { pickerTarget = SettingsTimePickerTarget.SUMMARY },
            ) {
                Text("Change summary time")
            }
        }
        if (!notificationsEnabled) {
            OutlinedButton(onClick = onRequestNotifications) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Notification settings")
            }
        }
    }

    pickerTarget?.let { target ->
        H2OTimePickerDialog(
            initialMinute = when (target) {
                SettingsTimePickerTarget.START -> settings.reminderStartMinute
                SettingsTimePickerTarget.END -> settings.reminderEndMinute
                SettingsTimePickerTarget.SUMMARY -> settings.dailySummaryMinute
            },
            title = when (target) {
                SettingsTimePickerTarget.START -> "Set start time"
                SettingsTimePickerTarget.END -> "Set end time"
                SettingsTimePickerTarget.SUMMARY -> "Set summary time"
            },
            onDismiss = { pickerTarget = null },
            onConfirm = { picked ->
                when (target) {
                    SettingsTimePickerTarget.START -> {
                        val end = if (picked == settings.reminderEndMinute) {
                            (picked + 60) % ReminderWindow.MINUTES_PER_DAY
                        } else {
                            settings.reminderEndMinute
                        }
                        onWindowChange(picked, end)
                    }

                    SettingsTimePickerTarget.END -> {
                        val start = if (picked == settings.reminderStartMinute) {
                            (picked - 60 + ReminderWindow.MINUTES_PER_DAY) %
                                ReminderWindow.MINUTES_PER_DAY
                        } else {
                            settings.reminderStartMinute
                        }
                        onWindowChange(start, picked)
                    }

                    SettingsTimePickerTarget.SUMMARY -> onSummaryTimeChange(picked)
                }
                pickerTarget = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddCard(
    settings: UserSettings,
    onEdit: () -> Unit,
) {
    val units = settings.unitSystem
    SettingsSection(
        title = "Quick add",
        icon = Icons.Rounded.LocalDrink,
    ) {
        Text(
            "Buttons on Today",
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            settings.quickAddOptions.forEach { option ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(option.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            Formatters.formatVolume(option.amountMl, units),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Notification button", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Logs ${Formatters.formatVolume(settings.notificationQuickMl, units)} from reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Edit")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    settings: UserSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    SettingsSection(
        title = "Appearance",
        icon = Icons.Rounded.Palette,
    ) {
        Text("Theme", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onThemeChange(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dynamic colors", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Use colors from your wallpaper.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }
        }
    }
}

@Composable
private fun PermissionsCard(
    notificationsEnabled: Boolean,
    exactAlarmsEnabled: Boolean,
    onNotificationsClick: () -> Unit,
    onExactAlarmsClick: () -> Unit,
) {
    SettingsSection(
        title = "Permissions",
        icon = Icons.Rounded.Lock,
    ) {
        PermissionStatusRow(
            title = "Notifications",
            subtitle = if (notificationsEnabled) "Allowed" else "Blocked. Local alerts will not appear.",
            granted = notificationsEnabled,
            actionLabel = if (notificationsEnabled) "Manage" else "Allow",
            onClick = onNotificationsClick,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Spacer(Modifier.height(10.dp))
            PermissionStatusRow(
                title = "Exact alarms",
                subtitle = if (exactAlarmsEnabled) "Precise timing is available"
                else "Approximate timing. Reminders may be delayed.",
                granted = exactAlarmsEnabled,
                actionLabel = if (exactAlarmsEnabled) "Manage" else "Allow",
                onClick = onExactAlarmsClick,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Some phone makers apply extra battery restrictions. If reminders are delayed, allow H₂O Companion " +
                "to run unrestricted in system battery settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DataCard(
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    SettingsSection(
        title = "Your data",
        icon = Icons.Rounded.FileDownload,
    ) {
        Text(
            "Everything is stored on this device. Backups are JSON files you choose where to save.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(5.dp))
                Text("Export")
            }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(5.dp))
                Text("Import")
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onReset) {
            Icon(
                Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text("Erase all data", color = MaterialTheme.colorScheme.error)
        }
        Text(
            "Backups contain personal hydration data. Store and share them carefully.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutCard() {
    SettingsSection(
        title = "About",
        icon = Icons.Rounded.WaterDrop,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            Column {
                Text("H₂O Companion", style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Version ${BuildConfig.VERSION_NAME} · Offline-first · No account required",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "H₂O Companion is an educational hydration tool. Its goal estimate and articles are not medical advice. " +
                "If you have a medical condition that affects fluid intake, follow the guidance of your clinician.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Privacy: no internet permission, no analytics, no ads, and no server. Your data leaves the device only " +
                "when you explicitly export it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.AccessTime,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClick) { Text(actionLabel) }
    }
}

@Composable
private fun SettingsTimeButton(
    label: String,
    minute: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(Formatters.formatTime(minute), style = MaterialTheme.typography.titleSmall)
        }
    }
}

private data class QuickAddDraft(
    val label: String,
    val amountText: String,
)

@Composable
private fun QuickAddDialog(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSave: (List<QuickAddOption>, Int) -> Unit,
) {
    val units = settings.unitSystem
    val unitLabel = Formatters.volumeUnit(units)
    val drafts = remember(settings.quickAddOptions, units) {
        mutableStateListOf<QuickAddDraft>().apply {
            settings.quickAddOptions.forEach { option ->
                add(
                    QuickAddDraft(
                        label = option.label,
                        amountText = Formatters.volumeInputValue(option.amountMl, units),
                    ),
                )
            }
        }
    }
    var notificationAmount by rememberSaveable(settings.notificationQuickMl, units) {
        mutableStateOf(Formatters.volumeInputValue(settings.notificationQuickMl, units))
    }
    var error by remember { mutableStateOf<String?>(null) }

    fun resetDefaults() {
        drafts.clear()
        QuickAddDefaults.OPTIONS.forEach { option ->
            drafts.add(
                QuickAddDraft(
                    label = option.label,
                    amountText = Formatters.volumeInputValue(option.amountMl, units),
                ),
            )
        }
        notificationAmount = Formatters.volumeInputValue(QuickAddDefaults.NOTIFICATION_ML, units)
        error = null
    }

    fun save() {
        val options = mutableListOf<QuickAddOption>()
        var problem: String? = null
        for (draft in drafts) {
            val label = draft.label.trim()
            if (label.isBlank()) {
                problem = "Give every quick add button a label."
                break
            }
            if (label.length > QuickAddDefaults.MAX_LABEL_LENGTH) {
                problem = "Keep labels to ${QuickAddDefaults.MAX_LABEL_LENGTH} characters or fewer."
                break
            }
            val amountMl = Formatters.parseVolumeInput(draft.amountText, units)
            if (amountMl == null ||
                amountMl !in QuickAddDefaults.MIN_ML..QuickAddDefaults.MAX_ML
            ) {
                problem = "Amounts must be between " +
                    "${Formatters.formatVolume(QuickAddDefaults.MIN_ML, units)} and " +
                    "${Formatters.formatVolume(QuickAddDefaults.MAX_ML, units)}."
                break
            }
            options.add(QuickAddOption(label = label, amountMl = amountMl))
        }

        val notificationAmountMl = Formatters.parseVolumeInput(notificationAmount, units)
        if (problem == null &&
            (notificationAmountMl == null ||
                notificationAmountMl !in QuickAddDefaults.MIN_ML..QuickAddDefaults.MAX_ML)
        ) {
            problem = "Choose a notification amount between " +
                "${Formatters.formatVolume(QuickAddDefaults.MIN_ML, units)} and " +
                "${Formatters.formatVolume(QuickAddDefaults.MAX_ML, units)}."
        }

        if (problem != null) {
            error = problem
            return
        }
        onSave(options, notificationAmountMl ?: QuickAddDefaults.NOTIFICATION_ML)
    }

    val notificationPreview = Formatters.parseVolumeInput(notificationAmount, units)
        ?.takeIf { it in QuickAddDefaults.MIN_ML..QuickAddDefaults.MAX_ML }
        ?.let { "Shown as Log ${Formatters.formatVolume(it, units)}" }
        ?: "Enter a valid amount."

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick add options") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
            ) {
                Text(
                    "These buttons appear on Today. Amounts are in $unitLabel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                drafts.forEachIndexed { index, draft ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.label,
                            onValueChange = { value ->
                                drafts[index] = drafts[index].copy(
                                    label = value.take(QuickAddDefaults.MAX_LABEL_LENGTH),
                                )
                                error = null
                            },
                            label = { Text("Label") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = draft.amountText,
                            onValueChange = { value ->
                                drafts[index] = drafts[index].copy(
                                    amountText = filterAmountInput(value),
                                )
                                error = null
                            },
                            label = { Text(unitLabel) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(88.dp),
                        )
                        IconButton(
                            onClick = {
                                drafts.removeAt(index)
                                error = null
                            },
                            enabled = drafts.size > 1,
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${draft.label.ifBlank { "option" }}",
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (drafts.size < QuickAddDefaults.MAX_OPTIONS) {
                    TextButton(
                        onClick = {
                            drafts.add(
                                QuickAddDraft(
                                    label = "Water",
                                    amountText = Formatters.volumeInputValue(
                                        QuickAddDefaults.NOTIFICATION_ML,
                                        units,
                                    ),
                                ),
                            )
                            error = null
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Add option")
                    }
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(12.dp))
                Text("Notification button", style = MaterialTheme.typography.titleSmall)
                Text(
                    "The quick log button on reminder notifications.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notificationAmount,
                    onValueChange = { value ->
                        notificationAmount = filterAmountInput(value)
                        error = null
                    },
                    label = { Text("Amount ($unitLabel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    notificationPreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                error?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { resetDefaults() }) {
                    Text("Reset to defaults")
                }
            }
        },
        confirmButton = {
            Button(onClick = { save() }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun filterAmountInput(raw: String): String {
    val builder = StringBuilder()
    var hasSeparator = false
    raw.forEach { char ->
        when {
            char.isDigit() -> builder.append(char)
            (char == '.' || char == ',') && !hasSeparator -> {
                hasSeparator = true
                builder.append(char)
            }
        }
    }
    return builder.take(7).toString()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileDialog(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSave: (String, Double, ActivityLevel, Climate, UnitSystem) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(settings.name) }
    var weight by rememberSaveable { mutableFloatStateOf(settings.weightKg.toFloat()) }
    var unitName by rememberSaveable { mutableStateOf(settings.unitSystem.name) }
    var activityName by rememberSaveable { mutableStateOf(settings.activity.name) }
    var climateName by rememberSaveable { mutableStateOf(settings.climate.name) }
    val units = UnitSystem.valueOf(unitName)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("First name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Units", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = units == UnitSystem.METRIC,
                        onClick = { unitName = UnitSystem.METRIC.name },
                        label = { Text("Metric") },
                    )
                    FilterChip(
                        selected = units == UnitSystem.IMPERIAL,
                        onClick = { unitName = UnitSystem.IMPERIAL.name },
                        label = { Text("Imperial") },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Weight",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${Formatters.weightValue(weight.toDouble(), units)} ${Formatters.weightUnit(units)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Slider(
                    value = weight,
                    onValueChange = { weight = it },
                    valueRange = 30f..250f,
                    steps = 219,
                    modifier = Modifier.semantics {
                        contentDescription = "Weight"
                        stateDescription = "${Formatters.weightValue(weight.toDouble(), units)} " +
                            Formatters.weightUnit(units)
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text("Activity", style = MaterialTheme.typography.labelLarge)
                ActivityLevel.entries.forEach { level ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = activityName == level.name,
                            onClick = { activityName = level.name },
                        )
                        Text(level.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Climate", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Climate.entries.forEach { option ->
                        FilterChip(
                            selected = climateName == option.name,
                            onClick = { climateName = option.name },
                            label = { Text(option.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        weight.toDouble(),
                        ActivityLevel.valueOf(activityName),
                        Climate.valueOf(climateName),
                        units,
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private enum class SettingsTimePickerTarget {
    START,
    END,
    SUMMARY,
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    tryStartActivity(context, intent)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            "package:${context.packageName}".toUri(),
        )
        if (!tryStartActivity(context, intent)) {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri(),
            )
            tryStartActivity(context, fallback)
        }
    }
}
