package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.DayFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.HabitRepository
import com.example.domain.model.HabitDayState
import com.example.domain.model.HabitStreakEngine
import com.example.domain.model.TaskStatus
import com.example.util.DateTimeUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()
                if (!prefs.notificationsEnabled) return@launch

                val entity = DayFlowDatabase.getInstance(context).taskDao().getTaskById(taskId)
                    ?: return@launch
                val task = entity.toDomain()
                if (task.status == TaskStatus.PENDING && task.reminderEnabled) {
                    NotificationHelper(context).showTaskReminder(task)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID) ?: return
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val notificationHelper = NotificationHelper(context)
                notificationHelper.cancelNotification(taskId)
                val dao = DayFlowDatabase.getInstance(context).taskDao()
                val entity = dao.getTaskById(taskId) ?: return@launch

                when (action) {
                    NotificationHelper.ACTION_COMPLETE_TASK -> {
                        val now = System.currentTimeMillis()
                        dao.updateTask(
                            entity.copy(
                                status = TaskStatus.COMPLETED.name,
                                completedAtMillis = now,
                                updatedAtMillis = now
                            )
                        )
                        AlarmManagerReminderScheduler(context).cancelReminder(taskId)
                    }

                    NotificationHelper.ACTION_SNOOZE_TASK -> {
                        val snoozeAt = System.currentTimeMillis() + 15 * 60_000L
                        val task = entity.toDomain()
                        AlarmManagerReminderScheduler(context).scheduleAtExactMillis(
                            taskId = taskId,
                            triggerAtMillis = snoozeAt,
                            useAlarmClock = task.reminderType == com.example.domain.model.ReminderType.ALARM
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validAction = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        if (!validAction) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()
                if (!prefs.notificationsEnabled) return@launch

                val db = DayFlowDatabase.getInstance(context)
                val tasks = db.taskDao().getPendingReminderTasks()
                val scheduler = AlarmManagerReminderScheduler(context)
                tasks.forEach { entity ->
                    scheduler.scheduleReminder(entity.toDomain(), notificationsEnabled = true)
                }

                val habits = db.habitDao().getReminderHabitsOneShot()
                val habitScheduler = AlarmManagerHabitReminderScheduler(context)
                habits.forEach { entity ->
                    habitScheduler.scheduleHabitReminder(entity.toDomain(), notificationsEnabled = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class HabitReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getStringExtra(NotificationHelper.EXTRA_HABIT_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferencesFlow.first()
                val db = DayFlowDatabase.getInstance(context)
                val entity = db.habitDao().getHabitById(habitId) ?: return@launch
                val habit = entity.toDomain()
                if (habit.isArchived || !habit.reminderEnabled || habit.reminderMinute == null) {
                    return@launch
                }

                // Always reschedule next day's reminder
                if (prefs.notificationsEnabled) {
                    AlarmManagerHabitReminderScheduler(context).scheduleNextOccurrence(
                        habit = habit,
                        forceTomorrow = true
                    )
                } else {
                    return@launch
                }

                val todayIso = DateTimeUtil.today().toIsoString()
                val log = db.habitDao().getLogForDate(habit.id, todayIso)?.toDomain()
                val state = HabitStreakEngine.resolveDayState(habit, log)
                if (state != HabitDayState.COMPLETED && state != HabitDayState.SKIPPED) {
                    NotificationHelper(context).showHabitReminder(habit)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class HabitReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getStringExtra(NotificationHelper.EXTRA_HABIT_ID) ?: return
        val action = intent.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper(context).cancelHabitNotification(habitId)
                val repo = HabitRepository(DayFlowDatabase.getInstance(context).habitDao())
                val todayIso = DateTimeUtil.today().toIsoString()
                when (action) {
                    NotificationHelper.ACTION_COMPLETE_HABIT -> {
                        repo.markHabitDoneTodayFromNotification(habitId)
                    }

                    NotificationHelper.ACTION_SKIP_HABIT -> {
                        repo.toggleSkipForDate(habitId, todayIso)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
