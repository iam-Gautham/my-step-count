package com.stride.stepcounter.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.ChartBarData
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.domain.model.StatsPeriod
import com.stride.stepcounter.domain.model.StatsSummary
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import com.stride.stepcounter.domain.model.UserPreferences
import com.stride.stepcounter.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class StatisticsUiState(
    val period: StatsPeriod = StatsPeriod.DAILY,
    val bars: List<ChartBarData> = emptyList(),
    val selectedBarKey: String? = null,
    val summary: StatsSummary = StatsSummary(
        totalSteps = 0L,
        averageDailySteps = 0,
        bestDay = null,
        goalsHitCount = 0,
        totalTrackedDays = 0,
        currentStreakDays = 0,
        longestStreakDays = 0,
        totalDistanceMeters = 0.0,
        totalCaloriesKcal = 0,
        totalActiveMinutes = 0
    ),
    val preferences: UserPreferences = UserPreferences()
)

class StatisticsViewModel(
    repository: StepRepository
) : ViewModel() {

    private val _period = MutableStateFlow(StatsPeriod.DAILY)
    private val _selectedKey = MutableStateFlow<String?>(null)
    private val monthShortFormatter = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())

    val uiState: StateFlow<StatisticsUiState> = combine(
        repository.observeAllRecords(),
        repository.userPreferences,
        _period,
        _selectedKey
    ) { allRecords, prefs, period, selectedKey ->
        val today = LocalDate.now()
        val recordsByDate = allRecords.associateBy { it.date }
        val activeRecords = allRecords.filter { it.steps > 0 }

        val bars = when (period) {
            StatsPeriod.DAILY -> buildDailyBars(today, recordsByDate, prefs.dailyStepGoal)
            StatsPeriod.WEEKLY -> buildWeeklyBars(today, recordsByDate, prefs.dailyStepGoal)
            StatsPeriod.MONTHLY -> buildMonthlyBars(today, recordsByDate, prefs.dailyStepGoal)
        }

        val totalSteps = activeRecords.sumOf { it.steps.toLong() }
        val averageDaily = if (activeRecords.isNotEmpty()) {
            (totalSteps / activeRecords.size).toInt()
        } else 0
        val bestDay = activeRecords.maxByOrNull { it.steps }
        val goalsHit = activeRecords.count { it.goalReached }
        val (currentStreak, longestStreak) = StepMetricsCalculator.computeStreaks(allRecords, today)

        StatisticsUiState(
            period = period,
            bars = bars,
            selectedBarKey = selectedKey,
            summary = StatsSummary(
                totalSteps = totalSteps,
                averageDailySteps = averageDaily,
                bestDay = bestDay,
                goalsHitCount = goalsHit,
                totalTrackedDays = activeRecords.size,
                currentStreakDays = currentStreak,
                longestStreakDays = longestStreak,
                totalDistanceMeters = activeRecords.sumOf { it.distanceMeters },
                totalCaloriesKcal = activeRecords.sumOf { it.caloriesKcal },
                totalActiveMinutes = activeRecords.sumOf { it.activeMinutes }
            ),
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatisticsUiState()
    )

    fun setPeriod(period: StatsPeriod) {
        _period.value = period
        _selectedKey.value = null
    }

    fun selectBar(bar: ChartBarData) {
        _selectedKey.value = if (_selectedKey.value == bar.key) null else bar.key
    }

    private fun buildDailyBars(
        today: LocalDate,
        map: Map<LocalDate, DailyStepRecord>,
        defaultGoal: Int
    ): List<ChartBarData> {
        return (13 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val record = map[date]
            val steps = (record?.steps ?: 0).toLong()
            val goal = (record?.goal ?: defaultGoal).toLong()
            ChartBarData(
                key = "d_${date.toEpochDay()}",
                label = if (offset == 0) "T" else date.dayOfMonth.toString(),
                subLabel = FormatUtils.formatRelativeDay(date, today),
                steps = steps,
                goal = goal,
                goalReached = goal > 0L && steps >= goal,
                isCurrent = offset == 0,
                date = date
            )
        }
    }

    private fun buildWeeklyBars(
        today: LocalDate,
        map: Map<LocalDate, DailyStepRecord>,
        defaultGoal: Int
    ): List<ChartBarData> {
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (7 downTo 0).map { weeksAgo ->
            val start = currentWeekStart.minusWeeks(weeksAgo.toLong())
            val end = start.plusDays(6)
            var sumSteps = 0L
            var sumGoal = 0L
            for (d in 0L..6L) {
                val date = start.plusDays(d)
                val record = map[date]
                sumSteps += (record?.steps ?: 0).toLong()
                sumGoal += (record?.goal ?: defaultGoal).toLong()
            }
            val label = if (weeksAgo == 0) "Now" else start.dayOfMonth.toString()
            val subLabel = "${FormatUtils.formatShortDate(start)} – ${FormatUtils.formatShortDate(end)}"
            ChartBarData(
                key = "w_${start.toEpochDay()}",
                label = label,
                subLabel = subLabel,
                steps = sumSteps,
                goal = sumGoal,
                goalReached = sumGoal > 0L && sumSteps >= sumGoal,
                isCurrent = weeksAgo == 0,
                date = start
            )
        }
    }

    private fun buildMonthlyBars(
        today: LocalDate,
        map: Map<LocalDate, DailyStepRecord>,
        defaultGoal: Int
    ): List<ChartBarData> {
        val currentMonth = YearMonth.from(today)
        return (5 downTo 0).map { monthsAgo ->
            val month = currentMonth.minusMonths(monthsAgo.toLong())
            val daysInMonth = month.lengthOfMonth()
            var sumSteps = 0L
            var sumGoal = 0L
            for (day in 1..daysInMonth) {
                val date = month.atDay(day)
                val record = map[date]
                sumSteps += (record?.steps ?: 0).toLong()
                sumGoal += (record?.goal ?: defaultGoal).toLong()
            }
            ChartBarData(
                key = "m_${month.year}_${month.monthValue}",
                label = month.atDay(1).format(monthShortFormatter),
                subLabel = FormatUtils.formatMonthYear(month.atDay(1)),
                steps = sumSteps,
                goal = sumGoal,
                goalReached = sumGoal > 0L && sumSteps >= sumGoal,
                isCurrent = monthsAgo == 0,
                date = month.atDay(1)
            )
        }
    }

    class Factory(
        private val repository: StepRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatisticsViewModel(repository) as T
        }
    }
}
