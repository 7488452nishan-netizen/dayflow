package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.Expense
import com.example.domain.model.Note
import com.example.domain.model.Task
import com.example.domain.model.TransactionType
import com.example.ui.components.AnimatedLaunchSplash
import com.example.ui.components.CalendarEventSheet
import com.example.ui.components.DailyExpenseDetailSheet
import com.example.ui.components.ExpenseBudgetDialog
import com.example.ui.components.ExpenseEditorSheet
import com.example.ui.components.FixedActivitiesSheet
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.PostponeTaskDialog
import com.example.ui.components.TaskAlarmDialog
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.TaskTimeDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DailyPlannerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.NotepadScreen
import com.example.ui.screens.PomodoroScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DayFlowTheme
import com.example.ui.viewmodel.DayFlowViewModel
import com.example.ui.viewmodel.HabitsViewModel
import com.example.ui.viewmodel.PomodoroViewModel
import com.example.util.DateTimeUtil
import com.example.util.LocalDay

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PLANNER = "planner"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_EXPENSES = "expenses"
const val ROUTE_NOTEPAD = "notepad"
const val ROUTE_FOCUS = "focus"
const val ROUTE_HABITS = "habits"

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabItem(ROUTE_DASHBOARD, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(ROUTE_CALENDAR, "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavTabItem(ROUTE_NOTEPAD, "Notes", Icons.Filled.EditNote, Icons.Outlined.EditNote),
    NavTabItem(ROUTE_EXPENSES, "Money", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavTabItem(ROUTE_SETTINGS, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as DayFlowApplication).container

        setContent {
            val viewModel: DayFlowViewModel = viewModel(
                factory = DayFlowViewModel.Factory(
                    taskRepository = appContainer.taskRepository,
                    expenseRepository = appContainer.expenseRepository,
                    noteRepository = appContainer.noteRepository,
                    fixedActivityRepository = appContainer.fixedActivityRepository,
                    preferencesRepository = appContainer.preferencesRepository,
                    reminderScheduler = appContainer.reminderScheduler,
                    habitRepository = appContainer.habitRepository,
                    habitReminderScheduler = appContainer.habitReminderScheduler
                )
            )
            val pomodoroViewModel: PomodoroViewModel = viewModel(
                factory = PomodoroViewModel.Factory(
                    context = applicationContext,
                    preferencesRepository = appContainer.preferencesRepository,
                    notificationHelper = appContainer.notificationHelper
                )
            )
            val habitsViewModel: HabitsViewModel = viewModel(
                factory = HabitsViewModel.Factory(
                    habitRepository = appContainer.habitRepository,
                    fixedActivityRepository = appContainer.fixedActivityRepository,
                    preferencesRepository = appContainer.preferencesRepository,
                    habitReminderScheduler = appContainer.habitReminderScheduler
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showLaunchSplash by rememberSaveable { mutableStateOf(true) }

            DayFlowTheme(themePreference = uiState.preferences.themePreference) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DayFlowAppRoot(
                        viewModel = viewModel,
                        pomodoroViewModel = pomodoroViewModel,
                        habitsViewModel = habitsViewModel
                    )
                    if (showLaunchSplash) {
                        AnimatedLaunchSplash(
                            onFinished = { showLaunchSplash = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DayFlowAppRoot(
    viewModel: DayFlowViewModel,
    pomodoroViewModel: PomodoroViewModel,
    habitsViewModel: HabitsViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pomodoroState by pomodoroViewModel.uiState.collectAsStateWithLifecycle()
    val habitsState by habitsViewModel.uiState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    var editorVisible by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var editorInitialDate by remember { mutableStateOf(DateTimeUtil.today()) }
    var postponingTask by remember { mutableStateOf<Task?>(null) }
    var timeEditingTask by remember { mutableStateOf<Task?>(null) }
    var alarmEditingTask by remember { mutableStateOf<Task?>(null) }
    var expenseEditorVisible by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var expenseInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var expenseInitialDate by remember { mutableStateOf(DateTimeUtil.today()) }
    var dailyDetailVisible by remember { mutableStateOf(false) }
    var fixedSheetVisible by remember { mutableStateOf(false) }
    var budgetDialogVisible by remember { mutableStateOf(false) }
    var noteEditorVisible by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<Note?>(null) }
    var eventSheetVisible by remember { mutableStateOf(false) }
    var editingEventTask by remember { mutableStateOf<Task?>(null) }
    var eventInitialDate by remember { mutableStateOf(DateTimeUtil.today()) }
    var eventInitialReminderEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        pomodoroViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        habitsViewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun openNewTask(date: LocalDay) {
        editingTask = null
        editorInitialDate = date
        editorVisible = true
    }

    fun openEditTask(task: Task) {
        editingTask = task
        editorInitialDate = LocalDay.fromIsoString(task.dateIso) ?: DateTimeUtil.today()
        editorVisible = true
    }

    fun openNewExpense(
        type: TransactionType = TransactionType.EXPENSE,
        date: LocalDay = DateTimeUtil.today()
    ) {
        editingExpense = null
        expenseInitialType = type
        expenseInitialDate = date
        expenseEditorVisible = true
    }

    fun openEditExpense(expense: Expense) {
        editingExpense = expense
        expenseInitialType = expense.transactionType
        expenseInitialDate = LocalDay.fromIsoString(expense.dateIso) ?: DateTimeUtil.today()
        expenseEditorVisible = true
    }

    fun openDailyDetail(dateIso: String) {
        viewModel.selectLedgerDate(dateIso)
        dailyDetailVisible = true
    }

    fun openNewNote() {
        editingNote = null
        noteEditorVisible = true
    }

    fun openEditNote(note: Note) {
        editingNote = note
        noteEditorVisible = true
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openNewEvent(date: LocalDay, enableReminder: Boolean = false) {
        editingEventTask = null
        eventInitialDate = date
        eventInitialReminderEnabled = enableReminder
        eventSheetVisible = true
    }

    fun openEditEvent(task: Task) {
        editingEventTask = task
        eventInitialDate = LocalDay.fromIsoString(task.dateIso) ?: DateTimeUtil.today()
        eventInitialReminderEnabled = task.reminderEnabled
        eventSheetVisible = true
    }

    fun openExpensesScreen() {
        navigateToTab(ROUTE_EXPENSES)
    }

    fun openNotepadScreen() {
        navigateToTab(ROUTE_NOTEPAD)
    }

    fun openPlannerScreen() {
        navController.navigate(ROUTE_PLANNER) {
            launchSingleTop = true
        }
    }

    fun openAnalyticsScreen() {
        navController.navigate(ROUTE_ANALYTICS) {
            launchSingleTop = true
        }
    }

    fun openFocusScreen() {
        navController.navigate(ROUTE_FOCUS) {
            launchSingleTop = true
        }
    }

    fun openHabitsScreen() {
        navController.navigate(ROUTE_HABITS) {
            launchSingleTop = true
        }
    }

    if (editorVisible) {
        TaskEditorSheet(
            existingTask = editingTask,
            initialDate = editorInitialDate,
            defaultReminderMinutes = uiState.preferences.defaultReminderMinutesBefore,
            allSuggestions = uiState.suggestions,
            allActivitySuggestions = uiState.allActivitySuggestions,
            onDismiss = { editorVisible = false },
            onSave = { saved, alsoSaveAsFixed -> viewModel.saveTask(saved, alsoSaveAsFixed) },
            onDelete = { toDelete -> viewModel.deleteTask(toDelete) }
        )
    }

    if (expenseEditorVisible) {
        ExpenseEditorSheet(
            existingExpense = editingExpense,
            currencySymbol = uiState.preferences.currencySymbol,
            suggestions = uiState.expenseSuggestions,
            initialType = expenseInitialType,
            initialDate = expenseInitialDate,
            onDismiss = { expenseEditorVisible = false },
            onSave = { saved -> viewModel.saveExpense(saved) },
            onDelete = { toDelete -> viewModel.deleteExpense(toDelete) }
        )
    }

    if (dailyDetailVisible) {
        DailyExpenseDetailSheet(
            ledger = uiState.dailyLedgerDetail,
            currencySymbol = uiState.preferences.currencySymbol,
            onChangeDate = { day -> viewModel.selectLedgerDate(day.toIsoString()) },
            onAddTransaction = { type, day ->
                dailyDetailVisible = false
                openNewExpense(type, day)
            },
            onEditExpense = { expense ->
                dailyDetailVisible = false
                openEditExpense(expense)
            },
            onDeleteExpense = { expense -> viewModel.deleteExpense(expense) },
            onDismiss = { dailyDetailVisible = false }
        )
    }

    if (fixedSheetVisible) {
        FixedActivitiesSheet(
            fixedActivities = uiState.fixedActivities,
            allSuggestions = uiState.allActivitySuggestions,
            autoAddEnabled = uiState.preferences.autoAddFixedActivitiesEnabled,
            onToggleAutoAdd = { viewModel.setAutoAddFixedActivitiesEnabled(it) },
            onSaveActivity = { viewModel.saveFixedActivity(it) },
            onPinSuggestion = { viewModel.pinSuggestionAsFixedActivity(it) },
            onToggleEnabled = { viewModel.toggleFixedActivityEnabled(it) },
            onDeleteActivity = { viewModel.deleteFixedActivity(it) },
            onApplyAllToToday = { viewModel.applyFixedActivitiesForDate(uiState.today) },
            onDismiss = { fixedSheetVisible = false }
        )
    }

    if (noteEditorVisible) {
        NoteEditorSheet(
            existingNote = editingNote,
            onDismiss = { noteEditorVisible = false },
            onSave = { saved -> viewModel.saveNote(saved) },
            onDelete = { toDelete -> viewModel.deleteNote(toDelete) }
        )
    }

    if (eventSheetVisible) {
        CalendarEventSheet(
            existingTask = editingEventTask,
            initialDate = eventInitialDate,
            initialReminderEnabled = eventInitialReminderEnabled,
            defaultReminderMinutes = uiState.preferences.defaultReminderMinutesBefore,
            onDismiss = { eventSheetVisible = false },
            onSave = { saved -> viewModel.saveTask(saved, false) },
            onDelete = { toDelete -> viewModel.deleteTask(toDelete) }
        )
    }

    if (budgetDialogVisible) {
        ExpenseBudgetDialog(
            currentBudgetCents = uiState.preferences.monthlyBudgetCents,
            currentCurrency = uiState.preferences.currencySymbol,
            currentSavingsGoalCents = uiState.preferences.monthlySavingsGoalCents,
            onDismiss = { budgetDialogVisible = false },
            onSave = { budgetCents, currency, savingsGoalCents ->
                viewModel.setBudgetAndSavings(
                    currencySymbol = currency,
                    budgetCents = budgetCents,
                    savingsGoalCents = savingsGoalCents
                )
            }
        )
    }

    postponingTask?.let { taskToPostpone ->
        PostponeTaskDialog(
            task = taskToPostpone,
            onDismiss = { postponingTask = null },
            onPostponeTo = { targetDate ->
                viewModel.postponeTask(taskToPostpone, targetDate)
                postponingTask = null
            }
        )
    }

    timeEditingTask?.let { taskForTime ->
        TaskTimeDialog(
            task = taskForTime,
            onDismiss = { timeEditingTask = null },
            onSaveTime = { startMin, endMin ->
                viewModel.updateTaskTime(taskForTime, startMin, endMin)
                timeEditingTask = null
            }
        )
    }

    alarmEditingTask?.let { taskForAlarm ->
        TaskAlarmDialog(
            task = taskForAlarm,
            defaultReminderMinutes = uiState.preferences.defaultReminderMinutesBefore,
            onDismiss = { alarmEditingTask = null },
            onSaveAlarm = { enabled, type, customMin, leadMin ->
                viewModel.updateTaskAlarm(taskForAlarm, enabled, type, customMin, leadMin)
                alarmEditingTask = null
            }
        )
    }

    val showFab = currentRoute in listOf(
        ROUTE_DASHBOARD,
        ROUTE_PLANNER,
        ROUTE_CALENDAR,
        ROUTE_EXPENSES,
        ROUTE_NOTEPAD
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (showFab) {
                    FloatingActionButton(
                        onClick = {
                            when (currentRoute) {
                                ROUTE_EXPENSES -> openNewExpense()
                                ROUTE_NOTEPAD -> openNewNote()
                                ROUTE_CALENDAR -> openNewEvent(uiState.calendarSelectedDate, enableReminder = false)
                                else -> {
                                    val defaultDate = when (currentRoute) {
                                        ROUTE_PLANNER -> uiState.plannerDate
                                        else -> uiState.today
                                    }
                                    openNewTask(defaultDate)
                                }
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag(
                            when (currentRoute) {
                                ROUTE_EXPENSES -> "main_add_expense_fab"
                                ROUTE_NOTEPAD -> "main_add_note_fab"
                                ROUTE_CALENDAR -> "main_add_event_fab"
                                else -> "main_add_task_fab"
                            }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = when (currentRoute) {
                                ROUTE_EXPENSES -> "Log new expense"
                                ROUTE_NOTEPAD -> "Create new note"
                                ROUTE_CALENDAR -> "Add calendar event"
                                else -> "Create new task"
                            }
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            thickness = 1.dp
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            NAV_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 1000.dp)
                        .align(Alignment.Top)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            onOpenNewTask = { openNewTask(uiState.today) },
                            onOpenExpenses = { openExpensesScreen() },
                            onOpenDailyExpenseDetail = { dateIso -> openDailyDetail(dateIso) },
                            onOpenNewExpense = { openNewExpense() },
                            onOpenNotepad = { openNotepadScreen() },
                            onOpenNewNote = { openNewNote() },
                            onOpenPlanner = { openPlannerScreen() },
                            onOpenAnalytics = { openAnalyticsScreen() },
                            onOpenFocus = { openFocusScreen() },
                            onOpenHabits = { openHabitsScreen() },
                            onOpenNewEvent = { openNewEvent(uiState.today, enableReminder = false) },
                            pomodoroState = pomodoroState,
                            habitsState = habitsState,
                            onToggleHabitToday = { habitsViewModel.toggleToday(it) },
                            onIncrementHabitToday = { habit, delta -> habitsViewModel.incrementToday(habit, delta) },
                            onOpenFixedActivities = { fixedSheetVisible = true },
                            onApplyFixedToToday = { viewModel.applyFixedActivitiesForDate(uiState.today) },
                            onDownloadReportPng = { uri, sector -> viewModel.exportReportPng(context, uri, sector) },
                            onDownloadReportCsv = { uri, sector -> viewModel.exportSectorCsv(context, uri, sector) },
                            onDownloadMonthlyXlsx = { uri -> viewModel.exportMonthlyXlsx(context, uri) },
                            onQuickAdd = { title, targetDate, cat, prio, startMin, alarmOn, alarmMin, saveAsFixed ->
                                viewModel.quickAddTask(
                                    title = title,
                                    date = targetDate,
                                    startMinute = startMin,
                                    priority = prio,
                                    category = cat,
                                    reminderEnabled = alarmOn,
                                    alarmMinute = alarmMin,
                                    saveAsFixed = saveAsFixed
                                )
                            },
                            onToggleComplete = { viewModel.toggleTaskComplete(it) },
                            onEditTask = { openEditTask(it) },
                            onSetTaskTime = { timeEditingTask = it },
                            onSetTaskAlarm = { alarmEditingTask = it },
                            onPostponeTask = { postponingTask = it },
                            onMarkMissed = { viewModel.markTaskMissed(it) },
                            onDeleteTask = { viewModel.deleteTask(it) }
                        )
                    }

                    composable(ROUTE_PLANNER) {
                        DailyPlannerScreen(
                            uiState = uiState,
                            onSelectDate = { viewModel.selectPlannerDate(it) },
                            onSelectPriorityFilter = { viewModel.setPlannerPriorityFilter(it) },
                            onOpenNewTaskForDate = { openNewTask(it) },
                            onQuickAddUnscheduled = { title, date ->
                                viewModel.quickAddTask(title = title, date = date)
                            },
                            onToggleComplete = { viewModel.toggleTaskComplete(it) },
                            onEditTask = { openEditTask(it) },
                            onSetTaskTime = { timeEditingTask = it },
                            onSetTaskAlarm = { alarmEditingTask = it },
                            onPostponeTask = { postponingTask = it },
                            onMarkMissed = { viewModel.markTaskMissed(it) },
                            onDeleteTask = { viewModel.deleteTask(it) }
                        )
                    }

                    composable(ROUTE_CALENDAR) {
                        CalendarScreen(
                            uiState = uiState,
                            onChangeMonth = { viewModel.changeCalendarMonth(it) },
                            onJumpToToday = { viewModel.jumpCalendarToToday() },
                            onSelectDate = { viewModel.selectCalendarDate(it) },
                            onSelectFilter = { viewModel.setCalendarFilter(it) },
                            onAddTaskForDate = { openNewEvent(it, enableReminder = false) },
                            onAddReminderForDate = { openNewEvent(it, enableReminder = true) },
                            onOpenTimeline = { openPlannerScreen() },
                            onToggleComplete = { viewModel.toggleTaskComplete(it) },
                            onEditTask = { openEditEvent(it) },
                            onSetTaskTime = { timeEditingTask = it },
                            onSetTaskAlarm = { alarmEditingTask = it },
                            onPostponeTask = { postponingTask = it },
                            onMarkMissed = { viewModel.markTaskMissed(it) },
                            onDeleteTask = { viewModel.deleteTask(it) }
                        )
                    }

                    composable(ROUTE_ANALYTICS) {
                        AnalyticsScreen(
                            uiState = uiState,
                            onOpenNewTask = { openNewTask(uiState.today) },
                            onOpenExpenses = { openExpensesScreen() },
                            onDownloadReportPng = { uri, sector -> viewModel.exportReportPng(context, uri, sector) },
                            onDownloadMonthlyXlsx = { uri -> viewModel.exportMonthlyXlsx(context, uri) }
                        )
                    }

                    composable(ROUTE_EXPENSES) {
                        ExpensesScreen(
                            uiState = uiState,
                            onBack = null,
                            onChangeMonth = { viewModel.changeExpenseMonth(it) },
                            onJumpToCurrentMonth = { viewModel.jumpExpenseToCurrentMonth() },
                            onSelectCategoryFilter = { viewModel.setExpenseCategoryFilter(it) },
                            onSelectTypeFilter = { viewModel.setExpenseTypeFilter(it) },
                            onOpenDailyDetail = { dateIso -> openDailyDetail(dateIso) },
                            onAddExpense = { type -> openNewExpense(type) },
                            onEditExpense = { openEditExpense(it) },
                            onDeleteExpense = { viewModel.deleteExpense(it) },
                            onOpenBudgetSettings = { budgetDialogVisible = true },
                            onSelectMonth = { y, m -> viewModel.selectExpenseMonth(y, m) },
                            onDownloadReportPng = { uri, sector -> viewModel.exportReportPng(context, uri, sector) },
                            onDownloadMonthlyXlsx = { uri -> viewModel.exportMonthlyXlsx(context, uri) }
                        )
                    }

                    composable(ROUTE_NOTEPAD) {
                        NotepadScreen(
                            uiState = uiState,
                            onBack = null,
                            onSearchQueryChange = { viewModel.setNoteSearchQuery(it) },
                            onSelectCategoryFilter = { viewModel.setNoteCategoryFilter(it) },
                            onAddNote = { openNewNote() },
                            onEditNote = { openEditNote(it) },
                            onTogglePin = { viewModel.toggleNotePin(it) },
                            onDeleteNote = { viewModel.deleteNote(it) }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            canScheduleExactAlarms = viewModel.canScheduleExactAlarms(),
                            pendingRestore = pendingRestore,
                            onSetTheme = { viewModel.setThemePreference(it) },
                            onSetNotificationsEnabled = { viewModel.setNotificationsEnabled(it) },
                            onSetDefaultReminderMinutes = { viewModel.setDefaultReminderMinutes(it) },
                            onSetWeekStartsMonday = { viewModel.setWeekStartsOnMonday(it) },
                            onSetAutoMarkMissed = { viewModel.setAutoMarkMissed(it) },
                            onSetAutoAddFixedActivities = { viewModel.setAutoAddFixedActivitiesEnabled(it) },
                            onOpenFixedActivitiesManager = { fixedSheetVisible = true },
                            onPinSuggestedDailyTask = { viewModel.pinSuggestionAsFixedActivity(it) },
                            onOpenBudgetSettings = { budgetDialogVisible = true },
                            onExportMonthlyXlsx = { uri -> viewModel.exportMonthlyXlsx(context, uri) },
                            onExportJsonBackup = { uri -> viewModel.exportJsonBackup(context, uri) },
                            onExportCsv = { uri -> viewModel.exportCsvTasks(context, uri) },
                            onExportExpensesCsv = { uri -> viewModel.exportCsvExpenses(context, uri) },
                            onExportNotesCsv = { uri -> viewModel.exportCsvNotes(context, uri) },
                            onSelectRestoreFile = { uri -> viewModel.prepareRestoreFromUri(context, uri) },
                            onConfirmRestore = { replace -> viewModel.confirmRestore(replace) },
                            onDismissRestore = { viewModel.dismissRestorePreview() },
                            onOpenPlanner = { openPlannerScreen() },
                            onOpenAnalytics = { openAnalyticsScreen() },
                            onOpenFocus = { openFocusScreen() },
                            onOpenHabits = { openHabitsScreen() }
                        )
                    }

                    composable(ROUTE_FOCUS) {
                        PomodoroScreen(
                            pomodoroState = pomodoroState,
                            allTasks = uiState.allTasks,
                            onBack = { navController.popBackStack() },
                            onSelectPhase = { pomodoroViewModel.selectPhase(it) },
                            onToggleStartPause = { pomodoroViewModel.toggleStartPause() },
                            onReset = { pomodoroViewModel.reset() },
                            onSkip = { pomodoroViewModel.skipPhase() },
                            onAddFiveMinutes = { pomodoroViewModel.addFiveMinutes() },
                            onLinkTask = { id, title -> pomodoroViewModel.linkTask(id, title) },
                            onCompleteLinkedTask = { viewModel.toggleTaskComplete(it) },
                            onSaveSettings = { pomodoroViewModel.saveSettings(it) },
                            onClearHistory = { pomodoroViewModel.clearHistory() }
                        )
                    }

                    composable(ROUTE_HABITS) {
                        HabitsScreen(
                            habitsState = habitsState,
                            onBack = { navController.popBackStack() },
                            onSelectFilter = { habitsViewModel.setFilter(it) },
                            onSaveHabit = { habitsViewModel.saveHabit(it) },
                            onDeleteHabit = { habitsViewModel.deleteHabit(it) },
                            onToggleToday = { habitsViewModel.toggleToday(it) },
                            onIncrementToday = { habit, delta -> habitsViewModel.incrementToday(habit, delta) },
                            onToggleSkipToday = { habitsViewModel.toggleSkipToday(it) },
                            onCyclePastDay = { habit, dateIso -> habitsViewModel.cyclePastDay(habit, dateIso) },
                            onImportRoutines = { habitsViewModel.importRoutines(it) }
                        )
                    }
                }
            }
        }
    }
}
