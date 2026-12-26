package com.stride.stepcounter.ui.history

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.stepcounter.R
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.ui.components.CalendarActivityGrid
import com.stride.stepcounter.ui.components.SectionLabel
import com.stride.stepcounter.ui.components.StrideCard
import com.stride.stepcounter.ui.navigation.rememberScreenContentPadding
import com.stride.stepcounter.ui.theme.StrideThemeExtras
import com.stride.stepcounter.util.FormatUtils
import java.time.YearMonth

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    contentPadding: PaddingValues
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val selected = state.selectedRecord
    val canGoNext = state.visibleMonth.isBefore(YearMonth.now())
    val distanceUnit = FormatUtils.distanceUnitLabel(prefs.distanceUnit)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = rememberScreenContentPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "ACTIVITY LOG",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "History",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Calendar Overview Card
        item {
            StrideCard(contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.previousMonth() },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = FormatUtils.formatMonthYear(state.visibleMonth.atDay(1)),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${FormatUtils.formatSteps(state.monthTotalSteps)} steps · ${state.monthGoalsHit} goals hit",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { viewModel.nextMonth() },
                        enabled = canGoNext,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (canGoNext) 1f else 0.4f
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onBackground.copy(
                                alpha = if (canGoNext) 1f else 0.35f
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                CalendarActivityGrid(
                    month = state.visibleMonth,
                    recordsByDate = state.recordsByDate,
                    selectedDate = state.selectedDate,
                    today = state.today,
                    defaultGoal = prefs.dailyStepGoal,
                    onSelectDate = { viewModel.selectDate(it) }
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = MaterialTheme.colorScheme.primary, label = "In progress")
                    LegendDot(color = StrideThemeExtras.colors.success, label = "Goal reached")
                }
            }
        }

        // Selected Day Detail Card
        item {
            StrideCard(contentPadding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = FormatUtils.formatRelativeDay(selected.date, state.today).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FormatUtils.formatFullDate(selected.date),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (selected.goalReached) {
                        Surface(
                            shape = CircleShape,
                            color = StrideThemeExtras.colors.successContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = StrideThemeExtras.colors.success,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Goal hit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StrideThemeExtras.colors.success
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = FormatUtils.formatSteps(selected.steps),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${selected.rawPercentage}% of ${FormatUtils.formatSteps(selected.goal)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected.goalReached) {
                            StrideThemeExtras.colors.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { selected.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (selected.goalReached) {
                        StrideThemeExtras.colors.success
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DetailMiniStat(
                        label = "Distance",
                        value = "${FormatUtils.formatDistanceValue(selected.distanceMeters, prefs.distanceUnit)} $distanceUnit"
                    )
                    DetailMiniStat(
                        label = "Calories",
                        value = "${FormatUtils.formatSteps(selected.caloriesKcal)} kcal"
                    )
                    DetailMiniStat(
                        label = "Active",
                        value = FormatUtils.formatDuration(selected.activeMinutes)
                    )
                }
            }
        }

        // Recent Log List
        item {
            SectionLabel(
                text = "Recent days",
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (state.recentRecords.isEmpty()) {
            item {
                StrideCard(contentPadding = 20.dp) {
                    Text(
                        text = stringResource(
                            R.string.history_empty_message,
                            stringResource(R.string.app_name)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.recentRecords, key = { it.date.toEpochDay() }) { record ->
                HistoryRowItem(
                    record = record,
                    today = state.today,
                    isSelected = record.date == state.selectedDate,
                    distanceLabel = "${FormatUtils.formatDistanceValue(record.distanceMeters, prefs.distanceUnit)} $distanceUnit",
                    onClick = { viewModel.selectDate(record.date) }
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailMiniStat(label: String, value: String) {
    Column {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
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

@Composable
private fun HistoryRowItem(
    record: DailyStepRecord,
    today: java.time.LocalDate,
    isSelected: Boolean,
    distanceLabel: String,
    onClick: () -> Unit
) {
    StrideCard(
        onClick = onClick,
        containerColor = if (isSelected) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surface
        },
        borderColor = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outline
        },
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = FormatUtils.formatRelativeDay(record.date, today),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (record.goalReached) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Goal hit",
                            tint = StrideThemeExtras.colors.success,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${FormatUtils.formatWeekdayShort(record.date)} · $distanceLabel · ${record.caloriesKcal} kcal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatSteps(record.steps),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${record.rawPercentage}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.goalReached) {
                        StrideThemeExtras.colors.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
