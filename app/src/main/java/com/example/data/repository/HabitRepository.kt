package com.example.data.repository

import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitCategory
import com.example.domain.model.HabitLog
import com.example.domain.model.HabitLogStatus
import com.example.util.DateTimeUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class HabitRepository(
    private val habitDao: HabitDao
) {
    val allHabitsFlow: Flow<List<Habit>> = habitDao.observeAllHabits()
        .map { list -> list.map { it.toDomain() } }

    val allLogsFlow: Flow<List<HabitLog>> = habitDao.observeAllLogs()
        .map { list -> list.map { it.toDomain() } }

    suspend fun getAllHabitsOneShot(): List<Habit> =
        habitDao.getAllHabitsOneShot().map { it.toDomain() }

    suspend fun getAllLogsOneShot(): List<HabitLog> =
        habitDao.getAllLogsOneShot().map { it.toDomain() }

    suspend fun getHabitById(id: String): Habit? =
        habitDao.getHabitById(id)?.toDomain()

    suspend fun upsertHabit(habit: Habit) {
        habitDao.upsertHabit(HabitEntity.fromDomain(habit))
    }

    suspend fun deleteHabit(habitId: String) {
        habitDao.deleteHabitById(habitId)
    }

    suspend fun toggleHabitForDate(habit: Habit, dateIso: String) {
        val existing = habitDao.getLogForDate(habit.id, dateIso)?.toDomain()
        val now = System.currentTimeMillis()
        if (existing != null && existing.status == HabitLogStatus.COMPLETED && existing.completedCount >= habit.targetCount) {
            habitDao.deleteLogForDate(habit.id, dateIso)
        } else {
            habitDao.upsertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    dateIso = dateIso,
                    completedCount = habit.targetCount.coerceAtLeast(1),
                    status = HabitLogStatus.COMPLETED.name,
                    updatedAtMillis = now
                )
            )
        }
    }

    suspend fun incrementHabitForDate(habit: Habit, dateIso: String, delta: Int) {
        val existing = habitDao.getLogForDate(habit.id, dateIso)?.toDomain()
        val currentCount = when (existing?.status) {
            HabitLogStatus.SKIPPED -> 0
            HabitLogStatus.COMPLETED -> existing.completedCount
            null -> 0
        }
        val nextCount = (currentCount + delta).coerceIn(0, 999)
        if (nextCount == 0) {
            habitDao.deleteLogForDate(habit.id, dateIso)
        } else {
            habitDao.upsertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    dateIso = dateIso,
                    completedCount = nextCount,
                    status = HabitLogStatus.COMPLETED.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun toggleSkipForDate(habitId: String, dateIso: String) {
        val existing = habitDao.getLogForDate(habitId, dateIso)?.toDomain()
        if (existing?.status == HabitLogStatus.SKIPPED) {
            habitDao.deleteLogForDate(habitId, dateIso)
        } else {
            habitDao.upsertLog(
                HabitLogEntity(
                    habitId = habitId,
                    dateIso = dateIso,
                    completedCount = 0,
                    status = HabitLogStatus.SKIPPED.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun cyclePastDayState(habit: Habit, dateIso: String) {
        val existing = habitDao.getLogForDate(habit.id, dateIso)?.toDomain()
        val now = System.currentTimeMillis()
        when (existing?.status) {
            null -> habitDao.upsertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    dateIso = dateIso,
                    completedCount = habit.targetCount.coerceAtLeast(1),
                    status = HabitLogStatus.COMPLETED.name,
                    updatedAtMillis = now
                )
            )
            HabitLogStatus.COMPLETED -> if (existing.completedCount < habit.targetCount) {
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = habit.id,
                        dateIso = dateIso,
                        completedCount = habit.targetCount.coerceAtLeast(1),
                        status = HabitLogStatus.COMPLETED.name,
                        updatedAtMillis = now
                    )
                )
            } else {
                habitDao.upsertLog(
                    HabitLogEntity(
                        habitId = habit.id,
                        dateIso = dateIso,
                        completedCount = 0,
                        status = HabitLogStatus.SKIPPED.name,
                        updatedAtMillis = now
                    )
                )
            }
            HabitLogStatus.SKIPPED -> habitDao.deleteLogForDate(habit.id, dateIso)
        }
    }

    suspend fun importFromFixedActivities(activities: List<FixedActivity>): Int {
        if (activities.isEmpty()) return 0
        val existing = habitDao.getAllHabitsOneShot()
        val existingTitles = existing.map { it.title.trim().lowercase() }.toSet()
        var nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<HabitEntity>()
        activities.forEach { act ->
            val cleanTitle = act.title.trim()
            if (cleanTitle.isNotEmpty() && cleanTitle.lowercase() !in existingTitles) {
                toInsert.add(
                    HabitEntity.fromDomain(
                        Habit(
                            id = UUID.randomUUID().toString(),
                            title = cleanTitle,
                            notes = "Imported from daily routine",
                            category = HabitCategory.fromTaskCategory(act.category),
                            targetCount = 1,
                            unitLabel = "",
                            reminderEnabled = act.reminderEnabled && act.defaultStartMinute != null,
                            reminderMinute = act.defaultStartMinute,
                            sortOrder = nextSort++,
                            createdAtMillis = now,
                            updatedAtMillis = now
                        )
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            habitDao.upsertHabits(toInsert)
        }
        return toInsert.size
    }

    suspend fun markHabitDoneTodayFromNotification(habitId: String) {
        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return
        val todayIso = DateTimeUtil.today().toIsoString()
        habitDao.upsertLog(
            HabitLogEntity(
                habitId = habit.id,
                dateIso = todayIso,
                completedCount = habit.targetCount.coerceAtLeast(1),
                status = HabitLogStatus.COMPLETED.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun replaceAllHabitsAndLogs(habits: List<Habit>, logs: List<HabitLog>) {
        habitDao.replaceAllHabitsAndLogs(
            habits = habits.map { HabitEntity.fromDomain(it) },
            logs = logs.map { HabitLogEntity.fromDomain(it) }
        )
    }

    suspend fun mergeHabitsAndLogs(habits: List<Habit>, logs: List<HabitLog>): Int {
        val existingHabitIds = habitDao.getAllHabitsOneShot().map { it.id }.toSet()
        val newHabits = habits.filter { it.id !in existingHabitIds }
        if (newHabits.isNotEmpty()) {
            habitDao.upsertHabits(newHabits.map { HabitEntity.fromDomain(it) })
        }
        val validHabitIds = existingHabitIds + newHabits.map { it.id }
        val existingLogKeys = habitDao.getAllLogsOneShot().map { "${it.habitId}|${it.dateIso}" }.toSet()
        val newLogs = logs.filter { it.habitId in validHabitIds && "${it.habitId}|${it.dateIso}" !in existingLogKeys }
        if (newLogs.isNotEmpty()) {
            habitDao.upsertLogs(newLogs.map { HabitLogEntity.fromDomain(it) })
        }
        return newHabits.size
    }
}
