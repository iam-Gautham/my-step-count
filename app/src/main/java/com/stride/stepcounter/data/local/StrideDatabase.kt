package com.stride.stepcounter.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DailyStepsEntity::class],
    version = 1,
    exportSchema = true
)
abstract class StrideDatabase : RoomDatabase() {

    abstract fun dailyStepsDao(): DailyStepsDao

    companion object {
        private const val DB_NAME = "stride_database"

        @Volatile
        private var INSTANCE: StrideDatabase? = null

        fun getInstance(context: Context): StrideDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrideDatabase::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
