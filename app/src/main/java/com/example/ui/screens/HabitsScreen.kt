package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitDayState
import com.example.domain.model.HabitFilter
import com.example.domain.model.HabitWithStats
import com.example.domain.model.OverallHabitDayCell
import com.example.ui.components.HabitDetailHeatmapSheet
import com.example.ui.components.HabitEditorSheet
import com.example.ui.components.HeatmapLegendDot
import com.example.ui.components.ImportRoutinesSheet
import com.example.ui.components.habitCategoryIcon
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPending
import com.example.ui.viewmodel.HabitsUiState
import com.example.util.DateTimeUtil
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(
    habitsState: HabitsUiState,
    onBack: () -> Unit,
    onSelectFilter: (HabitFilter) -> Unit,
    onSaveHabit: (Habit) -> Unit,
    onDeleteHabit: (Habit) -> Unit,
    onToggleToday: (Habit) -> Unit,
    onIncrementToday: (Habit, Int) -> Unit,
    onToggleSkipToday: (Habit) -> Unit,
    onCyclePastDay: (Habit, String) -> Unit,
    onImportRoutines: (List<FixedActivity>) -> Unit,
    modifier: Modifier = Modifier
) {
    var editorVisible by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var detailHabitId by remember { mutableStateOf<String?>(null) }
    var importSheetVisible by remember { mutableStateOf(false) }
    var selectedOverallDay by remember(habitsState.overallSummary.heatmap30Days) {
        mutableStateOf(habitsState.overallSummary.heatmap30Days.lastOrNull())
    }

    val activeDetailItem = detailHabitId?.let { id ->
        habitsState.habitsWithStats.firstOrNull { it.habit.id == id }
    }

    if (editorVisible) {
        HabitEditorSheet(
            existingHabit = editingHabit,
            onDismiss = { editorVisible = false },
            onSave = onSaveHabit,
            onDelete = onDeleteHabit
        )
    }

    if (activeDetailItem != null) {
        HabitDetailHeatmapSheet(
            item = activeDetailItem,
            onDismiss = { detailHabitId = null },
            onCycleDay = onCyclePastDay,
            onToggleSkipToday = onToggleSkipToday,
            onEdit = { habit ->
                editingHabit = habit
                editorVisible = true
            }
        )
    }

    if (importSheetVisible) {
        ImportRoutinesSheet(
            routines = habitsState.importableRoutines,
            onDismiss = { importSheetVisible = false },
            onImport = onImportRoutines
        )
    }

    val summary = habitsState.overallSummary
    val progressRatio by animateFloatAsState(
        targetValue = (summary.completionPercentToday / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "habitsTodayProgress"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("habits_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Habits",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = DateTimeUtil.formatFullDate(habitsState.today),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (habitsState.importableRoutines.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { importSheetVisible = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("habits_import_button")
                        ) {
                            Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import")
                        }
                    }
                    Button(
                        onClick = {
                            editingHabit = null
                            editorVisible = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("habits_new_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        // Hero streak card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DAILY STREAK",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Daily streak",
                                    tint = if (summary.currentDailyStreak > 0) StatusCompleted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "${summary.currentDailyStreak}",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (summary.currentDailyStreak == 1) "day" else "days",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            Text(
                                text = "Best: ${summary.bestDailyStreak}d · Rest days keep streaks alive",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${summary.completionPercentToday.roundToInt()}%",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (summary.completedToday > 0) StatusCompleted else MaterialTheme.colorScheme.onSurface
                            )
                            val dueCount = (summary.totalActive - summary.skippedToday).coerceAtLeast(0)
                            Text(
                                text = if (summary.totalActive == 0) "no habits"
                                else "${summary.completedToday}/$dueCount due",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressRatio)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(StatusCompleted)
                        )
                    }
                }
            }
        }

        // 30-day overall heatmap card
        if (habitsState.habitsWithStats.isNotEmpty()) {
            item {
                OverallHeatmapCard(
                    cells = summary.heatmap30Days,
                    selectedCell = selectedOverallDay,
                    onSelectCell = { selectedOverallDay = it }
                )
            }
        }

        // Filter chips
        if (habitsState.habitsWithStats.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            HabitFilter.ALL -> habitsState.habitsWithStats.size
                            HabitFilter.TODO -> habitsState.habitsWithStats.count {
                                it.todayState == HabitDayState.EMPTY || it.todayState == HabitDayState.PARTIAL
                            }
                            HabitFilter.DONE -> habitsState.habitsWithStats.count { it.isDoneToday }
                            HabitFilter.SKIPPED -> habitsState.habitsWithStats.count { it.isSkippedToday }
                        }
                        FilterChip(
                            selected = habitsState.selectedFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("habit_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Empty state or Habit list
        if (habitsState.habitsWithStats.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Start your first daily habit",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Track simple check-ins or daily target counts, protect streaks with rest days, and view your 30-day heatmap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                editingHabit = null
                                editorVisible = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("habits_empty_create_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create First Habit")
                        }
                        if (habitsState.importableRoutines.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { importSheetVisible = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("habits_empty_import_button")
                            ) {
                                Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import ${habitsState.importableRoutines.size} from Daily Routines")
                            }
                        }
                    }
                }
            }
        } else if (habitsState.filteredHabits.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No habits in \"${habitsState.selectedFilter.label}\" right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(
                items = habitsState.filteredHabits,
                key = { it.habit.id }
            ) { item ->
                HabitCardRow(
                    item = item,
                    onOpenDetail = { detailHabitId = item.habit.id },
                    onToggleToday = { onToggleToday(item.habit) },
                    onIncrementToday = { delta -> onIncrementToday(item.habit, delta) },
                    onToggleSkipToday = { onToggleSkipToday(item.habit) },
                    onEdit = {
                        editingHabit = item.habit
                        editorVisible = true
                    },
                    onDelete = { onDeleteHabit(item.habit) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun OverallHeatmapCard(
    cells: List<OverallHabitDayCell>,
    selectedCell: OverallHabitDayCell?,
    onSelectCell: (OverallHabitDayCell) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habits_overall_heatmap_card")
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
                    text = "30-day consistency",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeatmapLegendDot(color = StatusCompleted.copy(alpha = 0.35f), label = "Some")
                    HeatmapLegendDot(color = StatusCompleted, label = "All")
                }
            }

            // 10 columns x 3 rows compact editorial heatmap
            val rows = cells.chunked(10)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowItems.forEach { cell ->
                            val fillColor = when {
                                cell.completedCount > 0 -> StatusCompleted.copy(
                                    alpha = (0.28f + 0.72f * cell.intensity).coerceIn(0.28f, 1f)
                                )
                                cell.skippedCount > 0 -> StatusPending.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val isSelected = selectedCell?.dateIso == cell.dateIso
                            val borderColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                cell.isToday -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = fillColor,
                                border = BorderStroke(if (isSelected || cell.isToday) 1.5.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clickable { onSelectCell(cell) }
                            ) {}
                        }
                    }
                }
            }

            selectedCell?.let { sel ->
                val detail = buildString {
                    append(DateTimeUtil.formatShortDate(sel.day))
                    if (sel.isToday) append(" (Today)")
                    append(" · ")
                    append("${sel.completedCount}/${sel.activeTotal} done")
                    if (sel.skippedCount > 0) append(", ${sel.skippedCount} rest")
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HabitCardRow(
    item: HabitWithStats,
    onOpenDetail: () -> Unit,
    onToggleToday: () -> Unit,
    onIncrementToday: (Int) -> Unit,
    onToggleSkipToday: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val habit = item.habit
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpenDetail,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isDoneToday) StatusCompleted.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("habit_card_${habit.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.isDoneToday) StatusCompleted.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = habitCategoryIcon(habit.category),
                                contentDescription = habit.category.label,
                                tint = if (item.isDoneToday) StatusCompleted else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${item.currentStreak}d streak · best ${item.bestStreak}d",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = if (item.currentStreak > 0) StatusCompleted else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (habit.reminderEnabled && habit.reminderMinute != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Alarm,
                                        contentDescription = "Reminder set",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = DateTimeUtil.formatTime(habit.reminderMinute),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("habit_menu_${habit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options for ${habit.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (item.isSkippedToday) "Undo rest day" else "Skip / Rest today") },
                            leadingIcon = { Icon(Icons.Filled.Bedtime, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToggleSkipToday()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("30-day heatmap") },
                            leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenDetail()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Delete,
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

            // Bottom row: 7-day mini dots + check-in / target stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item.last7Days.forEach { dayCell ->
                        val dotColor = when (dayCell.state) {
                            HabitDayState.COMPLETED -> StatusCompleted
                            HabitDayState.PARTIAL -> StatusPending.copy(alpha = 0.7f)
                            HabitDayState.SKIPPED -> StatusPending.copy(alpha = 0.35f)
                            HabitDayState.EMPTY -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            shape = CircleShape,
                            color = dotColor,
                            border = BorderStroke(
                                width = if (dayCell.isToday) 1.5.dp else 1.dp,
                                color = if (dayCell.isToday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.size(14.dp)
                        ) {}
                    }
                }

                if (habit.isMeasurable) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = habit.formattedTarget(item.todayCount),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (item.isDoneToday) StatusCompleted else MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = { onIncrementToday(-1) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("habit_minus_${habit.id}")
                        ) {
                            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Decrease ${habit.title}",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { onIncrementToday(1) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (item.isDoneToday) StatusCompleted else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("habit_plus_${habit.id}")
                        ) {
                            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Increase ${habit.title}",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        onClick = onToggleToday,
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            item.isDoneToday -> StatusCompleted
                            item.isSkippedToday -> StatusPending.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                item.isDoneToday -> StatusCompleted
                                item.isSkippedToday -> StatusPending
                                else -> MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .testTag("habit_check_${habit.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isSkippedToday) Icons.Filled.Bedtime else Icons.Filled.Check,
                                contentDescription = null,
                                tint = when {
                                    item.isDoneToday -> MaterialTheme.colorScheme.onPrimary
                                    item.isSkippedToday -> StatusPending
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    item.isDoneToday -> "Done"
                                    item.isSkippedToday -> "Rest"
                                    else -> "Check In"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    item.isDoneToday -> MaterialTheme.colorScheme.onPrimary
                                    item.isSkippedToday -> StatusPending
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
