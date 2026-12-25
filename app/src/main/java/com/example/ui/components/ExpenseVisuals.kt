package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.IncomeSource
import com.example.domain.model.PaymentMethod
import com.example.ui.theme.CostRose
import com.example.ui.theme.ExpenseBills
import com.example.ui.theme.ExpenseEducation
import com.example.ui.theme.ExpenseEntertainment
import com.example.ui.theme.ExpenseFood
import com.example.ui.theme.ExpenseHealth
import com.example.ui.theme.ExpenseOther
import com.example.ui.theme.ExpenseShopping
import com.example.ui.theme.ExpenseTransport
import com.example.ui.theme.IncomeAllowance
import com.example.ui.theme.IncomeBusiness
import com.example.ui.theme.IncomeFreelance
import com.example.ui.theme.IncomeGift
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeInvestment
import com.example.ui.theme.IncomeOther
import com.example.ui.theme.IncomeRefund
import com.example.ui.theme.IncomeSalary
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateTimeUtil

fun ExpenseCategory.accentColor(): Color = when (this) {
    ExpenseCategory.FOOD -> ExpenseFood
    ExpenseCategory.TRANSPORT -> ExpenseTransport
    ExpenseCategory.BILLS -> ExpenseBills
    ExpenseCategory.SHOPPING -> ExpenseShopping
    ExpenseCategory.HEALTH -> ExpenseHealth
    ExpenseCategory.ENTERTAINMENT -> ExpenseEntertainment
    ExpenseCategory.EDUCATION -> ExpenseEducation
    ExpenseCategory.OTHER -> ExpenseOther
}

fun ExpenseCategory.icon(): ImageVector = when (this) {
    ExpenseCategory.FOOD -> Icons.Filled.Restaurant
    ExpenseCategory.TRANSPORT -> Icons.Filled.DirectionsCar
    ExpenseCategory.BILLS -> Icons.Filled.ReceiptLong
    ExpenseCategory.SHOPPING -> Icons.Filled.ShoppingBag
    ExpenseCategory.HEALTH -> Icons.Filled.LocalHospital
    ExpenseCategory.ENTERTAINMENT -> Icons.Filled.Movie
    ExpenseCategory.EDUCATION -> Icons.Filled.School
    ExpenseCategory.OTHER -> Icons.Filled.Category
}

fun IncomeSource.accentColor(): Color = when (this) {
    IncomeSource.SALARY -> IncomeSalary
    IncomeSource.FREELANCE -> IncomeFreelance
    IncomeSource.BUSINESS -> IncomeBusiness
    IncomeSource.ALLOWANCE -> IncomeAllowance
    IncomeSource.INVESTMENT -> IncomeInvestment
    IncomeSource.GIFT -> IncomeGift
    IncomeSource.REFUND -> IncomeRefund
    IncomeSource.OTHER -> IncomeOther
}

fun IncomeSource.icon(): ImageVector = when (this) {
    IncomeSource.SALARY -> Icons.Filled.Payments
    IncomeSource.FREELANCE -> Icons.Filled.Work
    IncomeSource.BUSINESS -> Icons.Filled.Storefront
    IncomeSource.ALLOWANCE -> Icons.Filled.AccountBalanceWallet
    IncomeSource.INVESTMENT -> Icons.Filled.TrendingUp
    IncomeSource.GIFT -> Icons.Filled.CardGiftcard
    IncomeSource.REFUND -> Icons.Filled.Replay
    IncomeSource.OTHER -> Icons.Filled.Category
}

fun PaymentMethod.icon(): ImageVector = when (this) {
    PaymentMethod.CARD -> Icons.Filled.CreditCard
    PaymentMethod.CASH -> Icons.Filled.Payments
    PaymentMethod.BANK -> Icons.Filled.AccountBalance
    PaymentMethod.WALLET -> Icons.Filled.AccountBalanceWallet
}

@Composable
fun ExpenseCard(
    expense: Expense,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isIncome = expense.isIncome
    val badgeColor = if (isIncome) {
        (expense.incomeSource ?: IncomeSource.OTHER).accentColor()
    } else {
        expense.category.accentColor()
    }
    val badgeIcon = if (isIncome) {
        (expense.incomeSource ?: IncomeSource.OTHER).icon()
    } else {
        expense.category.icon()
    }
    val amountColor = if (isIncome) IncomeGreen else CostRose
    val signedAmount = if (isIncome) {
        "+${CurrencyFormatUtil.formatCents(expense.amountCents, currencySymbol)}"
    } else {
        "-${CurrencyFormatUtil.formatCents(expense.amountCents, currencySymbol)}"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("expense_card_${expense.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = expense.displayGroupLabel,
                    tint = badgeColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = if (isIncome) "Earned" else "Spent",
                        tint = amountColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = expense.displayGroupLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = expense.paymentMethod.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = buildString {
                            append(expense.paymentMethod.label)
                            expense.timeMinute?.let {
                                append(" • ")
                                append(DateTimeUtil.formatTime(it))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (expense.note.isNotBlank()) {
                    Text(
                        text = "Why: ${expense.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = signedAmount,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = amountColor
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("expense_delete_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
