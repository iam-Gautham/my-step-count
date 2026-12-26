package com.stride.stepcounter.util

import com.stride.stepcounter.domain.model.DistanceUnit
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object FormatUtils {

    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val weekdayShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun formatSteps(steps: Int): String = NumberFormat.getIntegerInstance().format(steps)
    fun formatSteps(steps: Long): String = NumberFormat.getIntegerInstance().format(steps)

    fun formatDistanceValue(meters: Double, unit: DistanceUnit): String {
        val value = when (unit) {
            DistanceUnit.KILOMETERS -> StepMetricsCalculator.metersToKilometers(meters)
            DistanceUnit.MILES -> StepMetricsCalculator.metersToMiles(meters)
        }
        return String.format(Locale.getDefault(), "%.2f", value)
    }

    fun distanceUnitLabel(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.KILOMETERS -> "km"
        DistanceUnit.MILES -> "mi"
    }

    fun formatDuration(minutes: Int): String {
        if (minutes <= 0) return "0m"
        val hrs = minutes / 60
        val mins = minutes % 60
        return when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    }

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatMonthYear(date: LocalDate): String = date.format(monthYearFormatter)

    fun formatWeekdayInitial(date: LocalDate): String =
        date.format(weekdayShortFormatter).take(1).uppercase(Locale.getDefault())

    fun formatWeekdayShort(date: LocalDate): String =
        date.format(weekdayShortFormatter)

    fun formatRelativeDay(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> formatShortDate(date)
        }
    }

    fun formatLastSynced(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Not synced yet"
        val instant = Instant.ofEpochMilli(epochMillis)
        val localTime = instant.atZone(ZoneId.systemDefault()).toLocalTime()
        return localTime.format(timeFormatter)
    }

    fun formatCompactSteps(steps: Long): String {
        return when {
            steps >= 1000L -> {
                val k = steps / 1000.0
                if (k >= 10.0) String.format(Locale.getDefault(), "%.0fk", k)
                else String.format(Locale.getDefault(), "%.1fk", k)
            }
            else -> steps.toString()
        }
    }
}
