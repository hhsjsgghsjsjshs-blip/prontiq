package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.ProntiqAnalytics
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenTimeEntryType
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqProgressBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.ProntiqColors
import com.example.ui.viewmodel.FocusTimerUiState
import com.example.ui.viewmodel.ProntiqDataState

@Composable
fun DashboardScreen(
    data: ProntiqDataState,
    focusTimer: FocusTimerUiState,
    onToggleHabitDone: (Habit, String, Boolean) -> Unit,
    onToggleRoutineDone: (RoutineItem) -> Unit,
    onNavigateTab: (Int) -> Unit
) {
    val todayKey = remember { DateUtils.todayKey() }
    val greeting = remember { DateUtils.greetingForHour() }
    val readableDate = remember { DateUtils.readableToday() }

    val scheduledHabits = remember(data.habits, todayKey) {
        data.habits.filter { ProntiqAnalytics.isHabitScheduledForDate(it, todayKey) }
    }
    val completedHabitIds = remember(data.habitLogs, todayKey) {
        data.habitLogs.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
    }
    val todayRoutines = remember(data.routines, todayKey) {
        data.routines.filter { it.dateKey == todayKey }.sortedBy { it.startTime }
    }

    val totalItems = scheduledHabits.size + todayRoutines.size
    val doneHabits = scheduledHabits.count { completedHabitIds.contains(it.id) }
    val pendingHabits = (scheduledHabits.size - doneHabits).coerceAtLeast(0)
    val doneRoutines = todayRoutines.count { it.completed }
    val doneItems = doneHabits + doneRoutines
    val progress = if (totalItems > 0) doneItems.toFloat() / totalItems else 0f
    val percent = (progress * 100f).toInt()

    val streak = remember(data.habitLogs, data.routines, data.focusSessions) {
        ProntiqAnalytics.currentStreak(data.habitLogs, data.routines, data.focusSessions)
    }
    val focusMinutesToday = remember(data.focusSessions, todayKey) {
        data.focusSessions.filter { it.dateKey == todayKey && it.completed }.sumOf { it.durationMinutes }
    }
    val latestSleep = remember(data.sleepLogs) { data.sleepLogs.firstOrNull() }
    val screenToday = remember(data.screenTimeLogs, todayKey) {
        data.screenTimeLogs
            .filter { it.dateKey == todayKey && it.entryType == ScreenTimeEntryType.DAILY_MANUAL.name }
            .sumOf { it.totalMinutes }
    }
    val upcomingRoutines = remember(todayRoutines) {
        todayRoutines.filter { !it.completed }.take(4)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting Header
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = readableDate,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$greeting, ${data.profile.displayName.substringBefore(" ")}!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.slogan),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Focus Banner (when running in background)
            if (focusTimer.isActive) {
                item {
                    val m = focusTimer.remainingSeconds / 60
                    val s = focusTimer.remainingSeconds % 60
                    ProntiqCard(
                        containerColor = ProntiqColors.pastels.lavender,
                        onClick = { onNavigateTab(2) },
                        modifier = Modifier.fillMaxWidth().testTag("active_focus_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Foco ativo",
                                    tint = ProntiqColors.pastels.onLavender
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (focusTimer.isBreak) "Intervalo em andamento" else "Foco em andamento",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ProntiqColors.pastels.onLavender
                                    )
                                    Text(
                                        text = focusTimer.activityType.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ProntiqColors.pastels.onLavender.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Text(
                                text = String.format("%02d:%02d", m, s),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ProntiqColors.pastels.onLavender
                            )
                        }
                    }
                }
            }

            // Main Hero Card: Seu progresso de hoje
            item {
                ProntiqCard(
                    containerColor = ProntiqColors.pastels.lavender.copy(alpha = 0.85f),
                    contentPadding = 22.dp,
                    cornerRadius = 26.dp,
                    modifier = Modifier.fillMaxWidth().testTag("today_progress_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_progress_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ProntiqColors.pastels.onLavender
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (totalItems == 0) {
                                    "Adicione hábitos ou atividades para começar."
                                } else {
                                    "$doneItems de $totalItems atividades concluídas"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ProntiqColors.pastels.onLavender
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    ProntiqProgressBar(
                        progress = progress,
                        trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        fillColor = MaterialTheme.colorScheme.primary,
                        height = 12.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SummaryChip("Concluídos: $doneHabits", Modifier.weight(1f))
                        SummaryChip("Pendentes: $pendingHabits", Modifier.weight(1f))
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AssistChip(
                        onClick = { onNavigateTab(2) },
                        label = { Text("Cronômetro") },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("quick_focus_button")
                    )
                    AssistChip(
                        onClick = { onNavigateTab(1) },
                        label = { Text("Hábitos") },
                        leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("quick_habits_button")
                    )
                    AssistChip(
                        onClick = { onNavigateTab(3) },
                        label = { Text("Evolução") },
                        leadingIcon = { Icon(Icons.Rounded.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("quick_evolution_button")
                    )
                }
            }

            // Stats 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Sequência",
                            value = "$streak ${if (streak == 1) "dia" else "dias"}",
                            pastelSlot = "PEACH",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateTab(3) }
                        )
                        StatTile(
                            icon = Icons.Rounded.Timer,
                            label = "Foco hoje",
                            value = DateUtils.formatMinutes(focusMinutesToday),
                            pastelSlot = "LAVENDER",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateTab(2) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(
                            icon = Icons.Rounded.Bedtime,
                            label = "Último sono",
                            value = latestSleep?.let { DateUtils.formatMinutes(it.totalMinutes) } ?: "Sem registro",
                            pastelSlot = "MIST",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateTab(2) }
                        )
                        StatTile(
                            icon = Icons.Rounded.PhoneAndroid,
                            label = "Tela hoje",
                            value = if (screenToday > 0) DateUtils.formatMinutes(screenToday) else "Manual",
                            pastelSlot = "SAGE",
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateTab(2) }
                        )
                    }
                }
            }

            // Sua rotina de hoje (Habits + Routine)
            item {
                SectionHeader(
                    title = stringResource(R.string.today_routine_title),
                    actionLabel = "Gerenciar",
                    onAction = { onNavigateTab(1) }
                )
            }

            if (scheduledHabits.isEmpty() && todayRoutines.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Schedule,
                        title = "Seu dia está livre para ser planejado",
                        message = "Crie hábitos ou organize sua rotina na aba Hábitos para acompanhar tudo aqui.",
                        pastelSlot = "MIST"
                    )
                }
            } else {
                items(todayRoutines, key = { "rt_${it.id}" }) { item ->
                    val cat = HabitCategory.safeValueOf(item.category)
                    DashboardChecklistRow(
                        title = item.title,
                        subtitle = "${item.startTime} - ${item.endTime}",
                        categoryLabel = cat.label,
                        pastelSlot = cat.pastelSlot,
                        completed = item.completed,
                        onToggle = { onToggleRoutineDone(item) }
                    )
                }
                items(scheduledHabits, key = { "hb_${it.id}" }) { habit ->
                    val done = completedHabitIds.contains(habit.id)
                    val cat = HabitCategory.safeValueOf(habit.category)
                    DashboardChecklistRow(
                        title = habit.name,
                        subtitle = habit.time.ifBlank { "Hábito do dia" },
                        categoryLabel = cat.label,
                        pastelSlot = cat.pastelSlot,
                        completed = done,
                        onToggle = { onToggleHabitDone(habit, todayKey, !done) }
                    )
                }
            }

            // Próximas atividades
            if (upcomingRoutines.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(title = stringResource(R.string.upcoming_title))
                }
                item {
                    ProntiqCard(containerColor = ProntiqColors.pastels.mist.copy(alpha = 0.55f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            upcomingRoutines.forEach { rt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rt.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = HabitCategory.safeValueOf(rt.category).label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    CategoryBadge(label = rt.startTime, pastelSlot = "MIST")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun SummaryChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DashboardChecklistRow(
    title: String,
    subtitle: String,
    categoryLabel: String,
    pastelSlot: String,
    completed: Boolean,
    onToggle: () -> Unit
) {
    ProntiqCard(
        containerColor = if (completed) ProntiqColors.pastels.sage.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        contentPadding = 14.dp,
        cornerRadius = 18.dp,
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Concluído",
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CategoryBadge(label = categoryLabel, pastelSlot = pastelSlot)
        }
    }
}
