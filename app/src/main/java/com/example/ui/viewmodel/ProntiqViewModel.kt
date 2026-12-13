package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ProntiqRepository
import com.example.data.local.FocusTimerStore
import com.example.data.local.PersistedFocusTimer
import com.example.data.local.PersistedPhoneFreeTimer
import com.example.data.model.FocusActivityType
import com.example.data.model.FocusLevel
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitLog
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeEntryType
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.ui.components.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FocusTimerUiState(
    val isActive: Boolean = false,
    val isRunning: Boolean = false,
    val isBreak: Boolean = false,
    val level: FocusLevel = FocusLevel.BEGINNER,
    val activityType: FocusActivityType = FocusActivityType.STUDY,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val endTimeEpochMs: Long = 0L
)

data class PhoneFreeUiState(
    val isRunning: Boolean = false,
    val totalMinutes: Int = 30,
    val remainingSeconds: Int = 30 * 60,
    val endTimeEpochMs: Long = 0L
)

data class ProntiqDataState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: UserProfile = UserProfile(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val routines: List<RoutineItem> = emptyList(),
    val focusSessions: List<FocusSession> = emptyList(),
    val sleepLogs: List<SleepLog> = emptyList(),
    val screenTimeLogs: List<ScreenTimeLog> = emptyList()
)

class ProntiqViewModel(
    private val uid: String,
    private val defaultDisplayName: String,
    private val repository: ProntiqRepository,
    private val timerStore: FocusTimerStore
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerUiState())
    val focusTimer: StateFlow<FocusTimerUiState> = _focusTimer.asStateFlow()

    private val _phoneFreeTimer = MutableStateFlow(PhoneFreeUiState())
    val phoneFreeTimer: StateFlow<PhoneFreeUiState> = _phoneFreeTimer.asStateFlow()

    private var focusTickerJob: Job? = null
    private var phoneFreeTickerJob: Job? = null

    private fun <T> safeFlow(flow: kotlinx.coroutines.flow.Flow<T>, fallback: T) =
        flow.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(fallback)
        }

    val dataState: StateFlow<ProntiqDataState> = combine(
        safeFlow(repository.observeProfile(uid), null),
        safeFlow(repository.observeHabits(uid), emptyList()),
        safeFlow(repository.observeHabitLogs(uid), emptyList()),
        safeFlow(repository.observeRoutines(uid), emptyList()),
        combine(
            safeFlow(repository.observeFocusSessions(uid), emptyList()),
            safeFlow(repository.observeSleepLogs(uid), emptyList()),
            safeFlow(repository.observeScreenTimeLogs(uid), emptyList())
        ) { focus, sleep, screen -> Triple(focus, sleep, screen) }
    ) { profile, habits, logs, routines, triples ->
        ProntiqDataState(
            isLoading = false,
            errorMessage = null,
            profile = profile ?: UserProfile(userId = uid, displayName = defaultDisplayName.ifBlank { "Você" }),
            habits = habits.sortedBy { it.name.lowercase() },
            habitLogs = logs,
            routines = routines.sortedWith(compareBy({ it.dateKey }, { it.startTime })),
            focusSessions = triples.first.sortedByDescending { it.createdAt?.seconds ?: 0L },
            sleepLogs = triples.second.sortedByDescending { it.dateKey },
            screenTimeLogs = triples.third.sortedByDescending { it.dateKey }
        )
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(ProntiqDataState(isLoading = false, errorMessage = (firestoreError ?: error).message))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProntiqDataState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(defaultDisplayName)
        }
        restoreTimers()
    }

    private fun restoreTimers() {
        viewModelScope.launch {
            val saved = timerStore.loadFocusTimer()
            val now = System.currentTimeMillis()
            val totalSec = (saved.totalDurationMs / 1000L).toInt().coerceAtLeast(60)
            if (saved.isActive && saved.isRunning) {
                val remMs = saved.endTimeEpochMs - now
                if (remMs > 0L) {
                    _focusTimer.value = FocusTimerUiState(
                        isActive = true,
                        isRunning = true,
                        isBreak = saved.isBreak,
                        level = FocusLevel.safeValueOf(saved.level),
                        activityType = FocusActivityType.safeValueOf(saved.activityType),
                        totalSeconds = totalSec,
                        remainingSeconds = (remMs / 1000L).toInt().coerceAtLeast(1),
                        endTimeEpochMs = saved.endTimeEpochMs
                    )
                    startFocusTicker()
                } else {
                    // Completed while app was closed
                    if (!saved.isBreak) {
                        recordCompletedFocus((saved.totalDurationMs / 60_000L).coerceAtLeast(1L), saved.level, saved.activityType)
                    }
                    persistFocusState(FocusTimerUiState(level = FocusLevel.safeValueOf(saved.level), activityType = FocusActivityType.safeValueOf(saved.activityType)))
                }
            } else {
                _focusTimer.value = FocusTimerUiState(
                    isActive = saved.isActive,
                    isRunning = false,
                    isBreak = saved.isBreak,
                    level = FocusLevel.safeValueOf(saved.level),
                    activityType = FocusActivityType.safeValueOf(saved.activityType),
                    totalSeconds = totalSec,
                    remainingSeconds = (saved.remainingMsWhenPaused / 1000L).toInt().coerceAtLeast(1)
                )
            }

            val pf = timerStore.loadPhoneFreeTimer()
            if (pf.isRunning) {
                val remMs = pf.endTimeEpochMs - now
                if (remMs > 0L) {
                    _phoneFreeTimer.value = PhoneFreeUiState(
                        isRunning = true,
                        totalMinutes = pf.totalDurationMinutes,
                        remainingSeconds = (remMs / 1000L).toInt().coerceAtLeast(1),
                        endTimeEpochMs = pf.endTimeEpochMs
                    )
                    startPhoneFreeTicker()
                } else {
                    completePhoneFreeSession(pf.totalDurationMinutes)
                }
            }
        }
    }

    private fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    // ---- Focus Timer Controls ----

    fun selectFocusLevel(level: FocusLevel) {
        if (_focusTimer.value.isActive) return
        val defaultMin = level.presetsMinutes.firstOrNull() ?: (_focusTimer.value.totalSeconds / 60).coerceAtLeast(10)
        val newState = _focusTimer.value.copy(
            level = level,
            isBreak = false,
            totalSeconds = defaultMin * 60,
            remainingSeconds = defaultMin * 60
        )
        _focusTimer.value = newState
        viewModelScope.launch { persistFocusState(newState) }
    }

    fun selectFocusDuration(minutes: Int) {
        if (_focusTimer.value.isActive) return
        val safe = minutes.coerceIn(1, 180)
        val newState = _focusTimer.value.copy(
            isBreak = false,
            totalSeconds = safe * 60,
            remainingSeconds = safe * 60
        )
        _focusTimer.value = newState
        viewModelScope.launch { persistFocusState(newState) }
    }

    fun selectFocusActivity(type: FocusActivityType) {
        val newState = _focusTimer.value.copy(activityType = type)
        _focusTimer.value = newState
        viewModelScope.launch { persistFocusState(newState) }
    }

    fun startFocus() {
        val cur = _focusTimer.value
        val remSec = if (cur.remainingSeconds > 0) cur.remainingSeconds else cur.totalSeconds
        val endMs = System.currentTimeMillis() + remSec * 1000L
        val updated = cur.copy(
            isActive = true,
            isRunning = true,
            remainingSeconds = remSec,
            endTimeEpochMs = endMs
        )
        _focusTimer.value = updated
        viewModelScope.launch { persistFocusState(updated) }
        startFocusTicker()
    }

    fun startBreak(minutes: Int) {
        focusTickerJob?.cancel()
        val safe = minutes.coerceIn(1, 60)
        val endMs = System.currentTimeMillis() + safe * 60_000L
        val updated = _focusTimer.value.copy(
            isActive = true,
            isRunning = true,
            isBreak = true,
            totalSeconds = safe * 60,
            remainingSeconds = safe * 60,
            endTimeEpochMs = endMs
        )
        _focusTimer.value = updated
        viewModelScope.launch { persistFocusState(updated) }
        startFocusTicker()
    }

    fun pauseFocus() {
        focusTickerJob?.cancel()
        val cur = _focusTimer.value
        val rem = ((cur.endTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
        val updated = cur.copy(isRunning = false, remainingSeconds = rem, endTimeEpochMs = 0L)
        _focusTimer.value = updated
        viewModelScope.launch { persistFocusState(updated) }
    }

    fun finishFocusEarly() {
        focusTickerJob?.cancel()
        val cur = _focusTimer.value
        if (!cur.isBreak) {
            val elapsedMin = ((cur.totalSeconds - cur.remainingSeconds) / 60).coerceAtLeast(1)
            viewModelScope.launch {
                recordCompletedFocus(elapsedMin.toLong(), cur.level.name, cur.activityType.name)
            }
        }
        val reset = cur.copy(isActive = false, isRunning = false, isBreak = false, remainingSeconds = cur.totalSeconds, endTimeEpochMs = 0L)
        _focusTimer.value = reset
        viewModelScope.launch { persistFocusState(reset) }
    }

    fun cancelFocus() {
        focusTickerJob?.cancel()
        val cur = _focusTimer.value
        val reset = cur.copy(isActive = false, isRunning = false, isBreak = false, remainingSeconds = cur.totalSeconds, endTimeEpochMs = 0L)
        _focusTimer.value = reset
        viewModelScope.launch { persistFocusState(reset) }
        emitMessage("Sessão cancelada.")
    }

    private fun startFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val cur = _focusTimer.value
                if (!cur.isRunning) break
                val remMs = cur.endTimeEpochMs - System.currentTimeMillis()
                if (remMs <= 0L) {
                    if (!cur.isBreak) {
                        val mins = (cur.totalSeconds / 60L).coerceAtLeast(1L)
                        recordCompletedFocus(mins, cur.level.name, cur.activityType.name)
                        emitMessage("Sessão de foco concluída! ${mins}min registrados.")
                    } else {
                        emitMessage("Intervalo concluído. Pronto para retomar?")
                    }
                    val reset = cur.copy(
                        isActive = false,
                        isRunning = false,
                        isBreak = false,
                        remainingSeconds = cur.totalSeconds,
                        endTimeEpochMs = 0L
                    )
                    _focusTimer.value = reset
                    persistFocusState(reset)
                    break
                } else {
                    _focusTimer.update { it.copy(remainingSeconds = (remMs / 1000L).toInt().coerceAtLeast(1)) }
                }
            }
        }
    }

    private suspend fun recordCompletedFocus(minutes: Long, level: String, activity: String) {
        repository.addFocusSession(
            level = level,
            activityType = activity,
            durationMinutes = minutes,
            completed = true,
            dateKey = DateUtils.todayKey()
        ).onFailure { emitMessage("Não foi possível salvar a sessão de foco.") }
    }

    private suspend fun persistFocusState(s: FocusTimerUiState) {
        timerStore.saveFocusTimer(
            PersistedFocusTimer(
                isActive = s.isActive,
                isRunning = s.isRunning,
                isBreak = s.isBreak,
                endTimeEpochMs = s.endTimeEpochMs,
                remainingMsWhenPaused = s.remainingSeconds * 1000L,
                totalDurationMs = s.totalSeconds * 1000L,
                level = s.level.name,
                activityType = s.activityType.name
            )
        )
    }

    // ---- Phone-Free Timer ----

    fun startPhoneFreeSession(minutes: Int) {
        val safe = minutes.coerceIn(5, 240)
        val endMs = System.currentTimeMillis() + safe * 60_000L
        _phoneFreeTimer.value = PhoneFreeUiState(
            isRunning = true,
            totalMinutes = safe,
            remainingSeconds = safe * 60,
            endTimeEpochMs = endMs
        )
        viewModelScope.launch {
            timerStore.savePhoneFreeTimer(PersistedPhoneFreeTimer(true, endMs, safe))
        }
        startPhoneFreeTicker()
    }

    fun stopPhoneFreeSession(saveElapsed: Boolean) {
        phoneFreeTickerJob?.cancel()
        val cur = _phoneFreeTimer.value
        val elapsedMin = ((cur.totalMinutes * 60 - cur.remainingSeconds) / 60).coerceAtLeast(1)
        _phoneFreeTimer.value = PhoneFreeUiState(isRunning = false, totalMinutes = cur.totalMinutes, remainingSeconds = cur.totalMinutes * 60)
        viewModelScope.launch {
            timerStore.savePhoneFreeTimer(PersistedPhoneFreeTimer(false, 0L, cur.totalMinutes))
            if (saveElapsed) {
                repository.addScreenTimeLog(
                    dateKey = DateUtils.todayKey(),
                    totalMinutes = 0L,
                    studyTimeMinutes = 0L,
                    phoneFreeMinutes = elapsedMin.toLong(),
                    entryType = ScreenTimeEntryType.PHONE_FREE_SESSION.name,
                    notes = "Momento sem celular"
                ).onSuccess { emitMessage("Momento sem celular registrado: ${elapsedMin}min!") }
                    .onFailure { emitMessage("Erro ao registrar momento sem celular.") }
            }
        }
    }

    private fun startPhoneFreeTicker() {
        phoneFreeTickerJob?.cancel()
        phoneFreeTickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _phoneFreeTimer.value
                if (!cur.isRunning) break
                val remMs = cur.endTimeEpochMs - System.currentTimeMillis()
                if (remMs <= 0L) {
                    completePhoneFreeSession(cur.totalMinutes)
                    break
                } else {
                    _phoneFreeTimer.update { it.copy(remainingSeconds = (remMs / 1000L).toInt().coerceAtLeast(1)) }
                }
            }
        }
    }

    private suspend fun completePhoneFreeSession(totalMinutes: Int) {
        _phoneFreeTimer.value = PhoneFreeUiState(isRunning = false, totalMinutes = totalMinutes, remainingSeconds = totalMinutes * 60)
        timerStore.savePhoneFreeTimer(PersistedPhoneFreeTimer(false, 0L, totalMinutes))
        repository.addScreenTimeLog(
            dateKey = DateUtils.todayKey(),
            totalMinutes = 0L,
            studyTimeMinutes = 0L,
            phoneFreeMinutes = totalMinutes.toLong(),
            entryType = ScreenTimeEntryType.PHONE_FREE_SESSION.name,
            notes = "Momento sem celular concluído"
        )
        emitMessage("Parabéns! ${totalMinutes}min longe do celular registrados.")
    }

    // ---- CRUD Actions ----

    fun saveHabit(habit: Habit) {
        viewModelScope.launch {
            repository.saveHabit(habit)
                .onSuccess { emitMessage(if (habit.id.isBlank()) "Hábito criado!" else "Hábito atualizado!") }
                .onFailure { emitMessage(it.localizedMessage ?: "Erro ao salvar hábito.") }
        }
    }

    fun toggleHabitPaused(habit: Habit) {
        viewModelScope.launch {
            repository.toggleHabitPaused(habit.id, !habit.paused)
                .onSuccess { emitMessage(if (!habit.paused) "Hábito pausado." else "Hábito retomado.") }
                .onFailure { emitMessage("Erro ao atualizar hábito.") }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onSuccess { emitMessage("Hábito excluído.") }
                .onFailure { emitMessage("Erro ao excluir hábito.") }
        }
    }

    fun toggleHabitDone(habit: Habit, dateKey: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setHabitCompletion(habit, dateKey, completed)
                .onFailure { emitMessage("Não foi possível atualizar a conclusão.") }
        }
    }

    fun saveRoutineItem(item: RoutineItem) {
        viewModelScope.launch {
            repository.saveRoutineItem(item)
                .onSuccess { emitMessage(if (item.id.isBlank()) "Atividade adicionada à rotina!" else "Atividade atualizada!") }
                .onFailure { emitMessage(it.localizedMessage ?: "Erro ao salvar atividade.") }
        }
    }

    fun toggleRoutineDone(item: RoutineItem) {
        viewModelScope.launch {
            repository.toggleRoutineCompleted(item.id, !item.completed)
                .onFailure { emitMessage("Erro ao atualizar atividade.") }
        }
    }

    fun deleteRoutineItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteRoutineItem(itemId)
                .onSuccess { emitMessage("Atividade removida.") }
                .onFailure { emitMessage("Erro ao remover atividade.") }
        }
    }

    fun addSleepLog(log: SleepLog) {
        viewModelScope.launch {
            repository.addSleepLog(log)
                .onSuccess { emitMessage("Sono registrado com sucesso!") }
                .onFailure { emitMessage("Erro ao registrar sono.") }
        }
    }

    fun deleteSleepLog(logId: String) {
        viewModelScope.launch {
            repository.deleteSleepLog(logId)
                .onSuccess { emitMessage("Registro de sono excluído.") }
                .onFailure { emitMessage("Erro ao excluir registro.") }
        }
    }

    fun addManualScreenTime(dateKey: String, totalMinutes: Long, studyMinutes: Long, notes: String) {
        viewModelScope.launch {
            repository.addScreenTimeLog(
                dateKey = dateKey,
                totalMinutes = totalMinutes,
                studyTimeMinutes = studyMinutes,
                phoneFreeMinutes = 0L,
                entryType = ScreenTimeEntryType.DAILY_MANUAL.name,
                notes = notes
            ).onSuccess { emitMessage("Tempo de tela registrado!") }
                .onFailure { emitMessage("Erro ao salvar tempo de tela.") }
        }
    }

    fun updateSettings(fields: Map<String, Any?>, feedback: String? = null) {
        viewModelScope.launch {
            repository.updateProfileFields(fields)
                .onSuccess { if (feedback != null) emitMessage(feedback) }
                .onFailure { emitMessage("Erro ao salvar configurações.") }
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch {
            repository.clearAllUserRecords()
                .onSuccess { emitMessage("Todos os registros foram excluídos.") }
                .onFailure { emitMessage("Erro ao excluir registros.") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        focusTickerJob?.cancel()
        phoneFreeTickerJob?.cancel()
    }
}
