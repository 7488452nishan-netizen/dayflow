package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PomodoroPhase(val label: String, val shortLabel: String, val subtitle: String) {
    FOCUS("Focus", "Focus", "Stay with one task"),
    SHORT_BREAK("Short Break", "Short", "Rest your eyes and stretch"),
    LONG_BREAK("Long Break", "Long", "Step away and recharge")
}

data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsBeforeLongBreak: Int = 4,
    val dailyGoalSessions: Int = 4,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val keepScreenOn: Boolean = true
) {
    fun durationSecondsFor(phase: PomodoroPhase): Int = when (phase) {
        PomodoroPhase.FOCUS -> focusMinutes.coerceIn(1, 180) * 60
        PomodoroPhase.SHORT_BREAK -> shortBreakMinutes.coerceIn(1, 60) * 60
        PomodoroPhase.LONG_BREAK -> longBreakMinutes.coerceIn(1, 90) * 60
    }
}

data class FocusSessionRecord(
    val id: String,
    val dateIso: String,
    val phase: PomodoroPhase,
    val durationMinutes: Int,
    val completedAtMillis: Long,
    val taskTitle: String? = null
) {
    fun formattedTime(): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(completedAtMillis))
}

data class PomodoroUiState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val completedFocusInCycle: Int = 0,
    val linkedTaskId: String? = null,
    val linkedTaskTitle: String? = null,
    val settings: PomodoroSettings = PomodoroSettings(),
    val todaySessions: Int = 0,
    val todayFocusMinutes: Int = 0,
    val totalFocusSessions: Int = 0,
    val recentHistory: List<FocusSessionRecord> = emptyList()
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)

    val isSessionActive: Boolean
        get() = isRunning || (hasStarted && remainingSeconds in 1 until totalSeconds)

    val formattedTime: String
        get() {
            val clamped = remainingSeconds.coerceAtLeast(0)
            val mins = clamped / 60
            val secs = clamped % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }

    val dailyGoalProgress: Float
        get() {
            val goal = settings.dailyGoalSessions.coerceAtLeast(1)
            return (todaySessions.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        }
}

object FocusHistoryCodec {
    private const val MAX_RECORDS = 150

    fun encode(records: List<FocusSessionRecord>): String {
        val arr = JSONArray()
        records.take(MAX_RECORDS).forEach { rec ->
            val obj = JSONObject().apply {
                put("id", rec.id)
                put("dateIso", rec.dateIso)
                put("phase", rec.phase.name)
                put("durationMinutes", rec.durationMinutes)
                put("completedAtMillis", rec.completedAtMillis)
                if (!rec.taskTitle.isNullOrBlank()) {
                    put("taskTitle", rec.taskTitle)
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<FocusSessionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val phaseName = obj.optString("phase", PomodoroPhase.FOCUS.name)
                    val phase = runCatching { PomodoroPhase.valueOf(phaseName) }.getOrDefault(PomodoroPhase.FOCUS)
                    add(
                        FocusSessionRecord(
                            id = obj.optString("id", "focus_$i"),
                            dateIso = obj.optString("dateIso", ""),
                            phase = phase,
                            durationMinutes = obj.optInt("durationMinutes", 25).coerceAtLeast(1),
                            completedAtMillis = obj.optLong("completedAtMillis", 0L),
                            taskTitle = obj.optString("taskTitle").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }.sortedByDescending { it.completedAtMillis }
        }.getOrDefault(emptyList())
    }
}
