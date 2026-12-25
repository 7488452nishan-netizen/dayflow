package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.domain.model.Expense
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.FixedActivity
import com.example.domain.model.IncomeSource
import com.example.domain.model.Note
import com.example.domain.model.NoteFormatUtil
import com.example.domain.model.Task
import com.example.domain.model.TaskCategory
import com.example.domain.model.TaskStatus
import com.example.ui.viewmodel.DayFlowUiState
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import java.io.ByteArrayOutputStream
import java.util.Locale

data class MonthlyWorkbookSnapshot(
    val year: Int,
    val month: Int,
    val currencySymbol: String,
    val monthlyBudgetCents: Long,
    val allTasks: List<Task>,
    val allExpenses: List<Expense>,
    val allNotes: List<Note>,
    val fixedActivities: List<FixedActivity>,
    val generatedOn: LocalDay = DateTimeUtil.today()
) {
    companion object {
        fun fromUiState(state: DayFlowUiState): MonthlyWorkbookSnapshot = MonthlyWorkbookSnapshot(
            year = state.expenseSelectedYear,
            month = state.expenseSelectedMonth,
            currencySymbol = state.preferences.currencySymbol,
            monthlyBudgetCents = state.preferences.monthlyBudgetCents,
            allTasks = state.allTasks,
            allExpenses = state.allExpenses,
            allNotes = state.allNotes,
            fixedActivities = state.fixedActivities,
            generatedOn = state.today
        )
    }
}

private data class MonthAggregate(
    val monthKey: String,
    val totalTasks: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val missedTasks: Int,
    val earnedCents: Long,
    val spentCents: Long
) {
    val netCents: Long get() = earnedCents - spentCents
    val completionRate: Double get() = if (totalTasks > 0) completedTasks.toDouble() / totalTasks else 0.0
    val savingsRate: Double get() = if (earnedCents > 0L) netCents.toDouble() / earnedCents else 0.0
}

object MonthlyXlsxExporter {

    const val MIME_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private const val COLOR_PURPLE = "8B5CF6"
    private const val COLOR_GREEN = "10B981"
    private const val COLOR_ROSE = "F43F5E"
    private const val COLOR_AMBER = "F59E0B"
    private const val COLOR_SKY = "38BDF8"

    fun suggestedFileName(year: Int, month: Int): String =
        String.format(Locale.US, "dayflow_monthly_report_%04d_%02d.xlsx", year, month)

    fun buildWorkbookBytes(snapshot: MonthlyWorkbookSnapshot): ByteArray {
        val sheets = buildSheets(snapshot)
        val out = ByteArrayOutputStream()
        XlsxWorkbookWriter.writeToStream(sheets, out)
        return out.toByteArray()
    }

    fun writeXlsxToUri(context: Context, uri: Uri, snapshot: MonthlyWorkbookSnapshot): Result<Unit> = runCatching {
        val bytes = buildWorkbookBytes(snapshot)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(bytes)
        } ?: throw IllegalStateException("Could not open destination file for writing")
    }

    private fun buildSheets(snapshot: MonthlyWorkbookSnapshot): List<XlsxSheet> {
        val selectedKey = String.format(Locale.US, "%04d-%02d", snapshot.year, snapshot.month)
        val monthLabel = DateTimeUtil.formatMonthYear(snapshot.year, snapshot.month)
        val monthAggs = computeMonthlyAggregates(snapshot, selectedKey)

        val monthTasks = snapshot.allTasks
            .filter { it.dateIso.startsWith("$selectedKey-") }
            .sortedWith(compareBy<Task> { it.dateIso }.thenBy { it.startMinute ?: Int.MAX_VALUE })

        val monthLedger = snapshot.allExpenses
            .filter { it.dateIso.startsWith("$selectedKey-") }
            .sortedWith(compareBy<Expense> { it.dateIso }.thenBy { it.timeMinute ?: -1 })

        return listOf(
            buildMonthlyOverviewSheet(snapshot, monthLabel, monthAggs, monthTasks, monthLedger),
            buildMonthlyComparisonSheet(snapshot, monthAggs),
            buildTasksSheet(snapshot, monthLabel, monthTasks),
            buildEarnCostSheet(snapshot, monthLabel, monthLedger),
            buildDailyLedgerSheet(snapshot, monthLabel, monthTasks, monthLedger),
            buildRoutinesAndNotesSheet(snapshot)
        )
    }

    private fun computeMonthlyAggregates(snapshot: MonthlyWorkbookSnapshot, selectedKey: String): List<MonthAggregate> {
        val allKeys = mutableSetOf(selectedKey)
        snapshot.allTasks.forEach { if (it.dateIso.length >= 7) allKeys.add(it.dateIso.substring(0, 7)) }
        snapshot.allExpenses.forEach { if (it.dateIso.length >= 7) allKeys.add(it.dateIso.substring(0, 7)) }

        val tasksByMonth = snapshot.allTasks.filter { it.dateIso.length >= 7 }.groupBy { it.dateIso.substring(0, 7) }
        val expByMonth = snapshot.allExpenses.filter { it.dateIso.length >= 7 }.groupBy { it.dateIso.substring(0, 7) }

        return allKeys.sorted().map { key ->
            val mt = tasksByMonth[key].orEmpty()
            val me = expByMonth[key].orEmpty()
            MonthAggregate(
                monthKey = key,
                totalTasks = mt.size,
                completedTasks = mt.count { it.status == TaskStatus.COMPLETED },
                pendingTasks = mt.count { it.status == TaskStatus.PENDING },
                missedTasks = mt.count { it.status == TaskStatus.MISSED },
                earnedCents = me.filter { it.isIncome }.sumOf { it.amountCents },
                spentCents = me.filter { it.isExpense }.sumOf { it.amountCents }
            )
        }
    }

    private fun buildMonthlyOverviewSheet(
        snapshot: MonthlyWorkbookSnapshot,
        monthLabel: String,
        monthAggs: List<MonthAggregate>,
        monthTasks: List<Task>,
        monthLedger: List<Expense>
    ): XlsxSheet {
        val sheet = XlsxSheet(
            name = "Monthly Overview",
            colWidths = listOf(28.0, 18.0, 16.0, 28.0, 18.0, 16.0, 18.0),
            freezeRows = 2
        )
        val sym = snapshot.currencySymbol
        val done = monthTasks.count { it.status == TaskStatus.COMPLETED }
        val pending = monthTasks.count { it.status == TaskStatus.PENDING }
        val missed = monthTasks.count { it.status == TaskStatus.MISSED }
        val taskRate = if (monthTasks.isNotEmpty()) done.toDouble() / monthTasks.size else 0.0
        val earned = monthLedger.filter { it.isIncome }.sumOf { it.amountCents } / 100.0
        val spent = monthLedger.filter { it.isExpense }.sumOf { it.amountCents } / 100.0
        val net = earned - spent
        val budget = snapshot.monthlyBudgetCents / 100.0
        val budgetStatus = when {
            budget <= 0.0 -> "NO BUDGET SET"
            spent > budget -> "EXCEEDED"
            else -> "ON TRACK"
        }

        sheet.addMergedTitle(1, 6, "DayFlow Monthly Executive Report — $monthLabel", XlsxStyle.TITLE, 34.0)
        sheet.addMergedTitle(
            2,
            6,
            "All Monthly Info, Live Formulas & Charts  •  Currency: $sym  •  Generated: ${snapshot.generatedOn.toIsoString()}  •  100% Offline Local Data",
            XlsxStyle.SUBTITLE,
            20.0
        )

        sheet.addRow(4, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("TASKS SECTOR ($monthLabel)"), XlsxStyle.SECTION),
            XlsxCell(3, XlsxCellValue.Text("FINANCE SECTOR — EARN vs. COST ($sym)"), XlsxStyle.SECTION)
        ))
        sheet.merges.add(XlsxMerge(0, 4, 2, 4))
        sheet.merges.add(XlsxMerge(3, 4, 6, 4))

        val kpiRows = listOf(
            Triple("Total Tasks", XlsxCellValue.Number(monthTasks.size.toDouble()) to XlsxStyle.INT, "Total Earned ($sym)" to (XlsxCellValue.Number(earned) to XlsxStyle.KPI_GREEN)),
            Triple("Completed Tasks", XlsxCellValue.Number(done.toDouble()) to XlsxStyle.INT, "Total Cost ($sym)" to (XlsxCellValue.Number(spent) to XlsxStyle.KPI_RED)),
            Triple("Pending Tasks", XlsxCellValue.Number(pending.toDouble()) to XlsxStyle.INT, "Net Saved / Deficit ($sym)" to (XlsxCellValue.Formula("E7-E8", net) to (if (net >= 0) XlsxStyle.KPI_GREEN else XlsxStyle.KPI_RED))),
            Triple("Missed Tasks", XlsxCellValue.Number(missed.toDouble()) to XlsxStyle.INT, "Monthly Budget ($sym)" to (XlsxCellValue.Number(budget) to XlsxStyle.CURRENCY)),
            Triple("Completion Rate (%)", XlsxCellValue.Formula("IF(B5>0,B6/B5,0)", taskRate) to XlsxStyle.KPI_PURPLE, "Budget Status" to (XlsxCellValue.Text(budgetStatus) to (if (budgetStatus == "EXCEEDED") XlsxStyle.BADGE_RED else XlsxStyle.BADGE_GREEN))),
            Triple("Active Fixed Daily Tasks", XlsxCellValue.Number(snapshot.fixedActivities.count { it.isEnabled }.toDouble()) to XlsxStyle.INT, "Saved Notes (All)" to (XlsxCellValue.Number(snapshot.allNotes.size.toDouble()) to XlsxStyle.INT))
        )
        // Add KPIs starting row 5..10 — wait: Net formula uses E5-E6 (Earned row 5, Cost row 6)!
        sheet.addRow(5, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[0].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[0].second.first, kpiRows[0].second.second),
            XlsxCell(2, XlsxCellValue.Text("tasks"), XlsxStyle.TEXT_ALT),
            XlsxCell(3, XlsxCellValue.Text(kpiRows[0].third.first), XlsxStyle.KPI_LABEL),
            XlsxCell(4, kpiRows[0].third.second.first, kpiRows[0].third.second.second),
            XlsxCell(5, XlsxCellValue.Text("Earn"), XlsxStyle.BADGE_GREEN),
            XlsxCell(6, XlsxCellValue.Text("${monthLedger.count { it.isIncome }} entries"), XlsxStyle.NORMAL)
        ))
        sheet.addRow(6, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[1].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[1].second.first, kpiRows[1].second.second),
            XlsxCell(2, XlsxCellValue.Text("done"), XlsxStyle.BADGE_GREEN),
            XlsxCell(3, XlsxCellValue.Text(kpiRows[1].third.first), XlsxStyle.KPI_LABEL),
            XlsxCell(4, kpiRows[1].third.second.first, kpiRows[1].third.second.second),
            XlsxCell(5, XlsxCellValue.Text("Cost"), XlsxStyle.BADGE_RED),
            XlsxCell(6, XlsxCellValue.Text("${monthLedger.count { it.isExpense }} entries"), XlsxStyle.NORMAL)
        ))
        sheet.addRow(7, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[2].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[2].second.first, kpiRows[2].second.second),
            XlsxCell(2, XlsxCellValue.Text("pending"), XlsxStyle.BADGE_PURPLE),
            XlsxCell(3, XlsxCellValue.Text("Net Saved / Deficit ($sym)"), XlsxStyle.KPI_LABEL),
            XlsxCell(4, XlsxCellValue.Formula("E5-E6", net), if (net >= 0) XlsxStyle.KPI_GREEN else XlsxStyle.KPI_RED),
            XlsxCell(5, XlsxCellValue.Text(if (net >= 0) "SAVED" else "DEFICIT"), if (net >= 0) XlsxStyle.BADGE_GREEN else XlsxStyle.BADGE_RED),
            XlsxCell(6, XlsxCellValue.Formula("IF(E5>0,E7/E5,0)", if (earned > 0) net / earned else 0.0), XlsxStyle.PERCENT)
        ))
        sheet.addRow(8, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[3].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[3].second.first, kpiRows[3].second.second),
            XlsxCell(2, XlsxCellValue.Text("missed"), XlsxStyle.BADGE_RED),
            XlsxCell(3, XlsxCellValue.Text(kpiRows[3].third.first), XlsxStyle.KPI_LABEL),
            XlsxCell(4, kpiRows[3].third.second.first, kpiRows[3].third.second.second),
            XlsxCell(5, XlsxCellValue.Text("Limit"), XlsxStyle.NORMAL),
            XlsxCell(6, XlsxCellValue.Formula("IF(E8>0,E8-E6,0)", if (budget > 0) budget - spent else 0.0), XlsxStyle.CURRENCY)
        ))
        sheet.addRow(9, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[4].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[4].second.first, kpiRows[4].second.second),
            XlsxCell(2, XlsxCellValue.Text("rate"), XlsxStyle.BADGE_PURPLE),
            XlsxCell(3, XlsxCellValue.Text("Budget Status"), XlsxStyle.KPI_LABEL),
            XlsxCell(4, XlsxCellValue.TextFormula("""IF(E8<=0,"NO BUDGET",IF(E6>E8,"EXCEEDED","ON TRACK"))""", budgetStatus), if (budgetStatus == "EXCEEDED") XlsxStyle.BADGE_RED else if (budgetStatus == "ON TRACK") XlsxStyle.BADGE_GREEN else XlsxStyle.NORMAL),
            XlsxCell(5, XlsxCellValue.Text("Remaining"), XlsxStyle.NORMAL),
            XlsxCell(6, XlsxCellValue.Text(if (budget > 0 && spent > budget) "Over budget!" else "OK"), if (budget > 0 && spent > budget) XlsxStyle.BADGE_RED else XlsxStyle.BADGE_GREEN)
        ))
        sheet.addRow(10, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text(kpiRows[5].first), XlsxStyle.KPI_LABEL),
            XlsxCell(1, kpiRows[5].second.first, kpiRows[5].second.second),
            XlsxCell(2, XlsxCellValue.Text("auto-daily"), XlsxStyle.TEXT_ALT),
            XlsxCell(3, XlsxCellValue.Text(kpiRows[5].third.first), XlsxStyle.KPI_LABEL),
            XlsxCell(4, kpiRows[5].third.second.first, kpiRows[5].third.second.second),
            XlsxCell(5, XlsxCellValue.Text("pinned"), XlsxStyle.TEXT_ALT),
            XlsxCell(6, XlsxCellValue.Number(snapshot.allNotes.count { it.isPinned }.toDouble()), XlsxStyle.INT)
        ))

        // Monthly Mini-Summary Table (rows 12..12+monthAggs.size) powering the Overview Charts
        sheet.addRow(12, 22.0, listOf(XlsxCell(0, XlsxCellValue.Text("MONTHLY TRENDS OVERVIEW (All Recorded Months)"), XlsxStyle.SECTION)))
        sheet.merges.add(XlsxMerge(0, 12, 6, 12))
        sheet.addHeaderRow(13, listOf("Month", "Earned", "Cost", "Net Saved", "Tasks Done", "Total Tasks", "Completion %"))
        val startRow = 14
        monthAggs.forEachIndexed { i, agg ->
            val r = startRow + i
            val e = agg.earnedCents / 100.0
            val s = agg.spentCents / 100.0
            val n = e - s
            sheet.addRow(r, 20.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(agg.monthKey), if (i % 2 == 0) XlsxStyle.NORMAL else XlsxStyle.TEXT_ALT),
                XlsxCell(1, XlsxCellValue.Number(e), XlsxStyle.CURRENCY_GREEN),
                XlsxCell(2, XlsxCellValue.Number(s), XlsxStyle.CURRENCY_RED),
                XlsxCell(3, XlsxCellValue.Formula("B$r-C$r", n), if (n >= 0) XlsxStyle.CURRENCY_GREEN else XlsxStyle.CURRENCY_RED),
                XlsxCell(4, XlsxCellValue.Number(agg.completedTasks.toDouble()), if (i % 2 == 0) XlsxStyle.INT else XlsxStyle.INT_ALT),
                XlsxCell(5, XlsxCellValue.Number(agg.totalTasks.toDouble()), if (i % 2 == 0) XlsxStyle.INT else XlsxStyle.INT_ALT),
                XlsxCell(6, XlsxCellValue.Formula("IF(F$r>0,E$r/F$r,0)", agg.completionRate), if (i % 2 == 0) XlsxStyle.PERCENT else XlsxStyle.PERCENT_ALT)
            ))
        }
        val endRow = startRow + monthAggs.size - 1
        val chartTopRow = endRow + 2

        // Chart 1: Monthly Earn vs. Cost vs. Net Saved
        sheet.addChart(
            ChartSpec(
                title = "Monthly Finance: Earn vs. Cost vs. Net Saved ($sym)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, startRow, endRow),
                kind = ChartKind.COLUMN_CLUSTERED,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 1, 13), XlsxWorkbookWriter.rangeRef(sheet.name, 1, startRow, endRow), COLOR_GREEN),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 2, 13), XlsxWorkbookWriter.rangeRef(sheet.name, 2, startRow, endRow), COLOR_ROSE),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 3, 13), XlsxWorkbookWriter.rangeRef(sheet.name, 3, startRow, endRow), COLOR_PURPLE)
                ),
                fromCol = 0,
                fromRow = chartTopRow,
                toCol = 4,
                toRow = chartTopRow + 15,
                valueNumFmt = "#,##0"
            )
        )

        // Chart 2: Monthly Task Completion Rate %
        sheet.addChart(
            ChartSpec(
                title = "Monthly Task Completion Rate (%)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, startRow, endRow),
                kind = ChartKind.COLUMN_CLUSTERED,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 6, 13), XlsxWorkbookWriter.rangeRef(sheet.name, 6, startRow, endRow), COLOR_PURPLE)
                ),
                fromCol = 4,
                fromRow = chartTopRow,
                toCol = 7,
                toRow = chartTopRow + 15,
                valueNumFmt = "0%"
            )
        )

        return sheet
    }

    private fun buildMonthlyComparisonSheet(
        snapshot: MonthlyWorkbookSnapshot,
        monthAggs: List<MonthAggregate>
    ): XlsxSheet {
        val sheet = XlsxSheet(
            name = "Monthly Comparison",
            colWidths = listOf(14.0, 12.0, 12.0, 12.0, 11.0, 14.0, 15.0, 15.0, 15.0, 13.0, 15.0, 15.0),
            freezeRows = 4
        )
        val sym = snapshot.currencySymbol
        val budget = snapshot.monthlyBudgetCents / 100.0

        sheet.addMergedTitle(1, 11, "All Months Performance & Finance Comparison", XlsxStyle.TITLE, 30.0)
        sheet.addMergedTitle(2, 11, "Side-by-side history of every month stored offline in DayFlow ($sym)", XlsxStyle.SUBTITLE, 19.0)
        sheet.addHeaderRow(
            4,
            listOf(
                "Month", "Total Tasks", "Completed", "Pending", "Missed",
                "Completion %", "Earned ($sym)", "Cost ($sym)", "Net Saved",
                "Savings %", "Budget ($sym)", "Budget Status"
            )
        )

        val startRow = 5
        monthAggs.forEachIndexed { idx, agg ->
            val r = startRow + idx
            val alt = idx % 2 == 1
            val e = agg.earnedCents / 100.0
            val s = agg.spentCents / 100.0
            val net = e - s
            val status = when {
                budget <= 0 -> "NO BUDGET"
                s > budget -> "EXCEEDED"
                else -> "ON TRACK"
            }
            sheet.addRow(r, 20.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(agg.monthKey), if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL),
                XlsxCell(1, XlsxCellValue.Number(agg.totalTasks.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(2, XlsxCellValue.Number(agg.completedTasks.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(3, XlsxCellValue.Number(agg.pendingTasks.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(4, XlsxCellValue.Number(agg.missedTasks.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(5, XlsxCellValue.Formula("IF(B$r>0,C$r/B$r,0)", agg.completionRate), if (alt) XlsxStyle.PERCENT_ALT else XlsxStyle.PERCENT),
                XlsxCell(6, XlsxCellValue.Number(e), XlsxStyle.CURRENCY_GREEN),
                XlsxCell(7, XlsxCellValue.Number(s), XlsxStyle.CURRENCY_RED),
                XlsxCell(8, XlsxCellValue.Formula("G$r-H$r", net), if (net >= 0) XlsxStyle.CURRENCY_GREEN else XlsxStyle.CURRENCY_RED),
                XlsxCell(9, XlsxCellValue.Formula("IF(G$r>0,I$r/G$r,0)", agg.savingsRate), if (alt) XlsxStyle.PERCENT_ALT else XlsxStyle.PERCENT),
                XlsxCell(10, XlsxCellValue.Number(budget), if (alt) XlsxStyle.CURRENCY_ALT else XlsxStyle.CURRENCY),
                XlsxCell(11, XlsxCellValue.TextFormula("""IF(K$r<=0,"NO BUDGET",IF(H$r>K$r,"EXCEEDED","ON TRACK"))""", status), if (status == "EXCEEDED") XlsxStyle.BADGE_RED else if (status == "ON TRACK") XlsxStyle.BADGE_GREEN else XlsxStyle.NORMAL)
            ))
        }
        val endRow = startRow + monthAggs.size - 1
        val totRow = endRow + 1
        val sumTasks = monthAggs.sumOf { it.totalTasks }
        val sumDone = monthAggs.sumOf { it.completedTasks }
        val sumPend = monthAggs.sumOf { it.pendingTasks }
        val sumMiss = monthAggs.sumOf { it.missedTasks }
        val sumEarned = monthAggs.sumOf { it.earnedCents } / 100.0
        val sumSpent = monthAggs.sumOf { it.spentCents } / 100.0
        val sumNet = sumEarned - sumSpent

        sheet.addRow(totRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("ALL-TIME TOTAL"), XlsxStyle.TOTAL_LABEL),
            XlsxCell(1, XlsxCellValue.Formula("SUM(B$startRow:B$endRow)", sumTasks.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(2, XlsxCellValue.Formula("SUM(C$startRow:C$endRow)", sumDone.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(3, XlsxCellValue.Formula("SUM(D$startRow:D$endRow)", sumPend.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(4, XlsxCellValue.Formula("SUM(E$startRow:E$endRow)", sumMiss.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(5, XlsxCellValue.Formula("IF(B$totRow>0,C$totRow/B$totRow,0)", if (sumTasks > 0) sumDone.toDouble() / sumTasks else 0.0), XlsxStyle.TOTAL_PERCENT),
            XlsxCell(6, XlsxCellValue.Formula("SUM(G$startRow:G$endRow)", sumEarned), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(7, XlsxCellValue.Formula("SUM(H$startRow:H$endRow)", sumSpent), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(8, XlsxCellValue.Formula("G$totRow-H$totRow", sumNet), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(9, XlsxCellValue.Formula("IF(G$totRow>0,I$totRow/G$totRow,0)", if (sumEarned > 0) sumNet / sumEarned else 0.0), XlsxStyle.TOTAL_PERCENT),
            XlsxCell(10, XlsxCellValue.Text(""), XlsxStyle.TOTAL_LABEL),
            XlsxCell(11, XlsxCellValue.Text(""), XlsxStyle.TOTAL_LABEL)
        ))

        val chartTop = totRow + 2
        sheet.addChart(
            ChartSpec(
                title = "Monthly Earn vs. Cost ($sym)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, startRow, endRow),
                kind = ChartKind.COLUMN_CLUSTERED,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 6, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 6, startRow, endRow), COLOR_GREEN),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 7, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 7, startRow, endRow), COLOR_ROSE)
                ),
                fromCol = 0,
                fromRow = chartTop,
                toCol = 6,
                toRow = chartTop + 16,
                valueNumFmt = "#,##0"
            )
        )
        sheet.addChart(
            ChartSpec(
                title = "Monthly Task Status Breakdown",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, startRow, endRow),
                kind = ChartKind.COLUMN_STACKED,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 2, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 2, startRow, endRow), COLOR_GREEN),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 3, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 3, startRow, endRow), COLOR_PURPLE),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 4, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 4, startRow, endRow), COLOR_ROSE)
                ),
                fromCol = 6,
                fromRow = chartTop,
                toCol = 12,
                toRow = chartTop + 16
            )
        )
        return sheet
    }

    private fun buildTasksSheet(
        snapshot: MonthlyWorkbookSnapshot,
        monthLabel: String,
        monthTasks: List<Task>
    ): XlsxSheet {
        val sheet = XlsxSheet(
            name = "Tasks (Month)",
            colWidths = listOf(28.0, 14.0, 12.0, 12.0, 12.0, 14.0, 13.0, 18.0, 11.0, 30.0),
            freezeRows = 4
        )
        sheet.addMergedTitle(1, 9, "Monthly Tasks Detail & Breakdown — $monthLabel", XlsxStyle.TITLE, 30.0)
        sheet.addMergedTitle(2, 9, "${monthTasks.size} task(s) recorded in $monthLabel", XlsxStyle.SUBTITLE, 19.0)
        sheet.addHeaderRow(4, listOf("Title", "Date", "Start", "End", "Priority", "Category", "Status", "Alarm / Reminder", "Postponed", "Notes"))

        var rowIdx = 5
        monthTasks.forEachIndexed { i, task ->
            val alt = i % 2 == 1
            val sText = if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL
            val statusStyle = when (task.status) {
                TaskStatus.COMPLETED -> XlsxStyle.BADGE_GREEN
                TaskStatus.MISSED -> XlsxStyle.BADGE_RED
                TaskStatus.PENDING -> XlsxStyle.BADGE_PURPLE
            }
            val reminderText = if (task.reminderEnabled) {
                val trig = task.effectiveAlarmTriggerMinute()?.let { DateTimeUtil.formatTime(it) }
                if (trig != null) "${task.reminderType.label} ($trig)" else "${task.reminderMinutesBefore}m before"
            } else "Off"

            sheet.addRow(rowIdx++, 19.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(task.title), sText),
                XlsxCell(1, XlsxCellValue.Text(task.dateIso), sText),
                XlsxCell(2, XlsxCellValue.Text(task.startMinute?.let { DateTimeUtil.formatTime(it) } ?: "—"), sText),
                XlsxCell(3, XlsxCellValue.Text(task.endMinute?.let { DateTimeUtil.formatTime(it) } ?: "—"), sText),
                XlsxCell(4, XlsxCellValue.Text(task.priority.label), sText),
                XlsxCell(5, XlsxCellValue.Text(task.category.label), sText),
                XlsxCell(6, XlsxCellValue.Text(task.status.label), statusStyle),
                XlsxCell(7, XlsxCellValue.Text(reminderText), sText),
                XlsxCell(8, XlsxCellValue.Number(task.postponedCount.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(9, XlsxCellValue.Text(task.description), sText)
            ))
        }
        if (monthTasks.isEmpty()) {
            sheet.addRow(rowIdx++, 20.0, listOf(XlsxCell(0, XlsxCellValue.Text("No tasks recorded in $monthLabel"), XlsxStyle.TEXT_ALT)))
        }

        // Breakdown tables for Status Pie & Category Bar charts
        val statusTitleRow = rowIdx + 1
        sheet.addRow(statusTitleRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("TASK STATUS SUMMARY"), XlsxStyle.SECTION),
            XlsxCell(4, XlsxCellValue.Text("TASK CATEGORY SUMMARY"), XlsxStyle.SECTION)
        ))
        sheet.merges.add(XlsxMerge(0, statusTitleRow, 2, statusTitleRow))
        sheet.merges.add(XlsxMerge(4, statusTitleRow, 7, statusTitleRow))

        val headerRow = statusTitleRow + 1
        sheet.addRow(headerRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("Status"), XlsxStyle.HEADER),
            XlsxCell(1, XlsxCellValue.Text("Count"), XlsxStyle.HEADER),
            XlsxCell(2, XlsxCellValue.Text("Share %"), XlsxStyle.HEADER),
            XlsxCell(4, XlsxCellValue.Text("Category"), XlsxStyle.HEADER),
            XlsxCell(5, XlsxCellValue.Text("Total"), XlsxStyle.HEADER),
            XlsxCell(6, XlsxCellValue.Text("Completed"), XlsxStyle.HEADER),
            XlsxCell(7, XlsxCellValue.Text("Rate %"), XlsxStyle.HEADER)
        ))

        val statusList = listOf(
            "Completed" to monthTasks.count { it.status == TaskStatus.COMPLETED },
            "Pending" to monthTasks.count { it.status == TaskStatus.PENDING },
            "Missed" to monthTasks.count { it.status == TaskStatus.MISSED }
        )
        val cats = TaskCategory.entries
        val maxRows = maxOf(statusList.size, cats.size)
        val dataStart = headerRow + 1
        val totalCount = monthTasks.size.coerceAtLeast(1)

        for (i in 0 until maxRows) {
            val r = dataStart + i
            val cells = mutableListOf<XlsxCell>()
            statusList.getOrNull(i)?.let { (label, cnt) ->
                cells.add(XlsxCell(0, XlsxCellValue.Text(label), XlsxStyle.NORMAL))
                cells.add(XlsxCell(1, XlsxCellValue.Number(cnt.toDouble()), XlsxStyle.INT))
                cells.add(XlsxCell(2, XlsxCellValue.Number(cnt.toDouble() / totalCount), XlsxStyle.PERCENT))
            }
            cats.getOrNull(i)?.let { cat ->
                val catTasks = monthTasks.filter { it.category == cat }
                val catDone = catTasks.count { it.status == TaskStatus.COMPLETED }
                cells.add(XlsxCell(4, XlsxCellValue.Text(cat.label), XlsxStyle.NORMAL))
                cells.add(XlsxCell(5, XlsxCellValue.Number(catTasks.size.toDouble()), XlsxStyle.INT))
                cells.add(XlsxCell(6, XlsxCellValue.Number(catDone.toDouble()), XlsxStyle.INT))
                cells.add(XlsxCell(7, XlsxCellValue.Formula("IF(F$r>0,G$r/F$r,0)", if (catTasks.isNotEmpty()) catDone.toDouble() / catTasks.size else 0.0), XlsxStyle.PERCENT))
            }
            sheet.addRow(r, 19.0, cells)
        }

        val chartTop = dataStart + maxRows + 1
        sheet.addChart(
            ChartSpec(
                title = "Task Status Distribution",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, dataStart, dataStart + statusList.size - 1),
                kind = ChartKind.PIE,
                series = listOf(
                    ChartSeriesSpec(
                        XlsxWorkbookWriter.cellRef(sheet.name, 1, headerRow),
                        XlsxWorkbookWriter.rangeRef(sheet.name, 1, dataStart, dataStart + statusList.size - 1),
                        COLOR_PURPLE
                    )
                ),
                fromCol = 0,
                fromRow = chartTop,
                toCol = 4,
                toRow = chartTop + 15
            )
        )
        sheet.addChart(
            ChartSpec(
                title = "Tasks by Category",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 4, dataStart, dataStart + cats.size - 1),
                kind = ChartKind.BAR_HORIZONTAL,
                series = listOf(
                    ChartSeriesSpec(
                        XlsxWorkbookWriter.cellRef(sheet.name, 5, headerRow),
                        XlsxWorkbookWriter.rangeRef(sheet.name, 5, dataStart, dataStart + cats.size - 1),
                        COLOR_SKY
                    ),
                    ChartSeriesSpec(
                        XlsxWorkbookWriter.cellRef(sheet.name, 6, headerRow),
                        XlsxWorkbookWriter.rangeRef(sheet.name, 6, dataStart, dataStart + cats.size - 1),
                        COLOR_GREEN
                    )
                ),
                fromCol = 4,
                fromRow = chartTop,
                toCol = 10,
                toRow = chartTop + 15
            )
        )
        return sheet
    }

    private fun buildEarnCostSheet(
        snapshot: MonthlyWorkbookSnapshot,
        monthLabel: String,
        monthLedger: List<Expense>
    ): XlsxSheet {
        val sym = snapshot.currencySymbol
        val sheet = XlsxSheet(
            name = "Earn & Cost (Month)",
            colWidths = listOf(14.0, 11.0, 10.0, 26.0, 18.0, 15.0, 15.0, 15.0, 32.0),
            freezeRows = 6
        )
        val totalEarn = monthLedger.filter { it.isIncome }.sumOf { it.amountCents } / 100.0
        val totalCost = monthLedger.filter { it.isExpense }.sumOf { it.amountCents } / 100.0
        val net = totalEarn - totalCost

        sheet.addMergedTitle(1, 8, "Dual-Sided Earn vs. Cost Ledger — $monthLabel ($sym)", XlsxStyle.TITLE, 30.0)
        sheet.addMergedTitle(2, 8, "All monthly income sources, expenses, reasons, and live SUMIF totals", XlsxStyle.SUBTITLE, 19.0)

        val startRow = 7
        val lastDataRow = (startRow + monthLedger.size - 1).coerceAtLeast(startRow)

        sheet.addRow(4, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("Total Earned:"), XlsxStyle.KPI_LABEL),
            XlsxCell(1, XlsxCellValue.Formula("""SUMIF(C$startRow:C$lastDataRow,"Earn",G$startRow:G$lastDataRow)""", totalEarn), XlsxStyle.KPI_GREEN),
            XlsxCell(3, XlsxCellValue.Text("Total Cost:"), XlsxStyle.KPI_LABEL),
            XlsxCell(4, XlsxCellValue.Formula("""SUMIF(C$startRow:C$lastDataRow,"Cost",G$startRow:G$lastDataRow)""", totalCost), XlsxStyle.KPI_RED),
            XlsxCell(6, XlsxCellValue.Text("Net Saved:"), XlsxStyle.KPI_LABEL),
            XlsxCell(7, XlsxCellValue.Formula("B4-E4", net), if (net >= 0) XlsxStyle.KPI_GREEN else XlsxStyle.KPI_RED)
        ))
        sheet.addHeaderRow(
            6,
            listOf("Date", "Time", "Type", "Title", "Source / Category", "Payment Method", "Amount ($sym)", "Signed Impact", "Why / Notes")
        )

        var r = startRow
        monthLedger.forEachIndexed { idx, entry ->
            val alt = idx % 2 == 1
            val sText = if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL
            val amt = entry.amountCents / 100.0
            val signed = if (entry.isIncome) amt else -amt
            sheet.addRow(r, 19.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(entry.dateIso), sText),
                XlsxCell(1, XlsxCellValue.Text(entry.timeMinute?.let { DateTimeUtil.formatTime(it) } ?: "—"), sText),
                XlsxCell(2, XlsxCellValue.Text(entry.transactionType.shortLabel), if (entry.isIncome) XlsxStyle.BADGE_GREEN else XlsxStyle.BADGE_RED),
                XlsxCell(3, XlsxCellValue.Text(entry.title), sText),
                XlsxCell(4, XlsxCellValue.Text(entry.displayGroupLabel), sText),
                XlsxCell(5, XlsxCellValue.Text(entry.paymentMethod.label), sText),
                XlsxCell(6, XlsxCellValue.Number(amt), if (entry.isIncome) XlsxStyle.CURRENCY_GREEN else XlsxStyle.CURRENCY_RED),
                XlsxCell(7, XlsxCellValue.Formula("""IF(C$r="Earn",G$r,-G$r)""", signed), if (entry.isIncome) XlsxStyle.CURRENCY_GREEN else XlsxStyle.CURRENCY_RED),
                XlsxCell(8, XlsxCellValue.Text(entry.note), sText)
            ))
            r++
        }
        if (monthLedger.isEmpty()) {
            sheet.addRow(r++, 20.0, listOf(XlsxCell(0, XlsxCellValue.Text("No income or expense entries recorded in $monthLabel"), XlsxStyle.TEXT_ALT)))
        }

        // Breakdown Tables: Cost Categories & Income Sources
        val brTitleRow = r + 1
        sheet.addRow(brTitleRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("COST BY CATEGORY ($sym)"), XlsxStyle.SECTION),
            XlsxCell(4, XlsxCellValue.Text("EARNINGS BY SOURCE ($sym)"), XlsxStyle.SECTION)
        ))
        sheet.merges.add(XlsxMerge(0, brTitleRow, 2, brTitleRow))
        sheet.merges.add(XlsxMerge(4, brTitleRow, 6, brTitleRow))

        val brHeaderRow = brTitleRow + 1
        sheet.addRow(brHeaderRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("Category"), XlsxStyle.HEADER),
            XlsxCell(1, XlsxCellValue.Text("Spent"), XlsxStyle.HEADER),
            XlsxCell(2, XlsxCellValue.Text("Share %"), XlsxStyle.HEADER),
            XlsxCell(4, XlsxCellValue.Text("Earning Source"), XlsxStyle.HEADER),
            XlsxCell(5, XlsxCellValue.Text("Earned"), XlsxStyle.HEADER),
            XlsxCell(6, XlsxCellValue.Text("Share %"), XlsxStyle.HEADER)
        ))

        val costCats = ExpenseCategory.entries
        val incSources = IncomeSource.entries
        val rowsCount = maxOf(costCats.size, incSources.size)
        val brStart = brHeaderRow + 1
        for (i in 0 until rowsCount) {
            val brRow = brStart + i
            val cells = mutableListOf<XlsxCell>()
            costCats.getOrNull(i)?.let { cat ->
                val catTotal = monthLedger.filter { it.isExpense && it.category == cat }.sumOf { it.amountCents } / 100.0
                cells.add(XlsxCell(0, XlsxCellValue.Text(cat.label), XlsxStyle.NORMAL))
                cells.add(XlsxCell(1, XlsxCellValue.Number(catTotal), XlsxStyle.CURRENCY_RED))
                cells.add(XlsxCell(2, XlsxCellValue.Number(if (totalCost > 0) catTotal / totalCost else 0.0), XlsxStyle.PERCENT))
            }
            incSources.getOrNull(i)?.let { src ->
                val srcTotal = monthLedger.filter { it.isIncome && (it.incomeSource ?: IncomeSource.OTHER) == src }.sumOf { it.amountCents } / 100.0
                cells.add(XlsxCell(4, XlsxCellValue.Text(src.label), XlsxStyle.NORMAL))
                cells.add(XlsxCell(5, XlsxCellValue.Number(srcTotal), XlsxStyle.CURRENCY_GREEN))
                cells.add(XlsxCell(6, XlsxCellValue.Number(if (totalEarn > 0) srcTotal / totalEarn else 0.0), XlsxStyle.PERCENT))
            }
            sheet.addRow(brRow, 19.0, cells)
        }

        val chartTop = brStart + rowsCount + 1
        sheet.addChart(
            ChartSpec(
                title = "Cost Breakdown by Category ($sym)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, brStart, brStart + costCats.size - 1),
                kind = ChartKind.BAR_HORIZONTAL,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 1, brHeaderRow), XlsxWorkbookWriter.rangeRef(sheet.name, 1, brStart, brStart + costCats.size - 1), COLOR_ROSE)
                ),
                fromCol = 0,
                fromRow = chartTop,
                toCol = 4,
                toRow = chartTop + 16,
                valueNumFmt = "#,##0"
            )
        )
        sheet.addChart(
            ChartSpec(
                title = "Earning Breakdown by Source ($sym)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 4, brStart, brStart + incSources.size - 1),
                kind = ChartKind.BAR_HORIZONTAL,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 5, brHeaderRow), XlsxWorkbookWriter.rangeRef(sheet.name, 5, brStart, brStart + incSources.size - 1), COLOR_GREEN)
                ),
                fromCol = 4,
                fromRow = chartTop,
                toCol = 9,
                toRow = chartTop + 16,
                valueNumFmt = "#,##0"
            )
        )
        return sheet
    }

    private fun buildDailyLedgerSheet(
        snapshot: MonthlyWorkbookSnapshot,
        monthLabel: String,
        monthTasks: List<Task>,
        monthLedger: List<Expense>
    ): XlsxSheet {
        val sym = snapshot.currencySymbol
        val sheet = XlsxSheet(
            name = "Daily Ledger (Month)",
            colWidths = listOf(13.0, 9.0, 14.0, 14.0, 14.0, 11.0, 11.0, 12.0, 44.0),
            freezeRows = 4
        )
        sheet.addMergedTitle(1, 8, "Daily Detail Breakdown (What & Why) — $monthLabel", XlsxStyle.TITLE, 30.0)
        sheet.addMergedTitle(2, 8, "Every day in $monthLabel with Earn vs. Cost, tasks completed, and itemized reasons", XlsxStyle.SUBTITLE, 19.0)
        sheet.addHeaderRow(4, listOf("Date", "Day", "Earned ($sym)", "Cost ($sym)", "Net Saved", "Tasks Done", "Total Tasks", "Rate %", "Items & Why / Notes"))

        val daysInMonth = DateTimeUtil.daysInMonth(snapshot.year, snapshot.month)
        val tasksByDay = monthTasks.groupBy { it.dateIso }
        val ledgerByDay = monthLedger.groupBy { it.dateIso }
        val startRow = 5
        for (d in 1..daysInMonth) {
            val day = LocalDay(snapshot.year, snapshot.month, d)
            val iso = day.toIsoString()
            val dt = tasksByDay[iso].orEmpty()
            val dl = ledgerByDay[iso].orEmpty()
            val earned = dl.filter { it.isIncome }.sumOf { it.amountCents } / 100.0
            val spent = dl.filter { it.isExpense }.sumOf { it.amountCents } / 100.0
            val net = earned - spent
            val done = dt.count { it.status == TaskStatus.COMPLETED }
            val r = startRow + d - 1
            val alt = d % 2 == 0
            val details = dl.joinToString(" | ") { item ->
                val sign = if (item.isIncome) "+" else "-"
                val why = if (item.note.isNotBlank()) " (${item.note})" else ""
                "$sign${String.format(Locale.US, "%.2f", item.amountCents / 100.0)} ${item.title}$why"
            }

            sheet.addRow(r, 19.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(iso), if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL),
                XlsxCell(1, XlsxCellValue.Text(DateTimeUtil.formatShortWeekday(day)), if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL),
                XlsxCell(2, XlsxCellValue.Number(earned), if (earned > 0) XlsxStyle.CURRENCY_GREEN else if (alt) XlsxStyle.CURRENCY_ALT else XlsxStyle.CURRENCY),
                XlsxCell(3, XlsxCellValue.Number(spent), if (spent > 0) XlsxStyle.CURRENCY_RED else if (alt) XlsxStyle.CURRENCY_ALT else XlsxStyle.CURRENCY),
                XlsxCell(4, XlsxCellValue.Formula("C$r-D$r", net), if (net > 0) XlsxStyle.CURRENCY_GREEN else if (net < 0) XlsxStyle.CURRENCY_RED else if (alt) XlsxStyle.CURRENCY_ALT else XlsxStyle.CURRENCY),
                XlsxCell(5, XlsxCellValue.Number(done.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(6, XlsxCellValue.Number(dt.size.toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(7, XlsxCellValue.Formula("IF(G$r>0,F$r/G$r,0)", if (dt.isNotEmpty()) done.toDouble() / dt.size else 0.0), if (alt) XlsxStyle.PERCENT_ALT else XlsxStyle.PERCENT),
                XlsxCell(8, XlsxCellValue.Text(details), if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL)
            ))
        }
        val endRow = startRow + daysInMonth - 1
        val totRow = endRow + 1
        val totEarn = monthLedger.filter { it.isIncome }.sumOf { it.amountCents } / 100.0
        val totSpent = monthLedger.filter { it.isExpense }.sumOf { it.amountCents } / 100.0
        val totDone = monthTasks.count { it.status == TaskStatus.COMPLETED }
        sheet.addRow(totRow, 22.0, listOf(
            XlsxCell(0, XlsxCellValue.Text("MONTH TOTAL"), XlsxStyle.TOTAL_LABEL),
            XlsxCell(1, XlsxCellValue.Text(""), XlsxStyle.TOTAL_LABEL),
            XlsxCell(2, XlsxCellValue.Formula("SUM(C$startRow:C$endRow)", totEarn), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(3, XlsxCellValue.Formula("SUM(D$startRow:D$endRow)", totSpent), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(4, XlsxCellValue.Formula("C$totRow-D$totRow", totEarn - totSpent), XlsxStyle.TOTAL_CURRENCY),
            XlsxCell(5, XlsxCellValue.Formula("SUM(F$startRow:F$endRow)", totDone.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(6, XlsxCellValue.Formula("SUM(G$startRow:G$endRow)", monthTasks.size.toDouble()), XlsxStyle.TOTAL_INT),
            XlsxCell(7, XlsxCellValue.Formula("IF(G$totRow>0,F$totRow/G$totRow,0)", if (monthTasks.isNotEmpty()) totDone.toDouble() / monthTasks.size else 0.0), XlsxStyle.TOTAL_PERCENT),
            XlsxCell(8, XlsxCellValue.Text("${monthLedger.size} ledger entries • ${monthTasks.size} tasks"), XlsxStyle.TOTAL_LABEL)
        ))

        val chartTop = totRow + 2
        sheet.addChart(
            ChartSpec(
                title = "Daily Earn vs. Cost — $monthLabel ($sym)",
                categoriesRef = XlsxWorkbookWriter.rangeRef(sheet.name, 0, startRow, endRow),
                kind = ChartKind.COLUMN_CLUSTERED,
                series = listOf(
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 2, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 2, startRow, endRow), COLOR_GREEN),
                    ChartSeriesSpec(XlsxWorkbookWriter.cellRef(sheet.name, 3, 4), XlsxWorkbookWriter.rangeRef(sheet.name, 3, startRow, endRow), COLOR_ROSE)
                ),
                fromCol = 0,
                fromRow = chartTop,
                toCol = 9,
                toRow = chartTop + 17,
                valueNumFmt = "#,##0"
            )
        )
        return sheet
    }

    private fun buildRoutinesAndNotesSheet(snapshot: MonthlyWorkbookSnapshot): XlsxSheet {
        val sheet = XlsxSheet(
            name = "Routines & Notes",
            colWidths = listOf(28.0, 15.0, 13.0, 15.0, 12.0, 44.0),
            freezeRows = 2
        )
        sheet.addMergedTitle(1, 5, "Fixed Daily Activities & Saved Notes", XlsxStyle.TITLE, 30.0)
        sheet.addMergedTitle(2, 5, "${snapshot.fixedActivities.size} fixed routines  •  ${snapshot.allNotes.size} saved notes", XlsxStyle.SUBTITLE, 19.0)

        sheet.addRow(4, 22.0, listOf(XlsxCell(0, XlsxCellValue.Text("FIXED DAILY TASKS (AUTO-ADDED)"), XlsxStyle.SECTION)))
        sheet.merges.add(XlsxMerge(0, 4, 5, 4))
        sheet.addHeaderRow(5, listOf("Routine Title", "Category", "Priority", "Default Time", "Alarm", "Status"))

        var r = 6
        snapshot.fixedActivities.forEachIndexed { i, item ->
            val alt = i % 2 == 1
            val sText = if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL
            sheet.addRow(r++, 19.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(item.title), sText),
                XlsxCell(1, XlsxCellValue.Text(item.category.label), sText),
                XlsxCell(2, XlsxCellValue.Text(item.priority.label), sText),
                XlsxCell(3, XlsxCellValue.Text(item.defaultStartMinute?.let { DateTimeUtil.formatTime(it) } ?: "Anytime"), sText),
                XlsxCell(4, XlsxCellValue.Text(if (item.reminderEnabled) "On" else "Off"), sText),
                XlsxCell(5, XlsxCellValue.Text(if (item.isEnabled) "Active" else "Paused"), if (item.isEnabled) XlsxStyle.BADGE_GREEN else XlsxStyle.NORMAL)
            ))
        }
        if (snapshot.fixedActivities.isEmpty()) {
            sheet.addRow(r++, 19.0, listOf(XlsxCell(0, XlsxCellValue.Text("No fixed daily routines configured yet"), XlsxStyle.TEXT_ALT)))
        }

        r++
        sheet.addRow(r, 22.0, listOf(XlsxCell(0, XlsxCellValue.Text("SAVED NOTEPAD ENTRIES"), XlsxStyle.SECTION)))
        sheet.merges.add(XlsxMerge(0, r, 5, r))
        r++
        sheet.addHeaderRow(r++, listOf("Title", "Category", "Pinned", "Updated", "Words", "Content"))

        snapshot.allNotes.forEachIndexed { i, note ->
            val alt = i % 2 == 1
            val sText = if (alt) XlsxStyle.TEXT_ALT else XlsxStyle.NORMAL
            sheet.addRow(r++, 20.0, listOf(
                XlsxCell(0, XlsxCellValue.Text(note.displayTitle()), sText),
                XlsxCell(1, XlsxCellValue.Text(note.category.label), sText),
                XlsxCell(2, XlsxCellValue.Text(if (note.isPinned) "Yes" else "No"), if (note.isPinned) XlsxStyle.BADGE_PURPLE else sText),
                XlsxCell(3, XlsxCellValue.Text(NoteFormatUtil.formatUpdatedTimestamp(note.updatedAtMillis)), sText),
                XlsxCell(4, XlsxCellValue.Number(note.wordCount().toDouble()), if (alt) XlsxStyle.INT_ALT else XlsxStyle.INT),
                XlsxCell(5, XlsxCellValue.Text(note.content), sText)
            ))
        }
        if (snapshot.allNotes.isEmpty()) {
            sheet.addRow(r, 19.0, listOf(XlsxCell(0, XlsxCellValue.Text("No notes saved yet"), XlsxStyle.TEXT_ALT)))
        }

        return sheet
    }
}
