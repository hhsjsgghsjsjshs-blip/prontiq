package com.example.data.analytics

import com.example.data.model.Achievement
import com.example.data.model.CategoryProgressItem
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.HabitFrequency
import com.example.data.model.HabitLog
import com.example.data.model.InsightMessage
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeEntryType
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.StatsPeriod
import com.example.data.model.UserProfile
import com.example.ui.components.DateUtils
import kotlin.math.abs

object ProntiqAnalytics {

    fun isHabitScheduledForDate(habit: Habit, dateKey: String): Boolean {
        if (habit.paused) return false
        return when (HabitFrequency.safeValueOf(habit.frequency)) {
            HabitFrequency.DAILY -> true
            HabitFrequency.WEEKLY, HabitFrequency.CUSTOM -> {
                if (habit.daysOfWeek.isEmpty()) true
                else habit.daysOfWeek.contains(DateUtils.isoDayOfWeek(dateKey))
            }
        }
    }

    fun completedCountForDay(
        dateKey: String,
        habitLogs: List<HabitLog>,
        routines: List<RoutineItem>,
        focusSessions: List<FocusSession>
    ): Int {
        val hCount = habitLogs.count { it.dateKey == dateKey && it.completed }
        val rCount = routines.count { it.dateKey == dateKey && it.completed }
        val fCount = focusSessions.count { it.dateKey == dateKey && it.completed }
        return hCount + rCount + fCount
    }

    fun currentStreak(
        habitLogs: List<HabitLog>,
        routines: List<RoutineItem>,
        focusSessions: List<FocusSession>
    ): Int {
        var streak = 0
        var cursor = DateUtils.todayKey()
        // If today has nothing yet, still allow checking yesterday so streak feels gentle
        if (completedCountForDay(cursor, habitLogs, routines, focusSessions) == 0) {
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }
        repeat(365) {
            if (completedCountForDay(cursor, habitLogs, routines, focusSessions) > 0) {
                streak++
                cursor = DateUtils.shiftDateKey(cursor, -1)
            } else {
                return streak
            }
        }
        return streak
    }

    fun monthlyDailyCounts(
        year: Int,
        monthZeroBased: Int,
        habitLogs: List<HabitLog>,
        routines: List<RoutineItem>,
        focusSessions: List<FocusSession>
    ): List<Int> {
        val days = DateUtils.daysInMonth(year, monthZeroBased)
        val prefix = DateUtils.monthPrefix(year, monthZeroBased)
        return (1..days).map { day ->
            val key = String.format("%s-%02d", prefix, day)
            completedCountForDay(key, habitLogs, routines, focusSessions)
        }
    }

    fun isDateInPeriod(dateKey: String, period: StatsPeriod, year: Int, monthZeroBased: Int): Boolean {
        val today = DateUtils.todayKey()
        return when (period) {
            StatsPeriod.TODAY -> dateKey == today
            StatsPeriod.WEEK -> {
                val weekStart = DateUtils.shiftDateKey(today, -6)
                dateKey in weekStart..today
            }
            StatsPeriod.LAST_30 -> {
                val start = DateUtils.shiftDateKey(today, -29)
                dateKey in start..today
            }
            StatsPeriod.MONTH -> dateKey.startsWith(DateUtils.monthPrefix(year, monthZeroBased))
        }
    }

    fun categoryProgressForPeriod(
        profile: UserProfile,
        habitLogs: List<HabitLog>,
        routines: List<RoutineItem>,
        focusSessions: List<FocusSession>,
        sleepLogs: List<SleepLog>,
        screenTimeLogs: List<ScreenTimeLog>,
        period: StatsPeriod,
        year: Int,
        monthZeroBased: Int
    ): List<CategoryProgressItem> {
        val hInPeriod = habitLogs.filter { it.completed && isDateInPeriod(it.dateKey, period, year, monthZeroBased) }
        val rInPeriod = routines.filter { it.completed && isDateInPeriod(it.dateKey, period, year, monthZeroBased) }
        val fInPeriod = focusSessions.filter { it.completed && isDateInPeriod(it.dateKey, period, year, monthZeroBased) }
        val sInPeriod = sleepLogs.filter { isDateInPeriod(it.dateKey, period, year, monthZeroBased) }
        val scInPeriod = screenTimeLogs.filter { isDateInPeriod(it.dateKey, period, year, monthZeroBased) }

        fun makeItem(id: String, label: String, done: Int, goal: Long, slot: String): CategoryProgressItem {
            val g = goal.toInt().coerceAtLeast(1)
            val pct = ((done.toFloat() / g) * 100f).toInt().coerceIn(0, 100)
            return CategoryProgressItem(id, label, done, g, pct, slot)
        }

        val studiesDone = hInPeriod.count { it.category == HabitCategory.STUDIES.name } +
            rInPeriod.count { it.category == HabitCategory.STUDIES.name }
        val exerciseDone = hInPeriod.count { it.category == HabitCategory.EXERCISE.name } +
            rInPeriod.count { it.category == HabitCategory.EXERCISE.name }
        val readingDone = hInPeriod.count { it.category == HabitCategory.READING.name } +
            rInPeriod.count { it.category == HabitCategory.READING.name }
        val sleepDone = sInPeriod.size + hInPeriod.count { it.category == HabitCategory.SLEEP.name }
        val focusDone = fInPeriod.size
        val relDone = hInPeriod.count { it.category == HabitCategory.RELATIONSHIPS.name } +
            rInPeriod.count { it.category == HabitCategory.RELATIONSHIPS.name }
        val screenDone = scInPeriod.count { it.entryType == ScreenTimeEntryType.PHONE_FREE_SESSION.name } +
            hInPeriod.count { it.category == HabitCategory.SCREEN_TIME.name }
        val orgDone = hInPeriod.count { it.category == HabitCategory.ORGANIZATION.name } +
            rInPeriod.count { it.category == HabitCategory.ORGANIZATION.name }
        val generalDone = hInPeriod.size + rInPeriod.size

        return listOf(
            makeItem("studies", "Estudos", studiesDone, profile.goalStudies, "MIST"),
            makeItem("exercise", "Treinos", exerciseDone, profile.goalExercise, "SAGE"),
            makeItem("sleep", "Sono", sleepDone, profile.goalSleep, "MIST"),
            makeItem("reading", "Leitura", readingDone, profile.goalReading, "LAVENDER"),
            makeItem("focus", "Foco", focusDone, profile.goalFocus, "LAVENDER"),
            makeItem("relationships", "Relacionamentos", relDone, profile.goalRelationships, "PEACH"),
            makeItem("screen", "Controle do celular", screenDone, profile.goalScreenTime, "PEACH"),
            makeItem("organization", "Organização", orgDone, profile.goalOrganization, "MIST"),
            makeItem("general", "Hábitos gerais", generalDone, profile.goalGeneral, "SAGE")
        )
    }

    fun computeAchievements(
        habits: List<Habit>,
        habitLogs: List<HabitLog>,
        focusSessions: List<FocusSession>,
        sleepLogs: List<SleepLog>,
        screenTimeLogs: List<ScreenTimeLog>,
        routines: List<RoutineItem>,
        categoryProgress: List<CategoryProgressItem>
    ): List<Achievement> {
        val totalHabitDone = habitLogs.count { it.completed }
        val totalFocus = focusSessions.count { it.completed }
        val totalPhoneFree = screenTimeLogs.count { it.entryType == ScreenTimeEntryType.PHONE_FREE_SESSION.name }
        val activeDays = (habitLogs.filter { it.completed }.map { it.dateKey } +
            focusSessions.filter { it.completed }.map { it.dateKey } +
            routines.filter { it.completed }.map { it.dateKey }).toSet().size
        val anyGoalReached = categoryProgress.any { it.percentage >= 100 }
        val sleepRegular = computeSleepRegularityPercent(sleepLogs) >= 75 && sleepLogs.size >= 3

        fun badge(id: String, title: String, desc: String, current: Int, target: Int, slot: String) =
            Achievement(
                id = id,
                title = title,
                description = desc,
                progressText = "${current.coerceAtMost(target)}/$target",
                progressFraction = (current.toFloat() / target).coerceIn(0f, 1f),
                unlocked = current >= target,
                pastelSlot = slot
            )

        return listOf(
            badge("first_habit", "Primeiro passo", "Conclua seu primeiro hábito", totalHabitDone, 1, "SAGE"),
            badge("first_focus", "Mente presente", "Finalize sua primeira sessão de foco", totalFocus, 1, "LAVENDER"),
            badge("seven_days", "Semana em movimento", "Acompanhe 7 dias diferentes", activeDays, 7, "PEACH"),
            badge("ten_focus", "Foco constante", "Complete 10 sessões de concentração", totalFocus, 10, "LAVENDER"),
            badge("first_month", "Mês organizado", "Registre atividades em 20 dias", activeDays, 20, "MIST"),
            badge("monthly_goal", "Meta alcançada", "Complete 100% de uma meta mensal", if (anyGoalReached) 1 else 0, 1, "PEACH"),
            badge("sleep_reg", "Noite regular", "Mantenha 75% de regularidade no sono (3+ registros)", if (sleepRegular) 1 else 0, 1, "MIST"),
            badge("phone_free", "Tempo offline", "Finalize 5 momentos sem celular", totalPhoneFree, 5, "SAGE")
        )
    }

    fun computeLevel(unlockedCount: Int): Pair<Int, String> = when {
        unlockedCount >= 7 -> 5 to "Mestre da Constância"
        unlockedCount >= 5 -> 4 to "Ritmo Consolidado"
        unlockedCount >= 3 -> 3 to "Disciplina Serena"
        unlockedCount >= 1 -> 2 to "Em Construção"
        else -> 1 to "Início da Jornada"
    }

    fun computeSleepRegularityPercent(sleepLogs: List<SleepLog>): Int {
        if (sleepLogs.size < 2) return if (sleepLogs.isEmpty()) 0 else 100
        val bedMinutes = sleepLogs.take(14).map {
            val parts = it.bedtime.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 23
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            // normalize around midnight
            var total = h * 60 + m
            if (total < 12 * 60) total += 24 * 60
            total
        }
        val avg = bedMinutes.average()
        val avgDeviation = bedMinutes.map { abs(it - avg) }.average()
        // 0 deviation = 100%, 120min avg deviation = 0%
        return (100 - (avgDeviation / 120.0 * 100.0)).toInt().coerceIn(0, 100)
    }

    fun generateInsights(
        habitLogs: List<HabitLog>,
        focusSessions: List<FocusSession>,
        sleepLogs: List<SleepLog>,
        routines: List<RoutineItem>,
        categoryProgress: List<CategoryProgressItem>
    ): List<InsightMessage> {
        val insights = mutableListOf<InsightMessage>()

        val topCategory = categoryProgress.filter { it.completed > 0 }.maxByOrNull { it.percentage }
        if (topCategory != null) {
            insights += InsightMessage(
                "Destaque do período",
                "${topCategory.label} está liderando sua evolução com ${topCategory.completed}/${topCategory.goal} (${topCategory.percentage}%).",
                topCategory.pastelSlot
            )
        }

        val attention = categoryProgress.filter { it.completed in 0..(it.goal - 1) }
            .minByOrNull { it.percentage }
        if (attention != null && (habitLogs.isNotEmpty() || routines.isNotEmpty())) {
            insights += InsightMessage(
                "Espaço para crescer",
                "${attention.label} está em ${attention.percentage}% da meta. Um pequeno passo hoje já ajuda a equilibrar o mês.",
                "PEACH"
            )
        }

        val totalFocusMin = focusSessions.filter { it.completed }.sumOf { it.durationMinutes }
        if (totalFocusMin > 0) {
            val avg = totalFocusMin / focusSessions.count { it.completed }.coerceAtLeast(1)
            insights += InsightMessage(
                "Concentração registrada",
                "Você acumulou ${DateUtils.formatMinutes(totalFocusMin)} em foco real, com média de ${avg}min por sessão.",
                "LAVENDER"
            )
        }

        if (sleepLogs.size >= 2) {
            val avgSleep = sleepLogs.map { it.totalMinutes }.average().toLong()
            val reg = computeSleepRegularityPercent(sleepLogs)
            insights += InsightMessage(
                "Regularidade do sono",
                "Sua média está em ${DateUtils.formatMinutes(avgSleep)} com ${reg}% de regularidade no horário de dormir.",
                "MIST"
            )
        }

        if (routines.any { it.completed }) {
            val bestHour = routines.filter { it.completed }
                .groupBy { it.startTime.take(2) }
                .maxByOrNull { it.value.size }?.key
            if (bestHour != null) {
                insights += InsightMessage(
                    "Horário mais produtivo",
                    "Seus registros indicam mais atividades concluídas por volta das ${bestHour}:00.",
                    "SAGE"
                )
            }
        }

        return insights
    }
}
