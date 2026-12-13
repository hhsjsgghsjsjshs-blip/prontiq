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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusSession
import com.example.data.model.Habit
import com.example.data.model.RoutineBlock
import com.example.data.model.ScreenTimeLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqGlowHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ScreenTeal
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
    profile: UserProfile,
    habits: List<Habit>,
    routineBlocks: List<RoutineBlock>,
    focusSessions: List<FocusSession>,
    sleepLogs: List<SleepLog>,
    screenTimeLogs: List<ScreenTimeLog>,
    onToggleHabit: (Habit) -> Unit,
    onToggleRoutine: (RoutineBlock) -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenRelationships: () -> Unit,
    onOpenHabits: () -> Unit
) {
    val today = remember { DateUtils.todayIso() }
    val todayDow = remember { DateUtils.isoDayOfWeek(today).toLong() }

    val activeHabitsToday = remember(habits, todayDow) {
        habits.filter { !it.paused && (it.daysOfWeek.isEmpty() || it.daysOfWeek.contains(todayDow)) }
    }
    val completedHabitsToday = activeHabitsToday.count { it.completedDates.contains(today) }
    val pendingHabitsToday = (activeHabitsToday.size - completedHabitsToday).coerceAtLeast(0)

    val todayRoutine = remember(routineBlocks, today) {
        routineBlocks.filter { it.date == today }
    }
    val completedRoutineToday = todayRoutine.count { it.completed }
    val pendingTasks = pendingHabitsToday + (todayRoutine.size - completedRoutineToday).coerceAtLeast(0)

    val totalItemsToday = activeHabitsToday.size + todayRoutine.size
    val doneItemsToday = completedHabitsToday + completedRoutineToday
    val overallProgress = if (totalItemsToday == 0) 0f else doneItemsToday.toFloat() / totalItemsToday.toFloat()
    val overallPercent = (overallProgress * 100).toInt()

    val focusMinutesToday = remember(focusSessions, today) {
        focusSessions.filter { it.date == today }.sumOf { it.durationMinutes }
    }
    val latestSleep = remember(sleepLogs) { sleepLogs.firstOrNull() }
    val todayScreenTime = remember(screenTimeLogs, today) { screenTimeLogs.firstOrNull { it.date == today } }

    val streakDays = remember(habits, focusSessions, sleepLogs, today) {
        val dates = (habits.flatMap { it.completedDates } + focusSessions.map { it.date } + sleepLogs.map { it.date }).toSet()
        DateUtils.calculateStreakDays(dates, today)
    }

    val upcomingRoutine = remember(todayRoutine) {
        todayRoutine.filter { !it.completed }.take(3)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateUtils.greetingForCurrentHour()}, ${profile.displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = DateUtils.formatDisplayDate(today),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .clickable { onOpenAchievements() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = "Sequência de dias",
                        tint = WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${streakDays}d",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Hero Progress Card: "Minha evolução de hoje"
        item {
            ProntiqGlowHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Minha evolução de hoje",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = when {
                                totalItemsToday == 0 -> "Organize seu dia"
                                overallPercent == 100 -> "Dia concluído!"
                                overallPercent >= 50 -> "Excelente ritmo"
                                else -> "Um passo de cada vez"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$doneItemsToday de $totalItemsToday atividades realizadas • $pendingTasks pendentes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onOpenRoutine,
                            modifier = Modifier.testTag("dashboard_view_all_activities_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Ver todas as atividades",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    CircularProgressRing(
                        progress = overallProgress,
                        size = 104.dp,
                        strokeWidth = 10.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$overallPercent%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "hoje",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                LabeledProgressBar(
                    title = "Hábitos concluídos",
                    valueLabel = "$completedHabitsToday de ${activeHabitsToday.size}",
                    percent = if (activeHabitsToday.isEmpty()) 0 else (completedHabitsToday * 100) / activeHabitsToday.size,
                    fraction = if (activeHabitsToday.isEmpty()) 0f else completedHabitsToday.toFloat() / activeHabitsToday.size
                )
            }
        }

        // Metric Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniTile(
                    label = "Hábitos feitos",
                    value = "$completedHabitsToday/${activeHabitsToday.size}",
                    icon = Icons.Outlined.CheckCircle,
                    accent = SuccessGreen,
                    onClick = onOpenHabits,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    label = "Pendentes",
                    value = "$pendingTasks",
                    icon = Icons.Outlined.CalendarToday,
                    accent = WarningAmber,
                    onClick = onOpenRoutine,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (profile.dashboardShowFocus || profile.dashboardShowSleep) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (profile.dashboardShowFocus) {
                        MetricMiniTile(
                            label = "Foco hoje",
                            value = DateUtils.formatMinutesAsHours(focusMinutesToday),
                            icon = Icons.Outlined.Timer,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenFocus,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (profile.dashboardShowSleep) {
                        MetricMiniTile(
                            label = "Último sono",
                            value = if (latestSleep != null) DateUtils.formatMinutesAsHours(latestSleep.durationMinutes) else "Sem reg.",
                            icon = Icons.Outlined.Bedtime,
                            accent = SleepIndigo,
                            onClick = onOpenSleep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (profile.dashboardShowScreenTime) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniTile(
                        label = "Tempo de tela",
                        value = if (todayScreenTime != null) DateUtils.formatMinutesAsHours(todayScreenTime.totalMinutes) else "Registrar",
                        icon = Icons.Outlined.PhoneAndroid,
                        accent = ScreenTeal,
                        onClick = onOpenScreenTime,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = "Relações & Conquistas",
                        value = "Explorar",
                        icon = Icons.Outlined.FavoriteBorder,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenRelationships,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Module Pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickChip("Rotina", Icons.Outlined.CalendarToday, Modifier.weight(1f), onOpenRoutine)
                QuickChip("Sono", Icons.Outlined.Bedtime, Modifier.weight(1f), onOpenSleep)
                QuickChip("Tela", Icons.Outlined.PhoneAndroid, Modifier.weight(1f), onOpenScreenTime)
                QuickChip("Conquistas", Icons.Outlined.EmojiEvents, Modifier.weight(1f), onOpenAchievements)
            }
        }

        // Upcoming Routine Activities
        item {
            SectionHeader(
                title = "Próximas atividades",
                subtitle = "Organize sua linha do tempo diária",
                actionLabel = "Ver agenda",
                onAction = onOpenRoutine
            )
        }

        if (upcomingRoutine.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarToday,
                    title = "Nenhuma atividade pendente",
                    description = "Planeje seus blocos de estudo, treino, leitura e descanso na agenda.",
                    actionLabel = "Organizar rotina",
                    onAction = onOpenRoutine
                )
            }
        } else {
            items(upcomingRoutine, key = { it.id }) { block ->
                ProntiqCard(onClick = { onToggleRoutine(block) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = block.startTime,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${block.startTime} – ${block.endTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (block.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = "Marcar atividade",
                            tint = if (block.completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Habits Today
        item {
            SectionHeader(
                title = "Hábitos de hoje",
                actionLabel = "Gerenciar",
                onAction = onOpenHabits
            )
        }

        if (activeHabitsToday.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Comece criando um hábito",
                    description = "Defina seus próprios hábitos no seu ritmo, sem pressão de perfeição.",
                    actionLabel = "Criar hábito",
                    onAction = onOpenHabits
                )
            }
        } else {
            items(activeHabitsToday.take(5), key = { it.id }) { habit ->
                val done = habit.completedDates.contains(today)
                ProntiqCard(onClick = { onToggleHabit(habit) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) SuccessGreen.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (done) "Concluído" else "Marcar como concluído",
                                tint = if (done) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${habit.categoryEnum().shortLabel} • ${habit.scheduledTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (done) {
                            Text(
                                text = "Feito",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
