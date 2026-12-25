package com.example.domain.sync

import com.example.domain.model.Task

/**
 * Abstraction boundary for optional Google Calendar synchronization in a future release.
 * In v1, DayFlow operates strictly offline with [OfflineNoOpCalendarSyncPort].
 */
interface CalendarSyncPort {
    val isConnected: Boolean
    suspend fun pushTask(task: Task): Result<String?>
    suspend fun removeSyncedEvent(calendarEventId: String): Result<Unit>
}

class OfflineNoOpCalendarSyncPort : CalendarSyncPort {
    override val isConnected: Boolean = false

    override suspend fun pushTask(task: Task): Result<String?> = Result.success(null)

    override suspend fun removeSyncedEvent(calendarEventId: String): Result<Unit> = Result.success(Unit)
}

/**
 * Abstraction boundary for future multi-user / cloud backup synchronization.
 * In v1, persistence and backup remain 100% device-local.
 */
interface CloudSyncPort {
    val isEnabled: Boolean
    suspend fun syncPendingTasks(tasks: List<Task>): Result<Int>
}

class LocalOnlyCloudSyncPort : CloudSyncPort {
    override val isEnabled: Boolean = false

    override suspend fun syncPendingTasks(tasks: List<Task>): Result<Int> = Result.success(0)
}
