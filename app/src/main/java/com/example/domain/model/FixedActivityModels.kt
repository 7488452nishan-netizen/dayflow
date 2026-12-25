package com.example.domain.model

enum class ActivitySuggestionSource(val label: String) {
    FIXED("Daily Routine"),
    HISTORY("Previous"),
    STARTER("Suggested")
}

data class FixedActivity(
    val id: String,
    val title: String,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val defaultStartMinute: Int? = null,
    val defaultEndMinute: Int? = null,
    val reminderEnabled: Boolean = false,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val userId: String = "local_user",
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ActivitySuggestionItem(
    val title: String,
    val category: TaskCategory,
    val priority: TaskPriority,
    val typicalStartMinute: Int? = null,
    val typicalEndMinute: Int? = null,
    val reminderEnabled: Boolean = false,
    val usageCount: Int = 0,
    val source: ActivitySuggestionSource
)

object StarterActivities {
    val DEFAULTS: List<ActivitySuggestionItem> = listOf(
        ActivitySuggestionItem(
            title = "Morning Exercise",
            category = TaskCategory.HEALTH,
            priority = TaskPriority.HIGH,
            typicalStartMinute = 7 * 60,
            typicalEndMinute = 7 * 60 + 45,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Class",
            category = TaskCategory.STUDY,
            priority = TaskPriority.HIGH,
            typicalStartMinute = 9 * 60,
            typicalEndMinute = 10 * 60,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Study Session",
            category = TaskCategory.STUDY,
            priority = TaskPriority.MEDIUM,
            typicalStartMinute = 16 * 60,
            typicalEndMinute = 17 * 60 + 30,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Assignment",
            category = TaskCategory.STUDY,
            priority = TaskPriority.HIGH,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Meeting",
            category = TaskCategory.WORK,
            priority = TaskPriority.HIGH,
            typicalStartMinute = 10 * 60 + 30,
            typicalEndMinute = 11 * 60,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Deep Work",
            category = TaskCategory.WORK,
            priority = TaskPriority.HIGH,
            typicalStartMinute = 11 * 60,
            typicalEndMinute = 12 * 60 + 30,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Read 20 Pages",
            category = TaskCategory.PERSONAL,
            priority = TaskPriority.LOW,
            typicalStartMinute = 20 * 60,
            typicalEndMinute = 20 * 60 + 30,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Hydration Check",
            category = TaskCategory.HEALTH,
            priority = TaskPriority.LOW,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Evening Review",
            category = TaskCategory.PERSONAL,
            priority = TaskPriority.MEDIUM,
            typicalStartMinute = 21 * 60,
            typicalEndMinute = 21 * 60 + 15,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Plan Tomorrow",
            category = TaskCategory.PERSONAL,
            priority = TaskPriority.MEDIUM,
            typicalStartMinute = 21 * 60 + 30,
            typicalEndMinute = 21 * 60 + 45,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Grocery Run",
            category = TaskCategory.ERRANDS,
            priority = TaskPriority.LOW,
            source = ActivitySuggestionSource.STARTER
        ),
        ActivitySuggestionItem(
            title = "Meditation",
            category = TaskCategory.HEALTH,
            priority = TaskPriority.MEDIUM,
            typicalStartMinute = 6 * 60 + 30,
            typicalEndMinute = 6 * 60 + 45,
            source = ActivitySuggestionSource.STARTER
        )
    )
}
