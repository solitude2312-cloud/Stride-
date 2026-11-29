package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.system.configureAppCheck
import com.example.ui.StrideViewModel
import com.example.ui.screens.ActiveTaskScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TaskCreateScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.theme.StrideTheme

object StrideRoutes {
    const val HOME = "home"
    const val FEED = "feed"
    const val STATS = "stats"
    const val WIDGETS = "widgets"
    const val PROFILE = "profile"
    const val ONBOARDING = "onboarding"
    const val TASK_CREATE = "task_create?taskId={taskId}"
    const val ACTIVE_TASK = "active_task/{taskId}"

    fun taskCreate(taskId: Long? = null): String =
        if (taskId != null) "task_create?taskId=$taskId" else "task_create?taskId=-1"

    fun activeTask(taskId: Long): String = "active_task/$taskId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: configure Firebase App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val viewModel: StrideViewModel = viewModel()
            StrideAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun StrideAppRoot(viewModel: StrideViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val genState by viewModel.characterGenState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatusMessage()
        }
    }

    LaunchedEffect(state.lowStorageWarning) {
        if (state.lowStorageWarning) {
            snackbarHostState.showSnackbar("Device storage is running low; consider exporting a backup.")
        }
    }

    val tabs = listOf(
        BottomNavTab(StrideRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
        BottomNavTab(StrideRoutes.FEED, "Feed", Icons.Filled.DynamicFeed, Icons.Outlined.DynamicFeed),
        BottomNavTab(StrideRoutes.STATS, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart),
        BottomNavTab(StrideRoutes.WIDGETS, "Widgets", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        BottomNavTab(StrideRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }

    StrideTheme(yearlyPrestigeTheme = state.progress.yearlyThemeUnlocked && state.progress.yearlyThemeEnabled) {
        val colors = StrideTheme.colors
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = colors.surface,
                        contentColor = colors.textPrimary
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(StrideRoutes.HOME) { saveState = true }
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
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.primaryAccent,
                                    selectedTextColor = colors.primaryAccent,
                                    indicatorColor = colors.primaryAccent.copy(alpha = 0.16f),
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = StrideRoutes.HOME
                ) {
                    composable(StrideRoutes.HOME) {
                        HomeScreen(
                            state = state,
                            onCreateTask = { navController.navigate(StrideRoutes.taskCreate()) },
                            onEditTask = { id -> navController.navigate(StrideRoutes.taskCreate(id)) },
                            onOpenTask = { id -> navController.navigate(StrideRoutes.activeTask(id)) },
                            onStartTask = { id -> viewModel.startTask(id) },
                            onExtendTask = { id, mins -> viewModel.extendTask(id, mins) },
                            onDeleteTask = { id -> viewModel.deleteTask(id) },
                            onOpenOnboarding = { navController.navigate(StrideRoutes.ONBOARDING) },
                            onClearDemoData = { viewModel.clearDemoData() },
                            onRefreshMonologue = { viewModel.refreshMonologue() },
                            onDismissAbsorb = { viewModel.dismissShieldAbsorbEvent() },
                            onDismissLevelUp = { viewModel.dismissLevelUpEvent() },
                            onShareWidget = { type -> viewModel.shareCard(context, type) }
                        )
                    }

                    composable(StrideRoutes.FEED) {
                        FeedScreen(state = state)
                    }

                    composable(StrideRoutes.STATS) {
                        StatsScreen(state = state)
                    }

                    composable(StrideRoutes.WIDGETS) {
                        WidgetsScreen(
                            state = state,
                            onTogglePin = { viewModel.toggleWidgetPin(it) },
                            onCycleSize = { viewModel.cycleWidgetSize(it) },
                            onMoveWidget = { type, delta -> viewModel.moveWidget(type, delta) },
                            onShareCard = { ctx, type -> viewModel.shareCard(ctx, type) }
                        )
                    }

                    composable(StrideRoutes.PROFILE) {
                        ProfileScreen(
                            state = state,
                            onOpenOnboarding = { navController.navigate(StrideRoutes.ONBOARDING) },
                            onToggleYearlyTheme = { viewModel.toggleYearlyTheme(it) },
                            onExportJson = { viewModel.exportBackupJson() },
                            onImportJson = { json -> viewModel.importBackupJson(json) },
                            onClearDemoData = { viewModel.clearDemoData() },
                            onClearAllData = {
                                viewModel.clearAllData()
                                navController.navigate(StrideRoutes.ONBOARDING)
                            }
                        )
                    }

                    composable(StrideRoutes.ONBOARDING) {
                        OnboardingScreen(
                            currentCharacter = state.character,
                            genState = genState,
                            onGenerateOnline = { persona -> viewModel.generateCharacterOnline(persona) },
                            onUseOfflineFallback = { persona -> viewModel.applyOfflineFallbackCharacter(persona) },
                            onDone = { navController.popBackStack() },
                            onResetGenState = { viewModel.resetCharacterGenState() }
                        )
                    }

                    composable(
                        route = StrideRoutes.TASK_CREATE,
                        arguments = listOf(navArgument("taskId") { type = NavType.LongType; defaultValue = -1L })
                    ) { entry ->
                        val taskId = entry.arguments?.getLong("taskId") ?: -1L
                        val existing = if (taskId > 0L) state.tasks.firstOrNull { it.id == taskId } else null
                        TaskCreateScreen(
                            existingTask = existing,
                            onSave = { id, title, cat, start, end, notes ->
                                viewModel.createOrUpdateTask(id, title, cat, start, end, notes)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = StrideRoutes.ACTIVE_TASK,
                        arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                    ) { entry ->
                        val taskId = entry.arguments?.getLong("taskId") ?: -1L
                        val task = state.tasks.firstOrNull { it.id == taskId }
                        ActiveTaskScreen(
                            task = task,
                            state = state,
                            onStartTask = { viewModel.startTask(it) },
                            onAttachProof = { id, uri -> viewModel.attachProofImage(id, uri) },
                            onCompleteTask = { id ->
                                viewModel.completeTaskWithProof(id)
                                navController.popBackStack()
                            },
                            onExtendTask = { id, mins -> viewModel.extendTask(id, mins) },
                            onForfeitTask = { id ->
                                viewModel.forfeitOverdueTask(id)
                                navController.popBackStack()
                            },
                            onRefreshMonologue = { viewModel.refreshMonologue() },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
