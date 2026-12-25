package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.Habit
import com.example.domain.model.HabitCategory
import com.example.domain.model.HabitLog
import com.example.domain.model.HabitLogStatus
import com.example.domain.model.SyncState

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val category: String,
    val targetCount: Int,
    val unitLabel: String,
    val reminderEnabled: Boolean,
    val reminderMinute: Int?,
    val isArchived: Boolean,
    val sortOrder: Int,
    val userId: String,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Habit = Habit(
        id = id,
        title = title,
        notes = notes,
        category = runCatching { HabitCategory.valueOf(category) }.getOrDefault(HabitCategory.HEALTH),
        targetCount = targetCount.coerceAtLeast(1),
        unitLabel = unitLabel,
        reminderEnabled = reminderEnabled,
        reminderMinute = reminderMinute,
        isArchived = isArchived,
        sortOrder = sortOrder,
        userId = userId,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(habit: Habit): HabitEntity = HabitEntity(
            id = habit.id,
            title = habit.title,
            notes = habit.notes,
            category = habit.category.name,
            targetCount = habit.targetCount.coerceAtLeast(1),
            unitLabel = habit.unitLabel,
            reminderEnabled = habit.reminderEnabled,
            reminderMinute = habit.reminderMinute,
            isArchived = habit.isArchived,
            sortOrder = habit.sortOrder,
            userId = habit.userId,
            syncState = habit.syncState.name,
            createdAtMillis = habit.createdAtMillis,
            updatedAtMillis = habit.updatedAtMillis
        )
    }
}

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "dateIso"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["dateIso"]), Index(value = ["habitId"])]
)
data class HabitLogEntity(
    val habitId: String,
    val dateIso: String,
    val completedCount: Int,
    val status: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): HabitLog = HabitLog(
        habitId = habitId,
        dateIso = dateIso,
        completedCount = completedCount,
        status = runCatching { HabitLogStatus.valueOf(status) }.getOrDefault(HabitLogStatus.COMPLETED),
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(log: HabitLog): HabitLogEntity = HabitLogEntity(
            habitId = log.habitId,
            dateIso = log.dateIso,
            completedCount = log.completedCount,
            status = log.status.name,
            updatedAtMillis = log.updatedAtMillis
        )
    }
}
