package com.stride.stepcounter.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

data class HistoryUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val today: LocalDate = LocalDate.now(),
    val recordsByDate: Map<LocalDate, DailyStepRecord> = emptyMap(),
    val selectedRecord: DailyStepRecord = StepRepository.emptyRecord(LocalDate.now(), 8_000),
    val monthTotalSteps: Long = 0L,
    val monthGoalsHit: Int = 0,
    val monthActiveDays: Int = 0,
    val recentRecords: List<DailyStepRecord> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

class HistoryViewModel(
    repository: StepRepository
) : ViewModel() {

    private val _visibleMonth = MutableStateFlow(YearMonth.now())
    private val _selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.observeAllRecords(),
        repository.userPreferences,
        _visibleMonth,
        _selectedDate
    ) { allRecords, prefs, month, selectedDate ->
        val today = LocalDate.now()
        val byDate = allRecords.associateBy { it.date }
        val monthRecords = allRecords.filter { YearMonth.from(it.date) == month }
        val selectedRecord = byDate[selectedDate]
            ?: StepRepository.emptyRecord(selectedDate, prefs.dailyStepGoal)

        HistoryUiState(
            visibleMonth = month,
            selectedDate = selectedDate,
            today = today,
            recordsByDate = byDate,
            selectedRecord = selectedRecord,
            monthTotalSteps = monthRecords.sumOf { it.steps.toLong() },
            monthGoalsHit = monthRecords.count { it.goalReached },
            monthActiveDays = monthRecords.count { it.steps > 0 },
            recentRecords = allRecords.take(30),
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun previousMonth() {
        _visibleMonth.value = _visibleMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        val next = _visibleMonth.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) {
            _visibleMonth.value = next
        }
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _visibleMonth.value = YearMonth.from(date)
    }

    class Factory(
        private val repository: StepRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(repository) as T
        }
    }
}
