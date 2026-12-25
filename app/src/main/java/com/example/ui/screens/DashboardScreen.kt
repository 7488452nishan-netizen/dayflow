package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.MonthlyXlsxExporter
import com.example.data.backup.ReportSector
import com.example.domain.model.CompletionStats
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.DailyPerformancePoint
import com.example.domain.model.ExpenseSummary
import com.example.domain.model.Habit
import com.example.domain.model.Note
import com.example.domain.model.PomodoroUiState
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.ui.components.DashboardQuickAddBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HomeHabitsSummaryCard
import com.example.ui.components.TaskCard
import com.example.ui.theme.CostRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.viewmodel.DayFlowUiState
import com.example.ui.viewmodel.HabitsUiState
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    uiState: DayFlowUiState,
    onOpenNewTask: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenDailyExpenseDetail: (String) -> Unit,
    onOpenNewExpense: () -> Unit,
    onOpenNotepad: () -> Unit,
    onOpenNewNote: () -> Unit,
    onOpenPlanner: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenNewEvent: () -> Unit = onOpenNewTask,
    pomodoroState: PomodoroUiState = PomodoroUiState(),
    habitsState: HabitsUiState = HabitsUiState(),
    onToggleHabitToday: (Habit) -> Unit = {},
    onIncrementHabitToday: (Habit, Int) -> Unit = { _, _ -> },
    onOpenFixedActivities: () -> Unit,
    onApplyFixedToToday: () -> Unit,
    onDownloadReportPng: (Uri, ReportSector) -> Unit,
    onDownloadReportCsv: (Uri, ReportSector) -> Unit,
    onDownloadMonthlyXlsx: (Uri) -> Unit,
    onQuickAdd: (
        title: String,
        date: LocalDay,
        category: TaskCategory,
        priority: TaskPriority,
        startMinute: Int?,
        reminderEnabled: Boolean,
        alarmMinute: Int?,
        saveAsFixed: Boolean
    ) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onEditTask: (Task) -> Unit,
    onSetTaskTime: (Task) -> Unit,
    onSetTaskAlarm: (Task) -> Unit,
    onPostponeTask: (Task) -> Unit,
    onMarkMissed: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickTitle by remember { mutableStateOf("") }
    var quickDate by remember { mutableStateOf(uiState.today) }
    var quickPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var quickStartMinute by remember { mutableStateOf<Int?>(null) }
    var quickAlarmEnabled by remember { mutableStateOf(false) }
    var quickAlarmMinute by remember { mutableStateOf<Int?>(null) }
    var quickSaveAsFixed by remember { mutableStateOf(false) }
    var showTodayOnly by remember { mutableStateOf(false) }

    var pendingReportSector by remember { mutableStateOf<ReportSector?>(null) }
    var activeDownloadSector by remember { mutableStateOf<ReportSector>(ReportSector.OVERALL) }

    val savePngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        uri?.let { onDownloadReportPng(it, activeDownloadSector) }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { onDownloadReportCsv(it, activeDownloadSector) }
    }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MonthlyXlsxExporter.MIME_TYPE)
    ) { uri ->
        uri?.let { onDownloadMonthlyXlsx(it) }
    }

    pendingReportSector?.let { sector ->
        AlertDialog(
            onDismissRequest = { pendingReportSector = null },
            title = { Text("Export ${sector.label}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ExportOptionRow(
                        icon = Icons.Filled.TableChart,
                        title = "Monthly workbook (.xlsx)",
                        subtitle = "All reports, formulas, and charts in one file",
                        isPrimary = true,
                        testTag = "download_report_xlsx_button",
                        onClick = {
                            pendingReportSector = null
                            saveXlsxLauncher.launch(
                                MonthlyXlsxExporter.suggestedFileName(
                                    uiState.expenseSelectedYear,
                                    uiState.expenseSelectedMonth
                                )
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ExportOptionRow(
                        icon = Icons.Filled.Download,
                        title = "Image summary (.png)",
                        subtitle = "Snapshot card for ${sector.label.lowercase()}",
                        isPrimary = false,
                        testTag = "download_report_png_button",
                        onClick = {
                            activeDownloadSector = sector
                            pendingReportSector = null
                            savePngLauncher.launch("${sector.fileSlug}_${uiState.today.toIsoString()}.png")
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ExportOptionRow(
                        icon = Icons.Filled.FormatListBulleted,
                        title = "Raw table (.csv)",
                        subtitle = "Plain spreadsheet data",
                        isPrimary = false,
                        testTag = "download_report_csv_button",
                        onClick = {
                            activeDownloadSector = sector
                            pendingReportSector = null
                            saveCsvLauncher.launch("${sector.fileSlug}_${uiState.today.toIsoString()}.csv")
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingReportSector = null }) { Text("Cancel") }
            }
        )
    }

    val stats = uiState.todayStats
    val completionRatio = (stats.completionRatePercent / 100f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = completionRatio,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "dashboardProgress"
    )
    val displayedUpcoming = if (showTodayOnly) uiState.upcomingTodayTasks else uiState.upcomingAllTasks
    val netMonth = uiState.expenseSummary.netSavedCurrentMonthCents
    val netColor = if (netMonth >= 0L) IncomeGreen else CostRose

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateTimeUtil.greetingForCurrentHour(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DateTimeUtil.formatFullDate(uiState.today),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { pendingReportSector = ReportSector.OVERALL },
                        modifier = Modifier.testTag("dashboard_download_overall_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Export monthly reports",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onOpenNewTask,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("dashboard_add_task_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }
        }

        // Flat quiet summary header (no gradients, no glowing ring)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${stats.completionRatePercent.roundToInt()}%",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (stats.total == 0) "nothing due" else "${stats.completed}/${stats.total} done",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Text(
                            text = "${uiState.analytics.currentStreakDays}-day streak · ${uiState.fixedActivities.count { it.isEnabled }} daily routines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenExpenses)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = CurrencyFormatUtil.formatSignedCents(netMonth, uiState.preferences.currencySymbol),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = netColor
                        )
                        Text(
                            text = if (netMonth >= 0L) "Net saved" else "Month deficit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        // Clean quick-add search bar
        item {
            DashboardQuickAddBar(
                today = uiState.today,
                quickTitle = quickTitle,
                quickDate = quickDate,
                quickPriority = quickPriority,
                quickStartMinute = quickStartMinute,
                quickAlarmEnabled = quickAlarmEnabled,
                quickAlarmMinute = quickAlarmMinute,
                quickSaveAsFixed = quickSaveAsFixed,
                onTitleChange = { quickTitle = it },
                onDateChange = { quickDate = it },
                onPriorityChange = { quickPriority = it },
                onStartMinuteChange = { quickStartMinute = it },
                onAlarmChange = { enabled, minute ->
                    quickAlarmEnabled = enabled
                    quickAlarmMinute = minute
                },
                onSaveAsFixedChange = { quickSaveAsFixed = it },
                activitySuggestions = uiState.allActivitySuggestions,
                onSubmit = {
                    val trimmed = quickTitle.trim()
                    if (trimmed.isNotEmpty()) {
                        onQuickAdd(
                            trimmed,
                            quickDate,
                            TaskCategory.PERSONAL,
                            quickPriority,
                            quickStartMinute,
                            quickAlarmEnabled,
                            quickAlarmMinute,
                            quickSaveAsFixed
                        )
                        quickTitle = ""
                        quickStartMinute = null
                        quickAlarmEnabled = false
                        quickAlarmMinute = null
                        quickSaveAsFixed = false
                    }
                },
                onSelectSuggestion = { sug ->
                    onQuickAdd(
                        sug.title,
                        quickDate,
                        sug.category,
                        sug.priority,
                        quickStartMinute ?: sug.typicalStartMinute,
                        quickAlarmEnabled || sug.reminderEnabled,
                        quickAlarmMinute ?: sug.typicalStartMinute,
                        quickSaveAsFixed
                    )
                    quickTitle = ""
                    quickStartMinute = null
                    quickAlarmEnabled = false
                    quickAlarmMinute = null
                    quickSaveAsFixed = false
                }
            )
        }

        // Subtle active Focus Timer resume strip when running or paused
        if (pomodoroState.isSessionActive) {
            item {
                Surface(
                    onClick = onOpenFocus,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_active_focus_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = buildString {
                                    append(pomodoroState.phase.label)
                                    if (!pomodoroState.isRunning) append(" · Paused")
                                    pomodoroState.linkedTaskTitle?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = pomodoroState.formattedTime,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Clean 1-row quick access strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenHabits,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (habitsState.overallSummary.currentDailyStreak > 0) StatusCompleted.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("dashboard_quick_habits_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (habitsState.overallSummary.currentDailyStreak > 0) StatusCompleted else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (habitsState.overallSummary.currentDailyStreak > 0) {
                                "Habits · ${habitsState.overallSummary.currentDailyStreak}d"
                            } else "Habits",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = onOpenFocus,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (pomodoroState.isRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("dashboard_quick_focus_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (pomodoroState.isSessionActive) pomodoroState.formattedTime else "Focus",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = if (pomodoroState.isSessionActive) JetBrainsMono else MaterialTheme.typography.labelLarge.fontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = onOpenNewEvent,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("dashboard_quick_event_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Add Event",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = onOpenPlanner,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("dashboard_quick_timeline_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ViewDay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Timeline",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = onOpenAnalytics,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("dashboard_quick_analytics_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Analytics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Analytics",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    onClick = onOpenNewNote,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("dashboard_quick_note_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Quick Note",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Compact Habits Summary Card with quick check-in
        item {
            HomeHabitsSummaryCard(
                habitsState = habitsState,
                onOpenHabits = onOpenHabits,
                onToggleHabitToday = onToggleHabitToday,
                onIncrementHabitToday = onIncrementHabitToday
            )
        }

        // Side-by-side calm overview panels (Tasks & Money)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactTasksPanel(
                    stats = stats,
                    weeklyPoints = uiState.analytics.weeklyBreakdown,
                    onDownload = { pendingReportSector = ReportSector.TASKS },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                CompactMoneyPanel(
                    summary = uiState.expenseSummary,
                    currencySymbol = uiState.preferences.currencySymbol,
                    onOpenExpenses = onOpenExpenses,
                    onOpenTodayDetail = { onOpenDailyExpenseDetail(uiState.today.toIsoString()) },
                    onLogTransaction = onOpenNewExpense,
                    onDownload = { pendingReportSector = ReportSector.FINANCE },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }

        // Upcoming Tasks section right up high on the screen
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Upcoming",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${displayedUpcoming.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showTodayOnly,
                        onClick = { showTodayOnly = false },
                        label = { Text("All") },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = !showTodayOnly,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("dashboard_filter_all_upcoming")
                    )
                    FilterChip(
                        selected = showTodayOnly,
                        onClick = { showTodayOnly = true },
                        label = { Text("Today") },
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = showTodayOnly,
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.testTag("dashboard_filter_today_only")
                    )
                }
            }
        }

        if (displayedUpcoming.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (stats.total == 0) "Nothing scheduled" else "All caught up",
                    subtitle = "Add a task above for today or any upcoming date.",
                    actionLabel = "Add task",
                    onActionClick = onOpenNewTask,
                    showIllustration = false
                )
            }
        } else {
            items(displayedUpcoming, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onToggleComplete = { onToggleComplete(task) },
                    onEdit = { onEditTask(task) },
                    onSetTime = { onSetTaskTime(task) },
                    onSetAlarm = { onSetTaskAlarm(task) },
                    onPostpone = { onPostponeTask(task) },
                    onMarkMissed = { onMarkMissed(task) },
                    onDelete = { onDeleteTask(task) },
                    showDateBadge = task.dateIso != uiState.today.toIsoString()
                )
            }
        }

        // Quiet single-surface shortcuts for Routines & Notes
        item {
            UtilitiesListCard(
                activeRoutines = uiState.fixedActivities.count { it.isEnabled },
                totalRoutines = uiState.fixedActivities.size,
                autoAddEnabled = uiState.preferences.autoAddFixedActivitiesEnabled,
                notes = uiState.allNotes,
                onManageRoutines = onOpenFixedActivities,
                onApplyRoutines = onApplyFixedToToday,
                onOpenNotepad = onOpenNotepad,
                onNewNote = onOpenNewNote,
                onDownloadNotes = { pendingReportSector = ReportSector.NOTES_ROUTINES }
            )
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun CompactTasksPanel(
    stats: CompletionStats,
    weeklyPoints: List<DailyPerformancePoint>,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val maxDay = max(1, weeklyPoints.maxOfOrNull { it.total } ?: 1)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("dashboard_download_tasks_report")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Export tasks report",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStatColumn("Done", stats.completed.toString(), StatusCompleted)
                MiniStatColumn("Left", stats.pending.toString(), MaterialTheme.colorScheme.onSurface)
                MiniStatColumn("Miss", stats.missed.toString(), StatusMissed)
            }

            Spacer(modifier = Modifier.weight(1f))

            if (weeklyPoints.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp)
                        .height(34.dp)
                ) {
                    val slotW = size.width / weeklyPoints.size
                    val barW = (slotW * 0.48f).coerceAtMost(12.dp.toPx())
                    weeklyPoints.forEachIndexed { idx, pt ->
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        if (pt.total > 0) {
                            val totalH = (pt.total.toFloat() / maxDay.toFloat()) * size.height
                            val doneH = totalH * (pt.completed.toFloat() / pt.total.toFloat())
                            val restH = (totalH - doneH).coerceAtLeast(0f)
                            if (doneH > 0f) {
                                drawRoundRect(
                                    color = StatusCompleted,
                                    topLeft = Offset(left, size.height - doneH),
                                    size = Size(barW, doneH),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                            if (restH > 0f) {
                                drawRoundRect(
                                    color = trackColor.copy(alpha = 0.65f),
                                    topLeft = Offset(left, size.height - doneH - restH),
                                    size = Size(barW, restH),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatColumn(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CompactMoneyPanel(
    summary: ExpenseSummary,
    currencySymbol: String,
    onOpenExpenses: () -> Unit,
    onOpenTodayDetail: () -> Unit,
    onLogTransaction: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val earned = summary.currentMonthEarnedCents
    val spent = summary.currentMonthTotalCents
    val totalFlow = max(1L, earned + spent).toFloat()
    val earnRatio = (earned / totalFlow).coerceIn(0f, 1f)

    Surface(
        onClick = onOpenExpenses,
        modifier = modifier.testTag("dashboard_expense_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Money",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onDownload,
                    modifier = Modifier.testTag("dashboard_download_finance_report")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Export finance report",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("In", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "+${CurrencyFormatUtil.formatCents(earned, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
                        color = IncomeGreen,
                        maxLines = 1
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Out", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "-${CurrencyFormatUtil.formatCents(spent, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.SemiBold),
                        color = CostRose,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (earned > 0L) {
                    Box(modifier = Modifier.weight(earnRatio.coerceAtLeast(0.04f)).height(4.dp).background(IncomeGreen))
                }
                if (spent > 0L) {
                    Box(modifier = Modifier.weight((1f - earnRatio).coerceAtLeast(0.04f)).height(4.dp).background(CostRose))
                }
            }

            if (summary.budgetCents > 0L) {
                Text(
                    text = if (summary.isBudgetExceeded) {
                        "Over by ${CurrencyFormatUtil.formatCents(summary.budgetExceededByCents, currencySymbol)}"
                    } else {
                        "${CurrencyFormatUtil.formatCents(summary.remainingBudgetCents, currencySymbol)} left"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (summary.isBudgetExceeded) CostRose else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TextButton(
                    onClick = onOpenTodayDetail,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("dashboard_daily_detail_button")
                ) {
                    Text("Day", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onOpenExpenses,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("dashboard_open_expenses_button")
                ) {
                    Text("Ledger", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onLogTransaction,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("dashboard_log_expense_button")
                ) {
                    Text("Log", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun UtilitiesListCard(
    activeRoutines: Int,
    totalRoutines: Int,
    autoAddEnabled: Boolean,
    notes: List<Note>,
    onManageRoutines: () -> Unit,
    onApplyRoutines: () -> Unit,
    onOpenNotepad: () -> Unit,
    onNewNote: () -> Unit,
    onDownloadNotes: () -> Unit
) {
    val latestNote = notes.firstOrNull()
    val notesSubtitle = when {
        notes.isEmpty() -> "Quick notes and checklists"
        latestNote != null -> "${notes.size} saved · ${latestNote.displayTitle()}"
        else -> "${notes.size} saved"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Fixed daily routines row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onManageRoutines)
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                    .testTag("dashboard_fixed_routines_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Repeat,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily routines", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (totalRoutines == 0) "Auto-add repeating tasks"
                        else "$activeRoutines active · Auto ${if (autoAddEnabled) "on" else "off"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeRoutines > 0) {
                    TextButton(
                        onClick = onApplyRoutines,
                        modifier = Modifier.testTag("dashboard_apply_fixed_button")
                    ) { Text("Sync") }
                }
                TextButton(
                    onClick = onManageRoutines,
                    modifier = Modifier.testTag("dashboard_manage_fixed_button")
                ) { Text(if (totalRoutines == 0) "Set up" else "Edit") }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            // Notes row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNotepad)
                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                    .testTag("dashboard_notepad_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_open_notepad_button")
                ) {
                    Text("Notes", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = notesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onNewNote,
                    modifier = Modifier.testTag("dashboard_new_note_button")
                ) { Text("New") }
                IconButton(
                    onClick = onDownloadNotes,
                    modifier = Modifier.testTag("dashboard_download_notes_report")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Export notes report",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
