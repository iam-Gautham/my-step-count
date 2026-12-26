package com.stride.stepcounter.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Daily aggregate step count row.
 * Using `dateEpochDay` (UTC-independent LocalDate.toEpochDay()) as primary key guarantees
 * at most one row per calendar day and makes date-range queries fast and index-free.
 */
@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey
    val dateEpochDay: Long,
    val steps: Int,
    val goalSnapshot: Int,
    val distanceMeters: Double,
    val caloriesKcal: Int,
    val activeMinutes: Int,
    val updatedAtMillis: Long
)
