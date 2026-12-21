import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// AdMob identifiers never live in the repository (docs/ADS.md). Each value is read from a
// Gradle property (-P, ~/.gradle/gradle.properties or ORG_GRADLE_PROJECT_*) or, failing
// that, from the git-ignored local.properties.
val localProperties = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText.map { text -> Properties().apply { load(text.reader()) } }
fun adsProperty(name: String): String? =
    (providers.gradleProperty(name).orNull ?: localProperties.orNull?.getProperty(name))
        ?.trim()?.takeIf { it.isNotEmpty() }

// Google's sample identifiers: they only ever serve test ads.
val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerAdUnitId = "ca-app-pub-3940256099942544/9214589741"
val releaseAdMobAppId = adsProperty("wmm.admob.appId")
val releaseBannerAdUnitId = adsProperty("wmm.admob.bannerAdUnitId")
val adMobIdsProblem: String? = when {
    releaseAdMobAppId == null || releaseBannerAdUnitId == null ->
        "wmm.admob.appId and wmm.admob.bannerAdUnitId are not set"
    !Regex("""ca-app-pub-\d+~\d+""").matches(releaseAdMobAppId) ->
        "wmm.admob.appId must look like ca-app-pub-0000000000000000~0000000000"
    !Regex("""ca-app-pub-\d+/\d+""").matches(releaseBannerAdUnitId) ->
        "wmm.admob.bannerAdUnitId must look like ca-app-pub-0000000000000000/0000000000"
    releaseAdMobAppId == testAdMobAppId || releaseBannerAdUnitId == testBannerAdUnitId ->
        "the release AdMob ids are Google's test ids"
    else -> null
}
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "br.com.ddmsoftware.metromaps"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        // Kept from the published app so the new version installs as an update.
        applicationId = "br.com.ddmsoftware.metromaps"
        minSdk = 24
        targetSdk = 36
        versionCode = 10
        versionName = "2.0.0-dev"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Display name comes from gradle.properties (wmm.appName) so it can change before
        // publishing without touching code or translations.
        resValue("string", "app_name", providers.gradleProperty("wmm.appName").get())
    }

    androidResources {
        generateLocaleConfig = false
    }

    buildTypes {
        debug {
            // Debug builds always use test ads: clicking real ads in development breaks
            // AdMob policy.
            manifestPlaceholders["admobAppId"] = testAdMobAppId
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", quoted(testBannerAdUnitId))
            buildConfigField("String", "ADMOB_TEST_DEVICE_IDS", quoted(adsProperty("wmm.admob.testDeviceIds") ?: ""))
            buildConfigField("boolean", "UMP_DEBUG_GEOGRAPHY_EEA", (adsProperty("wmm.ump.debugGeographyEea") == "true").toString())
        }
        release {
            // Without real ids a release still builds (with test ads) for local checks;
            // bundleRelease, the build that goes to Google Play, refuses (see below).
            val ready = adMobIdsProblem == null
            manifestPlaceholders["admobAppId"] = if (ready) releaseAdMobAppId!! else testAdMobAppId
            buildConfigField("String", "ADMOB_BANNER_AD_UNIT_ID", quoted(if (ready) releaseBannerAdUnitId!! else testBannerAdUnitId))
            buildConfigField("String", "ADMOB_TEST_DEVICE_IDS", quoted(""))
            buildConfigField("boolean", "UMP_DEBUG_GEOGRAPHY_EEA", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":feature:home"))
    implementation(project(":feature:explore"))
    implementation(project(":feature:favorites"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:city"))
    implementation(project(":feature:viewer"))
    implementation(project(":data"))
    implementation(project(":ads"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.compose.material3.adaptive.navigation.suite)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso)
    debugImplementation(libs.compose.ui.test.manifest)
    debugImplementation(libs.compose.ui.tooling)
}

// The Play bundle must carry real AdMob ids; a local release APK may use test ads.
val checkAdMobIds by tasks.registering {
    val problem = adMobIdsProblem
    doLast {
        if (problem != null) throw GradleException("Cannot build the release bundle: $problem. See docs/ADS.md.")
    }
}
tasks.matching { it.name == "bundleRelease" }.configureEach { dependsOn(checkAdMobIds) }
if (adMobIdsProblem != null) logger.info("AdMob: $adMobIdsProblem; release builds use test ads.")
