package com.stride.stepcounter.domain.model

import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Pure Kotlin formulas for estimating stride length, distance, calories,
 * active walking duration, streaks, and non-intrusive motivational copy.
 */
object StepMetricsCalculator {

    private const val DEFAULT_STRIDE_METERS = 0.72
    private const val HEIGHT_TO_STRIDE_RATIO = 0.415
    private const val KCAL_PER_KG_PER_KM = 0.72 // Brisk/casual walking net energy estimate
    private const val AVERAGE_CADENCE_STEPS_PER_MIN = 105.0

    fun strideLengthMeters(preferences: UserPreferences): Double {
        return when {
            preferences.customStrideCm in 35..130 -> preferences.customStrideCm / 100.0
            preferences.heightCm in 100..240 -> (preferences.heightCm * HEIGHT_TO_STRIDE_RATIO) / 100.0
            else -> DEFAULT_STRIDE_METERS
        }
    }

    fun distanceMeters(steps: Int, preferences: UserPreferences): Double {
        if (steps <= 0) return 0.0
        return steps * strideLengthMeters(preferences)
    }

    fun caloriesKcal(steps: Int, preferences: UserPreferences): Int {
        if (steps <= 0) return 0
        val distanceKm = distanceMeters(steps, preferences) / 1000.0
        val weight = preferences.weightKg.coerceIn(30, 220)
        return (distanceKm * weight * KCAL_PER_KG_PER_KM).roundToInt()
    }

    fun activeMinutes(steps: Int): Int {
        if (steps <= 0) return 0
        return (steps / AVERAGE_CADENCE_STEPS_PER_MIN).roundToInt().coerceAtLeast(if (steps >= 40) 1 else 0)
    }

    fun metersToMiles(meters: Double): Double = meters / 1609.344

    fun metersToKilometers(meters: Double): Double = meters / 1000.0

    fun estimatedMinutesRemaining(remainingSteps: Int): Int {
        if (remainingSteps <= 0) return 0
        return (remainingSteps / AVERAGE_CADENCE_STEPS_PER_MIN).roundToInt().coerceAtLeast(1)
    }

    /**
     * Computes current and longest consecutive day streaks where goal was reached.
     * Current streak remains alive if today isn't finished yet as long as yesterday hit the goal.
     */
    fun computeStreaks(records: List<DailyStepRecord>, today: LocalDate): Pair<Int, Int> {
        val goalHitDates = records
            .filter { it.goalReached }
            .map { it.date }
            .toSortedSet()

        if (goalHitDates.isEmpty()) return 0 to 0

        // Longest streak across all history
        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (date in goalHitDates) {
            run = if (prev != null && prev.plusDays(1) == date) run + 1 else 1
            if (run > longest) longest = run
            prev = date
        }

        // Current streak ending today or yesterday
        var current = 0
        var cursor = if (goalHitDates.contains(today)) today else today.minusDays(1)
        while (goalHitDates.contains(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }

        return current to longest
    }

    /**
     * Quiet, factual, non-intrusive status message for the dashboard.
     */
    fun motivationalMessage(record: DailyStepRecord, userName: String): String {
        val nameSuffix = if (userName.isNotBlank()) ", ${userName.trim().substringBefore(" ")}" else ""
        val pct = record.rawPercentage
        val remainingMins = estimatedMinutesRemaining(record.remainingSteps)
        return when {
            record.steps == 0 ->
                "Ready when you are$nameSuffix. Every step is counted quietly on-device."
            record.goalReached && pct >= 150 ->
                "Remarkable day$nameSuffix. You're at $pct% of your daily target."
            record.goalReached ->
                "Daily goal complete$nameSuffix. Enjoy the extra momentum."
            pct >= 80 ->
                "Almost there — roughly $remainingMins min of walking left."
            pct >= 50 ->
                "Past halfway. A $remainingMins min walk closes out the day."
            pct >= 20 ->
                "Steady pace$nameSuffix. ${"%,d".format(record.remainingSteps)} steps remaining."
            else ->
                "Good start. Short walks add up quickly across the day."
        }
    }
}
