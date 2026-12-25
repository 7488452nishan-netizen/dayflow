package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseSuggestion
import com.example.domain.model.IncomeSource
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.ui.theme.CostRose
import com.example.ui.theme.IncomeGreen
import com.example.util.DateTimeUtil
import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    existingExpense: Expense?,
    currencySymbol: String,
    suggestions: List<ExpenseSuggestion>,
    initialType: TransactionType = TransactionType.EXPENSE,
    initialDate: LocalDay = DateTimeUtil.today(),
    onDismiss: () -> Unit,
    onSave: (Expense) -> Unit,
    onDelete: ((Expense) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { DateTimeUtil.today() }

    var transactionType by remember(existingExpense, initialType) {
        mutableStateOf(existingExpense?.transactionType ?: initialType)
    }
    var title by remember(existingExpense) { mutableStateOf(existingExpense?.title.orEmpty()) }
    var amountText by remember(existingExpense) {
        mutableStateOf(
            existingExpense?.amountCents?.let { CurrencyFormatUtil.centsToEditableString(it) }.orEmpty()
        )
    }
    var selectedDate by remember(existingExpense, initialDate) {
        mutableStateOf(existingExpense?.dateIso?.let { LocalDay.fromIsoString(it) } ?: initialDate)
    }
    var timeMinute by remember(existingExpense) {
        mutableStateOf(existingExpense?.timeMinute ?: DateTimeUtil.currentMinuteOfDay())
    }
    var category by remember(existingExpense) {
        mutableStateOf(existingExpense?.category ?: ExpenseCategory.FOOD)
    }
    var incomeSource by remember(existingExpense) {
        mutableStateOf(existingExpense?.incomeSource ?: IncomeSource.SALARY)
    }
    var paymentMethod by remember(existingExpense) {
        mutableStateOf(existingExpense?.paymentMethod ?: PaymentMethod.CARD)
    }
    var note by remember(existingExpense) { mutableStateOf(existingExpense?.note.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val isIncome = transactionType == TransactionType.INCOME
    val accent = if (isIncome) IncomeGreen else CostRose

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeUtil.localDayToDatePickerMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = DateTimeUtil.datePickerMillisToLocalDay(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val defaultMin = timeMinute
        val pickerState = rememberTimePickerState(
            initialHour = defaultMin / 60,
            initialMinute = defaultMin % 60
        )
        Dialog(
            onDismissRequest = { showTimePicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .padding(16.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        if (isIncome) "Pick Earning Time" else "Pick Expense Time",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TimePicker(state = pickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                timeMinute = pickerState.hour * 60 + pickerState.minute
                                showTimePicker = false
                            }
                        ) { Text("Set Time") }
                    }
                }
            }
        }
    }

    val filteredSuggestions = remember(title, suggestions, transactionType) {
        val q = title.trim()
        val typed = suggestions.filter { it.transactionType == transactionType }
        if (q.isEmpty()) typed.take(6)
        else typed.filter { it.title.contains(q, ignoreCase = true) }.take(6)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = when {
                    existingExpense != null && isIncome -> "Edit Earning"
                    existingExpense != null -> "Edit Cost / Expense"
                    isIncome -> "Log Earning (Income)"
                    else -> "Log Cost (Expense)"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Prominent Earn vs. Cost side toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        transactionType = TransactionType.EXPENSE
                        validationError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ledger_type_expense"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isIncome) CostRose.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (!isIncome) 1.5.dp else 1.dp,
                        color = if (!isIncome) CostRose else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = if (!isIncome) CostRose else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Cost (Out)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!isIncome) CostRose else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    onClick = {
                        transactionType = TransactionType.INCOME
                        validationError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ledger_type_income"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIncome) IncomeGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = if (isIncome) 1.5.dp else 1.dp,
                        color = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Earn (In)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isIncome) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Amount ($currencySymbol) *") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "${if (isIncome) "+" else "-"}$currencySymbol ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text(if (isIncome) "Earning Title / Client *" else "Cost Title / Merchant *") },
                placeholder = {
                    Text(if (isIncome) "e.g., Monthly Salary, Freelance Project" else "e.g., Coffee, Groceries, Rent")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            if (existingExpense == null && filteredSuggestions.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isIncome) "Previous earnings (tap to fill)" else "Previous costs (tap to fill)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredSuggestions.forEach { sug ->
                        SuggestionChip(
                            onClick = {
                                title = sug.title
                                category = sug.category
                                sug.incomeSource?.let { incomeSource = it }
                                paymentMethod = sug.paymentMethod
                                if (amountText.isBlank()) {
                                    amountText = CurrencyFormatUtil.centsToEditableString(sug.typicalAmountCents)
                                }
                            },
                            label = {
                                Text("${sug.title} • ${CurrencyFormatUtil.formatCents(sug.typicalAmountCents, currencySymbol)}")
                            }
                        )
                    }
                }
            }

            if (isIncome) {
                Text(
                    text = "Source of Earning",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncomeSource.entries.forEach { src ->
                        val srcColor = src.accentColor()
                        val selected = incomeSource == src
                        FilterChip(
                            selected = selected,
                            onClick = { incomeSource = src },
                            leadingIcon = {
                                Icon(src.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(src.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = srcColor.copy(alpha = 0.2f),
                                selectedLabelColor = srcColor,
                                selectedLeadingIconColor = srcColor
                            ),
                            modifier = Modifier.testTag("income_source_chip_${src.name.lowercase()}")
                        )
                    }
                }
            } else {
                Text(
                    text = "Cost Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        val catColor = cat.accentColor()
                        val selected = category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            leadingIcon = {
                                Icon(cat.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.2f),
                                selectedLabelColor = catColor,
                                selectedLeadingIconColor = catColor
                            ),
                            modifier = Modifier.testTag("expense_category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            Text(
                text = "Payment / Receive Method",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        leadingIcon = {
                            Icon(method.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(method.label) },
                        modifier = Modifier.testTag("expense_method_${method.name.lowercase()}")
                    )
                }
            }

            Text(
                text = "Date & Time",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedDate == today,
                    onClick = { selectedDate = today },
                    label = { Text("Today") }
                )
                FilterChip(
                    selected = selectedDate == today.plusDays(-1),
                    onClick = { selectedDate = today.plusDays(-1) },
                    label = { Text("Yesterday") }
                )
                FilterChip(
                    selected = selectedDate != today && selectedDate != today.plusDays(-1),
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(DateTimeUtil.formatShortDate(selectedDate)) },
                    modifier = Modifier.testTag("expense_date_chip")
                )
                FilterChip(
                    selected = true,
                    onClick = { showTimePicker = true },
                    leadingIcon = {
                        Icon(Icons.Filled.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(DateTimeUtil.formatTime(timeMinute)) },
                    modifier = Modifier.testTag("expense_time_chip")
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (isIncome) "Details / Note (optional)" else "Why did you spend this? (optional)") },
                placeholder = {
                    Text(
                        if (isIncome) "e.g., Invoice #104, bonus for sprint..."
                        else "e.g., Bought lunch with team, urgent bike repair..."
                    )
                },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            validationError?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingExpense != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existingExpense)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("expense_editor_delete_button")
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        val cents = CurrencyFormatUtil.parseAmountToCents(amountText)
                        val cleanTitle = title.trim()
                        when {
                            cents == null -> validationError = "Please enter a valid positive amount."
                            cleanTitle.isEmpty() -> validationError = "Please enter a title."
                            else -> {
                                val now = System.currentTimeMillis()
                                val saved = Expense(
                                    id = existingExpense?.id ?: UUID.randomUUID().toString(),
                                    title = cleanTitle,
                                    amountCents = cents,
                                    transactionType = transactionType,
                                    category = category,
                                    incomeSource = if (isIncome) incomeSource else null,
                                    paymentMethod = paymentMethod,
                                    dateIso = selectedDate.toIsoString(),
                                    timeMinute = timeMinute,
                                    note = note.trim(),
                                    userId = existingExpense?.userId ?: "local_user",
                                    syncState = existingExpense?.syncState ?: com.example.domain.model.SyncState.LOCAL_ONLY,
                                    createdAtMillis = existingExpense?.createdAtMillis ?: now,
                                    updatedAtMillis = now
                                )
                                onSave(saved)
                                onDismiss()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("expense_save_button")
                ) {
                    Text(
                        text = when {
                            existingExpense != null -> "Update Entry"
                            isIncome -> "Save Earning"
                            else -> "Save Cost"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseBudgetDialog(
    currentBudgetCents: Long,
    currentCurrency: String,
    currentSavingsGoalCents: Long = 0L,
    onDismiss: () -> Unit,
    onSave: (budgetCents: Long, currencySymbol: String, savingsGoalCents: Long) -> Unit
) {
    var budgetText by remember {
        mutableStateOf(
            if (currentBudgetCents > 0L) CurrencyFormatUtil.centsToEditableString(currentBudgetCents) else ""
        )
    }
    var savingsGoalText by remember {
        mutableStateOf(
            if (currentSavingsGoalCents > 0L) CurrencyFormatUtil.centsToEditableString(currentSavingsGoalCents) else ""
        )
    }
    var selectedCurrency by remember { mutableStateOf(currentCurrency) }
    var budgetError by remember { mutableStateOf<String?>(null) }
    var savingsError by remember { mutableStateOf<String?>(null) }

    val parsedBudgetPreview = remember(budgetText) {
        CurrencyFormatUtil.parseAmountToCents(budgetText)
    }
    val parsedSavingsPreview = remember(savingsGoalText) {
        CurrencyFormatUtil.parseAmountToCents(savingsGoalText)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Budget & Savings Goals") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Currency",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyFormatUtil.SUPPORTED_CURRENCIES.forEach { sym ->
                        FilterChip(
                            selected = selectedCurrency == sym,
                            onClick = { selectedCurrency = sym },
                            label = { Text(sym, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("currency_chip_$sym")
                        )
                    }
                }

                // Monthly Spending Budget
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = {
                            budgetText = it
                            budgetError = null
                        },
                        label = { Text("Monthly spending budget ($selectedCurrency)") },
                        placeholder = { Text("Leave blank for no limit") },
                        singleLine = true,
                        isError = budgetError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_amount_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = budgetText.isBlank(),
                            onClick = {
                                budgetText = ""
                                budgetError = null
                            },
                            label = { Text("None") }
                        )
                        listOf("500", "1000", "2000", "5000").forEach { preset ->
                            FilterChip(
                                selected = budgetText.trim() == preset,
                                onClick = {
                                    budgetText = preset
                                    budgetError = null
                                },
                                label = { Text("$selectedCurrency$preset") }
                            )
                        }
                    }
                    if (parsedBudgetPreview != null && parsedBudgetPreview > 0L) {
                        val dailyLimit = parsedBudgetPreview / 30L
                        Text(
                            text = "About ${CurrencyFormatUtil.formatCents(dailyLimit, selectedCurrency)} per day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    budgetError?.let { msg ->
                        Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Monthly Savings Goal
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = savingsGoalText,
                        onValueChange = {
                            savingsGoalText = it
                            savingsError = null
                        },
                        label = { Text("Monthly savings goal ($selectedCurrency)") },
                        placeholder = { Text("Target to save each month") },
                        singleLine = true,
                        isError = savingsError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("savings_goal_amount_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = savingsGoalText.isBlank(),
                            onClick = {
                                savingsGoalText = ""
                                savingsError = null
                            },
                            label = { Text("None") }
                        )
                        listOf("100", "250", "500", "1000").forEach { preset ->
                            FilterChip(
                                selected = savingsGoalText.trim() == preset,
                                onClick = {
                                    savingsGoalText = preset
                                    savingsError = null
                                },
                                label = { Text("$selectedCurrency$preset") }
                            )
                        }
                    }
                    if (parsedSavingsPreview != null && parsedSavingsPreview > 0L) {
                        Text(
                            text = "Yearly pace: ${CurrencyFormatUtil.formatCents(parsedSavingsPreview * 12L, selectedCurrency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen
                        )
                    }
                    savingsError?.let { msg ->
                        Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedBudget = budgetText.trim()
                    val resolvedBudget = if (trimmedBudget.isEmpty()) {
                        0L
                    } else {
                        CurrencyFormatUtil.parseAmountToCents(trimmedBudget)
                    }
                    if (resolvedBudget == null) {
                        budgetError = "Enter a valid positive amount or leave blank."
                        return@Button
                    }

                    val trimmedSavings = savingsGoalText.trim()
                    val resolvedSavings = if (trimmedSavings.isEmpty()) {
                        0L
                    } else {
                        CurrencyFormatUtil.parseAmountToCents(trimmedSavings)
                    }
                    if (resolvedSavings == null) {
                        savingsError = "Enter a valid positive amount or leave blank."
                        return@Button
                    }

                    onSave(resolvedBudget, selectedCurrency, resolvedSavings)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_budget_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
