package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AccentOption(val key: String, val label: String) {
    LAVENDER("LAVENDER", "Lavanda"),
    SAGE("SAGE", "Sálvia"),
    MIST("MIST", "Azul Névoa"),
    PEACH("PEACH", "Pêssego");

    companion object {
        fun safeValueOf(raw: String?): AccentOption =
            entries.firstOrNull { it.key == raw } ?: LAVENDER
    }
}

enum class HabitCategory(val label: String, val pastelSlot: String) {
    STUDIES("Estudos", "MIST"),
    EXERCISE("Exercícios físicos", "SAGE"),
    SLEEP("Sono", "MIST"),
    READING("Leitura", "LAVENDER"),
    HEALTH("Saúde", "SAGE"),
    PERSONAL_DEV("Desenvolvimento pessoal", "LAVENDER"),
    RELATIONSHIPS("Relacionamentos", "PEACH"),
    ORGANIZATION("Organização", "MIST"),
    SCREEN_TIME("Controle do celular", "PEACH"),
    OTHER("Outros", "LAVENDER");

    companion object {
        fun safeValueOf(raw: String?): HabitCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class HabitFrequency(val label: String) {
    DAILY("Diário"),
    WEEKLY("Semanal"),
    CUSTOM("Personalizado");

    companion object {
        fun safeValueOf(raw: String?): HabitFrequency =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class FocusLevel(
    val label: String,
    val description: String,
    val presetsMinutes: List<Int>
) {
    BEGINNER(
        "Iniciante",
        "Ideal para quem está começando a construir o hábito de concentração.",
        listOf(15, 20, 25)
    ),
    INTERMEDIATE(
        "Intermediário",
        "Para quem já mantém blocos mais consistentes de foco sem distrações.",
        listOf(30, 40, 45)
    ),
    ADVANCED(
        "Avançado",
        "Para sessões profundas de estudo, escrita ou projetos complexos.",
        listOf(50, 60, 90)
    ),
    CUSTOM(
        "Personalizado",
        "Defina exatamente a duração que faz sentido para o seu momento.",
        emptyList()
    );

    companion object {
        fun safeValueOf(raw: String?): FocusLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class FocusActivityType(val label: String) {
    STUDY("Estudar"),
    READ("Ler"),
    WORK("Trabalhar"),
    WRITE("Escrever"),
    PROJECT("Desenvolver projetos"),
    OTHER("Outra atividade");

    companion object {
        fun safeValueOf(raw: String?): FocusActivityType =
            entries.firstOrNull { it.name == raw } ?: STUDY
    }
}

enum class ScreenTimeEntryType {
    DAILY_MANUAL,
    PHONE_FREE_SESSION;

    companion object {
        fun safeValueOf(raw: String?): ScreenTimeEntryType =
            entries.firstOrNull { it.name == raw } ?: DAILY_MANUAL
    }
}

enum class StatsPeriod(val label: String) {
    TODAY("Hoje"),
    WEEK("Esta semana"),
    MONTH("Este mês"),
    LAST_30("Últimos 30 dias");

    companion object {
        fun safeValueOf(raw: String?): StatsPeriod =
            entries.firstOrNull { it.name == raw } ?: MONTH
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Você",
    val bio: String = "",
    val darkMode: Boolean = false,
    val accentKey: String = "LAVENDER",
    val fontScale: Double = 1.0,
    val notificationsEnabled: Boolean = true,
    val habitRemindersEnabled: Boolean = true,
    val studyRemindersEnabled: Boolean = true,
    val workoutRemindersEnabled: Boolean = true,
    val sleepRemindersEnabled: Boolean = true,
    val goalAlertsEnabled: Boolean = true,
    val focusDefaultLevel: String = "BEGINNER",
    val focusDefaultMinutes: Long = 25L,
    val focusBreakMinutes: Long = 5L,
    val focusSoundEnabled: Boolean = false,
    val sleepGoalMinutes: Long = 480L,
    val desiredBedtime: String = "23:00",
    val desiredWakeTime: String = "07:00",
    val screenTimeLimitMinutes: Long = 150L,
    val goalStudies: Long = 20L,
    val goalExercise: Long = 16L,
    val goalSleep: Long = 25L,
    val goalReading: Long = 15L,
    val goalFocus: Long = 20L,
    val goalRelationships: Long = 12L,
    val goalScreenTime: Long = 20L,
    val goalOrganization: Long = 18L,
    val goalGeneral: Long = 30L,
    val statsDefaultPeriod: String = "MONTH",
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
    val category: String = HabitCategory.OTHER.name,
    val frequency: String = HabitFrequency.DAILY.name,
    val daysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val time: String = "",
    val goal: String = "",
    val reminderEnabled: Boolean = false,
    val paused: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val category: String = HabitCategory.OTHER.name,
    val dateKey: String = "",
    val completed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoutineItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = HabitCategory.ORGANIZATION.name,
    val dateKey: String = "",
    val startTime: String = "08:00",
    val endTime: String = "09:00",
    val durationMinutes: Long = 60L,
    val reminderEnabled: Boolean = false,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val level: String = FocusLevel.BEGINNER.name,
    val activityType: String = FocusActivityType.STUDY.name,
    val durationMinutes: Long = 25L,
    val completed: Boolean = true,
    val dateKey: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SleepLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val bedtime: String = "23:00",
    val wakeTime: String = "07:00",
    val fallAsleepMinutes: Long = 15L,
    val totalMinutes: Long = 465L,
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
    val dateKey: String = "",
    val totalMinutes: Long = 0L,
    val studyTimeMinutes: Long = 0L,
    val phoneFreeMinutes: Long = 0L,
    val entryType: String = ScreenTimeEntryType.DAILY_MANUAL.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val progressText: String,
    val progressFraction: Float,
    val unlocked: Boolean,
    val pastelSlot: String
)

data class CategoryProgressItem(
    val id: String,
    val label: String,
    val completed: Int,
    val goal: Int,
    val percentage: Int,
    val pastelSlot: String
)

data class InsightMessage(
    val title: String,
    val body: String,
    val pastelSlot: String
)
