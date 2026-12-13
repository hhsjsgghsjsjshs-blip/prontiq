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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FocusActivityType
import com.example.data.model.FocusLevel
import com.example.data.model.FocusSession
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqGlowHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.state.FocusTimerState
import com.example.ui.theme.SuccessGreen
import com.example.util.DateUtils

@Composable
fun FocusScreen(
    timer: FocusTimerState,
    sessions: List<FocusSession>,
    onSelectLevel: (FocusLevel) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSetBreakMinutes: (Int) -> Unit,
    onSelectActivity: (FocusActivityType) -> Unit,
    onLabelChange: (String) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onFinishEarly: () -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val today = remember { DateUtils.todayIso() }
    val monthPrefix = remember { DateUtils.currentMonthPrefix() }
    val todayTotal = remember(sessions, today) {
        sessions.filter { it.date == today }.sumOf { it.durationMinutes }
    }
    val monthTotal = remember(sessions, monthPrefix) {
        sessions.filter { it.date.startsWith(monthPrefix) }.sumOf { it.durationMinutes }
    }

    var customMinutesText by remember { mutableStateOf("") }

    val progress = if (timer.totalSeconds <= 0L) 0f
    else 1f - (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Modo Foco",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Concentre-se com cronômetro contínuo mesmo ao navegar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Totals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniTile(
                    label = "Foco hoje",
                    value = DateUtils.formatMinutesAsHours(todayTotal),
                    icon = Icons.Outlined.Timer,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniTile(
                    label = "Foco no mês",
                    value = DateUtils.formatMinutesAsHours(monthTotal),
                    icon = Icons.Outlined.Timer,
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Main Countdown Hero Card
        item {
            ProntiqGlowHeroCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (timer.isBreakPhase) "INTERVALO DE DESCANSO" else timer.activityType.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timer.isBreakPhase) SuccessGreen else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))

                    CircularProgressRing(
                        progress = progress,
                        size = 210.dp,
                        strokeWidth = 14.dp,
                        progressColor = if (timer.isBreakPhase) SuccessGreen else MaterialTheme.colorScheme.primary
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatTimerSeconds(timer.remainingSeconds),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    timer.isRunning -> "Em andamento"
                                    timer.hasStarted -> "Pausado"
                                    timer.isBreakPhase -> "Descanso de ${timer.breakMinutes} min"
                                    else -> "Pronto para focar"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (timer.lastCompletedMessage != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = timer.lastCompletedMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        if (!timer.isRunning) {
                            Button(
                                onClick = onStartOrResume,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("focus_start_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timer.isBreakPhase) SuccessGreen else MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (timer.hasStarted) "Continuar" else "Iniciar")
                            }
                        } else {
                            Button(
                                onClick = onPause,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("focus_pause_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Pausar")
                            }
                        }

                        if (timer.hasStarted || timer.isRunning || timer.isBreakPhase) {
                            OutlinedButton(
                                onClick = onFinishEarly,
                                modifier = Modifier.height(50.dp).testTag("focus_finish_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Finalizar")
                            }
                        }
                    }
                }
            }
        }

        // Level & Duration Config
        item {
            ProntiqCard {
                Text("Nível de experiência", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusLevel.entries.forEach { level ->
                        FilterChip(
                            selected = timer.selectedLevel == level,
                            onClick = { onSelectLevel(level) },
                            label = { Text(level.label) },
                            enabled = !timer.isRunning
                        )
                    }
                }
                Text(
                    text = timer.selectedLevel.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text("Duração da sessão", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    timer.selectedLevel.presets.forEach { mins ->
                        FilterChip(
                            selected = timer.selectedMinutes == mins && !timer.isBreakPhase,
                            onClick = { onSelectDuration(mins) },
                            label = { Text("${mins} min") },
                            enabled = !timer.isRunning
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { customMinutesText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Personalizado (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        enabled = !timer.isRunning
                    )
                    Button(
                        onClick = {
                            customMinutesText.toIntOrNull()?.let { onSelectDuration(it) }
                        },
                        enabled = !timer.isRunning && (customMinutesText.toIntOrNull() ?: 0) >= 1,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Definir")
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Intervalo de descanso: ${timer.breakMinutes} min", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20).forEach { brk ->
                        FilterChip(
                            selected = timer.breakMinutes == brk,
                            onClick = { onSetBreakMinutes(brk) },
                            label = { Text("${brk}m") }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("O que você está fazendo?", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusActivityType.entries.forEach { act ->
                        FilterChip(
                            selected = timer.activityType == act,
                            onClick = { onSelectActivity(act) },
                            label = { Text(act.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = timer.label,
                    onValueChange = onLabelChange,
                    label = { Text("Tema ou matéria (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Session History
        item {
            SectionHeader(
                title = "Histórico de sessões",
                subtitle = "${sessions.size} sessões registradas"
            )
        }

        if (sessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Timer,
                    title = "Nenhuma sessão registrada",
                    description = "Inicie sua primeira sessão acima para construir seu histórico real de concentração."
                )
            }
        } else {
            items(sessions.take(20), key = { it.id }) { session ->
                ProntiqCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.label.ifBlank { session.activityEnum().label },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${session.activityEnum().label} • ${DateUtils.formatShortDate(session.date)} • ${session.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${session.durationMinutes}m",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onDeleteSession(session.id) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Remover sessão",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
