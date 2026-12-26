package com.stride.stepcounter

import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import com.stride.stepcounter.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StepMetricsCalculatorTest {

    @Test
    fun strideLength_usesCustomWhenConfiguredOtherwiseHeightRatio() {
        val autoPrefs = UserPreferences(heightCm = 180, customStrideCm = 0)
        assertEquals(0.747, StepMetricsCalculator.strideLengthMeters(autoPrefs), 0.001)

        val customPrefs = UserPreferences(heightCm = 180, customStrideCm = 82)
        assertEquals(0.82, StepMetricsCalculator.strideLengthMeters(customPrefs), 0.001)
    }

    @Test
    fun distanceAndCalories_scaleWithStepsAndWeight() {
        val prefs = UserPreferences(heightCm = 175, weightKg = 70, customStrideCm = 75)
        val distance = StepMetricsCalculator.distanceMeters(10_000, prefs)
        assertEquals(7_500.0, distance, 0.01)

        val calories = StepMetricsCalculator.caloriesKcal(10_000, prefs)
        assertEquals(378, calories)

        assertEquals(95, StepMetricsCalculator.activeMinutes(10_000))
    }

    @Test
    fun computeStreaks_keepsStreakAliveThroughYesterday() {
        val today = LocalDate.of(2026, 12, 26)
        val records = listOf(
            record(today.minusDays(10), 9_000, 8_000),
            record(today.minusDays(9), 8_500, 8_000),
            record(today.minusDays(8), 8_200, 8_000),
            record(today.minusDays(7), 9_100, 8_000), // 4-day historical best
            record(today.minusDays(3), 4_000, 8_000),
            record(today.minusDays(2), 8_100, 8_000),
            record(today.minusDays(1), 8_400, 8_000),
            record(today, 2_000, 8_000) // today in progress
        )

        val (current, longest) = StepMetricsCalculator.computeStreaks(records, today)
        assertEquals(2, current)
        assertEquals(4, longest)
    }

    @Test
    fun computeStreaks_includesTodayWhenGoalReached() {
        val today = LocalDate.of(2026, 12, 26)
        val records = listOf(
            record(today.minusDays(2), 8_000, 8_000),
            record(today.minusDays(1), 9_200, 8_000),
            record(today, 8_050, 8_000)
        )

        val (current, longest) = StepMetricsCalculator.computeStreaks(records, today)
        assertEquals(3, current)
        assertEquals(3, longest)
    }

    @Test
    fun motivationalMessage_changesCalmlyWithProgress() {
        val today = LocalDate.of(2026, 12, 26)
        val zero = StepMetricsCalculator.motivationalMessage(record(today, 0, 8_000), "Arjun")
        val done = StepMetricsCalculator.motivationalMessage(record(today, 8_500, 8_000), "Arjun")

        assertTrue(zero.contains("Ready"))
        assertTrue(done.contains("complete"))
    }

    private fun record(date: LocalDate, steps: Int, goal: Int): DailyStepRecord = DailyStepRecord(
        date = date,
        steps = steps,
        goal = goal,
        distanceMeters = 0.0,
        caloriesKcal = 0,
        activeMinutes = 0,
        updatedAtMillis = 0L
    )
}
