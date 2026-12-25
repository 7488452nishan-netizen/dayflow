package com.example

import com.example.data.backup.BackupManager
import com.example.data.backup.MonthlyWorkbookSnapshot
import com.example.data.backup.MonthlyXlsxExporter
import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.data.local.FixedActivityDao
import com.example.data.local.FixedActivityEntity
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.repository.ExpenseRepository
import com.example.data.repository.FixedActivityRepository
import com.example.data.repository.NoteRepository
import com.example.data.repository.TaskRepository
import com.example.domain.model.ActivitySuggestionSource
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.FixedActivity
import com.example.domain.model.IncomeSource
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.domain.model.TransactionType
import com.example.domain.sync.OfflineNoOpCalendarSyncPort
import com.example.reminders.TaskReminderScheduler
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Calendar
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class DayFlowCoreTest {

    private class InMemoryTaskDao : TaskDao {
        private val items = MutableStateFlow<List<TaskEntity>>(emptyList())

        override fun observeAllTasks(): Flow<List<TaskEntity>> = items

        override fun observeTasksForDate(dateIso: String): Flow<List<TaskEntity>> =
            items.map { list -> list.filter { it.dateIso == dateIso } }

        override suspend fun getTaskById(id: String): TaskEntity? =
            items.value.find { it.id == id }

        override suspend fun getAllTasksOneShot(): List<TaskEntity> = items.value

        override suspend fun getPendingReminderTasks(): List<TaskEntity> =
            items.value.filter { it.reminderEnabled && it.status == TaskStatus.PENDING.name }

        override suspend fun insertTask(task: TaskEntity) {
            items.value = items.value.filterNot { it.id == task.id } + task
        }

        override suspend fun insertTasks(tasks: List<TaskEntity>) {
            val map = items.value.associateBy { it.id }.toMutableMap()
            tasks.forEach { map[it.id] = it }
            items.value = map.values.toList()
        }

        override suspend fun updateTask(task: TaskEntity) {
            insertTask(task)
        }

        override suspend fun deleteTaskById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllTasks() {
            items.value = emptyList()
        }

        override suspend fun replaceAllTasks(tasks: List<TaskEntity>) {
            items.value = tasks
        }
    }

    private class InMemoryExpenseDao : ExpenseDao {
        private val items = MutableStateFlow<List<ExpenseEntity>>(emptyList())

        override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = items

        override suspend fun getAllExpensesOneShot(): List<ExpenseEntity> = items.value

        override suspend fun insertExpense(expense: ExpenseEntity) {
            items.value = items.value.filterNot { it.id == expense.id } + expense
        }

        override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {
            val map = items.value.associateBy { it.id }.toMutableMap()
            expenses.forEach { map[it.id] = it }
            items.value = map.values.toList()
        }

        override suspend fun updateExpense(expense: ExpenseEntity) {
            insertExpense(expense)
        }

        override suspend fun deleteExpenseById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllExpenses() {
            items.value = emptyList()
        }

        override suspend fun replaceAllExpenses(expenses: List<ExpenseEntity>) {
            items.value = expenses
        }
    }

    private class InMemoryNoteDao : NoteDao {
        private val items = MutableStateFlow<List<NoteEntity>>(emptyList())

        override fun observeAllNotes(): Flow<List<NoteEntity>> = items

        override suspend fun getAllNotesOneShot(): List<NoteEntity> = items.value

        override suspend fun insertNote(note: NoteEntity) {
            items.value = items.value.filterNot { it.id == note.id } + note
        }

        override suspend fun insertNotes(notes: List<NoteEntity>) {
            val map = items.value.associateBy { it.id }.toMutableMap()
            notes.forEach { map[it.id] = it }
            items.value = map.values.toList()
        }

        override suspend fun updateNote(note: NoteEntity) {
            insertNote(note)
        }

        override suspend fun deleteNoteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllNotes() {
            items.value = emptyList()
        }

        override suspend fun replaceAllNotes(notes: List<NoteEntity>) {
            items.value = notes
        }
    }

    private class InMemoryFixedActivityDao : FixedActivityDao {
        private val items = MutableStateFlow<List<FixedActivityEntity>>(emptyList())

        override fun observeAll(): Flow<List<FixedActivityEntity>> = items

        override suspend fun getAllOneShot(): List<FixedActivityEntity> = items.value

        override suspend fun insert(entity: FixedActivityEntity) {
            items.value = items.value.filterNot { it.id == entity.id } + entity
        }

        override suspend fun insertAll(entities: List<FixedActivityEntity>) {
            val map = items.value.associateBy { it.id }.toMutableMap()
            entities.forEach { map[it.id] = it }
            items.value = map.values.toList()
        }

        override suspend fun update(entity: FixedActivityEntity) {
            insert(entity)
        }

        override suspend fun deleteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            items.value = emptyList()
        }

        override suspend fun replaceAll(entities: List<FixedActivityEntity>) {
            items.value = entities
        }
    }

    private lateinit var repository: TaskRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var noteRepository: NoteRepository
    private lateinit var fixedActivityRepository: FixedActivityRepository
    private val scheduledTaskIds = mutableSetOf<String>()

    private val fakeScheduler = object : TaskReminderScheduler {
        override fun canScheduleExactAlarms(): Boolean = true
        override fun scheduleReminder(task: Task, notificationsEnabled: Boolean) {
            val hasTrigger = task.effectiveAlarmTriggerMinute() != null
            if (notificationsEnabled && task.reminderEnabled && task.status == TaskStatus.PENDING && hasTrigger) {
                scheduledTaskIds.add(task.id)
            } else {
                scheduledTaskIds.remove(task.id)
            }
        }
        override fun scheduleAtExactMillis(taskId: String, triggerAtMillis: Long, useAlarmClock: Boolean) {
            scheduledTaskIds.add(taskId)
        }
        override fun cancelReminder(taskId: String) {
            scheduledTaskIds.remove(taskId)
        }
    }

    @Before
    fun setup() {
        repository = TaskRepository(
            taskDao = InMemoryTaskDao(),
            reminderScheduler = fakeScheduler,
            calendarSyncPort = OfflineNoOpCalendarSyncPort()
        )
        expenseRepository = ExpenseRepository(expenseDao = InMemoryExpenseDao())
        noteRepository = NoteRepository(noteDao = InMemoryNoteDao())
        fixedActivityRepository = FixedActivityRepository(fixedActivityDao = InMemoryFixedActivityDao())
        scheduledTaskIds.clear()
    }

    @Test
    fun `task CRUD complete postpone and mark missed work correctly`() = runTest {
        val futureDate = "2099-12-01"
        val task = repository.createQuickTask(
            title = "Meeting",
            dateIso = futureDate,
            startMinute = 10 * 60,
            endMinute = 11 * 60,
            priority = TaskPriority.HIGH,
            category = TaskCategory.WORK,
            reminderEnabled = true,
            notificationsEnabled = true
        )
        assertTrue(scheduledTaskIds.contains(task.id))

        repository.toggleComplete(task, notificationsEnabled = true)
        var loaded = repository.allTasks.first()
        assertEquals(1, loaded.size)
        assertEquals(TaskStatus.COMPLETED, loaded.first().status)
        assertFalse(scheduledTaskIds.contains(task.id))

        repository.postponeTask(
            task = loaded.first(),
            newDateIso = "2099-12-02",
            notificationsEnabled = true
        )
        loaded = repository.allTasks.first()
        assertEquals("2099-12-02", loaded.first().dateIso)
        assertEquals(TaskStatus.PENDING, loaded.first().status)
        assertEquals(1, loaded.first().postponedCount)
        assertTrue(scheduledTaskIds.contains(task.id))

        repository.markMissed(loaded.first())
        loaded = repository.allTasks.first()
        assertEquals(TaskStatus.MISSED, loaded.first().status)
        assertFalse(scheduledTaskIds.contains(task.id))

        repository.deleteTask(task.id)
        assertTrue(repository.allTasks.first().isEmpty())
    }

    @Test
    fun `unscheduled task can add time and independent alarm`() = runTest {
        val unscheduled = repository.createQuickTask(
            title = "Pay Bills",
            dateIso = "2099-12-01",
            startMinute = null,
            reminderEnabled = false
        )
        assertFalse(scheduledTaskIds.contains(unscheduled.id))

        // Add alarm directly to unscheduled task without requiring startMinute
        repository.updateTaskAlarm(
            task = unscheduled,
            enabled = true,
            reminderType = ReminderType.ALARM,
            alarmMinute = 18 * 60 + 30,
            reminderMinutesBefore = 0,
            notificationsEnabled = true
        )
        var updated = repository.allTasks.first().first()
        assertTrue(updated.reminderEnabled)
        assertEquals(ReminderType.ALARM, updated.reminderType)
        assertEquals(18 * 60 + 30, updated.effectiveAlarmTriggerMinute())
        assertTrue(scheduledTaskIds.contains(updated.id))

        // Add time to the task
        repository.updateTaskTime(
            task = updated,
            startMinute = 19 * 60,
            endMinute = 19 * 60 + 30,
            notificationsEnabled = true
        )
        updated = repository.allTasks.first().first()
        assertEquals(19 * 60, updated.startMinute)
        assertEquals(19 * 60 + 30, updated.endMinute)
    }

    @Test
    fun `analytics computes completion rate using completed divided by total times 100`() = runTest {
        val todayIso = DateTimeUtil.today().toIsoString()
        val t1 = repository.createQuickTask("Class", todayIso, category = TaskCategory.STUDY)
        val t2 = repository.createQuickTask("Assignment", todayIso, category = TaskCategory.STUDY)
        val t3 = repository.createQuickTask("Workout", todayIso, category = TaskCategory.HEALTH)
        repository.createQuickTask("Class", todayIso, category = TaskCategory.STUDY)

        repository.toggleComplete(t1, notificationsEnabled = false)
        repository.toggleComplete(t2, notificationsEnabled = false)
        repository.markMissed(t3)

        val all = repository.allTasks.first()
        val report = repository.computeAnalytics(all, weekStartsOnMonday = true)
        assertEquals(4, report.todayStats.total)
        assertEquals(2, report.todayStats.completed)
        assertEquals(1, report.todayStats.missed)
        assertEquals(1, report.todayStats.pending)
        assertEquals(50f, report.todayStats.completionRatePercent, 0.01f)

        val suggestions = repository.buildSuggestions(all)
        assertEquals("Class", suggestions.first().title)
        assertEquals(2, suggestions.first().usageCount)
    }

    @Test
    fun `csv export escapes commas and quotes properly`() {
        val sample = listOf(
            Task(
                id = "id-1",
                title = "Deep Work, \"Sprint\"",
                description = "Line 1\nLine 2",
                dateIso = "2026-11-28",
                startMinute = 540,
                endMinute = 630,
                priority = TaskPriority.URGENT,
                category = TaskCategory.WORK,
                status = TaskStatus.COMPLETED,
                reminderEnabled = true,
                reminderMinutesBefore = 15
            )
        )
        val csv = BackupManager.serializeToCsv(sample)
        assertTrue(csv.contains("\"Deep Work, \"\"Sprint\"\"\""))
        assertTrue(csv.contains("2026-11-28"))
        assertTrue(csv.contains("Alarm ("))
    }

    @Test
    fun `calendar grid respects week start preference`() {
        val mondayGrid = DateTimeUtil.buildMonthGrid(2026, 11, weekStartsOnMonday = true)
        val sundayGrid = DateTimeUtil.buildMonthGrid(2026, 11, weekStartsOnMonday = false)
        assertEquals(Calendar.MONDAY, DateTimeUtil.dayOfWeekCalendar(mondayGrid.first().day))
        assertEquals(Calendar.SUNDAY, DateTimeUtil.dayOfWeekCalendar(sundayGrid.first().day))
        assertEquals(LocalDay(2026, 11, 28), LocalDay.fromIsoString("2026-11-28"))
    }

    @Test
    fun `planner priority filter matches high medium and low correctly`() {
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.ALL.matches(TaskPriority.LOW))
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.ALL.matches(TaskPriority.HIGH))
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.HIGH.matches(TaskPriority.HIGH))
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.HIGH.matches(TaskPriority.URGENT))
        assertFalse(com.example.ui.viewmodel.PlannerPriorityFilter.HIGH.matches(TaskPriority.MEDIUM))
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.MEDIUM.matches(TaskPriority.MEDIUM))
        assertFalse(com.example.ui.viewmodel.PlannerPriorityFilter.MEDIUM.matches(TaskPriority.LOW))
        assertTrue(com.example.ui.viewmodel.PlannerPriorityFilter.LOW.matches(TaskPriority.LOW))
        assertFalse(com.example.ui.viewmodel.PlannerPriorityFilter.LOW.matches(TaskPriority.HIGH))
    }

    @Test
    fun `expense CRUD summary budget and suggestions work offline`() = runTest {
        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()

        val e1 = expenseRepository.createExpense(
            title = "Coffee",
            amountCents = 450L,
            category = ExpenseCategory.FOOD,
            paymentMethod = PaymentMethod.CARD,
            dateIso = todayIso
        )
        expenseRepository.createExpense(
            title = "Coffee",
            amountCents = 550L,
            category = ExpenseCategory.FOOD,
            paymentMethod = PaymentMethod.CASH,
            dateIso = todayIso
        )
        expenseRepository.createExpense(
            title = "Metro Pass",
            amountCents = 2500L,
            category = ExpenseCategory.TRANSPORT,
            paymentMethod = PaymentMethod.WALLET,
            dateIso = todayIso
        )

        val all = expenseRepository.allExpenses.first()
        assertEquals(3, all.size)

        val summary = expenseRepository.computeSummary(
            expenses = all,
            selectedYear = today.year,
            selectedMonth = today.month,
            budgetCents = 10000L,
            weekStartsOnMonday = true
        )
        assertEquals(3500L, summary.todayTotalCents)
        assertEquals(3500L, summary.selectedMonthTotalCents)
        assertEquals(6500L, summary.remainingBudgetCents)
        assertEquals(0.35f, summary.budgetUsedRatio, 0.001f)
        assertEquals(ExpenseCategory.TRANSPORT, summary.categoryBreakdown.first().category)

        val suggestions = expenseRepository.buildSuggestions(all)
        assertEquals("Coffee", suggestions.first().title)
        assertEquals(2, suggestions.first().usageCount)

        expenseRepository.deleteExpense(e1.id)
        assertEquals(2, expenseRepository.allExpenses.first().size)
    }

    @Test
    fun `currency parsing formatting and expense CSV export work accurately`() {
        assertEquals(1250L, CurrencyFormatUtil.parseAmountToCents("12.50"))
        assertEquals(100000L, CurrencyFormatUtil.parseAmountToCents("1,000"))
        assertNull(CurrencyFormatUtil.parseAmountToCents("0"))
        assertNull(CurrencyFormatUtil.parseAmountToCents("-5"))
        assertEquals("$1,234.50", CurrencyFormatUtil.formatCents(123450L, "$"))

        val csv = BackupManager.serializeExpensesToCsv(
            listOf(
                Expense(
                    id = "exp-1",
                    title = "Lunch, \"Cafe\"",
                    amountCents = 1875L,
                    category = ExpenseCategory.FOOD,
                    paymentMethod = PaymentMethod.CARD,
                    dateIso = "2026-11-29",
                    timeMinute = 750,
                    note = "With team"
                )
            ),
            currencySymbol = "$"
        )
        assertTrue(csv.contains("\"Lunch, \"\"Cafe\"\"\""))
        assertTrue(csv.contains("$18.75"))
        assertTrue(csv.contains("Food & Dining"))
    }

    @Test
    fun `notepad CRUD pin search filter and CSV export work offline`() = runTest {
        val n1 = noteRepository.createNote(
            title = "Sprint Notes",
            content = "Review roadmap and release checklist",
            category = NoteCategory.MEETING,
            isPinned = false
        )
        val n2 = noteRepository.createNote(
            title = "",
            content = "First line becomes headline\nBuy notebooks and pens",
            category = NoteCategory.IDEAS,
            isPinned = false
        )

        assertEquals(5, n1.wordCount())
        assertEquals("First line becomes headline", n2.displayTitle())

        noteRepository.togglePin(n1)
        val all = noteRepository.allNotes.first()
        val ordered = noteRepository.filterNotes(all, query = "", categoryFilter = null)
        assertEquals(2, ordered.size)
        assertEquals(n1.id, ordered.first().id)
        assertTrue(ordered.first().isPinned)

        val searched = noteRepository.filterNotes(all, query = "notebooks", categoryFilter = NoteCategory.IDEAS)
        assertEquals(1, searched.size)
        assertEquals(n2.id, searched.first().id)

        val csv = BackupManager.serializeNotesToCsv(ordered)
        assertTrue(csv.contains("Sprint Notes"))
        assertTrue(csv.contains("Meeting"))
        assertTrue(csv.contains("Yes"))

        noteRepository.deleteNote(n1.id)
        assertEquals(1, noteRepository.allNotes.first().size)
    }

    @Test
    fun `earn vs cost ledger computes net savings budget exceeded and daily detail reasons`() = runTest {
        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()

        expenseRepository.createExpense(
            title = "Freelance Design",
            amountCents = 50000L,
            transactionType = TransactionType.INCOME,
            incomeSource = IncomeSource.FREELANCE,
            paymentMethod = PaymentMethod.BANK,
            dateIso = todayIso,
            note = "Client milestone payment"
        )
        expenseRepository.createExpense(
            title = "Laptop Repair",
            amountCents = 15000L,
            transactionType = TransactionType.EXPENSE,
            category = ExpenseCategory.OTHER,
            paymentMethod = PaymentMethod.CARD,
            dateIso = todayIso,
            note = "Replaced battery"
        )

        val all = expenseRepository.allExpenses.first()
        val summary = expenseRepository.computeSummary(
            expenses = all,
            selectedYear = today.year,
            selectedMonth = today.month,
            budgetCents = 10000L,
            weekStartsOnMonday = true
        )
        assertEquals(50000L, summary.currentMonthEarnedCents)
        assertEquals(15000L, summary.currentMonthTotalCents)
        assertEquals(35000L, summary.netSavedCurrentMonthCents)
        assertTrue(summary.isBudgetExceeded)
        assertEquals(5000L, summary.budgetExceededByCents)
        assertEquals(IncomeSource.FREELANCE, summary.incomeSourceBreakdown.first().source)

        val detail = expenseRepository.getDailyLedgerForDate(all, todayIso)
        assertEquals(50000L, detail.earnedCents)
        assertEquals(15000L, detail.spentCents)
        assertEquals(35000L, detail.netCents)
        assertTrue(detail.items.any { it.note == "Replaced battery" })

        val csv = BackupManager.serializeExpensesToCsv(all, "$")
        assertTrue(csv.contains("Earn"))
        assertTrue(csv.contains("Cost"))
        assertTrue(csv.contains("Freelance"))
        assertTrue(csv.contains("Replaced battery"))
    }

    @Test
    fun `fixed daily activities skip duplicates and combine with history suggestions`() = runTest {
        val todayIso = DateTimeUtil.today().toIsoString()
        val f1 = fixedActivityRepository.create(
            title = "Morning Walk",
            category = TaskCategory.HEALTH,
            priority = TaskPriority.HIGH,
            defaultStartMinute = 7 * 60
        )
        fixedActivityRepository.create(
            title = "Evening Journal",
            category = TaskCategory.PERSONAL,
            priority = TaskPriority.LOW
        )
        // Already added Morning Walk today
        repository.createQuickTask("Morning Walk", todayIso)
        // Past custom task
        repository.createQuickTask("Quiz Prep", todayIso, category = TaskCategory.STUDY)

        val fixedList = fixedActivityRepository.allFixedActivities.first()
        val tasksToday = repository.allTasks.first()
        val pendingFixed = fixedActivityRepository.pendingActivitiesForDate(fixedList, tasksToday)
        assertEquals(1, pendingFixed.size)
        assertEquals("Evening Journal", pendingFixed.first().title)

        val historySuggestions = repository.buildSuggestions(tasksToday)
        val combined = fixedActivityRepository.buildCombinedSuggestions(fixedList, historySuggestions)
        assertEquals(ActivitySuggestionSource.FIXED, combined.first { it.title == "Morning Walk" }.source)
        assertEquals(ActivitySuggestionSource.HISTORY, combined.first { it.title == "Quiz Prep" }.source)

        fixedActivityRepository.toggleEnabled(f1)
        val disabled = fixedActivityRepository.allFixedActivities.first().first { it.id == f1.id }
        assertFalse(disabled.isEnabled)

        val matches = fixedActivityRepository.buildCombinedSuggestions(fixedList, historySuggestions, query = "quiz")
        assertEquals(1, matches.size)
        assertEquals("Quiz Prep", matches.first().title)
    }

    private fun readAndValidateXlsx(bytes: ByteArray): Map<String, String> {
        assertTrue("XLSX must be non-empty", bytes.isNotEmpty())
        val entries = linkedMapOf<String, String>()
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = factory.newDocumentBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val raw = zis.readBytes()
                if (entry.name.endsWith(".xml") || entry.name.endsWith(".rels")) {
                    builder.parse(ByteArrayInputStream(raw))
                    entries[entry.name] = raw.toString(Charsets.UTF_8)
                }
                zis.closeEntry()
            }
        }
        return entries
    }

    @Test
    fun `monthly xlsx report builds valid OOXML workbook with all 6 sheets live formulas and 9 charts`() {
        val snapshot = MonthlyWorkbookSnapshot(
            year = 2026,
            month = 12,
            currencySymbol = "$",
            monthlyBudgetCents = 50000L,
            allTasks = listOf(
                Task(
                    id = "t1",
                    title = "Morning Workout & Stretch",
                    description = "Cardio + mobility",
                    dateIso = "2026-12-01",
                    startMinute = 420,
                    endMinute = 480,
                    priority = TaskPriority.HIGH,
                    category = TaskCategory.HEALTH,
                    status = TaskStatus.COMPLETED
                ),
                Task(
                    id = "t2",
                    title = "Prepare Q4 Deck",
                    dateIso = "2026-12-02",
                    startMinute = 600,
                    priority = TaskPriority.URGENT,
                    category = TaskCategory.WORK,
                    status = TaskStatus.PENDING
                ),
                Task(
                    id = "t3",
                    title = "Tax Filing",
                    dateIso = "2026-12-03",
                    priority = TaskPriority.MEDIUM,
                    category = TaskCategory.PERSONAL,
                    status = TaskStatus.MISSED
                ),
                Task(
                    id = "t4",
                    title = "November Review",
                    dateIso = "2026-11-28",
                    priority = TaskPriority.LOW,
                    category = TaskCategory.WORK,
                    status = TaskStatus.COMPLETED
                )
            ),
            allExpenses = listOf(
                Expense(
                    id = "e1",
                    title = "Monthly Salary",
                    amountCents = 300000L,
                    transactionType = TransactionType.INCOME,
                    incomeSource = IncomeSource.SALARY,
                    paymentMethod = PaymentMethod.BANK,
                    dateIso = "2026-12-01",
                    note = "Primary employer deposit"
                ),
                Expense(
                    id = "e2",
                    title = "Rent & Utilities",
                    amountCents = 120000L,
                    transactionType = TransactionType.EXPENSE,
                    category = ExpenseCategory.BILLS,
                    paymentMethod = PaymentMethod.BANK,
                    dateIso = "2026-12-02",
                    note = "Apartment & electricity"
                ),
                Expense(
                    id = "e3",
                    title = "Freelance Logo",
                    amountCents = 45000L,
                    transactionType = TransactionType.INCOME,
                    incomeSource = IncomeSource.FREELANCE,
                    paymentMethod = PaymentMethod.WALLET,
                    dateIso = "2026-11-20",
                    note = "Side project"
                )
            ),
            allNotes = listOf(
                Note(
                    id = "n1",
                    title = "Ideas <2027>",
                    content = "Automate monthly savings & read 12 books",
                    category = NoteCategory.IDEAS,
                    isPinned = true,
                    updatedAtMillis = 1765000000000L
                )
            ),
            fixedActivities = listOf(
                FixedActivity(
                    id = "f1",
                    title = "Daily Walk",
                    category = TaskCategory.HEALTH,
                    priority = TaskPriority.MEDIUM,
                    defaultStartMinute = 450,
                    reminderEnabled = true,
                    isEnabled = true
                )
            ),
            generatedOn = LocalDay(2026, 12, 24)
        )

        val entries = readAndValidateXlsx(MonthlyXlsxExporter.buildWorkbookBytes(snapshot))

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        (1..6).forEach { i -> assertTrue("Missing sheet$i.xml", entries.containsKey("xl/worksheets/sheet$i.xml")) }
        (1..9).forEach { i -> assertTrue("Missing chart$i.xml", entries.containsKey("xl/charts/chart$i.xml")) }

        val workbookXml = entries.getValue("xl/workbook.xml")
        assertTrue(workbookXml.contains("Monthly Overview"))
        assertTrue(workbookXml.contains("Monthly Comparison"))
        assertTrue(workbookXml.contains("Tasks (Month)"))
        assertTrue(workbookXml.contains("Earn &amp; Cost (Month)"))
        assertTrue(workbookXml.contains("Daily Ledger (Month)"))
        assertTrue(workbookXml.contains("Routines &amp; Notes"))

        val overviewXml = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(overviewXml.contains("<f>IF("))
        assertTrue(overviewXml.contains("Budget Status"))

        val comparisonXml = entries.getValue("xl/worksheets/sheet2.xml")
        assertTrue(comparisonXml.contains("2026-11"))
        assertTrue(comparisonXml.contains("2026-12"))
        assertTrue(comparisonXml.contains("<f>SUM("))

        val earnCostXml = entries.getValue("xl/worksheets/sheet4.xml")
        assertTrue(earnCostXml.contains("SUMIF("))
        assertTrue(earnCostXml.contains("Earn"))
        assertTrue(earnCostXml.contains("Cost"))
        assertTrue(earnCostXml.contains("Apartment &amp; electricity"))

        val chartsCombined = (1..9).joinToString("\n") { entries.getValue("xl/charts/chart$it.xml") }
        assertTrue(chartsCombined.contains("barChart"))
        assertTrue(chartsCombined.contains("pieChart"))
    }

    @Test
    fun `monthly xlsx report handles empty month snapshot with valid XML`() {
        val emptySnapshot = MonthlyWorkbookSnapshot(
            year = 2026,
            month = 2,
            currencySymbol = "$",
            monthlyBudgetCents = 0L,
            allTasks = emptyList(),
            allExpenses = emptyList(),
            allNotes = emptyList(),
            fixedActivities = emptyList(),
            generatedOn = LocalDay(2026, 2, 14)
        )
        val entries = readAndValidateXlsx(MonthlyXlsxExporter.buildWorkbookBytes(emptySnapshot))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet5.xml"))
        assertTrue(entries.getValue("xl/worksheets/sheet5.xml").contains("2026-02-28"))
        assertTrue(entries.getValue("xl/worksheets/sheet3.xml").contains("No tasks recorded"))
        assertTrue(entries.getValue("xl/worksheets/sheet4.xml").contains("No income or expense entries"))
    }
}
