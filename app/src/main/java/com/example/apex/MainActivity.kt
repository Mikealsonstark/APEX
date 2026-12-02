package com.example.apex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.apex.ui.screens.DriveScreen
import com.example.apex.ui.screens.HistoryScreen
import com.example.apex.ui.screens.SettingsScreen
import com.example.apex.ui.screens.TripDetailScreen
import com.example.apex.ui.theme.ApexTheme
import com.example.apex.ui.theme.ThemeController

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT,
            ),
        )
        super.onCreate(savedInstanceState)
        setContent {
            ApexAppUi()
        }
    }
}

private data class TopDestination(val route: String, val label: String, val icon: ImageVector)

private val topDestinations = listOf(
    TopDestination("drive", "Drive", Icons.Filled.Map),
    TopDestination("history", "History", Icons.Filled.History),
    TopDestination("settings", "Settings", Icons.Filled.Settings),
)

@Composable
private fun ApexAppUi() {
    val theme by ThemeController.theme.collectAsState()
    val activity = LocalActivity.current as? ComponentActivity

    // Match system bars to light/dark styles whenever the theme changes.
    LaunchedEffect(theme.isLight) {
        val style = if (theme.isLight)
            SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            )
        else
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    ApexTheme(theme = theme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val route = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (topDestinations.any { it.route == route }) {
                NavigationBar {
                    topDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = route == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "drive",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("drive") {
                DriveScreen()
            }
            composable("history") {
                HistoryScreen(onOpenTrip = { id -> navController.navigate("trip/$id") })
            }
            composable("settings") {
                SettingsScreen()
            }
            composable("trip/{id}") { entry ->
                TripDetailScreen(
                    tripId = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
    }
}
