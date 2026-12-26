package com.arabinote.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arabinote.app.ui.screens.HistoryScreen
import com.arabinote.app.ui.screens.HomeScreen
import com.arabinote.app.ui.screens.NoteDetailScreen
import com.arabinote.app.ui.screens.SettingsScreen
import com.arabinote.app.ui.theme.ArabiNoteTheme
import com.arabinote.app.ui.theme.MutedText
import com.arabinote.app.ui.theme.NavyPrimary
import com.arabinote.app.ui.theme.OrangeAccent
import com.arabinote.app.ui.theme.OrangeTint
import com.arabinote.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ArabiNoteTheme {
                ArabiNoteRoot()
            }
        }
    }
}

@Composable
private fun ArabiNoteRoot() {
    val navController = rememberNavController()
    val vm: MainViewModel = viewModel()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val showBottomBar = currentRoute in setOf("home", "history", "settings")

    val navColors = NavigationBarItemDefaults.colors(
        selectedIconColor = OrangeAccent,
        selectedTextColor = NavyPrimary,
        indicatorColor = OrangeTint,
        unselectedIconColor = MutedText,
        unselectedTextColor = MutedText
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = currentRoute == "home",
                        onClick = {
                            navController.navigate("home") {
                                popUpTo("home") { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                        label = { Text("Record") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = currentRoute == "history",
                        onClick = {
                            navController.navigate("history") {
                                popUpTo("home")
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                        label = { Text("Notes") },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = {
                            navController.navigate("settings") {
                                popUpTo("home")
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                        colors = navColors
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        viewModel = vm,
                        onOpenNote = { id -> navController.navigate("note/$id") },
                        onOpenSettings = {
                            navController.navigate("settings") {
                                popUpTo("home")
                                launchSingleTop = true
                            }
                        },
                        onOpenHistory = {
                            navController.navigate("history") {
                                popUpTo("home")
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable("history") {
                    HistoryScreen(
                        viewModel = vm,
                        onOpenNote = { id -> navController.navigate("note/$id") }
                    )
                }
                composable("settings") {
                    SettingsScreen(viewModel = vm)
                }
                composable(
                    route = "note/{noteId}",
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                ) { entry ->
                    val noteId = entry.arguments?.getLong("noteId") ?: 0L
                    NoteDetailScreen(
                        noteId = noteId,
                        viewModel = vm,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
