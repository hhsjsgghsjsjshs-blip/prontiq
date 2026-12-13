package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.MonthlyCategoryProgress
import com.example.data.model.ReportPeriod
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.ui.components.ConsistencyHeatmapGrid
import com.example.ui.components.DynamicBarChart
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ProntiqCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ScreenTeal
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SuccessGreen
import com.example.util.DateUtils

@Composable
fun EvolutionScreen(
    profile: UserProfile,
    habits: List<Habit>,
    focusSessions: List<FocusSession>,
    sleepLogs: List<SleepLog>,
    screenTimeLogs: List<ScreenTimeLog>,
    computeMonthlyProgress: (String) -> List<MonthlyCategoryProgress>,
    onOpenAchievements: () -> Unit
) {
    var selectedPeriod by remember(profile.defaultReportPeriod) {
        mutableStateOf(ReportPeriod.fromNameSafe(profile.defaultReportPeriod))
    }
    var selectedCategory by remember { mutableStateOf<HabitCategory?>(null) }

    val initialYM = remember { DateUtils.currentYearMonth() }
    var selectedYear by remember { mutableIntStateOf(initialYM.first) }
    var selectedMonth by remember { mutableIntStateOf(initialYM.second) }

    val monthPrefix = DateUtils.yearMonthPrefix(selectedYear, selectedMonth)
    val daysInSelectedMonth = remember(selectedYear, selectedMonth) {
        DateUtils.daysInMonth(selectedYear, selectedMonth)
    }

    val chartDates = remember(selectedPeriod, daysInSelectedMonth) {
        val today = DateUtils.todayIso()
        when (selectedPeriod) {
            ReportPeriod.TODAY -> listOf(today)
            ReportPeriod.WEEK -> DateUtils.currentWeekDates(today)
            ReportPeriod.MONTH -> daysInSelectedMonth
            ReportPeriod.LAST_30 -> DateUtils.lastNDays(30, today)
            ReportPeriod.CUSTOM -> DateUtils.lastNDays(14, today)
        }
    }

    // Real activity counts per date strictly from recorded Firestore documents
    val chartValues = remember(chartDates, selectedCategory, habits, focusSessions, sleepLogs) {
        val filteredHabits = if (selectedCategory == null) habits
        else habits.filter { it.categoryEnum() == selectedCategory }

        chartDates.map { date ->
            val habitCount = filteredHabits.count { it.completedDates.contains(date) }
            val focusCount = if (selectedCategory == null || selectedCategory == HabitCategory.ESTUDOS || selectedCategory == HabitCategory.LEITURA) {
                focusSessions.count { it.date == date }
            } else 0
            val sleepCount = if (selectedCategory == HabitCategory.SONO) {
                sleepLogs.count { it.date == date }
            } else 0
            (habitCount + focusCount + sleepCount).toFloat()
        }
    }

    val heatmapCounts = remember(daysInSelectedMonth, habits, focusSessions, sleepLogs, screenTimeLogs) {
        daysInSelectedMonth.associateWith { date ->
            habits.count { it.completedDates.contains(date) } +
                focusSessions.count { it.date == date } +
                sleepLogs.count { it.date == date } +
                screenTimeLogs.count { it.date == date && it.phoneFreeMinutes > 0 }
        }
    }

    val monthlyBars = remember(monthPrefix, habits, focusSessions, sleepLogs, screenTimeLogs, profile) {
        computeMonthlyProgress(monthPrefix)
    }

    val totalInPeriod = chartValues.sum().toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Minha Evolução",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Dados reais atualizados automaticamente",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenAchievements) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = "Ver conquistas",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Period Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) }
                    )
                }
            }
        }

        // Month Navigator
        item {
            ProntiqCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (selectedMonth == 0) {
                            selectedMonth = 11
                            selectedYear -= 1
                        } else {
                            selectedMonth -= 1
                        }
                    }) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Mês anterior")
                    }
                    Text(
                        text = DateUtils.formatMonthYear(selectedYear, selectedMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = {
                        if (selectedMonth == 11) {
                            selectedMonth = 0
                            selectedYear += 1
                        } else {
                            selectedMonth += 1
                        }
                    }) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Próximo mês")
                    }
                }
            }
        }

        // Category Dynamic Bar Chart
        item {
            ProntiqCard {
                Text(
                    text = "Atividades por dia (${selectedCategory?.shortLabel ?: "Geral"})",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$totalInPeriod registros no período selecionado",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Geral") }
                    )
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DynamicBarChart(
                    labels = chartDates.map { it.takeLast(2) },
                    values = chartValues,
                    scrollable = chartDates.size > 10,
                    height = 170.dp
                )
            }
        }

        // Monthly Progress Bars for all 8 areas
        item {
            SectionHeader(
                title = "Progresso mensal por área",
                subtitle = DateUtils.formatMonthYear(selectedYear, selectedMonth)
            )
        }

        item {
            ProntiqCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    monthlyBars.forEachIndexed { idx, item ->
                        val color = when (idx) {
                            1 -> SuccessGreen
                            2 -> SleepIndigo
                            6 -> ScreenTeal
                            else -> MaterialTheme.colorScheme.primary
                        }
                        LabeledProgressBar(
                            title = item.label,
                            valueLabel = "${item.completed} de ${item.goal} ${item.unit}",
                            percent = item.percent,
                            fraction = item.fraction,
                            color = color
                        )
                    }
                }
            }
        }

        // Consistency Heatmap Calendar
        item {
            ProntiqCard {
                Text(
                    text = "Calendário de consistência",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Quanto mais intenso o roxo, mais atividades concluídas no dia",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                ConsistencyHeatmapGrid(
                    daysInMonth = daysInSelectedMonth,
                    activityCountByDate = heatmapCounts
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
