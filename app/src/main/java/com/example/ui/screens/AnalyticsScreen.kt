package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.MonthlyXlsxExporter
import com.example.data.backup.ReportSector
import com.example.domain.model.AnalyticsReport
import com.example.domain.model.CategoryStats
import com.example.domain.model.CompletionStats
import com.example.domain.model.CurrencyFormatUtil
import com.example.domain.model.DailyPerformancePoint
import com.example.domain.model.ExpenseSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.accentColor
import com.example.ui.theme.CostRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SoftViolet
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPending
import com.example.ui.viewmodel.DayFlowUiState
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: DayFlowUiState,
    onOpenNewTask: () -> Unit,
    onOpenExpenses: () -> Unit,
    onDownloadReportPng: (Uri, ReportSector) -> Unit = { _, _ -> },
    onDownloadMonthlyXlsx: (Uri) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val report = uiState.analytics
    val expenseSummary = uiState.expenseSummary
    val hasTasks = report.allTimeStats.total > 0
    val hasExpenses = uiState.allExpenses.isNotEmpty()

    val saveOverallPng = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        uri?.let { onDownloadReportPng(it, ReportSector.OVERALL) }
    }

    val saveMonthlyXlsx = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MonthlyXlsxExporter.MIME_TYPE)
    ) { uri ->
        uri?.let { onDownloadMonthlyXlsx(it) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tasks and money trends on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            saveMonthlyXlsx.launch(
                                MonthlyXlsxExporter.suggestedFileName(
                                    uiState.expenseSelectedYear,
                                    uiState.expenseSelectedMonth
                                )
                            )
                        },
                        modifier = Modifier.testTag("analytics_download_xlsx_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = "Download full monthly Excel report (.xlsx)",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { saveOverallPng.launch("${ReportSector.OVERALL.fileSlug}_${uiState.today.toIsoString()}.png") },
                        modifier = Modifier.testTag("analytics_download_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download analytics report PNG",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (hasExpenses) {
            item {
                ExpenseAnalyticsOverviewCard(
                    summary = expenseSummary,
                    currencySymbol = uiState.preferences.currencySymbol,
                    onOpenExpenses = onOpenExpenses
                )
            }
        }

        if (!hasTasks) {
            item {
                EmptyStateCard(
                    title = "No task analytics yet",
                    subtitle = "Create and complete tasks to unlock daily, weekly, monthly, and category performance charts.",
                    actionLabel = "Create First Task",
                    onActionClick = onOpenNewTask
                )
            }
            return@LazyColumn
        }

        // Streak + Best Day Highlights
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HighlightPillCard(
                    icon = Icons.Filled.LocalFireDepartment,
                    tint = StatusPending,
                    label = "Active Streak",
                    value = "${report.currentStreakDays} day${if (report.currentStreakDays == 1) "" else "s"}",
                    modifier = Modifier.weight(1f)
                )
                HighlightPillCard(
                    icon = Icons.Filled.EmojiEvents,
                    tint = MaterialTheme.colorScheme.primary,
                    label = "Best Day",
                    value = report.bestDayLabel ?: "--",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Completion Rates Grid: Daily, Weekly, Monthly, All Time
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RateSummaryCard(
                        title = "Daily Rate",
                        stats = report.todayStats,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    RateSummaryCard(
                        title = "Weekly Rate",
                        stats = report.weeklyStats,
                        accent = StatusCompleted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RateSummaryCard(
                        title = "Monthly Rate",
                        stats = report.monthlyStats,
                        accent = SoftViolet,
                        modifier = Modifier.weight(1f)
                    )
                    RateSummaryCard(
                        title = "All-Time Rate",
                        stats = report.allTimeStats,
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Weekly Performance Stacked Bar Chart
        item {
            WeeklyPerformanceCard(points = report.weeklyBreakdown)
        }

        // Completed vs Missed Donut Comparison
        item {
            CompletedVsMissedCard(stats = report.allTimeStats)
        }

        // 14-Day Productivity Trend Chart + Monthly 4-Week Performance
        item {
            ProductivityTrendCard(
                trend14Days = report.trendLast14Days,
                monthlyWeeks = report.monthlyTrendWeeks
            )
        }

        // Category Distribution
        if (report.categoryDistribution.isNotEmpty()) {
            item {
                CategoryDistributionCard(categories = report.categoryDistribution)
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun HighlightPillCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun RateSummaryCard(
    title: String,
    stats: CompletionStats,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stats.completionRatePercent.roundToInt()}%",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = "${stats.completed}/${stats.total} completed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyPerformanceCard(points: List<DailyPerformancePoint>) {
    val maxDayTotal = max(1, points.maxOfOrNull { it.total } ?: 1)
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Weekly Performance", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendDot("Done", StatusCompleted)
                    LegendDot("Pending", primaryColor)
                    LegendDot("Missed", StatusMissed)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.45f).coerceAtMost(28.dp.toPx())
                val chartHeight = size.height

                points.forEachIndexed { index, point ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val left = centerX - barWidth / 2f

                    // Track bar
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    val totalHeight = (point.total.toFloat() / maxDayTotal.toFloat()) * chartHeight
                    var currentBottom = chartHeight

                    if (point.completed > 0 && point.total > 0) {
                        val h = totalHeight * (point.completed.toFloat() / point.total.toFloat())
                        drawRoundRect(
                            color = StatusCompleted,
                            topLeft = Offset(left, currentBottom - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        currentBottom -= h
                    }
                    if (point.pending > 0 && point.total > 0) {
                        val h = totalHeight * (point.pending.toFloat() / point.total.toFloat())
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(left, currentBottom - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        currentBottom -= h
                    }
                    if (point.missed > 0 && point.total > 0) {
                        val h = totalHeight * (point.missed.toFloat() / point.total.toFloat())
                        drawRoundRect(
                            color = StatusMissed,
                            topLeft = Offset(left, currentBottom - h),
                            size = Size(barWidth, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${point.completed}/${point.total}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedVsMissedCard(stats: CompletionStats) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val primaryColor = MaterialTheme.colorScheme.primary
    val total = max(1, stats.total)
    val completedSweep = 360f * (stats.completed.toFloat() / total.toFloat())
    val missedSweep = 360f * (stats.missed.toFloat() / total.toFloat())
    val pendingSweep = (360f - completedSweep - missedSweep).coerceAtLeast(0f)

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
            Text("Completed vs. Missed", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.size(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(110.dp)) {
                        val stroke = 14.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                        var start = -90f
                        if (completedSweep > 0f) {
                            drawArc(
                                color = StatusCompleted,
                                startAngle = start,
                                sweepAngle = completedSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            start += completedSweep
                        }
                        if (missedSweep > 0f) {
                            drawArc(
                                color = StatusMissed,
                                startAngle = start,
                                sweepAngle = missedSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            start += missedSweep
                        }
                        if (pendingSweep > 0f) {
                            drawArc(
                                color = primaryColor,
                                startAngle = start,
                                sweepAngle = pendingSweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.completionRatePercent.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusStatRow("Completed", stats.completed, stats.total, StatusCompleted)
                    StatusStatRow("Missed", stats.missed, stats.total, StatusMissed)
                    StatusStatRow("Pending", stats.pending, stats.total, primaryColor)
                }
            }
        }
    }
}

@Composable
private fun StatusStatRow(label: String, count: Int, total: Int, color: Color) {
    val pct = if (total == 0) 0 else ((count * 100f) / total).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = "$count ($pct%)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProductivityTrendCard(
    trend14Days: List<DailyPerformancePoint>,
    monthlyWeeks: List<DailyPerformancePoint>
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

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
            Text("14-Day Completion Trend", style = MaterialTheme.typography.titleMedium)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val h = size.height
                val w = size.width

                // Reference horizontal lines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { ratio ->
                    val y = h - h * ratio
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (trend14Days.size >= 2) {
                    val stepX = w / (trend14Days.size - 1)
                    val linePath = Path()
                    val fillPath = Path()
                    val points = trend14Days.mapIndexed { idx, p ->
                        val x = idx * stepX
                        val y = h - (p.completionRatePercent / 100f) * (h - 12.dp.toPx()) - 6.dp.toPx()
                        Offset(x, y)
                    }

                    points.forEachIndexed { idx, offset ->
                        if (idx == 0) {
                            linePath.moveTo(offset.x, offset.y)
                            fillPath.moveTo(offset.x, h)
                            fillPath.lineTo(offset.x, offset.y)
                        } else {
                            linePath.lineTo(offset.x, offset.y)
                            fillPath.lineTo(offset.x, offset.y)
                        }
                    }
                    fillPath.lineTo(points.last().x, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.32f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    points.forEach { pt ->
                        drawCircle(
                            color = primaryColor,
                            radius = 3.5.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = trend14Days.firstOrNull()?.label ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Historical completion rate (%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = trend14Days.lastOrNull()?.label ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text("Monthly 4-Week Breakdown", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                monthlyWeeks.forEach { week ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = week.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${week.completionRatePercent.roundToInt()}%",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${week.completed}/${week.total}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDistributionCard(categories: List<CategoryStats>) {
    val maxTotal = max(1, categories.maxOfOrNull { it.total } ?: 1)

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
            Text("Task Category Distribution", style = MaterialTheme.typography.titleMedium)

            categories.forEach { item ->
                val catColor = item.category.accentColor()
                val widthFraction = (item.total.toFloat() / maxTotal.toFloat()).coerceIn(0.06f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.category.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = "${item.total} tasks • ${item.completionRatePercent.roundToInt()}% done",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(widthFraction)
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(catColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExpenseAnalyticsOverviewCard(
    summary: ExpenseSummary,
    currencySymbol: String,
    onOpenExpenses: () -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Finance Overview (Earn vs. Cost)", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onClick = onOpenExpenses) {
                    Text("Open Ledger")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = IncomeGreen.copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Earned", style = MaterialTheme.typography.labelSmall, color = IncomeGreen)
                        Text(
                            "+${CurrencyFormatUtil.formatCents(summary.currentMonthEarnedCents, currencySymbol)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = IncomeGreen
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = CostRose.copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Cost", style = MaterialTheme.typography.labelSmall, color = CostRose)
                        Text(
                            "-${CurrencyFormatUtil.formatCents(summary.currentMonthTotalCents, currencySymbol)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CostRose
                        )
                    }
                }
                val netMonth = summary.netSavedCurrentMonthCents
                val netColor = if (netMonth >= 0L) IncomeGreen else CostRose
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            if (netMonth >= 0L) "Saved" else "Deficit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            CurrencyFormatUtil.formatSignedCents(netMonth, currencySymbol),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = netColor
                        )
                    }
                }
            }
            summary.categoryBreakdown.take(3).forEach { catItem ->
                val catColor = catItem.category.accentColor()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(catColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(catItem.category.label, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "${CurrencyFormatUtil.formatCents(catItem.totalCents, currencySymbol)} (${catItem.sharePercent.roundToInt()}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
