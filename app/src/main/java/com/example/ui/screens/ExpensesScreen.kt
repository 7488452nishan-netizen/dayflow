package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.MonthlyXlsxExporter
import com.example.data.backup.ReportSector
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.DailySpendPoint
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseCategoryBreakdown
import com.example.domain.model.ExpenseSummary
import com.example.domain.model.IncomeSourceBreakdown
import com.example.domain.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseCard
import com.example.ui.components.accentColor
import com.example.ui.theme.CostRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusPending
import com.example.ui.viewmodel.DayFlowUiState
import com.example.ui.viewmodel.ExpenseTypeFilter
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ExpensesScreen(
    uiState: DayFlowUiState,
    onBack: (() -> Unit)? = null,
    onChangeMonth: (Int) -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onSelectCategoryFilter: (ExpenseCategory?) -> Unit,
    onSelectTypeFilter: (ExpenseTypeFilter) -> Unit,
    onOpenDailyDetail: (String) -> Unit,
    onAddExpense: (TransactionType) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onOpenBudgetSettings: () -> Unit,
    onSelectMonth: (Int, Int) -> Unit = { _, _ -> },
    onDownloadReportPng: (android.net.Uri, ReportSector) -> Unit,
    onDownloadMonthlyXlsx: (android.net.Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val summary = uiState.expenseSummary
    val currency = uiState.preferences.currencySymbol
    val isCurrentMonth = uiState.expenseSelectedYear == uiState.today.year &&
        uiState.expenseSelectedMonth == uiState.today.month

    var menuExpanded by remember { mutableStateOf(false) }

    val pngExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        uri?.let { onDownloadReportPng(it, ReportSector.FINANCE) }
    }

    val xlsxExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MonthlyXlsxExporter.MIME_TYPE)
    ) { uri ->
        uri?.let { onDownloadMonthlyXlsx(it) }
    }

    val groupedByDate = remember(uiState.filteredMonthExpenses) {
        uiState.filteredMonthExpenses
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Back, Daily Detail & Menu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("expenses_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Earn & Cost Tracker",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Offline income, spending & savings ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenBudgetSettings,
                        modifier = Modifier.testTag("expenses_header_budget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Budget and savings settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onOpenDailyDetail(uiState.today.toIsoString()) },
                        modifier = Modifier.testTag("expenses_daily_detail_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarViewDay,
                            contentDescription = "Daily spending detail",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("expenses_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Ledger menu"
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Daily Detail View") },
                                leadingIcon = { Icon(Icons.Filled.CalendarViewDay, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenDailyDetail(uiState.today.toIsoString())
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Budget & Savings Goals") },
                                leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenBudgetSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Full Monthly Report (.xlsx)") },
                                leadingIcon = { Icon(Icons.Filled.TableChart, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    xlsxExportLauncher.launch(
                                        MonthlyXlsxExporter.suggestedFileName(
                                            uiState.expenseSelectedYear,
                                            uiState.expenseSelectedMonth
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("expenses_export_xlsx_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Download Visual Report (PNG)") },
                                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    pngExportLauncher.launch("${ReportSector.FINANCE.fileSlug}_${uiState.expenseSelectedYear}_${uiState.expenseSelectedMonth}.png")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Quick Dual-Side Add Actions (Cost vs Earn)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onAddExpense(TransactionType.EXPENSE) },
                    colors = ButtonDefaults.buttonColors(containerColor = CostRose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("expenses_add_cost_button")
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Cost")
                }
                Button(
                    onClick = { onAddExpense(TransactionType.INCOME) },
                    colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("expenses_add_earn_button")
                ) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Earning")
                }
            }
        }

        // Month Navigation Row
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onChangeMonth(-1) },
                        modifier = Modifier.testTag("expenses_prev_month_button")
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = DateTimeUtil.formatMonthYear(
                                uiState.expenseSelectedYear,
                                uiState.expenseSelectedMonth
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (!isCurrentMonth) {
                            TextButton(onClick = onJumpToCurrentMonth) {
                                Text("This Month")
                            }
                        }
                    }
                    IconButton(
                        onClick = { onChangeMonth(1) },
                        modifier = Modifier.testTag("expenses_next_month_button")
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Dual-Sided Earn vs. Cost Hero Summary + Monthly Savings & Budget Exceeded Status
        item {
            EarnVsCostHeroCard(
                summary = summary,
                currencySymbol = currency,
                isCurrentMonth = isCurrentMonth,
                onOpenBudgetSettings = onOpenBudgetSettings,
                onOpenTodayDetail = { onOpenDailyDetail(uiState.today.toIsoString()) }
            )
        }

        // Monthly Saved Money History (all months)
        if (summary.monthlyHistory.isNotEmpty()) {
            item {
                MonthlySavedMoneyCard(
                    records = summary.monthlyHistory,
                    totalSavedAllMonthsCents = summary.totalSavedAllMonthsCents,
                    selectedYear = uiState.expenseSelectedYear,
                    selectedMonth = uiState.expenseSelectedMonth,
                    currencySymbol = currency,
                    onSelectMonth = onSelectMonth,
                    onOpenBudgetSettings = onOpenBudgetSettings
                )
            }
        }

        // 7-Day Grouped Earn vs. Cost Chart
        item {
            SevenDayEarnCostChartCard(
                points = summary.last7DaysSpend,
                currencySymbol = currency,
                onTapDay = { dateIso -> onOpenDailyDetail(dateIso) }
            )
        }

        // Breakdowns: Earning Sources & Cost Categories
        if (summary.incomeSourceBreakdown.isNotEmpty()) {
            item {
                IncomeSourceBreakdownCard(
                    sources = summary.incomeSourceBreakdown,
                    currencySymbol = currency
                )
            }
        }

        if (summary.categoryBreakdown.isNotEmpty()) {
            item {
                ExpenseCategoryBreakdownCard(
                    categories = summary.categoryBreakdown,
                    currencySymbol = currency
                )
            }
        }

        // Ledger Type Filter (All / Cost / Earn)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpenseTypeFilter.entries.forEach { tf ->
                    val selected = uiState.expenseTypeFilter == tf
                    val color = when (tf) {
                        ExpenseTypeFilter.INCOME -> IncomeGreen
                        ExpenseTypeFilter.EXPENSE -> CostRose
                        ExpenseTypeFilter.ALL -> MaterialTheme.colorScheme.primary
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTypeFilter(tf) },
                        label = { Text(tf.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.2f),
                            selectedLabelColor = color
                        ),
                        modifier = Modifier.testTag("ledger_filter_${tf.name.lowercase()}")
                    )
                }
            }
        }

        // Cost Category Filter Chips (when viewing All or Cost)
        if (uiState.expenseTypeFilter != ExpenseTypeFilter.INCOME) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.expenseCategoryFilter == null,
                        onClick = { onSelectCategoryFilter(null) },
                        label = { Text("All Cost Categories") },
                        modifier = Modifier.testTag("expense_filter_all")
                    )
                    ExpenseCategory.entries.forEach { cat ->
                        val catColor = cat.accentColor()
                        FilterChip(
                            selected = uiState.expenseCategoryFilter == cat,
                            onClick = {
                                onSelectCategoryFilter(if (uiState.expenseCategoryFilter == cat) null else cat)
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.2f),
                                selectedLabelColor = catColor
                            ),
                            modifier = Modifier.testTag("expense_filter_${cat.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Ledger Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Ledger",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${uiState.filteredMonthExpenses.size} entr${if (uiState.filteredMonthExpenses.size == 1) "y" else "ies"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (groupedByDate.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No entries recorded",
                    subtitle = "Add your earnings and daily costs to see net monthly savings, budget alerts, and per-day details.",
                    actionLabel = "Add First Cost",
                    onActionClick = { onAddExpense(TransactionType.EXPENSE) }
                )
            }
        } else {
            groupedByDate.forEach { (dateIso, dayItems) ->
                val day = LocalDay.fromIsoString(dateIso)
                val dayLabel = when {
                    day == null -> dateIso
                    day == uiState.today -> "Today • ${DateTimeUtil.formatShortDate(day)}"
                    else -> DateTimeUtil.formatFullDate(day)
                }
                val dayEarned = dayItems.filter { it.isIncome }.sumOf { it.amountCents }
                val daySpent = dayItems.filter { it.isExpense }.sumOf { it.amountCents }

                item(key = "header_$dateIso") {
                    Surface(
                        onClick = { onOpenDailyDetail(dateIso) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_day_header_$dateIso")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap for full day breakdown & reasons",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (dayEarned > 0L) {
                                    Text(
                                        text = "+${CurrencyFormatUtil.formatCents(dayEarned, currency)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = IncomeGreen
                                    )
                                }
                                if (daySpent > 0L) {
                                    Text(
                                        text = "-${CurrencyFormatUtil.formatCents(daySpent, currency)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = CostRose
                                    )
                                }
                            }
                        }
                    }
                }

                items(dayItems, key = { it.id }) { expense ->
                    ExpenseCard(
                        expense = expense,
                        currencySymbol = currency,
                        onEdit = { onEditExpense(expense) },
                        onDelete = { onDeleteExpense(expense) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun EarnVsCostHeroCard(
    summary: ExpenseSummary,
    currencySymbol: String,
    isCurrentMonth: Boolean,
    onOpenBudgetSettings: () -> Unit,
    onOpenTodayDetail: () -> Unit
) {
    val earned = if (isCurrentMonth) summary.currentMonthEarnedCents else summary.selectedMonthEarnedCents
    val spent = if (isCurrentMonth) summary.currentMonthTotalCents else summary.selectedMonthTotalCents
    val net = earned - spent
    val isSaved = net >= 0L
    val netColor = if (isSaved) IncomeGreen else CostRose

    val budgetRatioRaw = if (isCurrentMonth) summary.budgetUsedRatio else summary.selectedMonthBudgetUsedRatio
    val isBudgetExceeded = if (isCurrentMonth) summary.isBudgetExceeded else summary.selectedMonthIsBudgetExceeded
    val remainingBudget = if (isCurrentMonth) summary.remainingBudgetCents else summary.selectedMonthRemainingBudgetCents
    val exceededBy = if (isCurrentMonth) summary.budgetExceededByCents else summary.selectedMonthBudgetExceededByCents
    val budgetUsedRatio = budgetRatioRaw.coerceIn(0f, 1f)
    val budgetBarColor = when {
        summary.budgetCents <= 0L -> MaterialTheme.colorScheme.primary
        isBudgetExceeded -> CostRose
        budgetRatioRaw >= 0.8f -> StatusPending
        else -> IncomeGreen
    }
    val savingsGoalRatio = summary.savingsGoalProgressRatioFor(net)
    val savingsGoalMet = summary.isSavingsGoalMetFor(net)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = if (isSaved) "Net saved this month" else "Monthly deficit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyFormatUtil.formatSignedCents(net, currencySymbol),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = netColor
                    )
                }
                TextButton(
                    onClick = onOpenBudgetSettings,
                    modifier = Modifier.testTag("expenses_budget_button")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Budget")
                }
            }

            // Dual-sided Earn vs. Cost separated by quiet hairline
            androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Earned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "+${CurrencyFormatUtil.formatCents(earned, currencySymbol)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IncomeGreen
                    )
                    Text(
                        text = "Today +${CurrencyFormatUtil.formatCents(summary.todayEarnedCents, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "-${CurrencyFormatUtil.formatCents(spent, currencySymbol)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CostRose
                    )
                    Text(
                        text = "Today -${CurrencyFormatUtil.formatCents(summary.todayTotalCents, currencySymbol)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Earn vs. Cost hairline split bar
            val totalFlow = max(1L, earned + spent).toFloat()
            val earnFraction = (earned / totalFlow).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (earned > 0L) {
                    Box(
                        modifier = Modifier
                            .weight(earnFraction.coerceAtLeast(0.02f))
                            .height(6.dp)
                            .background(IncomeGreen)
                    )
                }
                if (spent > 0L) {
                    Box(
                        modifier = Modifier
                            .weight((1f - earnFraction).coerceAtLeast(0.02f))
                            .height(6.dp)
                            .background(CostRose)
                    )
                }
            }

            // Monthly Budget Status Banner
            if (summary.budgetCents > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Monthly budget: ${CurrencyFormatUtil.formatCents(summary.budgetCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isBudgetExceeded) {
                                "Over by ${CurrencyFormatUtil.formatCents(exceededBy, currencySymbol)}"
                            } else {
                                "${CurrencyFormatUtil.formatCents(remainingBudget, currencySymbol)} left"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = budgetBarColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(budgetUsedRatio)
                                .height(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(budgetBarColor)
                        )
                    }
                }
            } else {
                TextButton(
                    onClick = onOpenBudgetSettings,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+ Set a monthly budget limit", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Monthly Savings Goal Progress
            if (summary.savingsGoalCents > 0L) {
                val goalColor = if (savingsGoalMet) IncomeGreen else MaterialTheme.colorScheme.primary
                val diff = net - summary.savingsGoalCents
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Savings goal: ${CurrencyFormatUtil.formatCents(summary.savingsGoalCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (savingsGoalMet) {
                                "Goal met (+${CurrencyFormatUtil.formatCents(diff, currencySymbol)} extra)"
                            } else {
                                "${CurrencyFormatUtil.formatCents(summary.savingsGoalCents - net, currencySymbol)} to go"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = goalColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(savingsGoalRatio)
                                .height(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(goalColor)
                        )
                    }
                }
            } else {
                TextButton(
                    onClick = onOpenBudgetSettings,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("+ Set a monthly savings goal", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Shortcut row for Today's detail breakdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenTodayDetail),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Avg daily cost: ${CurrencyFormatUtil.formatCents(summary.dailyAverageCents, currencySymbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Open Today's Detail →",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MonthlySavedMoneyCard(
    records: List<com.example.domain.model.MonthlySavingsRecord>,
    totalSavedAllMonthsCents: Long,
    selectedYear: Int,
    selectedMonth: Int,
    currencySymbol: String,
    onSelectMonth: (Int, Int) -> Unit,
    onOpenBudgetSettings: () -> Unit
) {
    val totalColor = if (totalSavedAllMonthsCents >= 0L) IncomeGreen else CostRose
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_saved_money_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Saved Money",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Total across ${records.size} month${if (records.size == 1) "" else "s"}: ${
                            CurrencyFormatUtil.formatSignedCents(totalSavedAllMonthsCents, currencySymbol)
                        }",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = totalColor
                    )
                }
                TextButton(
                    onClick = onOpenBudgetSettings,
                    modifier = Modifier.testTag("monthly_saved_goals_button")
                ) {
                    Text("Goals")
                }
            }

            records.take(6).forEachIndexed { index, rec ->
                if (index > 0) {
                    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                val isSelected = rec.year == selectedYear && rec.month == selectedMonth
                val savedColor = if (rec.savedCents >= 0L) IncomeGreen else CostRose
                val statusLabel = when {
                    rec.isSavingsGoalMet -> "Goal met"
                    rec.isBudgetExceeded -> "Over budget"
                    rec.budgetCents > 0L -> "Within budget"
                    else -> null
                }
                val statusColor = when {
                    rec.isSavingsGoalMet -> IncomeGreen
                    rec.isBudgetExceeded -> CostRose
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                            else androidx.compose.ui.graphics.Color.Transparent
                        )
                        .clickable { onSelectMonth(rec.year, rec.month) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("monthly_saved_row_${rec.year}_${rec.month}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = rec.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (statusLabel != null) {
                                Text(
                                    text = "· $statusLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }
                        }
                        Text(
                            text = "Earn ${CurrencyFormatUtil.formatCents(rec.earnedCents, currencySymbol)} · Cost ${CurrencyFormatUtil.formatCents(rec.spentCents, currencySymbol)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = CurrencyFormatUtil.formatSignedCents(rec.savedCents, currencySymbol),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = savedColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SevenDayEarnCostChartCard(
    points: List<DailySpendPoint>,
    currencySymbol: String,
    onTapDay: (String) -> Unit
) {
    val maxVal = max(1L, points.maxOfOrNull { max(it.totalCents, it.earnedCents) } ?: 1L)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                Text("Last 7 Days: Earn vs. Cost", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(IncomeGreen))
                        Text("Earn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CostRose))
                        Text("Cost", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.28f).coerceAtMost(18.dp.toPx())
                val chartHeight = size.height

                points.forEachIndexed { idx, pt ->
                    val slotStart = idx * slotWidth
                    val earnLeft = slotStart + slotWidth * 0.2f
                    val costLeft = slotStart + slotWidth * 0.52f

                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(earnLeft, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(costLeft, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    if (pt.earnedCents > 0L) {
                        val h = ((pt.earnedCents.toFloat() / maxVal.toFloat()) * chartHeight).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            color = IncomeGreen,
                            topLeft = Offset(earnLeft, chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                    if (pt.totalCents > 0L) {
                        val h = ((pt.totalCents.toFloat() / maxVal.toFloat()) * chartHeight).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            color = CostRose,
                            topLeft = Offset(costLeft, chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onTapDay(pt.dateIso) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val netDay = pt.earnedCents - pt.totalCents
                        Text(
                            text = if (pt.earnedCents == 0L && pt.totalCents == 0L) "—"
                            else CurrencyFormatUtil.formatSignedCents(netDay, currencySymbol).substringBefore("."),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = when {
                                netDay > 0L -> IncomeGreen
                                netDay < 0L -> CostRose
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomeSourceBreakdownCard(
    sources: List<IncomeSourceBreakdown>,
    currencySymbol: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Earning Sources", style = MaterialTheme.typography.titleMedium, color = IncomeGreen)
            sources.forEach { item ->
                val color = item.source.accentColor()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.source.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        Text(
                            text = "+${CurrencyFormatUtil.formatCents(item.totalCents, currencySymbol)} (${item.sharePercent.roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = color
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((item.sharePercent / 100f).coerceIn(0.05f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseCategoryBreakdownCard(
    categories: List<ExpenseCategoryBreakdown>,
    currencySymbol: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Cost Categories", style = MaterialTheme.typography.titleMedium, color = CostRose)
            categories.forEach { item ->
                val catColor = item.category.accentColor()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.category.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        Text(
                            text = "-${CurrencyFormatUtil.formatCents(item.totalCents, currencySymbol)} (${item.sharePercent.roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((item.sharePercent / 100f).coerceIn(0.05f, 1f))
                                .height(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(catColor)
                        )
                    }
                }
            }
        }
    }
}
