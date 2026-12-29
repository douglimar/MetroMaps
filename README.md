# World Metro Maps

Android app with metro maps of cities around the world. Every core feature (maps, search,
favorites, navigation) works offline from the first launch: all maps and data ship inside
the app. Ads are the only feature that uses the network.

"World Metro Maps" is a working name. Change it in `gradle.properties` (`wmm.appName`).

> Status: rewrite in progress (delivery E3 of 8). The previous Java app (v1.4, 2018) was
> removed in E1; its history stays in git. None of its 92 map images had a verifiable
> license, so the catalog is rebuilt from OpenStreetMap data (E3) and, later, openly
> licensed schematic maps (E5). Not ready for publication.

Map data © OpenStreetMap contributors, available under the
[Open Database License](dhttps://opendatacommons.org/licenses/odbl/1-0/). See
[docs/DATA_SOURCES_AND_LICENSES.md](docs/DATA_SOURCES_AND_LICENSES.md) and
[docs/OFFLINE_MAPS.md](docs/OFFLINE_MAPS.md).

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
| `:feature:settings` | Language, data sources, privacy options, about, offline information |
| `:feature:city` | City details and line details |
| `:feature:viewer` | Map viewer screen |
| `:domain` | Models, repository interfaces, search text rules (pure Kotlin) |
| `:catalog` | Reads and verifies the bundled assets (manifest, SHA-256) |
| `:database` | Room: catalog tables, FTS4 search index, favorites, recents |
| `:data` | Repository implementations, import, legacy favorites migration, Hilt module |
| `:maps` | Geographic map composable (Canvas, zoom, pan, station tap) |
| `:ads` | AdMob banner and consent (User Messaging Platform); the only network use |

Data tooling lives in `tools/osm_pipeline/` and `data/` (city list, countries, licence
registry). Advertising and consent are described in [docs/ADS.md](docs/ADS.md). See
`docs/CHANGELOG.md`.

## Languages

English (default resources), Brazilian Portuguese, Spanish, French, German, Italian,
Japanese and Simplified Chinese. The app follows the device language and can be changed in
Settings (per-app language, Android 13+ system settings as well).

## Configuration that never goes in the repository

`local.properties`, keystores, signing passwords and `google-services.json` are ignored by
git. Release AdMob identifiers are Gradle properties set outside the repository (see
[docs/ADS.md](docs/ADS.md)); release signing is configured outside the code in a later
delivery.
