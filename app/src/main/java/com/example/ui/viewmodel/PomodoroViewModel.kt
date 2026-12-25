package com.example.ui.viewmodel

import android.content.Context
import android.media.RingtoneManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesRepository
import com.example.domain.model.FocusSessionRecord
import com.example.domain.model.PomodoroPhase
import com.example.domain.model.PomodoroSettings
import com.example.domain.model.PomodoroUiState
import com.example.reminders.NotificationHelper
import com.example.util.DateTimeUtil
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.ceil

class PomodoroViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(PomodoroUiState())
    val uiState: StateFlow<PomodoroUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var tickerJob: Job? = null
    private var endElapsedMillis: Long = 0L

    init {
        viewModelScope.launch {
            preferencesRepository.pomodoroSettingsFlow.collect { settings ->
                _uiState.update { current ->
                    val shouldResetDuration = !current.isRunning && !current.hasStarted
                    val nextTotal = if (shouldResetDuration) {
                        settings.durationSecondsFor(current.phase)
                    } else {
                        current.totalSeconds
                    }
                    val nextRemaining = if (shouldResetDuration) nextTotal else current.remainingSeconds
                    current.copy(
                        settings = settings,
                        totalSeconds = nextTotal,
                        remainingSeconds = nextRemaining
                    )
                }
            }
        }

        viewModelScope.launch {
            preferencesRepository.focusHistoryFlow.collect { history ->
                val todayIso = DateTimeUtil.today().toIsoString()
                val focusHistory = history.filter { it.phase == PomodoroPhase.FOCUS }
                val todayFocus = focusHistory.filter { it.dateIso == todayIso }
                _uiState.update { current ->
                    current.copy(
                        todaySessions = todayFocus.size,
                        todayFocusMinutes = todayFocus.sumOf { it.durationMinutes },
                        totalFocusSessions = focusHistory.size,
                        recentHistory = history.take(10)
                    )
                }
            }
        }
    }

    fun selectPhase(phase: PomodoroPhase) {
        stopTicker()
        _uiState.update { current ->
            val duration = current.settings.durationSecondsFor(phase)
            current.copy(
                phase = phase,
                totalSeconds = duration,
                remainingSeconds = duration,
                isRunning = false,
                hasStarted = false
            )
        }
    }

    fun toggleStartPause() {
        val current = _uiState.value
        if (current.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        val current = _uiState.value
        if (current.isRunning) return
        val remaining = if (current.remainingSeconds > 0) {
            current.remainingSeconds
        } else {
            current.settings.durationSecondsFor(current.phase)
        }
        endElapsedMillis = SystemClock.elapsedRealtime() + remaining * 1000L
        _uiState.update {
            it.copy(
                remainingSeconds = remaining,
                isRunning = true,
                hasStarted = true
            )
        }
        startTicker()
    }

    fun pause() {
        if (!_uiState.value.isRunning) return
        val leftMs = (endElapsedMillis - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        val leftSecs = ceil(leftMs / 1000.0).toInt()
        stopTicker()
        _uiState.update {
            it.copy(
                remainingSeconds = leftSecs,
                isRunning = false
            )
        }
    }

    fun reset() {
        stopTicker()
        _uiState.update { current ->
            val duration = current.settings.durationSecondsFor(current.phase)
            current.copy(
                totalSeconds = duration,
                remainingSeconds = duration,
                isRunning = false,
                hasStarted = false
            )
        }
    }

    fun addFiveMinutes() {
        val extraSeconds = 5 * 60
        if (_uiState.value.isRunning) {
            endElapsedMillis += extraSeconds * 1000L
        }
        _uiState.update { current ->
            current.copy(
                totalSeconds = current.totalSeconds + extraSeconds,
                remainingSeconds = current.remainingSeconds + extraSeconds
            )
        }
        _events.tryEmit("Added 5 minutes")
    }

    fun skipPhase() {
        stopTicker()
        advanceToNextPhase(completedNaturally = false)
    }

    fun linkTask(taskId: String?, taskTitle: String?) {
        _uiState.update {
            it.copy(
                linkedTaskId = taskId,
                linkedTaskTitle = taskTitle
            )
        }
    }

    fun saveSettings(newSettings: PomodoroSettings) {
        viewModelScope.launch {
            preferencesRepository.savePomodoroSettings(newSettings)
            _uiState.update { current ->
                if (!current.isRunning && !current.hasStarted) {
                    val d = newSettings.durationSecondsFor(current.phase)
                    current.copy(
                        settings = newSettings,
                        totalSeconds = d,
                        remainingSeconds = d
                    )
                } else {
                    current.copy(settings = newSettings)
                }
            }
            _events.emit("Focus intervals updated")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            preferencesRepository.clearFocusHistory()
            _events.emit("Focus history cleared")
        }
    }

    private fun startTicker() {
        stopTicker()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val leftMs = endElapsedMillis - SystemClock.elapsedRealtime()
                if (leftMs <= 0L) {
                    _uiState.update { it.copy(remainingSeconds = 0, isRunning = false) }
                    onPhaseCompleted()
                    break
                } else {
                    val leftSecs = ceil(leftMs / 1000.0).toInt()
                    if (leftSecs != _uiState.value.remainingSeconds) {
                        _uiState.update { it.copy(remainingSeconds = leftSecs) }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun onPhaseCompleted() {
        val finished = _uiState.value
        val settings = finished.settings
        val durationMin = (finished.totalSeconds / 60).coerceAtLeast(1)

        // Play alert cues
        playCompletionCue(settings.soundEnabled, settings.vibrateEnabled)

        val record = FocusSessionRecord(
            id = UUID.randomUUID().toString(),
            dateIso = DateTimeUtil.today().toIsoString(),
            phase = finished.phase,
            durationMinutes = durationMin,
            completedAtMillis = System.currentTimeMillis(),
            taskTitle = if (finished.phase == PomodoroPhase.FOCUS) finished.linkedTaskTitle else null
        )
        viewModelScope.launch {
            preferencesRepository.appendFocusSession(record)
        }

        val notifTitle = when (finished.phase) {
            PomodoroPhase.FOCUS -> "Focus session complete"
            PomodoroPhase.SHORT_BREAK -> "Short break is over"
            PomodoroPhase.LONG_BREAK -> "Long break is over"
        }
        val notifBody = when (finished.phase) {
            PomodoroPhase.FOCUS -> finished.linkedTaskTitle?.let {
                "Finished $durationMin min on \"$it\". Time for a break."
            } ?: "Finished $durationMin min of focused work. Time for a break."
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> "Ready to start your next focus session."
        }
        notificationHelper.showPomodoroComplete(
            title = notifTitle,
            body = notifBody,
            soundEnabled = settings.soundEnabled,
            vibrateEnabled = settings.vibrateEnabled
        )
        _events.tryEmit(notifTitle)

        advanceToNextPhase(completedNaturally = true)
    }

    private fun advanceToNextPhase(completedNaturally: Boolean) {
        val current = _uiState.value
        val settings = current.settings
        val targetCycle = settings.sessionsBeforeLongBreak.coerceAtLeast(2)

        val nextPhase: PomodoroPhase
        val nextCompletedInCycle: Int
        when (current.phase) {
            PomodoroPhase.FOCUS -> {
                val incremented = if (completedNaturally) {
                    current.completedFocusInCycle + 1
                } else {
                    current.completedFocusInCycle
                }
                if (completedNaturally && incremented >= targetCycle) {
                    nextPhase = PomodoroPhase.LONG_BREAK
                    nextCompletedInCycle = targetCycle
                } else {
                    nextPhase = PomodoroPhase.SHORT_BREAK
                    nextCompletedInCycle = incremented
                }
            }
            PomodoroPhase.SHORT_BREAK -> {
                nextPhase = PomodoroPhase.FOCUS
                nextCompletedInCycle = current.completedFocusInCycle
            }
            PomodoroPhase.LONG_BREAK -> {
                nextPhase = PomodoroPhase.FOCUS
                nextCompletedInCycle = 0
            }
        }

        val nextDuration = settings.durationSecondsFor(nextPhase)
        _uiState.update {
            it.copy(
                phase = nextPhase,
                totalSeconds = nextDuration,
                remainingSeconds = nextDuration,
                completedFocusInCycle = nextCompletedInCycle,
                isRunning = false,
                hasStarted = false
            )
        }

        val shouldAutoStart = completedNaturally && when (nextPhase) {
            PomodoroPhase.FOCUS -> settings.autoStartFocus
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> settings.autoStartBreaks
        }
        if (shouldAutoStart) {
            start()
        }
    }

    private fun playCompletionCue(soundEnabled: Boolean, vibrateEnabled: Boolean) {
        if (soundEnabled) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(appContext, uri)?.play()
            }
        }
        if (vibrateEnabled) {
            runCatching {
                val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 260, 120, 260), -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 260, 120, 260), -1)
                }
            }
        }
    }

    override fun onCleared() {
        stopTicker()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val preferencesRepository: UserPreferencesRepository,
        private val notificationHelper: NotificationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PomodoroViewModel(
                appContext = context.applicationContext,
                preferencesRepository = preferencesRepository,
                notificationHelper = notificationHelper
            ) as T
        }
    }
}
