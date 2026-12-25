package com.example.domain.model

data class CompletionStats(
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val missed: Int = 0
) {
    val completionRatePercent: Float
        get() = if (total == 0) 0f else (completed.toFloat() / total.toFloat()) * 100f
}

data class DailyPerformancePoint(
    val dateIso: String,
    val label: String,
    val completed: Int,
    val missed: Int,
    val pending: Int
) {
    val total: Int get() = completed + missed + pending
    val completionRatePercent: Float
        get() = if (total == 0) 0f else (completed.toFloat() / total.toFloat()) * 100f
}

data class CategoryStats(
    val category: TaskCategory,
    val total: Int,
    val completed: Int,
    val missed: Int
) {
    val completionRatePercent: Float
        get() = if (total == 0) 0f else (completed.toFloat() / total.toFloat()) * 100f
}

data class AnalyticsReport(
    val todayStats: CompletionStats = CompletionStats(),
    val weeklyStats: CompletionStats = CompletionStats(),
    val monthlyStats: CompletionStats = CompletionStats(),
    val allTimeStats: CompletionStats = CompletionStats(),
    val weeklyBreakdown: List<DailyPerformancePoint> = emptyList(),
    val trendLast14Days: List<DailyPerformancePoint> = emptyList(),
    val monthlyTrendWeeks: List<DailyPerformancePoint> = emptyList(),
    val categoryDistribution: List<CategoryStats> = emptyList(),
    val currentStreakDays: Int = 0,
    val bestDayLabel: String? = null
)
