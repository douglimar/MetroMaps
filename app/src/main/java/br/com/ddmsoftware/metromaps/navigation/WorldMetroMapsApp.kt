package br.com.ddmsoftware.metromaps.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import android.net.Uri
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.ddmsoftware.metromaps.feature.city.CityScreen
import br.com.ddmsoftware.metromaps.feature.city.LineScreen
import br.com.ddmsoftware.metromaps.feature.explore.ExploreScreen
import br.com.ddmsoftware.metromaps.feature.home.CatalogActions
import br.com.ddmsoftware.metromaps.feature.viewer.ViewerScreen
import br.com.ddmsoftware.metromaps.feature.favorites.FavoritesScreen
import br.com.ddmsoftware.metromaps.feature.home.HomeScreen
import br.com.ddmsoftware.metromaps.feature.settings.SettingsScreen

/**
 * App shell. NavigationSuiteScaffold shows a bottom bar on phones and a navigation rail on
 * tablets and in landscape, from the same destinations.
 *
 * @param bannerAd ad banner shown under every screen except the map viewer; null when ads
 *   cannot be shown (no consent yet, or the SDK has not started).
 * @param onPrivacyOptions opens the ad consent form; null when the person's region needs
 *   no such option, which hides the entry in Settings.
 */
@Composable
fun WorldMetroMapsApp(
    versionName: String,
    navController: NavHostController = rememberNavController(),
    bannerAd: (@Composable () -> Unit)? = null,
    onPrivacyOptions: (() -> Unit)? = null,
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
            Column(Modifier.padding(innerPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = TopLevelDestination.HOME.route,
                    modifier = Modifier.weight(1f),
                ) {
                    val openCity: (String) -> Unit = { navController.navigate(Routes.city(it)) }
                    composable(TopLevelDestination.HOME.route) {
                        HomeScreen(
                            CatalogActions(
                                openCity = openCity,
                                openLine = { navController.navigate(Routes.line(it)) },
                                openStation = { cityId, stationId -> navController.navigate(Routes.map(cityId, stationId = stationId)) },
                            ),
                        )
                    }
                    composable(TopLevelDestination.EXPLORE.route) { ExploreScreen(onCityClick = openCity) }
                    composable(TopLevelDestination.FAVORITES.route) { FavoritesScreen(onCityClick = openCity) }
                    composable(TopLevelDestination.SETTINGS.route) { SettingsScreen(versionName = versionName, onPrivacyOptions = onPrivacyOptions) }
                    composable(Routes.CITY, arguments = listOf(navArgument("cityId") { type = NavType.StringType })) {
                        CityScreen(
                            onBack = navController::navigateUp,
                            onOpenMap = { navController.navigate(Routes.map(it)) },
                            onOpenLine = { navController.navigate(Routes.line(it)) },
                        )
                    }
                    composable(Routes.LINE, arguments = listOf(navArgument("lineId") { type = NavType.StringType })) {
                        LineScreen(
                            onBack = navController::navigateUp,
                            onOpenOnMap = { cityId, lineId, stationId -> navController.navigate(Routes.map(cityId, lineId, stationId)) },
                        )
                    }
                    composable(
                        Routes.MAP,
                        arguments = listOf(
                            navArgument("cityId") { type = NavType.StringType },
                            navArgument("lineId") { type = NavType.StringType; nullable = true; defaultValue = null },
                            navArgument("stationId") { type = NavType.StringType; nullable = true; defaultValue = null },
                        ),
                    ) {
                        ViewerScreen(
                            onBack = navController::navigateUp,
                            onOpenLine = { navController.navigate(Routes.line(it)) },
                        )
                    }
                }
                // The map viewer keeps the whole screen: an ad next to pan and zoom gestures
                // invites accidental clicks.
                if (bannerAd != null && backStackEntry?.destination?.route != Routes.MAP) bannerAd()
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

/** Detail routes. Ids are URL-encoded because line ids can contain any character. */
internal object Routes {
    const val CITY = "city/{cityId}"
    const val LINE = "line/{lineId}"
    const val MAP = "map/{cityId}?lineId={lineId}&stationId={stationId}"

    fun city(id: String) = "city/${Uri.encode(id)}"
    fun line(id: String) = "line/${Uri.encode(id)}"
    fun map(cityId: String, lineId: String? = null, stationId: String? = null) = buildString {
        append("map/").append(Uri.encode(cityId))
        val query = listOfNotNull(
            lineId?.let { "lineId=${Uri.encode(it)}" },
            stationId?.let { "stationId=${Uri.encode(it)}" },
        )
        if (query.isNotEmpty()) append('?').append(query.joinToString("&"))
    }
}
