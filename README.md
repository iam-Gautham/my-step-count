# Stride — Offline, Battery-First Android Step Counter

A modern Android step-counting application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, **Room**, **DataStore**, and **WorkManager**, designed for accuracy, battery efficiency, and Redmi / Xiaomi (MIUI & HyperOS) reliability.

## Highlights

- **Hardware Sensor Hub tracking (`TYPE_STEP_COUNTER`)**: No GPS, no polling loops, no continuous foreground service, no wake locks.
- **Reboot & reset safe**: Tracks `Settings.Global.BOOT_COUNT` alongside the last cumulative hardware counter reading in DataStore, recovering post-reboot steps without losing saved history or double-counting.
- **100% offline & private**: Zero `INTERNET` permission, zero accounts, zero ads, zero analytics.
- **Editorial Material 3 design**: Nothing OS–inspired micro-tick circular progress ring, OLED obsidian dark mode, warm alabaster light mode, optional Material You dynamic color (Android 12+), and tabular numerals (`tnum`).
- **4-tab architecture**: Home, Statistics (Daily / Weekly / Monthly), History (interactive calendar heatmap + log), Settings (goal slider, profile, units, theme, Redmi/HyperOS battery guide).

## Architecture

```
com.stride.stepcounter
├── data/
│   ├── local/         # Room entity, DAO, StrideDatabase
│   ├── preferences/   # DataStore preferences & sensor checkpoint
│   └── repository/    # StepRepository (Mutex + Room transaction reconciliation)
├── domain/
│   ├── model/         # Pure Kotlin domain models & StepMetricsCalculator
│   └── tracker/       # StepDeltaCalculator (unit-tested reboot/reset/rollover math)
├── sensor/
│   ├── StepSensorTracker.kt    # Lifecycle-bound listener + one-shot snapshot reader
│   ├── StepSyncWorker.kt       # Periodic (6h) + near-midnight (23:55) WorkManager job
│   └── SystemEventReceiver.kt  # BOOT_COMPLETED, MY_PACKAGE_REPLACED, DATE/TIME/TZ changes
├── ui/
│   ├── theme/         # Color, Type, Theme (Dark / Light / System / Dynamic)
│   ├── components/    # StepProgressRing, InteractiveBarChart, CalendarActivityGrid
│   ├── navigation/    # 4-tab bottom navigation scaffold
│   ├── home/          # Daily dashboard
│   ├── statistics/    # Daily / Weekly / Monthly insights
│   ├── history/       # Monthly calendar overview & selectable day detail
│   └── settings/      # Goal, profile, units, theme, Xiaomi battery guide, privacy
└── util/              # DeviceCompatibility & FormatUtils
```

### How background tracking avoids battery drain

1. **Always-On Sensor Hub**: Android's `TYPE_STEP_COUNTER` counts inside the phone's dedicated low-power DSP coprocessor even when the CPU is asleep or Stride is closed.
2. **Lifecycle-bound listener**: In the foreground, Stride registers the sensor listener in `ON_START` and unregisters immediately in `ON_STOP`.
3. **Throttled persistence**: While walking with the app open, live updates render smoothly in memory (`StateFlow`), flushing to Room/DataStore only every **15 steps** or **30 seconds** (and immediately on `ON_STOP`).
4. **Infrequent WorkManager snapshots**: A single 6-hour flexible periodic job and a 23:55 local snapshot keep midnight rollovers crisp. Even if HyperOS kills Stride or defers WorkManager, **no steps are lost** — opening the app immediately reconciles the cumulative delta from the Sensor Hub.

## Build & Install

### Option 1: Android Studio (Recommended)
1. Open `d:\myproject\stepcount` in Android Studio.
2. Let Gradle sync (uses Android SDK 34, JDK 17+, Kotlin 1.9.22, AGP 8.3.0).
3. Connect your Redmi smartphone with **USB Debugging** enabled (Settings → Additional settings → Developer options).
4. Click **Run** (`Shift+F10`).

### Option 2: Command Line (Windows PowerShell)
```powershell
$env:JAVA_HOME = "D:\androidstudio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Redmi / Xiaomi (MIUI & HyperOS) Recommended Setup

Because Stride uses `TYPE_STEP_COUNTER`, steps continue counting even with default settings. For the most reliable **midnight day splits** and **post-reboot checkpointing**:

1. Grant **Physical activity** permission when prompted.
2. Open Stride → **Settings** → **App Battery** → Battery saver → **No restrictions**.
3. Open Stride → **Settings** → **Autostart** → Enable **Stride**.

## Debugging & Testing

### Run unit tests
```powershell
.\gradlew.bat testDebugUnitTest
```
Covers baseline initialization, normal deltas, duplicate prevention, device reboots (`BOOT_COUNT`), sensor resets, midnight rollovers, clock rollbacks, stride/calorie math, and streak calculation.

### Verify sensor reconciliation logs via ADB
```powershell
adb logcat -s StepSensorTracker
```

### Verify permissions (no internet / no location)
```powershell
adb shell dumpsys package com.stride.stepcounter.debug | findstr "permission"
```

### Check scheduled WorkManager jobs
```powershell
adb shell dumpsys jobscheduler | findstr "stride"
```

### Force a reboot-safety test on a real Redmi phone
1. Open Stride and note today's step count.
2. Walk 50–100 steps with the app closed.
3. Restart the phone, then walk another 50 steps.
4. Open Stride — total steps should include both walks with zero loss and zero reset.
