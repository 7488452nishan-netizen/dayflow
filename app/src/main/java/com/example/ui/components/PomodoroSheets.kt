package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.PomodoroSettings
import com.example.domain.model.Task
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateTimeUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroSettingsSheet(
    currentSettings: PomodoroSettings,
    onDismiss: () -> Unit,
    onSave: (PomodoroSettings) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var focusMinutes by remember(currentSettings) { mutableIntStateOf(currentSettings.focusMinutes) }
    var shortBreakMinutes by remember(currentSettings) { mutableIntStateOf(currentSettings.shortBreakMinutes) }
    var longBreakMinutes by remember(currentSettings) { mutableIntStateOf(currentSettings.longBreakMinutes) }
    var sessionsBeforeLong by remember(currentSettings) { mutableIntStateOf(currentSettings.sessionsBeforeLongBreak) }
    var dailyGoal by remember(currentSettings) { mutableIntStateOf(currentSettings.dailyGoalSessions) }
    var autoStartBreaks by remember(currentSettings) { mutableStateOf(currentSettings.autoStartBreaks) }
    var autoStartFocus by remember(currentSettings) { mutableStateOf(currentSettings.autoStartFocus) }
    var soundEnabled by remember(currentSettings) { mutableStateOf(currentSettings.soundEnabled) }
    var vibrateEnabled by remember(currentSettings) { mutableStateOf(currentSettings.vibrateEnabled) }
    var keepScreenOn by remember(currentSettings) { mutableStateOf(currentSettings.keepScreenOn) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                Column {
                    Text(
                        text = "Timer Intervals",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Customize work, breaks, and alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close settings")
                }
            }

            // Focus duration
            IntervalStepperCard(
                title = "Focus duration",
                valueLabel = "$focusMinutes min",
                value = focusMinutes,
                range = 5..90,
                step = 5,
                presets = listOf(15, 25, 45, 50),
                presetSuffix = "m",
                testTagPrefix = "pomo_focus",
                onValueChange = { focusMinutes = it }
            )

            // Short break
            IntervalStepperCard(
                title = "Short break",
                valueLabel = "$shortBreakMinutes min",
                value = shortBreakMinutes,
                range = 1..30,
                step = 1,
                presets = listOf(3, 5, 10, 15),
                presetSuffix = "m",
                testTagPrefix = "pomo_short",
                onValueChange = { shortBreakMinutes = it }
            )

            // Long break
            IntervalStepperCard(
                title = "Long break",
                valueLabel = "$longBreakMinutes min",
                value = longBreakMinutes,
                range = 5..60,
                step = 5,
                presets = listOf(10, 15, 20, 30),
                presetSuffix = "m",
                testTagPrefix = "pomo_long",
                onValueChange = { longBreakMinutes = it }
            )

            // Cycle & Goal
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    CompactStepperRow(
                        label = "Focus sessions before long break",
                        valueLabel = "$sessionsBeforeLong",
                        onMinus = { sessionsBeforeLong = (sessionsBeforeLong - 1).coerceAtLeast(2) },
                        onPlus = { sessionsBeforeLong = (sessionsBeforeLong + 1).coerceAtMost(8) },
                        testTagPrefix = "pomo_cycle"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    CompactStepperRow(
                        label = "Daily focus goal (sessions)",
                        valueLabel = "$dailyGoal",
                        onMinus = { dailyGoal = (dailyGoal - 1).coerceAtLeast(1) },
                        onPlus = { dailyGoal = (dailyGoal + 1).coerceAtMost(12) },
                        testTagPrefix = "pomo_goal"
                    )
                }
            }

            // Automation & alert switches
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    ToggleSettingRow(
                        title = "Auto-start breaks",
                        subtitle = "Begin break immediately after focus ends",
                        checked = autoStartBreaks,
                        testTag = "pomo_auto_breaks_switch",
                        onCheckedChange = { autoStartBreaks = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleSettingRow(
                        title = "Auto-start next focus",
                        subtitle = "Start focusing again when a break ends",
                        checked = autoStartFocus,
                        testTag = "pomo_auto_focus_switch",
                        onCheckedChange = { autoStartFocus = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleSettingRow(
                        title = "Completion sound",
                        subtitle = "Play notification chime when timer ends",
                        checked = soundEnabled,
                        testTag = "pomo_sound_switch",
                        onCheckedChange = { soundEnabled = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleSettingRow(
                        title = "Vibration",
                        subtitle = "Pulse gently when a session finishes",
                        checked = vibrateEnabled,
                        testTag = "pomo_vibrate_switch",
                        onCheckedChange = { vibrateEnabled = it }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleSettingRow(
                        title = "Keep screen awake",
                        subtitle = "Prevent screen sleep while timer is running",
                        checked = keepScreenOn,
                        testTag = "pomo_keep_awake_switch",
                        onCheckedChange = { keepScreenOn = it }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                        onSave(
                            PomodoroSettings(
                                focusMinutes = focusMinutes,
                                shortBreakMinutes = shortBreakMinutes,
                                longBreakMinutes = longBreakMinutes,
                                sessionsBeforeLongBreak = sessionsBeforeLong,
                                dailyGoalSessions = dailyGoal,
                                autoStartBreaks = autoStartBreaks,
                                autoStartFocus = autoStartFocus,
                                soundEnabled = soundEnabled,
                                vibrateEnabled = vibrateEnabled,
                                keepScreenOn = keepScreenOn
                            )
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("pomo_save_settings_button")
                ) {
                    Text("Save Intervals")
                }
            }
        }
    }
}

@Composable
private fun IntervalStepperCard(
    title: String,
    valueLabel: String,
    value: Int,
    range: IntRange,
    step: Int,
    presets: List<Int>,
    presetSuffix: String,
    testTagPrefix: String,
    onValueChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onValueChange((value - step).coerceIn(range)) },
                        enabled = value > range.first,
                        modifier = Modifier.testTag("${testTagPrefix}_minus")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease $title")
                    }
                    Text(
                        text = valueLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onValueChange((value + step).coerceIn(range)) },
                        enabled = value < range.last,
                        modifier = Modifier.testTag("${testTagPrefix}_plus")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase $title")
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { p ->
                    val selected = value == p
                    FilterChip(
                        selected = selected,
                        onClick = { onValueChange(p) },
                        label = { Text("$p$presetSuffix") },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStepperRow(
    label: String,
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier.testTag("${testTagPrefix}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease")
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            IconButton(
                onClick = onPlus,
                modifier = Modifier.testTag("${testTagPrefix}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Increase")
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroTaskPickerSheet(
    tasks: List<Task>,
    selectedTaskId: String?,
    onDismiss: () -> Unit,
    onSelectTask: (Task?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayIso = remember { DateTimeUtil.today().toIsoString() }
    val sortedTasks = remember(tasks) {
        tasks.sortedWith(
            compareByDescending<Task> { it.dateIso == todayIso }
                .thenBy { it.dateIso }
                .thenBy { it.startMinute ?: Int.MAX_VALUE }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Link a Task",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Track which task you are focusing on",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedTaskId != null) {
                    IconButton(
                        onClick = {
                            onSelectTask(null)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("pomo_unlink_task_button")
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = "Unlink task")
                    }
                }
            }

            if (sortedTasks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No pending tasks yet. You can still run a free focus session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortedTasks, key = { it.id }) { task ->
                        val isSelected = task.id == selectedTaskId
                        Surface(
                            onClick = {
                                onSelectTask(task)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pomo_pick_task_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val timeRange = DateTimeUtil.formatTimeRange(task.startMinute, task.endMinute)
                                    Text(
                                        text = buildString {
                                            append(if (task.dateIso == todayIso) "Today" else task.dateIso)
                                            append(" · ")
                                            append(task.category.label)
                                            if (timeRange != null) append(" · $timeRange")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected task",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
