package com.example.domain.model

import com.example.util.DateTimeUtil.plusDays
import com.example.util.LocalDay

enum class HabitCategory(val label: String) {
    HEALTH("Health"),
    STUDY("Study"),
    WORK("Work"),
    PERSONAL("Personal"),
    MINDFULNESS("Mindfulness"),
    OTHER("Other");

    companion object {
        fun fromTaskCategory(category: TaskCategory): HabitCategory = when (category) {
            TaskCategory.HEALTH -> HEALTH
            TaskCategory.STUDY -> STUDY
            TaskCategory.WORK -> WORK
            TaskCategory.PERSONAL -> PERSONAL
            TaskCategory.ERRANDS -> OTHER
            TaskCategory.OTHER -> OTHER
        }
    }
}

enum class HabitLogStatus {
    COMPLETED,
    SKIPPED
}

enum class HabitFilter(val label: String) {
    ALL("All"),
    TODO("To Do"),
    DONE("Done"),
    SKIPPED("Rest")
}

data class Habit(
    val id: String,
    val title: String,
    val notes: String = "",
    val category: HabitCategory = HabitCategory.HEALTH,
    val targetCount: Int = 1,
    val unitLabel: String = "",
    val reminderEnabled: Boolean = false,
    val reminderMinute: Int? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val userId: String = "local_user",
    val syncState: SyncState = SyncState.LOCAL_ONLY,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isMeasurable: Boolean get() = targetCount > 1

    fun formattedTarget(currentCount: Int): String {
        val unit = unitLabel.trim()
        return if (unit.isNotEmpty()) "$currentCount / $targetCount $unit"
        else "$currentCount / $targetCount"
    }
}

data class HabitLog(
    val habitId: String,
    val dateIso: String,
    val completedCount: Int = 0,
    val status: HabitLogStatus = HabitLogStatus.COMPLETED,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class HabitDayState {
    EMPTY,
    PARTIAL,
    COMPLETED,
    SKIPPED
}

data class HabitDayCell(
    val day: LocalDay,
    val dateIso: String,
    val count: Int,
    val targetCount: Int,
    val state: HabitDayState,
    val isToday: Boolean
)

data class HabitWithStats(
    val habit: Habit,
    val todayLog: HabitLog?,
    val todayCount: Int,
    val todayState: HabitDayState,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletedDays: Int,
    val totalSkippedDays: Int,
    val completionRate30d: Float,
    val last7Days: List<HabitDayCell>,
    val last30Days: List<HabitDayCell>
) {
    val isDoneToday: Boolean get() = todayState == HabitDayState.COMPLETED
    val isSkippedToday: Boolean get() = todayState == HabitDayState.SKIPPED
    val todayProgressRatio: Float
        get() = if (habit.targetCount <= 0) 0f else (todayCount.toFloat() / habit.targetCount.toFloat()).coerceIn(0f, 1f)
}

data class OverallHabitDayCell(
    val day: LocalDay,
    val dateIso: String,
    val completedCount: Int,
    val skippedCount: Int,
    val activeTotal: Int,
    val intensity: Float, // 0f..1f
    val isToday: Boolean
)

data class OverallHabitSummary(
    val totalActive: Int = 0,
    val completedToday: Int = 0,
    val skippedToday: Int = 0,
    val currentDailyStreak: Int = 0,
    val bestDailyStreak: Int = 0,
    val completionPercentToday: Float = 0f,
    val heatmap30Days: List<OverallHabitDayCell> = emptyList()
)

object HabitStreakEngine {

    fun buildHabitWithStats(
        habit: Habit,
        logsForHabit: List<HabitLog>,
        today: LocalDay
    ): HabitWithStats {
        val logMap = logsForHabit.associateBy { it.dateIso }
        val todayIso = today.toIsoString()
        val todayLog = logMap[todayIso]
        val todayState = resolveDayState(habit, todayLog)
        val todayCount = when (todayLog?.status) {
            HabitLogStatus.COMPLETED -> habit.targetCount.coerceAtLeast(todayLog.completedCount)
            HabitLogStatus.SKIPPED -> 0
            null -> (todayLog?.completedCount ?: 0)
        }

        val last30 = (29 downTo 0).map { offset ->
            val day = today.plusDays(-offset)
            val iso = day.toIsoString()
            val log = logMap[iso]
            HabitDayCell(
                day = day,
                dateIso = iso,
                count = log?.completedCount ?: 0,
                targetCount = habit.targetCount,
                state = resolveDayState(habit, log),
                isToday = offset == 0
            )
        }
        val last7 = last30.takeLast(7)

        val currentStreak = computeCurrentStreak(habit, logMap, today)
        val bestStreak = computeBestStreak(habit, logMap, today)
        val totalCompleted = logsForHabit.count { it.status == HabitLogStatus.COMPLETED && it.completedCount >= habit.targetCount }
        val totalSkipped = logsForHabit.count { it.status == HabitLogStatus.SKIPPED }

        val skippedIn30 = last30.count { it.state == HabitDayState.SKIPPED }
        val completedIn30 = last30.count { it.state == HabitDayState.COMPLETED }
        val denom = (30 - skippedIn30).coerceAtLeast(1)
        val rate30 = (completedIn30.toFloat() / denom.toFloat()) * 100f

        return HabitWithStats(
            habit = habit,
            todayLog = todayLog,
            todayCount = todayCount,
            todayState = todayState,
            currentStreak = currentStreak,
            bestStreak = maxOf(bestStreak, currentStreak),
            totalCompletedDays = totalCompleted,
            totalSkippedDays = totalSkipped,
            completionRate30d = rate30.coerceIn(0f, 100f),
            last7Days = last7,
            last30Days = last30
        )
    }

    fun buildOverallSummary(
        habitsWithStats: List<HabitWithStats>,
        allLogs: List<HabitLog>,
        today: LocalDay
    ): OverallHabitSummary {
        val active = habitsWithStats.filter { !it.habit.isArchived }
        if (active.isEmpty()) {
            val emptyGrid = (29 downTo 0).map { offset ->
                val day = today.plusDays(-offset)
                OverallHabitDayCell(
                    day = day,
                    dateIso = day.toIsoString(),
                    completedCount = 0,
                    skippedCount = 0,
                    activeTotal = 0,
                    intensity = 0f,
                    isToday = offset == 0
                )
            }
            return OverallHabitSummary(heatmap30Days = emptyGrid)
        }

        val activeIds = active.map { it.habit.id }.toSet()
        val activeById = active.associateBy { it.habit.id }
        val logsByDate = allLogs
            .filter { it.habitId in activeIds }
            .groupBy { it.dateIso }

        val completedToday = active.count { it.isDoneToday }
        val skippedToday = active.count { it.isSkippedToday }
        val dueToday = (active.size - skippedToday).coerceAtLeast(0)
        val pctToday = if (dueToday == 0) {
            if (completedToday > 0 || skippedToday > 0) 100f else 0f
        } else {
            (completedToday.toFloat() / dueToday.toFloat() * 100f).coerceIn(0f, 100f)
        }

        val heatmap30 = (29 downTo 0).map { offset ->
            val day = today.plusDays(-offset)
            val iso = day.toIsoString()
            val dayLogs = logsByDate[iso].orEmpty()
            var done = 0
            var skip = 0
            dayLogs.forEach { log ->
                val h = activeById[log.habitId]?.habit ?: return@forEach
                when (resolveDayState(h, log)) {
                    HabitDayState.COMPLETED -> done++
                    HabitDayState.SKIPPED -> skip++
                    else -> {}
                }
            }
            val effTotal = (active.size - skip).coerceAtLeast(1)
            val intensity = if (done == 0 && skip == 0) 0f
            else (done.toFloat() / effTotal.toFloat()).coerceIn(0f, 1f)
            OverallHabitDayCell(
                day = day,
                dateIso = iso,
                completedCount = done,
                skippedCount = skip,
                activeTotal = active.size,
                intensity = intensity,
                isToday = offset == 0
            )
        }

        // Compute daily streak where every active habit is COMPLETED or SKIPPED (with >= 1 COMPLETED)
        var currentDaily = 0
        val todayComplete = isPerfectDay(active.size, logsByDate[today.toIsoString()].orEmpty(), activeById)
        val startOffset = when {
            todayComplete == PerfectDayStatus.PERFECT -> 0
            todayComplete == PerfectDayStatus.ALL_SKIPPED -> 1
            else -> 1
        }
        var cursor = today.plusDays(-startOffset)
        var guard = 0
        while (guard < 400) {
            val status = isPerfectDay(active.size, logsByDate[cursor.toIsoString()].orEmpty(), activeById)
            when (status) {
                PerfectDayStatus.PERFECT -> currentDaily++
                PerfectDayStatus.ALL_SKIPPED -> {} // Rest day bridges without resetting
                PerfectDayStatus.INCOMPLETE -> break
            }
            cursor = cursor.plusDays(-1)
            guard++
        }

        // Best daily streak across known log dates
        val earliestIso = logsByDate.keys.minOrNull()
        val earliestDay = earliestIso?.let { LocalDay.fromIsoString(it) } ?: today
        var bestDaily = currentDaily
        var run = 0
        var scan = earliestDay
        var scanGuard = 0
        while (scan <= today && scanGuard < 1000) {
            when (isPerfectDay(active.size, logsByDate[scan.toIsoString()].orEmpty(), activeById)) {
                PerfectDayStatus.PERFECT -> {
                    run++
                    if (run > bestDaily) bestDaily = run
                }
                PerfectDayStatus.ALL_SKIPPED -> {}
                PerfectDayStatus.INCOMPLETE -> run = 0
            }
            scan = scan.plusDays(1)
            scanGuard++
        }

        return OverallHabitSummary(
            totalActive = active.size,
            completedToday = completedToday,
            skippedToday = skippedToday,
            currentDailyStreak = currentDaily,
            bestDailyStreak = bestDaily,
            completionPercentToday = pctToday,
            heatmap30Days = heatmap30
        )
    }

    private enum class PerfectDayStatus { PERFECT, ALL_SKIPPED, INCOMPLETE }

    private fun isPerfectDay(
        activeCount: Int,
        dayLogs: List<HabitLog>,
        activeById: Map<String, HabitWithStats>
    ): PerfectDayStatus {
        if (activeCount <= 0 || dayLogs.isEmpty()) return PerfectDayStatus.INCOMPLETE
        var done = 0
        var skipped = 0
        dayLogs.forEach { log ->
            val habit = activeById[log.habitId]?.habit ?: return@forEach
            when (resolveDayState(habit, log)) {
                HabitDayState.COMPLETED -> done++
                HabitDayState.SKIPPED -> skipped++
                else -> {}
            }
        }
        return when {
            done + skipped >= activeCount && done > 0 -> PerfectDayStatus.PERFECT
            skipped >= activeCount -> PerfectDayStatus.ALL_SKIPPED
            else -> PerfectDayStatus.INCOMPLETE
        }
    }

    fun resolveDayState(habit: Habit, log: HabitLog?): HabitDayState {
        if (log == null) return HabitDayState.EMPTY
        return when (log.status) {
            HabitLogStatus.SKIPPED -> HabitDayState.SKIPPED
            HabitLogStatus.COMPLETED -> when {
                log.completedCount >= habit.targetCount -> HabitDayState.COMPLETED
                log.completedCount > 0 -> HabitDayState.PARTIAL
                else -> HabitDayState.EMPTY
            }
        }
    }

    private fun computeCurrentStreak(
        habit: Habit,
        logMap: Map<String, HabitLog>,
        today: LocalDay
    ): Int {
        var streak = 0
        val todayState = resolveDayState(habit, logMap[today.toIsoString()])
        var cursor = if (todayState == HabitDayState.COMPLETED) today else today.plusDays(-1)
        var guard = 0
        while (guard < 400) {
            when (resolveDayState(habit, logMap[cursor.toIsoString()])) {
                HabitDayState.COMPLETED -> streak++
                HabitDayState.SKIPPED -> {} // Rest day bridges without resetting
                HabitDayState.PARTIAL, HabitDayState.EMPTY -> break
            }
            cursor = cursor.plusDays(-1)
            guard++
        }
        return streak
    }

    private fun computeBestStreak(
        habit: Habit,
        logMap: Map<String, HabitLog>,
        today: LocalDay
    ): Int {
        val sortedDates = logMap.keys.mapNotNull { LocalDay.fromIsoString(it) }.sorted()
        if (sortedDates.isEmpty()) return 0
        var best = 0
        var run = 0
        var scan = sortedDates.first()
        var guard = 0
        while (scan <= today && guard < 1500) {
            when (resolveDayState(habit, logMap[scan.toIsoString()])) {
                HabitDayState.COMPLETED -> {
                    run++
                    if (run > best) best = run
                }
                HabitDayState.SKIPPED -> {}
                HabitDayState.PARTIAL, HabitDayState.EMPTY -> run = 0
            }
            scan = scan.plusDays(1)
            guard++
        }
        return best
    }
}
