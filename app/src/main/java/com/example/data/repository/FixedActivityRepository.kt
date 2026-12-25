package com.example.data.repository

import com.example.data.local.FixedActivityDao
import com.example.data.local.FixedActivityEntity
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.ActivitySuggestionSource
import com.example.domain.model.FixedActivity
import com.example.domain.model.StarterActivities
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskSuggestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FixedActivityRepository(
    private val fixedActivityDao: FixedActivityDao
) {
    val allFixedActivities: Flow<List<FixedActivity>> = fixedActivityDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAllOneShot(): List<FixedActivity> =
        fixedActivityDao.getAllOneShot().map { it.toDomain() }

    suspend fun upsert(activity: FixedActivity) {
        val now = System.currentTimeMillis()
        val cleaned = activity.copy(
            title = activity.title.trim(),
            updatedAtMillis = now
        )
        fixedActivityDao.insert(FixedActivityEntity.fromDomain(cleaned))
    }

    suspend fun create(
        title: String,
        category: TaskCategory = TaskCategory.PERSONAL,
        priority: TaskPriority = TaskPriority.MEDIUM,
        defaultStartMinute: Int? = null,
        defaultEndMinute: Int? = null,
        reminderEnabled: Boolean = false
    ): FixedActivity {
        val clean = title.trim()
        val existing = fixedActivityDao.getAllOneShot()
        val match = existing.firstOrNull { it.title.equals(clean, ignoreCase = true) }
        if (match != null) {
            val updated = match.toDomain().copy(
                category = category,
                priority = priority,
                defaultStartMinute = defaultStartMinute ?: match.defaultStartMinute,
                defaultEndMinute = defaultEndMinute ?: match.defaultEndMinute,
                reminderEnabled = reminderEnabled,
                isEnabled = true,
                updatedAtMillis = System.currentTimeMillis()
            )
            fixedActivityDao.insert(FixedActivityEntity.fromDomain(updated))
            return updated
        }
        val now = System.currentTimeMillis()
        val item = FixedActivity(
            id = UUID.randomUUID().toString(),
            title = clean,
            category = category,
            priority = priority,
            defaultStartMinute = defaultStartMinute,
            defaultEndMinute = defaultEndMinute,
            reminderEnabled = reminderEnabled,
            isEnabled = true,
            sortOrder = existing.size,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        fixedActivityDao.insert(FixedActivityEntity.fromDomain(item))
        return item
    }

    suspend fun toggleEnabled(activity: FixedActivity) {
        val updated = activity.copy(
            isEnabled = !activity.isEnabled,
            updatedAtMillis = System.currentTimeMillis()
        )
        fixedActivityDao.insert(FixedActivityEntity.fromDomain(updated))
    }

    suspend fun delete(id: String) {
        fixedActivityDao.deleteById(id)
    }

    suspend fun replaceAll(items: List<FixedActivity>) {
        fixedActivityDao.replaceAll(items.map { FixedActivityEntity.fromDomain(it) })
    }

    suspend fun merge(items: List<FixedActivity>): Int {
        if (items.isEmpty()) return 0
        val existingIds = fixedActivityDao.getAllOneShot().map { it.id }.toSet()
        val toInsert = items.filter { it.id !in existingIds }
        if (toInsert.isNotEmpty()) {
            fixedActivityDao.insertAll(toInsert.map { FixedActivityEntity.fromDomain(it) })
        }
        return toInsert.size
    }

    fun pendingActivitiesForDate(
        fixedActivities: List<FixedActivity>,
        existingTasksOnDate: List<Task>
    ): List<FixedActivity> {
        val existingTitles = existingTasksOnDate.map { it.title.trim().lowercase() }.toSet()
        return fixedActivities.filter {
            it.isEnabled && it.title.trim().lowercase() !in existingTitles
        }
    }

    fun buildCombinedSuggestions(
        fixedActivities: List<FixedActivity>,
        historySuggestions: List<TaskSuggestion>,
        query: String = ""
    ): List<ActivitySuggestionItem> {
        val seenKeys = mutableSetOf<String>()
        val combined = mutableListOf<ActivitySuggestionItem>()

        // 1. Fixed Daily Activities first (highest priority in suggestions)
        fixedActivities.forEach { fixed ->
            val key = fixed.title.trim().lowercase()
            if (key.isNotEmpty() && seenKeys.add(key)) {
                val usage = historySuggestions.firstOrNull {
                    it.title.trim().equals(fixed.title.trim(), ignoreCase = true)
                }?.usageCount ?: 0
                combined.add(
                    ActivitySuggestionItem(
                        title = fixed.title.trim(),
                        category = fixed.category,
                        priority = fixed.priority,
                        typicalStartMinute = fixed.defaultStartMinute,
                        typicalEndMinute = fixed.defaultEndMinute,
                        reminderEnabled = fixed.reminderEnabled,
                        usageCount = usage,
                        source = ActivitySuggestionSource.FIXED
                    )
                )
            }
        }

        // 2. Previously added tasks (frequency ordered)
        historySuggestions.forEach { hist ->
            val key = hist.title.trim().lowercase()
            if (key.isNotEmpty() && seenKeys.add(key)) {
                val computedEnd = if (hist.typicalStartMinute != null && hist.typicalDurationMinutes != null) {
                    (hist.typicalStartMinute + hist.typicalDurationMinutes).coerceAtMost(23 * 60 + 59)
                } else null
                combined.add(
                    ActivitySuggestionItem(
                        title = hist.title.trim(),
                        category = hist.category,
                        priority = hist.priority,
                        typicalStartMinute = hist.typicalStartMinute,
                        typicalEndMinute = computedEnd,
                        usageCount = hist.usageCount,
                        source = ActivitySuggestionSource.HISTORY
                    )
                )
            }
        }

        // 3. Curated starter templates (only shown if not already added)
        StarterActivities.DEFAULTS.forEach { starter ->
            val key = starter.title.trim().lowercase()
            if (seenKeys.add(key)) {
                combined.add(starter)
            }
        }

        val cleanQuery = query.trim()
        return if (cleanQuery.isEmpty()) {
            combined
        } else {
            combined.filter { it.title.contains(cleanQuery, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<ActivitySuggestionItem> {
                        it.title.startsWith(cleanQuery, ignoreCase = true)
                    }.thenBy { it.source.ordinal }
                        .thenByDescending { it.usageCount }
                        .thenBy { it.title.lowercase() }
                )
        }
    }
}
