package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.Task
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TaskCard
import com.example.ui.components.accentColor
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.viewmodel.DayFlowUiState
import com.example.ui.viewmodel.PlannerPriorityFilter
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyPlannerScreen(
    uiState: DayFlowUiState,
    onSelectDate: (LocalDay) -> Unit,
    onSelectPriorityFilter: (PlannerPriorityFilter) -> Unit,
    onOpenNewTaskForDate: (LocalDay) -> Unit,
    onQuickAddUnscheduled: (String, LocalDay) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onSetTaskTime: (Task) -> Unit,
    onSetTaskAlarm: (Task) -> Unit,
    onPostponeTask: (Task) -> Unit,
    onMarkMissed: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    var unscheduledInput by remember { mutableStateOf("") }
    var showPlannerDatePicker by remember { mutableStateOf(false) }
    val selectedDate = uiState.plannerDate
    val isToday = selectedDate == uiState.today
    val nowMinute = DateTimeUtil.currentMinuteOfDay()
    val weekDays = remember(selectedDate, uiState.preferences.weekStartsOnMonday) {
        DateTimeUtil.weekDaysAround(selectedDate, uiState.preferences.weekStartsOnMonday)
    }

    if (showPlannerDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtil.localDayToDatePickerMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showPlannerDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let {
                            onSelectDate(DateTimeUtil.datePickerMillisToLocalDay(it))
                        }
                        showPlannerDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPlannerDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }

    val scheduled = uiState.plannerScheduledTasks
    val unscheduled = uiState.plannerUnscheduledTasks

    // Determine where to place the current-time indicator among chronological tasks
    val currentIndicatorIndex = remember(scheduled, isToday, nowMinute) {
        if (!isToday) -1
        else {
            val idx = scheduled.indexOfFirst { (it.startMinute ?: 0) > nowMinute }
            if (idx == -1) scheduled.size else idx
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Date Navigation Header + Week Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusDays(-1)) },
                        modifier = Modifier.testTag("planner_prev_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous day"
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPlannerDatePicker = true }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("planner_pick_date_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = DateTimeUtil.formatFullDate(selectedDate),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.CalendarToday,
                                contentDescription = "Choose any date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (!isToday) {
                            Text(
                                text = "Tap here for calendar or Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDate(uiState.today) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                text = "Today • Tap date to pick any day",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { onSelectDate(selectedDate.plusDays(1)) },
                        modifier = Modifier.testTag("planner_next_day_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next day"
                        )
                    }
                }

                // 7-Day Week Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDays.forEach { day ->
                        val isSelected = day == selectedDate
                        val dayTasks = uiState.tasksByDateMap[day.toIsoString()].orEmpty()
                        val hasTasks = dayTasks.isNotEmpty()
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectDate(day) }
                                .testTag("planner_day_chip_${day.toIsoString()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (day == uiState.today && !isSelected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                            } else null
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = DateTimeUtil.formatShortWeekday(day).take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasTasks -> androidx.compose.ui.graphics.Color.Transparent
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Priority Filter Bar (All / High / Medium / Low)
        item {
            val dayAllTasks = uiState.tasksByDateMap[selectedDate.toIsoString()].orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlannerPriorityFilter.entries.forEach { filter ->
                    val isSelected = uiState.plannerPriorityFilter == filter
                    val count = dayAllTasks.count { filter.matches(it.priority) }
                    val chipAccent = when (filter) {
                        PlannerPriorityFilter.ALL -> MaterialTheme.colorScheme.primary
                        PlannerPriorityFilter.HIGH -> TaskPriority.HIGH.accentColor()
                        PlannerPriorityFilter.MEDIUM -> TaskPriority.MEDIUM.accentColor()
                        PlannerPriorityFilter.LOW -> TaskPriority.LOW.accentColor()
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPriorityFilter(filter) },
                        leadingIcon = if (filter != PlannerPriorityFilter.ALL) {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(chipAccent)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = "${filter.label} ($count)",
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                            selectedLabelColor = chipAccent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = chipAccent.copy(alpha = 0.35f),
                            selectedBorderColor = chipAccent
                        ),
                        modifier = Modifier.testTag("planner_priority_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Scheduled Timeline Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scheduled Timeline",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                FilledTonalButton(
                    onClick = { onOpenNewTaskForDate(selectedDate) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("planner_add_scheduled_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Schedule")
                }
            }
        }

        if (scheduled.isEmpty()) {
            if (isToday) {
                item {
                    CurrentTimeIndicatorRow(nowMinute = nowMinute)
                }
            }
            item {
                val activeFilter = uiState.plannerPriorityFilter
                if (activeFilter != PlannerPriorityFilter.ALL && unscheduled.isEmpty()) {
                    EmptyStateCard(
                        title = "No ${activeFilter.label} priority tasks",
                        subtitle = "No ${activeFilter.label.lowercase()} priority tasks are scheduled for ${DateTimeUtil.formatShortDate(selectedDate)}.",
                        actionLabel = "Show All Priorities",
                        onActionClick = { onSelectPriorityFilter(PlannerPriorityFilter.ALL) },
                        showIllustration = false
                    )
                } else {
                    EmptyStateCard(
                        title = "No timed blocks for ${DateTimeUtil.formatShortDate(selectedDate)}",
                        subtitle = "Schedule time-blocked tasks for chronological flow, or add flexible tasks below.",
                        showIllustration = false
                    )
                }
            }
        } else {
            scheduled.forEachIndexed { index, task ->
                if (isToday && currentIndicatorIndex == index) {
                    item(key = "current_time_indicator") {
                        CurrentTimeIndicatorRow(nowMinute = nowMinute)
                    }
                }

                item(key = "timeline_${task.id}") {
                    val isActiveNow = isToday &&
                        task.status == TaskStatus.PENDING &&
                        task.startMinute != null &&
                        task.startMinute <= nowMinute &&
                        (task.endMinute ?: (task.startMinute + 30)) >= nowMinute

                    TimelineTaskRow(
                        task = task,
                        isActiveNow = isActiveNow,
                        onToggleComplete = { onToggleComplete(task) },
                        onEdit = { onEditTask(task) },
                        onSetTime = { onSetTaskTime(task) },
                        onSetAlarm = { onSetTaskAlarm(task) },
                        onPostpone = { onPostponeTask(task) },
                        onMarkMissed = { onMarkMissed(task) },
                        onDelete = { onDeleteTask(task) }
                    )
                }
            }

            if (isToday && currentIndicatorIndex >= scheduled.size) {
                item(key = "current_time_indicator_end") {
                    CurrentTimeIndicatorRow(nowMinute = nowMinute)
                }
            }
        }

        // Unscheduled / Flexible Tasks Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Unscheduled Tasks",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Flexible tasks for ${DateTimeUtil.formatShortDate(selectedDate)} without a fixed time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Quick Add Unscheduled Input
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = unscheduledInput,
                        onValueChange = { unscheduledInput = it },
                        placeholder = { Text("Quick add without time...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (unscheduledInput.isNotBlank()) {
                                    onQuickAddUnscheduled(unscheduledInput, selectedDate)
                                    unscheduledInput = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("planner_unscheduled_input")
                    )
                    FilledIconButton(
                        onClick = {
                            if (unscheduledInput.isNotBlank()) {
                                onQuickAddUnscheduled(unscheduledInput, selectedDate)
                                unscheduledInput = ""
                            }
                        },
                        enabled = unscheduledInput.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("planner_unscheduled_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add unscheduled task"
                        )
                    }
                }
            }
        }

        if (unscheduled.isEmpty()) {
            item {
                Text(
                    text = "No unscheduled tasks for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(unscheduled, key = { "unsched_${it.id}" }) { task ->
                TaskCard(
                    task = task,
                    onToggleComplete = { onToggleComplete(task) },
                    onEdit = { onEditTask(task) },
                    onSetTime = { onSetTaskTime(task) },
                    onSetAlarm = { onSetTaskAlarm(task) },
                    onPostpone = { onPostponeTask(task) },
                    onMarkMissed = { onMarkMissed(task) },
                    onDelete = { onDeleteTask(task) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun CurrentTimeIndicatorRow(nowMinute: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary
        ) {
            Text(
                text = DateTimeUtil.formatTime(nowMinute),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(2.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun TimelineTaskRow(
    task: Task,
    isActiveNow: Boolean,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onSetTime: () -> Unit,
    onSetAlarm: () -> Unit,
    onPostpone: () -> Unit,
    onMarkMissed: () -> Unit,
    onDelete: () -> Unit
) {
    val nodeColor = when {
        task.status == TaskStatus.COMPLETED -> StatusCompleted
        task.status == TaskStatus.MISSED -> StatusMissed
        isActiveNow -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .width(66.dp)
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = task.startMinute?.let { DateTimeUtil.formatTime(it) } ?: "--",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isActiveNow) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            if (task.endMinute != null) {
                Text(
                    text = DateTimeUtil.formatTime(task.endMinute),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .padding(top = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(if (isActiveNow) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(nodeColor)
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(64.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            TaskCard(
                task = task,
                onToggleComplete = onToggleComplete,
                onEdit = onEdit,
                onSetTime = onSetTime,
                onSetAlarm = onSetAlarm,
                onPostpone = onPostpone,
                onMarkMissed = onMarkMissed,
                onDelete = onDelete
            )
        }
    }
}
