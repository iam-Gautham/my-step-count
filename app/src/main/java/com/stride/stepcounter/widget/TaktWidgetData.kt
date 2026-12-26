package com.stride.stepcounter.widget

import android.content.Context
import com.stride.stepcounter.R
import com.stride.stepcounter.data.local.StrideDatabase
import com.stride.stepcounter.data.preferences.UserPreferencesRepository
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.DistanceUnit
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import com.stride.stepcounter.util.DeviceCompatibility
import com.stride.stepcounter.util.FormatUtils
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WidgetDayBar(
    val dayInitial: String,
    val steps: Long,
    val goal: Long,
    val goalReached: Boolean,
    val isToday: Boolean
)

/**
 * Lightweight immutable snapshot rendered by all Takt Jetpack Glance widgets.
 * Derived strictly from the same Room database & DataStore used by the main app.
 */
data class TaktWidgetSnapshot(
    val steps: Int,
    val goal: Int,
    val progress: Float,
    val percentage: Int,
    val goalReached: Boolean,
    val distanceText: String,
    val caloriesText: String,
    val dateLabel: String,
    val appName: String,
    val message: String,
    val weeklyTotalCompact: String,
    val weeklyBars: List<WidgetDayBar>,
    val permissionMissing: Boolean,
    val sensorUnavailable: Boolean
)

object TaktWidgetDataLoader {

    private val shortDateHeader = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

    suspend fun load(context: Context): TaktWidgetSnapshot {
        val today = LocalDate.now()
        return runCatching {
            val prefsRepo = UserPreferencesRepository(context)
            val prefs = prefsRepo.getPreferences()
            val dao = StrideDatabase.getInstance(context).dailyStepsDao()
            val start = today.minusDays(6)
            val entities = dao.observeRange(start.toEpochDay(), today.toEpochDay()).first()
            val byEpochDay = entities.associateBy { it.dateEpochDay }

            val todayEntity = byEpochDay[today.toEpochDay()]
            val steps = (todayEntity?.steps ?: 0).coerceAtLeast(0)
            val goal = (todayEntity?.goalSnapshot ?: prefs.dailyStepGoal).coerceAtLeast(1_000)

            val record = StepRepository.emptyRecord(today, goal).copy(
                steps = steps,
                goal = goal,
                distanceMeters = StepMetricsCalculator.distanceMeters(steps, prefs),
                caloriesKcal = StepMetricsCalculator.caloriesKcal(steps, prefs),
                activeMinutes = StepMetricsCalculator.activeMinutes(steps),
                updatedAtMillis = todayEntity?.updatedAtMillis ?: 0L
            )

            val unitLabel = FormatUtils.distanceUnitLabel(prefs.distanceUnit)
            val distanceValue = FormatUtils.formatDistanceValue(record.distanceMeters, prefs.distanceUnit)

            val bars = (6 downTo 0).map { offset ->
                val date = today.minusDays(offset.toLong())
                val row = byEpochDay[date.toEpochDay()]
                val daySteps = (row?.steps ?: 0).toLong()
                val dayGoal = (row?.goalSnapshot ?: prefs.dailyStepGoal).toLong()
                WidgetDayBar(
                    dayInitial = FormatUtils.formatWeekdayInitial(date),
                    steps = daySteps,
                    goal = dayGoal,
                    goalReached = dayGoal > 0L && daySteps >= dayGoal,
                    isToday = offset == 0
                )
            }

            val weeklyTotal = bars.sumOf { it.steps }
            val hasPermission = DeviceCompatibility.hasActivityRecognitionPermission(context)
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
            val hasSensor = sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null

            val conciseMessage = when {
                !hasSensor -> "Step sensor unavailable on this device"
                !hasPermission -> "Tap to allow Physical Activity"
                record.goalReached -> "Daily goal complete"
                record.steps == 0 -> "Ready when you are"
                record.rawPercentage >= 80 -> {
                    val mins = StepMetricsCalculator.estimatedMinutesRemaining(record.remainingSteps)
                    "Almost there · ~${mins}m left"
                }
                else -> "${FormatUtils.formatSteps(record.remainingSteps)} steps remaining"
            }

            val appName = context.getString(R.string.app_name)
            TaktWidgetSnapshot(
                steps = steps,
                goal = goal,
                progress = record.progress,
                percentage = record.rawPercentage,
                goalReached = record.goalReached,
                distanceText = "$distanceValue $unitLabel",
                caloriesText = "${FormatUtils.formatSteps(record.caloriesKcal)} kcal",
                dateLabel = today.format(shortDateHeader).uppercase(Locale.getDefault()),
                appName = appName,
                message = conciseMessage,
                weeklyTotalCompact = FormatUtils.formatCompactSteps(weeklyTotal),
                weeklyBars = bars,
                permissionMissing = !hasPermission,
                sensorUnavailable = !hasSensor
            )
        }.getOrElse {
            fallbackSnapshot(context, today)
        }
    }

    private fun fallbackSnapshot(context: Context, today: LocalDate): TaktWidgetSnapshot {
        val appName = context.getString(R.string.app_name)
        val emptyBars = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            WidgetDayBar(
                dayInitial = FormatUtils.formatWeekdayInitial(d),
                steps = 0L,
                goal = 8_000L,
                goalReached = false,
                isToday = offset == 0
            )
        }
        return TaktWidgetSnapshot(
            steps = 0,
            goal = 8_000,
            progress = 0f,
            percentage = 0,
            goalReached = false,
            distanceText = "0.00 ${FormatUtils.distanceUnitLabel(DistanceUnit.KILOMETERS)}",
            caloriesText = "0 kcal",
            dateLabel = today.format(shortDateHeader).uppercase(Locale.getDefault()),
            appName = appName,
            message = context.getString(R.string.widget_tap_to_open, appName),
            weeklyTotalCompact = "0",
            weeklyBars = emptyBars,
            permissionMissing = false,
            sensorUnavailable = false
        )
    }
}
