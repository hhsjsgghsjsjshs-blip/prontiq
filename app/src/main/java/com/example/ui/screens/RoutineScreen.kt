package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HabitCategory
import com.example.data.model.RoutineBlock
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.SuccessGreen
import com.example.util.DateUtils

@Composable
fun RoutineScreen(
    routineBlocks: List<RoutineBlock>,
    onBack: () -> Unit,
    onSaveBlock: (RoutineBlock, () -> Unit) -> Unit,
    onToggleComplete: (RoutineBlock) -> Unit,
    onSwapOrder: (RoutineBlock, RoutineBlock) -> Unit,
    onDeleteBlock: (String) -> Unit
) {
    BackHandler { onBack() }

    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var editingBlock by remember { mutableStateOf<RoutineBlock?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val dayBlocks = remember(routineBlocks, selectedDate) {
        routineBlocks.filter { it.date == selectedDate }
            .sortedWith(compareBy({ it.startTime }, { it.sortOrder }))
    }

    val quickTemplates = listOf(
        "Acordar" to "06:30",
        "Estudar" to "08:00",
        "Treinar" to "17:30",
        "Leitura" to "20:00",
        "Família & Amigos" to "19:00",
        "Descanso" to "13:00",
        "Dormir" to "23:00"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenHeader(
                title = "Rotina Diária",
                subtitle = DateUtils.formatDisplayDate(selectedDate),
                onBack = onBack
            )

            // Date selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedDate = DateUtils.offsetDaysIso(-1, selectedDate) }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Dia anterior")
                }
                TextButton(onClick = { selectedDate = DateUtils.todayIso() }) {
                    Text(
                        text = if (selectedDate == DateUtils.todayIso()) "Hoje • ${DateUtils.formatShortDate(selectedDate)}"
                        else DateUtils.formatShortDate(selectedDate),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { selectedDate = DateUtils.offsetDaysIso(1, selectedDate) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Próximo dia")
                }
            }

            // Quick Templates
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickTemplates.forEach { (title, time) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val endHour = ((time.substringBefore(":").toIntOrNull() ?: 8) + 1).coerceAtMost(23)
                            val endStr = String.format("%02d:%s", endHour, time.substringAfter(":"))
                            editingBlock = RoutineBlock(
                                title = title,
                                date = selectedDate,
                                startTime = time,
                                endTime = endStr,
                                category = HabitCategory.ORGANIZACAO.name,
                                sortOrder = dayBlocks.size.toLong()
                            )
                            showDialog = true
                        },
                        label = { Text("+ $title") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (dayBlocks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.CalendarToday,
                            title = "Agenda livre neste dia",
                            description = "Use os atalhos acima ou toque em + para montar sua linha do tempo.",
                            actionLabel = "Adicionar atividade",
                            onAction = {
                                editingBlock = RoutineBlock(
                                    date = selectedDate,
                                    startTime = "08:00",
                                    endTime = "09:00",
                                    sortOrder = 0L
                                )
                                showDialog = true
                            }
                        )
                    }
                } else {
                    itemsIndexed(dayBlocks, key = { _, b -> b.id }) { index, block ->
                        ProntiqCard(onClick = { onToggleComplete(block) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = block.startTime,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = block.endTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = block.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (block.reminderEnabled) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                Icons.Outlined.NotificationsActive,
                                                contentDescription = "Lembrete ativo",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    if (block.notes.isNotBlank()) {
                                        Text(
                                            text = block.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (block.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = "Concluir",
                                    tint = if (block.completed) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (index > 0) {
                                    IconButton(onClick = { onSwapOrder(block, dayBlocks[index - 1]) }) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Mover para cima")
                                    }
                                }
                                if (index < dayBlocks.lastIndex) {
                                    IconButton(onClick = { onSwapOrder(block, dayBlocks[index + 1]) }) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Mover para baixo")
                                    }
                                }
                                IconButton(onClick = {
                                    editingBlock = block
                                    showDialog = true
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Editar")
                                }
                                IconButton(onClick = { onDeleteBlock(block.id) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = "Excluir",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }

        FloatingActionButton(
            onClick = {
                editingBlock = RoutineBlock(
                    date = selectedDate,
                    startTime = "08:00",
                    endTime = "09:00",
                    sortOrder = dayBlocks.size.toLong()
                )
                showDialog = true
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Default.Add, contentDescription = "Nova atividade")
        }
    }

    if (showDialog && editingBlock != null) {
        RoutineEditorDialog(
            initial = editingBlock!!,
            onDismiss = { showDialog = false },
            onSave = { block -> onSaveBlock(block) { showDialog = false } }
        )
    }
}

@Composable
private fun RoutineEditorDialog(
    initial: RoutineBlock,
    onDismiss: () -> Unit,
    onSave: (RoutineBlock) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var startTime by remember { mutableStateOf(initial.startTime) }
    var endTime by remember { mutableStateOf(initial.endTime) }
    var notes by remember { mutableStateOf(initial.notes) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nova Atividade" else "Editar Atividade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Atividade") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Início") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it.take(5) },
                        label = { Text("Fim") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(250) },
                    label = { Text("Observações (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lembrete", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            startTime = startTime.trim().ifBlank { "08:00" },
                            endTime = endTime.trim().ifBlank { "09:00" },
                            notes = notes.trim(),
                            reminderEnabled = reminder
                        )
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White)
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
