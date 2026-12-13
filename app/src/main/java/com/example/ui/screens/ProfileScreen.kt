package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ReportPeriod
import com.example.data.model.UserProfile
import com.example.ui.components.ProntiqCard
import com.example.ui.components.ProntiqGlowHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AccentPreset

@Composable
fun ProfileScreen(
    profile: UserProfile,
    onUpdateSettings: (Map<String, Any>, String?) -> Unit,
    onOpenRoutine: () -> Unit,
    onOpenSleep: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenRelationships: () -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var fontScaleSlider by remember(profile.fontScale) { mutableFloatStateOf(profile.fontScale.toFloat()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            ProntiqGlowHeroCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (profile.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = profile.photoUrl,
                            contentDescription = "Foto de perfil",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (profile.email.isNotBlank()) {
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Construa a vida que você deseja.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Quick Access Hub
        item {
            ProntiqCard {
                Text("Áreas do PRONTIQ", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                HubRow("Rotina Diária", "Linha do tempo e lembretes", Icons.Outlined.CalendarToday, onOpenRoutine)
                HubRow("Meu Sono", "Registro manual e regularidade", Icons.Outlined.Bedtime, onOpenSleep)
                HubRow("Meu Tempo de Tela", "Momento sem celular e metas", Icons.Outlined.PhoneAndroid, onOpenScreenTime)
                HubRow("Relacionamentos", "Hábitos sociais positivos", Icons.Outlined.FavoriteBorder, onOpenRelationships)
                HubRow("Metas e Conquistas", "Níveis e evolução real", Icons.Outlined.EmojiEvents, onOpenAchievements)
            }
        }

        // 1. PERSONALIZAÇÃO
        item { SectionHeader(title = "Configurações", subtitle = "Todas as opções alteram o app em tempo real") }

        item {
            ProntiqCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Personalização", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(80) },
                        label = { Text("Seu nome") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onUpdateSettings(mapOf("displayName" to nameInput.trim()), "Nome atualizado.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
                    ) {
                        Text("Salvar")
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingToggleRow(
                    label = "Modo escuro (padrão PRONTIQ)",
                    checked = profile.darkMode,
                    onCheckedChange = { onUpdateSettings(mapOf("darkMode" to it), null) }
                )
                Spacer(Modifier.height(8.dp))
                Text("Cor de destaque", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = profile.accentColor == preset.key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) preset.primary
                                    else preset.primary.copy(alpha = 0.22f)
                                )
                                .clickable { onUpdateSettings(mapOf("accentColor" to preset.key), null) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Tamanho da fonte: ${(fontScaleSlider * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = fontScaleSlider,
                    onValueChange = { fontScaleSlider = it },
                    onValueChangeFinished = {
                        onUpdateSettings(mapOf("fontScale" to fontScaleSlider.toDouble()), null)
                    },
                    valueRange = 0.85f..1.20f
                )
                SettingToggleRow("Mostrar Foco no painel", profile.dashboardShowFocus) {
                    onUpdateSettings(mapOf("dashboardShowFocus" to it), null)
                }
                SettingToggleRow("Mostrar Sono no painel", profile.dashboardShowSleep) {
                    onUpdateSettings(mapOf("dashboardShowSleep" to it), null)
                }
                SettingToggleRow("Mostrar Tempo de tela no painel", profile.dashboardShowScreenTime) {
                    onUpdateSettings(mapOf("dashboardShowScreenTime" to it), null)
                }
            }
        }

        // 2. NOTIFICAÇÕES
        item {
            ProntiqCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Notificações e Lembretes", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                SettingToggleRow("Ativar notificações", profile.notificationsEnabled) {
                    onUpdateSettings(mapOf("notificationsEnabled" to it), null)
                }
                SettingToggleRow("Lembretes de hábitos", profile.habitRemindersEnabled) {
                    onUpdateSettings(mapOf("habitRemindersEnabled" to it), null)
                }
                SettingToggleRow("Lembretes de estudos", profile.studyRemindersEnabled) {
                    onUpdateSettings(mapOf("studyRemindersEnabled" to it), null)
                }
                SettingToggleRow("Lembretes de treino", profile.workoutRemindersEnabled) {
                    onUpdateSettings(mapOf("workoutRemindersEnabled" to it), null)
                }
                SettingToggleRow("Lembretes de sono", profile.sleepRemindersEnabled) {
                    onUpdateSettings(mapOf("sleepRemindersEnabled" to it), null)
                }
                SettingToggleRow("Alertas de metas", profile.goalAlertsEnabled) {
                    onUpdateSettings(mapOf("goalAlertsEnabled" to it), null)
                }
            }
        }

        // 3. FOCO & SONO & ESTATÍSTICAS
        item {
            ProntiqCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Foco, Sono e Estatísticas", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                SettingToggleRow("Som ao finalizar cronômetro", profile.focusSoundEnabled) {
                    onUpdateSettings(mapOf("focusSoundEnabled" to it), null)
                }
                SettingToggleRow("Modo concentração estrito", profile.focusStrictMode) {
                    onUpdateSettings(mapOf("focusStrictMode" to it), null)
                }
                Spacer(Modifier.height(8.dp))
                Text("Período padrão de relatórios", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = profile.defaultReportPeriod == period.name,
                            onClick = { onUpdateSettings(mapOf("defaultReportPeriod" to period.name), null) },
                            label = { Text(period.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Meta diária de tela: ${profile.screenTimeGoalMinutes / 60}h", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60L to "1h", 120L to "2h", 180L to "3h", 240L to "4h").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = profile.screenTimeGoalMinutes == mins,
                            onClick = { onUpdateSettings(mapOf("screenTimeGoalMinutes" to mins), null) },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        }

        // 4. PRIVACIDADE
        item {
            ProntiqCard {
                Text("Privacidade e Dados", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onExportJson { json ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "PRONTIQ - Exportação de Dados")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(intent, "Exportar dados do PRONTIQ"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar meus dados (JSON)")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apagar todos os meus registros")
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sair da conta Google")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Apagar todos os registros?") },
            text = { Text("Isso excluirá permanentemente seus hábitos, rotina, sessões de foco, registros de sono e tempo de tela.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                ) {
                    Text("Apagar tudo")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun HubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
