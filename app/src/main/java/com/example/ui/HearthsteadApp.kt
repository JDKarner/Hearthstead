package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.ui.platform.LocalContext
import com.example.reminders.ReminderScheduler
import com.example.ui.components.HouseholdSettingsDialog
import com.example.ui.components.ServerSyncDialog
import com.example.ui.screens.LittleHelperScreen
import com.example.ui.screens.SeasonalScreen
import com.example.ui.screens.SuppliesRestockScreen
import com.example.ui.screens.SystemDetailScreen
import com.example.ui.screens.SystemsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeeklyWinsScreen
import com.example.ui.viewmodel.HomeLedgerViewModel
import com.example.ui.viewmodel.SystemDetailUiState
import kotlinx.coroutines.delay

const val ROUTE_TODAY = "today"
const val ROUTE_SEASONAL = "seasonal"
const val ROUTE_SYSTEMS = "systems"
const val ROUTE_SYSTEM_DETAIL = "system_detail/{systemId}"
const val ROUTE_SUPPLIES = "supplies"
const val ROUTE_WEEKLY_WINS = "weekly_wins"
const val ROUTE_HELPER = "helper"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val BaseDestinations = listOf(
    TopLevelDestination(ROUTE_TODAY, "Today", Icons.Filled.Home, Icons.Outlined.Home, "nav_today"),
    TopLevelDestination(ROUTE_SEASONAL, "Seasonal", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_seasonal"),
    TopLevelDestination(ROUTE_SYSTEMS, "Systems", Icons.Filled.Build, Icons.Outlined.Build, "nav_systems")
)

private val HelperDestination = TopLevelDestination(
    ROUTE_HELPER, "Helper", Icons.Filled.Star, Icons.Outlined.StarOutline, "nav_helper"
)

@Composable
fun HearthsteadApp(
    viewModel: HomeLedgerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val undoPrompt by viewModel.undoPrompt.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val serverConnectFeedback by viewModel.serverConnectFeedback.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY
    val snackbarHostState = remember { SnackbarHostState() }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showServerSyncDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.preferences.remindersEnabled) {
        ReminderScheduler.syncSchedule(context, uiState.preferences.remindersEnabled)
    }

    val visibleDestinations = remember(uiState.preferences.showToddlerHelperTab) {
        if (uiState.preferences.showToddlerHelperTab) {
            BaseDestinations + HelperDestination
        } else {
            BaseDestinations
        }
    }

    // Sync immediately whenever the app resumes to the foreground
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Lightweight 15-second foreground revision poll while connected to self-hosted server
    LaunchedEffect(uiState.preferences.isServerConnected) {
        if (!uiState.preferences.isServerConnected) return@LaunchedEffect
        while (true) {
            delay(15_000L)
            viewModel.pollServerVersion()
        }
    }

    // If Young Child Helper tab is disabled while currently viewing it, return cleanly to Today
    LaunchedEffect(uiState.preferences.showToddlerHelperTab, currentRoute) {
        if (!uiState.preferences.showToddlerHelperTab && currentRoute == ROUTE_HELPER) {
            navController.navigate(ROUTE_TODAY) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(undoPrompt) {
        val prompt = undoPrompt ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = prompt.message,
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastCompletion(prompt.eventId)
        } else {
            viewModel.clearUndoPrompt()
        }
    }

    LaunchedEffect(statusMessage) {
        val message = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short
        )
        viewModel.clearStatusMessage()
    }

    val isTopLevel = visibleDestinations.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail && isTopLevel) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        visibleDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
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
                if (useNavRail && isTopLevel) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        visibleDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_TODAY,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable(ROUTE_TODAY) {
                            TodayScreen(
                                uiState = uiState,
                                onSwitchPartner = viewModel::switchActivePartner,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectFloor = viewModel::selectFloor,
                                onToggleEveningQuietBypass = viewModel::toggleEveningQuietBypass,
                                onToggleFocusMode = viewModel::toggleFocusMode,
                                onToggleLowBatteryMode = viewModel::toggleLowBatteryMode,
                                onPickForMe = viewModel::pickRandomFocusTask,
                                onSnoozeTaskToTomorrow = viewModel::snoozeTaskToTomorrow,
                                onSnoozeAllOverdue = viewModel::snoozeAllOverdueToTomorrow,
                                onCompleteTask = { viewModel.completeTask(it) },
                                onCycleAssignee = viewModel::cycleTaskAssignee,
                                onDeleteTask = viewModel::deleteTask,
                                onAddTask = viewModel::addTask,
                                onRefresh = viewModel::refreshFromServer,
                                onOpenSync = {
                                    viewModel.clearServerConnectFeedback()
                                    showServerSyncDialog = true
                                },
                                onOpenSettings = { showSettingsDialog = true },
                                onHandOffTask = viewModel::handOffTask,
                                onAcknowledgeHandoff = viewModel::acknowledgeHandoff,
                                onUpdateTask = viewModel::updateTask,
                                onOpenSupplies = { navController.navigate(ROUTE_SUPPLIES) },
                                onOpenWeeklyWins = { navController.navigate(ROUTE_WEEKLY_WINS) }
                            )
                        }
                        composable(ROUTE_SEASONAL) {
                            SeasonalScreen(
                                uiState = uiState,
                                onSelectSeason = viewModel::selectSeason,
                                onCompleteSeasonalTask = { viewModel.completeTask(it) },
                                onCycleAssignee = viewModel::cycleTaskAssignee,
                                onResetSeason = viewModel::resetSeasonChecklist,
                                onAddSeasonalTask = viewModel::addTask,
                                onUpdateTask = viewModel::updateTask,
                                onRefresh = viewModel::refreshFromServer
                            )
                        }
                        composable(ROUTE_SYSTEMS) {
                            SystemsScreen(
                                uiState = uiState,
                                onSelectSystem = { systemId ->
                                    navController.navigate("system_detail/$systemId")
                                },
                                onAddSystem = viewModel::addSystem,
                                onRefresh = viewModel::refreshFromServer,
                                onOpenSupplies = { navController.navigate(ROUTE_SUPPLIES) }
                            )
                        }
                        composable(
                            route = ROUTE_SYSTEM_DETAIL,
                            arguments = listOf(navArgument("systemId") { type = NavType.LongType })
                        ) { entry ->
                            val systemId = entry.arguments?.getLong("systemId") ?: -1L
                            val detailFlow = remember(systemId) { viewModel.observeSystemDetail(systemId) }
                            val detailState by detailFlow.collectAsStateWithLifecycle(initialValue = SystemDetailUiState())

                            SystemDetailScreen(
                                detailState = detailState,
                                allSystems = uiState.systems,
                                preferences = uiState.preferences,
                                todayEpochDay = uiState.todayEpochDay,
                                onNavigateBack = { navController.popBackStack() },
                                onUpdateSystem = viewModel::updateSystem,
                                onAddServiceLog = viewModel::addServiceLog,
                                onDeleteServiceLog = viewModel::deleteServiceLog,
                                onCompleteTask = { viewModel.completeTask(it) },
                                onCycleAssignee = viewModel::cycleTaskAssignee,
                                onUpdateTask = viewModel::updateTask,
                                onToggleSupplyRestock = viewModel::toggleSupplyRestock,
                                onAddSupply = viewModel::addSupplyItem
                            )
                        }
                        composable(ROUTE_SUPPLIES) {
                            SuppliesRestockScreen(
                                supplies = uiState.supplies,
                                systems = uiState.systems,
                                preferences = uiState.preferences,
                                onNavigateBack = { navController.popBackStack() },
                                onToggleRestock = viewModel::toggleSupplyRestock,
                                onAddSupply = viewModel::addSupplyItem,
                                onDeleteSupply = viewModel::deleteSupplyItem
                            )
                        }
                        composable(ROUTE_WEEKLY_WINS) {
                            WeeklyWinsScreen(
                                completions = uiState.historyCompletions,
                                serviceLogs = uiState.historyServiceLogs,
                                systems = uiState.systems,
                                toddlerStarsThisWeek = uiState.totalToddlerStarsThisWeek,
                                preferences = uiState.preferences,
                                todayEpochDay = uiState.todayEpochDay,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable(ROUTE_HELPER) {
                            LittleHelperScreen(
                                uiState = uiState,
                                onToggleToddlerChore = viewModel::toggleToddlerChore,
                                onAddToddlerChore = viewModel::addToddlerChore,
                                onResetToday = viewModel::resetToddlerToday,
                                onResetWeek = viewModel::resetToddlerWeek,
                                onRefresh = viewModel::refreshFromServer
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        HouseholdSettingsDialog(
            preferences = uiState.preferences,
            onDismiss = { showSettingsDialog = false },
            onOpenServerSync = {
                showSettingsDialog = false
                viewModel.clearServerConnectFeedback()
                showServerSyncDialog = true
            },
            onSave = { p1, p2, childName, toddler, goal, reward, youngChildEnabled, theme ->
                viewModel.updateHouseholdSettings(
                    partner1Name = p1,
                    partner2Name = p2,
                    childName = childName,
                    toddlerName = toddler,
                    weeklyStarGoal = goal,
                    weeklyRewardTitle = reward,
                    youngChildHelperEnabled = youngChildEnabled,
                    themeMode = theme
                )
                showSettingsDialog = false
            },
            onSaveReminders = { enabled, morning, evening, safety ->
                viewModel.updateReminderSettings(
                    remindersEnabled = enabled,
                    morningNudgeEnabled = morning,
                    eveningLaunchpadNudgeEnabled = evening,
                    safetyAlertNudgeEnabled = safety
                )
                ReminderScheduler.syncSchedule(context, enabled)
            }
        )
    }

    if (showServerSyncDialog) {
        ServerSyncDialog(
            preferences = uiState.preferences,
            syncStatus = uiState.syncStatus,
            feedbackMessage = serverConnectFeedback,
            onDismiss = { showServerSyncDialog = false },
            onConnect = { url, key ->
                viewModel.connectToServer(url, key)
            },
            onSyncNow = { viewModel.refreshFromServer() },
            onDisconnect = { viewModel.disconnectServer() }
        )
    }
}
