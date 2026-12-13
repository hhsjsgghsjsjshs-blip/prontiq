package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.analytics.ProntiqAnalytics
import com.example.data.model.FocusActivityType
import com.example.data.model.FocusLevel
import com.example.data.model.ScreenTimeEntryType
import com.example.data.model.SleepLog
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqProgressBar
import com.example.ui.components.SegmentedPillRow
import com.example.ui.components.StatTile
import com.example.ui.theme.ProntiqColors
import com.example.ui.viewmodel.FocusTimerUiState
import com.example.ui.viewmodel.PhoneFreeUiState
import com.example.ui.viewmodel.ProntiqDataState

@Composable
fun FocusScreen(
    data: ProntiqDataState,
    focusTimer: FocusTimerUiState,
    phoneFreeTimer: PhoneFreeUiState,
    onSelectLevel: (FocusLevel) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectActivity: (FocusActivityType) -> Unit,
    onStartFocus: () -> Unit,
    onPauseFocus: () -> Unit,
    onFinishFocusEarly: () -> Unit,
    onCancelFocus: () -> Unit,
    onStartBreak: (Int) -> Unit,
    onAddSleepLog: (SleepLog) -> Unit,
    onDeleteSleepLog: (String) -> Unit,
    onAddManualScreenTime: (String, Long, Long, String) -> Unit,
    onStartPhoneFree: (Int) -> Unit,
    onStopPhoneFree: (Boolean) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Foco, 1=Meu Sono, 2=Tempo de Tela

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = when (subTab) {
                    1 -> "Meu Sono"
                    2 -> "Meu Tempo de Tela"
                    else -> "Modo Foco"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(12.dp))
            SegmentedPillRow(
                options = listOf("Foco", "Meu Sono", "Tempo de Tela"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
            Spacer(Modifier.height(14.dp))

            when (subTab) {
                0 -> FocusTimerTab(
                    data = data,
                    timer = focusTimer,
                    onSelectLevel = onSelectLevel,
                    onSelectDuration = onSelectDuration,
                    onSelectActivity = onSelectActivity,
                    onStart = onStartFocus,
                    onPause = onPauseFocus,
                    onFinishEarly = onFinishFocusEarly,
                    onCancel = onCancelFocus,
                    onStartBreak = onStartBreak
                )

                1 -> SleepTrackerTab(
                    data = data,
                    onAddSleepLog = onAddSleepLog,
                    onDeleteSleepLog = onDeleteSleepLog
                )

                else -> ScreenTimeTab(
                    data = data,
                    phoneFreeTimer = phoneFreeTimer,
                    onAddManualScreenTime = onAddManualScreenTime,
                    onStartPhoneFree = onStartPhoneFree,
                    onStopPhoneFree = onStopPhoneFree
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTimerTab(
    data: ProntiqDataState,
    timer: FocusTimerUiState,
    onSelectLevel: (FocusLevel) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectActivity: (FocusActivityType) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onFinishEarly: () -> Unit,
    onCancel: () -> Unit,
    onStartBreak: (Int) -> Unit
) {
    var customMinutesText by remember { mutableStateOf("35") }
    val todayKey = remember { DateUtils.todayKey() }
    val weekStart = remember(todayKey) { DateUtils.shiftDateKey(todayKey, -6) }
    val monthPrefix = remember(todayKey) { todayKey.take(7) }

    val focusToday = remember(data.focusSessions, todayKey) {
        data.focusSessions.filter { it.completed && it.dateKey == todayKey }.sumOf { it.durationMinutes }
    }
    val focusWeek = remember(data.focusSessions, weekStart) {
        data.focusSessions.filter { it.completed && it.dateKey >= weekStart }.sumOf { it.durationMinutes }
    }
    val focusMonth = remember(data.focusSessions, monthPrefix) {
        data.focusSessions.filter { it.completed && it.dateKey.startsWith(monthPrefix) }.sumOf { it.durationMinutes }
    }
    val completedCount = remember(data.focusSessions) { data.focusSessions.count { it.completed } }
    val avgFocus = if (completedCount > 0) data.focusSessions.filter { it.completed }.sumOf { it.durationMinutes } / completedCount else 0L

    val ringProgress by animateFloatAsState(
        targetValue = if (timer.totalSeconds > 0) timer.remainingSeconds.toFloat() / timer.totalSeconds else 1f,
        animationSpec = tween(350),
        label = "focus_ring"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = if (timer.isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Circular Timer Card
        item {
            ProntiqCard(
                containerColor = if (timer.isBreak) ProntiqColors.pastels.sage.copy(alpha = 0.65f)
                else ProntiqColors.pastels.lavender.copy(alpha = 0.72f),
                contentPadding = 22.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CategoryBadge(
                        label = if (timer.isBreak) "Momento de descanso" else timer.activityType.label,
                        pastelSlot = if (timer.isBreak) "SAGE" else "LAVENDER"
                    )
                    Spacer(Modifier.height(18.dp))

                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor.copy(alpha = 0.6f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * ringProgress,
                                useCenter = false,
                                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val mins = timer.remainingSeconds / 60
                            val secs = timer.remainingSeconds % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    timer.isRunning -> "Concentrando..."
                                    timer.isActive -> "Pausado"
                                    else -> "${timer.totalSeconds / 60} min"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (!timer.isActive) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onStart,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("focus_start_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Iniciar")
                            }
                            OutlinedButton(
                                onClick = { onStartBreak(data.profile.focusBreakMinutes.toInt().coerceIn(1, 30)) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Descanso")
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = if (timer.isRunning) onPause else onStart,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (timer.isRunning) "Pausar" else "Continuar")
                            }
                            OutlinedButton(
                                onClick = onFinishEarly,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Finalizar")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = onCancel) {
                            Text("Cancelar sessão", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Level Selection (when idle)
        if (!timer.isActive) {
            item {
                ProntiqCard {
                    Text("Nível de concentração", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FocusLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = timer.level == lvl,
                                onClick = { onSelectLevel(lvl) },
                                label = { Text(lvl.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = timer.level.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))

                    if (timer.level == FocusLevel.CUSTOM) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customMinutesText,
                                onValueChange = { customMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Minutos") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val v = customMinutesText.toIntOrNull() ?: 25
                                    onSelectDuration(v.coerceIn(1, 180))
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Aplicar")
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            timer.level.presetsMinutes.forEach { min ->
                                val selected = timer.totalSeconds == min * 60
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectDuration(min) },
                                    label = { Text("$min min") }
                                )
                            }
                        }
                    }
                }
            }

            item {
                ProntiqCard {
                    Text("Tipo de atividade", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FocusActivityType.entries.forEach { act ->
                            FilterChip(
                                selected = timer.activityType == act,
                                onClick = { onSelectActivity(act) },
                                label = { Text(act.label) }
                            )
                        }
                    }
                }
            }
        }

        // Focus Stats
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Icons.Rounded.Timer, "Hoje", DateUtils.formatMinutes(focusToday), "LAVENDER", Modifier.weight(1f))
                    StatTile(Icons.Rounded.Timer, "Semana", DateUtils.formatMinutes(focusWeek), "MIST", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(Icons.Rounded.Timer, "Mês", DateUtils.formatMinutes(focusMonth), "SAGE", Modifier.weight(1f))
                    StatTile(Icons.Rounded.Check, "Sessões", "$completedCount (média ${avgFocus}m)", "PEACH", Modifier.weight(1f))
                }
            }
        }

        // History
        item {
            Text("Histórico recente", style = MaterialTheme.typography.titleLarge)
        }
        if (data.focusSessions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Timer,
                    title = "Nenhuma sessão registrada ainda",
                    message = "Inicie o cronômetro acima para registrar seu primeiro bloco de foco.",
                    pastelSlot = "LAVENDER"
                )
            }
        } else {
            items(data.focusSessions.take(15), key = { it.id }) { session ->
                ProntiqCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = FocusActivityType.safeValueOf(session.activityType).label,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${DateUtils.readableDateKey(session.dateKey)} • ${FocusLevel.safeValueOf(session.level).label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CategoryBadge(label = "${session.durationMinutes} min", pastelSlot = "LAVENDER")
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepTrackerTab(
    data: ProntiqDataState,
    onAddSleepLog: (SleepLog) -> Unit,
    onDeleteSleepLog: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val weekStart = remember { DateUtils.shiftDateKey(DateUtils.todayKey(), -6) }
    val monthPrefix = remember { DateUtils.todayKey().take(7) }
    val avgWeek = remember(data.sleepLogs, weekStart) {
        val list = data.sleepLogs.filter { it.dateKey >= weekStart }
        if (list.isEmpty()) 0L else list.map { it.totalMinutes }.average().toLong()
    }
    val avgMonth = remember(data.sleepLogs, monthPrefix) {
        val list = data.sleepLogs.filter { it.dateKey.startsWith(monthPrefix) }
        if (list.isEmpty()) 0L else list.map { it.totalMinutes }.average().toLong()
    }
    val regularity = remember(data.sleepLogs) { ProntiqAnalytics.computeSleepRegularityPercent(data.sleepLogs) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ProntiqCard(containerColor = ProntiqColors.pastels.mist.copy(alpha = 0.65f), contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ProntiqColors.pastels.onMist, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sleep_manual_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }
        }
        item {
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_sleep_log_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Registrar noite de sono")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Rounded.Bedtime, "Média semanal", if (avgWeek > 0) DateUtils.formatMinutes(avgWeek) else "—", "MIST", Modifier.weight(1f))
                StatTile(Icons.Rounded.Bedtime, "Média mensal", if (avgMonth > 0) DateUtils.formatMinutes(avgMonth) else "—", "LAVENDER", Modifier.weight(1f))
            }
        }
        item {
            ProntiqCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Regularidade dos horários", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Meta: ${DateUtils.formatMinutes(data.profile.sleepGoalMinutes)} • Dormir ${data.profile.desiredBedtime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "$regularity%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
                ProntiqProgressBar(
                    progress = regularity / 100f,
                    fillColor = ProntiqColors.pastels.onMist
                )
            }
        }

        if (data.sleepLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Bedtime,
                    title = "Nenhum registro de sono",
                    message = "Registre seus horários de dormir e acordar para acompanhar sua regularidade.",
                    pastelSlot = "MIST"
                )
            }
        } else {
            items(data.sleepLogs, key = { it.id }) { log ->
                ProntiqCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${DateUtils.readableDateKey(log.dateKey)} • ${DateUtils.formatMinutes(log.totalMinutes)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Dormiu ${log.bedtime} • Acordou ${log.wakeTime} • Qualidade ${log.quality}/5",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.notes.isNotBlank()) {
                                Text(log.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteSleepLog(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        SleepLogDialog(
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddSleepLog(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ScreenTimeTab(
    data: ProntiqDataState,
    phoneFreeTimer: PhoneFreeUiState,
    onAddManualScreenTime: (String, Long, Long, String) -> Unit,
    onStartPhoneFree: (Int) -> Unit,
    onStopPhoneFree: (Boolean) -> Unit
) {
    var selectedPfMinutes by remember { mutableIntStateOf(30) }
    var showManualDialog by remember { mutableStateOf(false) }

    val todayKey = remember { DateUtils.todayKey() }
    val yesterdayKey = remember(todayKey) { DateUtils.shiftDateKey(todayKey, -1) }
    val weekStart = remember(todayKey) { DateUtils.shiftDateKey(todayKey, -6) }

    val manualLogs = remember(data.screenTimeLogs) {
        data.screenTimeLogs.filter { it.entryType == ScreenTimeEntryType.DAILY_MANUAL.name }
    }
    val phoneFreeLogs = remember(data.screenTimeLogs) {
        data.screenTimeLogs.filter { it.entryType == ScreenTimeEntryType.PHONE_FREE_SESSION.name }
    }

    val todayMin = manualLogs.filter { it.dateKey == todayKey }.sumOf { it.totalMinutes }
    val yesterdayMin = manualLogs.filter { it.dateKey == yesterdayKey }.sumOf { it.totalMinutes }
    val studyMinToday = manualLogs.filter { it.dateKey == todayKey }.sumOf { it.studyTimeMinutes }
    val weekAvg = remember(manualLogs, weekStart) {
        val list = manualLogs.filter { it.dateKey >= weekStart }
        if (list.isEmpty()) 0L else list.map { it.totalMinutes }.average().toLong()
    }
    val limitMin = data.profile.screenTimeLimitMinutes.coerceAtLeast(15L)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ProntiqCard(containerColor = ProntiqColors.pastels.peach.copy(alpha = 0.6f), contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = ProntiqColors.pastels.onPeach, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.screen_time_manual_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Momento sem celular
        item {
            ProntiqCard(containerColor = ProntiqColors.pastels.sage.copy(alpha = 0.7f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhoneDisabled, contentDescription = null, tint = ProntiqColors.pastels.onSage)
                    Spacer(Modifier.width(8.dp))
                    Text("Momento sem celular", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                if (phoneFreeTimer.isRunning) {
                    val m = phoneFreeTimer.remainingSeconds / 60
                    val s = phoneFreeTimer.remainingSeconds % 60
                    Text(
                        text = String.format("%02d:%02d", m, s),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = ProntiqColors.pastels.onSage,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onStopPhoneFree(true) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Concluir")
                        }
                        OutlinedButton(
                            onClick = { onStopPhoneFree(false) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Text(
                        "Defina um tempo para deixar o aparelho de lado e estar presente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { min ->
                            FilterChip(
                                selected = selectedPfMinutes == min,
                                onClick = { selectedPfMinutes = min },
                                label = { Text("${min}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onStartPhoneFree(selectedPfMinutes) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("start_phone_free_button")
                    ) {
                        Text("Iniciar momento sem celular")
                    }
                }
            }
        }

        // Daily limit progress
        item {
            ProntiqCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Uso diário registrado", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${DateUtils.formatMinutes(todayMin)} / ${DateUtils.formatMinutes(limitMin)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (todayMin > limitMin) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                ProntiqProgressBar(
                    progress = (todayMin.toFloat() / limitMin).coerceIn(0f, 1f),
                    fillColor = if (todayMin > limitMin) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                val diffText = when {
                    yesterdayMin == 0L -> "Sem registro de ontem para comparar."
                    todayMin < yesterdayMin -> "${yesterdayMin - todayMin}min a menos que ontem."
                    todayMin > yesterdayMin -> "${todayMin - yesterdayMin}min a mais que ontem."
                    else -> "Mesmo tempo de ontem."
                }
                Text(diffText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showManualDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Registrar tempo de tela manualmente")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(Icons.Rounded.PhoneAndroid, "Média semanal", if (weekAvg > 0) DateUtils.formatMinutes(weekAvg) else "—", "PEACH", Modifier.weight(1f))
                StatTile(Icons.Rounded.PhoneAndroid, "Durante estudo", DateUtils.formatMinutes(studyMinToday), "MIST", Modifier.weight(1f))
            }
        }

        item { Text("Histórico sem celular", style = MaterialTheme.typography.titleLarge) }
        if (phoneFreeLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PhoneDisabled,
                    title = "Nenhuma sessão offline ainda",
                    message = "Experimente iniciar 15 ou 30 minutos longe do celular acima.",
                    pastelSlot = "SAGE"
                )
            }
        } else {
            items(phoneFreeLogs.take(10), key = { it.id }) { item ->
                ProntiqCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(DateUtils.readableDateKey(item.dateKey), style = MaterialTheme.typography.titleSmall)
                            Text(item.notes.ifBlank { "Momento sem celular" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        CategoryBadge(label = "${item.phoneFreeMinutes} min", pastelSlot = "SAGE")
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        var totalStr by remember { mutableStateOf("90") }
        var studyStr by remember { mutableStateOf("15") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Registrar tempo de tela") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = totalStr,
                        onValueChange = { totalStr = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Total hoje (minutos)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = studyStr,
                        onValueChange = { studyStr = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Durante horário de estudo (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(200) },
                        label = { Text("Observação (opcional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val tot = (totalStr.toLongOrNull() ?: 0L).coerceIn(0L, 1440L)
                    val st = (studyStr.toLongOrNull() ?: 0L).coerceIn(0L, 1440L)
                    onAddManualScreenTime(DateUtils.todayKey(), tot, st, notes)
                    showManualDialog = false
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SleepLogDialog(
    onDismiss: () -> Unit,
    onSave: (SleepLog) -> Unit
) {
    var bedtime by remember { mutableStateOf("23:00") }
    var wakeTime by remember { mutableStateOf("07:00") }
    var fallAsleep by remember { mutableStateOf("15") }
    var awakenings by remember { mutableStateOf("0") }
    var quality by remember { mutableFloatStateOf(4f) }
    var notes by remember { mutableStateOf("") }

    val calculated = DateUtils.calculateSleepMinutes(bedtime, wakeTime, fallAsleep.toLongOrNull() ?: 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar sono") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bedtime,
                        onValueChange = { bedtime = it.take(5) },
                        label = { Text("Dormiu") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = wakeTime,
                        onValueChange = { wakeTime = it.take(5) },
                        label = { Text("Acordou") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "Duração calculada: ${DateUtils.formatMinutes(calculated)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fallAsleep,
                        onValueChange = { fallAsleep = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Adormecer (m)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = awakenings,
                        onValueChange = { awakenings = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Despertares") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = ProntiqColors.pastels.onPeach, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Qualidade percebida: ${quality.toInt()}/5", style = MaterialTheme.typography.bodySmall)
                }
                Slider(value = quality, onValueChange = { quality = it }, valueRange = 1f..5f, steps = 3)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Observações (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val safeBed = if (Regex("^[0-9]{2}:[0-9]{2}$").matches(bedtime)) bedtime else "23:00"
                val safeWake = if (Regex("^[0-9]{2}:[0-9]{2}$").matches(wakeTime)) wakeTime else "07:00"
                val fallMin = (fallAsleep.toLongOrNull() ?: 0L).coerceIn(0L, 300L)
                val total = DateUtils.calculateSleepMinutes(safeBed, safeWake, fallMin)
                onSave(
                    SleepLog(
                        dateKey = DateUtils.todayKey(),
                        bedtime = safeBed,
                        wakeTime = safeWake,
                        fallAsleepMinutes = fallMin,
                        totalMinutes = total,
                        quality = quality.toLong().coerceIn(1L, 5L),
                        awakenings = (awakenings.toLongOrNull() ?: 0L).coerceIn(0L, 30L),
                        notes = notes
                    )
                )
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
