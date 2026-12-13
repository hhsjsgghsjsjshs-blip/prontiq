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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ScreenTimeLog
import com.example.data.model.UserProfile
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.DynamicBarChart
import com.example.ui.components.MetricMiniTile
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqGlowHeroCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.state.PhoneFreeTimerState
import com.example.ui.theme.ScreenTeal
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils

@Composable
fun ScreenTimeScreen(
    profile: UserProfile,
    logs: List<ScreenTimeLog>,
    phoneFreeTimer: PhoneFreeTimerState,
    onBack: () -> Unit,
    onSaveLog: (ScreenTimeLog) -> Unit,
    onStartPhoneFree: (Int) -> Unit,
    onStopPhoneFree: (Boolean) -> Unit
) {
    BackHandler { onBack() }

    val today = remember { DateUtils.todayIso() }
    val last7 = remember { DateUtils.lastNDays(7, today) }
    val monthPrefix = remember { DateUtils.currentMonthPrefix() }
    val todayLog = logs.firstOrNull { it.date == today }

    var totalMinText by remember(todayLog?.totalMinutes) {
        mutableStateOf((todayLog?.totalMinutes ?: 0L).toString())
    }
    var studyMinText by remember(todayLog?.studyTimeMinutes) {
        mutableStateOf((todayLog?.studyTimeMinutes ?: 0L).toString())
    }
    var selectedPhoneFreeMins by remember { mutableIntStateOf(30) }

    val weekLogs = remember(logs, last7) { logs.filter { it.date in last7 } }
    val monthLogs = remember(logs, monthPrefix) { logs.filter { it.date.startsWith(monthPrefix) } }

    val weeklyAvg = if (weekLogs.isEmpty()) 0L else weekLogs.map { it.totalMinutes }.average().toLong()
    val monthlyAvg = if (monthLogs.isEmpty()) 0L else monthLogs.map { it.totalMinutes }.average().toLong()

    val phoneFreeProgress = if (phoneFreeTimer.totalSeconds <= 0L) 0f
    else 1f - (phoneFreeTimer.remainingSeconds.toFloat() / phoneFreeTimer.totalSeconds.toFloat())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenHeader(
            title = "Meu Tempo de Tela",
            subtitle = "Controle consciente e Momento sem celular",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProntiqCard(borderColor = ScreenTeal.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = ScreenTeal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Por privacidade do Android, o tempo automático por aplicativo exige permissão especial do sistema. Aqui você pode registrar seu uso manualmente e iniciar períodos sem celular.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // "Momento sem celular" live card
            item {
                ProntiqGlowHeroCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = null, tint = ScreenTeal, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Momento sem celular",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (phoneFreeTimer.isRunning) {
                            CircularProgressRing(
                                progress = phoneFreeProgress,
                                size = 148.dp,
                                strokeWidth = 10.dp,
                                progressColor = ScreenTeal
                            ) {
                                Text(
                                    text = DateUtils.formatTimerSeconds(phoneFreeTimer.remainingSeconds),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { onStopPhoneFree(true) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Encerrar e salvar")
                            }
                        } else {
                            Text(
                                text = "Escolha por quanto tempo ficar longe do aparelho:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 30, 45, 60).forEach { m ->
                                    FilterChip(
                                        selected = selectedPhoneFreeMins == m,
                                        onClick = { selectedPhoneFreeMins = m },
                                        label = { Text("${m}m") }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { onStartPhoneFree(selectedPhoneFreeMins) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ScreenTeal, contentColor = Color.White)
                            ) {
                                Text("Iniciar Momento sem celular")
                            }
                        }
                    }
                }
            }

            // Metrics
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricMiniTile(
                        label = "Média semanal",
                        value = if (weeklyAvg > 0) DateUtils.formatMinutesAsHours(weeklyAvg) else "—",
                        icon = Icons.Outlined.PhoneAndroid,
                        accent = ScreenTeal,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = "Média mensal",
                        value = if (monthlyAvg > 0) DateUtils.formatMinutesAsHours(monthlyAvg) else "—",
                        icon = Icons.Outlined.PhoneAndroid,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricMiniTile(
                        label = "Meta diária",
                        value = DateUtils.formatMinutesAsHours(profile.screenTimeGoalMinutes),
                        icon = Icons.Outlined.DoNotDisturbOn,
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniTile(
                        label = "Sem celular hoje",
                        value = DateUtils.formatMinutesAsHours(todayLog?.phoneFreeMinutes ?: 0L),
                        icon = Icons.Outlined.DoNotDisturbOn,
                        accent = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Comparison Chart
            item {
                ProntiqCard {
                    Text("Comparação dos últimos 7 dias (horas)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val labels = last7.map { it.takeLast(2) }
                    val vals = last7.map { d ->
                        (logs.firstOrNull { it.date == d }?.totalMinutes ?: 0L) / 60f
                    }
                    DynamicBarChart(
                        labels = labels,
                        values = vals,
                        barColor = ScreenTeal,
                        scrollable = false,
                        height = 140.dp
                    )
                }
            }

            // Manual Log Form
            item {
                ProntiqCard {
                    Text("Registrar uso de hoje (${DateUtils.formatShortDate(today)})", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalMinText,
                            onValueChange = { totalMinText = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Total no celular (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = studyMinText,
                            onValueChange = { studyMinText = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("Durante estudo (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onSaveLog(
                                ScreenTimeLog(
                                    date = today,
                                    totalMinutes = totalMinText.toLongOrNull()?.coerceIn(0L, 1440L) ?: 0L,
                                    studyTimeMinutes = studyMinText.toLongOrNull()?.coerceIn(0L, 1440L) ?: 0L,
                                    phoneFreeMinutes = todayLog?.phoneFreeMinutes ?: 0L,
                                    source = "MANUAL"
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
                    ) {
                        Text("Salvar registro diário")
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
