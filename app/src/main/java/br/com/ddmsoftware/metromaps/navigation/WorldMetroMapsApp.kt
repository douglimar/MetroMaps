package br.com.ddmsoftware.metromaps.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.ddmsoftware.metromaps.feature.explore.ExploreScreen
import br.com.ddmsoftware.metromaps.feature.favorites.FavoritesScreen
import br.com.ddmsoftware.metromaps.feature.home.HomeScreen
import br.com.ddmsoftware.metromaps.feature.settings.SettingsScreen

/**
 * App shell. NavigationSuiteScaffold shows a bottom bar on phones and a navigation rail on
 * tablets and in landscape, from the same destinations.
 */
@Composable
fun WorldMetroMapsApp(
    versionName: String,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentRoute == destination.route
                item(
                    selected = selected,
                    onClick = { navController.navigateToTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.label)) },
                )
            }
        },
    ) {
        Scaffold { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.HOME.route,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(TopLevelDestination.HOME.route) { HomeScreen() }
                composable(TopLevelDestination.EXPLORE.route) { ExploreScreen() }
                composable(TopLevelDestination.FAVORITES.route) { FavoritesScreen() }
                composable(TopLevelDestination.SETTINGS.route) { SettingsScreen(versionName = versionName) }
            }
        }
    }
}

/** Switches section keeping one copy of each on the back stack and restoring its state. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
