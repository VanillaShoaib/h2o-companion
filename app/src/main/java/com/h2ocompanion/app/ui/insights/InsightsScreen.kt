package com.h2ocompanion.app.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.h2ocompanion.app.domain.DaySummary
import com.h2ocompanion.app.domain.Formatters
import com.h2ocompanion.app.domain.UnitSystem
import com.h2ocompanion.app.ui.components.EmptyState
import com.h2ocompanion.app.ui.components.StatTile
import kotlin.math.max

@Composable
fun InsightsScreen(factory: androidx.lifecycle.ViewModelProvider.Factory) {
    val viewModel: InsightsViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val units = state.units
    val hasAnyIntake = state.days.any { it.totalMl > 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Your progress", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Here is how the last ${state.rangeDays} days look.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.rangeDays == 7,
                    onClick = { viewModel.setRange(7) },
                    label = { Text("7 days") },
                )
                FilterChip(
                    selected = state.rangeDays == 30,
                    onClick = { viewModel.setRange(30) },
                    label = { Text("30 days") },
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile(
                    label = "Daily average",
                    value = Formatters.formatVolume(state.stats.averageMl, units),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Goal days",
                    value = "${state.stats.goalDays}",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "Best streak",
                    value = "${state.stats.bestStreak}",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Daily intake", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (state.stats.currentStreak > 0) {
                                    "Current streak: ${state.stats.currentStreak} day" +
                                        if (state.stats.currentStreak == 1) "" else "s"
                                } else {
                                    "Every day is a fresh start."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    if (hasAnyIntake) {
                        HydrationBarChart(days = state.days, units = units)
                    } else {
                        EmptyState(
                            title = "No intake yet",
                            message = "Log a glass from the Today tab and your trend will start here.",
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .width(10.dp)
                                .height(10.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Goal reached",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(16.dp))
                        Box(
                            Modifier
                                .width(10.dp)
                                .height(10.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Below goal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Text("Recent days", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Column {
                state.days.reversed().forEachIndexed { index, day ->
                    DayHistoryRow(day = day, units = units)
                    if (index != state.days.lastIndex) {
                        Spacer(Modifier.height(7.dp))
                    }
                }
            }
        }

        item {
            Text(
                "Estimates are based on your profile and are not a substitute for medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HydrationBarChart(
    days: List<DaySummary>,
    units: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val maxValue = max(
        days.maxOfOrNull { max(it.totalMl, it.goalMl) } ?: 1,
        1,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp),
        horizontalArrangement = Arrangement.spacedBy(if (days.size > 10) 2.dp else 5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEachIndexed { index, day ->
            val fraction = (day.totalMl.toFloat() / maxValue).coerceIn(0f, 1f)
            val showLabel = days.size <= 7 || index % 5 == 0 || index == days.lastIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (fraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (days.size > 10) 0.8f else 0.58f)
                                .fillMaxHeight(fraction)
                                .background(
                                    color = if (day.goalReached) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                                    },
                                    shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                                ),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (showLabel) Formatters.formatWeekday(day.date) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun DayHistoryRow(day: DaySummary, units: UnitSystem) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.width(104.dp)) {
                Text(
                    Formatters.formatDayLabel(day.date),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    Formatters.formatShortDay(day.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { day.progress },
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp),
                color = if (day.goalReached) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.42f),
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(76.dp)) {
                Text(
                    Formatters.formatVolume(day.totalMl, units),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "of ${Formatters.formatVolume(day.goalMl, units)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (day.goalReached) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = "Goal reached",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(18.dp),
                )
            }
        }
    }
}
