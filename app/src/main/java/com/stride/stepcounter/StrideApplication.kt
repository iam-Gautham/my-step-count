package com.stride.stepcounter

import android.app.Application
import com.stride.stepcounter.data.local.StrideDatabase
import com.stride.stepcounter.data.preferences.UserPreferencesRepository
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.sensor.StepSensorTracker
import com.stride.stepcounter.sensor.StepSyncWorker
import com.stride.stepcounter.widget.TaktWidgetUpdater

/**
 * Lightweight manual dependency container (avoids Hilt/Dagger overhead & speeds cold start).
 */
class AppContainer(application: Application) {
    private val database: StrideDatabase = StrideDatabase.getInstance(application)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val stepRepository: StepRepository = StepRepository(
        database = database,
        dao = database.dailyStepsDao(),
        preferencesRepository = preferencesRepository,
        onDataChanged = { TaktWidgetUpdater.requestUpdateAsync(application) }
    )
    val stepSensorTracker: StepSensorTracker = StepSensorTracker(
        context = application,
        repository = stepRepository
    )
}

class StrideApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // Schedule low-frequency, battery-friendly reconciliation snapshots
        StepSyncWorker.schedulePeriodicSync(this)
        StepSyncWorker.scheduleNextMidnightSnapshot(this)
    }
}
