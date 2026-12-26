package com.stride.stepcounter.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.stride.stepcounter.MainActivity
import com.stride.stepcounter.R
import com.stride.stepcounter.util.FormatUtils
import kotlin.math.max

/**
 * Single responsive Jetpack Glance widget backing Small (2×1), Medium (2×2),
 * and Large (4×2) home-screen widgets. Adapts cleanly whenever resized on
 * HyperOS, Pixel Launcher, or One UI.
 */
class TaktStepWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SMALL_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = TaktWidgetDataLoader.load(context)
        provideContent {
            TaktWidgetRoot(snapshot = snapshot)
        }
    }

    companion object {
        val SMALL_SIZE = DpSize(110.dp, 48.dp)    // 2×1 Compact
        val MEDIUM_SIZE = DpSize(150.dp, 120.dp)  // 2×2 Summary
        val LARGE_SIZE = DpSize(260.dp, 120.dp)   // 4×2 Dashboard
    }
}

@Composable
private fun TaktWidgetRoot(snapshot: TaktWidgetSnapshot) {
    val size = LocalSize.current
    val isLarge = size.width >= 245.dp && size.height >= 100.dp
    val isMedium = !isLarge && size.height >= 105.dp

    val containerModifier = GlanceModifier
        .fillMaxSize()
        .cornerRadius(24.dp)
        .background(TaktWidgetColors.background)
        .clickable(actionStartActivity<MainActivity>())

    Box(modifier = containerModifier) {
        when {
            isLarge -> LargeDashboardLayout(snapshot = snapshot)
            isMedium -> MediumSummaryLayout(snapshot = snapshot)
            else -> SmallCompactLayout(snapshot = snapshot)
        }
    }
}

/**
 * Small (2×1) Compact Widget:
 * Step count, Takt brand mark, goal percentage pill, and rounded progress bar.
 */
@Composable
private fun SmallCompactLayout(snapshot: TaktWidgetSnapshot) {
    val accent = if (snapshot.goalReached) TaktWidgetColors.emerald else TaktWidgetColors.coral
    val accentSoft = if (snapshot.goalReached) TaktWidgetColors.emeraldSoft else TaktWidgetColors.coralSoft

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_takt_widget_mark),
                contentDescription = snapshot.appName,
                modifier = GlanceModifier.size(16.dp)
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = snapshot.appName,
                style = TextStyle(
                    color = TaktWidgetColors.muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(accentSoft)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${snapshot.percentage}%",
                    style = TextStyle(
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = FormatUtils.formatSteps(snapshot.steps),
                style = TextStyle(
                    color = TaktWidgetColors.ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = "/ ${FormatUtils.formatCompactSteps(snapshot.goal.toLong())}",
                style = TextStyle(
                    color = TaktWidgetColors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier.padding(bottom = 3.dp),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        LinearProgressIndicator(
            progress = snapshot.progress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(6.dp)
                .cornerRadius(3.dp),
            color = accent,
            backgroundColor = TaktWidgetColors.track
        )
    }
}

/**
 * Medium (2×2) Summary Widget:
 * Step count, goal target, progress bar, percentage pill, Distance & Calories tiles.
 */
@Composable
private fun MediumSummaryLayout(snapshot: TaktWidgetSnapshot) {
    val accent = if (snapshot.goalReached) TaktWidgetColors.emerald else TaktWidgetColors.coral
    val accentSoft = if (snapshot.goalReached) TaktWidgetColors.emeraldSoft else TaktWidgetColors.coralSoft

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Header row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_takt_widget_mark),
                contentDescription = snapshot.appName,
                modifier = GlanceModifier.size(18.dp)
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = "TODAY",
                style = TextStyle(
                    color = TaktWidgetColors.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(accentSoft)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (snapshot.goalReached) "HIT" else "${snapshot.percentage}%",
                    style = TextStyle(
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = FormatUtils.formatSteps(snapshot.steps),
            style = TextStyle(
                color = TaktWidgetColors.ink,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Text(
            text = if (snapshot.permissionMissing) "Tap to enable sensor"
            else "of ${FormatUtils.formatSteps(snapshot.goal)} steps",
            style = TextStyle(
                color = TaktWidgetColors.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        LinearProgressIndicator(
            progress = snapshot.progress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(7.dp)
                .cornerRadius(4.dp),
            color = accent,
            backgroundColor = TaktWidgetColors.track
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Distance & Calories compact chips
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetStatChip(
                label = "DIST",
                value = snapshot.distanceText,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetStatChip(
                label = "KCAL",
                value = snapshot.caloriesText.removeSuffix(" kcal"),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

/**
 * Large (4×2) Detailed Dashboard Widget:
 * Left: Branding, date, hero step count, motivational message, progress bar, Distance & Calories.
 * Right: Weekly 7-day bar chart with goal-hit emerald highlights & today coral indicator.
 */
@Composable
private fun LargeDashboardLayout(snapshot: TaktWidgetSnapshot) {
    val accent = if (snapshot.goalReached) TaktWidgetColors.emerald else TaktWidgetColors.coral

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Dashboard Column
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    provider = ImageProvider(R.drawable.ic_takt_widget_mark),
                    contentDescription = snapshot.appName,
                    modifier = GlanceModifier.size(16.dp)
                )
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = "${snapshot.appName} · ${snapshot.dateLabel}",
                    style = TextStyle(
                        color = TaktWidgetColors.muted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = FormatUtils.formatSteps(snapshot.steps),
                    style = TextStyle(
                        color = TaktWidgetColors.ink,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "${snapshot.percentage}%",
                    style = TextStyle(
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.padding(bottom = 5.dp),
                    maxLines = 1
                )
            }

            Text(
                text = snapshot.message,
                style = TextStyle(
                    color = TaktWidgetColors.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            LinearProgressIndicator(
                progress = snapshot.progress,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .cornerRadius(4.dp),
                color = accent,
                backgroundColor = TaktWidgetColors.track
            )

            Spacer(modifier = GlanceModifier.height(9.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                WidgetStatChip(
                    label = "DIST",
                    value = snapshot.distanceText,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetStatChip(
                    label = "CALORIES",
                    value = snapshot.caloriesText,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }

        // Subtle vertical divider
        Box(
            modifier = GlanceModifier
                .width(1.dp)
                .fillMaxHeight()
                .background(TaktWidgetColors.divider)
        ) {}

        // Right Weekly Activity Chart Column
        Column(
            modifier = GlanceModifier
                .width(136.dp)
                .fillMaxHeight()
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WEEK",
                    style = TextStyle(
                        color = TaktWidgetColors.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = snapshot.weeklyTotalCompact,
                    style = TextStyle(
                        color = TaktWidgetColors.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            WeeklyGlanceBarChart(
                bars = snapshot.weeklyBars,
                maxBarHeight = 72.dp
            )
        }
    }
}

@Composable
private fun WidgetStatChip(
    label: String,
    value: String,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .cornerRadius(12.dp)
            .background(TaktWidgetColors.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = TaktWidgetColors.muted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = TextStyle(
                color = TaktWidgetColors.ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WeeklyGlanceBarChart(
    bars: List<WidgetDayBar>,
    maxBarHeight: Dp
) {
    val maxSteps = bars.maxOfOrNull { it.steps } ?: 0L
    val maxGoal = bars.maxOfOrNull { it.goal } ?: 8_000L
    val yMax = max(maxSteps, maxGoal).coerceAtLeast(1_000L).toFloat()

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        bars.forEach { bar ->
            val fraction = (bar.steps.toFloat() / yMax).coerceIn(0f, 1f)
            val barHeightDp = (maxBarHeight.value * fraction).coerceAtLeast(
                if (bar.steps > 0L) 8f else 4f
            ).dp
            val barColor = when {
                bar.goalReached -> TaktWidgetColors.emerald
                bar.isToday -> TaktWidgetColors.coral
                bar.steps > 0L -> TaktWidgetColors.barNeutral
                else -> TaktWidgetColors.track
            }
            val labelColor = if (bar.isToday) TaktWidgetColors.coral else TaktWidgetColors.muted

            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = GlanceModifier
                        .height(maxBarHeight)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(10.dp)
                            .height(barHeightDp)
                            .cornerRadius(5.dp)
                            .background(barColor)
                    ) {}
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = bar.dayInitial,
                    style = TextStyle(
                        color = labelColor,
                        fontSize = 9.sp,
                        fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
