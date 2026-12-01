package com.example.habittracker.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.habittracker.ui.HabitViewModel
import com.example.habittracker.ui.WeatherViewModel
import com.example.habittracker.ui.screens.ActivityScreen
import com.example.habittracker.ui.screens.HabitDetailScreen
import com.example.habittracker.ui.screens.HabitFormScreen
import com.example.habittracker.ui.screens.HabitsScreen
import com.example.habittracker.ui.screens.WeatherScreen
import com.example.habittracker.ui.screens.StatsScreen

object Routes {
    const val HABITS = "habits"
    const val STATS = "stats"
    const val ACTIVITY = "activity"
    const val WEATHER = "weather"
    const val ADD = "add"
    const val DETAIL = "detail/{habitId}"
    const val EDIT = "edit/{habitId}"

    fun detail(id: Long) = "detail/$id"
    fun edit(id: Long) = "edit/$id"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HABITS, "Habits", Icons.Default.CheckCircle),
    Tab(Routes.STATS, "Stats", Icons.Default.DateRange),
    Tab(Routes.ACTIVITY, "Activity", Icons.AutoMirrored.Filled.List),
    Tab(Routes.WEATHER, "Weather", Icons.Default.Info)
)

private val habitIdArg = listOf(navArgument("habitId") { type = NavType.LongType })

@Composable
fun HabitApp(viewModel: HabitViewModel = viewModel(factory = HabitViewModel.Factory)) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.messages.collect { message ->
                val result = snackbarHostState.showSnackbar(
                    message = message.text,
                    actionLabel = if (message.canUndo) "Undo" else null,
                    duration = if (message.canUndo) SnackbarDuration.Long else SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (tabs.any { it.route == currentRoute }) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Routes.HABITS) {
                FloatingActionButton(onClick = { navController.navigate(Routes.ADD) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add habit")
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HABITS,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.HABITS) {
                HabitsScreen(
                    state = state,
                    onFilter = viewModel::setFilter,
                    onToggle = viewModel::toggleToday,
                    onDelete = viewModel::deleteHabit,
                    onOpen = { navController.navigate(Routes.detail(it)) }
                )
            }
            composable(Routes.STATS) {
                StatsScreen(state = state)
            }
            composable(Routes.ACTIVITY) {
                ActivityScreen(entries = state.activity, onClear = viewModel::clearActivity)
            }
            composable(Routes.WEATHER) {
                val weatherViewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
                val weatherState by weatherViewModel.weather.collectAsStateWithLifecycle()
                val searchState by weatherViewModel.search.collectAsStateWithLifecycle()
                WeatherScreen(
                    weather = weatherState,
                    search = searchState,
                    onSearch = weatherViewModel::search,
                    onSelectCity = weatherViewModel::selectCity,
                    onRefresh = weatherViewModel::refresh
                )
            }
            composable(Routes.DETAIL, arguments = habitIdArg) { entry ->
                val id = entry.arguments?.getLong("habitId") ?: -1L
                HabitDetailScreen(
                    item = state.allItems.firstOrNull { it.habit.id == id },
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.edit(id)) },
                    onDelete = {
                        viewModel.deleteHabit(id)
                        navController.popBackStack()
                    },
                    onToggleDay = { viewModel.toggleDay(id, it) }
                )
            }
            composable(Routes.ADD) {
                HabitFormScreen(
                    existing = null,
                    existingNames = state.allItems.map { it.habit.name },
                    onSave = { name, goal ->
                        viewModel.saveHabit(null, name, goal)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EDIT, arguments = habitIdArg) { entry ->
                val id = entry.arguments?.getLong("habitId") ?: -1L
                HabitFormScreen(
                    existing = state.allItems.firstOrNull { it.habit.id == id }?.habit,
                    existingNames = state.allItems.filter { it.habit.id != id }.map { it.habit.name },
                    onSave = { name, goal ->
                        viewModel.saveHabit(id, name, goal)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
