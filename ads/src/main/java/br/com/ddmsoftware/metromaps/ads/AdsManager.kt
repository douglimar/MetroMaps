package br.com.ddmsoftware.metromaps.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Gathers ad consent with Google's User Messaging Platform (GDPR, US state privacy laws)
 * and starts the Mobile Ads SDK only once consent allows it. Nothing here blocks the app:
 * maps, search, favorites and navigation never wait for it, and without a network the
 * app simply shows no ads.
 */
@Singleton
class AdsManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val config: AdsConfig,
) {
    private val consentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val consentRequested = AtomicBoolean(false)
    private val sdkStarted = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(AdsState())
    val state: StateFlow<AdsState> = _state.asStateFlow()

    /**
     * Updates the consent information and shows the consent form when it is required.
     * Call from the activity's onCreate; runs once per process, so a rotation does not
     * ask again.
     */
    fun gatherConsent(activity: Activity) {
        if (!consentRequested.compareAndSet(false, true)) {
            refresh()
            return
        }
        consentInformation.requestConsentInfoUpdate(
            activity,
            consentRequestParameters(activity),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    error?.let { log("Consent form", it) }
                    refresh()
                }
            },
            { error ->
                // Usually no network. The consent stored last time still applies.
                log("Consent update", error)
                refresh()
            },
        )
        // Consent given in an earlier session lets ads start while the update runs.
        refresh()
    }

    /** Opens the form where the person can change their consent choice. */
    fun showPrivacyOptionsForm(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            error?.let { log("Privacy options form", it) }
            refresh()
        }
    }

    private fun refresh() {
        val canRequestAds = consentInformation.canRequestAds()
        _state.update {
            it.copy(
                canRequestAds = canRequestAds,
                privacyOptionsRequired = consentInformation.privacyOptionsRequirementStatus ==
                    PrivacyOptionsRequirementStatus.REQUIRED,
            )
        }
        if (canRequestAds) startSdk()
    }

    private fun startSdk() {
        if (!sdkStarted.compareAndSet(false, true)) return
        // Google recommends starting the SDK off the main thread.
        scope.launch {
            if (config.testDeviceIds.isNotEmpty()) {
                MobileAds.setRequestConfiguration(
                    RequestConfiguration.Builder().setTestDeviceIds(config.testDeviceIds).build(),
                )
            }
            MobileAds.initialize(context) { _state.update { it.copy(sdkInitialized = true) } }
        }
    }

    private fun consentRequestParameters(activity: Activity): ConsentRequestParameters {
        val builder = ConsentRequestParameters.Builder()
        if (config.debugGeographyEea || config.testDeviceIds.isNotEmpty()) {
            val debug = ConsentDebugSettings.Builder(activity)
            if (config.debugGeographyEea) {
                debug.setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
            }
            config.testDeviceIds.forEach(debug::addTestDeviceHashedId)
            builder.setConsentDebugSettings(debug.build())
        }
        return builder.build()
    }

    private fun log(what: String, error: FormError) {
        Log.w(TAG, "$what failed (${error.errorCode}): ${error.message}")
    }

    private companion object {
        const val TAG = "AdsManager"
    }
}
