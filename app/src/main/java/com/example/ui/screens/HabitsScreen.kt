package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.HabitFrequency
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.categoryIcon
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.util.DateUtils

@Composable
fun HabitsScreen(
    habits: List<Habit>,
    initialCategoryFilter: HabitCategory? = null,
    onSaveHabit: (Habit, () -> Unit) -> Unit,
    onToggleCompletion: (Habit) -> Unit,
    onTogglePaused: (Habit) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val today = remember { DateUtils.todayIso() }
    val monthPrefix = remember { DateUtils.currentMonthPrefix() }
    var selectedCategory by remember(initialCategoryFilter) { mutableStateOf<HabitCategory?>(initialCategoryFilter) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(habits, selectedCategory) {
        if (selectedCategory == null) habits
        else habits.filter { it.categoryEnum() == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = if (selectedCategory == HabitCategory.RELACIONAMENTOS) "Relacionamentos" else "Hábitos",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Personalize no seu ritmo — sem obrigações rígidas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Category Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todos (${habits.size})") }
                    )
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = if (selectedCategory != null) categoryIcon(selectedCategory!!) else Icons.Outlined.CheckCircle,
                        title = "Nenhum hábito por aqui ainda",
                        description = if (selectedCategory == HabitCategory.RELACIONAMENTOS) {
                            "Crie hábitos sociais gentis como ligar para familiares, ouvir com presença ou demonstrar gratidão."
                        } else {
                            "Toque em + para criar um hábito com categoria, dias da semana, horário e meta."
                        },
                        actionLabel = "Criar primeiro hábito",
                        onAction = {
                            editingHabit = Habit(category = (selectedCategory ?: HabitCategory.ESTUDOS).name)
                            showDialog = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { habit ->
                    val doneToday = habit.completedDates.contains(today)
                    val doneMonth = habit.completedDates.count { it.startsWith(monthPrefix) }
                    val cat = habit.categoryEnum()
                    ProntiqCard(
                        borderColor = if (habit.paused) WarningAmber.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            habit.paused -> WarningAmber.copy(alpha = 0.14f)
                                            doneToday -> SuccessGreen.copy(alpha = 0.18f)
                                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        }
                                    )
                                    .clickable(enabled = !habit.paused) { onToggleCompletion(habit) }
                                    .testTag("habit_toggle_${habit.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        habit.paused -> Icons.Outlined.PauseCircleOutline
                                        doneToday -> Icons.Outlined.CheckCircle
                                        else -> Icons.Outlined.RadioButtonUnchecked
                                    },
                                    contentDescription = if (doneToday) "Concluído" else "Concluir hábito",
                                    tint = when {
                                        habit.paused -> WarningAmber
                                        doneToday -> SuccessGreen
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (habit.paused) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Pausado",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarningAmber
                                        )
                                    }
                                }
                                if (habit.description.isNotBlank()) {
                                    Text(
                                        text = habit.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${cat.shortLabel} • ${habit.scheduledTime} • ${habit.frequencyEnum().label} • $doneMonth/${habit.goalTarget} no mês",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onTogglePaused(habit) }) {
                                Icon(
                                    imageVector = if (habit.paused) Icons.Outlined.PlayCircleOutline else Icons.Outlined.PauseCircleOutline,
                                    contentDescription = if (habit.paused) "Retomar" else "Pausar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                editingHabit = habit
                                showDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Editar hábito",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Excluir hábito",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = {
                editingHabit = Habit(category = (selectedCategory ?: HabitCategory.ESTUDOS).name)
                showDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_habit_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Default.Add, contentDescription = "Novo hábito")
        }
    }

    if (showDialog && editingHabit != null) {
        HabitEditorDialog(
            initial = editingHabit!!,
            onDismiss = { showDialog = false },
            onSave = { habit ->
                onSaveHabit(habit) { showDialog = false }
            }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    initial: Habit,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(initial.categoryEnum()) }
    var time by remember { mutableStateOf(initial.scheduledTime.ifBlank { "08:00" }) }
    var frequency by remember { mutableStateOf(initial.frequencyEnum()) }
    var goalText by remember { mutableStateOf(initial.goalTarget.toString()) }
    var selectedDays by remember { mutableStateOf(initial.daysOfWeek.toSet().ifEmpty { setOf(1L, 2L, 3L, 4L, 5L) }) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    val dayLabels = listOf(1L to "S", 2L to "T", 3L to "Q", 4L to "Q", 5L to "S", 6L to "S", 7L to "D")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Novo Hábito" else "Editar Hábito") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Nome do hábito") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("habit_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(250) },
                    label = { Text("Descrição (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoria", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it.take(5) },
                        label = { Text("Horário (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Meta (x/mês)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Frequência", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label) }
                        )
                    }
                }
                Text("Dias da semana", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { (dayNum, lbl) ->
                        val active = selectedDays.contains(dayNum)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    selectedDays = if (active && selectedDays.size > 1) selectedDays - dayNum
                                    else selectedDays + dayNum
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lembrete diário", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val goal = goalText.toLongOrNull()?.coerceIn(1L, 500L) ?: 20L
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            description = description.trim(),
                            category = category.name,
                            scheduledTime = time.trim().ifBlank { "08:00" },
                            frequency = frequency.name,
                            daysOfWeek = selectedDays.toList().sorted(),
                            goalTarget = goal,
                            reminderEnabled = reminder
                        )
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White),
                modifier = Modifier.testTag("habit_save_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
