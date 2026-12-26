package com.stride.stepcounter.data.repository

import androidx.room.withTransaction
import com.stride.stepcounter.data.local.DailyStepsDao
import com.stride.stepcounter.data.local.DailyStepsEntity
import com.stride.stepcounter.data.local.StrideDatabase
import com.stride.stepcounter.data.preferences.UserPreferencesRepository
import com.stride.stepcounter.domain.model.DailyStepRecord
import com.stride.stepcounter.domain.model.SensorCheckpoint
import com.stride.stepcounter.domain.model.StepMetricsCalculator
import com.stride.stepcounter.domain.model.UserPreferences
import com.stride.stepcounter.domain.tracker.ReconciliationResult
import com.stride.stepcounter.domain.tracker.StepDeltaCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Single source of truth for step records, user preferences, and atomic
 * sensor-checkpoint reconciliation.
 */
class StepRepository(
    private val database: StrideDatabase,
    private val dao: DailyStepsDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val onDataChanged: (() -> Unit)? = null
) {
    /** Guards concurrent reconciliation from UI resume, receiver, and WorkManager. */
    private val reconcileMutex = Mutex()

    val userPreferences: Flow<UserPreferences> = preferencesRepository.userPreferencesFlow
    val checkpointFlow: Flow<SensorCheckpoint> = preferencesRepository.checkpointFlow

    fun observeDay(date: LocalDate): Flow<DailyStepRecord> {
        return combine(
            dao.observeDay(date.toEpochDay()),
            userPreferences
        ) { entity, prefs ->
            entity?.toDomain() ?: emptyRecord(date, prefs.dailyStepGoal)
        }
    }

    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<DailyStepRecord>> {
        return dao.observeRange(start.toEpochDay(), end.toEpochDay())
            .map { list -> list.map { it.toDomain() } }
    }

    fun observeAllRecords(): Flow<List<DailyStepRecord>> {
        return dao.observeAllDescending().map { list -> list.map { it.toDomain() } }
    }

    suspend fun getCheckpoint(): SensorCheckpoint = preferencesRepository.getCheckpoint()

    suspend fun getPreferences(): UserPreferences = preferencesRepository.getPreferences()

    /**
     * Atomically reconciles a hardware TYPE_STEP_COUNTER reading with the stored
     * checkpoint and updates Room only when steps actually increased or a new day began.
     */
    suspend fun reconcileSensorReading(
        rawSensorValue: Float,
        currentBootCount: Int,
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis()
    ): ReconciliationResult = reconcileMutex.withLock {
        val checkpoint = preferencesRepository.getCheckpoint()
        val prefs = preferencesRepository.getPreferences()
        val result = StepDeltaCalculator.reconcile(
            checkpoint = checkpoint,
            rawSensorValue = rawSensorValue,
            currentBootCount = currentBootCount,
            todayEpochDay = today.toEpochDay(),
            nowMillis = nowMillis
        )

        val existingDay = dao.getDay(result.targetEpochDay)
        val needsDbWrite = result.deltaSteps > 0 || existingDay == null

        if (needsDbWrite) {
            database.withTransaction {
                val current = dao.getDay(result.targetEpochDay)
                val newSteps = ((current?.steps ?: 0) + result.deltaSteps).coerceAtLeast(0)
                val goal = current?.goalSnapshot ?: prefs.dailyStepGoal
                dao.upsert(
                    DailyStepsEntity(
                        dateEpochDay = result.targetEpochDay,
                        steps = newSteps,
                        goalSnapshot = goal,
                        distanceMeters = StepMetricsCalculator.distanceMeters(newSteps, prefs),
                        caloriesKcal = StepMetricsCalculator.caloriesKcal(newSteps, prefs),
                        activeMinutes = StepMetricsCalculator.activeMinutes(newSteps),
                        updatedAtMillis = nowMillis
                    )
                )
            }
        }

        // Persist updated checkpoint only when something meaningful changed
        if (result.updatedCheckpoint != checkpoint) {
            preferencesRepository.saveCheckpoint(result.updatedCheckpoint)
        }

        // Notify home-screen widgets only when step totals or day rows actually changed
        if (needsDbWrite) {
            onDataChanged?.invoke()
        }

        result
    }

    /**
     * Updates the user's daily step goal and reflects it immediately in today's row
     * without rewriting historical goal snapshots.
     */
    suspend fun updateDailyGoal(newGoal: Int, today: LocalDate = LocalDate.now()) {
        val clamped = newGoal.coerceIn(1_000, 50_000)
        preferencesRepository.updateDailyGoal(clamped)
        val now = System.currentTimeMillis()
        val existing = dao.getDay(today.toEpochDay())
        if (existing != null) {
            dao.updateGoalForDay(today.toEpochDay(), clamped, now)
        } else {
            dao.upsert(
                DailyStepsEntity(
                    dateEpochDay = today.toEpochDay(),
                    steps = 0,
                    goalSnapshot = clamped,
                    distanceMeters = 0.0,
                    caloriesKcal = 0,
                    activeMinutes = 0,
                    updatedAtMillis = now
                )
            )
        }
        onDataChanged?.invoke()
    }

    suspend fun updateUserName(name: String) = preferencesRepository.updateUserName(name)
    suspend fun updateDistanceUnit(unit: com.stride.stepcounter.domain.model.DistanceUnit) {
        preferencesRepository.updateDistanceUnit(unit)
        onDataChanged?.invoke()
    }
    suspend fun updateThemeMode(mode: com.stride.stepcounter.domain.model.ThemeMode) =
        preferencesRepository.updateThemeMode(mode)
    suspend fun updateDynamicColor(enabled: Boolean) =
        preferencesRepository.updateDynamicColor(enabled)

    suspend fun updateBodyMetrics(heightCm: Int, weightKg: Int, customStrideCm: Int) {
        preferencesRepository.updateBodyMetrics(heightCm, weightKg, customStrideCm)
        // Refresh derived distance/calories for today using updated body metrics
        val prefs = preferencesRepository.getPreferences()
        val todayKey = LocalDate.now().toEpochDay()
        val existing = dao.getDay(todayKey)
        if (existing != null) {
            dao.upsert(
                existing.copy(
                    distanceMeters = StepMetricsCalculator.distanceMeters(existing.steps, prefs),
                    caloriesKcal = StepMetricsCalculator.caloriesKcal(existing.steps, prefs),
                    activeMinutes = StepMetricsCalculator.activeMinutes(existing.steps),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        onDataChanged?.invoke()
    }

    /**
     * Clears all stored walking history and resets the sensor baseline.
     * Useful for privacy resets and testing.
     */
    suspend fun clearAllHistory() = reconcileMutex.withLock {
        dao.clearAll()
        preferencesRepository.resetCheckpoint()
        onDataChanged?.invoke()
    }

    private fun DailyStepsEntity.toDomain(): DailyStepRecord = DailyStepRecord(
        date = LocalDate.ofEpochDay(dateEpochDay),
        steps = steps,
        goal = goalSnapshot,
        distanceMeters = distanceMeters,
        caloriesKcal = caloriesKcal,
        activeMinutes = activeMinutes,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun emptyRecord(date: LocalDate, goal: Int): DailyStepRecord = DailyStepRecord(
            date = date,
            steps = 0,
            goal = goal,
            distanceMeters = 0.0,
            caloriesKcal = 0,
            activeMinutes = 0,
            updatedAtMillis = 0L
        )
    }
}
