package com.example.domain.model

enum class TaskPriority(val label: String, val sortOrder: Int) {
    LOW("Low", 0),
    MEDIUM("Medium", 1),
    HIGH("High", 2),
    URGENT("Urgent", 3)
}

enum class TaskCategory(val label: String) {
    WORK("Work"),
    STUDY("Study"),
    PERSONAL("Personal"),
    HEALTH("Health"),
    ERRANDS("Errands"),
    OTHER("Other")
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    MISSED("Missed")
}

enum class ReminderType(val label: String) {
    NOTIFICATION("Notification"),
    ALARM("Alarm")
}

enum class SyncState {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED
}

enum class ThemePreference(
    val label: String,
    val description: String,
    val isDark: Boolean?
) {
    SYSTEM("System", "Match device", null),
    DARK("Graphite", "Sage on ink", true),
    LIGHT("Paper", "Pine on cream", false),
    MIDNIGHT("Midnight", "Steel on navy", true),
    ESPRESSO("Espresso", "Amber on roast", true),
    AMOLED("OLED Black", "True black", true),
    LINEN("Linen", "Clay on sand", false),
    SLATE_LIGHT("Frost", "Slate on white", false),
    ROSE_LIGHT("Blush", "Berry on mist", false)
}

data class Task(
    val id: String,
    val title: String,
    val description: String = "",
    val dateIso: String,
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val status: TaskStatus = TaskStatus.PENDING,
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 10,
    val reminderType: ReminderType = ReminderType.ALARM,
    val alarmMinute: Int? = null,
    val postponedCount: Int = 0,
    // Future scalability fields (offline-only in v1)
    val userId: String = "local_user",
    val calendarEventId: String? = null,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
) {
    /**
     * Resolves the effective minute-of-day when this task's reminder/alarm triggers.
     * Supports both scheduled tasks (startMinute - lead time) and unscheduled tasks (explicit alarmMinute).
     */
    fun effectiveAlarmTriggerMinute(): Int? {
        if (!reminderEnabled) return null
        return alarmMinute ?: startMinute?.let { (it - reminderMinutesBefore).coerceAtLeast(0) }
    }
}

data class TaskSuggestion(
    val title: String,
    val category: TaskCategory,
    val priority: TaskPriority,
    val typicalStartMinute: Int?,
    val typicalDurationMinutes: Int?,
    val usageCount: Int
)

data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.DARK,
    val notificationsEnabled: Boolean = true,
    val defaultReminderMinutesBefore: Int = 10,
    val weekStartsOnMonday: Boolean = true,
    val autoMarkMissedEnabled: Boolean = true,
    val autoAddFixedActivitiesEnabled: Boolean = true,
    val currencySymbol: String = "$",
    val monthlyBudgetCents: Long = 0L,
    val monthlySavingsGoalCents: Long = 0L
)
