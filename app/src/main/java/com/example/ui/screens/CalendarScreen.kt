package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ViewDay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.Task
import com.example.domain.model.TaskStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TaskCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPending
import com.example.ui.viewmodel.CalendarFilter
import com.example.ui.viewmodel.DayFlowUiState
import com.example.util.DateTimeUtil
import com.example.util.LocalDay

@Composable
fun CalendarScreen(
    uiState: DayFlowUiState,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDay) -> Unit,
    onSelectFilter: (CalendarFilter) -> Unit,
    onAddTaskForDate: (LocalDay) -> Unit,
    onAddReminderForDate: (LocalDay) -> Unit = onAddTaskForDate,
    onOpenTimeline: () -> Unit = {},
    onToggleComplete: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onSetTaskTime: (Task) -> Unit,
    onSetTaskAlarm: (Task) -> Unit,
    onPostponeTask: (Task) -> Unit,
    onMarkMissed: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = remember(uiState.calendarYear, uiState.calendarMonth, uiState.preferences.weekStartsOnMonday) {
        DateTimeUtil.buildMonthGrid(
            year = uiState.calendarYear,
            month = uiState.calendarMonth,
            weekStartsOnMonday = uiState.preferences.weekStartsOnMonday
        )
    }
    val headers = remember(uiState.preferences.weekStartsOnMonday) {
        DateTimeUtil.weekdayHeaders(uiState.preferences.weekStartsOnMonday)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MonthGridCard(
                            uiState = uiState,
                            headers = headers,
                            cells = cells,
                            onChangeMonth = onChangeMonth,
                            onJumpToToday = onJumpToToday,
                            onOpenTimeline = onOpenTimeline,
                            onSelectDate = onSelectDate
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SelectedDateHeader(
                            uiState = uiState,
                            onSelectFilter = onSelectFilter,
                            onAddEventForDate = onAddTaskForDate,
                            onAddReminderForDate = onAddReminderForDate
                        )
                    }
                    if (uiState.calendarTasksForSelectedDate.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Nothing scheduled yet",
                                subtitle = "Add an event or set a reminder for ${DateTimeUtil.formatShortDate(uiState.calendarSelectedDate)}.",
                                actionLabel = "Add Event",
                                onActionClick = { onAddTaskForDate(uiState.calendarSelectedDate) },
                                showIllustration = false
                            )
                        }
                    } else {
                        items(uiState.calendarTasksForSelectedDate, key = { it.id }) { task ->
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
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    MonthGridCard(
                        uiState = uiState,
                        headers = headers,
                        cells = cells,
                        onChangeMonth = onChangeMonth,
                        onJumpToToday = onJumpToToday,
                        onOpenTimeline = onOpenTimeline,
                        onSelectDate = onSelectDate
                    )
                }

                item {
                    SelectedDateHeader(
                        uiState = uiState,
                        onSelectFilter = onSelectFilter,
                        onAddEventForDate = onAddTaskForDate,
                        onAddReminderForDate = onAddReminderForDate
                    )
                }

                if (uiState.calendarTasksForSelectedDate.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Free day on ${DateTimeUtil.formatShortDate(uiState.calendarSelectedDate)}",
                            subtitle = "Add an event, appointment, or reminder so you never miss what matters.",
                            actionLabel = "Add Event",
                            onActionClick = { onAddTaskForDate(uiState.calendarSelectedDate) },
                            showIllustration = false
                        )
                    }
                } else {
                    items(uiState.calendarTasksForSelectedDate, key = { it.id }) { task ->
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
    }
}

@Composable
private fun MonthGridCard(
    uiState: DayFlowUiState,
    headers: List<String>,
    cells: List<com.example.util.CalendarGridCell>,
    onChangeMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenTimeline: () -> Unit,
    onSelectDate: (LocalDay) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                IconButton(
                    onClick = { onChangeMonth(-1) },
                    modifier = Modifier.testTag("calendar_prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = DateTimeUtil.formatMonthYear(uiState.calendarYear, uiState.calendarMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Text("Today")
                    }
                    IconButton(
                        onClick = onOpenTimeline,
                        modifier = Modifier.testTag("calendar_open_timeline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewDay,
                            contentDescription = "Open daily timeline",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { onChangeMonth(1) },
                    modifier = Modifier.testTag("calendar_next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                headers.forEach { header ->
                    Text(
                        text = header,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Month weeks
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { cell ->
                        val isSelected = cell.day == uiState.calendarSelectedDate
                        val isToday = cell.day == uiState.today
                        val dayTasks = uiState.tasksByDateMap[cell.day.toIsoString()].orEmpty()
                        val hasCompleted = dayTasks.any { it.status == TaskStatus.COMPLETED }
                        val hasPending = dayTasks.any { it.status == TaskStatus.PENDING }
                        val hasMissed = dayTasks.any { it.status == TaskStatus.MISSED }
                        val hasReminder = dayTasks.any { it.reminderEnabled && it.status == TaskStatus.PENDING }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .alpha(if (cell.isCurrentMonth) 1f else 0.36f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(cell.day) }
                                .testTag("calendar_cell_${cell.day.toIsoString()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasReminder) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = "Has reminder",
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else StatusPending,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cell.day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (hasCompleted) {
                                        DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else StatusCompleted)
                                    }
                                    if (hasPending) {
                                        DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                    }
                                    if (hasMissed) {
                                        DotIndicator(if (isSelected) MaterialTheme.colorScheme.onPrimary else StatusMissed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DotIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun SelectedDateHeader(
    uiState: DayFlowUiState,
    onSelectFilter: (CalendarFilter) -> Unit,
    onAddEventForDate: (LocalDay) -> Unit,
    onAddReminderForDate: (LocalDay) -> Unit
) {
    val allForDay = uiState.tasksByDateMap[uiState.calendarSelectedDate.toIsoString()].orEmpty()
    val reminderCount = allForDay.count { it.reminderEnabled && it.status == TaskStatus.PENDING }
    val completedCount = allForDay.count { it.status == TaskStatus.COMPLETED }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = DateTimeUtil.formatFullDate(uiState.calendarSelectedDate),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = buildString {
                    append("${allForDay.size} event${if (allForDay.size == 1) "" else "s"}")
                    if (reminderCount > 0) append(" · $reminderCount reminder${if (reminderCount == 1) "" else "s"}")
                    if (completedCount > 0) append(" · $completedCount done")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Clear friendly Add Event & Set Reminder actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { onAddEventForDate(uiState.calendarSelectedDate) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_add_task_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Event")
            }
            OutlinedButton(
                onClick = { onAddReminderForDate(uiState.calendarSelectedDate) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("calendar_add_reminder_button")
            ) {
                Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Set Reminder")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalendarFilter.entries.forEach { filter ->
                val selected = uiState.calendarFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("calendar_filter_${filter.name.lowercase()}")
                )
            }
        }
    }
}
