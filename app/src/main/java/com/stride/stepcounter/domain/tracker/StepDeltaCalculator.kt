package com.stride.stepcounter.domain.tracker

import com.stride.stepcounter.domain.model.SensorCheckpoint

/**
 * Result of reconciling a raw hardware TYPE_STEP_COUNTER reading against the
 * persisted [SensorCheckpoint].
 */
data class ReconciliationResult(
    val deltaSteps: Int,
    val targetEpochDay: Long,
    val updatedCheckpoint: SensorCheckpoint,
    val event: ReconciliationEvent
)

enum class ReconciliationEvent {
    INITIALIZED_BASELINE,
    NORMAL_INCREMENT,
    REBOOT_DETECTED,
    SENSOR_RESET_DETECTED,
    NO_CHANGE,
    CLOCK_ROLLBACK_GUARDED
}

/**
 * Pure Kotlin step delta calculator.
 *
 * How Android's TYPE_STEP_COUNTER works:
 * - Emits total cumulative steps since the last device boot.
 * - Survives app process termination and deep Doze sleep inside the hardware Sensor Hub.
 * - Resets to 0 after a device reboot (detected via Settings.Global.BOOT_COUNT or drop in value).
 *
 * Guarantees:
 * - Never counts pre-install steps on first launch.
 * - Never double-counts steps when the app restarts, updates, or is killed by MIUI/HyperOS.
 * - Never loses already-persisted daily steps when the device reboots or sensor resets.
 * - Handles date changes and timezone rollbacks cleanly without negative deltas.
 */
object StepDeltaCalculator {

    /**
     * Sanity ceiling per single sensor reconciliation gap to guard against corrupt HAL spikes.
     * Even an ultramarathon day rarely exceeds 150,000 steps between checkpoints.
     */
    private const val MAX_REASONABLE_SINGLE_DELTA = 200_000L

    fun reconcile(
        checkpoint: SensorCheckpoint,
        rawSensorValue: Float,
        currentBootCount: Int,
        todayEpochDay: Long,
        nowMillis: Long
    ): ReconciliationResult {
        val rawSteps = rawSensorValue.toLong().coerceAtLeast(0L)

        // Case 1: First ever sensor reading after install (or cleared checkpoint).
        // Anchor baseline only; do not dump pre-install steps into today's count.
        if (!checkpoint.initialized || checkpoint.lastRawCounter < 0L) {
            return ReconciliationResult(
                deltaSteps = 0,
                targetEpochDay = todayEpochDay,
                updatedCheckpoint = SensorCheckpoint(
                    initialized = true,
                    lastRawCounter = rawSteps,
                    lastBootCount = currentBootCount,
                    lastDateEpochDay = todayEpochDay,
                    lastUpdatedAtMillis = nowMillis
                ),
                event = ReconciliationEvent.INITIALIZED_BASELINE
            )
        }

        val bootCountKnown = currentBootCount >= 0 && checkpoint.lastBootCount >= 0
        val rebooted = bootCountKnown && currentBootCount != checkpoint.lastBootCount
        val counterDropped = rawSteps < checkpoint.lastRawCounter

        // Case 2: Device rebooted or hardware step counter reset to 0.
        // Because the hardware counter cleared at reboot, all `rawSteps` since boot
        // represent unrecorded steps taken after reboot.
        if (rebooted || counterDropped) {
            val safeDelta = rawSteps.coerceIn(0L, MAX_REASONABLE_SINGLE_DELTA).toInt()
            val event = if (rebooted) {
                ReconciliationEvent.REBOOT_DETECTED
            } else {
                ReconciliationEvent.SENSOR_RESET_DETECTED
            }
            return ReconciliationResult(
                deltaSteps = safeDelta,
                targetEpochDay = todayEpochDay,
                updatedCheckpoint = SensorCheckpoint(
                    initialized = true,
                    lastRawCounter = rawSteps,
                    lastBootCount = if (currentBootCount >= 0) currentBootCount else checkpoint.lastBootCount,
                    lastDateEpochDay = todayEpochDay,
                    lastUpdatedAtMillis = nowMillis
                ),
                event = event
            )
        }

        // Case 3: Clock/timezone rollback (today appears earlier than last recorded date).
        // Advance checkpoint without subtracting or moving steps backward in time.
        val rawDelta = (rawSteps - checkpoint.lastRawCounter).coerceIn(0L, MAX_REASONABLE_SINGLE_DELTA)
        val effectiveDate = maxOf(todayEpochDay, checkpoint.lastDateEpochDay)
        val clockRolledBack = todayEpochDay < checkpoint.lastDateEpochDay

        if (rawDelta == 0L) {
            return ReconciliationResult(
                deltaSteps = 0,
                targetEpochDay = effectiveDate,
                updatedCheckpoint = checkpoint.copy(
                    lastDateEpochDay = effectiveDate,
                    lastUpdatedAtMillis = if (todayEpochDay != checkpoint.lastDateEpochDay) {
                        nowMillis
                    } else {
                        checkpoint.lastUpdatedAtMillis
                    }
                ),
                event = if (clockRolledBack) {
                    ReconciliationEvent.CLOCK_ROLLBACK_GUARDED
                } else {
                    ReconciliationEvent.NO_CHANGE
                }
            )
        }

        // Case 4: Standard monotonically increasing step delta on the same boot cycle.
        return ReconciliationResult(
            deltaSteps = rawDelta.toInt(),
            targetEpochDay = effectiveDate,
            updatedCheckpoint = SensorCheckpoint(
                initialized = true,
                lastRawCounter = rawSteps,
                lastBootCount = if (currentBootCount >= 0) currentBootCount else checkpoint.lastBootCount,
                lastDateEpochDay = effectiveDate,
                lastUpdatedAtMillis = nowMillis
            ),
            event = if (clockRolledBack) {
                ReconciliationEvent.CLOCK_ROLLBACK_GUARDED
            } else {
                ReconciliationEvent.NORMAL_INCREMENT
            }
        )
    }

    /**
     * Computes live in-memory step delta for smooth UI updates between throttled DB writes.
     * Never mutates persistence.
     */
    fun previewLiveDelta(
        checkpoint: SensorCheckpoint,
        rawSensorValue: Float,
        currentBootCount: Int
    ): Int {
        if (!checkpoint.initialized || checkpoint.lastRawCounter < 0L) return 0
        val rawSteps = rawSensorValue.toLong().coerceAtLeast(0L)
        val bootCountKnown = currentBootCount >= 0 && checkpoint.lastBootCount >= 0
        val rebooted = bootCountKnown && currentBootCount != checkpoint.lastBootCount
        return if (rebooted || rawSteps < checkpoint.lastRawCounter) {
            rawSteps.coerceIn(0L, MAX_REASONABLE_SINGLE_DELTA).toInt()
        } else {
            (rawSteps - checkpoint.lastRawCounter).coerceIn(0L, MAX_REASONABLE_SINGLE_DELTA).toInt()
        }
    }
}
