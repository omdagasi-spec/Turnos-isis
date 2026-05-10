package com.personal.taskai.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.personal.taskai.features.ai.ui.ChatScreen
import com.personal.taskai.features.calendar.ui.CalendarScreen
import com.personal.taskai.features.habits.ui.HabitsScreen
import com.personal.taskai.features.matrix.ui.MatrixScreen
import com.personal.taskai.features.tasks.ui.TasksScreen
import com.personal.taskai.features.tasks.ui.TodayScreen
import com.personal.taskai.ui.theme.Background
import com.personal.taskai.ui.theme.AccentViolet
import com.personal.taskai.ui.theme.BackgroundSecondary
import com.personal.taskai.ui.theme.Border
import com.personal.taskai.ui.theme.TextSecondary

sealed class Screen(val route: String) {
    object Today : Screen("today")
    object Tasks : Screen("tasks")
    object Matrix : Screen("matrix")
    object Calendar : Screen("calendar")
    object Habits : Screen("habits")
    object Chat : Screen("chat")
    object Settings : Screen("settings")
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Today, "Hoy", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Tasks, "Tareas", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    BottomNavItem(Screen.Matrix, "Matriz", Icons.Filled.GridView, Icons.Outlined.GridView),
    BottomNavItem(Screen.Calendar, "Calendario", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    BottomNavItem(Screen.Habits, "Hábitos", Icons.Filled.Whatshot, Icons.Outlined.Whatshot),
    BottomNavItem(Screen.Chat, "IA", Icons.Filled.SmartToy, Icons.Outlined.SmartToy)
)

@Composable
fun TaskAiNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(
                containerColor = BackgroundSecondary,
                tonalElevation = 0.dp
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(item.screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentViolet,
                            selectedTextColor = AccentViolet,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = AccentViolet.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Today.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Today.route) {
                TodayScreen(onNavigateToSettings = { navController.navigate(Screen.Settings.route) })
            }
            composable(Screen.Tasks.route) { TasksScreen() }
            composable(Screen.Matrix.route) { MatrixScreen() }
            composable(Screen.Calendar.route) { CalendarScreen() }
            composable(Screen.Habits.route) { HabitsScreen() }
            composable(Screen.Chat.route) { ChatScreen() }
            composable(Screen.Settings.route) { SettingsScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
