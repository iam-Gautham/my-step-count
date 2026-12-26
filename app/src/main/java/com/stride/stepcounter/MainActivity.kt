package com.stride.stepcounter

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stride.stepcounter.domain.model.ThemeMode
import com.stride.stepcounter.domain.model.UserPreferences
import com.stride.stepcounter.ui.navigation.StrideAppRoot
import com.stride.stepcounter.ui.theme.StrideTheme
import com.stride.stepcounter.util.DeviceCompatibility

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        // Call edge-to-edge synchronously BEFORE super/setContent so Android & MIUI/HyperOS
        // dispatch accurate WindowInsets from the very first layout pass (prevents 0px nav-bar races).
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Explicitly disable decor fitting & forced OEM translucent nav-bar scrims (MIUI / HyperOS).
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        appContainer = (application as StrideApplication).container

        // Bind hardware step counter listener strictly to STARTED..STOPPED lifecycle window.
        // Zero background listener or polling runs when the screen leaves the foreground.
        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        appContainer.stepSensorTracker.startForegroundListening()
                    }
                    Lifecycle.Event.ON_STOP -> {
                        appContainer.stepSensorTracker.stopForegroundListening()
                    }
                    else -> Unit
                }
            }
        )

        setContent {
            val preferences by appContainer.stepRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }

            // Keep status bar & 3-button/gesture navigation bar icon contrast synchronized
            // immediately whenever the user toggles Light, Dark, or System theme.
            DisposableEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                appContainer.stepSensorTracker.refreshStatus()
                if (granted) {
                    appContainer.stepSensorTracker.startForegroundListening()
                }
            }

            // Refresh permission state on startup without nagging repeatedly
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    !DeviceCompatibility.hasActivityRecognitionPermission(this@MainActivity)
                ) {
                    appContainer.stepSensorTracker.refreshStatus()
                }
            }

            StrideTheme(
                darkTheme = useDarkTheme,
                dynamicColor = preferences.dynamicColor
            ) {
                StrideAppRoot(
                    appContainer = appContainer,
                    onRequestActivityPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        }
                    }
                )
            }
        }
    }
}
