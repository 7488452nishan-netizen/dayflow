package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitCategory
import com.example.domain.model.HabitLog
import com.example.domain.model.HabitLogStatus
import com.example.domain.model.IncomeSource
import com.example.domain.model.Note
import com.example.domain.model.NoteCategory
import com.example.domain.model.NoteFormatUtil
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ReminderType
import com.example.domain.model.SyncState
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskPriority
import com.example.domain.model.TaskStatus
import com.example.domain.model.TransactionType
import com.example.util.DateTimeUtil
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DayFlowBackupData(
    val tasks: List<Task>,
    val expenses: List<Expense>,
    val notes: List<Note> = emptyList(),
    val fixedActivities: List<FixedActivity> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList()
)

object BackupManager {

    private const val BACKUP_VERSION = 5

    fun serializeToJson(
        tasks: List<Task>,
        expenses: List<Expense> = emptyList(),
        notes: List<Note> = emptyList(),
        fixedActivities: List<FixedActivity> = emptyList(),
        habits: List<Habit> = emptyList(),
        habitLogs: List<HabitLog> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("app", "DayFlow")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val tasksArray = JSONArray()
        tasks.forEach { task ->
            val obj = JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("description", task.description)
                put("dateIso", task.dateIso)
                if (task.startMinute != null) put("startMinute", task.startMinute) else put("startMinute", JSONObject.NULL)
                if (task.endMinute != null) put("endMinute", task.endMinute) else put("endMinute", JSONObject.NULL)
                put("priority", task.priority.name)
                put("category", task.category.name)
                put("status", task.status.name)
                put("reminderEnabled", task.reminderEnabled)
                put("reminderMinutesBefore", task.reminderMinutesBefore)
                put("reminderType", task.reminderType.name)
                if (task.alarmMinute != null) put("alarmMinute", task.alarmMinute) else put("alarmMinute", JSONObject.NULL)
                put("postponedCount", task.postponedCount)
                put("userId", task.userId)
                if (task.calendarEventId != null) put("calendarEventId", task.calendarEventId)
                put("syncState", task.syncState.name)
                put("createdAtMillis", task.createdAtMillis)
                put("updatedAtMillis", task.updatedAtMillis)
                if (task.completedAtMillis != null) put("completedAtMillis", task.completedAtMillis)
            }
            tasksArray.put(obj)
        }
        root.put("tasks", tasksArray)

        val expensesArray = JSONArray()
        expenses.forEach { expense ->
            val obj = JSONObject().apply {
                put("id", expense.id)
                put("title", expense.title)
                put("amountCents", expense.amountCents)
                put("transactionType", expense.transactionType.name)
                put("category", expense.category.name)
                if (expense.incomeSource != null) put("incomeSource", expense.incomeSource.name) else put("incomeSource", JSONObject.NULL)
                put("paymentMethod", expense.paymentMethod.name)
                put("dateIso", expense.dateIso)
                if (expense.timeMinute != null) put("timeMinute", expense.timeMinute) else put("timeMinute", JSONObject.NULL)
                put("note", expense.note)
                put("userId", expense.userId)
                put("syncState", expense.syncState.name)
                put("createdAtMillis", expense.createdAtMillis)
                put("updatedAtMillis", expense.updatedAtMillis)
            }
            expensesArray.put(obj)
        }
        root.put("expenses", expensesArray)

        val notesArray = JSONArray()
        notes.forEach { note ->
            val obj = JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("category", note.category.name)
                put("isPinned", note.isPinned)
                put("userId", note.userId)
                put("syncState", note.syncState.name)
                put("createdAtMillis", note.createdAtMillis)
                put("updatedAtMillis", note.updatedAtMillis)
            }
            notesArray.put(obj)
        }
        root.put("notes", notesArray)

        val fixedArray = JSONArray()
        fixedActivities.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("category", item.category.name)
                put("priority", item.priority.name)
                if (item.defaultStartMinute != null) put("defaultStartMinute", item.defaultStartMinute) else put("defaultStartMinute", JSONObject.NULL)
                if (item.defaultEndMinute != null) put("defaultEndMinute", item.defaultEndMinute) else put("defaultEndMinute", JSONObject.NULL)
                put("reminderEnabled", item.reminderEnabled)
                put("isEnabled", item.isEnabled)
                put("sortOrder", item.sortOrder)
                put("userId", item.userId)
                put("syncState", item.syncState.name)
                put("createdAtMillis", item.createdAtMillis)
                put("updatedAtMillis", item.updatedAtMillis)
            }
            fixedArray.put(obj)
        }
        root.put("fixedActivities", fixedArray)

        val habitsArray = JSONArray()
        habits.forEach { habit ->
            val obj = JSONObject().apply {
                put("id", habit.id)
                put("title", habit.title)
                put("notes", habit.notes)
                put("category", habit.category.name)
                put("targetCount", habit.targetCount)
                put("unitLabel", habit.unitLabel)
                put("reminderEnabled", habit.reminderEnabled)
                if (habit.reminderMinute != null) put("reminderMinute", habit.reminderMinute) else put("reminderMinute", JSONObject.NULL)
                put("isArchived", habit.isArchived)
                put("sortOrder", habit.sortOrder)
                put("userId", habit.userId)
                put("syncState", habit.syncState.name)
                put("createdAtMillis", habit.createdAtMillis)
                put("updatedAtMillis", habit.updatedAtMillis)
            }
            habitsArray.put(obj)
        }
        root.put("habits", habitsArray)

        val habitLogsArray = JSONArray()
        habitLogs.forEach { log ->
            val obj = JSONObject().apply {
                put("habitId", log.habitId)
                put("dateIso", log.dateIso)
                put("completedCount", log.completedCount)
                put("status", log.status.name)
                put("updatedAtMillis", log.updatedAtMillis)
            }
            habitLogsArray.put(obj)
        }
        root.put("habitLogs", habitLogsArray)

        return root.toString(2)
    }

    fun parseBackupFromJson(jsonString: String): Result<DayFlowBackupData> = runCatching {
        val root = JSONObject(jsonString)
        val tasksArray = root.optJSONArray("tasks")
        val expensesArray = root.optJSONArray("expenses")
        val notesArray = root.optJSONArray("notes")
        val fixedArray = root.optJSONArray("fixedActivities")
        val habitsArray = root.optJSONArray("habits")
        val habitLogsArray = root.optJSONArray("habitLogs")
        if (tasksArray == null && expensesArray == null && notesArray == null && fixedArray == null && habitsArray == null) {
            throw IllegalArgumentException("Invalid DayFlow backup file: missing DayFlow data sections")
        }

        val parsedTasks = mutableListOf<Task>()
        if (tasksArray != null) {
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val dateIso = obj.optString("dateIso", "").trim()
                if (title.isEmpty() || dateIso.length != 10) continue

                val startMin = if (obj.isNull("startMinute")) null else obj.optInt("startMinute")
                val endMin = if (obj.isNull("endMinute")) null else obj.optInt("endMinute")
                val completedAt = if (obj.isNull("completedAtMillis") || !obj.has("completedAtMillis")) {
                    null
                } else {
                    obj.optLong("completedAtMillis")
                }

                parsedTasks.add(
                    Task(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        description = obj.optString("description", ""),
                        dateIso = dateIso,
                        startMinute = startMin,
                        endMinute = endMin,
                        priority = runCatching { TaskPriority.valueOf(obj.optString("priority")) }
                            .getOrDefault(TaskPriority.MEDIUM),
                        category = runCatching { TaskCategory.valueOf(obj.optString("category")) }
                            .getOrDefault(TaskCategory.PERSONAL),
                        status = runCatching { TaskStatus.valueOf(obj.optString("status")) }
                            .getOrDefault(TaskStatus.PENDING),
                        reminderEnabled = obj.optBoolean("reminderEnabled", false),
                        reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 10),
                        reminderType = runCatching { ReminderType.valueOf(obj.optString("reminderType")) }
                            .getOrDefault(ReminderType.ALARM),
                        alarmMinute = if (obj.has("alarmMinute") && !obj.isNull("alarmMinute")) {
                            obj.optInt("alarmMinute")
                        } else null,
                        postponedCount = obj.optInt("postponedCount", 0),
                        userId = obj.optString("userId", "local_user"),
                        calendarEventId = if (obj.has("calendarEventId") && !obj.isNull("calendarEventId")) {
                            obj.optString("calendarEventId")
                        } else null,
                        syncState = runCatching { SyncState.valueOf(obj.optString("syncState")) }
                            .getOrDefault(SyncState.LOCAL_ONLY),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                        completedAtMillis = completedAt
                    )
                )
            }
        }

        val parsedExpenses = mutableListOf<Expense>()
        if (expensesArray != null) {
            for (i in 0 until expensesArray.length()) {
                val obj = expensesArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val dateIso = obj.optString("dateIso", "").trim()
                val amountCents = obj.optLong("amountCents", 0L)
                if (title.isEmpty() || dateIso.length != 10 || amountCents <= 0L) continue

                val txType = runCatching { TransactionType.valueOf(obj.optString("transactionType")) }
                    .getOrDefault(TransactionType.EXPENSE)
                val source = if (txType == TransactionType.INCOME && obj.has("incomeSource") && !obj.isNull("incomeSource")) {
                    runCatching { IncomeSource.valueOf(obj.optString("incomeSource")) }
                        .getOrDefault(IncomeSource.OTHER)
                } else if (txType == TransactionType.INCOME) {
                    IncomeSource.OTHER
                } else null

                parsedExpenses.add(
                    Expense(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        amountCents = amountCents,
                        transactionType = txType,
                        category = runCatching { ExpenseCategory.valueOf(obj.optString("category")) }
                            .getOrDefault(ExpenseCategory.OTHER),
                        incomeSource = source,
                        paymentMethod = runCatching { PaymentMethod.valueOf(obj.optString("paymentMethod")) }
                            .getOrDefault(PaymentMethod.CARD),
                        dateIso = dateIso,
                        timeMinute = if (obj.has("timeMinute") && !obj.isNull("timeMinute")) {
                            obj.optInt("timeMinute")
                        } else null,
                        note = obj.optString("note", ""),
                        userId = obj.optString("userId", "local_user"),
                        syncState = runCatching { SyncState.valueOf(obj.optString("syncState")) }
                            .getOrDefault(SyncState.LOCAL_ONLY),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedNotes = mutableListOf<Note>()
        if (notesArray != null) {
            for (i in 0 until notesArray.length()) {
                val obj = notesArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                val content = obj.optString("content", "")
                if (title.isEmpty() && content.isBlank()) continue

                parsedNotes.add(
                    Note(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        content = content,
                        category = runCatching { NoteCategory.valueOf(obj.optString("category")) }
                            .getOrDefault(NoteCategory.GENERAL),
                        isPinned = obj.optBoolean("isPinned", false),
                        userId = obj.optString("userId", "local_user"),
                        syncState = runCatching { SyncState.valueOf(obj.optString("syncState")) }
                            .getOrDefault(SyncState.LOCAL_ONLY),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedFixed = mutableListOf<FixedActivity>()
        if (fixedArray != null) {
            for (i in 0 until fixedArray.length()) {
                val obj = fixedArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                parsedFixed.add(
                    FixedActivity(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        category = runCatching { TaskCategory.valueOf(obj.optString("category")) }
                            .getOrDefault(TaskCategory.PERSONAL),
                        priority = runCatching { TaskPriority.valueOf(obj.optString("priority")) }
                            .getOrDefault(TaskPriority.MEDIUM),
                        defaultStartMinute = if (obj.has("defaultStartMinute") && !obj.isNull("defaultStartMinute")) {
                            obj.optInt("defaultStartMinute")
                        } else null,
                        defaultEndMinute = if (obj.has("defaultEndMinute") && !obj.isNull("defaultEndMinute")) {
                            obj.optInt("defaultEndMinute")
                        } else null,
                        reminderEnabled = obj.optBoolean("reminderEnabled", false),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        sortOrder = obj.optInt("sortOrder", i),
                        userId = obj.optString("userId", "local_user"),
                        syncState = runCatching { SyncState.valueOf(obj.optString("syncState")) }
                            .getOrDefault(SyncState.LOCAL_ONLY),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedHabits = mutableListOf<Habit>()
        if (habitsArray != null) {
            for (i in 0 until habitsArray.length()) {
                val obj = habitsArray.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                parsedHabits.add(
                    Habit(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        notes = obj.optString("notes", ""),
                        category = runCatching { HabitCategory.valueOf(obj.optString("category")) }
                            .getOrDefault(HabitCategory.HEALTH),
                        targetCount = obj.optInt("targetCount", 1).coerceAtLeast(1),
                        unitLabel = obj.optString("unitLabel", ""),
                        reminderEnabled = obj.optBoolean("reminderEnabled", false),
                        reminderMinute = if (obj.has("reminderMinute") && !obj.isNull("reminderMinute")) {
                            obj.optInt("reminderMinute")
                        } else null,
                        isArchived = obj.optBoolean("isArchived", false),
                        sortOrder = obj.optInt("sortOrder", i),
                        userId = obj.optString("userId", "local_user"),
                        syncState = runCatching { SyncState.valueOf(obj.optString("syncState")) }
                            .getOrDefault(SyncState.LOCAL_ONLY),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        val parsedHabitLogs = mutableListOf<HabitLog>()
        if (habitLogsArray != null) {
            for (i in 0 until habitLogsArray.length()) {
                val obj = habitLogsArray.optJSONObject(i) ?: continue
                val habitId = obj.optString("habitId", "").trim()
                val dateIso = obj.optString("dateIso", "").trim()
                if (habitId.isEmpty() || dateIso.length != 10) continue
                parsedHabitLogs.add(
                    HabitLog(
                        habitId = habitId,
                        dateIso = dateIso,
                        completedCount = obj.optInt("completedCount", 0).coerceAtLeast(0),
                        status = runCatching { HabitLogStatus.valueOf(obj.optString("status")) }
                            .getOrDefault(HabitLogStatus.COMPLETED),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }
        }

        DayFlowBackupData(
            tasks = parsedTasks,
            expenses = parsedExpenses,
            notes = parsedNotes,
            fixedActivities = parsedFixed,
            habits = parsedHabits,
            habitLogs = parsedHabitLogs
        )
    }

    fun serializeToCsv(tasks: List<Task>): String {
        val sb = StringBuilder()
        sb.appendLine("Title,Date,Start Time,End Time,Priority,Category,Status,Reminder,Notes")
        tasks.forEach { task ->
            val startText = task.startMinute?.let { DateTimeUtil.formatTime(it) } ?: ""
            val endText = task.endMinute?.let { DateTimeUtil.formatTime(it) } ?: ""
            val reminderText = if (task.reminderEnabled) {
                val trigger = task.effectiveAlarmTriggerMinute()?.let { DateTimeUtil.formatTime(it) }
                if (trigger != null) "${task.reminderType.label} ($trigger)" else "${task.reminderMinutesBefore}m before"
            } else "Off"
            val row = listOf(
                escapeCsv(task.title),
                escapeCsv(task.dateIso),
                escapeCsv(startText),
                escapeCsv(endText),
                escapeCsv(task.priority.label),
                escapeCsv(task.category.label),
                escapeCsv(task.status.label),
                escapeCsv(reminderText),
                escapeCsv(task.description)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun serializeExpensesToCsv(expenses: List<Expense>, currencySymbol: String = "$"): String {
        val sb = StringBuilder()
        sb.appendLine("Type,Title,Amount,Category/Source,Payment Method,Date,Time,Why / Notes")
        expenses.forEach { expense ->
            val timeText = expense.timeMinute?.let { DateTimeUtil.formatTime(it) } ?: ""
            val row = listOf(
                escapeCsv(expense.transactionType.shortLabel),
                escapeCsv(expense.title),
                escapeCsv(CurrencyFormatUtil.formatCents(expense.amountCents, currencySymbol)),
                escapeCsv(expense.displayGroupLabel),
                escapeCsv(expense.paymentMethod.label),
                escapeCsv(expense.dateIso),
                escapeCsv(timeText),
                escapeCsv(expense.note)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun serializeNotesToCsv(notes: List<Note>): String {
        val sb = StringBuilder()
        sb.appendLine("Title,Category,Pinned,Words,Updated,Content")
        notes.forEach { note ->
            val row = listOf(
                escapeCsv(note.displayTitle()),
                escapeCsv(note.category.label),
                escapeCsv(if (note.isPinned) "Yes" else "No"),
                escapeCsv(note.wordCount().toString()),
                escapeCsv(NoteFormatUtil.formatUpdatedTimestamp(note.updatedAtMillis)),
                escapeCsv(note.content)
            ).joinToString(",")
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(content)
            }
        } ?: throw IllegalStateException("Could not open file for writing")
    }

    fun readTextFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.readText()
            }
        } ?: throw IllegalStateException("Could not open selected file")
    }
}
