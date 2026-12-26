package com.stride.stepcounter.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.ChartBarData
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import com.stride.stepcounter.domain.model.TrackingStatus
import com.stride.stepcounter.domain.model.UserPreferences
import com.stride.stepcounter.sensor.StepSensorTracker
import com.stride.stepcounter.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val todayRecord: DailyStepRecord = StepRepository.emptyRecord(LocalDate.now(), 8_000),
    val preferences: UserPreferences = UserPreferences(),
    val trackingStatus: TrackingStatus = TrackingStatus.INITIALIZING,
    val weeklyBars: List<ChartBarData> = emptyList(),
    val selectedBarKey: String? = null,
    val motivationalMessage: String = "",
    val lastSyncedMillis: Long = 0L,
    val currentStreakDays: Int = 0
)

class HomeViewModel(
    private val repository: StepRepository,
    private val sensorTracker: StepSensorTracker
) : ViewModel() {

    private val _selectedBarKey = MutableStateFlow<String?>(null)
    private val _todayFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<HomeUiState> = combine(
        _todayFlow,
        repository.observeAllRecords(),
        repository.userPreferences,
        sensorTracker.trackingStatus,
        sensorTracker.livePendingDelta,
        _selectedBarKey
    ) { values ->
        val today = values[0] as LocalDate
        @Suppress("UNCHECKED_CAST")
        val allRecords = values[1] as List<DailyStepRecord>
        val prefs = values[2] as UserPreferences
        val trackingStatus = values[3] as TrackingStatus
        val liveDelta = values[4] as Int
        val selectedKey = values[5] as String?

        val recordMap = allRecords.associateBy { it.date }
        val persistedToday = recordMap[today] ?: StepRepository.emptyRecord(today, prefs.dailyStepGoal)

        // Overlay smooth in-memory delta between throttled Room writes
        val effectiveSteps = (persistedToday.steps + liveDelta).coerceAtLeast(0)
        val liveTodayRecord = persistedToday.copy(
            steps = effectiveSteps,
            goal = prefs.dailyStepGoal,
            distanceMeters = StepMetricsCalculator.distanceMeters(effectiveSteps, prefs),
            caloriesKcal = StepMetricsCalculator.caloriesKcal(effectiveSteps, prefs),
            activeMinutes = StepMetricsCalculator.activeMinutes(effectiveSteps)
        )

        val bars = (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val dayRecord = if (date == today) liveTodayRecord else recordMap[date]
            val steps = (dayRecord?.steps ?: 0).toLong()
            val goal = (dayRecord?.goal ?: prefs.dailyStepGoal).toLong()
            ChartBarData(
                key = date.toEpochDay().toString(),
                label = FormatUtils.formatWeekdayInitial(date),
                subLabel = FormatUtils.formatRelativeDay(date, today),
                steps = steps,
                goal = goal,
                goalReached = goal > 0L && steps >= goal,
                isCurrent = date == today,
                date = date
            )
        }

        val combinedForStreak = allRecords
            .filter { it.date != today }
            .plus(liveTodayRecord)
        val (currentStreak, _) = StepMetricsCalculator.computeStreaks(combinedForStreak, today)

        HomeUiState(
            today = today,
            todayRecord = liveTodayRecord,
            preferences = prefs,
            trackingStatus = trackingStatus,
            weeklyBars = bars,
            selectedBarKey = selectedKey,
            motivationalMessage = StepMetricsCalculator.motivationalMessage(liveTodayRecord, prefs.userName),
            lastSyncedMillis = persistedToday.updatedAtMillis,
            currentStreakDays = currentStreak
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun refreshTodayAndSync() {
        _todayFlow.value = LocalDate.now()
        sensorTracker.refreshStatus()
        sensorTracker.triggerImmediateSync()
    }

    fun selectWeeklyBar(bar: ChartBarData) {
        _selectedBarKey.value = if (_selectedBarKey.value == bar.key) null else bar.key
    }

    class Factory(
        private val repository: StepRepository,
        private val sensorTracker: StepSensorTracker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, sensorTracker) as T
        }
    }
}
