package com.stride.stepcounter.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.stride.stepcounter.R
import com.stride.stepcounter.domain.model.TrackingStatus
import com.stride.stepcounter.ui.components.ActivityPermissionCard
import com.stride.stepcounter.ui.components.InteractiveBarChart
import com.stride.stepcounter.ui.components.MetricCard
import com.stride.stepcounter.ui.components.SectionLabel
import com.stride.stepcounter.ui.components.SensorUnavailableCard
import com.stride.stepcounter.ui.components.StepProgressRing
import com.stride.stepcounter.ui.components.StrideCard
import com.stride.stepcounter.ui.navigation.rememberScreenContentPadding
import com.stride.stepcounter.ui.theme.StrideThemeExtras
import com.stride.stepcounter.util.FormatUtils

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    contentPadding: PaddingValues,
    onRequestActivityPermission: () -> Unit,
    onOpenStatistics: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshTodayAndSync()
    }

    val record = state.todayRecord
    val prefs = state.preferences
    val selectedBar = state.weeklyBars.firstOrNull { it.key == state.selectedBarKey }
    val distanceUnit = FormatUtils.distanceUnitLabel(prefs.distanceUnit)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberScreenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Date, Title, Live Hardware Status Pill & Manual Sync
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.formatFullDate(state.today).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (prefs.userName.isNotBlank()) {
                            "Hi, ${prefs.userName.trim().substringBefore(" ")}"
                        } else {
                            "Today"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrackingStatusPill(
                        status = state.trackingStatus,
                        streakDays = state.currentStreakDays
                    )
                    IconButton(
                        onClick = { viewModel.refreshTodayAndSync() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync steps",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Permission or Missing Sensor Notice (graceful, non-blocking)
        item {
            AnimatedVisibility(
                visible = state.trackingStatus == TrackingStatus.PERMISSION_REQUIRED,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                ActivityPermissionCard(onGrantClick = onRequestActivityPermission)
            }
            AnimatedVisibility(
                visible = state.trackingStatus == TrackingStatus.SENSOR_UNAVAILABLE,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SensorUnavailableCard()
            }
        }

        // Hero Circular Progress Ring Card
        item {
            StrideCard(
                contentPadding = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    StepProgressRing(
                        steps = record.steps,
                        goal = record.goal,
                        progress = record.progress,
                        goalReached = record.goalReached,
                        size = 268.dp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.motivationalMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Compact 3-Column Metrics Row: Distance, Calories, Walking Duration
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = "DISTANCE",
                    value = FormatUtils.formatDistanceValue(record.distanceMeters, prefs.distanceUnit),
                    unit = distanceUnit,
                    icon = Icons.Rounded.Route,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "CALORIES",
                    value = FormatUtils.formatSteps(record.caloriesKcal),
                    unit = "kcal",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accentColor = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "ACTIVE",
                    value = FormatUtils.formatDuration(record.activeMinutes),
                    unit = "",
                    icon = Icons.Rounded.Schedule,
                    accentColor = StrideThemeExtras.colors.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Interactive Weekly Activity Chart Card
        item {
            StrideCard(contentPadding = 20.dp) {
                SectionLabel(
                    text = "This week",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenStatistics() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Stats",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))

                val weeklyTotal = state.weeklyBars.sumOf { it.steps }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = if (selectedBar != null) {
                                "${FormatUtils.formatSteps(selectedBar.steps)} steps"
                            } else {
                                "${FormatUtils.formatSteps(weeklyTotal)} steps"
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = selectedBar?.let {
                                "${it.subLabel} · ${if (it.goalReached) "Goal hit" else "Target ${FormatUtils.formatSteps(it.goal)}"}"
                            } ?: "Last 7 days · Goal ${FormatUtils.formatSteps(prefs.dailyStepGoal)}/day",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                InteractiveBarChart(
                    bars = state.weeklyBars,
                    selectedKey = state.selectedBarKey,
                    onSelectBar = { viewModel.selectWeeklyBar(it) },
                    chartHeight = 148.dp,
                    showValueLabels = true
                )
            }
        }

        // Quiet Battery / Sync Footer Metadata
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_footer_brand, stringResource(R.string.app_name)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
                if (state.lastSyncedMillis > 0L) {
                    Text(
                        text = "Synced ${FormatUtils.formatLastSynced(state.lastSyncedMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackingStatusPill(
    status: TrackingStatus,
    streakDays: Int
) {
    val dotColor = when (status) {
        TrackingStatus.ACTIVE -> StrideThemeExtras.colors.success
        TrackingStatus.PERMISSION_REQUIRED -> MaterialTheme.colorScheme.primary
        TrackingStatus.SENSOR_UNAVAILABLE -> MaterialTheme.colorScheme.error
        TrackingStatus.INITIALIZING -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (streakDays > 0 && status == TrackingStatus.ACTIVE) {
                Icon(
                    imageVector = Icons.Rounded.Whatshot,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${streakDays}d",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = when (status) {
                        TrackingStatus.ACTIVE -> "Live"
                        TrackingStatus.PERMISSION_REQUIRED -> "Paused"
                        TrackingStatus.SENSOR_UNAVAILABLE -> "No sensor"
                        TrackingStatus.INITIALIZING -> "Ready"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
