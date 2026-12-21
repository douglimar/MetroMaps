package br.com.ddmsoftware.metromaps

import br.com.ddmsoftware.metromaps.ads.AdsConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Builds [AdsConfig] from the values Gradle wrote into BuildConfig (docs/ADS.md). */
@Module
@InstallIn(SingletonComponent::class)
object AdsModule {
    @Provides
    fun adsConfig(): AdsConfig = AdsConfig(
        bannerAdUnitId = BuildConfig.ADMOB_BANNER_AD_UNIT_ID,
        testDeviceIds = BuildConfig.ADMOB_TEST_DEVICE_IDS.split(',').map(String::trim).filter(String::isNotEmpty),
        debugGeographyEea = BuildConfig.UMP_DEBUG_GEOGRAPHY_EEA,
    )
}
