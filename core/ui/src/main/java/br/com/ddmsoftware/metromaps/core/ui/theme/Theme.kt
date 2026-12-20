package br.com.ddmsoftware.metromaps.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = LineBlue,
    onPrimary = Color.White,
    primaryContainer = LineBlueContainer,
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = SignalTeal,
    onSecondary = Color.White,
    secondaryContainer = SignalTealContainer,
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = PlatformAmber,
    onTertiary = Color.White,
    tertiaryContainer = PlatformAmberContainer,
    onTertiaryContainer = Color(0xFF2C1600),
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
)

private val DarkColors = darkColorScheme(
    primary = LineBlueLight,
    onPrimary = Color(0xFF003063),
    primaryContainer = LineBlueContainerDark,
    onPrimaryContainer = LineBlueContainer,
    secondary = SignalTealLight,
    onSecondary = Color(0xFF003731),
    secondaryContainer = SignalTealContainerDark,
    onSecondaryContainer = SignalTealContainer,
    tertiary = PlatformAmberLight,
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = PlatformAmberContainerDark,
    onTertiaryContainer = PlatformAmberContainer,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
)

/**
 * App theme. Uses the fixed brand palette rather than dynamic colour so the identity is
 * the same on every device.
 */
@Composable
fun WorldMetroMapsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = WorldMetroMapsTypography,
        content = content,
    )
}
