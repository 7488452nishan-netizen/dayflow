package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.ui.theme.CategoryErrands
import com.example.ui.theme.CategoryHealth
import com.example.ui.theme.CategoryOther
import com.example.ui.theme.CategoryPersonal
import com.example.ui.theme.CategoryStudy
import com.example.ui.theme.CategoryWork
import com.example.ui.theme.PriorityHigh
import com.example.ui.theme.PriorityLow
import com.example.ui.theme.PriorityMedium
import com.example.ui.theme.PriorityUrgent
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPending
import com.example.util.DateTimeUtil

fun TaskPriority.accentColor(): Color = when (this) {
    TaskPriority.LOW -> PriorityLow
    TaskPriority.MEDIUM -> PriorityMedium
    TaskPriority.HIGH -> PriorityHigh
    TaskPriority.URGENT -> PriorityUrgent
}

fun TaskPriority.displayLabel(): String = when (this) {
    TaskPriority.URGENT -> "High"
    else -> label
}

fun TaskCategory.accentColor(): Color = when (this) {
    TaskCategory.WORK -> CategoryWork
    TaskCategory.STUDY -> CategoryStudy
    TaskCategory.PERSONAL -> CategoryPersonal
    TaskCategory.HEALTH -> CategoryHealth
    TaskCategory.ERRANDS -> CategoryErrands
    TaskCategory.OTHER -> CategoryOther
}

fun TaskCategory.icon(): ImageVector = when (this) {
    TaskCategory.WORK -> Icons.Filled.Work
    TaskCategory.STUDY -> Icons.Filled.School
    TaskCategory.PERSONAL -> Icons.Filled.Home
    TaskCategory.HEALTH -> Icons.Filled.FitnessCenter
    TaskCategory.ERRANDS -> Icons.Filled.ShoppingBag
    TaskCategory.OTHER -> Icons.Filled.Label
}

fun TaskStatus.accentColor(): Color = when (this) {
    TaskStatus.PENDING -> StatusPending
    TaskStatus.COMPLETED -> StatusCompleted
    TaskStatus.MISSED -> StatusMissed
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: Task,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onSetTime: () -> Unit,
    onSetAlarm: () -> Unit,
    onPostpone: () -> Unit,
    onMarkMissed: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showDateBadge: Boolean = false
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isCompleted = task.status == TaskStatus.COMPLETED
    val isMissed = task.status == TaskStatus.MISSED

    val borderColor by animateColorAsState(
        targetValue = when (task.status) {
            TaskStatus.COMPLETED -> MaterialTheme.colorScheme.outlineVariant
            TaskStatus.MISSED -> StatusMissed.copy(alpha = 0.35f)
            TaskStatus.PENDING -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(),
        label = "cardBorder"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isCompleted) 0.72f else 1f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit)
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(task.priority.accentColor())
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onToggleComplete)
                    .testTag("task_complete_button_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                val circleColor by animateColorAsState(
                    targetValue = when (task.status) {
                        TaskStatus.COMPLETED -> StatusCompleted
                        TaskStatus.MISSED -> StatusMissed.copy(alpha = 0.2f)
                        TaskStatus.PENDING -> Color.Transparent
                    },
                    label = "checkboxFill"
                )
                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                    color = circleColor,
                    border = BorderStroke(
                        width = 2.dp,
                        color = when (task.status) {
                            TaskStatus.COMPLETED -> StatusCompleted
                            TaskStatus.MISSED -> StatusMissed
                            TaskStatus.PENDING -> MaterialTheme.colorScheme.primary
                        }
                    )
                ) {
                    if (isCompleted) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Completed",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val timeText = DateTimeUtil.formatTimeRange(task.startMinute, task.endMinute)
                    if (timeText != null) {
                        val duration = DateTimeUtil.formatDuration(task.startMinute, task.endMinute)
                        val label = if (duration != null) "$timeText ($duration)" else timeText
                        MiniBadge(
                            text = label,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onSetTime
                        )
                    } else {
                        MiniBadge(
                            text = "+ Add time",
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onSetTime
                        )
                    }

                    if (showDateBadge) {
                        val dateLabel = com.example.util.LocalDay.fromIsoString(task.dateIso)
                            ?.let { DateTimeUtil.formatShortDate(it) } ?: task.dateIso
                        MiniBadge(
                            text = dateLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    PriorityChip(priority = task.priority)

                    MiniBadge(
                        text = task.category.label,
                        containerColor = task.category.accentColor().copy(alpha = 0.16f),
                        contentColor = task.category.accentColor()
                    )

                    if (isMissed) {
                        MiniBadge(
                            text = "Missed",
                            containerColor = StatusMissed.copy(alpha = 0.18f),
                            contentColor = StatusMissed
                        )
                    }

                    val triggerMinute = task.effectiveAlarmTriggerMinute()
                    if (task.reminderEnabled && task.status == TaskStatus.PENDING && triggerMinute != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSetAlarm)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (task.reminderType == ReminderType.ALARM) {
                                        Icons.Filled.Alarm
                                    } else {
                                        Icons.Filled.NotificationsActive
                                    },
                                    contentDescription = "Alarm active",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = DateTimeUtil.formatTime(triggerMinute),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (task.postponedCount > 0) {
                        MiniBadge(
                            text = "Postponed ×${task.postponedCount}",
                            containerColor = StatusPending.copy(alpha = 0.14f),
                            contentColor = StatusPending
                        )
                    }
                }
            }

            // Direct separate Time button beside every task
            IconButton(
                onClick = onSetTime,
                modifier = Modifier.testTag("task_time_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessTime,
                    contentDescription = if (task.startMinute != null) {
                        "Change time for ${task.title}"
                    } else {
                        "Add time for ${task.title}"
                    },
                    tint = if (task.startMinute != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            // Direct Alarm button beside every task
            IconButton(
                onClick = onSetAlarm,
                modifier = Modifier.testTag("task_alarm_button_${task.id}")
            ) {
                Icon(
                    imageVector = if (task.reminderEnabled) Icons.Filled.Alarm else Icons.Filled.AlarmAdd,
                    contentDescription = if (task.reminderEnabled) {
                        "Edit alarm for ${task.title}"
                    } else {
                        "Add alarm for ${task.title}"
                    },
                    tint = if (task.reminderEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("task_menu_button_${task.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Task options for ${task.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (task.startMinute == null) "Add Time" else "Change Time") },
                        leadingIcon = { Icon(Icons.Filled.AccessTime, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSetTime()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (task.reminderEnabled) "Edit Alarm" else "Add Alarm") },
                        leadingIcon = { Icon(Icons.Filled.Alarm, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSetAlarm()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Postpone") },
                        leadingIcon = { Icon(Icons.Filled.EventRepeat, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPostpone()
                        }
                    )
                    if (task.status == TaskStatus.PENDING) {
                        DropdownMenuItem(
                            text = { Text("Mark as Missed") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = StatusMissed
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onMarkMissed()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PriorityChip(
    priority: TaskPriority,
    modifier: Modifier = Modifier
) {
    val color = priority.accentColor()
    Surface(
        modifier = modifier.testTag("task_priority_chip_${priority.displayLabel().lowercase()}"),
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = priority.displayLabel(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MiniBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_focus),
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
