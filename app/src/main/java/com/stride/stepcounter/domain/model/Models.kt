package com.stride.stepcounter.domain.model

import java.time.LocalDate

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class DistanceUnit {
    KILOMETERS,
    MILES
}

enum class StatsPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class TrackingStatus {
    ACTIVE,
    PERMISSION_REQUIRED,
    SENSOR_UNAVAILABLE,
    INITIALIZING
}

/**
 * Persisted user profile & app preferences stored locally in DataStore.
 */
data class UserPreferences(
    val userName: String = "",
    val dailyStepGoal: Int = 8_000,
    val distanceUnit: DistanceUnit = DistanceUnit.KILOMETERS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val heightCm: Int = 170,
    val weightKg: Int = 68,
    /** If > 0, overrides height-derived stride length in centimeters. */
    val customStrideCm: Int = 0
)

/**
 * Lightweight hardware sensor checkpoint persisted in DataStore.
 * Used to compute exact deltas across app restarts, process kills,
 * midnight rollovers, and device reboots without duplicate counting.
 */
data class SensorCheckpoint(
    val initialized: Boolean = false,
    val lastRawCounter: Long = -1L,
    val lastBootCount: Int = -1,
    val lastDateEpochDay: Long = 0L,
    val lastUpdatedAtMillis: Long = 0L
)

/**
 * Domain model representing a single calendar day of walking activity.
 */
data class DailyStepRecord(
    val date: LocalDate,
    val steps: Int,
    val goal: Int,
    val distanceMeters: Double,
    val caloriesKcal: Int,
    val activeMinutes: Int,
    val updatedAtMillis: Long
) {
    val progress: Float
        get() = if (goal <= 0) 0f else (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    val rawPercentage: Int
        get() = if (goal <= 0) 0 else ((steps.toFloat() / goal.toFloat()) * 100f).toInt()

    val remainingSteps: Int
        get() = (goal - steps).coerceAtLeast(0)

    val goalReached: Boolean
        get() = goal > 0 && steps >= goal
}

/**
 * Aggregated statistics returned for the Statistics tab.
 */
data class StatsSummary(
    val totalSteps: Long,
    val averageDailySteps: Int,
    val bestDay: DailyStepRecord?,
    val goalsHitCount: Int,
    val totalTrackedDays: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val totalDistanceMeters: Double,
    val totalCaloriesKcal: Int,
    val totalActiveMinutes: Int
)

/**
 * Bar entry rendered inside interactive charts.
 */
data class ChartBarData(
    val key: String,
    val label: String,
    val subLabel: String,
    val steps: Long,
    val goal: Long,
    val goalReached: Boolean,
    val isCurrent: Boolean,
    val date: LocalDate? = null
)
