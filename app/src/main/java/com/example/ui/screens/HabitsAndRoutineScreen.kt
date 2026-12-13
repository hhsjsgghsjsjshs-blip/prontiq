package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.analytics.ProntiqAnalytics
import com.example.data.model.Habit
import com.example.data.model.HabitCategory
import com.example.data.model.HabitFrequency
import com.example.data.model.RoutineItem
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProntiqCard
import com.example.ui.components.SegmentedPillRow
import com.example.ui.theme.ProntiqColors
import com.example.ui.viewmodel.ProntiqDataState

private val socialSuggestions = listOf(
    "Conversar com familiares",
    "Passar tempo de qualidade com amigos",
    "Escutar com atenção plena",
    "Demonstrar gratidão hoje",
    "Fazer contato com alguém importante",
    "Evitar distrações durante conversas"
)

private val weekDayLabels = listOf("S", "T", "Q", "Q", "S", "S", "D")

@Composable
fun HabitsAndRoutineScreen(
    data: ProntiqDataState,
    onSaveHabit: (Habit) -> Unit,
    onToggleHabitPaused: (Habit) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onToggleHabitDone: (Habit, String, Boolean) -> Unit,
    onSaveRoutine: (RoutineItem) -> Unit,
    onToggleRoutineDone: (RoutineItem) -> Unit,
    onDeleteRoutine: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Hábitos, 1=Rotina, 2=Vida Social
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showHabitDialog by remember { mutableStateOf(false) }

    var selectedRoutineDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var routineViewMode by remember { mutableIntStateOf(0) } // 0=Diária, 1=Semanal, 2=Mensal
    var editingRoutine by remember { mutableStateOf<RoutineItem?>(null) }
    var showRoutineDialog by remember { mutableStateOf(false) }

    val todayKey = remember { DateUtils.todayKey() }
    val completedToday = remember(data.habitLogs, todayKey) {
        data.habitLogs.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
    }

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
                    1 -> "Sua Rotina"
                    2 -> "Minha Vida Social"
                    else -> "Seus Hábitos"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(12.dp))
            SegmentedPillRow(
                options = listOf("Hábitos", "Rotina", "Vida Social"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
            Spacer(Modifier.height(14.dp))

            when (subTab) {
                0 -> HabitsTabContent(
                    habits = data.habits,
                    completedToday = completedToday,
                    todayKey = todayKey,
                    onToggleDone = onToggleHabitDone,
                    onTogglePaused = onToggleHabitPaused,
                    onEdit = {
                        editingHabit = it
                        showHabitDialog = true
                    },
                    onDelete = onDeleteHabit
                )

                1 -> RoutineTabContent(
                    routines = data.routines,
                    selectedDate = selectedRoutineDate,
                    viewMode = routineViewMode,
                    onSelectDate = { selectedRoutineDate = it },
                    onChangeViewMode = { routineViewMode = it },
                    onToggleDone = onToggleRoutineDone,
                    onEdit = {
                        editingRoutine = it
                        showRoutineDialog = true
                    },
                    onDelete = onDeleteRoutine
                )

                else -> SocialLifeTabContent(
                    habits = data.habits.filter { it.category == HabitCategory.RELATIONSHIPS.name },
                    completedToday = completedToday,
                    todayKey = todayKey,
                    onToggleDone = onToggleHabitDone,
                    onAddSuggestion = { suggestion ->
                        editingHabit = Habit(
                            name = suggestion,
                            category = HabitCategory.RELATIONSHIPS.name,
                            frequency = HabitFrequency.WEEKLY.name,
                            daysOfWeek = listOf(1L, 3L, 5L, 7L)
                        )
                        showHabitDialog = true
                    },
                    onEdit = {
                        editingHabit = it
                        showHabitDialog = true
                    },
                    onDelete = onDeleteHabit
                )
            }
        }

        FloatingActionButton(
            onClick = {
                if (subTab == 1) {
                    editingRoutine = RoutineItem(dateKey = selectedRoutineDate)
                    showRoutineDialog = true
                } else {
                    editingHabit = Habit(
                        category = if (subTab == 2) HabitCategory.RELATIONSHIPS.name else HabitCategory.STUDIES.name
                    )
                    showHabitDialog = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("add_habit_or_routine_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Adicionar")
        }
    }

    if (showHabitDialog) {
        HabitEditorDialog(
            initial = editingHabit ?: Habit(),
            onDismiss = { showHabitDialog = false },
            onSave = {
                onSaveHabit(it)
                showHabitDialog = false
            }
        )
    }

    if (showRoutineDialog) {
        RoutineEditorDialog(
            initial = editingRoutine ?: RoutineItem(dateKey = selectedRoutineDate),
            onDismiss = { showRoutineDialog = false },
            onSave = {
                onSaveRoutine(it)
                showRoutineDialog = false
            }
        )
    }
}

@Composable
private fun HabitsTabContent(
    habits: List<Habit>,
    completedToday: Set<String>,
    todayKey: String,
    onToggleDone: (Habit, String, Boolean) -> Unit,
    onTogglePaused: (Habit) -> Unit,
    onEdit: (Habit) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TrackChanges,
                    title = "Comece com um hábito simples",
                    message = "Escolha a frequência ideal para você — diária, semanal ou em dias específicos.",
                    pastelSlot = "SAGE"
                )
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val cat = HabitCategory.safeValueOf(habit.category)
                val freq = HabitFrequency.safeValueOf(habit.frequency)
                val done = completedToday.contains(habit.id)
                val scheduled = ProntiqAnalytics.isHabitScheduledForDate(habit, todayKey)

                ProntiqCard(
                    containerColor = when {
                        habit.paused -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        done -> ProntiqColors.pastels.sage.copy(alpha = 0.55f)
                        else -> MaterialTheme.colorScheme.surface
                    },
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable(enabled = !habit.paused) {
                                    onToggleDone(habit, todayKey, !done)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Concluído",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                            )
                            val meta = buildString {
                                append(freq.label)
                                if (habit.time.isNotBlank()) append(" • ${habit.time}")
                                if (habit.paused) append(" • Pausado")
                                else if (!scheduled) append(" • Folga hoje")
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (habit.goal.isNotBlank()) {
                                Text(
                                    text = "Meta: ${habit.goal}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        CategoryBadge(label = cat.label, pastelSlot = cat.pastelSlot)
                    }
                    if (habit.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = habit.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { onTogglePaused(habit) }) {
                            Icon(
                                imageVector = if (habit.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (habit.paused) "Retomar" else "Pausar",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { onEdit(habit) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDelete(habit.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineTabContent(
    routines: List<RoutineItem>,
    selectedDate: String,
    viewMode: Int,
    onSelectDate: (String) -> Unit,
    onChangeViewMode: (Int) -> Unit,
    onToggleDone: (RoutineItem) -> Unit,
    onEdit: (RoutineItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val filtered = remember(routines, selectedDate, viewMode) {
        when (viewMode) {
            0 -> routines.filter { it.dateKey == selectedDate }
            1 -> {
                val end = DateUtils.shiftDateKey(selectedDate, 6)
                routines.filter { it.dateKey in selectedDate..end }
            }
            else -> {
                val prefix = selectedDate.take(7)
                routines.filter { it.dateKey.startsWith(prefix) }
            }
        }.sortedWith(compareBy({ it.dateKey }, { it.startTime }))
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SegmentedPillRow(
                options = listOf("Diária", "Semanal", "Mensal"),
                selectedIndex = viewMode,
                onSelect = onChangeViewMode
            )
        }
        item {
            ProntiqCard(contentPadding = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectDate(DateUtils.shiftDateKey(selectedDate, -1)) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Dia anterior")
                    }
                    Text(
                        text = if (selectedDate == DateUtils.todayKey()) "Hoje • ${DateUtils.readableDateKey(selectedDate)}"
                        else DateUtils.readableDateKey(selectedDate),
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = { onSelectDate(DateUtils.shiftDateKey(selectedDate, 1)) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Próximo dia")
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Schedule,
                    title = "Nenhuma atividade agendada",
                    message = "Toque no botão + para adicionar horários de estudo, treino, leitura ou descanso.",
                    pastelSlot = "MIST"
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val cat = HabitCategory.safeValueOf(item.category)
                ProntiqCard(
                    containerColor = if (item.completed) ProntiqColors.pastels.sage.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(56.dp)
                        ) {
                            Text(
                                text = item.startTime,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.endTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    if (item.completed) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onToggleDone(item) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.completed) {
                                Icon(Icons.Rounded.Check, contentDescription = "Feito", tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${DateUtils.formatMinutes(item.durationMinutes)} • ${if (viewMode > 0) DateUtils.readableDateKey(item.dateKey) else cat.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEdit(item) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SocialLifeTabContent(
    habits: List<Habit>,
    completedToday: Set<String>,
    todayKey: String,
    onToggleDone: (Habit, String, Boolean) -> Unit,
    onAddSuggestion: (String) -> Unit,
    onEdit: (Habit) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ProntiqCard(containerColor = ProntiqColors.pastels.peach.copy(alpha = 0.65f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = ProntiqColors.pastels.onPeach)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Relações saudáveis, sem competição",
                        style = MaterialTheme.typography.titleMedium,
                        color = ProntiqColors.pastels.onPeach
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Cultive presença com quem importa para você no seu ritmo — sem pontuação de popularidade ou pressão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }
        }
        item {
            Text(
                text = "Ideias gentis para adicionar",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                socialSuggestions.forEach { s ->
                    FilterChip(
                        selected = false,
                        onClick = { onAddSuggestion(s) },
                        label = { Text(s, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.FavoriteBorder,
                    title = "Nenhum hábito social ainda",
                    message = "Escolha uma sugestão acima ou crie um objetivo personalizado com o botão +.",
                    pastelSlot = "PEACH"
                )
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val done = completedToday.contains(habit.id)
                ProntiqCard(
                    containerColor = if (done) ProntiqColors.pastels.sage.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onToggleDone(habit, todayKey, !done) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) Icon(Icons.Rounded.Check, contentDescription = "Concluído", tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                HabitFrequency.safeValueOf(habit.frequency).label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEdit(habit) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(habit.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitEditorDialog(
    initial: Habit,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(HabitCategory.safeValueOf(initial.category)) }
    var frequency by remember { mutableStateOf(HabitFrequency.safeValueOf(initial.frequency)) }
    var days by remember { mutableStateOf(initial.daysOfWeek.toSet().ifEmpty { setOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }) }
    var time by remember { mutableStateOf(initial.time) }
    var goal by remember { mutableStateOf(initial.goal) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Novo hábito" else "Editar hábito") },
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
                    onValueChange = { description = it.take(300) },
                    label = { Text("Descrição (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoria", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Frequência", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitFrequency.entries.forEach { f ->
                        FilterChip(
                            selected = frequency == f,
                            onClick = { frequency = f },
                            label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (frequency != HabitFrequency.DAILY) {
                    Text("Dias da semana", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1L..7L).forEach { d ->
                            val selected = days.contains(d)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        days = if (selected && days.size > 1) days - d else days + d
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = weekDayLabels[(d - 1).toInt()],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
                        value = goal,
                        onValueChange = { goal = it.take(80) },
                        label = { Text("Meta") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ativar lembrete", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTime = if (Regex("^[0-9]{2}:[0-9]{2}$").matches(time)) time else ""
                    onSave(
                        initial.copy(
                            name = name,
                            description = description,
                            category = category.name,
                            frequency = frequency.name,
                            daysOfWeek = if (frequency == HabitFrequency.DAILY) listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) else days.sorted(),
                            time = cleanTime,
                            goal = goal,
                            reminderEnabled = reminder
                        )
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_habit_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineEditorDialog(
    initial: RoutineItem,
    onDismiss: () -> Unit,
    onSave: (RoutineItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(HabitCategory.safeValueOf(initial.category)) }
    var dateKey by remember { mutableStateOf(initial.dateKey.ifBlank { DateUtils.todayKey() }) }
    var startTime by remember { mutableStateOf(initial.startTime) }
    var endTime by remember { mutableStateOf(initial.endTime) }
    var reminder by remember { mutableStateOf(initial.reminderEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nova atividade" else "Editar atividade") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Atividade (ex: Estudar, Treinar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("Descrição (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Data (AAAA-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Início (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it.take(5) },
                        label = { Text("Fim (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Categoria", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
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
                    val safeDate = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) dateKey else DateUtils.todayKey()
                    val safeStart = if (Regex("^[0-9]{2}:[0-9]{2}$").matches(startTime)) startTime else "08:00"
                    val safeEnd = if (Regex("^[0-9]{2}:[0-9]{2}$").matches(endTime)) endTime else "09:00"
                    val dur = DateUtils.calculateSleepMinutes(safeStart, safeEnd, 0L).coerceIn(1L, 720L)
                    onSave(
                        initial.copy(
                            title = title,
                            description = description,
                            category = category.name,
                            dateKey = safeDate,
                            startTime = safeStart,
                            endTime = safeEnd,
                            durationMinutes = dur,
                            reminderEnabled = reminder
                        )
                    )
                },
                enabled = title.trim().isNotEmpty()
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
