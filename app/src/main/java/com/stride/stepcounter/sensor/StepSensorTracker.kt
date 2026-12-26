package com.stride.stepcounter.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import com.stride.stepcounter.data.repository.StepRepository
import com.stride.stepcounter.domain.model.SensorCheckpoint
import com.stride.stepcounter.domain.model.TrackingStatus
import com.stride.stepcounter.domain.tracker.StepDeltaCalculator
import com.stride.stepcounter.util.DeviceCompatibility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.coroutines.resume

/**
 * Battery-efficient, event-driven hardware step counter tracker.
 *
 * Design principles:
 * - Uses ONLY [Sensor.TYPE_STEP_COUNTER] (offloaded to the phone's low-power Sensor Hub).
 * - Registers listener strictly while the UI is STARTED; unregisters immediately in ON_STOP.
 * - Never uses wake locks, polling loops, GPS, or a permanent foreground service.
 * - Throttles Room + DataStore writes during active foreground walking while exposing
 *   smooth live deltas via [livePendingDelta] for zero-lag counter animation.
 * - Provides [captureSingleSnapshot] for WorkManager and broadcast-triggered reconciliation.
 */
class StepSensorTracker(
    private val context: Context,
    private val repository: StepRepository
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepCounterSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val trackerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _trackingStatus = MutableStateFlow(TrackingStatus.INITIALIZING)
    val trackingStatus: StateFlow<TrackingStatus> = _trackingStatus.asStateFlow()

    /** Unflushed live step delta since last DB write (keeps UI crisp with minimal I/O). */
    private val _livePendingDelta = MutableStateFlow(0)
    val livePendingDelta: StateFlow<Int> = _livePendingDelta.asStateFlow()

    @Volatile
    private var isListening = false

    @Volatile
    private var cachedCheckpoint: SensorCheckpoint = SensorCheckpoint()

    @Volatile
    private var lastRawValue: Float? = null

    @Volatile
    private var lastPersistMillis: Long = 0L

    @Volatile
    private var lastPersistedDate: LocalDate = LocalDate.now()

    val isHardwareSensorAvailable: Boolean
        get() = stepCounterSensor != null

    private val foregroundListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val rawValue = event?.values?.firstOrNull() ?: return
            lastRawValue = rawValue
            handleForegroundReading(rawValue)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // No action needed for TYPE_STEP_COUNTER
        }
    }

    /**
     * Evaluates sensor availability and ACTIVITY_RECOGNITION permission without
     * registering a listener.
     */
    fun refreshStatus(): TrackingStatus {
        val status = when {
            stepCounterSensor == null -> TrackingStatus.SENSOR_UNAVAILABLE
            !DeviceCompatibility.hasActivityRecognitionPermission(context) ->
                TrackingStatus.PERMISSION_REQUIRED
            else -> TrackingStatus.ACTIVE
        }
        _trackingStatus.value = status
        return status
    }

    /**
     * Begins event-driven listening while the app is visible.
     * Safe to call repeatedly (idempotent).
     */
    fun startForegroundListening() {
        val status = refreshStatus()
        if (status != TrackingStatus.ACTIVE || isListening) return

        val sensor = stepCounterSensor ?: return
        val manager = sensorManager ?: return

        // Pre-load latest checkpoint so the very first callback computes an accurate live delta
        trackerScope.launch {
            cachedCheckpoint = repository.getCheckpoint()
            lastPersistedDate = LocalDate.now()
        }

        val registered = runCatching {
            // Event-driven hardware callback; SENSOR_DELAY_NORMAL is responsive yet gentle.
            manager.registerListener(foregroundListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }.getOrDefault(false)

        if (registered) {
            isListening = true
        } else {
            _trackingStatus.value = TrackingStatus.SENSOR_UNAVAILABLE
        }
    }

    /**
     * Stops foreground listening immediately when the app leaves the screen and
     * flushes any pending buffered steps into Room + DataStore.
     */
    fun stopForegroundListening() {
        if (isListening) {
            runCatching { sensorManager?.unregisterListener(foregroundListener) }
            isListening = false
        }
        val latest = lastRawValue
        if (latest != null && refreshStatus() == TrackingStatus.ACTIVE) {
            trackerScope.launch {
                flushReading(latest)
            }
        }
    }

    /**
     * Forces an immediate reconciliation of the latest known reading (e.g., on pull-to-refresh
     * or date change detection).
     */
    fun triggerImmediateSync() {
        if (refreshStatus() != TrackingStatus.ACTIVE) return
        trackerScope.launch {
            captureSingleSnapshot()
        }
    }

    /**
     * Registers a one-shot hardware listener inside a bounded timeout, captures a single
     * cumulative sensor reading, unregisters immediately, and persists the delta atomically.
     *
     * Used by WorkManager and BroadcastReceivers so the process finishes in milliseconds.
     */
    suspend fun captureSingleSnapshot(timeoutMs: Long = 3_500L): Boolean {
        if (refreshStatus() != TrackingStatus.ACTIVE) return false
        val sensor = stepCounterSensor ?: return false
        val manager = sensorManager ?: return false

        val reading: Float? = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val oneShotListener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val value = event?.values?.firstOrNull()
                        if (value != null && cont.isActive) {
                            runCatching { manager.unregisterListener(this) }
                            cont.resume(value)
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }

                val registered = runCatching {
                    manager.registerListener(
                        oneShotListener,
                        sensor,
                        SensorManager.SENSOR_DELAY_NORMAL
                    )
                }.getOrDefault(false)

                if (!registered && cont.isActive) {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }

                cont.invokeOnCancellation {
                    runCatching { manager.unregisterListener(oneShotListener) }
                }
            }
        }

        return if (reading != null) {
            flushReading(reading)
            true
        } else {
            Log.d(TAG, "No cached step counter event emitted within ${timeoutMs}ms")
            false
        }
    }

    private fun handleForegroundReading(rawValue: Float) {
        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val bootCount = DeviceCompatibility.readBootCount(context)

        val liveDelta = StepDeltaCalculator.previewLiveDelta(
            checkpoint = cachedCheckpoint,
            rawSensorValue = rawValue,
            currentBootCount = bootCount
        )
        val dateChanged = today != lastPersistedDate
        val uninitialized = !cachedCheckpoint.initialized
        val enoughSteps = liveDelta >= PERSIST_STEP_THRESHOLD
        val enoughTime = (now - lastPersistMillis) >= PERSIST_TIME_INTERVAL_MS && liveDelta > 0

        if (uninitialized || dateChanged || enoughSteps || enoughTime) {
            trackerScope.launch {
                flushReading(rawValue, today, now)
            }
        } else {
            _livePendingDelta.value = liveDelta
        }
    }

    private suspend fun flushReading(
        rawValue: Float,
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val bootCount = DeviceCompatibility.readBootCount(context)
        runCatching {
            val result = repository.reconcileSensorReading(
                rawSensorValue = rawValue,
                currentBootCount = bootCount,
                today = today,
                nowMillis = nowMillis
            )
            cachedCheckpoint = result.updatedCheckpoint
            lastPersistMillis = nowMillis
            lastPersistedDate = today
            _livePendingDelta.value = 0
            Log.d(TAG, "Reconciled (${result.event}): +${result.deltaSteps} steps")
        }.onFailure { err ->
            Log.w(TAG, "Failed to reconcile step reading", err)
        }
    }

    companion object {
        private const val TAG = "StepSensorTracker"
        private const val PERSIST_STEP_THRESHOLD = 15
        private const val PERSIST_TIME_INTERVAL_MS = 30_000L
    }
}
