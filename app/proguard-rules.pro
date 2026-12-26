# Room keeps database & DAO implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }

# Keep WorkManager Workers constructed via reflection
-keep class com.stride.stepcounter.sensor.StepSyncWorker { *; }

# Keep Jetpack Glance widget receivers & widgets
-keep class com.stride.stepcounter.widget.** { *; }

# Keep enum names serialized into DataStore
-keepclassmembers enum com.stride.stepcounter.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
