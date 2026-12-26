package com.stride.stepcounter.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.DistanceUnit
import com.stride.stepcounter.domain.model.SensorCheckpoint
import com.stride.stepcounter.domain.model.ThemeMode
import com.stride.stepcounter.domain.model.TrackingStatus
import com.stride.stepcounter.domain.model.UserPreferences
import com.stride.stepcounter.sensor.StepSensorTracker
import com.stride.stepcounter.util.DeviceCompatibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val checkpoint: SensorCheckpoint = SensorCheckpoint(),
    val trackingStatus: TrackingStatus = TrackingStatus.INITIALIZING,
    val isXiaomiDevice: Boolean = false,
    val deviceLabel: String = "",
    val ignoringBatteryOptimizations: Boolean = false
)

class SettingsViewModel(
    private val context: Context,
    private val repository: StepRepository,
    private val sensorTracker: StepSensorTracker
) : ViewModel() {

    private val _batteryUnrestricted = MutableStateFlow(
        DeviceCompatibility.isIgnoringBatteryOptimizations(context)
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.userPreferences,
        repository.checkpointFlow,
        sensorTracker.trackingStatus,
        _batteryUnrestricted
    ) { prefs, checkpoint, trackingStatus, unrestricted ->
        SettingsUiState(
            preferences = prefs,
            checkpoint = checkpoint,
            trackingStatus = trackingStatus,
            isXiaomiDevice = DeviceCompatibility.isXiaomiFamilyDevice(),
            deviceLabel = DeviceCompatibility.deviceDisplayLabel(),
            ignoringBatteryOptimizations = unrestricted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            isXiaomiDevice = DeviceCompatibility.isXiaomiFamilyDevice(),
            deviceLabel = DeviceCompatibility.deviceDisplayLabel(),
            ignoringBatteryOptimizations = DeviceCompatibility.isIgnoringBatteryOptimizations(context)
        )
    )

    fun refreshDeviceStatus() {
        _batteryUnrestricted.value = DeviceCompatibility.isIgnoringBatteryOptimizations(context)
        sensorTracker.refreshStatus()
    }

    fun updateDailyGoal(goal: Int) {
        viewModelScope.launch { repository.updateDailyGoal(goal) }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch { repository.updateUserName(name) }
    }

    fun updateDistanceUnit(unit: DistanceUnit) {
        viewModelScope.launch { repository.updateDistanceUnit(unit) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun updateDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.updateDynamicColor(enabled) }
    }

    fun updateBodyMetrics(heightCm: Int, weightKg: Int, customStrideCm: Int) {
        viewModelScope.launch { repository.updateBodyMetrics(heightCm, weightKg, customStrideCm) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            sensorTracker.triggerImmediateSync()
        }
    }

    class Factory(
        private val context: Context,
        private val repository: StepRepository,
        private val sensorTracker: StepSensorTracker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(context.applicationContext, repository, sensorTracker) as T
        }
    }
}
