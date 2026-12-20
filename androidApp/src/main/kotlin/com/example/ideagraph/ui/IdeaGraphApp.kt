package com.example.ideagraph.ui

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ideagraph.R

private data class Destination(val route: String, val label: Int, val symbol: String)
private val destinations = listOf(
    Destination("ideas", R.string.nav_ideas, "◉"),
    Destination("graph", R.string.nav_graph, "◇"),
    Destination("settings", R.string.nav_settings, "⚙"),
)

@Composable
fun IdeaGraphApp() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isRoot = destinations.any { it.route == route }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isRoot) {
                NavigationBar {
                    destinations.forEach { destination ->
                        NavigationBarItem(
                            selected = route == destination.route,
                            onClick = {
                                nav.navigate(destination.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(destination.symbol, style = MaterialTheme.typography.titleLarge) },
                            label = { Text(stringResource(destination.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = "ideas", modifier = Modifier.padding(padding)) {
            composable("ideas") {
                IdeasScreen(onNew = { nav.navigate("edit/new") }, onOpen = { nav.navigate("idea/${Uri.encode(it)}") })
            }
            composable("graph") { GraphScreen(onOpen = { nav.navigate("idea/${Uri.encode(it)}") }) }
            composable("settings") { SettingsScreen() }
            composable("idea/{id}") { backStackEntry ->
                val id = requireNotNull(backStackEntry.arguments?.getString("id"))
                IdeaDetailScreen(
                    id = id,
                    onBack = { nav.popBackStack() },
                    onEdit = { nav.navigate("edit/${Uri.encode(id)}") },
                    onOpen = { nav.navigate("idea/${Uri.encode(it)}") },
                    onDeleted = { nav.popBackStack() },
                )
            }
            composable("edit/{id}") { backStackEntry ->
                val id = requireNotNull(backStackEntry.arguments?.getString("id"))
                IdeaEditorScreen(id = id, onBack = { nav.popBackStack() })
            }
        }
    }
}
