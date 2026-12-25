package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.Habit
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.util.DateTimeUtil

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "dayflow_task_reminders"
        const val CHANNEL_ID_ALARM = "dayflow_task_alarms"
        const val CHANNEL_ID_FOCUS = "dayflow_focus_timer"
        const val CHANNEL_ID_HABITS = "dayflow_habit_reminders"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val ACTION_COMPLETE_TASK = "com.example.action.COMPLETE_TASK"
        const val ACTION_SNOOZE_TASK = "com.example.action.SNOOZE_TASK"
        const val ACTION_COMPLETE_HABIT = "com.example.action.COMPLETE_HABIT"
        const val ACTION_SKIP_HABIT = "com.example.action.SKIP_HABIT"
        private const val FOCUS_NOTIFICATION_ID = 900142
    }

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(reminderChannel)

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val alarmAudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val alarmChannel = NotificationChannel(
                CHANNEL_ID_ALARM,
                context.getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.alarm_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 250, 450)
                setSound(alarmSound, alarmAudioAttributes)
            }
            manager.createNotificationChannel(alarmChannel)

            val focusChannel = NotificationChannel(
                CHANNEL_ID_FOCUS,
                "Focus Timer",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a Pomodoro focus or break session finishes"
                enableVibration(true)
            }
            manager.createNotificationChannel(focusChannel)

            val habitChannel = NotificationChannel(
                CHANNEL_ID_HABITS,
                "Habit Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily check-in reminders for your habits"
                enableVibration(true)
            }
            manager.createNotificationChannel(habitChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showTaskReminder(task: Task) {
        if (!hasNotificationPermission()) return
        createNotificationChannel()

        val notificationId = task.id.hashCode()
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_COMPLETE_TASK
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_SNOOZE_TASK
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = DateTimeUtil.formatTimeRange(task.startMinute, task.endMinute)
            ?: task.alarmMinute?.let { "Alarm ${DateTimeUtil.formatTime(it)}" }
        val contentText = buildString {
            if (timeText != null) {
                append(timeText)
                append(" • ")
            }
            append(task.category.label)
            append(" • ")
            append(task.priority.label)
            if (task.description.isNotBlank()) {
                append("\n")
                append(task.description.take(80))
            }
        }

        val isAlarm = task.reminderType == ReminderType.ALARM
        val channelId = if (isAlarm) CHANNEL_ID_ALARM else CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isAlarm) "Alarm: ${task.title}" else task.title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (isAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Complete", completePendingIntent)
            .addAction(0, "Snooze 15m", snoozePendingIntent)

        if (isAlarm) {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(alarmSound)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun cancelNotification(taskId: String) {
        NotificationManagerCompat.from(context).cancel(taskId.hashCode())
    }

    fun showPomodoroComplete(
        title: String,
        body: String,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean
    ) {
        if (!hasNotificationPermission()) return
        createNotificationChannel()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            FOCUS_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_FOCUS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (!soundEnabled) {
            builder.setSilent(true)
        } else {
            val tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(tone)
        }
        if (vibrateEnabled) {
            builder.setVibrate(longArrayOf(0, 280, 140, 280))
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(FOCUS_NOTIFICATION_ID, builder.build())
        }
    }

    fun showHabitReminder(habit: Habit) {
        if (!hasNotificationPermission()) return
        createNotificationChannel()

        val notificationId = habitNotificationId(habit.id)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, HabitReminderActionReceiver::class.java).apply {
            action = ACTION_COMPLETE_HABIT
            putExtra(EXTRA_HABIT_ID, habit.id)
        }
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 1,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, HabitReminderActionReceiver::class.java).apply {
            action = ACTION_SKIP_HABIT
            putExtra(EXTRA_HABIT_ID, habit.id)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = buildString {
            append(habit.category.label)
            if (habit.isMeasurable) {
                append(" · Goal: ${habit.targetCount}")
                if (habit.unitLabel.isNotBlank()) append(" ${habit.unitLabel.trim()}")
            } else {
                append(" · Daily check-in")
            }
            if (habit.notes.isNotBlank()) {
                append("\n")
                append(habit.notes.take(80))
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_HABITS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(habit.title)
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Mark Done", completePendingIntent)
            .addAction(0, "Rest Day", skipPendingIntent)

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun cancelHabitNotification(habitId: String) {
        NotificationManagerCompat.from(context).cancel(habitNotificationId(habitId))
    }

    private fun habitNotificationId(habitId: String): Int = ("habit_$habitId").hashCode()
}
