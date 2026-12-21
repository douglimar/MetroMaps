package br.com.ddmsoftware.metromaps.ads

/**
 * @property canRequestAds the person's consent (or its absence where none is needed)
 *   allows requesting ads.
 * @property sdkInitialized the Mobile Ads SDK finished starting.
 * @property privacyOptionsRequired the app must offer a way to change the consent choice
 *   (Settings shows a "Privacy options" entry).
 */
data class AdsState(
    val canRequestAds: Boolean = false,
    val sdkInitialized: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
) {
    /** Banners load only once consent allows it and the SDK is running. */
    val canShowAds: Boolean get() = canRequestAds && sdkInitialized
}
