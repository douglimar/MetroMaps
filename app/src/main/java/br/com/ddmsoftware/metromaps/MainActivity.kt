package br.com.ddmsoftware.metromaps

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.ddmsoftware.metromaps.ads.AdBanner
import br.com.ddmsoftware.metromaps.ads.AdsConfig
import br.com.ddmsoftware.metromaps.ads.AdsManager
import br.com.ddmsoftware.metromaps.core.ui.theme.WorldMetroMapsTheme
import br.com.ddmsoftware.metromaps.navigation.WorldMetroMapsApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single activity. Extends AppCompatActivity so the per-app language chosen in Settings
 * is applied on Android versions before 13 as well.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var adsManager: AdsManager
    @Inject lateinit var adsConfig: AdsConfig

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val adsState by adsManager.state.collectAsStateWithLifecycle()
            WorldMetroMapsTheme {
                WorldMetroMapsApp(
                    versionName = BuildConfig.VERSION_NAME,
                    bannerAd = if (adsState.canShowAds) {
                        { AdBanner(adUnitId = adsConfig.bannerAdUnitId) }
                    } else {
                        null
                    },
                    onPrivacyOptions = if (adsState.privacyOptionsRequired) {
                        { adsManager.showPrivacyOptionsForm(this) }
                    } else {
                        null
                    },
                )
            }
        }
        // Never blocks the UI; the consent form, when required, appears over the app.
        adsManager.gatherConsent(this)
    }
}
