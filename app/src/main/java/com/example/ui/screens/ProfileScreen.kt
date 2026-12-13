package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccentOption
import com.example.data.model.FocusLevel
import com.example.data.model.StatsPeriod
import com.example.ui.components.CategoryBadge
import com.example.ui.components.ProntiqCard
import com.example.ui.theme.ProntiqColors
import com.example.ui.viewmodel.ProntiqDataState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    data: ProntiqDataState,
    userEmail: String?,
    onUpdateSettings: (Map<String, Any?>, String?) -> Unit,
    onClearAllRecords: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val p = data.profile

    var showEditProfile by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showGoalsDialog by remember { mutableStateOf(false) }

    val memberSince = remember(p.createdAt) {
        val date = p.createdAt?.toDate() ?: Date()
        SimpleDateFormat("MMM yyyy", Locale("pt", "BR")).format(date)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Perfil e Configurações",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Profile Header Card
            item {
                ProntiqCard(containerColor = ProntiqColors.pastels.lavender.copy(alpha = 0.65f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_profile_avatar_1797192228252),
                            contentDescription = "Foto de perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (p.bio.isNotBlank()) {
                                Text(
                                    text = p.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            CategoryBadge("Membro desde $memberSince", "LAVENDER")
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar perfil")
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ProfileStat("Hábitos", "${data.habits.size}")
                        ProfileStat("Sessões foco", "${data.focusSessions.size}")
                        ProfileStat("Noites sono", "${data.sleepLogs.size}")
                    }
                }
            }

            // Personalização
            item {
                ProntiqCard {
                    Text("Personalização", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    SettingsSwitchRow(
                        title = "Modo escuro",
                        subtitle = "Fundo grafite suave com detalhes pastéis",
                        checked = p.darkMode,
                        onCheckedChange = {
                            onUpdateSettings(mapOf("darkMode" to it), if (it) "Modo escuro ativado" else "Modo claro ativado")
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Cor de destaque", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentOption.entries.forEach { acc ->
                            FilterChip(
                                selected = p.accentKey == acc.key,
                                onClick = { onUpdateSettings(mapOf("accentKey" to acc.key), "Destaque: ${acc.label}") },
                                label = { Text(acc.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val fontScale = p.fontScale.toFloat().coerceIn(0.9f, 1.2f)
                    Text(
                        "Tamanho da fonte (${(fontScale * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = fontScale,
                        onValueChange = { onUpdateSettings(mapOf("fontScale" to it.toDouble()), null) },
                        valueRange = 0.9f..1.2f,
                        steps = 5
                    )
                }
            }

            // Notificações
            item {
                ProntiqCard {
                    Text("Notificações e lembretes", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SettingsSwitchRow("Ativar notificações", "Controle geral de lembretes", p.notificationsEnabled) {
                        onUpdateSettings(mapOf("notificationsEnabled" to it), null)
                    }
                    SettingsSwitchRow("Lembretes de hábitos", "Alertas para hábitos do dia", p.habitRemindersEnabled) {
                        onUpdateSettings(mapOf("habitRemindersEnabled" to it), null)
                    }
                    SettingsSwitchRow("Lembretes de estudos", "Aviso para blocos de estudo", p.studyRemindersEnabled) {
                        onUpdateSettings(mapOf("studyRemindersEnabled" to it), null)
                    }
                    SettingsSwitchRow("Lembretes de treino", "Consistência nos exercícios", p.workoutRemindersEnabled) {
                        onUpdateSettings(mapOf("workoutRemindersEnabled" to it), null)
                    }
                    SettingsSwitchRow("Lembretes de sono", "Hora de se preparar para dormir", p.sleepRemindersEnabled) {
                        onUpdateSettings(mapOf("sleepRemindersEnabled" to it), null)
                    }
                    SettingsSwitchRow("Alertas de metas", "Acompanhamento de objetivos", p.goalAlertsEnabled) {
                        onUpdateSettings(mapOf("goalAlertsEnabled" to it), null)
                    }
                }
            }

            // Foco & Sono Defaults
            item {
                ProntiqCard {
                    Text("Foco e Sono", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Text("Nível padrão do cronômetro", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(FocusLevel.BEGINNER, FocusLevel.INTERMEDIATE, FocusLevel.ADVANCED).forEach { lvl ->
                            FilterChip(
                                selected = p.focusDefaultLevel == lvl.name,
                                onClick = {
                                    onUpdateSettings(
                                        mapOf("focusDefaultLevel" to lvl.name, "focusDefaultMinutes" to (lvl.presetsMinutes.firstOrNull()?.toLong() ?: 25L)),
                                        "Nível padrão: ${lvl.label}"
                                    )
                                },
                                label = { Text(lvl.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingsSwitchRow("Sons suaves no cronômetro", "Sinal discreto ao finalizar sessão", p.focusSoundEnabled) {
                        onUpdateSettings(mapOf("focusSoundEnabled" to it), null)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Meta de sono: ${p.sleepGoalMinutes / 60}h", style = MaterialTheme.typography.bodyMedium)
                        Text("Dormir ${p.desiredBedtime} • Acordar ${p.desiredWakeTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = p.sleepGoalMinutes.toFloat().coerceIn(300f, 600f),
                        onValueChange = { onUpdateSettings(mapOf("sleepGoalMinutes" to it.toLong()), null) },
                        valueRange = 300f..600f,
                        steps = 9
                    )
                    Text("Limite diário de tela: ${p.screenTimeLimitMinutes} min", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = p.screenTimeLimitMinutes.toFloat().coerceIn(30f, 480f),
                        onValueChange = { onUpdateSettings(mapOf("screenTimeLimitMinutes" to it.toLong()), null) },
                        valueRange = 30f..480f,
                        steps = 14
                    )
                }
            }

            // Estatísticas
            item {
                ProntiqCard {
                    Text("Estatísticas e Metas", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Período padrão em Evolução", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatsPeriod.entries.forEach { sp ->
                            FilterChip(
                                selected = p.statsDefaultPeriod == sp.name,
                                onClick = { onUpdateSettings(mapOf("statsDefaultPeriod" to sp.name), "Período padrão atualizado") },
                                label = { Text(sp.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showGoalsDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Configurar metas mensais por categoria")
                    }
                }
            }

            // Privacidade & Dados
            item {
                ProntiqCard {
                    Text("Privacidade e Dados", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("PRONTIQ — Resumo Pessoal")
                                appendLine("Nome: ${p.displayName}")
                                appendLine("Hábitos cadastrados: ${data.habits.size}")
                                appendLine("Conclusões de hábitos: ${data.habitLogs.count { it.completed }}")
                                appendLine("Sessões de foco: ${data.focusSessions.count { it.completed }}")
                                appendLine("Registros de sono: ${data.sleepLogs.size}")
                                appendLine("Registros de tela/offline: ${data.screenTimeLogs.size}")
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Meus dados PRONTIQ")
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(share, "Exportar resumo PRONTIQ"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Exportar resumo dos meus dados")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Excluir todos os registros")
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sair da conta")
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(p.displayName) }
        var bio by remember { mutableStateOf(p.bio) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Editar perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text("Nome") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(240) },
                        label = { Text("Seu propósito ou objetivo") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings(
                            mapOf("displayName" to name.trim().ifEmpty { "Você" }, "bio" to bio.trim()),
                            "Perfil atualizado!"
                        )
                        showEditProfile = false
                    }
                ) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancelar") } }
        )
    }

    if (showGoalsDialog) {
        var studies by remember { mutableStateOf(p.goalStudies.toString()) }
        var exercise by remember { mutableStateOf(p.goalExercise.toString()) }
        var reading by remember { mutableStateOf(p.goalReading.toString()) }
        var focus by remember { mutableStateOf(p.goalFocus.toString()) }
        var sleep by remember { mutableStateOf(p.goalSleep.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalsDialog = false },
            title = { Text("Metas mensais") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(studies, { studies = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Estudos") }, singleLine = true)
                    OutlinedTextField(exercise, { exercise = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Treinos") }, singleLine = true)
                    OutlinedTextField(reading, { reading = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Leitura") }, singleLine = true)
                    OutlinedTextField(focus, { focus = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Sessões de foco") }, singleLine = true)
                    OutlinedTextField(sleep, { sleep = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Noites de sono") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings(
                        mapOf(
                            "goalStudies" to (studies.toLongOrNull() ?: 20L).coerceIn(1L, 200L),
                            "goalExercise" to (exercise.toLongOrNull() ?: 16L).coerceIn(1L, 200L),
                            "goalReading" to (reading.toLongOrNull() ?: 15L).coerceIn(1L, 200L),
                            "goalFocus" to (focus.toLongOrNull() ?: 20L).coerceIn(1L, 200L),
                            "goalSleep" to (sleep.toLongOrNull() ?: 25L).coerceIn(1L, 200L)
                        ),
                        "Metas mensais atualizadas!"
                    )
                    showGoalsDialog = false
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showGoalsDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Excluir todos os registros?") },
            text = { Text("Essa ação apaga seus hábitos, rotinas, sessões de foco, sono e tempo de tela permanentemente.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllRecords()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Excluir tudo") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
