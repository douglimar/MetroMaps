# Changelog

## 2.0.0-dev: delivery E6, advertising (unreleased)

- New `:ads` module: Google Mobile Ads 25.6.0 and User Messaging Platform 4.0.0.
- Consent gathered with UMP on every start; the Mobile Ads SDK starts, off the main
  thread, only when consent allows it. "Privacy options" in Settings where the region
  requires it.
- Anchored adaptive banner under every screen except the map viewer; it takes no space
  until an ad loads, so the app looks unchanged offline.
- `INTERNET` permission, used only by ads. AdMob app id in the manifest from the build
  type; debug builds always use Google's test ids, and `bundleRelease` refuses to build
  without real ones (set outside the repository).
- Docs: `ADS.md`.

## 2.0.0-dev: delivery E3, maps and data (unreleased)

- Offline catalog of metro systems built from OpenStreetMap (ODbL 1.0) by
  `tools/osm_pipeline/build_catalog.py`; bundled under `assets/metro_maps/` with a
  manifest holding each file's size and SHA-256.
- Start-up check of every bundled file. A damaged city is rejected and reported; the rest
  of the catalog loads.
- Room database (catalog, favorites, recents) with an FTS4 search index; accent-insensitive
  search over cities, lines and stations, with substring search for CJK and Thai.
- Geographic map viewer drawn with Compose Canvas: pinch and double-tap zoom, pan, line
  filter, station search, station card, fit to screen, full screen and OSM attribution.
- New screens: city details (lines, sources, share), line details (stations, branches),
  map viewer. Home, Explore and Favorites now show the real catalog.
- Favorites from v1.x are migrated by city name on first start.
- New modules: `:domain`, `:database`, `:catalog`, `:data`, `:maps`, `:feature:city`,
  `:feature:viewer`.
- Docs: `DATA_SOURCES_AND_LICENSES.md`, `OFFLINE_MAPS.md`, `data/sources_registry.json`.
- Tests: domain, catalog integrity, map projection, repository (Robolectric, against the
  real bundled assets).

## 2.0.0-dev: delivery E1, project base (unreleased)

- Rewrote the project in Kotlin with Jetpack Compose and Material 3; Gradle 9.9 with
  Kotlin DSL, version catalog, AGP 9.5.
- compileSdk 37.1, targetSdk 36, minSdk 24. Package name kept as
  `br.com.ddmsoftware.metromaps` so the new version installs as an update.
- Multi-module layout: `:app`, `:core:ui`, `:feature:home`, `:feature:explore`,
  `:feature:favorites`, `:feature:settings`.
- Adaptive navigation: bottom bar on phones, navigation rail on tablets and in landscape.
- Light and dark theme with an original palette; provisional adaptive and monochrome icon;
  Android 12+ splash screen.
- UI strings in 8 languages and a language picker in Settings.
- Removed: all Java code, the 92 unlicensed map images, Firebase Analytics,
  `google-services.json` files, storage and wake-lock permissions, AdMob template
  activity, committed IDE and local files.
- Unit tests for navigation destinations and language selection; an instrumented
  navigation test.
