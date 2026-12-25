package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.FixedActivityRepository
import com.example.data.repository.HabitRepository
import com.example.domain.model.FixedActivity
import com.example.domain.model.Habit
import com.example.domain.model.HabitDayState
import com.example.domain.model.HabitFilter
import com.example.domain.model.HabitStreakEngine
import com.example.domain.model.HabitWithStats
import com.example.domain.model.OverallHabitSummary
import com.example.reminders.HabitReminderScheduler
import com.example.util.DateTimeUtil
import com.example.util.LocalDay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HabitsUiState(
    val habitsWithStats: List<HabitWithStats> = emptyList(),
    val filteredHabits: List<HabitWithStats> = emptyList(),
    val overallSummary: OverallHabitSummary = OverallHabitSummary(),
    val importableRoutines: List<FixedActivity> = emptyList(),
    val selectedFilter: HabitFilter = HabitFilter.ALL,
    val today: LocalDay = DateTimeUtil.today(),
    val isLoading: Boolean = true
)

class HabitsViewModel(
    private val habitRepository: HabitRepository,
    private val fixedActivityRepository: FixedActivityRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val habitReminderScheduler: HabitReminderScheduler
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(HabitFilter.ALL)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val uiState: StateFlow<HabitsUiState> = combine(
        habitRepository.allHabitsFlow,
        habitRepository.allLogsFlow,
        fixedActivityRepository.allFixedActivities,
        _selectedFilter
    ) { habits, logs, fixedActivities, filter ->
        val today = DateTimeUtil.today()
        val activeHabits = habits.filter { !it.isArchived }
        val logsByHabit = logs.groupBy { it.habitId }
        val statsList = activeHabits.map { habit ->
            HabitStreakEngine.buildHabitWithStats(
                habit = habit,
                logsForHabit = logsByHabit[habit.id].orEmpty(),
                today = today
            )
        }
        val filtered = when (filter) {
            HabitFilter.ALL -> statsList
            HabitFilter.TODO -> statsList.filter {
                it.todayState == HabitDayState.EMPTY || it.todayState == HabitDayState.PARTIAL
            }
            HabitFilter.DONE -> statsList.filter { it.todayState == HabitDayState.COMPLETED }
            HabitFilter.SKIPPED -> statsList.filter { it.todayState == HabitDayState.SKIPPED }
        }
        val summary = HabitStreakEngine.buildOverallSummary(statsList, logs, today)
        val existingTitles = activeHabits.map { it.title.trim().lowercase() }.toSet()
        val importable = fixedActivities
            .filter { it.isEnabled && it.title.trim().isNotEmpty() && it.title.trim().lowercase() !in existingTitles }
            .distinctBy { it.title.trim().lowercase() }

        HabitsUiState(
            habitsWithStats = statsList,
            filteredHabits = filtered,
            overallSummary = summary,
            importableRoutines = importable,
            selectedFilter = filter,
            today = today,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HabitsUiState()
    )

    fun setFilter(filter: HabitFilter) {
        _selectedFilter.value = filter
    }

    fun saveHabit(habit: Habit) {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val cleaned = habit.copy(
                title = habit.title.trim(),
                notes = habit.notes.trim(),
                unitLabel = habit.unitLabel.trim(),
                targetCount = habit.targetCount.coerceIn(1, 999),
                updatedAtMillis = System.currentTimeMillis()
            )
            habitRepository.upsertHabit(cleaned)
            habitReminderScheduler.scheduleHabitReminder(cleaned, prefs.notificationsEnabled)
            _snackbarMessages.emit("Saved \"${cleaned.title}\"")
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            habitReminderScheduler.cancelHabitReminder(habit.id)
            habitRepository.deleteHabit(habit.id)
            _snackbarMessages.emit("Deleted \"${habit.title}\"")
        }
    }

    fun toggleToday(habit: Habit) {
        viewModelScope.launch {
            val todayIso = DateTimeUtil.today().toIsoString()
            habitRepository.toggleHabitForDate(habit, todayIso)
        }
    }

    fun incrementToday(habit: Habit, delta: Int) {
        viewModelScope.launch {
            val todayIso = DateTimeUtil.today().toIsoString()
            habitRepository.incrementHabitForDate(habit, todayIso, delta)
        }
    }

    fun toggleSkipToday(habit: Habit) {
        viewModelScope.launch {
            val todayIso = DateTimeUtil.today().toIsoString()
            habitRepository.toggleSkipForDate(habit.id, todayIso)
        }
    }

    fun cyclePastDay(habit: Habit, dateIso: String) {
        viewModelScope.launch {
            habitRepository.cyclePastDayState(habit, dateIso)
        }
    }

    fun importRoutines(activities: List<FixedActivity>) {
        if (activities.isEmpty()) return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val addedCount = habitRepository.importFromFixedActivities(activities)
            if (addedCount > 0) {
                val all = habitRepository.getAllHabitsOneShot()
                all.filter { it.reminderEnabled && it.reminderMinute != null && !it.isArchived }
                    .forEach { habitReminderScheduler.scheduleHabitReminder(it, prefs.notificationsEnabled) }
                _snackbarMessages.emit("Imported $addedCount routine${if (addedCount == 1) "" else "s"} as habits")
            } else {
                _snackbarMessages.emit("All selected routines are already in your habits")
            }
        }
    }

    class Factory(
        private val habitRepository: HabitRepository,
        private val fixedActivityRepository: FixedActivityRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val habitReminderScheduler: HabitReminderScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HabitsViewModel(
                habitRepository = habitRepository,
                fixedActivityRepository = fixedActivityRepository,
                preferencesRepository = preferencesRepository,
                habitReminderScheduler = habitReminderScheduler
            ) as T
        }
    }
}
