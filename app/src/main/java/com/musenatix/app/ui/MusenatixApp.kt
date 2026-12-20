package com.musenatix.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.musenatix.app.ui.components.BottomNavigationBar
import com.musenatix.app.ui.components.NavItem
import com.musenatix.app.ui.screens.accounts.AccountsScreen
import com.musenatix.app.ui.screens.dashboard.DashboardScreen
import com.musenatix.app.ui.screens.detail.DetailScreen
import com.musenatix.app.ui.screens.detail.DetailViewModel
import com.musenatix.app.ui.screens.settings.SettingsScreen

object Routes {
    const val DASHBOARD = "dashboard"
    const val ACCOUNTS = "accounts"
    const val SETTINGS = "settings"
    const val DETAIL = "account/{${DetailViewModel.ARG_ACCOUNT_ID}}"

    fun detail(id: Long) = "account/$id"
}

private val tabItems = listOf(
    NavItem(Routes.DASHBOARD, "Dashboard", Icons.Default.Home),
    NavItem(Routes.ACCOUNTS, "Accounts", Icons.Default.Person),
    NavItem(Routes.SETTINGS, "Settings", Icons.Default.Settings),
)

@Composable
fun MusenatixApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != null && tabItems.any { it.route == currentRoute }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                BottomNavigationBar(currentRoute = currentRoute, items = tabItems, onNavigate = navigateToTab)
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    snackbarHostState = snackbarHostState,
                    onOpenAccount = { navController.navigate(Routes.detail(it)) },
                )
            }
            composable(Routes.ACCOUNTS) {
                AccountsScreen(
                    snackbarHostState = snackbarHostState,
                    onOpenAccount = { navController.navigate(Routes.detail(it)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(snackbarHostState = snackbarHostState)
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(DetailViewModel.ARG_ACCOUNT_ID) { type = NavType.LongType }),
            ) {
                DetailScreen(
                    snackbarHostState = snackbarHostState,
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navigateToTab(Routes.SETTINGS) },
                )
            }
        }
    }
}
