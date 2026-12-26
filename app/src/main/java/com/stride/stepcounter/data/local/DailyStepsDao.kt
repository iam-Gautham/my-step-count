package com.stride.stepcounter.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyStepsDao {

    @Query("SELECT * FROM daily_steps WHERE dateEpochDay = :epochDay LIMIT 1")
    fun observeDay(epochDay: Long): Flow<DailyStepsEntity?>

    @Query("SELECT * FROM daily_steps WHERE dateEpochDay = :epochDay LIMIT 1")
    suspend fun getDay(epochDay: Long): DailyStepsEntity?

    @Query(
        "SELECT * FROM daily_steps " +
            "WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay " +
            "ORDER BY dateEpochDay ASC"
    )
    fun observeRange(startEpochDay: Long, endEpochDay: Long): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY dateEpochDay DESC")
    fun observeAllDescending(): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY dateEpochDay ASC")
    suspend fun getAllAscending(): List<DailyStepsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyStepsEntity)

    @Query(
        "UPDATE daily_steps SET goalSnapshot = :newGoal, updatedAtMillis = :updatedAt " +
            "WHERE dateEpochDay = :epochDay"
    )
    suspend fun updateGoalForDay(epochDay: Long, newGoal: Int, updatedAt: Long)

    @Query("DELETE FROM daily_steps")
    suspend fun clearAll()
}
