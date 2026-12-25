package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitCategory
import com.example.domain.model.HabitDayCell
import com.example.domain.model.HabitDayState
import com.example.domain.model.HabitWithStats
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPending
import com.example.util.DateTimeUtil
import java.util.UUID
import kotlin.math.roundToInt

fun habitCategoryIcon(category: HabitCategory): ImageVector = when (category) {
    HabitCategory.HEALTH -> Icons.Filled.Favorite
    HabitCategory.STUDY -> Icons.Filled.MenuBook
    HabitCategory.WORK -> Icons.Filled.Work
    HabitCategory.PERSONAL -> Icons.Filled.Person
    HabitCategory.MINDFULNESS -> Icons.Filled.SelfImprovement
    HabitCategory.OTHER -> Icons.Filled.Label
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitEditorSheet(
    existingHabit: Habit?,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: (Habit) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingHabit) { mutableStateOf(existingHabit?.title ?: "") }
    var notes by remember(existingHabit) { mutableStateOf(existingHabit?.notes ?: "") }
    var category by remember(existingHabit) { mutableStateOf(existingHabit?.category ?: HabitCategory.HEALTH) }
    var isMeasurable by remember(existingHabit) { mutableStateOf((existingHabit?.targetCount ?: 1) > 1) }
    var targetCount by remember(existingHabit) { mutableIntStateOf((existingHabit?.targetCount ?: 1).coerceAtLeast(2)) }
    var unitLabel by remember(existingHabit) { mutableStateOf(existingHabit?.unitLabel ?: "") }
    var reminderEnabled by remember(existingHabit) { mutableStateOf(existingHabit?.reminderEnabled ?: false) }
    var reminderMinute by remember(existingHabit) { mutableIntStateOf(existingHabit?.reminderMinute ?: 8 * 60) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) reminderEnabled = true
    }

    if (showDeleteConfirm && existingHabit != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete habit?") },
            text = { Text("This removes \"${existingHabit.title}\" and its full streak history.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingHabit)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("habit_delete_confirm_button")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = (reminderMinute / 60).coerceIn(0, 23),
            initialMinute = (reminderMinute % 60).coerceIn(0, 59),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder time") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reminderMinute = pickerState.hour * 60 + pickerState.minute
                        showTimePicker = false
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingHabit == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existingHabit != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("habit_editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete habit",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (it.isNotBlank()) titleError = false
                },
                label = { Text("Habit name") },
                placeholder = { Text("e.g., Drink water, Read 20 pages, Walk") },
                singleLine = true,
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Please enter a habit name") }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Cue or notes (optional)") },
                placeholder = { Text("e.g., Right after morning coffee") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_notes_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(
                                    imageVector = habitCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("habit_cat_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // Goal type selector
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tracking style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !isMeasurable,
                            onClick = { isMeasurable = false },
                            label = { Text("Simple Check-in") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_type_simple")
                        )
                        FilterChip(
                            selected = isMeasurable,
                            onClick = { isMeasurable = true },
                            label = { Text("Daily Target") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("habit_type_target")
                        )
                    }

                    if (isMeasurable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = { targetCount = (targetCount - 1).coerceAtLeast(2) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("habit_target_minus")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease target")
                                    }
                                }
                                Text(
                                    text = targetCount.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                Surface(
                                    onClick = { targetCount = (targetCount + 1).coerceAtMost(999) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("habit_target_plus")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase target")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = unitLabel,
                                onValueChange = { unitLabel = it.take(20) },
                                label = { Text("Unit") },
                                placeholder = { Text("cups, pages") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("habit_unit_input")
                            )
                        }
                    }
                }
            }

            // Daily reminder toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Daily reminder",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (reminderEnabled) "Every day at ${DateTimeUtil.formatTime(reminderMinute)}" else "Off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        reminderEnabled = true
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    reminderEnabled = enable
                                }
                            },
                            modifier = Modifier.testTag("habit_reminder_switch")
                        )
                    }
                    if (reminderEnabled) {
                        OutlinedButton(
                            onClick = { showTimePicker = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("habit_reminder_time_button")
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Change time (${DateTimeUtil.formatTime(reminderMinute)})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isEmpty()) {
                        titleError = true
                        return@Button
                    }
                    val saved = (existingHabit ?: Habit(id = UUID.randomUUID().toString(), title = trimmed)).copy(
                        title = trimmed,
                        notes = notes.trim(),
                        category = category,
                        targetCount = if (isMeasurable) targetCount.coerceIn(2, 999) else 1,
                        unitLabel = if (isMeasurable) unitLabel.trim() else "",
                        reminderEnabled = reminderEnabled,
                        reminderMinute = if (reminderEnabled) reminderMinute else null
                    )
                    onSave(saved)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("habit_save_button")
            ) {
                Text(if (existingHabit == null) "Create Habit" else "Save Changes")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailHeatmapSheet(
    item: HabitWithStats,
    onDismiss: () -> Unit,
    onCycleDay: (Habit, String) -> Unit,
    onToggleSkipToday: (Habit) -> Unit,
    onEdit: (Habit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val habit = item.habit
    var selectedCell by remember(item.last30Days) {
        mutableStateOf(item.last30Days.lastOrNull())
    }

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
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = habitCategoryIcon(habit.category),
                                contentDescription = habit.category.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(habit.category.label)
                                if (habit.isMeasurable) {
                                    append(" · Target ${habit.targetCount}")
                                    if (habit.unitLabel.isNotBlank()) append(" ${habit.unitLabel}")
                                }
                                if (habit.reminderEnabled && habit.reminderMinute != null) {
                                    append(" · ${DateTimeUtil.formatTime(habit.reminderMinute)}")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onDismiss()
                        onEdit(habit)
                    },
                    modifier = Modifier.testTag("habit_detail_edit_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit habit")
                }
            }

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HabitStatTile(
                    label = "Streak",
                    value = "${item.currentStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HabitStatTile(
                    label = "Best",
                    value = "${item.bestStreak}d",
                    modifier = Modifier.weight(1f)
                )
                HabitStatTile(
                    label = "30d Rate",
                    value = "${item.completionRate30d.roundToInt()}%",
                    modifier = Modifier.weight(1f)
                )
            }

            // 30-day interactive heatmap grid (6 columns x 5 rows)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                        Text(
                            text = "Last 30 days",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tap any day to cycle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val rows = item.last30Days.chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { weekRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weekRow.forEach { cell ->
                                    val bgColor = when (cell.state) {
                                        HabitDayState.COMPLETED -> StatusCompleted
                                        HabitDayState.PARTIAL -> StatusPending.copy(alpha = 0.65f)
                                        HabitDayState.SKIPPED -> StatusPending.copy(alpha = 0.30f)
                                        HabitDayState.EMPTY -> MaterialTheme.colorScheme.surface
                                    }
                                    val borderColor = when {
                                        cell.isToday -> MaterialTheme.colorScheme.primary
                                        selectedCell?.dateIso == cell.dateIso -> MaterialTheme.colorScheme.onSurface
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    val textColor = when (cell.state) {
                                        HabitDayState.COMPLETED -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bgColor,
                                        border = BorderStroke(if (cell.isToday) 1.5.dp else 1.dp, borderColor),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .aspectRatio(1f)
                                            .clickable {
                                                selectedCell = cell
                                                onCycleDay(habit, cell.dateIso)
                                            }
                                            .testTag("habit_heatmap_cell_${cell.dateIso}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = cell.day.dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMono,
                                                        fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = textColor
                                                )
                                                if (cell.state == HabitDayState.SKIPPED) {
                                                    Text(
                                                        text = "R",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = StatusPending
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    selectedCell?.let { sel ->
                        val stateLabel = when (sel.state) {
                            HabitDayState.COMPLETED -> "Done (${habit.formattedTarget(sel.count)})"
                            HabitDayState.PARTIAL -> "Partial (${habit.formattedTarget(sel.count)})"
                            HabitDayState.SKIPPED -> "Rest day (streak protected)"
                            HabitDayState.EMPTY -> "Not logged"
                        }
                        Text(
                            text = "${DateTimeUtil.formatShortDate(sel.day)}: $stateLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeatmapLegendDot(color = StatusCompleted, label = "Done")
                        HeatmapLegendDot(color = StatusPending.copy(alpha = 0.35f), label = "Rest")
                        HeatmapLegendDot(color = MaterialTheme.colorScheme.surface, label = "Empty", bordered = true)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onToggleSkipToday(habit) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("habit_detail_skip_today_button")
                ) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (item.isSkippedToday) "Undo Rest" else "Rest Today")
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
private fun HabitStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HeatmapLegendDot(
    color: androidx.compose.ui.graphics.Color,
    label: String,
    bordered: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .then(
                    if (bordered) {
                        Modifier.padding(0.dp)
                    } else Modifier
                )
        ) {
            if (bordered) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = color,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(10.dp)
                ) {}
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportRoutinesSheet(
    routines: List<FixedActivity>,
    onDismiss: () -> Unit,
    onImport: (List<FixedActivity>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIds by remember(routines) { mutableStateOf(routines.map { it.id }.toSet()) }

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
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import Daily Routines",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Turn your Fixed Daily Activities into streak-tracked habits",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (routines.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == routines.size) emptySet()
                            else routines.map { it.id }.toSet()
                        }
                    ) {
                        Text(if (selectedIds.size == routines.size) "Clear" else "All")
                    }
                }
            }

            if (routines.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "All of your active Fixed Daily Activities are already tracked as habits (or none are set up yet in Settings).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        routines.forEachIndexed { index, routine ->
                            val isSelected = routine.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - routine.id
                                        else selectedIds + routine.id
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) selectedIds + routine.id
                                        else selectedIds - routine.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(routine.category.label)
                                            if (routine.reminderEnabled && routine.defaultStartMinute != null) {
                                                append(" · Reminder ${DateTimeUtil.formatTime(routine.defaultStartMinute)}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index < routines.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onImport(routines.filter { it.id in selectedIds })
                        onDismiss()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("import_routines_confirm_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import ${selectedIds.size} Selected")
                }
            }
        }
    }
}
