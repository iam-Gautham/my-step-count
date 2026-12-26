package com.stride.stepcounter.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Helpers for Xiaomi / Redmi / POCO (MIUI & HyperOS) battery restrictions
 * and Android 10+ runtime permission checks.
 */
object DeviceCompatibility {

    fun hasActivityRecognitionPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Checks whether the device belongs to the Xiaomi ecosystem (MIUI / HyperOS).
     */
    fun isXiaomiFamilyDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return manufacturer.contains("xiaomi") ||
            manufacturer.contains("redmi") ||
            manufacturer.contains("poco") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco")
    }

    fun deviceDisplayLabel(): String {
        val brand = Build.BRAND.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        return if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model".trim()
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Reads Android's persistent reboot counter (Settings.Global.BOOT_COUNT).
     * Returns -1 if unavailable on a specific ROM build.
     */
    fun readBootCount(context: Context): Int {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        }.getOrDefault(-1)
    }

    /**
     * Opens the system Battery Optimization list (no sensitive permission required).
     * Falls back to App Info if the OEM removes the direct screen.
     */
    fun openBatteryOptimizationSettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetailsIntent(context)
        )
        launchFirstAvailable(context, candidates)
    }

    /**
     * Opens Xiaomi/MIUI/HyperOS App Autostart management when present,
     * otherwise gracefully opens the app's system settings page.
     */
    fun openAutostartSettings(context: Context) {
        val candidates = listOf(
            Intent().apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            appDetailsIntent(context)
        )
        launchFirstAvailable(context, candidates)
    }

    /**
     * Opens the application details screen (where MIUI Battery Saver -> "No restrictions" lives).
     */
    fun openAppDetailsSettings(context: Context) {
        launchFirstAvailable(context, listOf(appDetailsIntent(context)))
    }

    private fun appDetailsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }

    private fun launchFirstAvailable(context: Context, intents: List<Intent>) {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = runCatching {
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
            }.getOrDefault(false)
            if (resolved) {
                val started = runCatching { context.startActivity(intent) }.isSuccess
                if (started) return
            }
        }
    }
}
