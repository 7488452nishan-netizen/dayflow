package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.domain.model.TaskStatus
import com.example.util.DateTimeUtil
import com.example.util.LocalDay

interface TaskReminderScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun scheduleReminder(task: Task, notificationsEnabled: Boolean = true)
    fun scheduleAtExactMillis(taskId: String, triggerAtMillis: Long, useAlarmClock: Boolean = false)
    fun cancelReminder(taskId: String)
}

class AlarmManagerReminderScheduler(private val context: Context) : TaskReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    override fun scheduleReminder(task: Task, notificationsEnabled: Boolean) {
        cancelReminder(task.id)
        if (!notificationsEnabled || !task.reminderEnabled || task.status != TaskStatus.PENDING) {
            return
        }
        val day = LocalDay.fromIsoString(task.dateIso) ?: return
        val triggerAtMillis = when {
            task.alarmMinute != null -> DateTimeUtil.toEpochMillis(day, task.alarmMinute)
            task.startMinute != null -> {
                DateTimeUtil.toEpochMillis(day, task.startMinute) - (task.reminderMinutesBefore * 60_000L)
            }
            else -> return
        }
        if (triggerAtMillis <= System.currentTimeMillis()) {
            return
        }
        scheduleAtExactMillis(
            taskId = task.id,
            triggerAtMillis = triggerAtMillis,
            useAlarmClock = task.reminderType == ReminderType.ALARM
        )
    }

    override fun scheduleAtExactMillis(taskId: String, triggerAtMillis: Long, useAlarmClock: Boolean) {
        val pendingIntent = buildPendingIntent(taskId)
        try {
            if (useAlarmClock) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    taskId.hashCode() + 999,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            } else if (canScheduleExactAlarms()) {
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

    override fun cancelReminder(taskId: String) {
        alarmManager.cancel(buildPendingIntent(taskId))
    }

    private fun buildPendingIntent(taskId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
