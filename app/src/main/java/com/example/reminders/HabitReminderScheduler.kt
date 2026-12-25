package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.model.Habit
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays

interface HabitReminderScheduler {
    fun scheduleHabitReminder(habit: Habit, notificationsEnabled: Boolean = true)
    fun scheduleNextOccurrence(habit: Habit, forceTomorrow: Boolean = false)
    fun cancelHabitReminder(habitId: String)
}

class AlarmManagerHabitReminderScheduler(
    private val context: Context
) : HabitReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleHabitReminder(habit: Habit, notificationsEnabled: Boolean) {
        cancelHabitReminder(habit.id)
        if (!notificationsEnabled || habit.isArchived || !habit.reminderEnabled || habit.reminderMinute == null) {
            return
        }
        scheduleNextOccurrence(habit = habit, forceTomorrow = false)
    }

    override fun scheduleNextOccurrence(habit: Habit, forceTomorrow: Boolean) {
        val minute = habit.reminderMinute ?: return
        if (habit.isArchived || !habit.reminderEnabled) return

        val today = DateTimeUtil.today()
        val now = System.currentTimeMillis()
        val todayTrigger = DateTimeUtil.toEpochMillis(today, minute)
        val triggerAtMillis = if (!forceTomorrow && todayTrigger > now + 5_000L) {
            todayTrigger
        } else {
            DateTimeUtil.toEpochMillis(today.plusDays(1), minute)
        }

        val pendingIntent = buildPendingIntent(habit.id)
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    override fun cancelHabitReminder(habitId: String) {
        alarmManager.cancel(buildPendingIntent(habitId))
    }

    private fun buildPendingIntent(habitId: String): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            context,
            ("habit_alarm_$habitId").hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
