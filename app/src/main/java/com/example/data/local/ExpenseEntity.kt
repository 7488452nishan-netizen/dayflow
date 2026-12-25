package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.IncomeSource
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SyncState
import com.example.domain.model.TransactionType

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amountCents: Long,
    val category: String,
    val paymentMethod: String,
    val dateIso: String,
    val timeMinute: Int?,
    val note: String,
    val userId: String,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val transactionType: String = TransactionType.EXPENSE.name,
    val incomeSource: String? = null
) {
    fun toDomain(): Expense {
        val type = runCatching { TransactionType.valueOf(transactionType) }
            .getOrDefault(TransactionType.EXPENSE)
        val parsedSource = incomeSource?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { IncomeSource.valueOf(raw) }.getOrDefault(IncomeSource.OTHER)
        }
        return Expense(
            id = id,
            title = title,
            amountCents = amountCents,
            transactionType = type,
            category = runCatching { ExpenseCategory.valueOf(category) }.getOrDefault(ExpenseCategory.OTHER),
            incomeSource = if (type == TransactionType.INCOME) (parsedSource ?: IncomeSource.OTHER) else null,
            paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CARD),
            dateIso = dateIso,
            timeMinute = timeMinute,
            note = note,
            userId = userId,
            syncState = runCatching { SyncState.valueOf(syncState) }.getOrDefault(SyncState.LOCAL_ONLY),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        fun fromDomain(expense: Expense): ExpenseEntity = ExpenseEntity(
            id = expense.id,
            title = expense.title,
            amountCents = expense.amountCents,
            category = expense.category.name,
            paymentMethod = expense.paymentMethod.name,
            dateIso = expense.dateIso,
            timeMinute = expense.timeMinute,
            note = expense.note,
            userId = expense.userId,
            syncState = expense.syncState.name,
            createdAtMillis = expense.createdAtMillis,
            updatedAtMillis = expense.updatedAtMillis,
            transactionType = expense.transactionType.name,
            incomeSource = expense.incomeSource?.name
        )
    }
}
