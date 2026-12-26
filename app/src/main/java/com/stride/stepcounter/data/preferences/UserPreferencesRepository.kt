package com.stride.stepcounter.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.stride.stepcounter.domain.model.DistanceUnit
import com.stride.stepcounter.domain.model.SensorCheckpoint
import com.stride.stepcounter.domain.model.ThemeMode
import com.stride.stepcounter.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.strideDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stride_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val DAILY_GOAL = intPreferencesKey("daily_step_goal")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val WEIGHT_KG = intPreferencesKey("weight_kg")
        val CUSTOM_STRIDE_CM = intPreferencesKey("custom_stride_cm")

        // Hardware sensor checkpoint keys
        val SENSOR_INITIALIZED = booleanPreferencesKey("sensor_initialized")
        val SENSOR_LAST_RAW = longPreferencesKey("sensor_last_raw_counter")
        val SENSOR_LAST_BOOT_COUNT = intPreferencesKey("sensor_last_boot_count")
        val SENSOR_LAST_EPOCH_DAY = longPreferencesKey("sensor_last_epoch_day")
        val SENSOR_LAST_UPDATED_MILLIS = longPreferencesKey("sensor_last_updated_millis")
    }

    private val safeData: Flow<Preferences> = context.strideDataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val userPreferencesFlow: Flow<UserPreferences> = safeData.map { prefs ->
        UserPreferences(
            userName = prefs[Keys.USER_NAME].orEmpty(),
            dailyStepGoal = (prefs[Keys.DAILY_GOAL] ?: 8_000).coerceIn(1_000, 50_000),
            distanceUnit = runCatching {
                DistanceUnit.valueOf(prefs[Keys.DISTANCE_UNIT] ?: DistanceUnit.KILOMETERS.name)
            }.getOrDefault(DistanceUnit.KILOMETERS),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            heightCm = (prefs[Keys.HEIGHT_CM] ?: 170).coerceIn(100, 240),
            weightKg = (prefs[Keys.WEIGHT_KG] ?: 68).coerceIn(30, 220),
            customStrideCm = (prefs[Keys.CUSTOM_STRIDE_CM] ?: 0).coerceIn(0, 130)
        )
    }

    suspend fun getPreferences(): UserPreferences = userPreferencesFlow.first()

    suspend fun getCheckpoint(): SensorCheckpoint {
        val prefs = safeData.first()
        return SensorCheckpoint(
            initialized = prefs[Keys.SENSOR_INITIALIZED] ?: false,
            lastRawCounter = prefs[Keys.SENSOR_LAST_RAW] ?: -1L,
            lastBootCount = prefs[Keys.SENSOR_LAST_BOOT_COUNT] ?: -1,
            lastDateEpochDay = prefs[Keys.SENSOR_LAST_EPOCH_DAY] ?: 0L,
            lastUpdatedAtMillis = prefs[Keys.SENSOR_LAST_UPDATED_MILLIS] ?: 0L
        )
    }

    val checkpointFlow: Flow<SensorCheckpoint> = safeData.map { prefs ->
        SensorCheckpoint(
            initialized = prefs[Keys.SENSOR_INITIALIZED] ?: false,
            lastRawCounter = prefs[Keys.SENSOR_LAST_RAW] ?: -1L,
            lastBootCount = prefs[Keys.SENSOR_LAST_BOOT_COUNT] ?: -1,
            lastDateEpochDay = prefs[Keys.SENSOR_LAST_EPOCH_DAY] ?: 0L,
            lastUpdatedAtMillis = prefs[Keys.SENSOR_LAST_UPDATED_MILLIS] ?: 0L
        )
    }

    suspend fun saveCheckpoint(checkpoint: SensorCheckpoint) {
        context.strideDataStore.edit { prefs ->
            prefs[Keys.SENSOR_INITIALIZED] = checkpoint.initialized
            prefs[Keys.SENSOR_LAST_RAW] = checkpoint.lastRawCounter
            prefs[Keys.SENSOR_LAST_BOOT_COUNT] = checkpoint.lastBootCount
            prefs[Keys.SENSOR_LAST_EPOCH_DAY] = checkpoint.lastDateEpochDay
            prefs[Keys.SENSOR_LAST_UPDATED_MILLIS] = checkpoint.lastUpdatedAtMillis
        }
    }

    suspend fun resetCheckpoint() {
        context.strideDataStore.edit { prefs ->
            prefs.remove(Keys.SENSOR_INITIALIZED)
            prefs.remove(Keys.SENSOR_LAST_RAW)
            prefs.remove(Keys.SENSOR_LAST_BOOT_COUNT)
            prefs.remove(Keys.SENSOR_LAST_EPOCH_DAY)
            prefs.remove(Keys.SENSOR_LAST_UPDATED_MILLIS)
        }
    }

    suspend fun updateUserName(name: String) {
        context.strideDataStore.edit { it[Keys.USER_NAME] = name.trim().take(32) }
    }

    suspend fun updateDailyGoal(goal: Int) {
        context.strideDataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(1_000, 50_000) }
    }

    suspend fun updateDistanceUnit(unit: DistanceUnit) {
        context.strideDataStore.edit { it[Keys.DISTANCE_UNIT] = unit.name }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.strideDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateDynamicColor(enabled: Boolean) {
        context.strideDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun updateBodyMetrics(heightCm: Int, weightKg: Int, customStrideCm: Int) {
        context.strideDataStore.edit { prefs ->
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(100, 240)
            prefs[Keys.WEIGHT_KG] = weightKg.coerceIn(30, 220)
            prefs[Keys.CUSTOM_STRIDE_CM] = customStrideCm.coerceIn(0, 130)
        }
    }
}
