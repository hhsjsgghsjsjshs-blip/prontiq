package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.ui.components.DynamicBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ProntiqCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils
import kotlin.math.abs

@Composable
fun SleepScreen(
    profile: UserProfile,
    sleepLogs: List<SleepLog>,
    onBack: () -> Unit,
    onSaveSleepLog: (SleepLog, () -> Unit) -> Unit,
    onDeleteSleepLog: (String) -> Unit,
    onUpdateSleepGoal: (String, String, Long) -> Unit
) {
    BackHandler { onBack() }

    val today = remember { DateUtils.todayIso() }
    val last7 = remember { DateUtils.lastNDays(7, today) }
    val monthPrefix = remember { DateUtils.currentMonthPrefix() }

    var bedtime by remember { mutableStateOf(profile.sleepTargetBedtime) }
    var wakeTime by remember { mutableStateOf(profile.sleepTargetWakeTime) }
    var fallAsleepText by remember { mutableStateOf("15") }
    var awakeningsText by remember { mutableStateOf("0") }
    var quality by remember { mutableLongStateOf(4L) }
    var notes by remember { mutableStateOf("") }

    val computedDuration = DateUtils.calculateSleepDurationMinutes(
        bedtime = bedtime,
        wakeTime = wakeTime,
        fallAsleepMinutes = fallAsleepText.toIntOrNull() ?: 15
    )

    val weekLogs = remember(sleepLogs, last7) { sleepLogs.filter { it.date in last7 } }
    val monthLogs = remember(sleepLogs, monthPrefix) { sleepLogs.filter { it.date.startsWith(monthPrefix) } }

    val weeklyAvg = if (weekLogs.isEmpty()) 0L else weekLogs.map { it.durationMinutes }.average().toLong()
    val monthlyAvg = if (monthLogs.isEmpty()) 0L else monthLogs.map { it.durationMinutes }.average().toLong()

    // Simple regularity score based on deviation from target bedtime
    val regularityPct = remember(weekLogs, profile.sleepTargetBedtime) {
        val targetMin = DateUtils.parseTimeToMinutes(profile.sleepTargetBedtime) ?: return@remember 0
        if (weekLogs.isEmpty()) return@remember 0
        val avgDiff = weekLogs.mapNotNull { log ->
            DateUtils.parseTimeToMinutes(log.bedtime)?.let { actual ->
                val raw = abs(actual - targetMin)
                minOf(raw, 1440 - raw)
            }
        }.average()
        (100 - (avgDiff / 1.5)).toInt().coerceIn(0, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Meu Sono",
            subtitle = "Registro manual e acompanhamento de regularidade",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Honest sensor notice
            item {
                ProntiqCard(borderColor = SleepIndigo.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = SleepIndigo, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "O PRONTIQ não detecta sono automaticamente sem integração com plataformas de saúde. Registre seus horários manualmente abaixo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Metrics
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricMiniTile(
                        label = "Média semanal",
                        value = if (weeklyAvg > 0) DateUtils.formatMinutesAsHours(weeklyAvg) else "—",
                        icon = Icons.Outlined.Bedtime,
                        accent = SleepIndigo,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = "Média mensal",
                        value = if (monthlyAvg > 0) DateUtils.formatMinutesAsHours(monthlyAvg) else "—",
                        icon = Icons.Outlined.Bedtime,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricMiniTile(
                        label = "Regularidade",
                        value = if (weekLogs.isEmpty()) "—" else "$regularityPct%",
                        icon = Icons.Outlined.Star,
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = "Meta diária",
                        value = DateUtils.formatMinutesAsHours(profile.sleepGoalMinutes),
                        icon = Icons.Outlined.Bedtime,
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Evolution Chart (last 7 days)
            item {
                ProntiqCard {
                    Text("Últimos 7 dias (horas dormidas)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val labels = last7.map { it.takeLast(2) }
                    val vals = last7.map { d ->
                        val min = sleepLogs.firstOrNull { it.date == d }?.durationMinutes ?: 0L
                        min / 60f
                    }
                    DynamicBarChart(
                        labels = labels,
                        values = vals,
                        maxValueOverride = 10f,
                        barColor = SleepIndigo,
                        scrollable = false,
                        height = 140.dp
                    )
                }
            }

            // Log Form
            item {
                ProntiqCard {
                    Text("Registrar noite de hoje (${DateUtils.formatShortDate(today)})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedtime,
                            onValueChange = { bedtime = it.take(5) },
                            label = { Text("Dormiu (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wakeTime,
                            onValueChange = { wakeTime = it.take(5) },
                            label = { Text("Acordou (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fallAsleepText,
                            onValueChange = { fallAsleepText = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Adormecer (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = awakeningsText,
                            onValueChange = { awakeningsText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Despertares") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Duração estimada: ${DateUtils.formatMinutesAsHours(computedDuration.toLong())}",
                        style = MaterialTheme.typography.titleSmall,
                        color = SleepIndigo,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Qualidade percebida", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1L..5L).forEach { q ->
                            FilterChip(
                                selected = quality == q,
                                onClick = { quality = q },
                                label = { Text("${q}★") }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(250) },
                        label = { Text("Observações (opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSaveSleepLog(
                                SleepLog(
                                    date = today,
                                    bedtime = bedtime.trim().ifBlank { "23:00" },
                                    wakeTime = wakeTime.trim().ifBlank { "07:00" },
                                    fallAsleepMinutes = fallAsleepText.toLongOrNull()?.coerceIn(0L, 180L) ?: 15L,
                                    durationMinutes = computedDuration.toLong(),
                                    quality = quality,
                                    awakenings = awakeningsText.toLongOrNull()?.coerceIn(0L, 30L) ?: 0L,
                                    notes = notes.trim()
                                )
                            ) {
                                onUpdateSleepGoal(bedtime, wakeTime, profile.sleepGoalMinutes)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SleepIndigo, contentColor = Color.White)
                    ) {
                        Text("Salvar registro de sono")
                    }
                }
            }

            // History
            item {
                SectionHeader(title = "Histórico de sono", subtitle = "${sleepLogs.size} noites registradas")
            }

            if (sleepLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Bedtime,
                        title = "Nenhum registro ainda",
                        description = "Registre sua primeira noite acima para acompanhar média e regularidade."
                    )
                }
            } else {
                items(sleepLogs.take(20), key = { it.id }) { log ->
                    ProntiqCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${DateUtils.formatShortDate(log.date)} • ${DateUtils.formatMinutesAsHours(log.durationMinutes)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${log.bedtime} – ${log.wakeTime} • Qualidade ${log.quality}/5 • ${log.awakenings} despert.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteSleepLog(log.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
