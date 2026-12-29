# Changelog

## 2.0.0-dev: new logo (unreleased)

- New original logo: a metro train arriving on three map lines, with interchange stations
  as headlights. Replaces the provisional launcher icon (adaptive, monochrome and legacy
  PNG) and the splash screen mark, which now sits on a blue disc in light and dark theme.
- Logo sources in `docs/brand/`: SVG, 1024 px PNG and the 512 px Play Store icon.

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
