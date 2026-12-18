# Changelog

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
