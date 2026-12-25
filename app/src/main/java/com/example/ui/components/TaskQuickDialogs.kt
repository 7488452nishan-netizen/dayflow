package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.util.DateTimeUtil

private enum class TimeClockTab { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskTimeDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSaveTime: (startMinute: Int?, endMinute: Int?) -> Unit
) {
    val defaultStart = task.startMinute ?: ((DateTimeUtil.currentMinuteOfDay() + 30).coerceAtMost(23 * 60))
    var startMinute by remember { mutableIntStateOf(task.startMinute ?: defaultStart) }
    var endMinute by remember { mutableStateOf<Int?>(task.endMinute) }
    var activeTab by remember { mutableStateOf(TimeClockTab.START) }
    var presetVersion by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Set Task Time",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                // Start vs End Clock Tab Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == TimeClockTab.START,
                        onClick = { activeTab = TimeClockTab.START },
                        label = { Text("Start: ${DateTimeUtil.formatTime(startMinute)}") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_time_start_tab")
                    )
                    FilterChip(
                        selected = activeTab == TimeClockTab.END,
                        onClick = {
                            if (endMinute == null) {
                                endMinute = (startMinute + 60).coerceAtMost(23 * 60 + 59)
                            }
                            activeTab = TimeClockTab.END
                        },
                        label = {
                            Text(endMinute?.let { "End: ${DateTimeUtil.formatTime(it)}" } ?: "End (opt)")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_time_end_tab")
                    )
                }

                // Direct circular clockwise TimePicker dial
                val initialDialMinute = if (activeTab == TimeClockTab.START) {
                    startMinute
                } else {
                    endMinute ?: (startMinute + 60).coerceAtMost(23 * 60 + 59)
                }

                key(activeTab, presetVersion) {
                    val timePickerState = rememberTimePickerState(
                        initialHour = initialDialMinute / 60,
                        initialMinute = initialDialMinute % 60
                    )
                    LaunchedEffect(timePickerState.hour, timePickerState.minute) {
                        val picked = timePickerState.hour * 60 + timePickerState.minute
                        if (activeTab == TimeClockTab.START) {
                            startMinute = picked
                            if (endMinute != null && endMinute!! <= picked) {
                                endMinute = (picked + 60).coerceAtMost(23 * 60 + 59)
                            }
                            errorMsg = null
                        } else {
                            endMinute = picked
                            errorMsg = if (picked <= startMinute) {
                                "End time must be after start time"
                            } else null
                        }
                    }
                    TimePicker(state = timePickerState)
                }

                // Quick duration chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Duration:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(30 to "30m", 60 to "1h", 90 to "1.5h", 120 to "2h").forEach { (mins, label) ->
                        val targetEnd = (startMinute + mins).coerceAtMost(23 * 60 + 59)
                        FilterChip(
                            selected = endMinute == targetEnd,
                            onClick = {
                                endMinute = targetEnd
                                errorMsg = null
                                if (activeTab == TimeClockTab.END) {
                                    presetVersion++
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (task.startMinute != null) {
                        TextButton(
                            onClick = { onSaveTime(null, null) },
                            modifier = Modifier.testTag("quick_time_clear_button")
                        ) {
                            Text("Clear")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (endMinute != null && endMinute!! <= startMinute) {
                                    errorMsg = "End time must be after start time"
                                } else {
                                    onSaveTime(startMinute, endMinute)
                                }
                            },
                            modifier = Modifier.testTag("quick_time_save_button")
                        ) {
                            Text("Save Time")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskAlarmDialog(
    task: Task,
    defaultReminderMinutes: Int,
    onDismiss: () -> Unit,
    onSaveAlarm: (
        enabled: Boolean,
        reminderType: ReminderType,
        alarmMinute: Int?,
        reminderMinutesBefore: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val fallbackMinute = (DateTimeUtil.currentMinuteOfDay() + 15).coerceAtMost(23 * 60 + 59)

    var enabled by remember { mutableStateOf(true) }
    var reminderType by remember {
        mutableStateOf(if (task.reminderEnabled) task.reminderType else ReminderType.ALARM)
    }
    var leadMinutes by remember {
        mutableIntStateOf(if (task.reminderEnabled) task.reminderMinutesBefore else defaultReminderMinutes)
    }
    var useCustomAlarmTime by remember {
        mutableStateOf(task.startMinute == null || task.alarmMinute != null)
    }
    var customAlarmMinute by remember {
        mutableIntStateOf(
            task.alarmMinute
                ?: task.startMinute
                ?: fallbackMinute
        )
    }
    var presetVersion by remember { mutableIntStateOf(0) }
    var permissionError by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionError = null
            enabled = true
        } else {
            enabled = false
            permissionError = "Notification permission is required to sound alarms."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Task Alarm", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    Switch(
                        checked = enabled,
                        onCheckedChange = { want ->
                            if (!want) {
                                enabled = false
                                permissionError = null
                            } else {
                                val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                if (needsPerm) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    enabled = true
                                    permissionError = null
                                }
                            }
                        },
                        modifier = Modifier.testTag("alarm_dialog_enable_switch")
                    )
                }

                if (permissionError != null) {
                    Text(
                        text = permissionError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (enabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reminderType == ReminderType.ALARM,
                            onClick = { reminderType = ReminderType.ALARM },
                            leadingIcon = {
                                Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Alarm Sound") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_mode_alarm")
                        )
                        FilterChip(
                            selected = reminderType == ReminderType.NOTIFICATION,
                            onClick = { reminderType = ReminderType.NOTIFICATION },
                            leadingIcon = {
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Notification") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("alarm_mode_notification")
                        )
                    }

                    if (task.startMinute != null) {
                        Text(
                            text = "Preset relative to task (${DateTimeUtil.formatTime(task.startMinute)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "At start", 5 to "5m early", 10 to "10m early", 15 to "15m early", 30 to "30m early")
                                .forEach { (mins, label) ->
                                    FilterChip(
                                        selected = !useCustomAlarmTime && leadMinutes == mins,
                                        onClick = {
                                            useCustomAlarmTime = false
                                            leadMinutes = mins
                                            customAlarmMinute = (task.startMinute - mins).coerceAtLeast(0)
                                            presetVersion++
                                        },
                                        label = { Text(label) }
                                    )
                                }
                        }
                    }

                    val initialClockMin = if (useCustomAlarmTime || task.startMinute == null) {
                        customAlarmMinute
                    } else {
                        (task.startMinute - leadMinutes).coerceAtLeast(0)
                    }
                    Text(
                        text = "Alarm clock: ${DateTimeUtil.formatTime(initialClockMin)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    key(presetVersion) {
                        val clockState = rememberTimePickerState(
                            initialHour = initialClockMin / 60,
                            initialMinute = initialClockMin % 60
                        )
                        LaunchedEffect(clockState.hour, clockState.minute) {
                            val picked = clockState.hour * 60 + clockState.minute
                            if (picked != initialClockMin) {
                                customAlarmMinute = picked
                                useCustomAlarmTime = true
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            TimePicker(state = clockState)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val needsPerm = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPerm) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                return@Button
                            }
                            val resolvedCustomMinute = if (useCustomAlarmTime || task.startMinute == null) {
                                customAlarmMinute
                            } else {
                                null
                            }
                            onSaveAlarm(enabled, reminderType, resolvedCustomMinute, leadMinutes)
                        },
                        modifier = Modifier.testTag("alarm_dialog_save_button")
                    ) {
                        Text(if (enabled) "Set Alarm" else "Turn Off")
                    }
                }
            }
        }
    }
}
