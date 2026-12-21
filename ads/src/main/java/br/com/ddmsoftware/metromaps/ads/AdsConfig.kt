package br.com.ddmsoftware.metromaps.ads

/**
 * Advertising settings for one build. The app module builds it from Gradle properties (see
 * docs/ADS.md); this module never holds real identifiers.
 *
 * @property bannerAdUnitId AdMob ad unit shown at the bottom of the screens.
 * @property testDeviceIds hashed device ids that always get test ads and, with
 *   [debugGeographyEea], the consent form. Empty in release builds.
 * @property debugGeographyEea treats the device as if it were in the EEA, to test the
 *   consent form from anywhere. Always false in release builds.
 */
data class AdsConfig(
    val bannerAdUnitId: String,
    val testDeviceIds: List<String> = emptyList(),
    val debugGeographyEea: Boolean = false,
) {
    companion object {
        /** Google's sample app id; serves test ads only. */
        const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"

        /** Google's sample adaptive banner unit; serves test ads only. */
        const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    }
}
