package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.auth.signOutUser
import com.example.data.model.HabitCategory
import com.example.data.repository.ProntiqRepository
import com.example.ui.navigation.Routes
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EvolutionScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.ScreenTimeScreen
import com.example.ui.screens.SleepScreen
import com.example.ui.state.ProntiqViewModel
import com.example.ui.theme.ProntiqTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProntiqAppRoot()
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(Routes.HOME, "Início", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavTab(Routes.HABITS, "Hábitos", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    BottomNavTab(Routes.FOCUS, "Foco", Icons.Filled.Timer, Icons.Outlined.Timer),
    BottomNavTab(Routes.EVOLUTION, "Evolução", Icons.Filled.AutoGraph, Icons.Outlined.AutoGraph),
    BottomNavTab(Routes.PROFILE, "Perfil", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
private fun ProntiqAppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        ProntiqTheme(darkTheme = true, accentKey = "VIOLET", fontScale = 1f) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedProntiqApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedProntiqApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ProntiqViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                ProntiqViewModel(
                    repository = ProntiqRepository(context.applicationContext, user.uid),
                    appContext = context.applicationContext,
                    firebaseUser = user
                )
            }
        }
    )

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val routineBlocks by viewModel.routineBlocks.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val sleepLogs by viewModel.sleepLogs.collectAsStateWithLifecycle()
    val screenTimeLogs by viewModel.screenTimeLogs.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val phoneFreeTimer by viewModel.phoneFreeTimer.collectAsStateWithLifecycle()

    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearErrorMessage()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    ProntiqTheme(
        darkTheme = profile.darkMode,
        accentKey = profile.accentColor,
        fontScale = profile.fontScale.toFloat()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(navController = navController, startDestination = Routes.HOME) {
                    composable(Routes.HOME) {
                        DashboardScreen(
                            profile = profile,
                            habits = habits,
                            routineBlocks = routineBlocks,
                            focusSessions = focusSessions,
                            sleepLogs = sleepLogs,
                            screenTimeLogs = screenTimeLogs,
                            onToggleHabit = { viewModel.toggleHabitCompletion(it) },
                            onToggleRoutine = { viewModel.toggleRoutineComplete(it) },
                            onOpenRoutine = { navController.navigate(Routes.ROUTINE) },
                            onOpenFocus = { navController.navigate(Routes.FOCUS) },
                            onOpenSleep = { navController.navigate(Routes.SLEEP) },
                            onOpenScreenTime = { navController.navigate(Routes.SCREEN_TIME) },
                            onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                            onOpenRelationships = { navController.navigate(Routes.RELATIONSHIPS) },
                            onOpenHabits = { navController.navigate(Routes.HABITS) }
                        )
                    }
                    composable(Routes.HABITS) {
                        HabitsScreen(
                            habits = habits,
                            onSaveHabit = { h, done -> viewModel.saveHabit(h, done) },
                            onToggleCompletion = { viewModel.toggleHabitCompletion(it) },
                            onTogglePaused = { viewModel.toggleHabitPaused(it) },
                            onDeleteHabit = { viewModel.deleteHabit(it) }
                        )
                    }
                    composable(Routes.RELATIONSHIPS) {
                        HabitsScreen(
                            habits = habits,
                            initialCategoryFilter = HabitCategory.RELACIONAMENTOS,
                            onSaveHabit = { h, done -> viewModel.saveHabit(h, done) },
                            onToggleCompletion = { viewModel.toggleHabitCompletion(it) },
                            onTogglePaused = { viewModel.toggleHabitPaused(it) },
                            onDeleteHabit = { viewModel.deleteHabit(it) }
                        )
                    }
                    composable(Routes.FOCUS) {
                        FocusScreen(
                            timer = focusTimer,
                            sessions = focusSessions,
                            onSelectLevel = viewModel::selectFocusLevel,
                            onSelectDuration = viewModel::selectFocusDuration,
                            onSetBreakMinutes = viewModel::setFocusBreakMinutes,
                            onSelectActivity = viewModel::setFocusActivity,
                            onLabelChange = viewModel::setFocusLabel,
                            onStartOrResume = viewModel::startOrResumeFocusTimer,
                            onPause = viewModel::pauseFocusTimer,
                            onFinishEarly = viewModel::finishFocusTimerEarly,
                            onDeleteSession = viewModel::deleteFocusSession
                        )
                    }
                    composable(Routes.EVOLUTION) {
                        EvolutionScreen(
                            profile = profile,
                            habits = habits,
                            focusSessions = focusSessions,
                            sleepLogs = sleepLogs,
                            screenTimeLogs = screenTimeLogs,
                            computeMonthlyProgress = { monthPrefix ->
                                viewModel.computeMonthlyCategoryProgress(
                                    monthPrefix, habits, focusSessions, sleepLogs, screenTimeLogs, profile
                                )
                            },
                            onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) }
                        )
                    }
                    composable(Routes.PROFILE) {
                        ProfileScreen(
                            profile = profile,
                            onUpdateSettings = viewModel::updateSettings,
                            onOpenRoutine = { navController.navigate(Routes.ROUTINE) },
                            onOpenSleep = { navController.navigate(Routes.SLEEP) },
                            onOpenScreenTime = { navController.navigate(Routes.SCREEN_TIME) },
                            onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                            onOpenRelationships = { navController.navigate(Routes.RELATIONSHIPS) },
                            onExportJson = { cb -> viewModel.exportDataJson(cb) },
                            onDeleteAllData = viewModel::deleteAllData,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                    composable(Routes.ROUTINE) {
                        RoutineScreen(
                            routineBlocks = routineBlocks,
                            onBack = { navController.popBackStack() },
                            onSaveBlock = { b, done -> viewModel.saveRoutineBlock(b, done) },
                            onToggleComplete = { viewModel.toggleRoutineComplete(it) },
                            onSwapOrder = { a, b -> viewModel.swapRoutineOrder(a, b) },
                            onDeleteBlock = { viewModel.deleteRoutineBlock(it) }
                        )
                    }
                    composable(Routes.SLEEP) {
                        SleepScreen(
                            profile = profile,
                            sleepLogs = sleepLogs,
                            onBack = { navController.popBackStack() },
                            onSaveSleepLog = { l, done -> viewModel.saveSleepLog(l, done) },
                            onDeleteSleepLog = { viewModel.deleteSleepLog(it) },
                            onUpdateSleepGoal = { bed, wake, goal ->
                                viewModel.updateSettings(
                                    mapOf(
                                        "sleepTargetBedtime" to bed,
                                        "sleepTargetWakeTime" to wake,
                                        "sleepGoalMinutes" to goal
                                    )
                                )
                            }
                        )
                    }
                    composable(Routes.SCREEN_TIME) {
                        ScreenTimeScreen(
                            profile = profile,
                            logs = screenTimeLogs,
                            phoneFreeTimer = phoneFreeTimer,
                            onBack = { navController.popBackStack() },
                            onSaveLog = { viewModel.saveScreenTimeLog(it) },
                            onStartPhoneFree = viewModel::startPhoneFreeMoment,
                            onStopPhoneFree = viewModel::stopPhoneFreeMoment
                        )
                    }
                    composable(Routes.ACHIEVEMENTS) {
                        val achievements = remember(habits, focusSessions, sleepLogs, routineBlocks, profile) {
                            viewModel.computeAchievements(habits, focusSessions, sleepLogs, routineBlocks, profile)
                        }
                        AchievementsScreen(
                            achievements = achievements,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
