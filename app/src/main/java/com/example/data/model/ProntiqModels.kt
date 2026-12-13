package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HabitCategory(val label: String, val shortLabel: String) {
    ESTUDOS("Estudos", "Estudos"),
    EXERCICIOS("Exercícios físicos", "Treinos"),
    SONO("Sono", "Sono"),
    LEITURA("Leitura", "Leitura"),
    SAUDE("Saúde", "Saúde"),
    DESENVOLVIMENTO("Desenvolvimento pessoal", "Evolução"),
    RELACIONAMENTOS("Relacionamentos", "Relações"),
    ORGANIZACAO("Organização", "Rotina"),
    CELULAR("Controle do celular", "Celular"),
    OUTROS("Outros", "Outros");

    companion object {
        fun fromNameSafe(raw: String?): HabitCategory =
            entries.firstOrNull { it.name == raw } ?: OUTROS
    }
}

enum class HabitFrequency(val label: String) {
    DAILY("Diária"),
    WEEKLY("Semanal"),
    MONTHLY("Mensal");

    companion object {
        fun fromNameSafe(raw: String?): HabitFrequency =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class FocusLevel(val label: String, val presets: List<Int>, val description: String) {
    INICIANTE("Iniciante", listOf(15, 20, 25), "Construa o ritmo sem sobrecarga"),
    INTERMEDIARIO("Intermediário", listOf(30, 40, 45), "Sustente atenção profunda"),
    AVANCADO("Avançado", listOf(50, 60, 90), "Blocos intensos de alta performance");

    companion object {
        fun fromNameSafe(raw: String?): FocusLevel =
            entries.firstOrNull { it.name == raw } ?: INICIANTE
    }
}

enum class FocusActivityType(val label: String) {
    ESTUDAR("Estudar"),
    LER("Ler"),
    TRABALHAR("Trabalhar"),
    OUTRO("Outra atividade");

    companion object {
        fun fromNameSafe(raw: String?): FocusActivityType =
            entries.firstOrNull { it.name == raw } ?: ESTUDAR
    }
}

enum class ReportPeriod(val label: String) {
    TODAY("Hoje"),
    WEEK("Esta semana"),
    MONTH("Este mês"),
    LAST_30("Últimos 30 dias"),
    CUSTOM("Personalizado");

    companion object {
        fun fromNameSafe(raw: String?): ReportPeriod =
            entries.firstOrNull { it.name == raw } ?: MONTH
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Usuário",
    val email: String = "",
    val photoUrl: String = "",
    val darkMode: Boolean = true,
    val accentColor: String = "VIOLET",
    val fontScale: Double = 1.0,
    val notificationsEnabled: Boolean = true,
    val habitRemindersEnabled: Boolean = true,
    val studyRemindersEnabled: Boolean = true,
    val workoutRemindersEnabled: Boolean = true,
    val sleepRemindersEnabled: Boolean = true,
    val goalAlertsEnabled: Boolean = true,
    val defaultFocusMinutes: Long = 25L,
    val defaultBreakMinutes: Long = 5L,
    val focusLevel: String = "INICIANTE",
    val focusSoundEnabled: Boolean = true,
    val focusStrictMode: Boolean = false,
    val sleepGoalMinutes: Long = 480L,
    val sleepTargetBedtime: String = "23:00",
    val sleepTargetWakeTime: String = "07:00",
    val screenTimeGoalMinutes: Long = 180L,
    val defaultReportPeriod: String = "MONTH",
    val dashboardShowSleep: Boolean = true,
    val dashboardShowScreenTime: Boolean = true,
    val dashboardShowFocus: Boolean = true,
    val goalStudy: Long = 20L,
    val goalWorkout: Long = 16L,
    val goalReading: Long = 15L,
    val goalSleep: Long = 25L,
    val goalFocus: Long = 20L,
    val goalRelationships: Long = 12L,
    val goalScreenControl: Long = 20L,
    val goalGeneral: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = HabitCategory.ESTUDOS.name,
    val scheduledTime: String = "08:00",
    val frequency: String = HabitFrequency.DAILY.name,
    val daysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val goalTarget: Long = 20L,
    val reminderEnabled: Boolean = true,
    val paused: Boolean = false,
    val completedDates: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): HabitCategory = HabitCategory.fromNameSafe(category)
    fun frequencyEnum(): HabitFrequency = HabitFrequency.fromNameSafe(frequency)
}

@Keep
@IgnoreExtraProperties
data class RoutineBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = HabitCategory.ORGANIZACAO.name,
    val date: String = "",
    val startTime: String = "07:00",
    val endTime: String = "08:00",
    val notes: String = "",
    val completed: Boolean = false,
    val reminderEnabled: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activityType: String = FocusActivityType.ESTUDAR.name,
    val label: String = "",
    val level: String = FocusLevel.INICIANTE.name,
    val durationMinutes: Long = 25L,
    val breakMinutes: Long = 5L,
    val date: String = "",
    val completedAtEpoch: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun activityEnum(): FocusActivityType = FocusActivityType.fromNameSafe(activityType)
    fun levelEnum(): FocusLevel = FocusLevel.fromNameSafe(level)
}

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val bedtime: String = "23:00",
    val wakeTime: String = "07:00",
    val fallAsleepMinutes: Long = 15L,
    val durationMinutes: Long = 465L,
    val quality: Long = 4L,
    val awakenings: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScreenTimeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val totalMinutes: Long = 0L,
    val studyTimeMinutes: Long = 0L,
    val phoneFreeMinutes: Long = 0L,
    val source: String = "MANUAL",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AchievementItem(
    val id: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val unlocked: Boolean,
    val levelTag: String
)

data class MonthlyCategoryProgress(
    val label: String,
    val completed: Int,
    val goal: Int,
    val unit: String
) {
    val fraction: Float
        get() = if (goal <= 0) 0f else (completed.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val percent: Int
        get() = if (goal <= 0) 0 else ((completed * 100f) / goal).toInt().coerceAtMost(100)
}
