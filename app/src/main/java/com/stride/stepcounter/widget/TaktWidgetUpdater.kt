package com.stride.stepcounter.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Battery-efficient, event-driven widget updater.
 *
 * Never polls sensors or runs a background service — simply triggers Glance
 * redraws when new steps are persisted, settings change, or WorkManager reconciles.
 */
object TaktWidgetUpdater {

    private const val TAG = "TaktWidgetUpdater"
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun requestUpdateAsync(context: Context) {
        val appContext = context.applicationContext
        updateScope.launch {
            updateAll(appContext)
        }
    }

    suspend fun updateAll(context: Context) {
        runCatching {
            TaktStepWidget().updateAll(context.applicationContext)
        }.onFailure { err ->
            Log.w(TAG, "Widget update skipped", err)
        }
    }
}
