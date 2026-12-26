package com.stride.stepcounter.sensor

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.stride.stepcounter.StrideApplication
import com.stride.stepcounter.widget.TaktWidgetUpdater
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Lightweight, battery-friendly WorkManager job that wakes up infrequently to capture
 * a single TYPE_STEP_COUNTER snapshot and close out the day cleanly near midnight.
 *
 * Important: Step counting does NOT depend on this worker staying alive — the phone's
 * hardware Sensor Hub counts steps continuously even if MIUI/HyperOS defers WorkManager.
 * This worker simply improves midnight boundary accuracy and post-reboot checkpointing.
 */
class StepSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? StrideApplication ?: return Result.success()
        val tracker = app.container.stepSensorTracker
        tracker.captureSingleSnapshot(timeoutMs = 3_500L)

        // Ensure placed home-screen widgets refresh cleanly on midnight/periodic/post-reboot runs
        TaktWidgetUpdater.updateAll(applicationContext)

        // Reschedule the gentle next-midnight boundary snapshot if this was the midnight run
        if (inputData.getBoolean(KEY_IS_MIDNIGHT_JOB, false)) {
            scheduleNextMidnightSnapshot(applicationContext)
        }

        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "stride_periodic_snapshot"
        private const val IMMEDIATE_WORK_NAME = "stride_immediate_snapshot"
        private const val MIDNIGHT_WORK_NAME = "stride_midnight_snapshot"
        private const val KEY_IS_MIDNIGHT_JOB = "is_midnight_job"

        /**
         * Low-frequency periodic snapshot (every 6 hours with a 1-hour flex window).
         * Respects Android Doze and battery optimization with zero wake-lock loops.
         */
        fun schedulePeriodicSync(context: Context) {
            val request = PeriodicWorkRequestBuilder<StepSyncWorker>(
                repeatInterval = 6L,
                repeatIntervalTimeUnit = TimeUnit.HOURS,
                flexTimeInterval = 1L,
                flexTimeIntervalUnit = TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /**
         * Enqueues a single non-repeating snapshot near 23:55 local time so daily totals
         * split accurately across midnight even when the app hasn't been opened recently.
         */
        fun scheduleNextMidnightSnapshot(context: Context) {
            val now = LocalDateTime.now()
            var target = now.toLocalDate().atTime(23, 55)
            if (!target.isAfter(now.plusMinutes(5))) {
                target = now.toLocalDate().plusDays(1).atTime(23, 55)
            }
            val delayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(10L)

            val request = OneTimeWorkRequestBuilder<StepSyncWorker>()
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .setInputData(androidx.work.workDataOf(KEY_IS_MIDNIGHT_JOB to true))
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                MIDNIGHT_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        /**
         * Triggered by BOOT_COMPLETED, MY_PACKAGE_REPLACED, DATE_CHANGED, or TIMEZONE_CHANGED.
         */
        fun enqueueImmediateSnapshot(context: Context) {
            val request = OneTimeWorkRequestBuilder<StepSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
