# Advertising (AdMob)

Ads are the only feature that uses the network. Maps, search, favorites and navigation
never wait for them; offline, or when no ad is served, the banner takes no space.

## What the app shows

- One anchored adaptive banner at the bottom of every screen except the map viewer. The
  viewer keeps the whole screen, so pan and zoom gestures never land on an ad.
- No interstitial, rewarded or app-open ads.

## Consent

`:ads` uses Google's User Messaging Platform (UMP). On every start `AdsManager`:

1. requests the consent information for the person's region;
2. shows the consent form when required (EEA, UK, Switzerland and the US states with
   privacy laws, as configured in AdMob);
3. starts the Mobile Ads SDK, off the main thread, only once `canRequestAds()` is true.

Consent stored in an earlier session lets ads start while the update runs. When the
region requires it, Settings shows **Privacy options**, which reopens the form.

The messages themselves (GDPR and US state regulations) are created in the AdMob console,
under **Privacy & messaging**. Without a published GDPR message the app shows no form and
AdMob serves limited ads in the EEA.

## Identifiers

Debug builds always use Google's test identifiers. Release identifiers never go in the
repository: set them as Gradle properties, in `~/.gradle/gradle.properties`, with `-P`,
as `ORG_GRADLE_PROJECT_<name>` environment variables, or in the git-ignored
`local.properties`:

```properties
wmm.admob.appId=ca-app-pub-0000000000000000~0000000000
wmm.admob.bannerAdUnitId=ca-app-pub-0000000000000000/0000000000
```

`bundleRelease` (the bundle uploaded to Google Play) fails when they are missing,
malformed or equal to the test identifiers. `assembleRelease` still builds, with test ads,
for local checks.

## Testing the consent form

From outside the EEA, in debug builds only:

```properties
# Hashed id printed in Logcat by the UMP SDK ("Use new ConsentDebugSettings.Builder()
# .addTestDeviceHashedId(...)") and by the Mobile Ads SDK.
wmm.admob.testDeviceIds=33BE2250B43518CCDA7DE426D04EE231
wmm.ump.debugGeographyEea=true
```

Emulators are test devices already. To see the form again, clear the app's data.

## Before publishing

- Create the app and the banner ad unit in AdMob and set the release identifiers above.
- Publish the GDPR and US state messages in **Privacy & messaging**.
- Publish `app-ads.txt` on the developer website listed in Google Play.
- Play Console: declare **Contains ads**, and in **Data safety** the data the Mobile Ads
  SDK collects (device and advertising ids, approximate location from the IP address,
  app interactions and diagnostics) for advertising and analytics.
- The privacy policy must describe AdMob, consent and the advertising id.
