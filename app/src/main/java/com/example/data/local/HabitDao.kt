package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY isArchived ASC, sortOrder ASC, createdAtMillis ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getActiveHabitsOneShot(): List<HabitEntity>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getAllHabitsOneShot(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: String): HabitEntity?

    @Query("SELECT * FROM habits WHERE isArchived = 0 AND reminderEnabled = 1 AND reminderMinute IS NOT NULL")
    suspend fun getReminderHabitsOneShot(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: String)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    // Logs
    @Query("SELECT * FROM habit_logs ORDER BY dateIso DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY dateIso DESC")
    suspend fun getAllLogsOneShot(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLogForDate(habitId: String, dateIso: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteLogForDate(habitId: String, dateIso: String)

    @Query("DELETE FROM habit_logs")
    suspend fun clearLogs()

    @Transaction
    suspend fun replaceAllHabitsAndLogs(habits: List<HabitEntity>, logs: List<HabitLogEntity>) {
        clearLogs()
        clearHabits()
        if (habits.isNotEmpty()) upsertHabits(habits)
        if (logs.isNotEmpty()) upsertLogs(logs)
    }
}
