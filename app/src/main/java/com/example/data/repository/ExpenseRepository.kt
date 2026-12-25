package com.example.data.repository

import com.example.data.local.ExpenseDao
import com.example.data.local.ExpenseEntity
import com.example.domain.model.DailyLedgerSummary
import com.example.domain.model.DailySpendPoint
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseCategoryBreakdown
import com.example.domain.model.ExpenseSuggestion
import com.example.domain.model.ExpenseSummary
import com.example.domain.model.IncomeSource
import com.example.domain.model.IncomeSourceBreakdown
import com.example.domain.model.MonthlySavingsRecord
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID

class ExpenseRepository(
    private val expenseDao: ExpenseDao
) {
    val allExpenses: Flow<List<Expense>> = expenseDao.observeAllExpenses().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun getAllExpensesOneShot(): List<Expense> =
        expenseDao.getAllExpensesOneShot().map { it.toDomain() }

    suspend fun upsertExpense(expense: Expense) {
        val now = System.currentTimeMillis()
        val finalExpense = expense.copy(
            title = expense.title.trim(),
            incomeSource = if (expense.isIncome) (expense.incomeSource ?: IncomeSource.OTHER) else null,
            note = expense.note.trim(),
            updatedAtMillis = now
        )
        expenseDao.insertExpense(ExpenseEntity.fromDomain(finalExpense))
    }

    suspend fun createExpense(
        title: String,
        amountCents: Long,
        category: ExpenseCategory = ExpenseCategory.FOOD,
        paymentMethod: PaymentMethod = PaymentMethod.CARD,
        dateIso: String = DateTimeUtil.today().toIsoString(),
        timeMinute: Int? = DateTimeUtil.currentMinuteOfDay(),
        note: String = "",
        transactionType: TransactionType = TransactionType.EXPENSE,
        incomeSource: IncomeSource? = null
    ): Expense {
        val now = System.currentTimeMillis()
        val expense = Expense(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            amountCents = amountCents,
            transactionType = transactionType,
            category = category,
            incomeSource = if (transactionType == TransactionType.INCOME) (incomeSource ?: IncomeSource.OTHER) else null,
            paymentMethod = paymentMethod,
            dateIso = dateIso,
            timeMinute = timeMinute,
            note = note.trim(),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        expenseDao.insertExpense(ExpenseEntity.fromDomain(expense))
        return expense
    }

    suspend fun deleteExpense(expenseId: String) {
        expenseDao.deleteExpenseById(expenseId)
    }

    suspend fun replaceAllExpenses(expenses: List<Expense>) {
        expenseDao.replaceAllExpenses(expenses.map { ExpenseEntity.fromDomain(it) })
    }

    suspend fun mergeExpenses(expenses: List<Expense>): Int {
        if (expenses.isEmpty()) return 0
        val existingIds = expenseDao.getAllExpensesOneShot().map { it.id }.toSet()
        val toInsert = expenses.filter { it.id !in existingIds }
        if (toInsert.isNotEmpty()) {
            expenseDao.insertExpenses(toInsert.map { ExpenseEntity.fromDomain(it) })
        }
        return toInsert.size
    }

    fun buildSuggestions(
        expenses: List<Expense>,
        query: String = "",
        filterType: TransactionType? = null
    ): List<ExpenseSuggestion> {
        val cleanQuery = query.trim()
        val grouped = expenses
            .filter { it.title.isNotBlank() && (filterType == null || it.transactionType == filterType) }
            .groupBy { "${it.transactionType.name}:${it.title.trim().lowercase()}" }

        return grouped.values
            .map { group ->
                val latest = group.maxByOrNull { it.updatedAtMillis } ?: group.first()
                val topCategory = group.groupingBy { it.category }.eachCount()
                    .maxByOrNull { it.value }?.key ?: latest.category
                val topSource = if (latest.isIncome) {
                    group.mapNotNull { it.incomeSource }.groupingBy { it }.eachCount()
                        .maxByOrNull { it.value }?.key ?: latest.incomeSource ?: IncomeSource.OTHER
                } else null
                val topMethod = group.groupingBy { it.paymentMethod }.eachCount()
                    .maxByOrNull { it.value }?.key ?: latest.paymentMethod
                ExpenseSuggestion(
                    title = latest.title.trim(),
                    transactionType = latest.transactionType,
                    category = topCategory,
                    incomeSource = topSource,
                    paymentMethod = topMethod,
                    typicalAmountCents = latest.amountCents,
                    usageCount = group.size
                )
            }
            .filter { suggestion ->
                cleanQuery.isEmpty() || suggestion.title.contains(cleanQuery, ignoreCase = true)
            }
            .sortedWith(compareByDescending<ExpenseSuggestion> { it.usageCount }.thenBy { it.title.lowercase() })
            .take(12)
    }

    fun computeSummary(
        expenses: List<Expense>,
        selectedYear: Int,
        selectedMonth: Int,
        budgetCents: Long,
        weekStartsOnMonday: Boolean,
        savingsGoalCents: Long = 0L
    ): ExpenseSummary {
        val today = DateTimeUtil.today()
        val todayIso = today.toIsoString()
        val weekSet = DateTimeUtil.weekDaysAround(today, weekStartsOnMonday)
            .map { it.toIsoString() }
            .toSet()

        val currentMonthPrefix = String.format(Locale.US, "%04d-%02d-", today.year, today.month)
        val selectedMonthPrefix = String.format(Locale.US, "%04d-%02d-", selectedYear, selectedMonth)

        val todayItems = expenses.filter { it.dateIso == todayIso }
        val todaySpent = todayItems.filter { it.isExpense }.sumOf { it.amountCents }
        val todayEarned = todayItems.filter { it.isIncome }.sumOf { it.amountCents }

        val weekItems = expenses.filter { it.dateIso in weekSet }
        val weekSpent = weekItems.filter { it.isExpense }.sumOf { it.amountCents }
        val weekEarned = weekItems.filter { it.isIncome }.sumOf { it.amountCents }

        val currentMonthItems = expenses.filter { it.dateIso.startsWith(currentMonthPrefix) }
        val currentMonthSpent = currentMonthItems.filter { it.isExpense }.sumOf { it.amountCents }
        val currentMonthEarned = currentMonthItems.filter { it.isIncome }.sumOf { it.amountCents }

        val selectedMonthItems = expenses.filter { it.dateIso.startsWith(selectedMonthPrefix) }
        val selectedMonthExpenseItems = selectedMonthItems.filter { it.isExpense }
        val selectedMonthIncomeItems = selectedMonthItems.filter { it.isIncome }

        val selectedMonthSpent = selectedMonthExpenseItems.sumOf { it.amountCents }
        val selectedMonthEarned = selectedMonthIncomeItems.sumOf { it.amountCents }

        val activeExpenseDaysInMonth = selectedMonthExpenseItems.map { it.dateIso }.distinct().size.coerceAtLeast(1)
        val dailyAvg = if (selectedMonthExpenseItems.isEmpty()) 0L else selectedMonthSpent / activeExpenseDaysInMonth

        val categoryBreakdown = ExpenseCategory.entries.mapNotNull { category ->
            val catItems = selectedMonthExpenseItems.filter { it.category == category }
            if (catItems.isEmpty()) null else {
                val catTotal = catItems.sumOf { it.amountCents }
                val share = if (selectedMonthSpent > 0L) (catTotal.toFloat() / selectedMonthSpent.toFloat()) * 100f else 0f
                ExpenseCategoryBreakdown(
                    category = category,
                    totalCents = catTotal,
                    count = catItems.size,
                    sharePercent = share
                )
            }
        }.sortedByDescending { it.totalCents }

        val incomeBreakdown = IncomeSource.entries.mapNotNull { source ->
            val srcItems = selectedMonthIncomeItems.filter { (it.incomeSource ?: IncomeSource.OTHER) == source }
            if (srcItems.isEmpty()) null else {
                val srcTotal = srcItems.sumOf { it.amountCents }
                val share = if (selectedMonthEarned > 0L) (srcTotal.toFloat() / selectedMonthEarned.toFloat()) * 100f else 0f
                IncomeSourceBreakdown(
                    source = source,
                    totalCents = srcTotal,
                    count = srcItems.size,
                    sharePercent = share
                )
            }
        }.sortedByDescending { it.totalCents }

        val byDateAll = expenses.groupBy { it.dateIso }
        val last7Days = (-6..0).map { offset ->
            val day = today.plusDays(offset)
            val iso = day.toIsoString()
            val dayItems = byDateAll[iso].orEmpty()
            DailySpendPoint(
                dateIso = iso,
                label = DateTimeUtil.formatShortWeekday(day),
                totalCents = dayItems.filter { it.isExpense }.sumOf { it.amountCents },
                earnedCents = dayItems.filter { it.isIncome }.sumOf { it.amountCents }
            )
        }

        val dailyLedger = selectedMonthItems
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
            .map { (dateIso, dayItems) ->
                DailyLedgerSummary(
                    dateIso = dateIso,
                    earnedCents = dayItems.filter { it.isIncome }.sumOf { it.amountCents },
                    spentCents = dayItems.filter { it.isExpense }.sumOf { it.amountCents },
                    items = dayItems.sortedWith(
                        compareByDescending<Expense> { it.timeMinute ?: -1 }
                            .thenByDescending { it.updatedAtMillis }
                    )
                )
            }

        val monthKeys = expenses
            .mapNotNull { exp ->
                val parts = exp.dateIso.split("-")
                val y = parts.getOrNull(0)?.toIntOrNull()
                val m = parts.getOrNull(1)?.toIntOrNull()
                if (y != null && m != null && m in 1..12) y to m else null
            }
            .toMutableSet()
        monthKeys.add(today.year to today.month)
        monthKeys.add(selectedYear to selectedMonth)

        val monthlyHistory = monthKeys
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
            .map { (y, m) ->
                val prefix = String.format(Locale.US, "%04d-%02d-", y, m)
                val itemsForMonth = expenses.filter { it.dateIso.startsWith(prefix) }
                MonthlySavingsRecord(
                    year = y,
                    month = m,
                    label = DateTimeUtil.formatMonthYear(y, m),
                    earnedCents = itemsForMonth.filter { it.isIncome }.sumOf { it.amountCents },
                    spentCents = itemsForMonth.filter { it.isExpense }.sumOf { it.amountCents },
                    budgetCents = budgetCents,
                    savingsGoalCents = savingsGoalCents
                )
            }

        return ExpenseSummary(
            todayTotalCents = todaySpent,
            todayEarnedCents = todayEarned,
            weekTotalCents = weekSpent,
            weekEarnedCents = weekEarned,
            currentMonthTotalCents = currentMonthSpent,
            currentMonthEarnedCents = currentMonthEarned,
            selectedMonthTotalCents = selectedMonthSpent,
            selectedMonthEarnedCents = selectedMonthEarned,
            selectedMonthCount = selectedMonthItems.size,
            selectedMonthIncomeCount = selectedMonthIncomeItems.size,
            selectedMonthExpenseCount = selectedMonthExpenseItems.size,
            dailyAverageCents = dailyAvg,
            budgetCents = budgetCents,
            savingsGoalCents = savingsGoalCents,
            categoryBreakdown = categoryBreakdown,
            incomeSourceBreakdown = incomeBreakdown,
            last7DaysSpend = last7Days,
            dailyLedger = dailyLedger,
            monthlyHistory = monthlyHistory
        )
    }

    fun getDailyLedgerForDate(expenses: List<Expense>, dateIso: String): DailyLedgerSummary {
        val dayItems = expenses
            .filter { it.dateIso == dateIso }
            .sortedWith(
                compareByDescending<Expense> { it.timeMinute ?: -1 }
                    .thenByDescending { it.updatedAtMillis }
            )
        return DailyLedgerSummary(
            dateIso = dateIso,
            earnedCents = dayItems.filter { it.isIncome }.sumOf { it.amountCents },
            spentCents = dayItems.filter { it.isExpense }.sumOf { it.amountCents },
            items = dayItems
        )
    }
}
