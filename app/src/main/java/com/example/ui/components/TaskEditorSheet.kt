package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Repeat
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.ActivitySuggestionSource
import com.example.domain.model.ReminderType
import com.example.domain.model.SyncState
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.domain.model.TaskSuggestion
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    existingTask: Task?,
    initialDate: LocalDay,
    initialTitle: String = "",
    initialStartMinute: Int? = null,
    initialReminderEnabled: Boolean = false,
    defaultReminderMinutes: Int,
    allSuggestions: List<TaskSuggestion>,
    allActivitySuggestions: List<ActivitySuggestionItem> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Task, Boolean) -> Unit,
    onDelete: ((Task) -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultAlarmMin = (DateTimeUtil.currentMinuteOfDay() + 15).coerceAtMost(23 * 60 + 59)

    var title by remember { mutableStateOf(existingTask?.title ?: initialTitle) }
    var description by remember { mutableStateOf(existingTask?.description ?: "") }
    var selectedDate by remember {
        mutableStateOf(
            existingTask?.dateIso?.let { LocalDay.fromIsoString(it) } ?: initialDate
        )
    }
    var startMinute by remember { mutableStateOf(existingTask?.startMinute ?: initialStartMinute) }
    var endMinute by remember { mutableStateOf(existingTask?.endMinute) }
    var priority by remember { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
    var category by remember { mutableStateOf(existingTask?.category ?: TaskCategory.PERSONAL) }
    var reminderEnabled by remember { mutableStateOf(existingTask?.reminderEnabled ?: initialReminderEnabled) }
    var reminderType by remember { mutableStateOf(existingTask?.reminderType ?: ReminderType.ALARM) }
    var reminderMinutesBefore by remember {
        mutableStateOf(existingTask?.reminderMinutesBefore ?: defaultReminderMinutes)
    }
    var useCustomAlarmTime by remember {
        mutableStateOf(
            existingTask?.alarmMinute != null ||
                (existingTask?.reminderEnabled == true && existingTask.startMinute == null) ||
                (initialReminderEnabled && initialStartMinute == null)
        )
    }
    var customAlarmMinute by remember {
        mutableStateOf(existingTask?.alarmMinute ?: existingTask?.startMinute ?: initialStartMinute ?: defaultAlarmMin)
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    var saveAsFixedDaily by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showAlarmTimePicker by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            reminderEnabled = true
        } else {
            reminderEnabled = false
            permissionNotice = "Notification permission is required for task alarms."
        }
    }

    val mergedSuggestions = remember(title, allSuggestions, allActivitySuggestions) {
        val base = allActivitySuggestions.ifEmpty {
            allSuggestions.map { s ->
                ActivitySuggestionItem(
                    title = s.title,
                    category = s.category,
                    priority = s.priority,
                    typicalStartMinute = s.typicalStartMinute,
                    typicalEndMinute = s.typicalStartMinute?.let { start ->
                        s.typicalDurationMinutes?.let { dur -> (start + dur).coerceAtMost(23 * 60 + 59) }
                    },
                    usageCount = s.usageCount,
                    source = ActivitySuggestionSource.HISTORY
                )
            }
        }
        val q = title.trim()
        if (q.isEmpty()) {
            base.take(8)
        } else {
            base.filter {
                it.title.contains(q, ignoreCase = true) && !it.title.equals(q, ignoreCase = true)
            }.take(6)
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
        val initMinOfDay = startMinute ?: ((DateTimeUtil.currentMinuteOfDay() + 30).coerceAtMost(23 * 60))
        val timeState = rememberTimePickerState(
            initialHour = initMinOfDay / 60,
            initialMinute = initMinOfDay % 60
        )
        Dialog(
            onDismissRequest = { showStartTimePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Start Time", style = MaterialTheme.typography.titleLarge)
                    TimePicker(state = timeState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                val picked = timeState.hour * 60 + timeState.minute
                                startMinute = picked
                                if (endMinute != null && endMinute!! <= picked) {
                                    endMinute = (picked + 60).coerceAtMost(23 * 60 + 59)
                                }
                                timeError = null
                                showStartTimePicker = false
                            }
                        ) { Text("Set") }
                    }
                }
            }
        }
    }

    if (showEndTimePicker) {
        val defaultEnd = endMinute ?: ((startMinute ?: (9 * 60)) + 60).coerceAtMost(23 * 60 + 59)
        val timeState = rememberTimePickerState(
            initialHour = defaultEnd / 60,
            initialMinute = defaultEnd % 60
        )
        Dialog(
            onDismissRequest = { showEndTimePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("End Time", style = MaterialTheme.typography.titleLarge)
                    TimePicker(state = timeState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showEndTimePicker = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                val picked = timeState.hour * 60 + timeState.minute
                                if (startMinute != null && picked <= startMinute!!) {
                                    timeError = "End time must be after start time"
                                } else {
                                    endMinute = picked
                                    timeError = null
                                    showEndTimePicker = false
                                }
                            }
                        ) { Text("Set") }
                    }
                }
            }
        }
    }

    if (showAlarmTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = customAlarmMinute / 60,
            initialMinute = customAlarmMinute % 60
        )
        Dialog(
            onDismissRequest = { showAlarmTimePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Alarm Time", style = MaterialTheme.typography.titleLarge)
                    TimePicker(state = timeState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAlarmTimePicker = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                customAlarmMinute = timeState.hour * 60 + timeState.minute
                                useCustomAlarmTime = true
                                showAlarmTimePicker = false
                            }
                        ) { Text("Set") }
                    }
                }
            }
        }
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTask == null) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (existingTask != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(existingTask)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null && it.isNotBlank()) titleError = null
                },
                label = { Text("Task title *") },
                placeholder = { Text("e.g., Team standup, Study physics...") },
                isError = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            AnimatedVisibility(visible = mergedSuggestions.isNotEmpty() && existingTask == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Select from routines & previous tasks",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        mergedSuggestions.forEach { suggestion ->
                            Surface(
                                onClick = {
                                    title = suggestion.title
                                    category = suggestion.category
                                    priority = suggestion.priority
                                    if (startMinute == null && suggestion.typicalStartMinute != null) {
                                        startMinute = suggestion.typicalStartMinute
                                        endMinute = suggestion.typicalEndMinute
                                    }
                                    if (suggestion.reminderEnabled) {
                                        reminderEnabled = true
                                    }
                                    titleError = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.title,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = buildString {
                                                append(suggestion.source.label)
                                                if (suggestion.usageCount > 0) append(" • ${suggestion.usageCount}×")
                                                suggestion.typicalStartMinute?.let {
                                                    append(" • ")
                                                    append(DateTimeUtil.formatTime(it))
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = suggestion.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Date section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date", style = MaterialTheme.typography.labelLarge)
                val today = DateTimeUtil.today()
                val tomorrow = today.plusDays(1)
                val nextWeek = today.plusDays(7)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = selectedDate == tomorrow,
                        onClick = { selectedDate = tomorrow },
                        label = { Text("Tomorrow") }
                    )
                    FilterChip(
                        selected = selectedDate == nextWeek,
                        onClick = { selectedDate = nextWeek },
                        label = { Text("Next Week") }
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("editor_pick_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(DateTimeUtil.formatShortDate(selectedDate))
                    }
                }
            }

            // Schedule Time Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Task Time (optional)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showStartTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_start_time_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(startMinute?.let { DateTimeUtil.formatTime(it) } ?: "Start time")
                    }
                    OutlinedButton(
                        onClick = {
                            if (startMinute == null) {
                                startMinute = (DateTimeUtil.currentMinuteOfDay() + 30).coerceAtMost(23 * 60)
                            }
                            showEndTimePicker = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_end_time_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(endMinute?.let { DateTimeUtil.formatTime(it) } ?: "End time")
                    }
                    if (startMinute != null || endMinute != null) {
                        IconButton(
                            onClick = {
                                startMinute = null
                                endMinute = null
                                timeError = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear scheduled time"
                            )
                        }
                    }
                }
                if (startMinute != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30 to "+30m", 60 to "+1h", 90 to "+1.5h", 120 to "+2h").forEach { (mins, label) ->
                            val targetEnd = (startMinute!! + mins).coerceAtMost(23 * 60 + 59)
                            FilterChip(
                                selected = endMinute == targetEnd,
                                onClick = {
                                    endMinute = targetEnd
                                    timeError = null
                                },
                                label = { Text(label) }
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

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes / description") },
                placeholder = { Text("Add details, links, or checklist notes...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_notes_input")
            )

            // Priority (High, Medium, Low)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW).forEach { item ->
                        val color = item.accentColor()
                        val isSelected = priority == item || (item == TaskPriority.HIGH && priority == TaskPriority.URGENT)
                        FilterChip(
                            selected = isSelected,
                            onClick = { priority = item },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            },
                            label = { Text(item.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.22f),
                                selectedLabelColor = color
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = color.copy(alpha = 0.35f),
                                selectedBorderColor = color
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_priority_${item.name.lowercase()}")
                        )
                    }
                }
            }

            // Category
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            leadingIcon = {
                                Icon(
                                    imageVector = item.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            // Alarm & Reminder Section (works for ANY task, scheduled or unscheduled)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Task Alarm / Reminder",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = when {
                                        !reminderEnabled -> "Tap to set an alarm for this task"
                                        useCustomAlarmTime || startMinute == null ->
                                            "${reminderType.label} at ${DateTimeUtil.formatTime(customAlarmMinute)}"
                                        else -> {
                                            val trig = (startMinute!! - reminderMinutesBefore).coerceAtLeast(0)
                                            "${reminderType.label} at ${DateTimeUtil.formatTime(trig)}"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (!wantEnabled) {
                                    reminderEnabled = false
                                    permissionNotice = null
                                } else {
                                    if (startMinute == null) {
                                        useCustomAlarmTime = true
                                    }
                                    val needsNotifPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsNotifPerm) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        reminderEnabled = true
                                        permissionNotice = null
                                    }
                                }
                            },
                            modifier = Modifier.testTag("task_reminder_switch")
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = reminderType == ReminderType.NOTIFICATION,
                                    onClick = { reminderType = ReminderType.NOTIFICATION },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Notification") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (startMinute != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "At start", 5 to "5m early", 10 to "10m early", 15 to "15m early", 30 to "30m early")
                                        .forEach { (mins, label) ->
                                            FilterChip(
                                                selected = !useCustomAlarmTime && reminderMinutesBefore == mins,
                                                onClick = {
                                                    useCustomAlarmTime = false
                                                    reminderMinutesBefore = mins
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                }
                            }

                            OutlinedButton(
                                onClick = { showAlarmTimePicker = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_alarm_time_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (useCustomAlarmTime || startMinute == null) {
                                        "Alarm time: ${DateTimeUtil.formatTime(customAlarmMinute)}"
                                    } else {
                                        "Set custom alarm time..."
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (existingTask == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsFixedDaily = !saveAsFixedDaily }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Fix as Daily Task",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Auto-add this task every day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = saveAsFixedDaily,
                            onCheckedChange = { saveAsFixedDaily = it },
                            modifier = Modifier.testTag("editor_save_as_fixed_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        if (trimmedTitle.isEmpty()) {
                            titleError = "Please enter a task title"
                            return@Button
                        }
                        if (startMinute != null && endMinute != null && endMinute!! <= startMinute!!) {
                            timeError = "End time must be after start time"
                            return@Button
                        }
                        val resolvedAlarmMinute = if (reminderEnabled && (useCustomAlarmTime || startMinute == null)) {
                            customAlarmMinute
                        } else {
                            null
                        }
                        val now = System.currentTimeMillis()
                        val saved = Task(
                            id = existingTask?.id ?: UUID.randomUUID().toString(),
                            title = trimmedTitle,
                            description = description.trim(),
                            dateIso = selectedDate.toIsoString(),
                            startMinute = startMinute,
                            endMinute = endMinute,
                            priority = priority,
                            category = category,
                            status = existingTask?.status ?: TaskStatus.PENDING,
                            reminderEnabled = reminderEnabled,
                            reminderMinutesBefore = reminderMinutesBefore,
                            reminderType = reminderType,
                            alarmMinute = resolvedAlarmMinute,
                            postponedCount = existingTask?.postponedCount ?: 0,
                            userId = existingTask?.userId ?: "local_user",
                            calendarEventId = existingTask?.calendarEventId,
                            syncState = existingTask?.syncState ?: SyncState.LOCAL_ONLY,
                            createdAtMillis = existingTask?.createdAtMillis ?: now,
                            updatedAtMillis = now,
                            completedAtMillis = existingTask?.completedAtMillis
                        )
                        onSave(saved, saveAsFixedDaily)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_task_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (existingTask == null) "Create Task" else "Save Changes")
                }
            }
        }
    }
}
