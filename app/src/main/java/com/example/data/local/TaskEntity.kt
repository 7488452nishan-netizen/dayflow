package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.ReminderType
import com.example.domain.model.SyncState
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["status"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val dateIso: String,
    val startMinute: Int?,
    val endMinute: Int?,
    val priority: String,
    val category: String,
    val status: String,
    val reminderEnabled: Boolean,
    val reminderMinutesBefore: Int,
    val reminderType: String = ReminderType.ALARM.name,
    val alarmMinute: Int? = null,
    val postponedCount: Int,
    val userId: String,
    val calendarEventId: String?,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val completedAtMillis: Long?
) {
    fun toDomain(): Task = Task(
        id = id,
        title = title,
        description = description,
        dateIso = dateIso,
        startMinute = startMinute,
        endMinute = endMinute,
        priority = runCatching { TaskPriority.valueOf(priority) }.getOrDefault(TaskPriority.MEDIUM),
        category = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.PERSONAL),
        status = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.PENDING),
        reminderEnabled = reminderEnabled,
        reminderMinutesBefore = reminderMinutesBefore,
        reminderType = runCatching { ReminderType.valueOf(reminderType) }.getOrDefault(ReminderType.ALARM),
        alarmMinute = alarmMinute,
        postponedCount = postponedCount,
        userId = userId,
        calendarEventId = calendarEventId,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        completedAtMillis = completedAtMillis
    )

    companion object {
        fun fromDomain(task: Task): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            description = task.description,
            dateIso = task.dateIso,
            startMinute = task.startMinute,
            endMinute = task.endMinute,
            priority = task.priority.name,
            category = task.category.name,
            status = task.status.name,
            reminderEnabled = task.reminderEnabled,
            reminderMinutesBefore = task.reminderMinutesBefore,
            reminderType = task.reminderType.name,
            alarmMinute = task.alarmMinute,
            postponedCount = task.postponedCount,
            userId = task.userId,
            calendarEventId = task.calendarEventId,
            syncState = task.syncState.name,
            createdAtMillis = task.createdAtMillis,
            updatedAtMillis = task.updatedAtMillis,
            completedAtMillis = task.completedAtMillis
        )
    }
}
