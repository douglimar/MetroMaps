package br.com.ddmsoftware.metromaps.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.ddmsoftware.metromaps.core.ui.R

/** The four sections reachable from the bottom bar (or the rail on tablets). */
enum class TopLevelDestination(
    val route: String,
    @StringRes val label: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("explore", R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    FAVORITES("favorites", R.string.nav_favorites, Icons.Filled.Star, Icons.Outlined.StarOutline),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}
