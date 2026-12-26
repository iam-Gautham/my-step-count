package com.stride.stepcounter.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Listens for system lifecycle events where the hardware step baseline or
 * logical calendar date changes. Immediately delegates work to WorkManager
 * so the receiver completes in milliseconds without blocking the system.
 */
class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                StepSyncWorker.schedulePeriodicSync(context)
                StepSyncWorker.scheduleNextMidnightSnapshot(context)
                StepSyncWorker.enqueueImmediateSnapshot(context)
            }

            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                StepSyncWorker.scheduleNextMidnightSnapshot(context)
                StepSyncWorker.enqueueImmediateSnapshot(context)
            }
        }
    }
}
