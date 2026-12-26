package com.stride.stepcounter.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stride.stepcounter.domain.model.ChartBarData
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.ui.theme.StrideThemeExtras
import com.stride.stepcounter.util.FormatUtils
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Primary rounded card container with subtle hairline border and clean flat elevation.
 */
@Composable
fun StrideCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick)
                else Modifier
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Subtle uppercase eyebrow label used for crisp visual hierarchy.
 */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        trailing?.invoke()
    }
}

/**
 * Hero circular progress visualization with Nothing OS–inspired micro-tick outer dial,
 * smooth spring sweep arc, animated tabular step counter, and goal-complete accent shift.
 */
@Composable
fun StepProgressRing(
    steps: Int,
    goal: Int,
    progress: Float,
    goalReached: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 276.dp,
    strokeWidth: Dp = 15.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "ringProgress"
    )
    val animatedSteps by animateIntAsState(
        targetValue = steps.coerceAtLeast(0),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "animatedStepCount"
    )
    val activeColor by animateColorAsState(
        targetValue = if (goalReached) StrideThemeExtras.colors.success else MaterialTheme.colorScheme.primary,
        animationSpec = tween(durationMillis = 450),
        label = "ringColor"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val remaining = (goal - steps).coerceAtLeast(0)
    val percentage = if (goal > 0) ((steps.toFloat() / goal.toFloat()) * 100f).toInt() else 0

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val tickOuterRadius = this.size.minDimension / 2f - 2.dp.toPx()
            val ringRadius = tickOuterRadius - 14.dp.toPx() - strokePx / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Precision 60-tick outer ring (Nothing OS tactile detail)
            val tickCount = 60
            for (i in 0 until tickCount) {
                val angleDeg = -90.0 + (360.0 / tickCount) * i
                val rad = angleDeg * (PI / 180.0)
                val isMajor = i % 5 == 0
                val innerR = tickOuterRadius - if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                val passed = (i.toFloat() / tickCount.toFloat()) <= animatedProgress && animatedProgress > 0f
                val start = Offset(
                    center.x + (innerR * cos(rad)).toFloat(),
                    center.y + (innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuterRadius * cos(rad)).toFloat(),
                    center.y + (tickOuterRadius * sin(rad)).toFloat()
                )
                drawLine(
                    color = if (passed) activeColor.copy(alpha = 0.72f) else tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner track arc
            val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress sweep
            val sweep = animatedProgress * 360f
            if (sweep > 0.5f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Crisp marker dot on leading edge
                val endAngleRad = (-90f + sweep) * (PI / 180.0)
                val tipCenter = Offset(
                    center.x + (ringRadius * cos(endAngleRad)).toFloat(),
                    center.y + (ringRadius * sin(endAngleRad)).toFloat()
                )
                drawCircle(
                    color = surfaceColor,
                    radius = strokePx * 0.24f,
                    center = tipCenter
                )
            }
        }

        // Center metric stack
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Text(
                text = if (goalReached) "GOAL HIT" else "$percentage%",
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = activeColor
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FormatUtils.formatSteps(animatedSteps),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "of ${FormatUtils.formatSteps(goal)} steps",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = CircleShape,
                color = if (goalReached) {
                    StrideThemeExtras.colors.successContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = if (goalReached) {
                        "+${FormatUtils.formatSteps(steps - goal)} extra"
                    } else {
                        "${FormatUtils.formatSteps(remaining)} left"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (goalReached) {
                        StrideThemeExtras.colors.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * Compact stat card used on the Home dashboard and Statistics screen.
 */
@Composable
fun MetricCard(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    StrideCard(
        modifier = modifier,
        contentPadding = 16.dp
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

/**
 * Interactive pill-bar chart with dashed daily goal line and tap-to-inspect selection.
 */
@Composable
fun InteractiveBarChart(
    bars: List<ChartBarData>,
    selectedKey: String?,
    onSelectBar: (ChartBarData) -> Unit,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 156.dp,
    showValueLabels: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val maxGoal = bars.maxOfOrNull { it.goal } ?: 8_000L
    val maxSteps = bars.maxOfOrNull { it.steps } ?: 0L
    val yMax = max(maxGoal, maxSteps).coerceAtLeast(1_000L).toFloat() * 1.12f

    val goalLineColor = MaterialTheme.colorScheme.outline
    val activeColor = MaterialTheme.colorScheme.primary
    val successColor = StrideThemeExtras.colors.success
    val inactiveBarColor = MaterialTheme.colorScheme.surfaceVariant
    val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onBgColor = MaterialTheme.colorScheme.onBackground

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
        ) {
            // Dashed horizontal goal target reference line
            val goalRatio = (maxGoal.toFloat() / yMax).coerceIn(0.05f, 0.95f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height * (1f - goalRatio)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }

            // Bars laid out cleanly with tap targets
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(if (bars.size > 14) 3.dp else 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val isSelected = selectedKey == bar.key
                    val fraction = (bar.steps.toFloat() / yMax).coerceIn(0f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = if (bar.steps == 0L) 0.035f else fraction.coerceAtLeast(0.05f),
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                        label = "bar_${bar.key}"
                    )
                    val targetColor = when {
                        bar.goalReached && (isSelected || selectedKey == null || bar.isCurrent) -> successColor
                        isSelected -> activeColor
                        bar.isCurrent -> activeColor.copy(alpha = 0.85f)
                        bar.goalReached -> successColor.copy(alpha = 0.55f)
                        bar.steps > 0L -> onBgColor.copy(alpha = if (selectedKey == null) 0.24f else 0.16f)
                        else -> inactiveBarColor
                    }
                    val barColor by animateColorAsState(targetColor, tween(220), label = "barColor")

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectBar(bar)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (showValueLabels && (isSelected || bar.isCurrent) && bar.steps > 0L) {
                            Text(
                                text = FormatUtils.formatCompactSteps(bar.steps),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) barColor else mutedTextColor,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth(if (bars.size > 14) 0.88f else 0.66f)
                                    .fillMaxSize()
                            ) {
                                val h = size.height * animatedFraction
                                val top = size.height - h
                                val corner = (size.width / 2f).coerceAtMost(10.dp.toPx())
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, h),
                                    cornerRadius = CornerRadius(corner, corner)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // X-axis labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (bars.size > 14) 3.dp else 8.dp)
        ) {
            bars.forEach { bar ->
                val isSelected = selectedKey == bar.key
                val labelColor = when {
                    isSelected -> MaterialTheme.colorScheme.onBackground
                    bar.isCurrent -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected || bar.isCurrent) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Clean 7-column calendar activity heatmap showing circular completion progress per day.
 */
@Composable
fun CalendarActivityGrid(
    month: YearMonth,
    recordsByDate: Map<LocalDate, DailyStepRecord>,
    selectedDate: LocalDate,
    today: LocalDate,
    defaultGoal: Int,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val weekdayHeaders = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val firstOfMonth = month.atDay(1)
    val leadingEmptySlots = firstOfMonth.dayOfWeek.value - 1 // Monday = 1 -> 0 leading
    val totalDays = month.lengthOfMonth()
    val totalCells = ((leadingEmptySlots + totalDays + 6) / 7) * 7

    val activeColor = MaterialTheme.colorScheme.primary
    val successColor = StrideThemeExtras.colors.success
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.onBackground

    Column(modifier = modifier.fillMaxWidth()) {
        // Weekday header
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayHeaders.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Calendar rows
        for (week in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (dow in 0 until 7) {
                    val cellIndex = week * 7 + dow
                    val dayNumber = cellIndex - leadingEmptySlots + 1
                    if (dayNumber !in 1..totalDays) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date = month.atDay(dayNumber)
                        val record = recordsByDate[date]
                        val steps = record?.steps ?: 0
                        val goal = record?.goal ?: defaultGoal
                        val progress = if (goal > 0) (steps.toFloat() / goal).coerceIn(0f, 1f) else 0f
                        val goalHit = goal > 0 && steps >= goal
                        val isFuture = date.isAfter(today)
                        val isSelected = date == selectedDate
                        val isToday = date == today

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.surfaceVariant
                                    else Color.Transparent
                                )
                                .clickable(enabled = !isFuture) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDate(date)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                val stroke = 2.6.dp.toPx()
                                if (goalHit) {
                                    drawCircle(color = successColor.copy(alpha = 0.22f))
                                    drawCircle(
                                        color = successColor,
                                        style = Stroke(width = stroke)
                                    )
                                } else if (!isFuture && steps > 0) {
                                    drawCircle(
                                        color = trackColor,
                                        style = Stroke(width = stroke)
                                    )
                                    drawArc(
                                        color = activeColor,
                                        startAngle = -90f,
                                        sweepAngle = (progress * 360f).coerceAtLeast(8f),
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                } else if (isToday) {
                                    drawCircle(
                                        color = outlineColor.copy(alpha = 0.4f),
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                }
                            }
                            Text(
                                text = dayNumber.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || isToday || goalHit) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    }
                                ),
                                color = when {
                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    goalHit -> successColor
                                    isSelected -> MaterialTheme.colorScheme.onBackground
                                    steps > 0 -> MaterialTheme.colorScheme.onBackground
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
