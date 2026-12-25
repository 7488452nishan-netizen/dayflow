package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.DayFlowBackupData
import com.example.data.backup.MonthlyWorkbookSnapshot
import com.example.data.backup.MonthlyXlsxExporter
import com.example.data.backup.ReportExporter
import com.example.data.backup.ReportSector
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.ExpenseRepository
import com.example.data.repository.FixedActivityRepository
import com.example.data.repository.HabitRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.TaskRepository
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.AnalyticsReport
import com.example.domain.model.CompletionStats
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.DailyLedgerSummary
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseSuggestion
import com.example.domain.model.ExpenseSummary
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitLog
import com.example.domain.model.IncomeSource
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.domain.model.TaskSuggestion
import com.example.domain.model.ThemePreference
import com.example.domain.model.TransactionType
import com.example.domain.model.UserPreferences
import com.example.reminders.HabitReminderScheduler
import com.example.reminders.TaskReminderScheduler
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class CalendarFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    COMPLETED("Completed"),
    MISSED("Missed")
}

enum class PlannerPriorityFilter(val label: String) {
    ALL("All"),
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    fun matches(priority: TaskPriority): Boolean = when (this) {
        ALL -> true
        HIGH -> priority == TaskPriority.HIGH || priority == TaskPriority.URGENT
        MEDIUM -> priority == TaskPriority.MEDIUM
        LOW -> priority == TaskPriority.LOW
    }
}

enum class ExpenseTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Cost"),
    INCOME("Earn")
}

data class PendingRestorePreview(
    val tasks: List<Task>,
    val expenses: List<Expense>,
    val notes: List<Note> = emptyList(),
    val fixedActivities: List<FixedActivity> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val fileNameLabel: String
)

data class DayFlowUiState(
    val allTasks: List<Task> = emptyList(),
    val allExpenses: List<Expense> = emptyList(),
    val allNotes: List<Note> = emptyList(),
    val fixedActivities: List<FixedActivity> = emptyList(),
    val allActivitySuggestions: List<ActivitySuggestionItem> = emptyList(),
    val noteSearchQuery: String = "",
    val noteCategoryFilter: NoteCategory? = null,
    val filteredNotes: List<Note> = emptyList(),
    val today: LocalDay = DateTimeUtil.today(),
    val plannerDate: LocalDay = DateTimeUtil.today(),
    val calendarSelectedDate: LocalDay = DateTimeUtil.today(),
    val calendarYear: Int = DateTimeUtil.today().year,
    val calendarMonth: Int = DateTimeUtil.today().month,
    val calendarFilter: CalendarFilter = CalendarFilter.ALL,
    val plannerPriorityFilter: PlannerPriorityFilter = PlannerPriorityFilter.ALL,
    val expenseSelectedYear: Int = DateTimeUtil.today().year,
    val expenseSelectedMonth: Int = DateTimeUtil.today().month,
    val expenseCategoryFilter: ExpenseCategory? = null,
    val expenseTypeFilter: ExpenseTypeFilter = ExpenseTypeFilter.ALL,
    val selectedLedgerDateIso: String = DateTimeUtil.today().toIsoString(),
    val dailyLedgerDetail: DailyLedgerSummary = DailyLedgerSummary(
        dateIso = DateTimeUtil.today().toIsoString(),
        earnedCents = 0L,
        spentCents = 0L,
        items = emptyList()
    ),
    val filteredMonthExpenses: List<Expense> = emptyList(),
    val expenseSummary: ExpenseSummary = ExpenseSummary(),
    val expenseSuggestions: List<ExpenseSuggestion> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val todayStats: CompletionStats = CompletionStats(),
    val upcomingTodayTasks: List<Task> = emptyList(),
    val upcomingAllTasks: List<Task> = emptyList(),
    val plannerScheduledTasks: List<Task> = emptyList(),
    val plannerUnscheduledTasks: List<Task> = emptyList(),
    val calendarTasksForSelectedDate: List<Task> = emptyList(),
    val tasksByDateMap: Map<String, List<Task>> = emptyMap(),
    val suggestions: List<TaskSuggestion> = emptyList(),
    val analytics: AnalyticsReport = AnalyticsReport(),
    val isLoading: Boolean = true
)

class DayFlowViewModel(
    private val taskRepository: TaskRepository,
    private val expenseRepository: ExpenseRepository,
    private val noteRepository: NoteRepository,
    private val fixedActivityRepository: FixedActivityRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: TaskReminderScheduler,
    private val habitRepository: HabitRepository? = null,
    private val habitReminderScheduler: HabitReminderScheduler? = null
) : ViewModel() {

    private val _plannerDate = MutableStateFlow(DateTimeUtil.today())
    private val _calendarSelectedDate = MutableStateFlow(DateTimeUtil.today())
    private val _calendarMonth = MutableStateFlow(DateTimeUtil.today().year to DateTimeUtil.today().month)
    private val _calendarFilter = MutableStateFlow(CalendarFilter.ALL)
    private val _plannerPriorityFilter = MutableStateFlow(PlannerPriorityFilter.ALL)
    private val _expenseMonth = MutableStateFlow(DateTimeUtil.today().year to DateTimeUtil.today().month)
    private val _expenseCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val _expenseTypeFilter = MutableStateFlow(ExpenseTypeFilter.ALL)
    private val _selectedLedgerDateIso = MutableStateFlow(DateTimeUtil.today().toIsoString())
    private val _noteSearchQuery = MutableStateFlow("")
    private val _noteCategoryFilter = MutableStateFlow<NoteCategory?>(null)

    private val _pendingRestore = MutableStateFlow<PendingRestorePreview?>(null)
    val pendingRestore: StateFlow<PendingRestorePreview?> = _pendingRestore.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private data class ExpenseUiInputs(
        val expenses: List<Expense>,
        val selectedMonth: Pair<Int, Int>,
        val categoryFilter: ExpenseCategory?,
        val typeFilter: ExpenseTypeFilter,
        val ledgerDateIso: String
    )

    private data class NoteUiInputs(
        val notes: List<Note>,
        val searchQuery: String,
        val categoryFilter: NoteCategory?
    )

    private val expenseInputsFlow = combine(
        expenseRepository.allExpenses,
        _expenseMonth,
        _expenseCategoryFilter,
        _expenseTypeFilter,
        _selectedLedgerDateIso
    ) { expenses, monthPair, categoryFilter, typeFilter, ledgerDateIso ->
        ExpenseUiInputs(
            expenses = expenses,
            selectedMonth = monthPair,
            categoryFilter = categoryFilter,
            typeFilter = typeFilter,
            ledgerDateIso = ledgerDateIso
        )
    }

    private val noteAndFixedInputsFlow = combine(
        noteRepository.allNotes,
        _noteSearchQuery,
        _noteCategoryFilter,
        fixedActivityRepository.allFixedActivities
    ) { notes, query, categoryFilter, fixed ->
        NoteUiInputs(notes, query, categoryFilter) to fixed
    }

    val uiState: StateFlow<DayFlowUiState> = combine(
        taskRepository.allTasks,
        preferencesRepository.preferencesFlow,
        _plannerDate,
        _calendarSelectedDate,
        _calendarMonth,
        _calendarFilter,
        _plannerPriorityFilter,
        expenseInputsFlow,
        noteAndFixedInputsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tasks = values[0] as List<Task>
        val prefs = values[1] as UserPreferences
        val plannerDate = values[2] as LocalDay
        val calendarSelected = values[3] as LocalDay
        @Suppress("UNCHECKED_CAST")
        val calMonth = values[4] as Pair<Int, Int>
        val calFilter = values[5] as CalendarFilter
        val plannerPriorityFilter = values[6] as PlannerPriorityFilter
        val expInputs = values[7] as ExpenseUiInputs
        @Suppress("UNCHECKED_CAST")
        val noteFixedPair = values[8] as Pair<NoteUiInputs, List<FixedActivity>>
        val noteInputs = noteFixedPair.first
        val fixedActivities = noteFixedPair.second

        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()
        val plannerIso = plannerDate.toIsoString()
        val calSelectedIso = calendarSelected.toIsoString()
        val nowMinute = DateTimeUtil.currentMinuteOfDay()

        val byDate = tasks.groupBy { it.dateIso }
        val todayTasks = byDate[todayIso].orEmpty()

        val todayStats = CompletionStats(
            total = todayTasks.size,
            completed = todayTasks.count { it.status == TaskStatus.COMPLETED },
            pending = todayTasks.count { it.status == TaskStatus.PENDING },
            missed = todayTasks.count { it.status == TaskStatus.MISSED }
        )

        val upcomingToday = todayTasks
            .filter { it.status == TaskStatus.PENDING }
            .sortedWith(
                compareBy<Task> { it.startMinute == null }
                    .thenBy { it.startMinute ?: Int.MAX_VALUE }
                    .thenByDescending { it.priority.sortOrder }
            )
            .let { pending ->
                val futureOrCurrent = pending.filter { t ->
                    t.startMinute == null || (t.endMinute ?: (t.startMinute + 30)) >= nowMinute
                }
                futureOrCurrent.ifEmpty { pending }
            }

        val upcomingAll = tasks
            .filter { it.status == TaskStatus.PENDING && it.dateIso >= todayIso }
            .sortedWith(
                compareBy<Task> { it.dateIso }
                    .thenBy { it.startMinute == null }
                    .thenBy { it.startMinute ?: Int.MAX_VALUE }
                    .thenByDescending { it.priority.sortOrder }
            )

        val plannerTasks = byDate[plannerIso].orEmpty()
            .filter { plannerPriorityFilter.matches(it.priority) }
        val plannerScheduled = plannerTasks
            .filter { it.startMinute != null }
            .sortedWith(compareBy<Task> { it.startMinute }.thenBy { it.endMinute ?: it.startMinute })
        val plannerUnscheduled = plannerTasks
            .filter { it.startMinute == null }
            .sortedWith(compareBy<Task> { it.status == TaskStatus.COMPLETED }.thenByDescending { it.priority.sortOrder })

        val calDayTasks = byDate[calSelectedIso].orEmpty().let { list ->
            when (calFilter) {
                CalendarFilter.ALL -> list
                CalendarFilter.PENDING -> list.filter { it.status == TaskStatus.PENDING }
                CalendarFilter.COMPLETED -> list.filter { it.status == TaskStatus.COMPLETED }
                CalendarFilter.MISSED -> list.filter { it.status == TaskStatus.MISSED }
            }
        }

        val suggestions = taskRepository.buildSuggestions(tasks)
        val combinedActivitySuggestions = fixedActivityRepository.buildCombinedSuggestions(
            fixedActivities = fixedActivities,
            historySuggestions = suggestions
        )
        val analytics = taskRepository.computeAnalytics(tasks, prefs.weekStartsOnMonday)

        val expYear = expInputs.selectedMonth.first
        val expMonth = expInputs.selectedMonth.second
        val expMonthPrefix = String.format(Locale.US, "%04d-%02d-", expYear, expMonth)
        val monthExpenses = expInputs.expenses
            .filter { it.dateIso.startsWith(expMonthPrefix) }
            .filter { item ->
                when (expInputs.typeFilter) {
                    ExpenseTypeFilter.ALL -> true
                    ExpenseTypeFilter.EXPENSE -> item.isExpense
                    ExpenseTypeFilter.INCOME -> item.isIncome
                }
            }
            .filter { item ->
                expInputs.categoryFilter == null || (item.isExpense && item.category == expInputs.categoryFilter)
            }
        val expenseSummary = expenseRepository.computeSummary(
            expenses = expInputs.expenses,
            selectedYear = expYear,
            selectedMonth = expMonth,
            budgetCents = prefs.monthlyBudgetCents,
            weekStartsOnMonday = prefs.weekStartsOnMonday,
            savingsGoalCents = prefs.monthlySavingsGoalCents
        )
        val dailyLedgerDetail = expenseRepository.getDailyLedgerForDate(
            expenses = expInputs.expenses,
            dateIso = expInputs.ledgerDateIso
        )
        val expenseSuggestions = expenseRepository.buildSuggestions(expInputs.expenses)

        val filteredNotes = noteRepository.filterNotes(
            notes = noteInputs.notes,
            query = noteInputs.searchQuery,
            categoryFilter = noteInputs.categoryFilter
        )

        DayFlowUiState(
            allTasks = tasks,
            allExpenses = expInputs.expenses,
            allNotes = noteInputs.notes,
            fixedActivities = fixedActivities,
            allActivitySuggestions = combinedActivitySuggestions,
            noteSearchQuery = noteInputs.searchQuery,
            noteCategoryFilter = noteInputs.categoryFilter,
            filteredNotes = filteredNotes,
            today = today,
            plannerDate = plannerDate,
            calendarSelectedDate = calendarSelected,
            calendarYear = calMonth.first,
            calendarMonth = calMonth.second,
            calendarFilter = calFilter,
            plannerPriorityFilter = plannerPriorityFilter,
            expenseSelectedYear = expYear,
            expenseSelectedMonth = expMonth,
            expenseCategoryFilter = expInputs.categoryFilter,
            expenseTypeFilter = expInputs.typeFilter,
            selectedLedgerDateIso = expInputs.ledgerDateIso,
            dailyLedgerDetail = dailyLedgerDetail,
            filteredMonthExpenses = monthExpenses,
            expenseSummary = expenseSummary,
            expenseSuggestions = expenseSuggestions,
            preferences = prefs,
            todayStats = todayStats,
            upcomingTodayTasks = upcomingToday,
            upcomingAllTasks = upcomingAll,
            plannerScheduledTasks = plannerScheduled,
            plannerUnscheduledTasks = plannerUnscheduled,
            calendarTasksForSelectedDate = calDayTasks,
            tasksByDateMap = byDate,
            suggestions = suggestions,
            analytics = analytics,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DayFlowUiState()
    )

    init {
        refreshOverdueTasks()
        ensureAutoFixedActivitiesForToday()
    }

    fun refreshOverdueTasks() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.evaluateOverdueTasks(prefs.autoMarkMissedEnabled)
        }
    }

    fun ensureAutoFixedActivitiesForToday(showSnackbarIfNone: Boolean = false) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (!prefs.autoAddFixedActivitiesEnabled) return@launch
            val today = DateTimeUtil.today()
            val addedCount = addMissingFixedActivitiesToDate(today, prefs)
            if (addedCount > 0) {
                _snackbarMessages.emit(
                    "Auto-added $addedCount fixed daily task${if (addedCount == 1) "" else "s"} for today"
                )
            } else if (showSnackbarIfNone) {
                _snackbarMessages.emit("All active daily tasks are already scheduled for today")
            }
        }
    }

    private suspend fun addMissingFixedActivitiesToDate(
        date: LocalDay,
        prefs: UserPreferences
    ): Int {
        val fixed = fixedActivityRepository.getAllOneShot()
        val dateIso = date.toIsoString()
        val existingOnDate = taskRepository.getAllTasksOneShot().filter { it.dateIso == dateIso }
        val toAdd = fixedActivityRepository.pendingActivitiesForDate(fixed, existingOnDate)
        toAdd.forEach { routine ->
            taskRepository.createQuickTask(
                title = routine.title,
                dateIso = dateIso,
                startMinute = routine.defaultStartMinute,
                endMinute = routine.defaultEndMinute,
                priority = routine.priority,
                category = routine.category,
                reminderEnabled = routine.reminderEnabled,
                reminderMinutesBefore = prefs.defaultReminderMinutesBefore,
                reminderType = ReminderType.ALARM,
                alarmMinute = routine.defaultStartMinute,
                notificationsEnabled = prefs.notificationsEnabled
            )
        }
        return toAdd.size
    }

    fun selectPlannerDate(day: LocalDay) {
        _plannerDate.value = day
    }

    fun selectCalendarDate(day: LocalDay) {
        _calendarSelectedDate.value = day
        _calendarMonth.value = day.year to day.month
    }

    fun changeCalendarMonth(deltaMonths: Int) {
        val (curYear, curMonth) = _calendarMonth.value
        _calendarMonth.value = DateTimeUtil.addMonths(curYear, curMonth, deltaMonths)
    }

    fun jumpCalendarToToday() {
        val today = DateTimeUtil.today()
        _calendarSelectedDate.value = today
        _calendarMonth.value = today.year to today.month
    }

    fun setCalendarFilter(filter: CalendarFilter) {
        _calendarFilter.value = filter
    }

    fun setPlannerPriorityFilter(filter: PlannerPriorityFilter) {
        _plannerPriorityFilter.value = filter
    }

    // Fixed Daily Activities Actions
    fun saveFixedActivity(activity: FixedActivity) {
        val clean = activity.title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            fixedActivityRepository.upsert(activity.copy(title = clean))
            if (prefs.autoAddFixedActivitiesEnabled && activity.isEnabled) {
                addMissingFixedActivitiesToDate(DateTimeUtil.today(), prefs)
            }
            _snackbarMessages.emit("Saved daily task \"$clean\"")
        }
    }

    fun pinSuggestionAsFixedActivity(item: ActivitySuggestionItem) {
        val clean = item.title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            fixedActivityRepository.create(
                title = clean,
                category = item.category,
                priority = item.priority,
                defaultStartMinute = item.typicalStartMinute,
                defaultEndMinute = item.typicalEndMinute,
                reminderEnabled = item.reminderEnabled
            )
            if (prefs.autoAddFixedActivitiesEnabled) {
                addMissingFixedActivitiesToDate(DateTimeUtil.today(), prefs)
            }
            _snackbarMessages.emit("Fixed \"$clean\" for automatic daily add")
        }
    }

    fun toggleFixedActivityEnabled(activity: FixedActivity) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            fixedActivityRepository.toggleEnabled(activity)
            if (!activity.isEnabled && prefs.autoAddFixedActivitiesEnabled) {
                addMissingFixedActivitiesToDate(DateTimeUtil.today(), prefs)
            }
        }
    }

    fun deleteFixedActivity(activity: FixedActivity) {
        viewModelScope.launch {
            fixedActivityRepository.delete(activity.id)
            _snackbarMessages.emit("Removed daily activity \"${activity.title}\"")
        }
    }

    fun applyFixedActivitiesForDate(date: LocalDay = DateTimeUtil.today()) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val fixed = fixedActivityRepository.getAllOneShot()
            val dateIso = date.toIsoString()
            val existingToday = taskRepository.getAllTasksOneShot().filter { it.dateIso == dateIso }
            val toAdd = fixedActivityRepository.pendingActivitiesForDate(fixed, existingToday)
            if (toAdd.isEmpty()) {
                _snackbarMessages.emit("All active daily routines are already added")
                return@launch
            }
            toAdd.forEach { routine ->
                taskRepository.createQuickTask(
                    title = routine.title,
                    dateIso = dateIso,
                    startMinute = routine.defaultStartMinute,
                    endMinute = routine.defaultEndMinute,
                    priority = routine.priority,
                    category = routine.category,
                    reminderEnabled = routine.reminderEnabled,
                    reminderMinutesBefore = prefs.defaultReminderMinutesBefore,
                    reminderType = ReminderType.ALARM,
                    alarmMinute = routine.defaultStartMinute,
                    notificationsEnabled = prefs.notificationsEnabled
                )
            }
            _snackbarMessages.emit("Added ${toAdd.size} daily routine${if (toAdd.size == 1) "" else "s"}")
        }
    }

    // Notepad Actions
    fun setNoteSearchQuery(query: String) {
        _noteSearchQuery.value = query
    }

    fun setNoteCategoryFilter(category: NoteCategory?) {
        _noteCategoryFilter.value = category
    }

    fun saveNote(note: Note) {
        viewModelScope.launch {
            noteRepository.upsertNote(note)
            _snackbarMessages.emit("Saved note \"${note.displayTitle()}\"")
        }
    }

    fun toggleNotePin(note: Note) {
        viewModelScope.launch {
            noteRepository.togglePin(note)
            _snackbarMessages.emit(
                if (note.isPinned) "Unpinned \"${note.displayTitle()}\""
                else "Pinned \"${note.displayTitle()}\""
            )
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteRepository.deleteNote(note.id)
            _snackbarMessages.emit("Deleted note \"${note.displayTitle()}\"")
        }
    }

    // Expense & Earning Ledger Actions
    fun changeExpenseMonth(deltaMonths: Int) {
        val (curYear, curMonth) = _expenseMonth.value
        _expenseMonth.value = DateTimeUtil.addMonths(curYear, curMonth, deltaMonths)
    }

    fun jumpExpenseToCurrentMonth() {
        val today = DateTimeUtil.today()
        _expenseMonth.value = today.year to today.month
    }

    fun selectExpenseMonth(year: Int, month: Int) {
        if (month in 1..12) {
            _expenseMonth.value = year to month
        }
    }

    fun setExpenseCategoryFilter(category: ExpenseCategory?) {
        _expenseCategoryFilter.value = category
    }

    fun setExpenseTypeFilter(typeFilter: ExpenseTypeFilter) {
        _expenseTypeFilter.value = typeFilter
        if (typeFilter == ExpenseTypeFilter.INCOME) {
            _expenseCategoryFilter.value = null
        }
    }

    fun selectLedgerDate(dateIso: String) {
        _selectedLedgerDateIso.value = dateIso
    }

    fun saveExpense(expense: Expense) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            expenseRepository.upsertExpense(expense)
            val day = LocalDay.fromIsoString(expense.dateIso)
            if (day != null) {
                _expenseMonth.value = day.year to day.month
            }
            val formatted = CurrencyFormatUtil.formatCents(expense.amountCents, prefs.currencySymbol)
            val prefix = if (expense.isIncome) "Saved earning" else "Saved cost"
            _snackbarMessages.emit("$prefix \"${expense.title}\" ($formatted)")
        }
    }

    fun quickAddExpense(
        title: String,
        amountCents: Long,
        category: ExpenseCategory = ExpenseCategory.FOOD,
        paymentMethod: PaymentMethod = PaymentMethod.CARD,
        date: LocalDay = DateTimeUtil.today(),
        note: String = "",
        transactionType: TransactionType = TransactionType.EXPENSE,
        incomeSource: IncomeSource? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty() || amountCents <= 0L) return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            expenseRepository.createExpense(
                title = clean,
                amountCents = amountCents,
                category = category,
                paymentMethod = paymentMethod,
                dateIso = date.toIsoString(),
                note = note,
                transactionType = transactionType,
                incomeSource = incomeSource
            )
            _expenseMonth.value = date.year to date.month
            val formatted = CurrencyFormatUtil.formatCents(amountCents, prefs.currencySymbol)
            val verb = if (transactionType == TransactionType.INCOME) "Earned" else "Spent"
            _snackbarMessages.emit("$verb $formatted — \"$clean\"")
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense.id)
            _snackbarMessages.emit("Deleted \"${expense.title}\"")
        }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch {
            preferencesRepository.setCurrencySymbol(symbol)
            _snackbarMessages.emit("Currency updated to $symbol")
        }
    }

    fun setMonthlyBudgetCents(budgetCents: Long) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            preferencesRepository.setMonthlyBudgetCents(budgetCents)
            val msg = if (budgetCents > 0L) {
                "Monthly budget set to ${CurrencyFormatUtil.formatCents(budgetCents, prefs.currencySymbol)}"
            } else {
                "Monthly budget cleared"
            }
            _snackbarMessages.emit(msg)
        }
    }

    fun setBudgetAndSavings(
        currencySymbol: String,
        budgetCents: Long,
        savingsGoalCents: Long
    ) {
        viewModelScope.launch {
            preferencesRepository.setCurrencySymbol(currencySymbol)
            preferencesRepository.setMonthlyBudgetCents(budgetCents)
            preferencesRepository.setMonthlySavingsGoalCents(savingsGoalCents)
            val parts = buildList {
                if (budgetCents > 0L) {
                    add("Budget ${CurrencyFormatUtil.formatCents(budgetCents, currencySymbol)}")
                }
                if (savingsGoalCents > 0L) {
                    add("Savings goal ${CurrencyFormatUtil.formatCents(savingsGoalCents, currencySymbol)}")
                }
            }
            val msg = if (parts.isEmpty()) {
                "Updated currency to $currencySymbol"
            } else {
                "Saved: ${parts.joinToString(" · ")}"
            }
            _snackbarMessages.emit(msg)
        }
    }

    // Task Actions
    fun saveTask(task: Task, alsoSaveAsFixed: Boolean = false) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.upsertTask(task, prefs.notificationsEnabled)
            if (alsoSaveAsFixed) {
                fixedActivityRepository.create(
                    title = task.title,
                    category = task.category,
                    priority = task.priority,
                    defaultStartMinute = task.startMinute,
                    defaultEndMinute = task.endMinute,
                    reminderEnabled = task.reminderEnabled
                )
            }
            val msg = if (alsoSaveAsFixed) {
                "Saved \"${task.title}\" & added to daily routines"
            } else {
                "Saved \"${task.title}\""
            }
            _snackbarMessages.emit(msg)
        }
    }

    fun quickAddTask(
        title: String,
        date: LocalDay = DateTimeUtil.today(),
        startMinute: Int? = null,
        endMinute: Int? = null,
        priority: TaskPriority = TaskPriority.MEDIUM,
        category: TaskCategory = TaskCategory.PERSONAL,
        reminderEnabled: Boolean = false,
        reminderType: ReminderType = ReminderType.ALARM,
        alarmMinute: Int? = null,
        saveAsFixed: Boolean = false
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.createQuickTask(
                title = clean,
                dateIso = date.toIsoString(),
                startMinute = startMinute,
                endMinute = endMinute,
                priority = priority,
                category = category,
                reminderEnabled = reminderEnabled,
                reminderMinutesBefore = prefs.defaultReminderMinutesBefore,
                reminderType = reminderType,
                alarmMinute = alarmMinute,
                notificationsEnabled = prefs.notificationsEnabled
            )
            if (saveAsFixed) {
                fixedActivityRepository.create(
                    title = clean,
                    category = category,
                    priority = priority,
                    defaultStartMinute = startMinute,
                    defaultEndMinute = endMinute,
                    reminderEnabled = reminderEnabled
                )
            }
            val isToday = date == DateTimeUtil.today()
            val dateSuffix = if (isToday) "" else " for ${DateTimeUtil.formatShortDate(date)}"
            val msg = when {
                saveAsFixed -> "Added \"$clean\"$dateSuffix & saved as routine"
                reminderEnabled -> "Added \"$clean\"$dateSuffix with alarm"
                else -> "Added \"$clean\"$dateSuffix"
            }
            _snackbarMessages.emit(msg)
        }
    }

    fun updateTaskTime(task: Task, startMinute: Int?, endMinute: Int?) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.updateTaskTime(task, startMinute, endMinute, prefs.notificationsEnabled)
            _snackbarMessages.emit(
                if (startMinute != null) {
                    "Time set to ${DateTimeUtil.formatTimeRange(startMinute, endMinute)}"
                } else {
                    "Cleared scheduled time for \"${task.title}\""
                }
            )
        }
    }

    fun updateTaskAlarm(
        task: Task,
        enabled: Boolean,
        reminderType: ReminderType,
        alarmMinute: Int?,
        reminderMinutesBefore: Int
    ) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.updateTaskAlarm(
                task = task,
                enabled = enabled,
                reminderType = reminderType,
                alarmMinute = alarmMinute,
                reminderMinutesBefore = reminderMinutesBefore,
                notificationsEnabled = prefs.notificationsEnabled
            )
            val triggerMin = alarmMinute ?: task.startMinute?.let { (it - reminderMinutesBefore).coerceAtLeast(0) }
            val msg = if (enabled && triggerMin != null) {
                "${reminderType.label} set for ${DateTimeUtil.formatTime(triggerMin)}"
            } else if (enabled) {
                "${reminderType.label} enabled"
            } else {
                "Alarm turned off for \"${task.title}\""
            }
            _snackbarMessages.emit(msg)
        }
    }

    fun toggleTaskComplete(task: Task) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.toggleComplete(task, prefs.notificationsEnabled)
        }
    }

    fun markTaskMissed(task: Task) {
        viewModelScope.launch {
            taskRepository.markMissed(task)
            _snackbarMessages.emit("Marked \"${task.title}\" as missed")
        }
    }

    fun postponeTask(task: Task, newDate: LocalDay, newStartMinute: Int? = task.startMinute, newEndMinute: Int? = task.endMinute) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            taskRepository.postponeTask(
                task = task,
                newDateIso = newDate.toIsoString(),
                newStartMinute = newStartMinute,
                newEndMinute = newEndMinute,
                notificationsEnabled = prefs.notificationsEnabled
            )
            _snackbarMessages.emit("Postponed \"${task.title}\" to ${DateTimeUtil.formatShortDate(newDate)}")
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskRepository.deleteTask(task.id)
            _snackbarMessages.emit("Deleted \"${task.title}\"")
        }
    }

    fun canScheduleExactAlarms(): Boolean = reminderScheduler.canScheduleExactAlarms()

    // Preferences
    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(theme) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            taskRepository.rescheduleAllReminders(enabled)
            _snackbarMessages.emit(if (enabled) "Task reminders enabled" else "All reminders paused")
        }
    }

    fun setDefaultReminderMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultReminderMinutes(minutes) }
    }

    fun setWeekStartsOnMonday(startsOnMonday: Boolean) {
        viewModelScope.launch { preferencesRepository.setWeekStartsOnMonday(startsOnMonday) }
    }

    fun setAutoMarkMissed(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoMarkMissed(enabled)
            if (enabled) {
                taskRepository.evaluateOverdueTasks(true)
            }
        }
    }

    fun setAutoAddFixedActivitiesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoAddFixedActivitiesEnabled(enabled)
            if (enabled) {
                val prefs = preferencesRepository.preferencesFlow.first()
                val added = addMissingFixedActivitiesToDate(DateTimeUtil.today(), prefs)
                val msg = if (added > 0) {
                    "Auto-add enabled • Added $added daily task${if (added == 1) "" else "s"}"
                } else {
                    "Daily fixed tasks will auto-add every day"
                }
                _snackbarMessages.emit(msg)
            } else {
                _snackbarMessages.emit("Daily auto-add paused")
            }
        }
    }

    // Downloadable Visual Reports (PNG / CSV)
    fun exportReportPng(context: Context, uri: Uri, sector: ReportSector) {
        val snapshot = uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val bmp = ReportExporter.renderReportPng(sector, snapshot)
                try {
                    ReportExporter.writeBitmapPngToUri(context, uri, bmp)
                } finally {
                    bmp.recycle()
                }
            }
            result.onSuccess {
                _snackbarMessages.emit("Downloaded ${sector.label} (PNG)")
            }.onFailure { err ->
                _snackbarMessages.emit("Report download failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun exportSectorCsv(context: Context, uri: Uri, sector: ReportSector) {
        val snapshot = uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val csv = ReportExporter.serializeSectorSummaryCsv(sector, snapshot)
                BackupManager.writeTextToUri(context, uri, csv)
            }
            result.onSuccess {
                _snackbarMessages.emit("Exported ${sector.label} (CSV)")
            }.onFailure { err ->
                _snackbarMessages.emit("CSV download failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    // Downloadable Single-File Monthly Excel Workbook (.xlsx) with All Reports & Charts
    fun exportMonthlyXlsx(
        context: Context,
        uri: Uri,
        year: Int? = null,
        month: Int? = null
    ) {
        val current = uiState.value
        val snapshot = MonthlyWorkbookSnapshot.fromUiState(current).copy(
            year = year ?: current.expenseSelectedYear,
            month = month ?: current.expenseSelectedMonth
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                MonthlyXlsxExporter.writeXlsxToUri(context, uri, snapshot)
            }
            result.onSuccess {
                val label = DateTimeUtil.formatMonthYear(snapshot.year, snapshot.month)
                _snackbarMessages.emit("Saved $label Monthly Excel Report (.xlsx) with 6 sheets & charts")
            }.onFailure { err ->
                _snackbarMessages.emit("Excel export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    // Local Export & Backup / Restore
    fun exportJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val tasks = taskRepository.getAllTasksOneShot()
                val expenses = expenseRepository.getAllExpensesOneShot()
                val notes = noteRepository.getAllNotesOneShot()
                val fixed = fixedActivityRepository.getAllOneShot()
                val habits = habitRepository?.getAllHabitsOneShot().orEmpty()
                val habitLogs = habitRepository?.getAllLogsOneShot().orEmpty()
                val json = BackupManager.serializeToJson(tasks, expenses, notes, fixed, habits, habitLogs)
                BackupManager.writeTextToUri(context, uri, json)
                    .map { listOf(tasks.size, expenses.size, notes.size, fixed.size, habits.size) }
            }
            result.onSuccess { counts ->
                _snackbarMessages.emit(
                    "Backup saved (${counts[0]} tasks, ${counts[1]} ledger, ${counts[2]} notes, ${counts[3]} routines, ${counts[4]} habits)"
                )
            }.onFailure { err ->
                _snackbarMessages.emit("Backup failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun exportCsvTasks(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val tasks = taskRepository.getAllTasksOneShot()
                val csv = BackupManager.serializeToCsv(tasks)
                BackupManager.writeTextToUri(context, uri, csv).map { tasks.size }
            }
            result.onSuccess { count ->
                _snackbarMessages.emit("Exported $count tasks to CSV")
            }.onFailure { err ->
                _snackbarMessages.emit("CSV export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun exportCsvExpenses(context: Context, uri: Uri) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val result = withContext(Dispatchers.IO) {
                val expenses = expenseRepository.getAllExpensesOneShot()
                val csv = BackupManager.serializeExpensesToCsv(expenses, prefs.currencySymbol)
                BackupManager.writeTextToUri(context, uri, csv).map { expenses.size }
            }
            result.onSuccess { count ->
                _snackbarMessages.emit("Exported $count ledger entries to CSV")
            }.onFailure { err ->
                _snackbarMessages.emit("Ledger CSV export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun exportCsvNotes(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val notes = noteRepository.getAllNotesOneShot()
                val csv = BackupManager.serializeNotesToCsv(notes)
                BackupManager.writeTextToUri(context, uri, csv).map { notes.size }
            }
            result.onSuccess { count ->
                _snackbarMessages.emit("Exported $count notes to CSV")
            }.onFailure { err ->
                _snackbarMessages.emit("Notes CSV export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun prepareRestoreFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result: Result<DayFlowBackupData> = withContext(Dispatchers.IO) {
                runCatching {
                    val text = BackupManager.readTextFromUri(context, uri).getOrThrow()
                    BackupManager.parseBackupFromJson(text).getOrThrow()
                }
            }
            result.onSuccess { backup ->
                if (backup.tasks.isEmpty() && backup.expenses.isEmpty() && backup.notes.isEmpty() &&
                    backup.fixedActivities.isEmpty() && backup.habits.isEmpty()
                ) {
                    _snackbarMessages.emit("Backup file contained no valid DayFlow data")
                } else {
                    _pendingRestore.value = PendingRestorePreview(
                        tasks = backup.tasks,
                        expenses = backup.expenses,
                        notes = backup.notes,
                        fixedActivities = backup.fixedActivities,
                        habits = backup.habits,
                        habitLogs = backup.habitLogs,
                        fileNameLabel = uri.lastPathSegment ?: "backup.json"
                    )
                }
            }.onFailure { err ->
                _snackbarMessages.emit("Invalid backup file: ${err.localizedMessage ?: "Could not parse"}")
            }
        }
    }

    fun dismissRestorePreview() {
        _pendingRestore.value = null
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val preview = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            if (replaceExisting) {
                taskRepository.replaceAllTasks(preview.tasks, prefs.notificationsEnabled)
                expenseRepository.replaceAllExpenses(preview.expenses)
                noteRepository.replaceAllNotes(preview.notes)
                fixedActivityRepository.replaceAll(preview.fixedActivities)
                habitRepository?.let { repo ->
                    repo.getAllHabitsOneShot().forEach { habitReminderScheduler?.cancelHabitReminder(it.id) }
                    repo.replaceAllHabitsAndLogs(preview.habits, preview.habitLogs)
                    preview.habits.filter { !it.isArchived && it.reminderEnabled && it.reminderMinute != null }
                        .forEach { habitReminderScheduler?.scheduleHabitReminder(it, prefs.notificationsEnabled) }
                }
                _snackbarMessages.emit(
                    "Restored ${preview.tasks.size} tasks, ${preview.expenses.size} ledger, ${preview.notes.size} notes, ${preview.fixedActivities.size} routines & ${preview.habits.size} habits"
                )
            } else {
                val addedTasks = taskRepository.mergeTasks(preview.tasks, prefs.notificationsEnabled)
                val addedExpenses = expenseRepository.mergeExpenses(preview.expenses)
                val addedNotes = noteRepository.mergeNotes(preview.notes)
                val addedFixed = fixedActivityRepository.merge(preview.fixedActivities)
                val addedHabits = habitRepository?.let { repo ->
                    val count = repo.mergeHabitsAndLogs(preview.habits, preview.habitLogs)
                    preview.habits.filter { !it.isArchived && it.reminderEnabled && it.reminderMinute != null }
                        .forEach { habitReminderScheduler?.scheduleHabitReminder(it, prefs.notificationsEnabled) }
                    count
                } ?: 0
                _snackbarMessages.emit(
                    "Merged $addedTasks tasks, $addedExpenses ledger, $addedNotes notes, $addedFixed routines & $addedHabits habits"
                )
            }
        }
    }

    class Factory(
        private val taskRepository: TaskRepository,
        private val expenseRepository: ExpenseRepository,
        private val noteRepository: NoteRepository,
        private val fixedActivityRepository: FixedActivityRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val reminderScheduler: TaskReminderScheduler,
        private val habitRepository: HabitRepository? = null,
        private val habitReminderScheduler: HabitReminderScheduler? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DayFlowViewModel(
                taskRepository = taskRepository,
                expenseRepository = expenseRepository,
                noteRepository = noteRepository,
                fixedActivityRepository = fixedActivityRepository,
                preferencesRepository = preferencesRepository,
                reminderScheduler = reminderScheduler,
                habitRepository = habitRepository,
                habitReminderScheduler = habitReminderScheduler
            ) as T
        }
    }
}
