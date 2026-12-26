package com.stride.stepcounter

import com.stride.stepcounter.domain.model.SensorCheckpoint
import com.stride.stepcounter.domain.tracker.ReconciliationEvent
import com.stride.stepcounter.domain.tracker.StepDeltaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepDeltaCalculatorTest {

    @Test
    fun firstReading_anchorsBaselineWithoutAddingPreInstallSteps() {
        val result = StepDeltaCalculator.reconcile(
            checkpoint = SensorCheckpoint(),
            rawSensorValue = 12_540f,
            currentBootCount = 4,
            todayEpochDay = 20_000L,
            nowMillis = 1_000L
        )

        assertEquals(0, result.deltaSteps)
        assertEquals(ReconciliationEvent.INITIALIZED_BASELINE, result.event)
        assertTrue(result.updatedCheckpoint.initialized)
        assertEquals(12_540L, result.updatedCheckpoint.lastRawCounter)
        assertEquals(4, result.updatedCheckpoint.lastBootCount)
        assertEquals(20_000L, result.targetEpochDay)
    }

    @Test
    fun normalIncrement_returnsExactDelta() {
        val initial = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 10_000L,
            lastBootCount = 4,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = initial,
            rawSensorValue = 10_425f,
            currentBootCount = 4,
            todayEpochDay = 20_000L,
            nowMillis = 5_000L
        )

        assertEquals(425, result.deltaSteps)
        assertEquals(ReconciliationEvent.NORMAL_INCREMENT, result.event)
        assertEquals(10_425L, result.updatedCheckpoint.lastRawCounter)
    }

    @Test
    fun duplicateReading_afterRestart_returnsZeroDelta() {
        val initial = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 8_200L,
            lastBootCount = 7,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 2_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = initial,
            rawSensorValue = 8_200f,
            currentBootCount = 7,
            todayEpochDay = 20_000L,
            nowMillis = 9_000L
        )

        assertEquals(0, result.deltaSteps)
        assertEquals(ReconciliationEvent.NO_CHANGE, result.event)
    }

    @Test
    fun deviceReboot_countsPostBootStepsWithoutLosingHistory() {
        val beforeReboot = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 15_000L,
            lastBootCount = 10,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        // Phone rebooted (bootCount 10 -> 11) and user walked 180 steps before opening app
        val result = StepDeltaCalculator.reconcile(
            checkpoint = beforeReboot,
            rawSensorValue = 180f,
            currentBootCount = 11,
            todayEpochDay = 20_000L,
            nowMillis = 10_000L
        )

        assertEquals(180, result.deltaSteps)
        assertEquals(ReconciliationEvent.REBOOT_DETECTED, result.event)
        assertEquals(11, result.updatedCheckpoint.lastBootCount)
        assertEquals(180L, result.updatedCheckpoint.lastRawCounter)
    }

    @Test
    fun deviceReboot_evenIfNewCounterExceedsOld_detectsViaBootCount() {
        val beforeReboot = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 500L,
            lastBootCount = 10,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = beforeReboot,
            rawSensorValue = 1_200f,
            currentBootCount = 11,
            todayEpochDay = 20_000L,
            nowMillis = 50_000L
        )

        assertEquals(1_200, result.deltaSteps)
        assertEquals(ReconciliationEvent.REBOOT_DETECTED, result.event)
    }

    @Test
    fun sensorReset_withoutBootCount_recoversPostResetSteps() {
        val initial = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 9_000L,
            lastBootCount = -1,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = initial,
            rawSensorValue = 75f,
            currentBootCount = -1,
            todayEpochDay = 20_000L,
            nowMillis = 4_000L
        )

        assertEquals(75, result.deltaSteps)
        assertEquals(ReconciliationEvent.SENSOR_RESET_DETECTED, result.event)
    }

    @Test
    fun midnightRollover_attributesDeltaToNewDay() {
        val yesterday = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 20_000L,
            lastBootCount = 5,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = yesterday,
            rawSensorValue = 20_320f,
            currentBootCount = 5,
            todayEpochDay = 20_001L,
            nowMillis = 20_000L
        )

        assertEquals(320, result.deltaSteps)
        assertEquals(20_001L, result.targetEpochDay)
        assertEquals(20_001L, result.updatedCheckpoint.lastDateEpochDay)
    }

    @Test
    fun clockRollback_keepsEffectiveDateForwardWithoutNegativeDelta() {
        val checkpoint = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 5_000L,
            lastBootCount = 3,
            lastDateEpochDay = 20_010L,
            lastUpdatedAtMillis = 5_000L
        )

        val result = StepDeltaCalculator.reconcile(
            checkpoint = checkpoint,
            rawSensorValue = 5_100f,
            currentBootCount = 3,
            todayEpochDay = 20_009L,
            nowMillis = 9_000L
        )

        assertEquals(100, result.deltaSteps)
        assertEquals(20_010L, result.targetEpochDay)
        assertEquals(ReconciliationEvent.CLOCK_ROLLBACK_GUARDED, result.event)
    }

    @Test
    fun previewLiveDelta_matchesNormalAndRebootMath() {
        val checkpoint = SensorCheckpoint(
            initialized = true,
            lastRawCounter = 4_000L,
            lastBootCount = 2,
            lastDateEpochDay = 20_000L,
            lastUpdatedAtMillis = 1_000L
        )

        assertEquals(12, StepDeltaCalculator.previewLiveDelta(checkpoint, 4_012f, 2))
        assertEquals(55, StepDeltaCalculator.previewLiveDelta(checkpoint, 55f, 3))
        assertEquals(0, StepDeltaCalculator.previewLiveDelta(SensorCheckpoint(), 500f, 1))
    }
}
