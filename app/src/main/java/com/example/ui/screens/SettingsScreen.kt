package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SyncDisabled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewDay
import com.example.data.backup.MonthlyXlsxExporter
import com.example.domain.model.ActivitySuggestionItem
import com.example.domain.model.ActivitySuggestionSource
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.ThemePreference
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPending
import com.example.ui.theme.themeSwatchPreview
import com.example.ui.viewmodel.DayFlowUiState
import com.example.ui.viewmodel.PendingRestorePreview

@Composable
fun SettingsScreen(
    uiState: DayFlowUiState,
    canScheduleExactAlarms: Boolean,
    pendingRestore: PendingRestorePreview?,
    onSetTheme: (ThemePreference) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetDefaultReminderMinutes: (Int) -> Unit,
    onSetWeekStartsMonday: (Boolean) -> Unit,
    onSetAutoMarkMissed: (Boolean) -> Unit,
    onSetAutoAddFixedActivities: (Boolean) -> Unit,
    onOpenFixedActivitiesManager: () -> Unit,
    onPinSuggestedDailyTask: (ActivitySuggestionItem) -> Unit,
    onOpenBudgetSettings: () -> Unit,
    onExportMonthlyXlsx: (Uri) -> Unit,
    onExportJsonBackup: (Uri) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportExpensesCsv: (Uri) -> Unit,
    onExportNotesCsv: (Uri) -> Unit,
    onSelectRestoreFile: (Uri) -> Unit,
    onConfirmRestore: (Boolean) -> Unit,
    onDismissRestore: () -> Unit,
    onOpenPlanner: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    var showAboutDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val createMonthlyXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MonthlyXlsxExporter.MIME_TYPE)
    ) { uri ->
        uri?.let { onExportMonthlyXlsx(it) }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { onExportJsonBackup(it) }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { onExportCsv(it) }
    }

    val createExpenseCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { onExportExpensesCsv(it) }
    }

    val createNotesCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { onExportNotesCsv(it) }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { onSelectRestoreFile(it) }
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onDismissRestore,
            title = { Text("Restore Backup") },
            text = {
                Text(
                    "Found ${pendingRestore.tasks.size} tasks, ${pendingRestore.expenses.size} ledger entries, ${pendingRestore.notes.size} notes, ${pendingRestore.fixedActivities.size} fixed routines, and ${pendingRestore.habits.size} habits in ${pendingRestore.fileNameLabel}. " +
                        "Would you like to merge new items with your current data or replace all existing data?"
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRestore(false) },
                    modifier = Modifier.testTag("restore_merge_button")
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismissRestore) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = { onConfirmRestore(true) },
                        modifier = Modifier.testTag("restore_replace_button")
                    ) {
                        Text("Replace All")
                    }
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About DayFlow") },
            text = {
                Text(
                    "DayFlow v1.0\n\n" +
                        "An offline-first personal daily planner built natively for Android with Jetpack Compose, " +
                        "Room local database, and AlarmManager reminders.\n\n" +
                        "Your tasks, schedule, and analytics stay 100% on your device with local JSON backup and CSV export."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Shortcuts to secondary views
        item {
            SettingsCard(title = "More Views", icon = Icons.Filled.ViewDay) {
                SettingsActionRow(
                    icon = Icons.Filled.LocalFireDepartment,
                    title = "Habits & Streaks",
                    subtitle = "Daily check-ins, rest days, reminders, and 30-day heatmaps",
                    testTag = "settings_open_habits_button",
                    onClick = onOpenHabits
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Filled.Timer,
                    title = "Focus Timer (Pomodoro)",
                    subtitle = "Customizable work & break intervals with daily goal tracking",
                    testTag = "settings_open_focus_button",
                    onClick = onOpenFocus
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Filled.ViewDay,
                    title = "Daily Timeline",
                    subtitle = "Hour-by-hour day schedule and unscheduled tasks",
                    testTag = "settings_open_planner_button",
                    onClick = onOpenPlanner
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Filled.Analytics,
                    title = "Analytics & Charts",
                    subtitle = "Task completion trends, streaks, and spending breakdowns",
                    testTag = "settings_open_analytics_button",
                    onClick = onOpenAnalytics
                )
            }
        }

        // Theme & Appearance
        item {
            val systemDark = isSystemInDarkTheme()
            val rows = remember { ThemePreference.entries.chunked(3) }
            SettingsCard(title = "Appearance", icon = Icons.Filled.Palette) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${prefs.themePreference.label} · ${prefs.themePreference.description}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { option ->
                                val swatch = themeSwatchPreview(option, systemDark)
                                val selected = prefs.themePreference == option
                                ThemeSwatchTile(
                                    label = option.label,
                                    swatch = swatch,
                                    selected = selected,
                                    onClick = { onSetTheme(option) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_option_${option.name.lowercase()}")
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Fixed Daily Tasks (Auto-Add Every Day) with Suggestions from Previous Tasks
        item {
            val existingFixedTitles = remember(uiState.fixedActivities) {
                uiState.fixedActivities.map { it.title.trim().lowercase() }.toSet()
            }
            val suggestedForDaily = remember(uiState.allActivitySuggestions, existingFixedTitles) {
                uiState.allActivitySuggestions
                    .filter { it.title.trim().lowercase() !in existingFixedTitles }
                    .sortedWith(
                        compareBy<ActivitySuggestionItem> { it.source != ActivitySuggestionSource.HISTORY }
                            .thenByDescending { it.usageCount }
                            .thenBy { it.title.lowercase() }
                    )
                    .take(6)
            }

            SettingsCard(title = "Fixed Daily Tasks (Auto-Add)", icon = Icons.Filled.Repeat) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-add Every Day", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically adds your active fixed tasks to each new day (${uiState.fixedActivities.count { it.isEnabled }} active)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.autoAddFixedActivitiesEnabled,
                        onCheckedChange = onSetAutoAddFixedActivities,
                        modifier = Modifier.testTag("settings_auto_add_fixed_switch")
                    )
                }

                if (suggestedForDaily.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (suggestedForDaily.any { it.source == ActivitySuggestionSource.HISTORY }) {
                                "Suggested from your previous tasks (tap to fix daily)"
                            } else {
                                "Recommended daily tasks (tap to fix daily)"
                            },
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
                        suggestedForDaily.forEach { sug ->
                            FilterChip(
                                selected = false,
                                onClick = { onPinSuggestedDailyTask(sug) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                },
                                label = {
                                    Text(
                                        if (sug.source == ActivitySuggestionSource.HISTORY && sug.usageCount > 0) {
                                            "${sug.title} (${sug.usageCount}×)"
                                        } else {
                                            sug.title
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("settings_fix_suggestion_${sug.title}")
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenFixedActivitiesManager,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_manage_fixed_tasks_button")
                ) {
                    Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage Fixed Daily Tasks (${uiState.fixedActivities.size})")
                }
            }
        }

        // Notifications & Alarms
        item {
            SettingsCard(title = "Notifications & Reminders", icon = Icons.Filled.Notifications) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Task Reminders", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Local offline notifications via AlarmManager",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = onSetNotificationsEnabled,
                        modifier = Modifier.testTag("settings_notifications_switch")
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Permission", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (hasNotifPermission) "Granted" else "Required for reminders on Android 13+",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasNotifPermission) StatusCompleted else StatusPending
                            )
                        }
                        if (!hasNotifPermission) {
                            OutlinedButton(
                                onClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.testTag("grant_notification_permission_button")
                            ) {
                                Text("Grant")
                            }
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Exact Alarm Precision", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (canScheduleExactAlarms) "Exact alarms allowed" else "Inexact fallback active",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (canScheduleExactAlarms) StatusCompleted else StatusPending
                            )
                        }
                        if (!canScheduleExactAlarms) {
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.testTag("grant_exact_alarm_button")
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                Text(
                    text = "Default Reminder Lead Time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "At start", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m")
                        .forEach { (mins, label) ->
                            FilterChip(
                                selected = prefs.defaultReminderMinutesBefore == mins,
                                onClick = { onSetDefaultReminderMinutes(mins) },
                                label = { Text(label) }
                            )
                        }
                }
            }
        }

        // Planner & Calendar Preferences
        item {
            SettingsCard(title = "Planner & Calendar", icon = Icons.Filled.CalendarMonth) {
                Text(
                    text = "Week Starts On",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = prefs.weekStartsOnMonday,
                        onClick = { onSetWeekStartsMonday(true) },
                        label = { Text("Monday") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("week_start_monday_chip")
                    )
                    FilterChip(
                        selected = !prefs.weekStartsOnMonday,
                        onClick = { onSetWeekStartsMonday(false) },
                        label = { Text("Sunday") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("week_start_sunday_chip")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Mark Overdue Tasks", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Automatically classify past-due pending tasks as missed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.autoMarkMissedEnabled,
                        onCheckedChange = onSetAutoMarkMissed,
                        modifier = Modifier.testTag("auto_mark_missed_switch")
                    )
                }
            }
        }

        // Budget & Savings Preferences
        item {
            SettingsCard(title = "Budget & Savings", icon = Icons.Filled.AccountBalanceWallet) {
                val budgetPart = if (prefs.monthlyBudgetCents > 0L) {
                    "Budget ${CurrencyFormatUtil.formatCents(prefs.monthlyBudgetCents, prefs.currencySymbol)}"
                } else {
                    "No budget limit"
                }
                val savingsPart = if (prefs.monthlySavingsGoalCents > 0L) {
                    "Goal ${CurrencyFormatUtil.formatCents(prefs.monthlySavingsGoalCents, prefs.currencySymbol)}/mo"
                } else {
                    "No savings goal"
                }
                SettingsActionRow(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "Budget, Savings & Currency",
                    subtitle = "${prefs.currencySymbol} · $budgetPart · $savingsPart",
                    testTag = "settings_budget_currency_button",
                    onClick = onOpenBudgetSettings
                )
            }
        }

        // Local Backup, Restore & Export
        item {
            SettingsCard(title = "Local Data & Backup", icon = Icons.Filled.Backup) {
                Text(
                    text = "${uiState.allTasks.size} tasks • ${uiState.allExpenses.size} expenses • ${uiState.allNotes.size} notes stored locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SettingsActionRow(
                    icon = Icons.Filled.TableChart,
                    title = "Export Full Monthly Report (.xlsx)",
                    subtitle = "Single Excel workbook with 6 sheets, live formulas & embedded charts",
                    testTag = "settings_export_monthly_xlsx_button",
                    onClick = {
                        createMonthlyXlsxLauncher.launch(
                            MonthlyXlsxExporter.suggestedFileName(
                                uiState.expenseSelectedYear,
                                uiState.expenseSelectedMonth
                            )
                        )
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsActionRow(
                    icon = Icons.Filled.Backup,
                    title = "Backup Data (JSON)",
                    subtitle = "Save a complete local backup of tasks, expenses, and notes",
                    testTag = "settings_backup_json_button",
                    onClick = {
                        val stamp = uiState.today.toIsoString().replace("-", "")
                        createBackupLauncher.launch("dayflow_backup_$stamp.json")
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsActionRow(
                    icon = Icons.Filled.Restore,
                    title = "Restore Backup (JSON)",
                    subtitle = "Import tasks, expenses & notes from a DayFlow backup",
                    testTag = "settings_restore_json_button",
                    onClick = {
                        openRestoreLauncher.launch(arrayOf("application/json", "text/plain"))
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsActionRow(
                    icon = Icons.Filled.Download,
                    title = "Export Tasks (CSV)",
                    subtitle = "Export task history for spreadsheets",
                    testTag = "settings_export_csv_button",
                    onClick = {
                        val stamp = uiState.today.toIsoString().replace("-", "")
                        createCsvLauncher.launch("dayflow_tasks_$stamp.csv")
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsActionRow(
                    icon = Icons.Filled.Download,
                    title = "Export Expenses (CSV)",
                    subtitle = "Export expense log for spreadsheets",
                    testTag = "settings_export_expenses_csv_button",
                    onClick = {
                        val stamp = uiState.today.toIsoString().replace("-", "")
                        createExpenseCsvLauncher.launch("dayflow_expenses_$stamp.csv")
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                SettingsActionRow(
                    icon = Icons.Filled.Download,
                    title = "Export Notes (CSV)",
                    subtitle = "Export notepad entries for spreadsheets",
                    testTag = "settings_export_notes_csv_button",
                    onClick = {
                        val stamp = uiState.today.toIsoString().replace("-", "")
                        createNotesCsvLauncher.launch("dayflow_notes_$stamp.csv")
                    }
                )
            }
        }

        // Offline Architecture & About
        item {
            SettingsCard(title = "Sync & About", icon = Icons.Filled.Info) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SyncDisabled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Google Calendar & Cloud Sync", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Offline-only in v1. Architecture is prepared for optional calendar & cloud sync in a future update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Offline v1",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                SettingsActionRow(
                    icon = Icons.Filled.Info,
                    title = "About DayFlow",
                    subtitle = "Version 1.0 • Privacy-first local planner",
                    testTag = "settings_about_button",
                    onClick = { showAboutDialog = true }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun ThemeSwatchTile(
    label: String,
    swatch: com.example.ui.theme.ThemeSwatchPreview,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(swatch.background)
                    .padding(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(4.dp))
                        .background(swatch.surface)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(swatch.ink.copy(alpha = 0.65f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .align(Alignment.TopStart)
                        .clip(CircleShape)
                        .background(swatch.accent)
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(swatch.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected theme",
                            tint = swatch.background,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
