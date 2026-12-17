package com.h2ocompanion.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.ReminderPlanner

private val INTERVAL_PRESETS = listOf(30, 45, 60, 90, 120)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderIntervalSelector(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeSelected = selectedMinutes.coerceIn(
        ReminderPlanner.MIN_INTERVAL_MINUTES,
        ReminderPlanner.MAX_INTERVAL_MINUTES,
    )
    val isCustom = safeSelected !in INTERVAL_PRESETS
    var showDialog by remember { mutableStateOf(false) }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        INTERVAL_PRESETS.forEach { minutes ->
            FilterChip(
                selected = safeSelected == minutes,
                onClick = { onSelect(minutes) },
                label = { Text(Formatters.formatDuration(minutes)) },
            )
        }
        FilterChip(
            selected = isCustom,
            onClick = { showDialog = true },
            label = {
                Text(
                    if (isCustom) "Custom: ${Formatters.formatDuration(safeSelected)}"
                    else "Custom",
                )
            },
        )
    }

    if (showDialog) {
        CustomIntervalDialog(
            initialMinutes = safeSelected,
            onDismiss = { showDialog = false },
            onConfirm = { minutes ->
                onSelect(minutes)
                showDialog = false
            },
        )
    }
}

@Composable
private fun CustomIntervalDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by rememberSaveable(initialMinutes) { mutableStateOf(initialMinutes.toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        val parsed = text.trim().toIntOrNull()
        if (parsed == null ||
            parsed !in ReminderPlanner.MIN_INTERVAL_MINUTES..ReminderPlanner.MAX_INTERVAL_MINUTES
        ) {
            error = "Enter a number from ${ReminderPlanner.MIN_INTERVAL_MINUTES} to " +
                "${ReminderPlanner.MAX_INTERVAL_MINUTES}."
        } else {
            onConfirm(parsed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom reminder interval") },
        text = {
            Column {
                Text(
                    "Choose any number of minutes from ${ReminderPlanner.MIN_INTERVAL_MINUTES} to " +
                        "${ReminderPlanner.MAX_INTERVAL_MINUTES}.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter(Char::isDigit).take(3)
                        error = null
                    },
                    label = { Text("Minutes") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }) { Text("Set") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
