package com.example.domain.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

enum class TransactionType(val label: String, val shortLabel: String) {
    EXPENSE("Cost / Expense", "Cost"),
    INCOME("Earn / Income", "Earn")
}

enum class ExpenseCategory(val label: String) {
    FOOD("Food & Dining"),
    TRANSPORT("Transport"),
    BILLS("Bills & Utilities"),
    SHOPPING("Shopping"),
    HEALTH("Health"),
    ENTERTAINMENT("Entertainment"),
    EDUCATION("Education"),
    OTHER("Other")
}

enum class IncomeSource(val label: String) {
    SALARY("Salary"),
    FREELANCE("Freelance"),
    BUSINESS("Business"),
    ALLOWANCE("Allowance"),
    INVESTMENT("Investment"),
    GIFT("Gift"),
    REFUND("Refund"),
    OTHER("Other")
}

enum class PaymentMethod(val label: String) {
    CARD("Card"),
    CASH("Cash"),
    BANK("Bank / UPI"),
    WALLET("Digital Wallet")
}

data class Expense(
    val id: String,
    val title: String,
    val amountCents: Long,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val incomeSource: IncomeSource? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CARD,
    val dateIso: String,
    val timeMinute: Int? = null,
    val note: String = "",
    val userId: String = "local_user",
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isIncome: Boolean get() = transactionType == TransactionType.INCOME
    val isExpense: Boolean get() = transactionType == TransactionType.EXPENSE
    val displayGroupLabel: String
        get() = if (isIncome) (incomeSource ?: IncomeSource.OTHER).label else category.label
}

data class ExpenseSuggestion(
    val title: String,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val category: ExpenseCategory,
    val incomeSource: IncomeSource? = null,
    val paymentMethod: PaymentMethod,
    val typicalAmountCents: Long,
    val usageCount: Int
)

data class ExpenseCategoryBreakdown(
    val category: ExpenseCategory,
    val totalCents: Long,
    val count: Int,
    val sharePercent: Float
)

data class IncomeSourceBreakdown(
    val source: IncomeSource,
    val totalCents: Long,
    val count: Int,
    val sharePercent: Float
)

data class DailySpendPoint(
    val dateIso: String,
    val label: String,
    val totalCents: Long,
    val earnedCents: Long = 0L
)

data class DailyLedgerSummary(
    val dateIso: String,
    val earnedCents: Long,
    val spentCents: Long,
    val items: List<Expense>
) {
    val netCents: Long get() = earnedCents - spentCents
    val expenseItems: List<Expense> get() = items.filter { it.isExpense }
    val incomeItems: List<Expense> get() = items.filter { it.isIncome }
}

data class MonthlySavingsRecord(
    val year: Int,
    val month: Int,
    val label: String,
    val earnedCents: Long,
    val spentCents: Long,
    val budgetCents: Long = 0L,
    val savingsGoalCents: Long = 0L
) {
    val savedCents: Long get() = earnedCents - spentCents
    val isBudgetExceeded: Boolean get() = budgetCents > 0L && spentCents > budgetCents
    val isSavingsGoalMet: Boolean get() = savingsGoalCents > 0L && savedCents >= savingsGoalCents
    val savingsRatePercent: Float
        get() = if (earnedCents <= 0L) 0f else (savedCents.toFloat() / earnedCents.toFloat()) * 100f
}

data class ExpenseSummary(
    val todayTotalCents: Long = 0L,
    val todayEarnedCents: Long = 0L,
    val weekTotalCents: Long = 0L,
    val weekEarnedCents: Long = 0L,
    val currentMonthTotalCents: Long = 0L,
    val currentMonthEarnedCents: Long = 0L,
    val selectedMonthTotalCents: Long = 0L,
    val selectedMonthEarnedCents: Long = 0L,
    val selectedMonthCount: Int = 0,
    val selectedMonthIncomeCount: Int = 0,
    val selectedMonthExpenseCount: Int = 0,
    val dailyAverageCents: Long = 0L,
    val budgetCents: Long = 0L,
    val savingsGoalCents: Long = 0L,
    val categoryBreakdown: List<ExpenseCategoryBreakdown> = emptyList(),
    val incomeSourceBreakdown: List<IncomeSourceBreakdown> = emptyList(),
    val last7DaysSpend: List<DailySpendPoint> = emptyList(),
    val dailyLedger: List<DailyLedgerSummary> = emptyList(),
    val monthlyHistory: List<MonthlySavingsRecord> = emptyList()
) {
    val budgetUsedRatio: Float
        get() = if (budgetCents <= 0L) 0f else (currentMonthTotalCents.toFloat() / budgetCents.toFloat())

    val remainingBudgetCents: Long
        get() = if (budgetCents <= 0L) 0L else budgetCents - currentMonthTotalCents

    val isBudgetExceeded: Boolean
        get() = budgetCents > 0L && currentMonthTotalCents > budgetCents

    val budgetExceededByCents: Long
        get() = if (isBudgetExceeded) currentMonthTotalCents - budgetCents else 0L

    val selectedMonthBudgetUsedRatio: Float
        get() = if (budgetCents <= 0L) 0f else (selectedMonthTotalCents.toFloat() / budgetCents.toFloat())

    val selectedMonthRemainingBudgetCents: Long
        get() = if (budgetCents <= 0L) 0L else budgetCents - selectedMonthTotalCents

    val selectedMonthIsBudgetExceeded: Boolean
        get() = budgetCents > 0L && selectedMonthTotalCents > budgetCents

    val selectedMonthBudgetExceededByCents: Long
        get() = if (selectedMonthIsBudgetExceeded) selectedMonthTotalCents - budgetCents else 0L

    val netSavedCurrentMonthCents: Long
        get() = currentMonthEarnedCents - currentMonthTotalCents

    val selectedMonthNetSavedCents: Long
        get() = selectedMonthEarnedCents - selectedMonthTotalCents

    val selectedMonthSavingsRatePercent: Float
        get() = if (selectedMonthEarnedCents <= 0L) 0f
        else ((selectedMonthNetSavedCents.toFloat() / selectedMonthEarnedCents.toFloat()) * 100f)

    val currentMonthSavingsRatePercent: Float
        get() = if (currentMonthEarnedCents <= 0L) 0f
        else ((netSavedCurrentMonthCents.toFloat() / currentMonthEarnedCents.toFloat()) * 100f)

    val totalSavedAllMonthsCents: Long
        get() = monthlyHistory.sumOf { it.savedCents }

    fun savingsGoalProgressRatioFor(savedCents: Long): Float =
        if (savingsGoalCents <= 0L) 0f else (savedCents.toFloat() / savingsGoalCents.toFloat()).coerceIn(0f, 1f)

    fun isSavingsGoalMetFor(savedCents: Long): Boolean =
        savingsGoalCents > 0L && savedCents >= savingsGoalCents
}

object CurrencyFormatUtil {
    val SUPPORTED_CURRENCIES = listOf("$", "€", "£", "₹", "¥", "৳")

    fun parseAmountToCents(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value > 999_999_999.99) return null
        return (value * 100.0).roundToLong()
    }

    fun formatCents(amountCents: Long, currencySymbol: String = "$"): String {
        val negative = amountCents < 0L
        val absCents = abs(amountCents)
        val whole = absCents / 100L
        val frac = absCents % 100L
        val formattedWhole = String.format(Locale.US, "%,d", whole)
        val prefix = if (negative) "-$currencySymbol" else currencySymbol
        return String.format(Locale.US, "%s%s.%02d", prefix, formattedWhole, frac)
    }

    fun formatSignedCents(amountCents: Long, currencySymbol: String = "$"): String {
        return when {
            amountCents > 0L -> "+${formatCents(amountCents, currencySymbol)}"
            amountCents < 0L -> formatCents(amountCents, currencySymbol)
            else -> formatCents(0L, currencySymbol)
        }
    }

    fun centsToEditableString(amountCents: Long): String {
        if (amountCents <= 0L) return ""
        val whole = amountCents / 100L
        val frac = amountCents % 100L
        return if (frac == 0L) {
            whole.toString()
        } else {
            String.format(Locale.US, "%d.%02d", whole, frac)
        }
    }
}
