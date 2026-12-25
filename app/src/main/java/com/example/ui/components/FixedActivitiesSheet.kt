package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.ActivitySuggestionSource
import com.example.domain.model.FixedActivity
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.util.DateTimeUtil
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FixedActivitiesSheet(
    fixedActivities: List<FixedActivity>,
    allSuggestions: List<ActivitySuggestionItem>,
    autoAddEnabled: Boolean,
    onToggleAutoAdd: (Boolean) -> Unit,
    onSaveActivity: (FixedActivity) -> Unit,
    onPinSuggestion: (ActivitySuggestionItem) -> Unit,
    onToggleEnabled: (FixedActivity) -> Unit,
    onDeleteActivity: (FixedActivity) -> Unit,
    onApplyAllToToday: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newTitle by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(TaskCategory.PERSONAL) }
    var newPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var newStartMinute by remember { mutableStateOf<Int?>(null) }
    var newAlarmEnabled by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }

    val existingTitlesLower = remember(fixedActivities) {
        fixedActivities.map { it.title.trim().lowercase() }.toSet()
    }
    val recommendedToFix = remember(allSuggestions, existingTitlesLower) {
        allSuggestions
            .filter { it.title.trim().lowercase() !in existingTitlesLower }
            .sortedWith(
                compareBy<ActivitySuggestionItem> { it.source != ActivitySuggestionSource.HISTORY }
                    .thenByDescending { it.usageCount }
                    .thenBy { it.title.lowercase() }
            )
            .take(10)
    }

    if (showTimePicker) {
        val defaultMin = newStartMinute ?: (8 * 60)
        val pickerState = rememberTimePickerState(
            initialHour = defaultMin / 60,
            initialMinute = defaultMin % 60
        )
        Dialog(
            onDismissRequest = { showTimePicker = false },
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
                    Text("Default Daily Time", style = MaterialTheme.typography.titleLarge)
                    TimePicker(state = pickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (newStartMinute != null) {
                            TextButton(onClick = {
                                newStartMinute = null
                                showTimePicker = false
                            }) { Text("Clear") }
                        }
                        TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                        TextButton(onClick = {
                            newStartMinute = pickerState.hour * 60 + pickerState.minute
                            showTimePicker = false
                        }) { Text("Set") }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Fixed Daily Tasks",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Automatically added every day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Auto-add toggle
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-add every day",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Adds active fixed tasks to today automatically when DayFlow opens",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoAddEnabled,
                            onCheckedChange = onToggleAutoAdd,
                            modifier = Modifier.testTag("fixed_auto_add_switch")
                        )
                    }
                }
            }

            // Add custom fixed task form
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add New Fixed Daily Task",
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = {
                                newTitle = it
                                titleError = null
                            },
                            placeholder = { Text("e.g., Morning Walk, Class, Read 20 Pages...") },
                            isError = titleError != null,
                            supportingText = titleError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fixed_activity_title_input")
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = newStartMinute != null,
                                onClick = { showTimePicker = true },
                                leadingIcon = {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(newStartMinute?.let { DateTimeUtil.formatTime(it) } ?: "Set Time") }
                            )
                            FilterChip(
                                selected = newAlarmEnabled,
                                onClick = { newAlarmEnabled = !newAlarmEnabled },
                                leadingIcon = {
                                    Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(if (newAlarmEnabled) "Alarm On" else "No Alarm") }
                            )
                            listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW).forEach { prio ->
                                FilterChip(
                                    selected = newPriority == prio,
                                    onClick = { newPriority = prio },
                                    label = { Text(prio.label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TaskCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = newCategory == cat,
                                    onClick = { newCategory = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val clean = newTitle.trim()
                                if (clean.isEmpty()) {
                                    titleError = "Please enter a task name"
                                } else {
                                    val now = System.currentTimeMillis()
                                    onSaveActivity(
                                        FixedActivity(
                                            id = UUID.randomUUID().toString(),
                                            title = clean,
                                            category = newCategory,
                                            priority = newPriority,
                                            defaultStartMinute = newStartMinute,
                                            defaultEndMinute = newStartMinute?.let { (it + 30).coerceAtMost(23 * 60 + 59) },
                                            reminderEnabled = newAlarmEnabled,
                                            isEnabled = true,
                                            sortOrder = fixedActivities.size,
                                            createdAtMillis = now,
                                            updatedAtMillis = now
                                        )
                                    )
                                    newTitle = ""
                                    newStartMinute = null
                                    newAlarmEnabled = false
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fixed_activity_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save as Fixed Daily Task")
                        }
                    }
                }
            }

            // Current Fixed Daily Activities list
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Fixed Tasks (${fixedActivities.count { it.isEnabled }} active)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (fixedActivities.any { it.isEnabled }) {
                        FilledTonalButton(
                            onClick = onApplyAllToToday,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("fixed_apply_today_button")
                        ) {
                            Icon(Icons.Filled.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add to Today")
                        }
                    }
                }
            }

            if (fixedActivities.isEmpty()) {
                item {
                    Text(
                        text = "No fixed tasks yet. Add one above or pick from the suggestions below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(fixedActivities, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (item.isEnabled) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = buildString {
                                        append(item.category.label)
                                        append(" • ")
                                        append(item.priority.label)
                                        item.defaultStartMinute?.let {
                                            append(" • ")
                                            append(DateTimeUtil.formatTime(it))
                                        }
                                        if (item.reminderEnabled) append(" • Alarm")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = item.isEnabled,
                                onCheckedChange = { onToggleEnabled(item) },
                                modifier = Modifier.testTag("fixed_toggle_${item.id}")
                            )
                            IconButton(
                                onClick = { onDeleteActivity(item) },
                                modifier = Modifier.testTag("fixed_delete_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete fixed task",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Recommended based on previous tasks + curated daily routines
            if (recommendedToFix.isNotEmpty()) {
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Suggested Based on Previous Tasks",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                items(recommendedToFix, key = { "sug_${it.title}" }) { sug ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sug.title,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = buildString {
                                        if (sug.source == ActivitySuggestionSource.HISTORY && sug.usageCount > 0) {
                                            append("Done ${sug.usageCount}× before")
                                        } else {
                                            append("Daily template")
                                        }
                                        append(" • ")
                                        append(sug.category.label)
                                        sug.typicalStartMinute?.let {
                                            append(" • ")
                                            append(DateTimeUtil.formatTime(it))
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onPinSuggestion(sug) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pin_suggestion_${sug.title}")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fix Daily")
                            }
                        }
                    }
                }
            }
        }
    }
}
