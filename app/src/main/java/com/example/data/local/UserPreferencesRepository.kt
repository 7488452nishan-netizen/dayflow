package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.FocusHistoryCodec
import com.example.domain.model.FocusSessionRecord
import com.example.domain.model.PomodoroSettings
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dayflow_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
        val WEEK_STARTS_MONDAY = booleanPreferencesKey("week_starts_monday")
        val AUTO_MARK_MISSED = booleanPreferencesKey("auto_mark_missed")
        val AUTO_ADD_FIXED_ACTIVITIES = booleanPreferencesKey("auto_add_fixed_activities")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val MONTHLY_BUDGET_CENTS = longPreferencesKey("monthly_budget_cents")
        val MONTHLY_SAVINGS_GOAL_CENTS = longPreferencesKey("monthly_savings_goal_cents")
        val POMO_FOCUS_MINUTES = intPreferencesKey("pomo_focus_minutes")
        val POMO_SHORT_BREAK_MINUTES = intPreferencesKey("pomo_short_break_minutes")
        val POMO_LONG_BREAK_MINUTES = intPreferencesKey("pomo_long_break_minutes")
        val POMO_SESSIONS_BEFORE_LONG = intPreferencesKey("pomo_sessions_before_long")
        val POMO_DAILY_GOAL = intPreferencesKey("pomo_daily_goal")
        val POMO_AUTO_START_BREAKS = booleanPreferencesKey("pomo_auto_start_breaks")
        val POMO_AUTO_START_FOCUS = booleanPreferencesKey("pomo_auto_start_focus")
        val POMO_SOUND_ENABLED = booleanPreferencesKey("pomo_sound_enabled")
        val POMO_VIBRATE_ENABLED = booleanPreferencesKey("pomo_vibrate_enabled")
        val POMO_KEEP_SCREEN_ON = booleanPreferencesKey("pomo_keep_screen_on")
        val POMO_HISTORY_JSON = stringPreferencesKey("pomo_history_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { name ->
            runCatching { ThemePreference.valueOf(name) }.getOrNull()
        } ?: ThemePreference.DARK

        UserPreferences(
            themePreference = theme,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultReminderMinutesBefore = prefs[Keys.DEFAULT_REMINDER_MINUTES] ?: 10,
            weekStartsOnMonday = prefs[Keys.WEEK_STARTS_MONDAY] ?: true,
            autoMarkMissedEnabled = prefs[Keys.AUTO_MARK_MISSED] ?: true,
            autoAddFixedActivitiesEnabled = prefs[Keys.AUTO_ADD_FIXED_ACTIVITIES] ?: true,
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "$",
            monthlyBudgetCents = prefs[Keys.MONTHLY_BUDGET_CENTS] ?: 0L,
            monthlySavingsGoalCents = prefs[Keys.MONTHLY_SAVINGS_GOAL_CENTS] ?: 0L
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMINDER_MINUTES] = minutes }
    }

    suspend fun setWeekStartsOnMonday(startsOnMonday: Boolean) {
        context.dataStore.edit { it[Keys.WEEK_STARTS_MONDAY] = startsOnMonday }
    }

    suspend fun setAutoMarkMissed(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_MARK_MISSED] = enabled }
    }

    suspend fun setAutoAddFixedActivitiesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ADD_FIXED_ACTIVITIES] = enabled }
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.dataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setMonthlyBudgetCents(budgetCents: Long) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET_CENTS] = budgetCents.coerceAtLeast(0L) }
    }

    suspend fun setMonthlySavingsGoalCents(goalCents: Long) {
        context.dataStore.edit { it[Keys.MONTHLY_SAVINGS_GOAL_CENTS] = goalCents.coerceAtLeast(0L) }
    }

    val pomodoroSettingsFlow: Flow<PomodoroSettings> = context.dataStore.data.map { prefs ->
        PomodoroSettings(
            focusMinutes = (prefs[Keys.POMO_FOCUS_MINUTES] ?: 25).coerceIn(1, 180),
            shortBreakMinutes = (prefs[Keys.POMO_SHORT_BREAK_MINUTES] ?: 5).coerceIn(1, 60),
            longBreakMinutes = (prefs[Keys.POMO_LONG_BREAK_MINUTES] ?: 15).coerceIn(1, 90),
            sessionsBeforeLongBreak = (prefs[Keys.POMO_SESSIONS_BEFORE_LONG] ?: 4).coerceIn(2, 8),
            dailyGoalSessions = (prefs[Keys.POMO_DAILY_GOAL] ?: 4).coerceIn(1, 12),
            autoStartBreaks = prefs[Keys.POMO_AUTO_START_BREAKS] ?: false,
            autoStartFocus = prefs[Keys.POMO_AUTO_START_FOCUS] ?: false,
            soundEnabled = prefs[Keys.POMO_SOUND_ENABLED] ?: true,
            vibrateEnabled = prefs[Keys.POMO_VIBRATE_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.POMO_KEEP_SCREEN_ON] ?: true
        )
    }

    val focusHistoryFlow: Flow<List<FocusSessionRecord>> = context.dataStore.data.map { prefs ->
        FocusHistoryCodec.decode(prefs[Keys.POMO_HISTORY_JSON])
    }

    suspend fun savePomodoroSettings(settings: PomodoroSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.POMO_FOCUS_MINUTES] = settings.focusMinutes.coerceIn(1, 180)
            prefs[Keys.POMO_SHORT_BREAK_MINUTES] = settings.shortBreakMinutes.coerceIn(1, 60)
            prefs[Keys.POMO_LONG_BREAK_MINUTES] = settings.longBreakMinutes.coerceIn(1, 90)
            prefs[Keys.POMO_SESSIONS_BEFORE_LONG] = settings.sessionsBeforeLongBreak.coerceIn(2, 8)
            prefs[Keys.POMO_DAILY_GOAL] = settings.dailyGoalSessions.coerceIn(1, 12)
            prefs[Keys.POMO_AUTO_START_BREAKS] = settings.autoStartBreaks
            prefs[Keys.POMO_AUTO_START_FOCUS] = settings.autoStartFocus
            prefs[Keys.POMO_SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.POMO_VIBRATE_ENABLED] = settings.vibrateEnabled
            prefs[Keys.POMO_KEEP_SCREEN_ON] = settings.keepScreenOn
        }
    }

    suspend fun appendFocusSession(record: FocusSessionRecord) {
        context.dataStore.edit { prefs ->
            val current = FocusHistoryCodec.decode(prefs[Keys.POMO_HISTORY_JSON])
            val updated = listOf(record) + current
            prefs[Keys.POMO_HISTORY_JSON] = FocusHistoryCodec.encode(updated)
        }
    }

    suspend fun clearFocusHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.POMO_HISTORY_JSON)
        }
    }
}
