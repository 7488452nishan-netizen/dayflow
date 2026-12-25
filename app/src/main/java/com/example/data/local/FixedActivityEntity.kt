package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.FixedActivity
import com.example.domain.model.SyncState
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority

@Entity(tableName = "fixed_activities")
data class FixedActivityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val priority: String,
    val defaultStartMinute: Int?,
    val defaultEndMinute: Int?,
    val reminderEnabled: Boolean,
    val isEnabled: Boolean,
    val sortOrder: Int,
    val userId: String,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): FixedActivity = FixedActivity(
        id = id,
        title = title,
        category = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.PERSONAL),
        priority = runCatching { TaskPriority.valueOf(priority) }.getOrDefault(TaskPriority.MEDIUM),
        defaultStartMinute = defaultStartMinute,
        defaultEndMinute = defaultEndMinute,
        reminderEnabled = reminderEnabled,
        isEnabled = isEnabled,
        sortOrder = sortOrder,
        userId = userId,
        syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY),
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(activity: FixedActivity): FixedActivityEntity = FixedActivityEntity(
            id = activity.id,
            title = activity.title,
            category = activity.category.name,
            priority = activity.priority.name,
            defaultStartMinute = activity.defaultStartMinute,
            defaultEndMinute = activity.defaultEndMinute,
            reminderEnabled = activity.reminderEnabled,
            isEnabled = activity.isEnabled,
            sortOrder = activity.sortOrder,
            userId = activity.userId,
            syncState = activity.syncState.name,
            createdAtMillis = activity.createdAtMillis,
            updatedAtMillis = activity.updatedAtMillis
        )
    }
}
