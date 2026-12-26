package com.stride.stepcounter.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.stepcounter.domain.model.StatsPeriod
import com.stride.stepcounter.ui.components.InteractiveBarChart
import com.stride.stepcounter.ui.components.MetricCard
import com.stride.stepcounter.ui.components.SectionLabel
import com.stride.stepcounter.ui.components.StrideCard
import com.stride.stepcounter.ui.navigation.rememberScreenContentPadding
import com.stride.stepcounter.ui.theme.StrideThemeExtras
import com.stride.stepcounter.util.FormatUtils

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary
    val prefs = state.preferences
    val selectedBar = state.bars.firstOrNull { it.key == state.selectedBarKey }
    val periodTotal = state.bars.sumOf { it.steps }
    val distanceUnit = FormatUtils.distanceUnitLabel(prefs.distanceUnit)

    val goalRate = if (summary.totalTrackedDays > 0) {
        ((summary.goalsHitCount.toFloat() / summary.totalTrackedDays.toFloat()) * 100f).toInt()
    } else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberScreenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "INSIGHTS",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Statistics",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Segmented Period Selector (Daily / Weekly / Monthly)
        item {
            PeriodSelector(
                selected = state.period,
                onSelect = { viewModel.setPeriod(it) }
            )
        }

        // Main Interactive Chart Card
        item {
            StrideCard(contentPadding = 20.dp) {
                SectionLabel(
                    text = when (state.period) {
                        StatsPeriod.DAILY -> "Last 14 days"
                        StatsPeriod.WEEKLY -> "Last 8 weeks"
                        StatsPeriod.MONTHLY -> "Last 6 months"
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${FormatUtils.formatSteps(selectedBar?.steps ?: periodTotal)} steps",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (selectedBar != null) {
                        val status = if (selectedBar.goalReached) "Goal reached" else "Target ${FormatUtils.formatSteps(selectedBar.goal)}"
                        "${selectedBar.subLabel} · $status"
                    } else {
                        "Tap any bar to inspect details"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedBar?.goalReached == true) {
                        StrideThemeExtras.colors.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Spacer(modifier = Modifier.height(20.dp))
                InteractiveBarChart(
                    bars = state.bars,
                    selectedKey = state.selectedBarKey,
                    onSelectBar = { viewModel.selectBar(it) },
                    chartHeight = 188.dp,
                    showValueLabels = state.period != StatsPeriod.DAILY
                )
            }
        }

        // Highlights 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "AVG / DAY",
                        value = FormatUtils.formatSteps(summary.averageDailySteps),
                        unit = "steps",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = summary.bestDay?.let { "BEST · ${FormatUtils.formatShortDate(it.date).uppercase()}" }
                            ?: "BEST DAY",
                        value = FormatUtils.formatSteps(summary.bestDay?.steps ?: 0),
                        unit = "steps",
                        icon = Icons.Rounded.EmojiEvents,
                        accentColor = StrideThemeExtras.colors.success,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "GOALS HIT",
                        value = "$goalRate%",
                        unit = "${summary.goalsHitCount}/${summary.totalTrackedDays}d",
                        icon = Icons.Rounded.CheckCircleOutline,
                        accentColor = StrideThemeExtras.colors.success,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "STREAK · MAX ${summary.longestStreakDays}D",
                        value = summary.currentStreakDays.toString(),
                        unit = "days",
                        icon = Icons.Rounded.Whatshot,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // All-Time Totals Summary Card
        item {
            StrideCard(contentPadding = 20.dp) {
                SectionLabel(text = "All-time totals")
                Spacer(modifier = Modifier.height(14.dp))
                SummaryRow(
                    icon = Icons.Rounded.Route,
                    label = "Total distance",
                    value = "${FormatUtils.formatDistanceValue(summary.totalDistanceMeters, prefs.distanceUnit)} $distanceUnit"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
                SummaryRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    label = "Estimated energy burned",
                    value = "${FormatUtils.formatSteps(summary.totalCaloriesKcal)} kcal"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
                SummaryRow(
                    icon = Icons.Rounded.Schedule,
                    label = "Total walking time",
                    value = FormatUtils.formatDuration(summary.totalActiveMinutes)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
                SummaryRow(
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    label = "Cumulative steps",
                    value = "${FormatUtils.formatSteps(summary.totalSteps)} steps"
                )
            }
        }
    }
}

@Composable
private fun PeriodSelector(
    selected: StatsPeriod,
    onSelect: (StatsPeriod) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsPeriod.entries.forEach { period ->
                val isSelected = period == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.onBackground
                            else Color.Transparent
                        )
                        .clickable { onSelect(period) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (period) {
                            StatsPeriod.DAILY -> "Daily"
                            StatsPeriod.WEEKLY -> "Weekly"
                            StatsPeriod.MONTHLY -> "Monthly"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.background
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
