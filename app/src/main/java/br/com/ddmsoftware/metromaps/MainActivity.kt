package br.com.ddmsoftware.metromaps

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import br.com.ddmsoftware.metromaps.core.ui.theme.WorldMetroMapsTheme
import br.com.ddmsoftware.metromaps.navigation.WorldMetroMapsApp
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. Extends AppCompatActivity so the per-app language chosen in Settings
 * is applied on Android versions before 13 as well.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorldMetroMapsTheme {
                WorldMetroMapsApp(versionName = BuildConfig.VERSION_NAME)
            }
        }
    }
}
