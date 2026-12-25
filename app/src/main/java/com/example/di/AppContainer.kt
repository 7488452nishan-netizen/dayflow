package com.example.di

import android.content.Context
import com.example.data.local.DayFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.ExpenseRepository
import com.example.data.repository.FixedActivityRepository
import com.example.data.repository.HabitRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.TaskRepository
import com.example.domain.sync.CalendarSyncPort
import com.example.domain.sync.CloudSyncPort
import com.example.domain.sync.LocalOnlyCloudSyncPort
import com.example.domain.sync.OfflineNoOpCalendarSyncPort
import com.example.reminders.AlarmManagerHabitReminderScheduler
import com.example.reminders.AlarmManagerReminderScheduler
import com.example.reminders.HabitReminderScheduler
import com.example.reminders.NotificationHelper
import com.example.reminders.TaskReminderScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: DayFlowDatabase by lazy {
        DayFlowDatabase.getInstance(appContext)
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(appContext)
    }

    val reminderScheduler: TaskReminderScheduler by lazy {
        AlarmManagerReminderScheduler(appContext)
    }

    val calendarSyncPort: CalendarSyncPort by lazy {
        OfflineNoOpCalendarSyncPort()
    }

    val cloudSyncPort: CloudSyncPort by lazy {
        LocalOnlyCloudSyncPort()
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepository(
            taskDao = database.taskDao(),
            reminderScheduler = reminderScheduler,
            calendarSyncPort = calendarSyncPort
        )
    }

    val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepository(expenseDao = database.expenseDao())
    }

    val noteRepository: NoteRepository by lazy {
        NoteRepository(noteDao = database.noteDao())
    }

    val fixedActivityRepository: FixedActivityRepository by lazy {
        FixedActivityRepository(fixedActivityDao = database.fixedActivityDao())
    }

    val habitReminderScheduler: HabitReminderScheduler by lazy {
        AlarmManagerHabitReminderScheduler(appContext)
    }

    val habitRepository: HabitRepository by lazy {
        HabitRepository(habitDao = database.habitDao())
    }
}
