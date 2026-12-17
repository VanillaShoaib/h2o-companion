package com.h2ocompanion.app.ui.today

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.domain.WaterEntry
import com.h2ocompanion.app.ui.components.EmptyState
import com.h2ocompanion.app.ui.components.GoalReachedBanner
import com.h2ocompanion.app.ui.components.HydrationRing
import com.h2ocompanion.app.ui.components.PermissionBanner
import com.h2ocompanion.app.ui.components.QuickAddButton
import com.h2ocompanion.app.ui.tryStartActivity
import com.h2ocompanion.app.ui.components.SectionHeader
import com.h2ocompanion.app.ui.components.TipCard
import com.h2ocompanion.app.ui.components.WaterLogRow
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    factory: androidx.lifecycle.ViewModelProvider.Factory,
    onOpenLearn: () -> Unit,
) {
    val viewModel: TodayViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCustomDialog by remember { mutableStateOf(false) }
    var notificationsAllowed by remember { mutableStateOf(checkNotificationsAllowed(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notificationsAllowed = checkNotificationsAllowed(context) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
        notificationsAllowed = checkNotificationsAllowed(context)
    }

    val today = state.today
    val settings = state.settings
    val units = settings.unitSystem
    val quickAddOptions = settings.quickAddOptions

    fun showUndoSnackbar(entry: WaterEntry) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Entry removed",
                actionLabel = "Undo",
                withDismissAction = true,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreEntry(entry)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                        MaterialTheme.colorScheme.background,
                    ),
                    endY = 900f,
                ),
            ),
    ) {
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildGreeting(settings.name),
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Text(
                                text = today.date.format(
                                    DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "TODAY'S HYDRATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (state.stats.currentStreak > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.tertiary,
                                            )
                                            Spacer(Modifier.size(4.dp))
                                            Text(
                                                "${state.stats.currentStreak} day" +
                                                    if (state.stats.currentStreak == 1) "" else "s",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            HydrationRing(
                                progress = today.progress,
                                modifier = Modifier.size(228.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        text = Formatters.formatVolume(today.consumedMl, units),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "of ${Formatters.formatVolume(today.goalMl, units)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    ) {
                                        Text(
                                            text = "${Formatters.percent(today.progress)}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (today.goalReached) {
                                    "Goal reached. Keep sipping if you're thirsty."
                                } else {
                                    "${Formatters.formatVolume(today.remainingMl, units)} left to reach today's goal."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                if (today.goalReached) {
                    item {
                        GoalReachedBanner(
                            progressText = "You've logged ${Formatters.formatVolume(today.consumedMl, units)} today. Nicely done.",
                        )
                    }
                }

                if (settings.reminderEnabled && !notificationsAllowed) {
                    item {
                        PermissionBanner(
                            title = "Reminders are on, but notifications are blocked",
                            message = "Allow notifications so H₂O Companion can remind you.",
                            actionLabel = "Fix",
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    if (ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        openNotificationSettings(context)
                                    }
                                } else {
                                    openNotificationSettings(context)
                                }
                            },
                        )
                    }
                }

                item {
                    SectionHeader(title = "Quick add")
                }

                item {
                    Column {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            quickAddOptions.chunked(2).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowOptions.forEach { option ->
                                        QuickAddButton(
                                            label = option.label,
                                            amountLabel = Formatters.formatVolume(option.amountMl, units),
                                            onClick = { viewModel.addWater(option.amountMl) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowOptions.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { showCustomDialog = true },
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Custom amount")
                        }
                    }
                }

                item {
                    TipCard(
                        tip = state.tip,
                        onClick = onOpenLearn,
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeader(
                            title = "Today's log",
                            modifier = Modifier.weight(1f),
                        )
                        if (today.entries.isNotEmpty()) {
                            Text(
                                text = "${today.entries.size} ${if (today.entries.size == 1) "entry" else "entries"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    if (today.entries.isEmpty()) {
                        EmptyState(
                            title = "No water logged yet",
                            message = "Add your first glass when you're ready. No pressure. Steady sips count.",
                        )
                    } else {
                        Column {
                            today.entries.forEachIndexed { index, entry ->
                                WaterLogRow(
                                    entry = entry,
                                    units = units,
                                    onDelete = {
                                        viewModel.deleteEntry(entry)
                                        showUndoSnackbar(entry)
                                    },
                                )
                                if (index != today.entries.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Estimated goals are general guidance, not medical advice. " +
                            "Speak with a clinician if you have specific fluid restrictions or health concerns.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showCustomDialog) {
        CustomAmountDialog(
            units = units,
            onDismiss = { showCustomDialog = false },
            onAdd = { amount ->
                viewModel.addWater(amount)
                showCustomDialog = false
            },
        )
    }
}

@Composable
private fun CustomAmountDialog(
    units: UnitSystem,
    onDismiss: () -> Unit,
    onAdd: (Int) -> Unit,
) {
    var value by remember {
        mutableStateOf(if (units == UnitSystem.METRIC) "250" else "8")
    }
    val parsed = value.replace(',', '.').toDoubleOrNull()
    val amountMl = parsed?.let { Formatters.fromDisplayVolume(it, units) } ?: 0
    val valid = amountMl in 1..5_000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom amount") },
        text = {
            Column {
                Text(
                    "Enter an amount in ${Formatters.volumeUnit(units)}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    label = { Text("Amount") },
                    suffix = { Text(Formatters.volumeUnit(units)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = value.isNotBlank() && !valid,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!valid && value.isNotBlank()) {
                    Text(
                        "Enter an amount between ${Formatters.formatVolume(1, units)} and " +
                            "${Formatters.formatVolume(5_000, units)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (valid) onAdd(amountMl) },
                enabled = valid,
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun buildGreeting(name: String): String {
    val greeting = Formatters.greeting(LocalTime.now().hour)
    val safeName = name.trim()
    return if (safeName.isBlank()) greeting else "$greeting, $safeName"
}

private fun checkNotificationsAllowed(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    tryStartActivity(context, intent)
}
