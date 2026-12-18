# World Metro Maps

Android app with metro maps of cities around the world. Every core feature (maps, search,
favorites, navigation) works offline from the first launch: all maps and data ship inside
the app. Ads are the only feature that uses the network.

"World Metro Maps" is a working name. Change it in `gradle.properties` (`wmm.appName`).

> Status: rewrite in progress (delivery E1 of 8). The previous Java app (v1.4, 2018) was
> removed in E1; its history stays in git. None of its 92 map images had a verifiable
> license, so the catalog is rebuilt from openly licensed sources in deliveries E3 and E5.

## Requirements

- Android Studio with JDK 17 or newer (the project is built with JDK 21)
- Android SDK Platform 37.1 (compile) and 36 (target)

## Build and run

```bash
./gradlew assembleDebug          # debug APK
./gradlew installDebug           # install on a connected device or emulator
./gradlew testDebugUnitTest      # unit tests
./gradlew connectedDebugAndroidTest  # instrumented tests (device or emulator)
./gradlew lintDebug              # lint
```

Or open the folder in Android Studio and run the `app` configuration.

## Project layout

| Module | Purpose |
|---|---|
| `:app` | Single activity, navigation shell, splash screen, Hilt entry point |
| `:core:ui` | Theme (Material 3, light and dark), shared components, UI strings in 8 languages |
| `:feature:home` | Home: search and city list |
| `:feature:explore` | Explore by continent and country |
| `:feature:favorites` | Favorite cities |
| `:feature:settings` | Language, about, offline information |

Modules for the domain, Room database, local catalog, map viewer, advertising and privacy
are added in the deliveries that need them. See `docs/CHANGELOG.md`.

## Languages

English (default resources), Brazilian Portuguese, Spanish, French, German, Italian,
Japanese and Simplified Chinese. The app follows the device language and can be changed in
Settings (per-app language, Android 13+ system settings as well).

## Configuration that never goes in the repository

`local.properties`, keystores, signing passwords and `google-services.json` are ignored by
git. Release signing and AdMob identifiers are configured outside the code in later
deliveries.
