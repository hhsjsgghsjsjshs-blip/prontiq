package com.example.ui.state

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AchievementItem
import com.example.data.model.FocusActivityType
import com.example.data.model.FocusLevel
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.MonthlyCategoryProgress
import com.example.data.model.RoutineBlock
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.data.repository.ProntiqRepository
import com.example.util.DateUtils
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FocusTimerState(
    val selectedLevel: FocusLevel = FocusLevel.INICIANTE,
    val selectedMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val activityType: FocusActivityType = FocusActivityType.ESTUDAR,
    val label: String = "",
    val isBreakPhase: Boolean = false,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val totalSeconds: Long = 25 * 60L,
    val remainingSeconds: Long = 25 * 60L,
    val lastCompletedMessage: String? = null
)

data class PhoneFreeTimerState(
    val isRunning: Boolean = false,
    val durationMinutes: Int = 30,
    val remainingSeconds: Long = 30 * 60L,
    val totalSeconds: Long = 30 * 60L
)

class ProntiqViewModel(
    private val repository: ProntiqRepository,
    private val appContext: Context,
    private val firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private fun handleFlowError(error: Throwable, fallback: String): Throwable? {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return error
        _errorMessage.value = firestoreError?.message ?: error.message ?: fallback
        return null
    }

    val profile: StateFlow<UserProfile> = repository.observeProfile()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar perfil.")?.let { throw it }
        }
        .let { flow ->
            val mapped = MutableStateFlow(
                UserProfile(
                    userId = firebaseUser?.uid ?: "",
                    displayName = firebaseUser?.displayName ?: "Usuário",
                    email = firebaseUser?.email ?: "",
                    photoUrl = firebaseUser?.photoUrl?.toString() ?: ""
                )
            )
            viewModelScope.launch {
                flow.collect { loaded ->
                    if (loaded != null) {
                        mapped.value = loaded
                    }
                }
            }
            mapped.asStateFlow()
        }

    val habits: StateFlow<List<Habit>> = repository.observeHabits()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar hábitos.")?.let { throw it }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val routineBlocks: StateFlow<List<RoutineBlock>> = repository.observeRoutineBlocks()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar rotina.")?.let { throw it }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val focusSessions: StateFlow<List<FocusSession>> = repository.observeFocusSessions()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar sessões de foco.")?.let { throw it }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sleepLogs: StateFlow<List<SleepLog>> = repository.observeSleepLogs()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar sono.")?.let { throw it }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val screenTimeLogs: StateFlow<List<ScreenTimeLog>> = repository.observeScreenTimeLogs()
        .catch { err ->
            handleFlowError(err, "Erro ao carregar tempo de tela.")?.let { throw it }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- Focus Timer (persists across bottom tab navigation) ---
    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()
    private var focusJob: Job? = null

    // --- Phone-Free Timer ---
    private val _phoneFreeTimer = MutableStateFlow(PhoneFreeTimerState())
    val phoneFreeTimer: StateFlow<PhoneFreeTimerState> = _phoneFreeTimer.asStateFlow()
    private var phoneFreeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(
                displayName = firebaseUser?.displayName ?: "Usuário",
                email = firebaseUser?.email ?: "",
                photoUrl = firebaseUser?.photoUrl?.toString() ?: ""
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    // --- Profile & Settings Mutations ---

    fun updateSettings(fields: Map<String, Any>, feedback: String? = null) {
        viewModelScope.launch {
            repository.updateProfileFields(fields)
                .onSuccess { if (feedback != null) _statusMessage.value = feedback }
                .onFailure { e -> _errorMessage.value = e.message ?: "Não foi possível salvar." }
        }
    }

    // --- Habits ---

    fun saveHabit(habit: Habit, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveHabit(habit)
                .onSuccess {
                    _statusMessage.value = if (habit.id.isBlank()) "Hábito criado." else "Hábito atualizado."
                    onSaved()
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao salvar hábito." }
        }
    }

    fun toggleHabitCompletion(habit: Habit, dateIso: String = DateUtils.todayIso()) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habit, dateIso)
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao atualizar hábito." }
        }
    }

    fun toggleHabitPaused(habit: Habit) {
        viewModelScope.launch {
            repository.setHabitPaused(habit.id, !habit.paused)
                .onSuccess {
                    _statusMessage.value = if (!habit.paused) "Hábito pausado." else "Hábito reativado."
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao atualizar hábito." }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onSuccess { _statusMessage.value = "Hábito excluído." }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao excluir hábito." }
        }
    }

    // --- Routine ---

    fun saveRoutineBlock(block: RoutineBlock, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveRoutineBlock(block)
                .onSuccess {
                    _statusMessage.value = "Atividade salva na rotina."
                    onSaved()
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao salvar atividade." }
        }
    }

    fun toggleRoutineComplete(block: RoutineBlock) {
        viewModelScope.launch {
            repository.toggleRoutineComplete(block.id, !block.completed)
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao atualizar atividade." }
        }
    }

    fun deleteRoutineBlock(blockId: String) {
        viewModelScope.launch {
            repository.deleteRoutineBlock(blockId)
                .onSuccess { _statusMessage.value = "Atividade removida." }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao remover atividade." }
        }
    }

    fun swapRoutineOrder(a: RoutineBlock, b: RoutineBlock) {
        viewModelScope.launch {
            repository.saveRoutineBlock(a.copy(startTime = b.startTime, endTime = b.endTime, sortOrder = b.sortOrder))
            repository.saveRoutineBlock(b.copy(startTime = a.startTime, endTime = a.endTime, sortOrder = a.sortOrder))
        }
    }

    // --- Sleep ---

    fun saveSleepLog(log: SleepLog, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveSleepLog(log)
                .onSuccess {
                    _statusMessage.value = "Registro de sono salvo."
                    onSaved()
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao salvar sono." }
        }
    }

    fun deleteSleepLog(logId: String) {
        viewModelScope.launch {
            repository.deleteSleepLog(logId)
                .onSuccess { _statusMessage.value = "Registro de sono removido." }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao remover registro." }
        }
    }

    // --- Screen Time ---

    fun saveScreenTimeLog(log: ScreenTimeLog, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveScreenTimeLog(log)
                .onSuccess {
                    _statusMessage.value = "Tempo de tela atualizado."
                    onSaved()
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao salvar tempo de tela." }
        }
    }

    fun startPhoneFreeMoment(minutes: Int) {
        phoneFreeJob?.cancel()
        val total = minutes.coerceIn(5, 240) * 60L
        _phoneFreeTimer.value = PhoneFreeTimerState(
            isRunning = true,
            durationMinutes = minutes.coerceIn(5, 240),
            totalSeconds = total,
            remainingSeconds = total
        )
        phoneFreeJob = viewModelScope.launch {
            while (_phoneFreeTimer.value.remainingSeconds > 0 && _phoneFreeTimer.value.isRunning) {
                delay(1000L)
                _phoneFreeTimer.update { it.copy(remainingSeconds = (it.remainingSeconds - 1L).coerceAtLeast(0L)) }
            }
            if (_phoneFreeTimer.value.remainingSeconds == 0L) {
                completePhoneFreeMoment()
            }
        }
    }

    fun stopPhoneFreeMoment(saveElapsed: Boolean) {
        phoneFreeJob?.cancel()
        val state = _phoneFreeTimer.value
        val elapsedMin = ((state.totalSeconds - state.remainingSeconds) / 60L).toInt()
        _phoneFreeTimer.value = PhoneFreeTimerState(durationMinutes = state.durationMinutes)
        if (saveElapsed && elapsedMin >= 1) {
            addPhoneFreeMinutesToToday(elapsedMin.toLong())
        }
    }

    private fun completePhoneFreeMoment() {
        val mins = _phoneFreeTimer.value.durationMinutes.toLong()
        _phoneFreeTimer.value = PhoneFreeTimerState(durationMinutes = mins.toInt())
        notifyCompletionFeedback()
        addPhoneFreeMinutesToToday(mins)
        _statusMessage.value = "Momento sem celular concluído: +${mins} min!"
    }

    private fun addPhoneFreeMinutesToToday(minutesToAdd: Long) {
        val today = DateUtils.todayIso()
        val existing = screenTimeLogs.value.firstOrNull { it.date == today }
        val updated = (existing ?: ScreenTimeLog(date = today, source = "MANUAL")).copy(
            phoneFreeMinutes = ((existing?.phoneFreeMinutes ?: 0L) + minutesToAdd).coerceAtMost(1440L)
        )
        saveScreenTimeLog(updated)
    }

    // --- Focus Timer Controls ---

    fun selectFocusLevel(level: FocusLevel) {
        if (_focusTimer.value.isRunning) return
        val firstPreset = level.presets.first()
        _focusTimer.update {
            it.copy(
                selectedLevel = level,
                selectedMinutes = firstPreset,
                isBreakPhase = false,
                hasStarted = false,
                totalSeconds = firstPreset * 60L,
                remainingSeconds = firstPreset * 60L,
                lastCompletedMessage = null
            )
        }
    }

    fun selectFocusDuration(minutes: Int) {
        if (_focusTimer.value.isRunning) return
        val clamped = minutes.coerceIn(1, 180)
        _focusTimer.update {
            it.copy(
                selectedMinutes = clamped,
                isBreakPhase = false,
                hasStarted = false,
                totalSeconds = clamped * 60L,
                remainingSeconds = clamped * 60L,
                lastCompletedMessage = null
            )
        }
    }

    fun setFocusBreakMinutes(minutes: Int) {
        _focusTimer.update { it.copy(breakMinutes = minutes.coerceIn(1, 45)) }
    }

    fun setFocusActivity(activity: FocusActivityType) {
        _focusTimer.update { it.copy(activityType = activity) }
    }

    fun setFocusLabel(label: String) {
        _focusTimer.update { it.copy(label = label.take(80)) }
    }

    fun startOrResumeFocusTimer() {
        val cur = _focusTimer.value
        if (cur.isRunning) return
        focusJob?.cancel()
        _focusTimer.update { it.copy(isRunning = true, hasStarted = true, lastCompletedMessage = null) }
        focusJob = viewModelScope.launch {
            while (_focusTimer.value.isRunning && _focusTimer.value.remainingSeconds > 0L) {
                delay(1000L)
                _focusTimer.update { state ->
                    if (!state.isRunning) state
                    else state.copy(remainingSeconds = (state.remainingSeconds - 1L).coerceAtLeast(0L))
                }
            }
            if (_focusTimer.value.isRunning && _focusTimer.value.remainingSeconds == 0L) {
                onFocusPhaseFinished()
            }
        }
    }

    fun pauseFocusTimer() {
        focusJob?.cancel()
        _focusTimer.update { it.copy(isRunning = false) }
    }

    fun finishFocusTimerEarly() {
        focusJob?.cancel()
        val state = _focusTimer.value
        if (!state.isBreakPhase) {
            val elapsedMinutes = ((state.totalSeconds - state.remainingSeconds) / 60L).toInt()
            if (elapsedMinutes >= 1) {
                recordFocusSession(
                    durationMinutes = elapsedMinutes.toLong(),
                    state = state
                )
            }
        }
        val resetSecs = state.selectedMinutes * 60L
        _focusTimer.update {
            it.copy(
                isRunning = false,
                isBreakPhase = false,
                hasStarted = false,
                totalSeconds = resetSecs,
                remainingSeconds = resetSecs
            )
        }
    }

    private fun onFocusPhaseFinished() {
        val state = _focusTimer.value
        notifyCompletionFeedback()
        if (!state.isBreakPhase) {
            recordFocusSession(state.selectedMinutes.toLong(), state)
            val breakSecs = state.breakMinutes * 60L
            _focusTimer.update {
                it.copy(
                    isRunning = false,
                    isBreakPhase = true,
                    hasStarted = false,
                    totalSeconds = breakSecs,
                    remainingSeconds = breakSecs,
                    lastCompletedMessage = "Sessão de ${state.selectedMinutes}min registrada! Hora do descanso (${state.breakMinutes}min)."
                )
            }
        } else {
            val focusSecs = state.selectedMinutes * 60L
            _focusTimer.update {
                it.copy(
                    isRunning = false,
                    isBreakPhase = false,
                    hasStarted = false,
                    totalSeconds = focusSecs,
                    remainingSeconds = focusSecs,
                    lastCompletedMessage = "Intervalo concluído! Pronto para a próxima sessão."
                )
            }
        }
    }

    private fun recordFocusSession(durationMinutes: Long, state: FocusTimerState) {
        val session = FocusSession(
            activityType = state.activityType.name,
            label = state.label.trim().ifBlank { state.activityType.label },
            level = if (state.selectedLevel.presets.contains(state.selectedMinutes)) state.selectedLevel.name else "PERSONALIZADO",
            durationMinutes = durationMinutes.coerceIn(1L, 240L),
            breakMinutes = state.breakMinutes.toLong(),
            date = DateUtils.todayIso(),
            completedAtEpoch = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.addFocusSession(session)
                .onSuccess {
                    _statusMessage.value = "Foco salvo: ${durationMinutes} min em ${state.activityType.label}."
                }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao salvar sessão de foco." }
        }
    }

    fun deleteFocusSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteFocusSession(sessionId)
                .onSuccess { _statusMessage.value = "Sessão removida." }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao remover sessão." }
        }
    }

    private fun notifyCompletionFeedback() {
        if (profile.value.focusSoundEnabled) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 300)
            } catch (_: Exception) {
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(250)
            }
        } catch (_: Exception) {
        }
    }

    // --- Privacy: Export & Wipe ---

    fun exportDataJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportAllDataJson(
                profile = profile.value,
                habits = habits.value,
                routineBlocks = routineBlocks.value,
                focusSessions = focusSessions.value,
                sleepLogs = sleepLogs.value,
                screenTimeLogs = screenTimeLogs.value
            )
            onResult(json)
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllUserRecords()
                .onSuccess { _statusMessage.value = "Todos os registros foram apagados com segurança." }
                .onFailure { e -> _errorMessage.value = e.message ?: "Erro ao excluir dados." }
        }
    }

    // --- Derived Analytics (Strictly from real recorded Firestore data) ---

    fun computeAchievements(
        habitsList: List<Habit>,
        sessions: List<FocusSession>,
        sleepList: List<SleepLog>,
        routineList: List<RoutineBlock>,
        userProfile: UserProfile
    ): List<AchievementItem> {
        val totalHabitChecks = habitsList.sumOf { it.completedDates.size }
        val activeHabitDays = habitsList.flatMap { it.completedDates }.toSet()
        val totalActiveDays = (activeHabitDays + sessions.map { it.date } + sleepList.map { it.date }).size
        val goodSleepNights = sleepList.count { it.durationMinutes >= (userProfile.sleepGoalMinutes - 30).coerceAtLeast(300) }
        val organizedDays = routineList.filter { it.completed }.map { it.date }.toSet().size

        return listOf(
            AchievementItem(
                id = "first_habit",
                title = "Primeiro passo",
                description = "Conclua seu primeiro hábito registrado",
                current = totalHabitChecks.coerceAtMost(1),
                target = 1,
                unlocked = totalHabitChecks >= 1,
                levelTag = "Nível 1"
            ),
            AchievementItem(
                id = "first_week",
                title = "Primeira semana organizada",
                description = "Mantenha 7 dias com atividades concluídas",
                current = totalActiveDays.coerceAtMost(7),
                target = 7,
                unlocked = totalActiveDays >= 7,
                levelTag = "Nível 2"
            ),
            AchievementItem(
                id = "ten_focus",
                title = "Foco consistente",
                description = "Complete 10 sessões de concentração",
                current = sessions.size.coerceAtMost(10),
                target = 10,
                unlocked = sessions.size >= 10,
                levelTag = "Nível 2"
            ),
            AchievementItem(
                id = "organized_routine",
                title = "Arquiteto da rotina",
                description = "Conclua atividades em 5 dias distintos",
                current = organizedDays.coerceAtMost(5),
                target = 5,
                unlocked = organizedDays >= 5,
                levelTag = "Nível 2"
            ),
            AchievementItem(
                id = "sleep_regularity",
                title = "Noites restauradoras",
                description = "Registre 7 noites próximas à sua meta de sono",
                current = goodSleepNights.coerceAtMost(7),
                target = 7,
                unlocked = goodSleepNights >= 7,
                levelTag = "Nível 3"
            ),
            AchievementItem(
                id = "thirty_days",
                title = "Mestre da constância",
                description = "Acompanhe sua evolução em 30 dias",
                current = totalActiveDays.coerceAtMost(30),
                target = 30,
                unlocked = totalActiveDays >= 30,
                levelTag = "Nível 4"
            ),
            AchievementItem(
                id = "monthly_goal",
                title = "Meta mensal batida",
                description = "Atinja 50 conclusões de hábitos registradas",
                current = totalHabitChecks.coerceAtMost(50),
                target = 50,
                unlocked = totalHabitChecks >= 50,
                levelTag = "Nível 5"
            )
        )
    }

    fun computeMonthlyCategoryProgress(
        monthPrefix: String,
        habitsList: List<Habit>,
        sessions: List<FocusSession>,
        sleepList: List<SleepLog>,
        screenList: List<ScreenTimeLog>,
        p: UserProfile
    ): List<MonthlyCategoryProgress> {
        fun countHabitCat(cat: HabitCategory): Int =
            habitsList.filter { it.categoryEnum() == cat }
                .sumOf { h -> h.completedDates.count { it.startsWith(monthPrefix) } }

        val studyCount = countHabitCat(HabitCategory.ESTUDOS) +
            sessions.count { it.date.startsWith(monthPrefix) && it.activityEnum() == FocusActivityType.ESTUDAR }
        val workoutCount = countHabitCat(HabitCategory.EXERCICIOS)
        val readingCount = countHabitCat(HabitCategory.LEITURA) +
            sessions.count { it.date.startsWith(monthPrefix) && it.activityEnum() == FocusActivityType.LER }
        val sleepInGoal = sleepList.count {
            it.date.startsWith(monthPrefix) && it.durationMinutes >= (p.sleepGoalMinutes - 30L).coerceAtLeast(300L)
        }
        val focusCount = sessions.count { it.date.startsWith(monthPrefix) }
        val relCount = countHabitCat(HabitCategory.RELACIONAMENTOS)
        val screenControlDays = screenList.count {
            it.date.startsWith(monthPrefix) && it.totalMinutes <= p.screenTimeGoalMinutes
        }
        val generalCount = habitsList.sumOf { h -> h.completedDates.count { it.startsWith(monthPrefix) } }

        return listOf(
            MonthlyCategoryProgress("Estudos", studyCount, p.goalStudy.toInt().coerceAtLeast(1), "sessões"),
            MonthlyCategoryProgress("Treinos", workoutCount, p.goalWorkout.toInt().coerceAtLeast(1), "treinos"),
            MonthlyCategoryProgress("Sono", sleepInGoal, p.goalSleep.toInt().coerceAtLeast(1), "noites na meta"),
            MonthlyCategoryProgress("Leitura", readingCount, p.goalReading.toInt().coerceAtLeast(1), "sessões"),
            MonthlyCategoryProgress("Foco", focusCount, p.goalFocus.toInt().coerceAtLeast(1), "sessões"),
            MonthlyCategoryProgress("Relacionamentos", relCount, p.goalRelationships.toInt().coerceAtLeast(1), "ações"),
            MonthlyCategoryProgress("Controle do celular", screenControlDays, p.goalScreenControl.toInt().coerceAtLeast(1), "dias na meta"),
            MonthlyCategoryProgress("Hábitos gerais", generalCount, p.goalGeneral.toInt().coerceAtLeast(1), "conclusões")
        )
    }

    override fun onCleared() {
        super.onCleared()
        focusJob?.cancel()
        phoneFreeJob?.cancel()
    }
}
