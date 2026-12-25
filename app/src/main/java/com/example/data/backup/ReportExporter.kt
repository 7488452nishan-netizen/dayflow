package com.example.data.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.example.domain.model.CurrencyFormatUtil
import com.example.ui.viewmodel.DayFlowUiState
import com.example.util.DateTimeUtil
import kotlin.math.max
import kotlin.math.roundToInt

enum class ReportSector(val label: String, val fileSlug: String) {
    OVERALL("Overall DayFlow Report", "dayflow_overall_report"),
    TASKS("Tasks & Productivity Report", "dayflow_tasks_report"),
    FINANCE("Earn vs. Cost Finance Report", "dayflow_finance_report"),
    NOTES_ROUTINES("Notes & Daily Routines Report", "dayflow_notes_routines_report")
}

object ReportExporter {

    private const val BG_TOP = 0xFF0E0D18.toInt()
    private const val BG_BOTTOM = 0xFF09090F.toInt()
    private const val CARD_BG = 0xFF161522.toInt()
    private const val CARD_ALT = 0xFF1F1D30.toInt()
    private const val BORDER = 0xFF2F2C45.toInt()
    private const val PURPLE = 0xFF8B5CF6.toInt()
    private const val VIOLET = 0xFFA78BFA.toInt()
    private const val GREEN = 0xFF10B981.toInt()
    private const val ROSE = 0xFFF43F5E.toInt()
    private const val AMBER = 0xFFF59E0B.toInt()
    private const val SKY = 0xFF38BDF8.toInt()
    private const val TEXT_PRIMARY = 0xFFF5F4FA.toInt()
    private const val TEXT_MUTED = 0xFFA09EB8.toInt()

    fun renderReportPng(sector: ReportSector, state: DayFlowUiState): Bitmap {
        val width = 1080
        val height = when (sector) {
            ReportSector.OVERALL -> 1520
            ReportSector.TASKS -> 1440
            ReportSector.FINANCE -> 1500
            ReportSector.NOTES_ROUTINES -> 1320
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), BG_TOP, BG_BOTTOM, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle header glow accent
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), 260f, 0x338B5CF6, 0x00000000, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 260f, glowPaint)

        drawHeader(canvas, width, sector, state)

        when (sector) {
            ReportSector.OVERALL -> drawOverallReport(canvas, width, state)
            ReportSector.TASKS -> drawTasksReport(canvas, width, state)
            ReportSector.FINANCE -> drawFinanceReport(canvas, width, state)
            ReportSector.NOTES_ROUTINES -> drawNotesRoutinesReport(canvas, width, state)
        }

        // Footer
        val footerPaint = textPaint(24f, TEXT_MUTED, bold = false)
        footerPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "Generated offline by DayFlow • ${DateTimeUtil.formatFullDate(state.today)} • Local Data Only",
            width / 2f,
            height - 46f,
            footerPaint
        )

        return bitmap
    }

    private fun drawHeader(canvas: Canvas, width: Int, sector: ReportSector, state: DayFlowUiState) {
        val brandPaint = textPaint(26f, VIOLET, bold = true)
        canvas.drawText("DAYFLOW ANALYTICS", 64f, 84f, brandPaint)

        val titlePaint = textPaint(48f, TEXT_PRIMARY, bold = true)
        canvas.drawText(sector.label, 64f, 142f, titlePaint)

        val datePaint = textPaint(26f, TEXT_MUTED, bold = false)
        canvas.drawText(
            "Snapshot: ${DateTimeUtil.formatFullDate(state.today)}  •  ${DateTimeUtil.formatMonthYear(state.expenseSelectedYear, state.expenseSelectedMonth)}",
            64f,
            184f,
            datePaint
        )

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER
            strokeWidth = 2f
        }
        canvas.drawLine(64f, 212f, width - 64f, 212f, linePaint)
    }

    private fun drawOverallReport(canvas: Canvas, width: Int, state: DayFlowUiState) {
        val sym = state.preferences.currencySymbol
        val tStats = state.todayStats
        val fSum = state.expenseSummary
        val pad = 64f
        val fullW = width - pad * 2

        // Hero Row: Completion Ring + Summary
        drawCard(canvas, pad, 248f, fullW, 250f, borderColor = PURPLE)
        val cx = pad + 135f
        val cy = 373f
        drawRing(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = 78f,
            strokeWidth = 20f,
            progress = (tStats.completionRatePercent / 100f).coerceIn(0f, 1f),
            color = PURPLE
        )
        val pctPaint = textPaint(40f, TEXT_PRIMARY, bold = true, mono = true)
        pctPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("${tStats.completionRatePercent.roundToInt()}%", cx, cy + 14f, pctPaint)

        canvas.drawText("Today's Productivity", pad + 260f, 315f, textPaint(34f, TEXT_PRIMARY, bold = true))
        canvas.drawText(
            "${tStats.completed} Done  •  ${tStats.pending} Pending  •  ${tStats.missed} Missed",
            pad + 260f,
            365f,
            textPaint(26f, TEXT_MUTED)
        )
        canvas.drawText(
            "Streak: ${state.analytics.currentStreakDays} day(s)   •   All-Time: ${state.analytics.allTimeStats.completionRatePercent.roundToInt()}%",
            pad + 260f,
            415f,
            textPaint(26f, VIOLET, bold = true)
        )
        canvas.drawText(
            "Fixed Daily Routines Active: ${state.fixedActivities.count { it.isEnabled }}",
            pad + 260f,
            458f,
            textPaint(24f, SKY)
        )

        // Finance Split Sector Card
        drawCard(canvas, pad, 530f, fullW, 330f)
        canvas.drawText("Monthly Finance (Earn vs. Cost)", pad + 32f, 588f, textPaint(32f, TEXT_PRIMARY, bold = true))

        val colW = (fullW - 96f) / 3f
        drawMiniMetric(canvas, pad + 32f, 620f, colW, "Earned", CurrencyFormatUtil.formatCents(fSum.currentMonthEarnedCents, sym), GREEN)
        drawMiniMetric(canvas, pad + 48f + colW, 620f, colW, "Spent", CurrencyFormatUtil.formatCents(fSum.currentMonthTotalCents, sym), ROSE)
        val netColor = if (fSum.netSavedCurrentMonthCents >= 0L) GREEN else ROSE
        val netLabel = if (fSum.netSavedCurrentMonthCents >= 0L) "Net Saved" else "Deficit"
        drawMiniMetric(canvas, pad + 64f + colW * 2, 620f, colW, netLabel, CurrencyFormatUtil.formatSignedCents(fSum.netSavedCurrentMonthCents, sym), netColor)

        // Dual comparison bar
        val maxFin = max(1L, fSum.currentMonthEarnedCents + fSum.currentMonthTotalCents).toFloat()
        val earnRatio = (fSum.currentMonthEarnedCents / maxFin).coerceIn(0f, 1f)
        val barTop = 768f
        drawCard(canvas, pad + 32f, barTop, fullW - 64f, 22f, fillColor = CARD_ALT, borderColor = 0, radius = 11f)
        if (fSum.currentMonthEarnedCents > 0L) {
            drawCard(canvas, pad + 32f, barTop, (fullW - 64f) * earnRatio, 22f, fillColor = GREEN, borderColor = 0, radius = 11f)
        }
        if (fSum.currentMonthTotalCents > 0L) {
            val spendStart = pad + 32f + (fullW - 64f) * earnRatio
            val spendW = (fullW - 64f) * (1f - earnRatio)
            drawCard(canvas, spendStart, barTop, spendW.coerceAtLeast(8f), 22f, fillColor = ROSE, borderColor = 0, radius = 11f)
        }
        val budgetStatusText = when {
            fSum.budgetCents <= 0L -> "No monthly budget set yet"
            fSum.isBudgetExceeded -> "Budget EXCEEDED by ${CurrencyFormatUtil.formatCents(fSum.budgetExceededByCents, sym)} (Limit: ${CurrencyFormatUtil.formatCents(fSum.budgetCents, sym)})"
            else -> "Within Budget • ${CurrencyFormatUtil.formatCents(fSum.remainingBudgetCents, sym)} remaining of ${CurrencyFormatUtil.formatCents(fSum.budgetCents, sym)}"
        }
        val budgetStatusColor = when {
            fSum.budgetCents <= 0L -> TEXT_MUTED
            fSum.isBudgetExceeded -> ROSE
            else -> GREEN
        }
        canvas.drawText(budgetStatusText, pad + 32f, 828f, textPaint(24f, budgetStatusColor, bold = true))

        // Weekly Task Performance Bars
        drawCard(canvas, pad, 892f, fullW, 290f)
        canvas.drawText("Weekly Task Execution", pad + 32f, 948f, textPaint(32f, TEXT_PRIMARY, bold = true))
        val points = state.analytics.weeklyBreakdown
        if (points.isNotEmpty()) {
            val maxDay = max(1, points.maxOfOrNull { it.total } ?: 1).toFloat()
            val slotW = (fullW - 64f) / points.size
            val chartTop = 980f
            val chartBottom = 1110f
            val chartH = chartBottom - chartTop
            points.forEachIndexed { idx, p ->
                val bx = pad + 32f + idx * slotW + slotW * 0.25f
                val bw = slotW * 0.5f
                drawCard(canvas, bx, chartTop, bw, chartH, fillColor = CARD_ALT, borderColor = 0, radius = 8f)
                val totH = (p.total / maxDay) * chartH
                val doneH = if (p.total > 0) totH * (p.completed.toFloat() / p.total) else 0f
                val pendH = if (p.total > 0) totH * (p.pending.toFloat() / p.total) else 0f
                if (doneH > 0f) {
                    drawCard(canvas, bx, chartBottom - doneH, bw, doneH, fillColor = GREEN, borderColor = 0, radius = 8f)
                }
                if (pendH > 0f) {
                    drawCard(canvas, bx, chartBottom - doneH - pendH, bw, pendH, fillColor = PURPLE, borderColor = 0, radius = 8f)
                }
                val lbl = textPaint(20f, TEXT_MUTED)
                lbl.textAlign = Paint.Align.CENTER
                canvas.drawText(p.label, bx + bw / 2f, chartBottom + 30f, lbl)
                val cnt = textPaint(20f, TEXT_PRIMARY, mono = true)
                cnt.textAlign = Paint.Align.CENTER
                canvas.drawText("${p.completed}/${p.total}", bx + bw / 2f, chartBottom + 56f, cnt)
            }
        }

        // Notes & Routines Quick Strip
        drawCard(canvas, pad, 1214f, fullW, 200f)
        canvas.drawText("Notes & Daily Routines", pad + 32f, 1272f, textPaint(32f, TEXT_PRIMARY, bold = true))
        val halfW = (fullW - 80f) / 2f
        drawMiniMetric(canvas, pad + 32f, 1296f, halfW, "Saved Notes", "${state.allNotes.size} (${state.allNotes.count { it.isPinned }} pinned)", VIOLET)
        drawMiniMetric(canvas, pad + 48f + halfW, 1296f, halfW, "Active Routines", "${state.fixedActivities.count { it.isEnabled }} / ${state.fixedActivities.size}", SKY)
    }

    private fun drawTasksReport(canvas: Canvas, width: Int, state: DayFlowUiState) {
        val pad = 64f
        val fullW = width - pad * 2
        val report = state.analytics

        drawCard(canvas, pad, 248f, fullW, 220f, borderColor = PURPLE)
        val colW = (fullW - 112f) / 4f
        drawMiniMetric(canvas, pad + 32f, 286f, colW, "Today", "${report.todayStats.completionRatePercent.roundToInt()}%", PURPLE)
        drawMiniMetric(canvas, pad + 48f + colW, 286f, colW, "Weekly", "${report.weeklyStats.completionRatePercent.roundToInt()}%", GREEN)
        drawMiniMetric(canvas, pad + 64f + colW * 2, 286f, colW, "Monthly", "${report.monthlyStats.completionRatePercent.roundToInt()}%", VIOLET)
        drawMiniMetric(canvas, pad + 80f + colW * 3, 286f, colW, "All-Time", "${report.allTimeStats.completionRatePercent.roundToInt()}%", SKY)

        drawCard(canvas, pad, 502f, fullW, 330f)
        canvas.drawText("Completion Breakdown", pad + 32f, 560f, textPaint(32f, TEXT_PRIMARY, bold = true))
        val total = max(1, report.allTimeStats.total).toFloat()
        drawRing(canvas, pad + 150f, 695f, 88f, 24f, report.allTimeStats.completed / total, GREEN)
        canvas.drawText("Completed: ${report.allTimeStats.completed}", pad + 290f, 642f, textPaint(30f, GREEN, bold = true))
        canvas.drawText("Pending: ${report.allTimeStats.pending}", pad + 290f, 698f, textPaint(30f, PURPLE, bold = true))
        canvas.drawText("Missed: ${report.allTimeStats.missed}", pad + 290f, 754f, textPaint(30f, ROSE, bold = true))

        drawCard(canvas, pad, 864f, fullW, 470f)
        canvas.drawText("Category Performance", pad + 32f, 922f, textPaint(32f, TEXT_PRIMARY, bold = true))
        val cats = report.categoryDistribution.take(6)
        val maxCat = max(1, cats.maxOfOrNull { it.total } ?: 1).toFloat()
        cats.forEachIndexed { i, item ->
            val y = 970f + i * 58f
            canvas.drawText(item.category.label, pad + 32f, y + 18f, textPaint(24f, TEXT_PRIMARY))
            val info = "${item.total} tasks (${item.completionRatePercent.roundToInt()}%)"
            val rp = textPaint(22f, TEXT_MUTED, mono = true)
            rp.textAlign = Paint.Align.RIGHT
            canvas.drawText(info, width - pad - 32f, y + 18f, rp)
            val barW = fullW - 64f
            drawCard(canvas, pad + 32f, y + 28f, barW, 12f, fillColor = CARD_ALT, borderColor = 0, radius = 6f)
            drawCard(canvas, pad + 32f, y + 28f, (barW * (item.total / maxCat)).coerceAtLeast(10f), 12f, fillColor = PURPLE, borderColor = 0, radius = 6f)
        }
        if (cats.isEmpty()) {
            canvas.drawText("No categorized tasks recorded yet.", pad + 32f, 1000f, textPaint(26f, TEXT_MUTED))
        }
    }

    private fun drawFinanceReport(canvas: Canvas, width: Int, state: DayFlowUiState) {
        val pad = 64f
        val fullW = width - pad * 2
        val sym = state.preferences.currencySymbol
        val sum = state.expenseSummary

        drawCard(canvas, pad, 248f, fullW, 290f, borderColor = GREEN)
        canvas.drawText("Earn vs. Cost Ledger Summary", pad + 32f, 304f, textPaint(32f, TEXT_PRIMARY, bold = true))
        val colW = (fullW - 96f) / 3f
        drawMiniMetric(canvas, pad + 32f, 332f, colW, "Month Earned", CurrencyFormatUtil.formatCents(sum.selectedMonthEarnedCents, sym), GREEN)
        drawMiniMetric(canvas, pad + 48f + colW, 332f, colW, "Month Cost", CurrencyFormatUtil.formatCents(sum.selectedMonthTotalCents, sym), ROSE)
        val netColor = if (sum.selectedMonthNetSavedCents >= 0L) GREEN else ROSE
        drawMiniMetric(canvas, pad + 64f + colW * 2, 332f, colW, if (sum.selectedMonthNetSavedCents >= 0L) "Net Saved" else "Deficit", CurrencyFormatUtil.formatSignedCents(sum.selectedMonthNetSavedCents, sym), netColor)

        val bText = when {
            sum.budgetCents <= 0L -> "Monthly Budget: Not configured"
            sum.isBudgetExceeded -> "Budget Status: EXCEEDED by ${CurrencyFormatUtil.formatCents(sum.budgetExceededByCents, sym)}"
            else -> "Budget Status: ON TRACK (${CurrencyFormatUtil.formatCents(sum.remainingBudgetCents, sym)} left)"
        }
        canvas.drawText(bText, pad + 32f, 502f, textPaint(26f, if (sum.isBudgetExceeded) ROSE else GREEN, bold = true))

        // 7-Day Grouped Earn vs Cost Bar Chart
        drawCard(canvas, pad, 570f, fullW, 310f)
        canvas.drawText("Last 7 Days: Earn (Green) vs. Cost (Red)", pad + 32f, 626f, textPaint(30f, TEXT_PRIMARY, bold = true))
        val maxVal = max(1L, sum.last7DaysSpend.maxOfOrNull { max(it.totalCents, it.earnedCents) } ?: 1L).toFloat()
        val slotW = (fullW - 64f) / max(1, sum.last7DaysSpend.size)
        val cTop = 660f
        val cBot = 810f
        val cH = cBot - cTop
        sum.last7DaysSpend.forEachIndexed { idx, pt ->
            val sx = pad + 32f + idx * slotW
            val bw = slotW * 0.28f
            val eH = (pt.earnedCents / maxVal) * cH
            val sH = (pt.totalCents / maxVal) * cH
            drawCard(canvas, sx + slotW * 0.18f, cBot - eH.coerceAtLeast(4f), bw, eH.coerceAtLeast(4f), fillColor = if (pt.earnedCents > 0) GREEN else CARD_ALT, borderColor = 0, radius = 6f)
            drawCard(canvas, sx + slotW * 0.52f, cBot - sH.coerceAtLeast(4f), bw, sH.coerceAtLeast(4f), fillColor = if (pt.totalCents > 0) ROSE else CARD_ALT, borderColor = 0, radius = 6f)
            val lp = textPaint(20f, TEXT_MUTED)
            lp.textAlign = Paint.Align.CENTER
            canvas.drawText(pt.label, sx + slotW / 2f, cBot + 32f, lp)
        }

        // Top Spending & Top Earning side-by-side
        val halfW = (fullW - 24f) / 2f
        drawCard(canvas, pad, 912f, halfW, 470f)
        canvas.drawText("Top Cost Categories", pad + 28f, 968f, textPaint(28f, ROSE, bold = true))
        sum.categoryBreakdown.take(5).forEachIndexed { i, c ->
            val y = 1020f + i * 64f
            canvas.drawText(c.category.label, pad + 28f, y, textPaint(22f, TEXT_PRIMARY))
            canvas.drawText(
                "${CurrencyFormatUtil.formatCents(c.totalCents, sym)} (${c.sharePercent.roundToInt()}%)",
                pad + 28f,
                y + 28f,
                textPaint(20f, TEXT_MUTED, mono = true)
            )
        }

        drawCard(canvas, pad + halfW + 24f, 912f, halfW, 470f)
        canvas.drawText("Top Earning Sources", pad + halfW + 52f, 968f, textPaint(28f, GREEN, bold = true))
        sum.incomeSourceBreakdown.take(5).forEachIndexed { i, s ->
            val y = 1020f + i * 64f
            canvas.drawText(s.source.label, pad + halfW + 52f, y, textPaint(22f, TEXT_PRIMARY))
            canvas.drawText(
                "${CurrencyFormatUtil.formatCents(s.totalCents, sym)} (${s.sharePercent.roundToInt()}%)",
                pad + halfW + 52f,
                y + 28f,
                textPaint(20f, TEXT_MUTED, mono = true)
            )
        }
    }

    private fun drawNotesRoutinesReport(canvas: Canvas, width: Int, state: DayFlowUiState) {
        val pad = 64f
        val fullW = width - pad * 2

        drawCard(canvas, pad, 248f, fullW, 200f, borderColor = VIOLET)
        val colW = (fullW - 96f) / 3f
        drawMiniMetric(canvas, pad + 32f, 282f, colW, "Total Notes", state.allNotes.size.toString(), VIOLET)
        drawMiniMetric(canvas, pad + 48f + colW, 282f, colW, "Pinned", state.allNotes.count { it.isPinned }.toString(), AMBER)
        drawMiniMetric(canvas, pad + 64f + colW * 2, 282f, colW, "Fixed Routines", state.fixedActivities.count { it.isEnabled }.toString(), SKY)

        drawCard(canvas, pad, 480f, fullW, 400f)
        canvas.drawText("Fixed Daily Activities", pad + 32f, 536f, textPaint(32f, TEXT_PRIMARY, bold = true))
        state.fixedActivities.take(6).forEachIndexed { idx, item ->
            val y = 590f + idx * 46f
            val timeStr = item.defaultStartMinute?.let { DateTimeUtil.formatTime(it) } ?: "Anytime"
            canvas.drawText(
                "${if (item.isEnabled) "●" else "○"}  ${item.title}",
                pad + 32f,
                y,
                textPaint(24f, if (item.isEnabled) TEXT_PRIMARY else TEXT_MUTED)
            )
            val rp = textPaint(22f, VIOLET, mono = true)
            rp.textAlign = Paint.Align.RIGHT
            canvas.drawText("${item.category.label} • $timeStr", width - pad - 32f, y, rp)
        }
        if (state.fixedActivities.isEmpty()) {
            canvas.drawText("No fixed daily routines saved yet.", pad + 32f, 594f, textPaint(24f, TEXT_MUTED))
        }

        drawCard(canvas, pad, 912f, fullW, 300f)
        canvas.drawText("Recent Saved Notes", pad + 32f, 968f, textPaint(32f, TEXT_PRIMARY, bold = true))
        state.allNotes.take(4).forEachIndexed { idx, note ->
            val y = 1022f + idx * 44f
            canvas.drawText(
                "${if (note.isPinned) "★ " else ""}${note.displayTitle()}",
                pad + 32f,
                y,
                textPaint(24f, TEXT_PRIMARY)
            )
            val rp = textPaint(20f, TEXT_MUTED)
            rp.textAlign = Paint.Align.RIGHT
            canvas.drawText("${note.category.label} • ${note.wordCount()}w", width - pad - 32f, y, rp)
        }
        if (state.allNotes.isEmpty()) {
            canvas.drawText("No notes saved yet.", pad + 32f, 1024f, textPaint(24f, TEXT_MUTED))
        }
    }

    private fun drawCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        fillColor: Int = CARD_BG,
        borderColor: Int = BORDER,
        radius: Float = 26f
    ) {
        val rect = RectF(left, top, left + width, top + height)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
        canvas.drawRoundRect(rect, radius, radius, fill)
        if (borderColor != 0) {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = borderColor
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(rect, radius, radius, stroke)
        }
    }

    private fun drawMiniMetric(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        label: String,
        value: String,
        accent: Int
    ) {
        drawCard(canvas, left, top, width, 122f, fillColor = CARD_ALT, borderColor = 0, radius = 18f)
        canvas.drawText(label, left + 20f, top + 44f, textPaint(20f, TEXT_MUTED))
        val valSize = if (value.length > 10) 24f else 30f
        canvas.drawText(value, left + 20f, top + 90f, textPaint(valSize, accent, bold = true, mono = true))
    }

    private fun drawRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        strokeWidth: Float,
        progress: Float,
        color: Int
    ) {
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = CARD_ALT
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, -90f, 360f, false, track)
        val prog = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0f, 1f), false, prog)
    }

    private fun textPaint(size: Float, color: Int, bold: Boolean = false, mono: Boolean = false): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = when {
                mono && bold -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                mono -> Typeface.MONOSPACE
                bold -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
        }
    }

    fun writeBitmapPngToUri(context: Context, uri: Uri, bitmap: Bitmap): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IllegalStateException("Failed to encode PNG report")
            }
        } ?: throw IllegalStateException("Could not open destination file")
    }

    fun serializeSectorSummaryCsv(sector: ReportSector, state: DayFlowUiState): String {
        val sym = state.preferences.currencySymbol
        val sb = StringBuilder()
        sb.appendLine("Sector,Metric,Value")
        when (sector) {
            ReportSector.OVERALL -> {
                sb.appendLine("Tasks,Today Total,${state.todayStats.total}")
                sb.appendLine("Tasks,Today Completed,${state.todayStats.completed}")
                sb.appendLine("Tasks,Today Pending,${state.todayStats.pending}")
                sb.appendLine("Tasks,Today Missed,${state.todayStats.missed}")
                sb.appendLine("Tasks,Completion Rate,${state.todayStats.completionRatePercent.roundToInt()}%")
                sb.appendLine("Finance,Month Earned,${CurrencyFormatUtil.formatCents(state.expenseSummary.currentMonthEarnedCents, sym)}")
                sb.appendLine("Finance,Month Cost,${CurrencyFormatUtil.formatCents(state.expenseSummary.currentMonthTotalCents, sym)}")
                sb.appendLine("Finance,Net Saved,${CurrencyFormatUtil.formatSignedCents(state.expenseSummary.netSavedCurrentMonthCents, sym)}")
                sb.appendLine("Finance,Budget Exceeded,${if (state.expenseSummary.isBudgetExceeded) "Yes" else "No"}")
                sb.appendLine("Notes,Total Notes,${state.allNotes.size}")
                sb.appendLine("Routines,Active Fixed Activities,${state.fixedActivities.count { it.isEnabled }}")
            }
            ReportSector.TASKS -> {
                return BackupManager.serializeToCsv(state.allTasks)
            }
            ReportSector.FINANCE -> {
                return BackupManager.serializeExpensesToCsv(state.allExpenses, sym)
            }
            ReportSector.NOTES_ROUTINES -> {
                sb.appendLine("Notes,Total Notes,${state.allNotes.size}")
                sb.appendLine("Notes,Pinned Notes,${state.allNotes.count { it.isPinned }}")
                state.fixedActivities.forEach { item ->
                    sb.appendLine("Fixed Activity,${item.title},${if (item.isEnabled) "Active" else "Paused"} (${item.category.label})")
                }
            }
        }
        return sb.toString()
    }
}
