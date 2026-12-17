package com.h2ocompanion.app.ui.onboarding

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.Crossfade
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.h2ocompanion.app.AppContainer
import com.h2ocompanion.app.R
import com.h2ocompanion.app.domain.ActivityLevel
import com.h2ocompanion.app.domain.Climate
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.GoalCalculator
import com.h2ocompanion.app.domain.ReminderWindow
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.UserSettings
import com.h2ocompanion.app.ui.components.H2OTimePickerDialog
import com.h2ocompanion.app.ui.components.HydrationRing
import com.h2ocompanion.app.ui.tryStartActivity
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(container: AppContainer) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var weightKg by rememberSaveable { mutableFloatStateOf(70f) }
    var activityName by rememberSaveable { mutableStateOf(ActivityLevel.MODERATE.name) }
    var climateName by rememberSaveable { mutableStateOf(Climate.TEMPERATE.name) }
    var unitName by rememberSaveable { mutableStateOf(UnitSystem.METRIC.name) }
    var overrideGoal by rememberSaveable { mutableStateOf<Int?>(null) }
    var remindersEnabled by rememberSaveable { mutableStateOf(true) }
    var intervalMinutes by rememberSaveable { mutableIntStateOf(60) }
    var startMinute by rememberSaveable { mutableIntStateOf(8 * 60) }
    var endMinute by rememberSaveable { mutableIntStateOf(21 * 60) }
    var summaryEnabled by rememberSaveable { mutableStateOf(true) }
    var summaryMinute by rememberSaveable { mutableIntStateOf(20 * 60 + 30) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val activity = ActivityLevel.valueOf(activityName)
    val climate = Climate.valueOf(climateName)
    val units = UnitSystem.valueOf(unitName)
    val wakeWindowMinutes = ReminderWindow.durationMinutes(startMinute, endMinute)
        ?: UserSettings.DEFAULT_WAKE_WINDOW_MINUTES
    val calculatedGoal = GoalCalculator.calculate(
        weightKg.toDouble(),
        activity,
        climate,
        wakeWindowMinutes,
    )

    var notificationsEnabled by remember { mutableStateOf(checkNotificationsEnabled(context)) }
    var exactAlarmsEnabled by remember { mutableStateOf(checkExactAlarmsEnabled(context)) }

    fun refreshPermissions() {
        notificationsEnabled = checkNotificationsEnabled(context)
        exactAlarmsEnabled = checkExactAlarmsEnabled(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshPermissions() }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { refreshPermissions() }

    val nextLabel = if (step < 3) "Continue" else "Finish setup"

    fun finish() {
        if (isSaving) return
        isSaving = true
        errorMessage = null
        scope.launch {
            runCatching {
                val settings = UserSettings(
                    onboardingComplete = true,
                    name = name.trim(),
                    weightKg = weightKg.toDouble(),
                    activity = activity,
                    climate = climate,
                    unitSystem = units,
                    goalOverrideMl = overrideGoal?.let(GoalCalculator::normalizeManualGoal),
                    reminderEnabled = remindersEnabled,
                    reminderIntervalMinutes = intervalMinutes,
                    reminderStartMinute = startMinute,
                    reminderEndMinute = endMinute,
                    snoozeMinutes = UserSettings.SNOOZE_MINUTES,
                    dailySummaryEnabled = summaryEnabled,
                    dailySummaryMinute = summaryMinute,
                )
                withContext(NonCancellable) {
                    container.userPreferences.completeOnboarding(settings)
                    container.hydrationRepository.refreshTodayGoal()
                    container.reminderScheduler.scheduleAll()
                }
            }.onFailure {
                errorMessage = it.message ?: "Could not save your setup."
            }
            isSaving = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .safeDrawingPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    IconButton(onClick = { step-- }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Go back")
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "H₂O Companion",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${step + 1} / 4",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Crossfade(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding-step",
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 18.dp, bottom = 12.dp),
                ) {
                    when (current) {
                        0 -> WelcomeStep()
                        1 -> ProfileStep(
                            name = name,
                            onNameChange = { name = it },
                            units = units,
                            onUnitsChange = {
                                unitName = it.name
                            },
                            weightKg = weightKg,
                            onWeightChange = { weightKg = it },
                            activity = activity,
                            onActivityChange = { activityName = it.name },
                            climate = climate,
                            onClimateChange = { climateName = it.name },
                        )

                        2 -> ReminderStep(
                            remindersEnabled = remindersEnabled,
                            onRemindersEnabledChange = { remindersEnabled = it },
                            intervalMinutes = intervalMinutes,
                            onIntervalChange = { intervalMinutes = it },
                            startMinute = startMinute,
                            endMinute = endMinute,
                            onStartChange = { picked ->
                                startMinute = picked
                                if (endMinute == picked) {
                                    endMinute = (picked + 60) % ReminderWindow.MINUTES_PER_DAY
                                }
                            },
                            onEndChange = { picked ->
                                endMinute = picked
                                if (startMinute == picked) {
                                    startMinute = (picked - 60 + ReminderWindow.MINUTES_PER_DAY) %
                                        ReminderWindow.MINUTES_PER_DAY
                                }
                            },
                            summaryEnabled = summaryEnabled,
                            onSummaryEnabledChange = { summaryEnabled = it },
                            summaryMinute = summaryMinute,
                            onSummaryTimeChange = { summaryMinute = it },
                            notificationsEnabled = notificationsEnabled,
                            exactAlarmsEnabled = exactAlarmsEnabled,
                            onAllowNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openNotificationSettings(context)
                                }
                            },
                            onAllowExactAlarms = { openExactAlarmSettings(context) },
                        )

                        else -> GoalStep(
                            weightKg = weightKg,
                            activity = activity,
                            climate = climate,
                            units = units,
                            wakeWindowMinutes = wakeWindowMinutes,
                            startMinute = startMinute,
                            endMinute = endMinute,
                            calculatedGoal = calculatedGoal,
                            overrideGoal = overrideGoal,
                            onOverrideGoalChange = { overrideGoal = it },
                        )
                    }

                    errorMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    TextButton(onClick = { step-- }, enabled = !isSaving) {
                        Text("Back")
                    }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (step < 3) step++ else finish()
                    },
                    enabled = !isSaving,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.size(8.dp))
                    }
                    Text(nextLabel)
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            modifier = Modifier.size(116.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(62.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "A simple water\nreminder",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "A personal water goal, reminders you control, and health articles you can read offline. Everything stays on your device.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        FeatureRow(
            icon = Icons.Rounded.WaterDrop,
            title = "Your daily goal",
            body = "Based on your weight, activity, climate, and active window. You can change it at any time.",
        )
        FeatureRow(
            icon = Icons.Rounded.NotificationsActive,
            title = "Reminders on your schedule",
            body = "Choose your active window and interval. A 15-minute snooze is built in.",
        )
        FeatureRow(
            icon = Icons.Rounded.Lightbulb,
            title = "Articles and tips",
            body = "Short, sourced articles and daily tips you can read offline.",
        )
        Spacer(Modifier.height(18.dp))
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ) {
            Row(modifier = Modifier.padding(14.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.size(9.dp))
                Text(
                    text = "No account, no ads, no analytics, and no internet permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProfileStep(
    name: String,
    onNameChange: (String) -> Unit,
    units: UnitSystem,
    onUnitsChange: (UnitSystem) -> Unit,
    weightKg: Float,
    onWeightChange: (Float) -> Unit,
    activity: ActivityLevel,
    onActivityChange: (ActivityLevel) -> Unit,
    climate: Climate,
    onClimateChange: (Climate) -> Unit,
) {
    Text("Tell us about your day", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    Text(
        "These details shape your starting goal. You can change everything later.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(18.dp))

    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("First name (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    )

    Spacer(Modifier.height(18.dp))
    Text("Units", style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = units == UnitSystem.METRIC,
            onClick = { onUnitsChange(UnitSystem.METRIC) },
            label = { Text("Metric · kg / ml") },
        )
        FilterChip(
            selected = units == UnitSystem.IMPERIAL,
            onClick = { onUnitsChange(UnitSystem.IMPERIAL) },
            label = { Text("Imperial · lb / oz") },
        )
    }

    Spacer(Modifier.height(18.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Weight", style = MaterialTheme.typography.titleSmall)
            Text(
                "Used for a general fluid estimate, not a medical assessment.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "${Formatters.weightValue(weightKg.toDouble(), units)} ${Formatters.weightUnit(units)}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Slider(
        value = weightKg,
        onValueChange = onWeightChange,
        valueRange = 30f..250f,
        steps = 219,
        modifier = Modifier.semantics {
            contentDescription = "Weight"
            stateDescription = "${Formatters.weightValue(weightKg.toDouble(), units)} " +
                Formatters.weightUnit(units)
        },
    )

    Spacer(Modifier.height(10.dp))
    Text("Activity level", style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(8.dp))
    ActivityLevel.entries.forEach { level ->
        SelectionCard(
            selected = activity == level,
            title = level.label,
            description = level.description,
            trailing = if (level.adjustmentMl > 0) {
                "+" + Formatters.formatVolume(level.adjustmentMl, units)
            } else {
                "baseline"
            },
            onClick = { onActivityChange(level) },
        )
        Spacer(Modifier.height(8.dp))
    }

    Spacer(Modifier.height(10.dp))
    Text("Climate", style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Climate.entries.forEach { option ->
            FilterChip(
                selected = climate == option,
                onClick = { onClimateChange(option) },
                label = { Text(option.label) },
            )
        }
    }
}

@Composable
private fun GoalStep(
    weightKg: Float,
    activity: ActivityLevel,
    climate: Climate,
    units: UnitSystem,
    wakeWindowMinutes: Int,
    startMinute: Int,
    endMinute: Int,
    calculatedGoal: Int,
    overrideGoal: Int?,
    onOverrideGoalChange: (Int?) -> Unit,
) {
    val breakdown = GoalCalculator.breakdown(
        weightKg = weightKg.toDouble(),
        activity = activity,
        climate = climate,
        wakeWindowMinutes = wakeWindowMinutes,
    )
    val displayedGoal = overrideGoal ?: calculatedGoal
    val overrideEnabled = overrideGoal != null

    Text("Your daily starting point", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    Text(
        "This is a practical estimate. Thirst, weather, illness, pregnancy, and medical conditions can all change what you need.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(24.dp))

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        HydrationRing(
            progress = 1f,
            modifier = Modifier.size(230.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = Formatters.formatVolume(displayedGoal, units),
                    style = MaterialTheme.typography.displaySmall,
                )
                Text(
                    text = "daily goal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    Spacer(Modifier.height(22.dp))
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            BreakdownRow(
                label = "Weight base",
                detail = "Body weight × 35 ml/kg",
                amountMl = breakdown.baseMl,
                units = units,
                showPlus = false,
            )
            BreakdownRow(
                label = "Activity",
                detail = activity.label,
                amountMl = breakdown.activityAdjustmentMl,
                units = units,
            )
            BreakdownRow(
                label = "Climate",
                detail = climate.label,
                amountMl = breakdown.climateAdjustmentMl,
                units = units,
            )
            BreakdownRow(
                label = "Wake window",
                detail = "${Formatters.formatTime(startMinute)} to ${Formatters.formatTime(endMinute)} · " +
                    Formatters.formatDuration(wakeWindowMinutes),
                amountMl = breakdown.wakeAdjustmentMl,
                units = units,
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Calculated goal", style = MaterialTheme.typography.titleSmall)
                Text(
                    Formatters.formatVolume(calculatedGoal, units),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (breakdown.wasClamped) {
                Text(
                    "The estimate was adjusted to stay within the app's " +
                        "${Formatters.formatVolume(GoalCalculator.MIN_ML, units)} to " +
                        "${Formatters.formatVolume(GoalCalculator.MAX_ML, units)} range.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Set a custom goal", style = MaterialTheme.typography.titleSmall)
            Text(
                "Prefer a different number? You can override the estimate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = overrideEnabled,
            onCheckedChange = { enabled ->
                onOverrideGoalChange(if (enabled) calculatedGoal else null)
            },
        )
    }
    overrideGoal?.let { goal ->
        Text(
            text = Formatters.formatVolume(goal, units),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Slider(
            value = goal.toFloat(),
            onValueChange = { onOverrideGoalChange(it.toInt()) },
            valueRange = GoalCalculator.MIN_MANUAL_ML.toFloat()..GoalCalculator.MAX_MANUAL_ML.toFloat(),
            steps = 99,
            modifier = Modifier.semantics {
                contentDescription = "Custom daily goal"
                stateDescription = Formatters.formatVolume(goal, units)
            },
        )
        Text(
            "Custom goals can be changed at any time in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Spacer(Modifier.height(18.dp))
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    ) {
        Row(modifier = Modifier.padding(14.dp)) {
            Icon(
                Icons.Rounded.Lightbulb,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.size(9.dp))
            Text(
                "Food and other drinks count too. This goal is a guide, not a target you must force.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderStep(
    remindersEnabled: Boolean,
    onRemindersEnabledChange: (Boolean) -> Unit,
    intervalMinutes: Int,
    onIntervalChange: (Int) -> Unit,
    startMinute: Int,
    endMinute: Int,
    onStartChange: (Int) -> Unit,
    onEndChange: (Int) -> Unit,
    summaryEnabled: Boolean,
    onSummaryEnabledChange: (Boolean) -> Unit,
    summaryMinute: Int,
    onSummaryTimeChange: (Int) -> Unit,
    notificationsEnabled: Boolean,
    exactAlarmsEnabled: Boolean,
    onAllowNotifications: () -> Unit,
    onAllowExactAlarms: () -> Unit,
) {
    var pickerTarget by remember { mutableStateOf<TimePickerTarget?>(null) }
    val windowMinutes = ReminderWindow.durationMinutes(startMinute, endMinute)
        ?: UserSettings.DEFAULT_WAKE_WINDOW_MINUTES

    Text("Reminders that fit your day", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(6.dp))
    Text(
        "Your active window shapes your goal estimate and when reminders can appear. " +
            "Reminders pause once you reach your goal.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(18.dp))

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hydration reminders", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "A reminder when it is time to drink.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = remindersEnabled, onCheckedChange = onRemindersEnabledChange)
            }

            if (remindersEnabled) {
                Spacer(Modifier.height(16.dp))
                Text("Remind me every", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60, 90, 120).forEach { minutes ->
                        FilterChip(
                            selected = intervalMinutes == minutes,
                            onClick = { onIntervalChange(minutes) },
                            label = { Text(if (minutes < 60) "$minutes min" else "${minutes / 60} hr") },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Active window", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeButton(
                    label = "Starts",
                    minute = startMinute,
                    onClick = { pickerTarget = TimePickerTarget.START },
                    modifier = Modifier.weight(1f),
                )
                TimeButton(
                    label = "Ends",
                    minute = endMinute,
                    onClick = { pickerTarget = TimePickerTarget.END },
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                "This window can cross midnight. If the end is earlier than the start, it continues " +
                    "into the next day. It is also used as your awake window for the goal estimate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (remindersEnabled && windowMinutes <= intervalMinutes) {
                Text(
                    "The window is shorter than the reminder interval, so some days may have no reminder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (remindersEnabled) {
                Text(
                    "Notification snooze: ${UserSettings.SNOOZE_MINUTES} min.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.size(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily summary", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "A recap of your day at ${Formatters.formatTime(summaryMinute)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = summaryEnabled, onCheckedChange = onSummaryEnabledChange)
            }
            if (summaryEnabled) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { pickerTarget = TimePickerTarget.SUMMARY }) {
                    Text("Summary time: ${Formatters.formatTime(summaryMinute)}")
                }
            }
        }
    }

    pickerTarget?.let { target ->
        H2OTimePickerDialog(
            initialMinute = when (target) {
                TimePickerTarget.START -> startMinute
                TimePickerTarget.END -> endMinute
                TimePickerTarget.SUMMARY -> summaryMinute
            },
            title = when (target) {
                TimePickerTarget.START -> "Set start time"
                TimePickerTarget.END -> "Set end time"
                TimePickerTarget.SUMMARY -> "Set summary time"
            },
            onDismiss = { pickerTarget = null },
            onConfirm = { picked ->
                when (target) {
                    TimePickerTarget.START -> onStartChange(picked)
                    TimePickerTarget.END -> onEndChange(picked)
                    TimePickerTarget.SUMMARY -> onSummaryTimeChange(picked)
                }
                pickerTarget = null
            },
        )
    }

    Spacer(Modifier.height(16.dp))
    PermissionRow(
        icon = Icons.Rounded.NotificationsActive,
        title = "Notification permission",
        subtitle = if (notificationsEnabled) "Allowed. Reminders and summaries can appear." else "Needed for reminders and daily summaries.",
        granted = notificationsEnabled,
        actionLabel = if (notificationsEnabled) "Allowed" else "Allow",
        onAction = onAllowNotifications,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Spacer(Modifier.height(8.dp))
        PermissionRow(
            icon = Icons.Rounded.AccessTime,
            title = "Precise reminder timing",
            subtitle = if (exactAlarmsEnabled) "Exact alarms are available." else "Reminders may arrive a little late.",
            granted = exactAlarmsEnabled,
            actionLabel = if (exactAlarmsEnabled) "Allowed" else "Allow",
            onAction = onAllowExactAlarms,
        )
    }

    Spacer(Modifier.height(16.dp))
    Text(
        "You can change all of this in Settings. Reminders use local alarms only. No server or account is involved.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.size(13.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SelectionCard(
    selected: Boolean,
    title: String,
    description: String,
    trailing: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    detail: String,
    amountMl: Int,
    units: UnitSystem,
    showPlus: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (showPlus && amountMl != 0) {
                Formatters.formatSignedVolume(amountMl, units)
            } else {
                Formatters.formatVolume(amountMl, units)
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TimeButton(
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
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(Formatters.formatTime(minute), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAction, enabled = !granted) {
                Text(if (granted) "On" else actionLabel)
            }
        }
    }
}

private fun checkNotificationsEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun checkExactAlarmsEnabled(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    } else {
        true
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
            openNotificationSettings(context)
        }
    }
}

private enum class TimePickerTarget {
    START,
    END,
    SUMMARY,
}
