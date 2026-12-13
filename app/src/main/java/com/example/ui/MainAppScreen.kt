package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EvolutionScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.HabitsAndRoutineScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.viewmodel.ProntiqViewModel

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val mainTabs = listOf(
    NavTab("Início", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab("Hábitos", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_habits"),
    NavTab("Foco", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_focus"),
    NavTab("Evolução", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph, "nav_evolution"),
    NavTab("Perfil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun MainAppScreen(
    viewModel: ProntiqViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val phoneFreeTimer by viewModel.phoneFreeTimer.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Return to Home tab on back press when on secondary tabs
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        mainTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        mainTabs.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (dataState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    } else {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            },
                            label = "main_tab_transition"
                        ) { tab ->
                            when (tab) {
                                0 -> DashboardScreen(
                                    data = dataState,
                                    focusTimer = focusTimer,
                                    onToggleHabitDone = viewModel::toggleHabitDone,
                                    onToggleRoutineDone = viewModel::toggleRoutineDone,
                                    onNavigateTab = { selectedTab = it }
                                )

                                1 -> HabitsAndRoutineScreen(
                                    data = dataState,
                                    onSaveHabit = viewModel::saveHabit,
                                    onToggleHabitPaused = viewModel::toggleHabitPaused,
                                    onDeleteHabit = viewModel::deleteHabit,
                                    onToggleHabitDone = viewModel::toggleHabitDone,
                                    onSaveRoutine = viewModel::saveRoutineItem,
                                    onToggleRoutineDone = viewModel::toggleRoutineDone,
                                    onDeleteRoutine = viewModel::deleteRoutineItem
                                )

                                2 -> FocusScreen(
                                    data = dataState,
                                    focusTimer = focusTimer,
                                    phoneFreeTimer = phoneFreeTimer,
                                    onSelectLevel = viewModel::selectFocusLevel,
                                    onSelectDuration = viewModel::selectFocusDuration,
                                    onSelectActivity = viewModel::selectFocusActivity,
                                    onStartFocus = viewModel::startFocus,
                                    onPauseFocus = viewModel::pauseFocus,
                                    onFinishFocusEarly = viewModel::finishFocusEarly,
                                    onCancelFocus = viewModel::cancelFocus,
                                    onStartBreak = viewModel::startBreak,
                                    onAddSleepLog = viewModel::addSleepLog,
                                    onDeleteSleepLog = viewModel::deleteSleepLog,
                                    onAddManualScreenTime = viewModel::addManualScreenTime,
                                    onStartPhoneFree = viewModel::startPhoneFreeSession,
                                    onStopPhoneFree = viewModel::stopPhoneFreeSession
                                )

                                3 -> EvolutionScreen(data = dataState)

                                else -> ProfileScreen(
                                    data = dataState,
                                    userEmail = userEmail,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onClearAllRecords = viewModel::clearAllRecords,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
