# Brim

An offline water reminder for Android. Log a glass in one tap, get reminders that fit your day, and see how you're doing. No account, no ads, no internet access.

- Minimum Android 12 (API 31), targets API 37.
- Kotlin, Jetpack Compose with Brim's own design system, Room, DataStore, Hilt, Navigation 3.
- One `:app` module, plus `:baselineprofile` for the baseline profile and macrobenchmarks.

## Build and run

Use Android Studio, or from a terminal (Git Bash on Windows needs `JAVA_HOME` set to Android Studio's `jbr`):

```sh
./gradlew :app:installDebug          # debug build, with the Design Lab under Settings → About
./gradlew :app:assembleRelease       # minified release APK
./gradlew :app:bundleRelease         # AAB for Google Play
```

Release builds sign with your upload key when a `keystore.properties` file sits in the project root (it's gitignored), and with the debug key otherwise:

```properties
storeFile=path/to/upload.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

## Checks

```sh
./gradlew spotlessApply              # formatting (ktlint)
./gradlew :app:testDebugUnitTest     # unit, Robolectric, screenshot and accessibility tests
./gradlew :app:lintDebug             # lint, warnings fail the build
./gradlew :app:recordRoborazziDebug --tests "com.vipuljha.brim.screenshots.*"   # refresh docs/design
```

With a device or emulator connected:

```sh
./gradlew :app:generateBaselineProfile
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
```

## Docs

- [`docs/PLAN.md`](docs/PLAN.md): architecture, decisions (D-01 to D-41) and the build phases.
- [`docs/DESIGN.md`](docs/DESIGN.md): design tokens, components, motion, haptics, copy and screens.
- [`docs/design/`](docs/design/): screenshots of every screen, light, dark, tablet and 200% font.
- [`docs/REMINDER_TESTING.md`](docs/REMINDER_TESTING.md): checking reminders on a device with adb.
- [`docs/PERFORMANCE.md`](docs/PERFORMANCE.md): benchmark results and release checks.
- [`docs/PRIVACY_POLICY.md`](docs/PRIVACY_POLICY.md): privacy policy draft for the Play listing.
