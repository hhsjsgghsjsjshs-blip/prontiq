package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.analytics.ProntiqAnalytics
import com.example.data.model.HabitCategory
import com.example.data.model.ScreenTimeEntryType
import com.example.data.model.StatsPeriod
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqProgressBar
import com.example.ui.components.pastelBgFor
import com.example.ui.components.pastelContentFor
import com.example.ui.theme.ProntiqColors
import com.example.ui.viewmodel.ProntiqDataState
import java.util.Calendar

@Composable
fun EvolutionScreen(
    data: ProntiqDataState
) {
    val now = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var period by remember(data.profile.statsDefaultPeriod) {
        mutableStateOf(StatsPeriod.safeValueOf(data.profile.statsDefaultPeriod))
    }
    var selectedDayNumber by remember { mutableStateOf<Int?>(null) }

    val dailyCounts = remember(selectedYear, selectedMonth, data.habitLogs, data.routines, data.focusSessions) {
        ProntiqAnalytics.monthlyDailyCounts(selectedYear, selectedMonth, data.habitLogs, data.routines, data.focusSessions)
    }
    val categoryProgress = remember(data, period, selectedYear, selectedMonth) {
        ProntiqAnalytics.categoryProgressForPeriod(
            profile = data.profile,
            habitLogs = data.habitLogs,
            routines = data.routines,
            focusSessions = data.focusSessions,
            sleepLogs = data.sleepLogs,
            screenTimeLogs = data.screenTimeLogs,
            period = period,
            year = selectedYear,
            monthZeroBased = selectedMonth
        )
    }
    val achievements = remember(data, categoryProgress) {
        ProntiqAnalytics.computeAchievements(
            habits = data.habits,
            habitLogs = data.habitLogs,
            focusSessions = data.focusSessions,
            sleepLogs = data.sleepLogs,
            screenTimeLogs = data.screenTimeLogs,
            routines = data.routines,
            categoryProgress = categoryProgress
        )
    }
    val unlockedCount = achievements.count { it.unlocked }
    val (level, levelName) = remember(unlockedCount) { ProntiqAnalytics.computeLevel(unlockedCount) }
    val insights = remember(data, categoryProgress) {
        ProntiqAnalytics.generateInsights(
            habitLogs = data.habitLogs,
            focusSessions = data.focusSessions,
            sleepLogs = data.sleepLogs,
            routines = data.routines,
            categoryProgress = categoryProgress
        )
    }

    val monthPrefix = remember(selectedYear, selectedMonth) { DateUtils.monthPrefix(selectedYear, selectedMonth) }
    val totalHabitsMonth = data.habitLogs.count { it.completed && it.dateKey.startsWith(monthPrefix) }
    val totalFocusHoursMonth = data.focusSessions.filter { it.completed && it.dateKey.startsWith(monthPrefix) }.sumOf { it.durationMinutes } / 60f
    val totalWorkoutsMonth = data.habitLogs.count { it.completed && it.category == HabitCategory.EXERCISE.name && it.dateKey.startsWith(monthPrefix) } +
        data.routines.count { it.completed && it.category == HabitCategory.EXERCISE.name && it.dateKey.startsWith(monthPrefix) }
    val avgSleepMonth = remember(data.sleepLogs, monthPrefix) {
        val list = data.sleepLogs.filter { it.dateKey.startsWith(monthPrefix) }
        if (list.isEmpty()) 0L else list.map { it.totalMinutes }.average().toLong()
    }
    val phoneFreeMonth = data.screenTimeLogs.count {
        it.entryType == ScreenTimeEntryType.PHONE_FREE_SESSION.name && it.dateKey.startsWith(monthPrefix)
    }
    val goalsMet = categoryProgress.count { it.percentage >= 100 }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Minha Evolução",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StatsPeriod.entries) { p ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(p.label) }
                        )
                    }
                }
            }

            // Month navigation
            item {
                ProntiqCard(contentPadding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (selectedMonth == 0) {
                                selectedMonth = 11
                                selectedYear -= 1
                            } else selectedMonth -= 1
                            selectedDayNumber = null
                        }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mês anterior")
                        }
                        Text(
                            text = DateUtils.monthTitle(selectedYear, selectedMonth),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            if (selectedMonth == 11) {
                                selectedMonth = 0
                                selectedYear += 1
                            } else selectedMonth += 1
                            selectedDayNumber = null
                        }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Próximo mês")
                        }
                    }
                }
            }

            // Daily Bar Chart
            item {
                ProntiqCard {
                    Text("Atividades concluídas por dia", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${dailyCounts.size} dias neste mês • Total: ${dailyCounts.sum()} conclusões",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    val barColor = MaterialTheme.colorScheme.primary
                    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
                    val maxVal = (dailyCounts.maxOrNull() ?: 1).coerceAtLeast(1)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        val count = dailyCounts.size.coerceAtLeast(1)
                        val gap = 3.dp.toPx()
                        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                        dailyCounts.forEachIndexed { idx, value ->
                            val frac = value.toFloat() / maxVal.toFloat()
                            val barH = if (value > 0) (frac * size.height).coerceAtLeast(10.dp.toPx()) else 6.dp.toPx()
                            val x = idx * (barW + gap)
                            val y = size.height - barH
                            drawRoundRect(
                                color = if (value > 0) barColor else emptyBarColor,
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Dia 1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Dia ${dailyCounts.size / 2}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Dia ${dailyCounts.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Monthly Summary Grid
            item {
                ProntiqCard(containerColor = ProntiqColors.pastels.mist.copy(alpha = 0.55f)) {
                    Text("Resumo mensal", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniMetric("Hábitos", "$totalHabitsMonth")
                        MiniMetric("Foco", String.format("%.1fh", totalFocusHoursMonth))
                        MiniMetric("Treinos", "$totalWorkoutsMonth")
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniMetric("Sono médio", if (avgSleepMonth > 0) DateUtils.formatMinutes(avgSleepMonth) else "—")
                        MiniMetric("Sem celular", "$phoneFreeMonth")
                        MiniMetric("Metas 100%", "$goalsMet")
                    }
                }
            }

            // Category Progress Bars
            item {
                ProntiqCard {
                    Text("Progresso por categoria (${period.label})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        categoryProgress.forEach { cat ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${cat.completed}/${cat.goal} — ${cat.percentage}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pastelContentFor(cat.pastelSlot)
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                ProntiqProgressBar(
                                    progress = cat.percentage / 100f,
                                    fillColor = pastelContentFor(cat.pastelSlot),
                                    trackColor = pastelBgFor(cat.pastelSlot).copy(alpha = 0.6f),
                                    height = 9.dp
                                )
                            }
                        }
                    }
                }
            }

            // Consistency Calendar Heatmap
            item {
                val offset = remember(selectedYear, selectedMonth) { DateUtils.firstDayOffsetSunday(selectedYear, selectedMonth) }
                ProntiqCard {
                    Text("Calendário de consistência", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Toque em um dia para ver o total de atividades realizadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val totalCells = offset + dailyCounts.size
                    val rows = (totalCells + 6) / 7
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - offset + 1
                                    if (dayNum in 1..dailyCounts.size) {
                                        val count = dailyCounts[dayNum - 1]
                                        val bg = when {
                                            count >= 5 -> MaterialTheme.colorScheme.primary
                                            count >= 3 -> ProntiqColors.pastels.lavender
                                            count >= 1 -> ProntiqColors.pastels.sage
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        }
                                        val txtColor = if (count >= 5) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                                .clickable { selectedDayNumber = dayNum },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = txtColor
                                            )
                                        }
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (selectedDayNumber != null) {
                        val d = selectedDayNumber!!
                        val key = String.format("%s-%02d", monthPrefix, d)
                        val count = dailyCounts.getOrNull(d - 1) ?: 0
                        Spacer(Modifier.height(10.dp))
                        CategoryBadge(
                            label = "${DateUtils.readableDateKey(key)}: $count ${if (count == 1) "atividade concluída" else "atividades concluídas"}",
                            pastelSlot = "LAVENDER"
                        )
                    }
                }
            }

            // Relatório de Evolução Inteligente
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Relatório de Evolução", style = MaterialTheme.typography.titleLarge)
                }
            }
            if (insights.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AutoGraph,
                        title = "Ainda reunindo seus dados reais",
                        message = "Conclua hábitos, sessões de foco ou registre seu sono para receber análises baseadas na sua rotina.",
                        pastelSlot = "LAVENDER"
                    )
                }
            } else {
                items(insights) { insight ->
                    ProntiqCard(containerColor = pastelBgFor(insight.pastelSlot).copy(alpha = 0.65f), contentPadding = 14.dp) {
                        Text(insight.title, style = MaterialTheme.typography.titleSmall, color = pastelContentFor(insight.pastelSlot))
                        Spacer(Modifier.height(4.dp))
                        Text(insight.body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Conquistas e Recompensas
            item {
                ProntiqCard(containerColor = ProntiqColors.pastels.peach.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Conquistas • Nível $level", style = MaterialTheme.typography.titleMedium)
                            Text(levelName, style = MaterialTheme.typography.bodySmall, color = ProntiqColors.pastels.onPeach)
                        }
                        CategoryBadge("$unlockedCount/${achievements.size}", "PEACH")
                    }
                    Spacer(Modifier.height(10.dp))
                    ProntiqProgressBar(
                        progress = unlockedCount.toFloat() / achievements.size.coerceAtLeast(1),
                        fillColor = ProntiqColors.pastels.onPeach
                    )
                }
            }

            items(achievements, key = { it.id }) { badge ->
                ProntiqCard(
                    containerColor = if (badge.unlocked) pastelBgFor(badge.pastelSlot).copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.surface,
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (badge.unlocked) pastelBgFor(badge.pastelSlot)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = badge.title,
                                tint = if (badge.unlocked) pastelContentFor(badge.pastelSlot) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.title, style = MaterialTheme.typography.titleSmall)
                            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            ProntiqProgressBar(
                                progress = badge.progressFraction,
                                fillColor = pastelContentFor(badge.pastelSlot),
                                height = 6.dp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(badge.progressText, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
