package com.example.data.repository

import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.domain.model.AnalyticsReport
import com.example.domain.model.CategoryStats
import com.example.domain.model.CompletionStats
import com.example.domain.model.DailyPerformancePoint
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.domain.model.TaskSuggestion
import com.example.domain.sync.CalendarSyncPort
import com.example.reminders.TaskReminderScheduler
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TaskRepository(
    private val taskDao: TaskDao,
    private val reminderScheduler: TaskReminderScheduler,
    private val calendarSyncPort: CalendarSyncPort
) {
    val allTasks: Flow<List<Task>> = taskDao.observeAllTasks().map { entities ->
        entities.map { it.toDomain() }
    }

    fun observeTasksForDate(dateIso: String): Flow<List<Task>> =
        taskDao.observeTasksForDate(dateIso).map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getAllTasksOneShot(): List<Task> =
        taskDao.getAllTasksOneShot().map { it.toDomain() }

    suspend fun upsertTask(task: Task, notificationsEnabled: Boolean) {
        val now = System.currentTimeMillis()
        val finalTask = task.copy(
            title = task.title.trim(),
            description = task.description.trim(),
            updatedAtMillis = now
        )
        taskDao.insertTask(TaskEntity.fromDomain(finalTask))
        reminderScheduler.scheduleReminder(finalTask, notificationsEnabled)
        if (calendarSyncPort.isConnected) {
            calendarSyncPort.pushTask(finalTask)
        }
    }

    suspend fun createQuickTask(
        title: String,
        dateIso: String,
        startMinute: Int? = null,
        endMinute: Int? = null,
        description: String = "",
        priority: TaskPriority = TaskPriority.MEDIUM,
        category: TaskCategory = TaskCategory.PERSONAL,
        reminderEnabled: Boolean = false,
        reminderMinutesBefore: Int = 10,
        reminderType: ReminderType = ReminderType.ALARM,
        alarmMinute: Int? = null,
        notificationsEnabled: Boolean = true
    ): Task {
        val now = System.currentTimeMillis()
        val task = Task(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            dateIso = dateIso,
            startMinute = startMinute,
            endMinute = endMinute,
            priority = priority,
            category = category,
            status = TaskStatus.PENDING,
            reminderEnabled = reminderEnabled,
            reminderMinutesBefore = reminderMinutesBefore,
            reminderType = reminderType,
            alarmMinute = alarmMinute,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        taskDao.insertTask(TaskEntity.fromDomain(task))
        reminderScheduler.scheduleReminder(task, notificationsEnabled)
        return task
    }

    suspend fun updateTaskTime(
        task: Task,
        startMinute: Int?,
        endMinute: Int?,
        notificationsEnabled: Boolean
    ) {
        val updated = task.copy(
            startMinute = startMinute,
            endMinute = endMinute,
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(TaskEntity.fromDomain(updated))
        reminderScheduler.scheduleReminder(updated, notificationsEnabled)
    }

    suspend fun updateTaskAlarm(
        task: Task,
        enabled: Boolean,
        reminderType: ReminderType,
        alarmMinute: Int?,
        reminderMinutesBefore: Int,
        notificationsEnabled: Boolean
    ) {
        val updated = task.copy(
            reminderEnabled = enabled,
            reminderType = reminderType,
            alarmMinute = alarmMinute,
            reminderMinutesBefore = reminderMinutesBefore,
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(TaskEntity.fromDomain(updated))
        reminderScheduler.scheduleReminder(updated, notificationsEnabled)
    }

    suspend fun deleteTask(taskId: String) {
        val existing = taskDao.getTaskById(taskId)?.toDomain()
        reminderScheduler.cancelReminder(taskId)
        taskDao.deleteTaskById(taskId)
        existing?.calendarEventId?.let { eventId ->
            if (calendarSyncPort.isConnected) {
                calendarSyncPort.removeSyncedEvent(eventId)
            }
        }
    }

    suspend fun toggleComplete(task: Task, notificationsEnabled: Boolean) {
        val now = System.currentTimeMillis()
        val updated = if (task.status == TaskStatus.COMPLETED) {
            task.copy(
                status = TaskStatus.PENDING,
                completedAtMillis = null,
                updatedAtMillis = now
            )
        } else {
            task.copy(
                status = TaskStatus.COMPLETED,
                completedAtMillis = now,
                updatedAtMillis = now
            )
        }
        taskDao.updateTask(TaskEntity.fromDomain(updated))
        reminderScheduler.scheduleReminder(updated, notificationsEnabled)
    }

    suspend fun markMissed(task: Task) {
        val updated = task.copy(
            status = TaskStatus.MISSED,
            completedAtMillis = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(TaskEntity.fromDomain(updated))
        reminderScheduler.cancelReminder(task.id)
    }

    suspend fun postponeTask(
        task: Task,
        newDateIso: String,
        newStartMinute: Int? = task.startMinute,
        newEndMinute: Int? = task.endMinute,
        notificationsEnabled: Boolean
    ) {
        val updated = task.copy(
            dateIso = newDateIso,
            startMinute = newStartMinute,
            endMinute = newEndMinute,
            status = TaskStatus.PENDING,
            completedAtMillis = null,
            postponedCount = task.postponedCount + 1,
            updatedAtMillis = System.currentTimeMillis()
        )
        taskDao.updateTask(TaskEntity.fromDomain(updated))
        reminderScheduler.scheduleReminder(updated, notificationsEnabled)
    }

    suspend fun evaluateOverdueTasks(autoMarkMissed: Boolean) {
        if (!autoMarkMissed) return
        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()
        val nowMinute = DateTimeUtil.currentMinuteOfDay()
        val nowMillis = System.currentTimeMillis()

        val all = taskDao.getAllTasksOneShot()
        val toMarkMissed = all.mapNotNull { entity ->
            if (entity.status != TaskStatus.PENDING.name) return@mapNotNull null
            val isPastDate = entity.dateIso < todayIso
            val isPastEndTimeToday = entity.dateIso == todayIso &&
                entity.endMinute != null &&
                entity.endMinute < nowMinute
            if (isPastDate || isPastEndTimeToday) {
                reminderScheduler.cancelReminder(entity.id)
                entity.copy(
                    status = TaskStatus.MISSED.name,
                    updatedAtMillis = nowMillis
                )
            } else {
                null
            }
        }
        if (toMarkMissed.isNotEmpty()) {
            taskDao.insertTasks(toMarkMissed)
        }
    }

    suspend fun rescheduleAllReminders(notificationsEnabled: Boolean) {
        val tasks = taskDao.getAllTasksOneShot().map { it.toDomain() }
        tasks.forEach { task ->
            reminderScheduler.scheduleReminder(task, notificationsEnabled)
        }
    }

    suspend fun replaceAllTasks(tasks: List<Task>, notificationsEnabled: Boolean) {
        val current = taskDao.getAllTasksOneShot()
        current.forEach { reminderScheduler.cancelReminder(it.id) }
        taskDao.replaceAllTasks(tasks.map { TaskEntity.fromDomain(it) })
        tasks.forEach { reminderScheduler.scheduleReminder(it, notificationsEnabled) }
    }

    suspend fun mergeTasks(tasks: List<Task>, notificationsEnabled: Boolean): Int {
        if (tasks.isEmpty()) return 0
        val existingIds = taskDao.getAllTasksOneShot().map { it.id }.toSet()
        val toInsert = tasks.filter { it.id !in existingIds }
        if (toInsert.isNotEmpty()) {
            taskDao.insertTasks(toInsert.map { TaskEntity.fromDomain(it) })
            toInsert.forEach { reminderScheduler.scheduleReminder(it, notificationsEnabled) }
        }
        return toInsert.size
    }

    fun buildSuggestions(tasks: List<Task>, query: String = ""): List<TaskSuggestion> {
        val cleanQuery = query.trim()
        val grouped = tasks
            .filter { it.title.isNotBlank() }
            .groupBy { it.title.trim().lowercase() }

        return grouped.values
            .map { group ->
                val latest = group.maxByOrNull { it.updatedAtMillis } ?: group.first()
                val topCategory = group.groupingBy { it.category }.eachCount()
                    .maxByOrNull { it.value }?.key ?: latest.category
                val topPriority = group.groupingBy { it.priority }.eachCount()
                    .maxByOrNull { it.value }?.key ?: latest.priority
                val typicalStart = group.mapNotNull { it.startMinute }
                    .groupingBy { it }.eachCount()
                    .maxByOrNull { it.value }?.key
                val typicalDuration = group.mapNotNull { t ->
                    if (t.startMinute != null && t.endMinute != null && t.endMinute > t.startMinute) {
                        t.endMinute - t.startMinute
                    } else null
                }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

                TaskSuggestion(
                    title = latest.title.trim(),
                    category = topCategory,
                    priority = topPriority,
                    typicalStartMinute = typicalStart,
                    typicalDurationMinutes = typicalDuration,
                    usageCount = group.size
                )
            }
            .filter { suggestion ->
                cleanQuery.isEmpty() || suggestion.title.contains(cleanQuery, ignoreCase = true)
            }
            .sortedWith(compareByDescending<TaskSuggestion> { it.usageCount }.thenBy { it.title.lowercase() })
            .take(12)
    }

    fun computeAnalytics(tasks: List<Task>, weekStartsOnMonday: Boolean): AnalyticsReport {
        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()

        val weekDays = DateTimeUtil.weekDaysAround(today, weekStartsOnMonday)
        val weekSet = weekDays.map { it.toIsoString() }.toSet()

        val monthPrefix = String.format("%04d-%02d-", today.year, today.month)

        val todayTasks = tasks.filter { it.dateIso == todayIso }
        val weekTasks = tasks.filter { it.dateIso in weekSet }
        val monthTasks = tasks.filter { it.dateIso.startsWith(monthPrefix) }

        val byDate = tasks.groupBy { it.dateIso }

        val weeklyBreakdown = weekDays.map { day ->
            val iso = day.toIsoString()
            val dayTasks = byDate[iso].orEmpty()
            DailyPerformancePoint(
                dateIso = iso,
                label = DateTimeUtil.formatShortWeekday(day),
                completed = dayTasks.count { it.status == TaskStatus.COMPLETED },
                missed = dayTasks.count { it.status == TaskStatus.MISSED },
                pending = dayTasks.count { it.status == TaskStatus.PENDING }
            )
        }

        val trend14Days = (-13..0).map { offset ->
            val day = today.plusDays(offset)
            val iso = day.toIsoString()
            val dayTasks = byDate[iso].orEmpty()
            DailyPerformancePoint(
                dateIso = iso,
                label = "${day.month}/${day.dayOfMonth}",
                completed = dayTasks.count { it.status == TaskStatus.COMPLETED },
                missed = dayTasks.count { it.status == TaskStatus.MISSED },
                pending = dayTasks.count { it.status == TaskStatus.PENDING }
            )
        }

        val monthlyTrendWeeks = (0 until 4).map { weekIdx ->
            val startOffset = -((3 - weekIdx) * 7 + 6)
            val endOffset = startOffset + 6
            val windowDays = (startOffset..endOffset).map { today.plusDays(it).toIsoString() }.toSet()
            val windowTasks = tasks.filter { it.dateIso in windowDays }
            DailyPerformancePoint(
                dateIso = today.plusDays(startOffset).toIsoString(),
                label = "W${weekIdx + 1}",
                completed = windowTasks.count { it.status == TaskStatus.COMPLETED },
                missed = windowTasks.count { it.status == TaskStatus.MISSED },
                pending = windowTasks.count { it.status == TaskStatus.PENDING }
            )
        }

        val categoryDistribution = TaskCategory.entries.mapNotNull { category ->
            val catTasks = tasks.filter { it.category == category }
            if (catTasks.isEmpty()) null else {
                CategoryStats(
                    category = category,
                    total = catTasks.size,
                    completed = catTasks.count { it.status == TaskStatus.COMPLETED },
                    missed = catTasks.count { it.status == TaskStatus.MISSED }
                )
            }
        }.sortedByDescending { it.total }

        // Compute streak: consecutive days ending today (or yesterday if today has no completed yet)
        var streak = 0
        val todayCompleted = byDate[todayIso].orEmpty().any { it.status == TaskStatus.COMPLETED }
        var cursorOffset = if (todayCompleted) 0 else -1
        while (cursorOffset > -365) {
            val iso = today.plusDays(cursorOffset).toIsoString()
            val dayCompleted = byDate[iso].orEmpty().any { it.status == TaskStatus.COMPLETED }
            if (dayCompleted) {
                streak++
                cursorOffset--
            } else {
                break
            }
        }

        val bestDay = byDate.entries
            .filter { (_, list) -> list.any { it.status == TaskStatus.COMPLETED } }
            .maxWithOrNull(
                compareBy<Map.Entry<String, List<Task>>> { entry ->
                    entry.value.count { it.status == TaskStatus.COMPLETED }
                }.thenBy { entry ->
                    entry.value.size
                }
            )?.let { entry ->
                LocalDay.fromIsoString(entry.key)?.let { DateTimeUtil.formatShortDate(it) }
            }

        return AnalyticsReport(
            todayStats = toCompletionStats(todayTasks),
            weeklyStats = toCompletionStats(weekTasks),
            monthlyStats = toCompletionStats(monthTasks),
            allTimeStats = toCompletionStats(tasks),
            weeklyBreakdown = weeklyBreakdown,
            trendLast14Days = trend14Days,
            monthlyTrendWeeks = monthlyTrendWeeks,
            categoryDistribution = categoryDistribution,
            currentStreakDays = streak,
            bestDayLabel = bestDay
        )
    }

    private fun toCompletionStats(tasks: List<Task>): CompletionStats {
        return CompletionStats(
            total = tasks.size,
            completed = tasks.count { it.status == TaskStatus.COMPLETED },
            pending = tasks.count { it.status == TaskStatus.PENDING },
            missed = tasks.count { it.status == TaskStatus.MISSED }
        )
    }
}
