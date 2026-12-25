package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.TaskPriority
import com.example.util.DateTimeUtil
import com.example.util.LocalDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardQuickAddBar(
    today: LocalDay,
    quickTitle: String,
    quickDate: LocalDay,
    quickPriority: TaskPriority,
    quickStartMinute: Int?,
    quickAlarmEnabled: Boolean,
    quickAlarmMinute: Int?,
    quickSaveAsFixed: Boolean,
    onTitleChange: (String) -> Unit,
    onDateChange: (LocalDay) -> Unit,
    onPriorityChange: (TaskPriority) -> Unit,
    onStartMinuteChange: (Int?) -> Unit,
    onAlarmChange: (Boolean, Int?) -> Unit,
    onSaveAsFixedChange: (Boolean) -> Unit,
    activitySuggestions: List<ActivitySuggestionItem>,
    onSubmit: () -> Unit,
    onSelectSuggestion: (ActivitySuggestionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAlarmPicker by remember { mutableStateOf(false) }
    var inputFocused by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (quickStartMinute != null) {
                onAlarmChange(true, quickStartMinute)
            } else {
                showAlarmPicker = true
            }
        }
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtil.localDayToDatePickerMillis(quickDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let {
                            onDateChange(DateTimeUtil.datePickerMillisToLocalDay(it))
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = dateState) }
    }

    if (showTimePicker) {
        val defaultMin = quickStartMinute ?: ((DateTimeUtil.currentMinuteOfDay() + 30).coerceAtMost(23 * 60))
        val state = rememberTimePickerState(initialHour = defaultMin / 60, initialMinute = defaultMin % 60)
        TimePickerDialogSurface(
            title = "Task time",
            confirmLabel = "Set",
            onDismiss = { showTimePicker = false },
            onConfirm = {
                val picked = state.hour * 60 + state.minute
                onStartMinuteChange(picked)
                if (quickAlarmEnabled && quickAlarmMinute == null) {
                    onAlarmChange(true, picked)
                }
                showTimePicker = false
            }
        ) { TimePicker(state = state) }
    }

    if (showAlarmPicker) {
        val defaultMin = quickAlarmMinute ?: quickStartMinute ?: ((DateTimeUtil.currentMinuteOfDay() + 15).coerceAtMost(23 * 60 + 59))
        val state = rememberTimePickerState(initialHour = defaultMin / 60, initialMinute = defaultMin % 60)
        TimePickerDialogSurface(
            title = "Alarm time",
            confirmLabel = "Set",
            onDismiss = { showAlarmPicker = false },
            onConfirm = {
                onAlarmChange(true, state.hour * 60 + state.minute)
                showAlarmPicker = false
            }
        ) { TimePicker(state = state) }
    }

    val query = quickTitle.trim()
    val matchingSuggestions = remember(query, activitySuggestions) {
        if (query.isEmpty()) activitySuggestions.take(5)
        else activitySuggestions.filter { it.title.contains(query, ignoreCase = true) }.take(6)
    }
    val exactExists = remember(query, activitySuggestions) {
        query.isNotEmpty() && activitySuggestions.any { it.title.equals(query, ignoreCase = true) }
    }
    val showDropdown = (query.isNotEmpty() || inputFocused) &&
        (matchingSuggestions.isNotEmpty() || (query.isNotEmpty() && !exactExists))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickTitle,
                onValueChange = onTitleChange,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                placeholder = {
                    Text(
                        if (quickDate == today) "Add a task or search past ones..."
                        else "Add for ${DateTimeUtil.formatShortDate(quickDate)}..."
                    )
                },
                trailingIcon = if (quickTitle.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTitleChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { inputFocused = it.isFocused }
                    .testTag("quick_add_input")
            )
            FilledIconButton(
                onClick = onSubmit,
                enabled = quickTitle.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("quick_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add task")
            }
        }

        AnimatedVisibility(visible = showDropdown) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    if (query.isNotEmpty() && !exactExists) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSubmit)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("quick_add_new_item_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add \"$query\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (matchingSuggestions.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    matchingSuggestions.forEachIndexed { idx, sug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSuggestion(sug) }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("suggestion_chip_${sug.title}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sug.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(sug.source.label)
                                        if (sug.usageCount > 0) append(" · ${sug.usageCount}x")
                                        sug.typicalStartMinute?.let {
                                            append(" · ")
                                            append(DateTimeUtil.formatTime(it))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = "Add ${sug.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (idx < matchingSuggestions.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Single quiet scrollable row of controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = quickDate != today,
                onClick = { showDatePicker = true },
                leadingIcon = {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                label = { Text(if (quickDate == today) "Today" else DateTimeUtil.formatShortDate(quickDate)) },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = quickDate != today,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("quick_add_date_chip")
            )

            FilterChip(
                selected = quickStartMinute != null,
                onClick = { showTimePicker = true },
                leadingIcon = {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                label = { Text(quickStartMinute?.let { DateTimeUtil.formatTime(it) } ?: "Time") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = quickStartMinute != null,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("quick_add_time_chip")
            )

            if (quickStartMinute != null) {
                TextButton(
                    onClick = { onStartMinuteChange(null) },
                    modifier = Modifier.testTag("quick_add_clear_time")
                ) { Text("Clear") }
            }

            FilterChip(
                selected = quickAlarmEnabled,
                onClick = {
                    if (quickAlarmEnabled) {
                        onAlarmChange(false, null)
                    } else {
                        val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        if (needsPerm) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showAlarmPicker = true
                        }
                    }
                },
                leadingIcon = {
                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                label = {
                    val effectiveMin = quickAlarmMinute ?: quickStartMinute
                    Text(
                        if (quickAlarmEnabled && effectiveMin != null) DateTimeUtil.formatTime(effectiveMin)
                        else "Alarm"
                    )
                },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = quickAlarmEnabled,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("quick_add_alarm_chip")
            )

            FilterChip(
                selected = quickSaveAsFixed,
                onClick = { onSaveAsFixedChange(!quickSaveAsFixed) },
                leadingIcon = {
                    Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                label = { Text("Daily") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = quickSaveAsFixed,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("quick_add_fix_daily_chip")
            )

            listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW).forEach { item ->
                val color = item.accentColor()
                val selected = quickPriority == item
                FilterChip(
                    selected = selected,
                    onClick = { onPriorityChange(item) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                    },
                    label = { Text(item.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = color.copy(alpha = 0.14f),
                        selectedLabelColor = color
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = color.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.testTag("quick_add_priority_${item.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
private fun TimePickerDialogSurface(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 400.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                content()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onConfirm) { Text(confirmLabel) }
                }
            }
        }
    }
}
