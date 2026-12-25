package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.domain.model.ReminderType
import com.example.domain.model.SyncState
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarEventSheet(
    existingTask: Task?,
    initialDate: LocalDay,
    initialReminderEnabled: Boolean = false,
    defaultReminderMinutes: Int = 10,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: ((Task) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { DateTimeUtil.today() }
    val defaultStart = remember {
        val nextHalfHour = ((DateTimeUtil.currentMinuteOfDay() + 30) / 30) * 30
        nextHalfHour.coerceIn(0, 23 * 60)
    }

    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var notes by remember(existingTask) { mutableStateOf(existingTask?.description.orEmpty()) }
    var selectedDate by remember(existingTask, initialDate) {
        mutableStateOf(existingTask?.dateIso?.let { LocalDay.fromIsoString(it) } ?: initialDate)
    }
    var isAllDay by remember(existingTask, initialReminderEnabled) {
        mutableStateOf(
            when {
                existingTask != null -> existingTask.startMinute == null
                else -> false
            }
        )
    }
    var startMinute by remember(existingTask) {
        mutableIntStateOf(existingTask?.startMinute ?: defaultStart)
    }
    var endMinute by remember(existingTask) {
        mutableStateOf(
            existingTask?.endMinute
                ?: if (existingTask == null) (defaultStart + 60).coerceAtMost(23 * 60 + 59) else null
        )
    }
    var category by remember(existingTask) {
        mutableStateOf(existingTask?.category ?: TaskCategory.PERSONAL)
    }
    var reminderEnabled by remember(existingTask, initialReminderEnabled) {
        mutableStateOf(existingTask?.reminderEnabled ?: initialReminderEnabled)
    }
    var reminderType by remember(existingTask) {
        mutableStateOf(existingTask?.reminderType ?: ReminderType.ALARM)
    }
    var reminderMinutesBefore by remember(existingTask, defaultReminderMinutes) {
        mutableIntStateOf(existingTask?.reminderMinutesBefore ?: defaultReminderMinutes)
    }
    var useCustomReminderTime by remember(existingTask) {
        mutableStateOf(
            existingTask?.alarmMinute != null ||
                (existingTask != null && existingTask.reminderEnabled && existingTask.startMinute == null)
        )
    }
    var customReminderMinute by remember(existingTask) {
        mutableIntStateOf(
            existingTask?.alarmMinute
                ?: existingTask?.startMinute
                ?: defaultStart
        )
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            reminderEnabled = true
        } else {
            reminderEnabled = false
            permissionNotice = "Allow notifications so DayFlow can alert you on time."
        }
    }

    fun requestReminderEnable(enabled: Boolean) {
        if (!enabled) {
            reminderEnabled = false
            permissionNotice = null
            return
        }
        val needsRuntimePerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsRuntimePerm) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionNotice = null
            reminderEnabled = true
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtil.localDayToDatePickerMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            selectedDate = DateTimeUtil.datePickerMillisToLocalDay(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showStartTimePicker) {
        EventTimePickerDialog(
            title = "Start time",
            initialMinuteOfDay = startMinute,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { picked ->
                startMinute = picked
                val currentEnd = endMinute
                if (currentEnd != null && currentEnd <= picked) {
                    endMinute = (picked + 60).coerceAtMost(23 * 60 + 59)
                }
                if (!useCustomReminderTime) {
                    customReminderMinute = picked
                }
                timeError = null
                showStartTimePicker = false
            }
        )
    }

    if (showEndTimePicker) {
        EventTimePickerDialog(
            title = "End time",
            initialMinuteOfDay = endMinute ?: (startMinute + 60).coerceAtMost(23 * 60 + 59),
            onDismiss = { showEndTimePicker = false },
            onConfirm = { picked ->
                if (picked <= startMinute) {
                    timeError = "End time must be after start time"
                } else {
                    endMinute = picked
                    timeError = null
                }
                showEndTimePicker = false
            }
        )
    }

    if (showReminderTimePicker) {
        val initialMin = if (useCustomReminderTime || isAllDay) {
            customReminderMinute
        } else {
            (startMinute - reminderMinutesBefore).coerceAtLeast(0)
        }
        EventTimePickerDialog(
            title = "Reminder time",
            initialMinuteOfDay = initialMin,
            onDismiss = { showReminderTimePicker = false },
            onConfirm = { picked ->
                customReminderMinute = picked
                useCustomReminderTime = true
                showReminderTimePicker = false
            }
        )
    }

    val effectiveReminderMinute = remember(isAllDay, useCustomReminderTime, customReminderMinute, startMinute, reminderMinutesBefore) {
        if (isAllDay || useCustomReminderTime) {
            customReminderMinute
        } else {
            (startMinute - reminderMinutesBefore).coerceAtLeast(0)
        }
    }

    val reminderSummaryText = remember(reminderType, selectedDate, effectiveReminderMinute) {
        val verb = if (reminderType == ReminderType.ALARM) "Alarm rings" else "Notification sends"
        "$verb ${DateTimeUtil.formatShortWeekday(selectedDate)}, ${DateTimeUtil.formatShortDate(selectedDate)} at ${DateTimeUtil.formatTime(effectiveReminderMinute)}"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            existingTask != null -> "Edit Event"
                            initialReminderEnabled -> "New Reminder"
                            else -> "Add Event"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = DateTimeUtil.formatFullDate(selectedDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("calendar_event_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close"
                    )
                }
            }

            // Event title
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = null
                },
                label = { Text("Event title") },
                placeholder = { Text("Meeting, appointment, birthday, call...") },
                singleLine = true,
                isError = titleError != null,
                supportingText = titleError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_event_title_input")
            )

            // Notes / Location
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Location or notes (optional)") },
                placeholder = { Text("Add an address, link, or extra detail...") },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_event_notes_input")
            )

            // Date & quick shortcuts
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("calendar_event_date_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "Pick date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = DateTimeUtil.formatFullDateWithYear(selectedDate),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("Today") },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedDate == today,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("calendar_event_today_chip")
                    )
                    FilterChip(
                        selected = selectedDate == today.plusDays(1),
                        onClick = { selectedDate = today.plusDays(1) },
                        label = { Text("Tomorrow") },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedDate == today.plusDays(1),
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("calendar_event_tomorrow_chip")
                    )
                }
            }

            // Time card (All day + Start / End pickers)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isAllDay = !isAllDay },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "All-day event",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = isAllDay,
                            onCheckedChange = { isAllDay = it },
                            modifier = Modifier.testTag("calendar_event_all_day_switch")
                        )
                    }

                    AnimatedVisibility(visible = !isAllDay) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showStartTimePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calendar_event_start_time_chip")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "Start",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = DateTimeUtil.formatTime(startMinute),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showEndTimePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calendar_event_end_time_chip")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "End",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = endMinute?.let { DateTimeUtil.formatTime(it) } ?: "Optional",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                            if (timeError != null) {
                                Text(
                                    text = timeError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Prominent Reminder Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (reminderEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { requestReminderEnable(!reminderEnabled) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Set reminder",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (reminderEnabled) reminderSummaryText else "Get notified or woken by an alarm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { requestReminderEnable(it) },
                            modifier = Modifier.testTag("calendar_event_reminder_switch")
                        )
                    }

                    if (permissionNotice != null) {
                        Text(
                            text = permissionNotice!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    AnimatedVisibility(visible = reminderEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Alarm vs Notification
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
                                    label = { Text("Alarm") },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = reminderType == ReminderType.ALARM,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calendar_event_type_alarm")
                                )
                                FilterChip(
                                    selected = reminderType == ReminderType.NOTIFICATION,
                                    onClick = { reminderType = ReminderType.NOTIFICATION },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Notification") },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = reminderType == ReminderType.NOTIFICATION,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("calendar_event_type_notification")
                                )
                            }

                            // Lead-time chips when timed
                            if (!isAllDay) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        0 to "At time",
                                        5 to "5m before",
                                        10 to "10m before",
                                        30 to "30m before",
                                        60 to "1h before"
                                    ).forEach { (mins, label) ->
                                        val isSelected = !useCustomReminderTime && reminderMinutesBefore == mins
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                useCustomReminderTime = false
                                                reminderMinutesBefore = mins
                                            },
                                            label = { Text(label) },
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isSelected,
                                                borderColor = MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.testTag("calendar_event_lead_$mins")
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showReminderTimePicker = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calendar_event_custom_time_button")
                            ) {
                                Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isAllDay || useCustomReminderTime) {
                                        "Custom reminder: ${DateTimeUtil.formatTime(customReminderMinute)}"
                                    } else {
                                        "Pick custom time..."
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Category chips (subtle)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { cat ->
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("calendar_event_cat_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (existingTask != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existingTask)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("calendar_event_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isEmpty()) {
                            titleError = "Please enter an event title"
                            return@Button
                        }
                        val resolvedStart = if (isAllDay) null else startMinute
                        val resolvedEnd = if (isAllDay) null else endMinute
                        if (resolvedStart != null && resolvedEnd != null && resolvedEnd <= resolvedStart) {
                            timeError = "End time must be after start time"
                            return@Button
                        }
                        val resolvedAlarmMin = if (reminderEnabled && (isAllDay || useCustomReminderTime)) {
                            customReminderMinute
                        } else {
                            null
                        }
                        val now = System.currentTimeMillis()
                        val saved = Task(
                            id = existingTask?.id ?: UUID.randomUUID().toString(),
                            title = cleanTitle,
                            description = notes.trim(),
                            dateIso = selectedDate.toIsoString(),
                            startMinute = resolvedStart,
                            endMinute = resolvedEnd,
                            priority = existingTask?.priority ?: if (reminderEnabled) TaskPriority.HIGH else TaskPriority.MEDIUM,
                            category = category,
                            status = existingTask?.status ?: TaskStatus.PENDING,
                            reminderEnabled = reminderEnabled,
                            reminderMinutesBefore = reminderMinutesBefore,
                            reminderType = reminderType,
                            alarmMinute = resolvedAlarmMin,
                            postponedCount = existingTask?.postponedCount ?: 0,
                            userId = existingTask?.userId ?: "local_user",
                            calendarEventId = existingTask?.calendarEventId,
                            syncState = existingTask?.syncState ?: SyncState.LOCAL_ONLY,
                            createdAtMillis = existingTask?.createdAtMillis ?: now,
                            updatedAtMillis = now,
                            completedAtMillis = existingTask?.completedAtMillis
                        )
                        onSave(saved)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("calendar_event_save_button")
                ) {
                    Text(
                        when {
                            existingTask != null -> "Save Changes"
                            initialReminderEnabled -> "Save Reminder"
                            else -> "Save Event"
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventTimePickerDialog(
    title: String,
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val clamped = initialMinuteOfDay.coerceIn(0, 23 * 60 + 59)
    val timeState = rememberTimePickerState(
        initialHour = clamped / 60,
        initialMinute = clamped % 60
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                TimePicker(state = timeState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = { onConfirm(timeState.hour * 60 + timeState.minute) }
                    ) { Text("Set Time") }
                }
            }
        }
    }
}
