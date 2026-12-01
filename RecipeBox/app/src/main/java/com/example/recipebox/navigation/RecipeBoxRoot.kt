package com.example.recipebox.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.recipebox.ui.AppViewModelProvider
import com.example.recipebox.ui.AuthViewModel
import com.example.recipebox.ui.DiscoverViewModel
import com.example.recipebox.ui.FavoritesViewModel
import com.example.recipebox.ui.PlannerViewModel
import com.example.recipebox.ui.ProfileViewModel
import com.example.recipebox.ui.RecipeDetailViewModel
import com.example.recipebox.ui.SessionViewModel
import com.example.recipebox.ui.ShoppingViewModel
import com.example.recipebox.ui.components.LockedScreen
import com.example.recipebox.ui.screens.AuthScreen
import com.example.recipebox.ui.screens.DiscoverScreen
import com.example.recipebox.ui.screens.FavoritesScreen
import com.example.recipebox.ui.screens.PlannerScreen
import com.example.recipebox.ui.screens.ProfileScreen
import com.example.recipebox.ui.screens.RecipeDetailScreen
import com.example.recipebox.ui.screens.ShoppingScreen

object Routes {
    const val DISCOVER = "discover"
    const val FAVORITES = "favorites"
    const val PLANNER = "planner"
    const val PROFILE = "profile"
    const val SHOPPING = "shopping"
    const val DETAIL = "detail/{recipeId}"
    const val AUTH = "auth?signUp={signUp}"

    fun detail(id: String) = "detail/$id"
    fun auth(signUp: Boolean = false) = "auth?signUp=$signUp"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DISCOVER, "Discover", Icons.Default.Home),
    Tab(Routes.FAVORITES, "Favorites", Icons.Default.Favorite),
    Tab(Routes.PLANNER, "Planner", Icons.Default.DateRange),
    Tab(Routes.PROFILE, "Profile", Icons.Default.Person)
)

private fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun RecipeBoxRoot(openRecipeId: String?, onRecipeOpened: () -> Unit) {
    val navController = rememberNavController()
    val sessionViewModel: SessionViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val user by sessionViewModel.user.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    LaunchedEffect(openRecipeId) {
        if (openRecipeId != null) {
            navController.navigate(Routes.detail(openRecipeId))
            onRecipeOpened()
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
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DISCOVER,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.DISCOVER) {
                val viewModel: DiscoverViewModel = viewModel(factory = AppViewModelProvider.Factory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                DiscoverScreen(
                    state = state,
                    events = viewModel.events,
                    snackbarHostState = snackbarHostState,
                    onVisible = viewModel::onVisible,
                    onQueryChange = viewModel::onQueryChange,
                    onSelectCategory = viewModel::selectCategory,
                    onRefresh = viewModel::refresh,
                    onSurprise = viewModel::surprise,
                    onOpenRecipe = { navController.navigate(Routes.detail(it)) }
                )
            }

            composable(Routes.FAVORITES) {
                if (user == null) {
                    LockedScreen(
                        title = "Favorites are for members",
                        text = "Sign in to save recipes with your own notes and ratings.",
                        onSignIn = { navController.navigate(Routes.auth()) }
                    )
                } else {
                    val viewModel: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory)
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    FavoritesScreen(
                        state = state,
                        events = viewModel.events,
                        snackbarHostState = snackbarHostState,
                        onOpenRecipe = { navController.navigate(Routes.detail(it)) },
                        onUpdate = viewModel::update,
                        onRemove = viewModel::remove,
                        onBrowse = { navController.navigateToTab(Routes.DISCOVER) }
                    )
                }
            }

            composable(Routes.PLANNER) {
                if (user == null) {
                    LockedScreen(
                        title = "The meal planner is for members",
                        text = "Sign in to plan your week and build a shopping list.",
                        onSignIn = { navController.navigate(Routes.auth()) }
                    )
                } else {
                    val viewModel: PlannerViewModel = viewModel(factory = AppViewModelProvider.Factory)
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    PlannerScreen(
                        state = state,
                        events = viewModel.events,
                        snackbarHostState = snackbarHostState,
                        onVisible = viewModel::onVisible,
                        onOpenRecipe = { navController.navigate(Routes.detail(it)) },
                        onMove = viewModel::move,
                        onRemove = viewModel::remove,
                        onOpenShopping = { navController.navigate(Routes.SHOPPING) },
                        onBrowse = { navController.navigateToTab(Routes.DISCOVER) }
                    )
                }
            }

            composable(Routes.SHOPPING) {
                if (user == null) {
                    LockedScreen(
                        title = "The shopping list is for members",
                        text = "Sign in to build a shopping list from your meal plan.",
                        onSignIn = { navController.navigate(Routes.auth()) }
                    )
                } else {
                    val viewModel: ShoppingViewModel = viewModel(factory = AppViewModelProvider.Factory)
                    val state by viewModel.uiState.collectAsStateWithLifecycle()
                    ShoppingScreen(
                        state = state,
                        events = viewModel.events,
                        snackbarHostState = snackbarHostState,
                        onBack = { navController.popBackStack() },
                        onAdd = viewModel::addItem,
                        onChecked = viewModel::setChecked,
                        onRemove = viewModel::remove,
                        onClearChecked = viewModel::clearChecked,
                        onGenerate = viewModel::generateFromPlan
                    )
                }
            }

            composable(Routes.PROFILE) {
                val viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.Factory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                ProfileScreen(
                    state = state,
                    events = viewModel.events,
                    snackbarHostState = snackbarHostState,
                    onVisible = viewModel::onVisible,
                    onRefresh = viewModel::refresh,
                    onUpdateName = viewModel::updateName,
                    onSetDailyRecipe = viewModel::setDailyRecipe,
                    onSetPlannerReminder = viewModel::setPlannerReminder,
                    onFetchIdeaNow = viewModel::fetchRecipeIdeaNow,
                    onSignOut = viewModel::signOut,
                    onSignIn = { signUp -> navController.navigate(Routes.auth(signUp)) }
                )
            }

            composable(
                Routes.DETAIL,
                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
            ) {
                val viewModel: RecipeDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                RecipeDetailScreen(
                    state = state,
                    events = viewModel.events,
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.popBackStack() },
                    onRetry = viewModel::retry,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddToPlan = viewModel::addToPlan,
                    onAddToShopping = viewModel::addToShopping,
                    onRequireSignIn = { navController.navigate(Routes.auth()) },
                    onSignIn = { navController.navigate(Routes.auth()) }
                )
            }

            composable(
                Routes.AUTH,
                arguments = listOf(
                    navArgument("signUp") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                val viewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
                val state by viewModel.state.collectAsStateWithLifecycle()
                AuthScreen(
                    state = state,
                    events = viewModel.events,
                    snackbarHostState = snackbarHostState,
                    startOnSignUp = entry.arguments?.getBoolean("signUp") ?: false,
                    onSignIn = viewModel::signIn,
                    onSignUp = viewModel::signUp,
                    onResetPassword = viewModel::resetPassword,
                    onClearMessages = viewModel::clearMessages,
                    onCompleted = { navController.popBackStack() },
                    onContinueAsGuest = { navController.popBackStack() }
                )
            }
        }
    }
}
