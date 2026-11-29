# Brim: Implementation Plan

Status: **approved 2026-11-28 (gate 0)**. Approved as written, plus the two amendments in items 5 and 6 below.

**Inputs.** `docs/BUILD_BRIEF.md`, plus later instructions from you that override the brief where they conflict:
1. **The app will be published on Google Play.** Where the brief assumed a sideloaded app, Play policy wins.
2. **minSdk 31.** The brief said 26.
3. **Single module.** The brief listed 15 modules plus `build-logic`.
4. **Test-driven development** throughout (§5.6).
5. **Device testing uses only the existing Pixel 10 Pro XL emulator** (API 37.1). No other system images will be downloaded. This replaces the brief's API 33/34/35/36 matrix (§11).
6. **No Play Store listing or Play Console paperwork for now.** The code stays Play-compliant, but `docs/PLAY_RELEASE.md` and store-listing work are dropped until you ask for them.

**How versions and APIs were checked** (brief §0.5):
- Every version below is the latest stable on Google Maven or Maven Central as of 2026-11-28.
- APIs were checked by **compiling** them in a throwaway project (marked ✅) or by **reading the published sources jar** of the pinned version (marked 📖).
- Anything not yet exercised is marked ⚪ and listed in §8.
- Platform and Play claims come from developer.android.com, AOSP `android17-release` source and Play Help Center pages.

---

## 1. What exists today

| Item | Found | Plan |
|---|---|---|
| Package / `applicationId` | `com.vipuljha.brim` | Keep both. |
| AGP | 9.5.3 (built-in Kotlin, new `optimization {}` R8 DSL, `src/main/keepRules/`) | Keep (latest stable). |
| Gradle | 9.6.0 | 9.9.3 ✅ |
| Kotlin | compose plugin 2.2.10 (AGP's bundled default) | 2.4.21 ✅ |
| SDK | `compileSdk release(37)`, target 37, min 31 | **compileSdk 37.2** ✅ (D-02), target 37, **min 31** |
| Java/Kotlin target | 11 | 17 ✅ |
| Compose BOM | 2026.02.01 | 2026.11.01 ✅ |
| This PC | Android Studio 2026.2.2, JBR 25, SDK platforms 37.0 + 37.2, one AVD (Pixel 10 Pro XL, API 37.1, 16 KB pages). No `cmdline-tools`, no API 33–36 images. | See D-28. |
| Git | single `master` branch, no remote | See D-21. |

---

## 2. Decisions and deviations

"Brief" means `BUILD_BRIEF.md`. **Bold** rows change something the brief asked for.

| # | Topic | Decision | Why |
|---|---|---|---|
| **D-01** | **minSdk** | **31** | Your call. It reaches ~78% of active devices (Android Studio distribution data, 2026-10). Version checks remain only for API 33 (notification permission, AGSL, predictive back, `VibrationAttributes`), 34 (FSI check), 36 (ProgressStyle) and 37 (time-zone-offset broadcast). |
| D-02 | compileSdk | `compileSdk { version = release(37) { minorApiLevel = 2 } }` | Compose 1.13.0 (BOM 2026.11.01) AAR metadata requires compileSdk 37.1 or later. The build fails on 37.0 (`checkDebugUnitTestAarMetadata`). 37.2 is stable and already installed. targetSdk stays 37. |
| D-03 | Toolchain | Gradle 9.9.3. Kotlin 2.4.21 via the root `plugins { … apply false }` block, which overrides AGP's bundled KGP 2.2.10. JVM target 17. Builds run on Android Studio's JBR 25. | All verified in the throwaway build. Robolectric needs JDK 21+ for SDK 36+ targets, and JBR 25 covers that. |
| **D-04** | **Modules** | **`:app` only, plus a test-only `:baselineprofile`. No `build-logic`.** | Your call. Macrobenchmark and baseline-profile generation can only run from a separate `com.android.test` module, so that one stays. Convention plugins only pay off across modules. |
| D-05 | Database | **Room 3.0.3** (`androidx.room3`) with the framework `AndroidSQLiteDriver` | Google's Room guide now defaults to Room 3; 2.8.x is bug-fix only. The project is already KSP + coroutines + Flow, so the removed APIs cost nothing. The framework driver adds no native code (no 16 KB-page or size cost), and API 31 ships SQLite 3.32, which includes window functions. Constraint: use only *constant* `@ColumnInfo(defaultValue)`s, because of an open 3.0.3 bug that's fixed in 3.1.0-alpha. |
| D-06 | Screenshot tool | **Roborazzi 1.79.0 + Robolectric 4.18.1** (native graphics) | Google's standalone screenshot plugin is officially unmaintained. Its replacement in AGP 9.5 test suites is experimental and can't write to `docs/design/`. Roborazzi can, supports font scale, night mode and phone/foldable/tablet qualifiers, gives clock control for deterministic animation frames, and runs on Windows. It rendered a Material 3 1.5 screen at 2× font in dark mode on this PC ✅. AGSL rendering still needs a smoke test (§8). |
| D-07 | Test fixtures | A `testing` package in `src/test` (fake `Clock`, fake repositories, `MainDispatcherRule`, builders) | Replaces the brief's `:core:testing` module. |
| D-08 | Layer rules | A plain JVM architecture test that scans imports (§3) | Replaces the module boundaries the brief relied on. |
| D-09 | Platform seams | `domain` declares interfaces (`ReminderScheduler`, `ReminderAlerter`, `ReliabilityStatusProvider`, repositories). `data` and `reminders` implement them. | Makes every use case and ViewModel testable with fakes, which is the backbone of TDD. |
| D-10 | Charts | Hand-built on Compose Canvas | No chart library: full control of draw-in, scrub, theming and reduced motion, and no dependency to keep current. |
| D-11 | Icons | Material Symbols (Rounded) vector drawables in `res/drawable`. No `material-icons-extended`. | Google calls the icon library "no longer maintained or recommended" and notes it slows builds. |
| D-12 | Font | Roboto Flex variable TTF, SIL OFL 1.1 (1.79 MB), in `res/font`, with the license shown in-app | Brief §5.1. `FontVariation` weight and width rendering was verified ✅. |
| D-13 | Backup | Cloud Auto Backup off; device-to-device transfer on; the SAF JSON export is the user's backup | Fits "fully offline" and keeps the Data safety answer simple ("no data collected"). |
| **D-14** | **Battery exemption** | **Don't declare `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.** Onboarding and Reliability show the status (`isIgnoringBatteryOptimizations`, `isBackgroundRestricted`) and link to the app's battery page or `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`. | Play's Device and Network Abuse policy forbids it for apps outside the acceptable-use list, and reminder or hydration apps aren't on it. Exact alarms already fire in Doze, so the exemption isn't needed. Overrides brief §2.1 and §3.6. |
| **D-15** | **Full-screen and Alarm styles** | **Both kept, but opt-in.** Choosing either shows a one-line rationale and the system grant screen (`ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`). The default style is Heads-up. Nag escalation only steps into styles whose permission is granted. Without the grant they degrade to a sticky heads-up notification. | On Play installs, `USE_FULL_SCREEN_INTENT` is only auto-granted to calling and alarm-clock apps, so we need the Play Console declaration "doesn't qualify" plus user consent. Play's research suggested dropping the stand-alone Full-screen style as too "disruptive" for a nudge. I kept it because the brief requires it, and the explicit opt-in is what makes it defensible. **Your call:** keep it, or merge Full-screen into Alarm. |
| **D-16** | **Alarm playback** | **No foreground service.** The Alarm style is an insistent notification (`FLAG_INSISTENT`, `CATEGORY_ALARM`) on an alarm channel whose sound uses `USAGE_ALARM` audio attributes and a vibration pattern. The system plays and loops it at alarm volume until Drank, Later or the timeout. | Android 17 mutes background audio from apps without a visible activity or a qualifying service. A `mediaPlayback` service needs a Play Console declaration and review video, and `systemExempted` is a Play rejection risk. System-played alarm audio avoids all of that and also passes DND "alarms". Trade-offs: looping stops if the user opens the shade, and each sound choice needs a new channel. This replaces brief §3.5's app-side audio focus and `VibratorManager` with system-managed equivalents (platform beats brief). |
| D-17 | Doze test steps | The adb steps for Doze, reboot and swipe-from-recents go in the **Phase 3** summary | Brief §8 says Phase 2, but reminders don't exist until Phase 3. |
| D-18 | Back stack | One back stack. Selecting a tab resets it to `[Home]` or `[Home, Tab]`. A sealed `NavKey` hierarchy is restored with `rememberNavBackStack(SavedStateConfiguration, …)`. | Tabs are shallow. The sealed hierarchy avoids the reflection-based default serializer, whose R8 safety is unverified (Nav3 ships no keep rules). |
| D-19 | Benchmarks | Macrobenchmarks live in `:baselineprofile` | That module already has to exist. |
| D-20 | Release signing | Release signs with your upload key from a gitignored `keystore.properties` when present, otherwise with debug signing, so `assembleRelease` always installs locally. Publishing uses `bundleRelease` (AAB) and Play App Signing. | Play requires AABs for new apps. |
| D-21 | Git | Work on a `dev` branch. Commit at green points within each phase; the phase-end commit is the gate. You merge to `master`. | Keeps `master` as your approved line. |
| D-22 | ProgressStyle | Sticky styles use an **unpromoted** `NotificationCompat.ProgressStyle` showing today's intake on API 36+, and a standard progress bar below (core 1.19.1 does this fallback 📖) | Brief §3.7. Live Update *promotion* doesn't fit reminders under Android's criteria, so it isn't requested. |
| D-23 | Formatting | Spotless 8.12.0 + ktlint 1.8.0, with `.editorconfig` allowing PascalCase `@Composable` functions | Brief §7. Compose-specific lint rules are listed under later ideas. |
| D-24 | Planner rules | As defined in §5.4, including the snooze clamping rule | The brief asks me to define these. **Please confirm or amend.** |
| D-25 | Outcomes | `SKIPPED` means: swiping a non-sticky notification, swiping a sticky one after its re-post cap, or pausing or switching off reminders while one is open. **Back on the alert screen counts as Later** with the default snooze. | The brief lists the outcomes but doesn't define them. |
| D-26 | Reset-on-drink | Any logged intake restarts the countdown, including Drank from a reminder | The brief says "manually". Counting every drink matches the countdown-since-last-drink intent. |
| **D-27** | **Sticky re-post** | **A setting, off by default.** When on, the notification is re-posted silently about 2 s after a swipe, at most 3 times per reminder. | Android 14 made ongoing notifications dismissible on purpose, and repeated re-posting risks "interferes with device usability" under Play's Unwanted Software rules. Brief §3.3 asked for re-posting as a setting; the default and the cap are my additions. The switch sits in Reminders → How reminders appear and shows only for the sticky styles. Re-posts and re-peeks share one budget of 3 per reminder. |
| D-28 | Emulators | **Only the existing Pixel 10 Pro XL AVD (API 37.1, 16 KB pages)**, plus your real device. Behavior on API 31–36 is covered by version-guarded code and Robolectric tests at those SDK levels, not by emulators. | Your amendment; replaces brief §11's API 33–36 emulator matrix. |
| **D-29** | **Wakeup budget** | Interval of 15 min or more. Re-peek and nag spaced 15 min or more apart, at most 3 rounds per reminder. Alarm timeout ≤ 10 min (default 2). No manual wake locks. Receivers finish in seconds. Debug builds can go lower for testing. | Play's Android vitals flag more than 10 wakeups per hour per session. Excessive partial wake locks (2 h a day) can trigger store-listing warnings, enforced since 2026-03-01. Worst case with defaults is about 5 wakeups an hour. |
| D-30 | ViewModels in Nav3 | `androidx.hilt:hilt-lifecycle-viewmodel-compose` 1.4.0, using `hiltViewModel()` from `androidx.hilt.lifecycle.viewmodel.compose` | `hilt-navigation-compose` is deprecated and pulls in Navigation 2. |
| D-31 | DataStore | A hand-written kotlinx `Serializer<UserSettings>` with a `@Singleton` `DataStoreFactory.create(…)` at `filesDir/datastore/settings.json`, plus a corruption handler | DataStore 1.3.0 ships no kotlinx serializer 📖✅. |
| D-32 | M3 Expressive | Opt in to `ExperimentalMaterial3ExpressiveApi` only for `LoadingIndicator` and `MaterialShapes` / `toShape`, isolated in `designsystem`. Code against the jar's names. | Everything else used is stable in 1.5.0 ✅. The 1.5.0 release notes disagree with the jar in five places, e.g. there's no `SplitButton` (only `SplitButtonLayout`), and the real name is `LinearWavyProgressIndicator`. |
| D-33 | R8 | Keep `optimization { enable = true }` on `release`, and make sure the plugin-created `benchmarkRelease` is minified too. Verified by a `mapping.txt` check in Phase 7. | Full mode is AGP's default. The baseline-profile plugin copies only the legacy minify flags into its variants, so a release built with the new DSL could benchmark unminified. |
| D-34 | Privacy policy | Bundled in-app privacy screen, plus a URL you host for Play Console (draft text delivered in Phase 7) | Play requires both, even for apps that collect nothing. |
| **D-35** | **Visual style** | **No Material You look.** Brim gets its own design system on Compose foundation: custom tokens, buttons, tab bar, cards and chips. Material 3 stays only as invisible plumbing where useful (e.g. text selection), never as the visible style. Supersedes D-32 and brief §5.1's MaterialExpressiveTheme and Expressive components. | Your call (2026-11-29) after rejecting the three Material 3 directions as generic. |
| **D-36** | **Where design happens** | Visual design is done first as a Claude Design canvas. After you approve it, Compose reproduces it faithfully and Roborazzi screenshots in `docs/design/` record the result. Overrides brief §5.6's "design in Compose, not in a separate tool". | Your call (2026-11-29). |
| D-37 | Font | Inter (variable, OFL 1.1), subset to Latin, replaces Roboto Flex. Tokens, motion, haptics and copy are specified in `docs/DESIGN.md`. | The approved Glass design is set in Inter. It's variable (weight and optical size) and has tabular figures for animated numbers. |
| D-38 | Debug tools | The Design Lab joins through a Hilt multibinding (`Set<DebugPanel>`) bound only in the debug source set, so release builds contain none of it. The app-clock offset lives in a debug-only `debug_settings` store and reaches `DeviceClock` through an optional `ClockShift` binding; the alarm adapter converts back to system time. | Keeps debug code out of release without build flags in shared code. |
| D-39 | Alarm channel | The Alarm style's channel id includes a hash of its sound and vibration (`reminder_alarm_<hash>`). | A channel's sound can't change after creation, so a new choice needs a new channel. |
| D-40 | Answering reminders | `ReminderResponder` lives in `domain`, implemented by the reminders package. | The alert screen's ViewModel answers reminders without `feature` importing `reminders` (layer rule). |
| D-41 | Due check | Scheduling keeps the one-minute lead from §5.4; the alarm handler checks what's due without it. | With the lead in both places, a firing alarm moved its own reminder a minute out every time, so scheduled reminders never posted. Found in Phase 7 on the release build. |
| D-42 | Escalation ceiling | Nag escalation stops at full screen; it never switches a reminder to the ringing Alarm style. | An escalated alarm would ring insistently until the next nag with no timeout, and an alarm that rings should only come from choosing it. Supersedes the "→ alarm" step in §5.5. |

---

## 3. Project layout: one app module

```
app/src/main/java/com/vipuljha/brim/
  BrimApplication.kt, MainActivity.kt
  navigation/       sealed NavKeys, NavDisplay host, top-level destinations, transitions
  di/               Hilt modules (bindings, Clock, dispatchers)
  model/            pure Kotlin: entities as plain data, enums, Volume + unit conversion
  domain/           pure Kotlin: repository/platform interfaces, use cases,
                    ReminderPlanner (pure next-alarm computation), StatsCalculator
  data/             repository implementations, JSON export/import
    database/       Room 3 DB, entities, DAOs, aggregate queries, migrations
    datastore/      typed DataStore<UserSettings>
  reminders/        AlarmManager scheduler, receivers, channels, notification factory,
                    reliability status provider
  designsystem/     BrimTheme (custom, see DESIGN.md), tokens, Inter, components,
                    vessel (waves + AGSL + tilt), charts, icons
  ui/               MVI base, shared composables, formatters, permission helpers
  feature/
    onboarding/  home/  dashboard/  history/
    settings/       includes Reliability and Privacy screens
    alert/          AlertActivity + AlertScreen (separate Activity, own taskAffinity)
app/src/debug/java/com/vipuljha/brim/
  designlab/  debugtools/   debug clock + debug settings store
app/src/test/java/...       JVM tests (Robolectric where Android is needed)
  testing/                  fake Clock, fake repositories, MainDispatcherRule, builders
app/src/androidTest/java/...  instrumented tests (kept minimal)
app/schemas/                Room schemas (committed)
baselineprofile/            com.android.test: profile generator + macrobenchmarks
```

**Layer rules.** Gradle can't enforce the brief's dependency rule inside one module, so a plain JVM **architecture test** (no extra library) scans imports. It fails when:
- `model` or `domain` import `android.*` / `androidx.*`. They stay pure Kotlin, so they test fast on the JVM.
- Anything in `feature` imports `data` or `reminders`. Features only talk to `domain` interfaces.
- `designsystem` imports `feature`, `data`, `domain` or `reminders`.

**Build check.** A `verifyNoInternetPermission` task wired into `check` fails the build if the merged manifest of any variant contains `android.permission.INTERNET`. It's backed by `tools:node="remove"` in the manifest.

---

## 4. Dependencies (exact pins, in `gradle/libs.versions.toml`)

Status legend:
- ✅ compiled or ran in the throwaway build on this PC;
- 📖 signature confirmed in the pinned version's published sources jar;
- ⚪ pinned to the latest stable but not yet exercised (gets verified in Phase 0 or the phase that first uses it; see §8).

**Build**

| Item | Coordinates / id | Version | Status |
|---|---|---|---|
| Gradle wrapper | — | 9.9.3 | ✅ |
| Android Gradle Plugin | `com.android.application`, `com.android.test` | 9.5.3 | ✅ |
| Kotlin (KGP, Compose compiler, serialization plugins) | `org.jetbrains.kotlin.*` | 2.4.21 | ✅ |
| KSP | `com.google.devtools.ksp` | 2.3.14 | ✅ |
| Hilt plugin | `com.google.dagger.hilt.android` | 2.60.1 | ✅ |
| Room 3 plugin | `androidx.room3` | 3.0.3 | ✅ |
| Roborazzi plugin | `io.github.takahirom.roborazzi` | 1.79.0 | ✅ |
| Baseline Profile plugin | `androidx.baselineprofile` | 1.5.0 | ✅ |
| Spotless (+ ktlint) | `com.diffplug.spotless` (ktlint 1.8.0) | 8.12.0 | ✅ |
| Foojay toolchain resolver | `org.gradle.toolchains.foojay-resolver-convention` | 1.0.0 | existing |

**App libraries**

| Library | Coordinates | Version | Status |
|---|---|---|---|
| Compose BOM | `androidx.compose:compose-bom` | 2026.11.01 | ✅ |
| ↳ ui, ui-graphics, ui-tooling(-preview), animation, foundation | `androidx.compose.ui:*`, `…animation`, `…foundation` | 1.13.0 (BOM) | ✅ |
| ↳ Material 3 | `androidx.compose.material3:material3` | 1.5.0 (BOM) | ✅ |
| ↳ Adaptive navigation suite | `androidx.compose.material3:material3-adaptive-navigation-suite` | 1.5.0 (BOM) | ✅ |
| ↳ Adaptive (window size classes) | `androidx.compose.material3.adaptive:adaptive` | 1.3.0 (BOM) | ✅ |
| Graphics shapes (morphing) | `androidx.graphics:graphics-shapes` | 1.1.0 | ✅ |
| Navigation 3 | `androidx.navigation3:navigation3-runtime`, `navigation3-ui` | 1.2.2 | ✅ |
| Lifecycle Nav3 ViewModel decorator | `androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.1 | ✅ |
| Lifecycle Compose | `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.1 | ✅ |
| Activity Compose | `androidx.activity:activity-compose` | 1.13.0 | ✅ |
| Core KTX (`NotificationCompat`) | `androidx.core:core-ktx` | 1.19.1 | ✅ |
| Splash screen | `androidx.core:core-splashscreen` | 1.2.0 | ✅ |
| Hilt | `com.google.dagger:hilt-android`, `hilt-compiler` (KSP) | 2.60.1 | ✅ |
| Hilt ViewModel Compose | `androidx.hilt:hilt-lifecycle-viewmodel-compose` | 1.4.0 | 📖 |
| Room 3 | `androidx.room3:room3-runtime`, `room3-compiler` (KSP) | 3.0.3 | ✅ |
| DataStore | `androidx.datastore:datastore` | 1.3.0 | 📖 |
| Profile installer | `androidx.profileinstaller:profileinstaller` | 1.4.1 | ✅ |
| kotlinx.serialization JSON | `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.13.0 | ✅ |
| kotlinx.collections.immutable | `org.jetbrains.kotlinx:kotlinx-collections-immutable` | 0.5.2 | ✅ |
| Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-android` | 1.11.0 | ✅ |
| `javax.inject` (annotations in pure-Kotlin `domain`) | via `hilt-android` | — | ✅ |

**Test libraries**

| Library | Coordinates | Version | Status |
|---|---|---|---|
| JUnit 4 | `junit:junit` | 4.13.2 | ✅ |
| Truth | `com.google.truth:truth` | 1.4.5 | ✅ |
| Coroutines test | `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.11.0 | ✅ |
| Turbine | `app.cash.turbine:turbine` | 1.2.1 | ✅ |
| Robolectric | `org.robolectric:robolectric` | 4.18.1 | ✅ (ran on SDK 37) |
| Roborazzi | `io.github.takahirom.roborazzi:roborazzi`, `-compose`, `-junit-rule` | 1.79.0 | ✅ |
| Compose UI test | `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` | 1.13.0 (BOM) | ✅ |
| Room testing (migrations) | `androidx.room3:room3-testing` | 3.0.3 | 📖 |
| AndroidX Test | `androidx.test.ext:junit` 1.3.0, `androidx.test:runner` 1.7.0, `androidx.test:core` 1.7.0 | as listed | ⚪ |
| Macrobenchmark | `androidx.benchmark:benchmark-macro-junit4` | 1.5.0 | ✅ |
| UiAutomator | `androidx.test.uiautomator:uiautomator` | 2.4.1 | ✅ |

**Bundled assets (not Gradle dependencies):** Roboto Flex variable TTF (SIL OFL 1.1, from `google/fonts`) and Material Symbols Rounded SVG/XML (Apache 2.0, from fonts.google.com/icons).

**Deliberately not used:**
- WorkManager: inexact by design, and it would pull in Room 2.
- `material-icons-extended`.
- Google's standalone screenshot plugin (unmaintained).
- `hilt-navigation-compose` (deprecated).
- `sqlite-bundled` (unneeded at minSdk 31).
- Any chart, analytics, crash-reporting or network library.

---

## 5. Architecture details

### 5.1 MVI base (`ui` package)
Kept small, with no framework:
- **Types.** `UiState` is an `@Immutable data class` with `ImmutableList` collections. `Intent` and `Effect` are sealed interfaces.
- **`MviViewModel<S, I, E>`.**
  - `state: StateFlow<S>` is built as `combine(repositoryFlows, localMutations.scan(initial, ::reduce)).stateIn(viewModelScope, WhileSubscribed(5_000), initial)`.
  - `effects` is `Channel<E>(BUFFERED).receiveAsFlow()`.
  - The single entry point is `fun onIntent(intent: I)`.
- **Reducers** are top-level pure functions `(S, Mutation) -> S`, written test-first.
- **Screen split.** Each screen has an `XRoute` and a stateless `XScreen(state, onIntent)` with light/dark and key-state previews. The `XRoute` gets the Hilt VM, collects state with `collectAsStateWithLifecycle`, and collects effects in a lifecycle-aware effect.
- **Stability.** `java.time` types are declared stable in `compose_stability.conf`. Compiler reports switch on with `-Pbrim.composeReports=true`, and hot paths are checked for unstable classes.

### 5.2 Navigation 3 (signatures from the 1.2.2 sources 📖)
- **Keys.** A sealed `BrimKey : NavKey` hierarchy: `Onboarding`, `Home`, `Dashboard`, `History`, `Settings`, `Reliability`, `Privacy`, plus debug-only `DesignLab` and `DebugTools`.
- **`NavDisplay`** is configured with:
  - `entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator())`;
  - an `entryProvider { entry<K> { … } }` block;
  - `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec`, each typed as `AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform`, with the predictive one also receiving the swipe edge;
  - per-entry overrides via `metadata { put(NavDisplay.TransitionKey) { … } }`.
- **Shared elements** (Home vessel → Dashboard "Today" card): wrap everything in `SharedTransitionLayout { NavDisplay(sharedTransitionScope = this, …) }`. Entries use `Modifier.sharedElement(…, animatedVisibilityScope = LocalNavAnimatedContentScope.current)`.
- **Tabs.** `NavigationSuiteScaffold`'s `navigationItems` overload gives the Expressive `ShortNavigationBar` on compact windows and the `WideNavigationRail` on medium/expanded ones. (The older DSL overload still uses the legacy components.)
- **First launch.** The splash screen stays up (`setKeepOnScreenCondition`) until the onboarding flag is read, then the initial stack is `[Onboarding]` or `[Home]`. No flash.
- **`AlertActivity`** is a separate Activity, not a destination.

### 5.3 Persistence (Room 3 + DataStore)
All instants are stored as UTC epoch millis. The local day and minute are stored at write time, so daily and hour-of-day aggregates are plain SQL `GROUP BY`.

**`intake_entry`**
- Columns: `id`, `amount_ml`, `timestamp_utc`, `zone_id`, `local_epoch_day`, `local_minute_of_day`, `source` (`MANUAL` / `REMINDER`), `reminder_event_id` (nullable FK, `ON DELETE SET NULL`).
- Indexes: `local_epoch_day`, `timestamp_utc`, `reminder_event_id`.

**`reminder_event`**
- Columns: `id`, `scheduled_at_utc`, `fired_at_utc`, `alert_style` (base style), `outcome`, `responded_at_utc`, `snooze_count`, `escalation_level`, `nag_round`, `repost_count`, `last_alerted_at_utc`, `snoozed_until_utc`, `zone_id`, `local_epoch_day`, `local_minute_of_day`.
- Indexes: `local_epoch_day`, `scheduled_at_utc`, `outcome`.

**`goal_change`**
- Columns: `id`, `effective_from_epoch_day` (unique), `goal_ml`, `changed_at_utc`.
- The goal for day D is the row with the largest `effective_from_epoch_day ≤ D`.
- A change applies from today, and a second change on the same day overwrites that day's row.
- The goal lives only here (single source of truth).

**Schema.** Version 1 with `exportSchema = true`, committed via `room3 { schemaDirectory("$projectDir/schemas") }`. Later versions use AutoMigration where possible, each with a migration test. Only constant column defaults are used (D-05).

**DataStore `UserSettings`** (one `@Serializable` JSON document with a `schemaVersion` field):

| Group | Settings (default) |
|---|---|
| Basics | onboarding flag; glass size (250 ml); quick-add sizes (`[150, 250, 330, 500]`, editable); unit (ml / fl oz) |
| Reminders | enabled; interval (60 min); window (08:00–22:00); days (all); reset-on-drink (on); pause state; `scheduleChangedAt` |
| Alerts | style (Heads-up); snooze options `[5, 10, 15, 30]` and default (10); sticky re-post (off) and re-peek interval (15 min); nag (off, 15 min, 2 rounds, no escalation); alarm sound URI, vibration (on) and timeout (2 min) |
| Appearance | theme (system); dynamic color (off, so the water palette shows by default) |
| Other | `lastCelebratedEpochDay` |

Debug-only values (clock offset) live in a separate `debug_settings` store that only the debug source set creates.

### 5.4 Reminder planner rules (pure, in `domain`; please confirm, D-24)

**Window**
- `[start, end]` in local wall-clock time, **both ends inclusive**.
- If `end ≤ start` the window crosses midnight: an occurrence starting on date D ends on D+1.
- An occurrence is enabled if its **start day's** weekday is selected.
- `inWindow(t)` returns `t` if it falls inside an enabled occurrence, otherwise the start of the next enabled occurrence.
- **Time math.** Intervals are absolute durations (`Instant` math), so 1 h is always 60 real minutes, including across DST. Window edges are resolved with `ZonedDateTime` in the device's *current* zone: a time in a DST gap shifts forward by the gap, and an ambiguous time takes the earlier offset.
- **Injected `Clock`.** It reads the zone dynamically, so a time-zone change needs no restart. Debug builds add the clock offset, and the AlarmManager adapter subtracts it when converting to real wall time.

**Next regular reminder**
- `anchor` = the latest of:
  - the last reminder's first-fire time;
  - the last intake of any source, if reset-on-drink is on (D-26);
  - `scheduleChangedAt`, set when interval, window, days, enable or resume change.
- `next = inWindow(max(anchor + interval, now + 1 min))`.
- Consequences:
  - The first reminder of a day lands at window start (wake time).
  - After a reboot or clock jump, an overdue reminder fires one minute later, not instantly.
  - Changing the schedule restarts the countdown.

**Snooze ("Later")**
- `target = now + snooze`. If `target` is inside the current window occurrence, schedule it.
- Otherwise, if the occurrence end is at least 1 min away, **clamp to the window end**: one "last call" at the end of active hours.
- Otherwise there is no follow-up. The event closes as `SNOOZED`, and the next regular reminder is unaffected.

**Event lifecycle**
`PENDING` (alerting) ⇄ `SNOOZED` (waiting for the snooze), then a terminal outcome:
- **`DRANK`:** the Drank action, **or any intake logged while the event is unresolved**. The intake is linked via `reminder_event_id`. `responded_at_utc` records the first response, which gives response time.
- **`SKIPPED`:** see D-25.
- **`MISSED`:** still unresolved when a newer reminder fires, when nag rounds are exhausted, or when its window occurrence ends. Its notification is cancelled at that moment, so nothing alerts overnight.
- **`SNOOZED` as a terminal state:** only when a snooze can't be placed inside the window.

**Nag mode** (off by default)
- Re-alert after X min (15, 20 or 30). Up to N rounds (1–3, default 2). Optional escalation.
- Round k fires at `lastAlertedAt + X`.
- With escalation, heads-up and sticky styles step to full-screen, if that permission is granted. Escalation never reaches the Alarm style (D-42).
- If round N goes unanswered for X more minutes, the event becomes `MISSED`. Any nag or re-peek time past the window end becomes "close as `MISSED` at window end" instead.

**Pause and master switch**
- Pause for 1 h: next = `inWindow(max(anchor + interval, pausedUntil))`.
- Pause until tomorrow: until the start of the next occurrence that begins on a later calendar date.
- Pause until I resume: indefinite.
- Pausing or switching off cancels the alarm and closes any open event as `SKIPPED`.

**One alarm, idempotent**
The single pending alarm is the earliest of: regular next, snooze, nag round, sticky re-peek, alarm timeout, window-end close. It uses one `PendingIntent` with a fixed request code. The payload carries the kind and event id, and the receiver re-validates it against persisted state before acting. Every trigger recomputes from persisted state plus `Clock`:
- settings change, intake logged / edited / deleted, any response;
- `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`;
- exact-alarm permission change, app start.

**Test matrix** (fake `Clock`, written before the planner):
- midnight-crossing windows on both sides of midnight;
- DST spring-forward and fall-back, with window edges and intervals straddling the change;
- exact interval boundaries (a reminder landing exactly on start or end);
- reset-on-drink on and off;
- snooze 1, 5 and 30 min before window end, and after it;
- nag escalation, exhaustion, and clipping at window end;
- escalation skipping ungranted styles;
- timezone change mid-countdown;
- disabled weekdays, including an overnight window whose start day is disabled;
- all pause variants, master off, and reboot with an overdue anchor.

### 5.5 Reminder runtime (`reminders` package)

**Scheduling**
- **One alarm.** A single broadcast `PendingIntent` (fixed request code, `FLAG_IMMUTABLE`) targets `ReminderAlarmReceiver`. Its payload is the kind plus the event id.
- **Exact path** (`canScheduleExactAlarms()` true):
  - Alarm style uses `setAlarmClock()`. It still fires when the user sets the app to "Restricted" battery, and shows as the device's next alarm.
  - Every other style uses `setExactAndAllowWhileIdle(RTC_WAKEUP)`.
- **Without the exact-alarm permission** (denied by default on fresh installs since Android 14): use `setWindow(RTC_WAKEUP, t, 10 min)`.
  - Both exact calls throw `SecurityException` without it.
  - Doze defers `setWindow` alarms to maintenance windows. Home and Reliability both flag this state.
- **The permission request** uses `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` with `package:` data and is re-checked in `onResume`. If the user revokes it, Android kills the app and cancels its alarms, and the next app start reschedules.
- **Receivers:**
  - `ReminderAlarmReceiver` and `ReminderActionReceiver` are not exported.
  - `RescheduleReceiver` (exported; system-protected actions only) handles boot, time set, time-zone change, package replaced and exact-alarm permission change. On API 37 it also handles `ACTION_TIMEZONE_OFFSET_CHANGED`; whether a manifest receiver can get that one is unverified, and the planner self-heals on app start anyway.
- **Receiver work.** Every receiver uses `goAsync()` and an application-scoped coroutine with an 8 s timeout. Database work runs on the IO dispatcher, and `finish()` is always called. This stays inside the ~10 s allowance AOSP grants after an exact alarm.
- **Boot.** The boot receiver never alerts directly; it only reschedules. An overdue reminder then fires one minute later through AlarmManager.

**Channels** (created at app start on a background dispatcher; deep-linked via `ACTION_CHANNEL_NOTIFICATION_SETTINGS`)

| Channel | Importance | Sound / vibration | Used by |
|---|---|---|---|
| `reminder_heads_up` | HIGH | default notification sound | Heads-up |
| `reminder_sticky` | DEFAULT | default sound, alerts once | Sticky |
| `reminder_sticky_heads_up` | HIGH | default sound | Sticky heads-up (each re-peek alerts again) |
| `reminder_full_screen` | HIGH (required for FSI) | default sound | Full-screen |
| `reminder_alarm_v{n}` | HIGH | chosen sound with `USAGE_ALARM` attributes; vibration pattern | Alarm. Channel sound is immutable, so picking a new sound or vibration deletes the old channel and creates `v{n+1}`. |

**Alert styles**

| Style | Implementation | If something is denied |
|---|---|---|
| Heads-up | HIGH channel, `CATEGORY_REMINDER`, Drank/Later actions. The content intent opens the app (`PendingIntent.getActivity`, no trampoline). A swipe counts as `SKIPPED`. | Notifications off: Home and Reliability show it, and nothing else can alert. |
| Sticky | `setOngoing(true)` and `setOnlyAlertOnce(true)`, with today's progress (D-22). Re-post on swipe follows D-27. | n/a |
| Sticky heads-up | Sticky, plus a re-peek (re-notify with alert) every N ≥ 15 min within the window, at most 3 per reminder. | n/a |
| Full-screen | HIGH channel plus `setFullScreenIntent(alertActivity, true)`, never `setSilent` (silent suppresses FSI). Android shows the Activity when the screen is off or locked, and a heads-up when the device is in use. | No FSI grant: the system turns it into a sticky heads-up. The style picker explains this. |
| Alarm | Full-screen, plus `CATEGORY_ALARM` and `FLAG_INSISTENT` on the alarm channel (D-16), scheduled with `setAlarmClock`. The timeout (one of the single alarm's kinds) cancels it and posts the Sticky notification. | No exact alarms: `setWindow`, still rings when delivered. No FSI: rings as a heads-up. |

**Actions without opening the app.** Drank and Later are broadcast `PendingIntent`s to `ReminderActionReceiver`.
1. It calls the `RespondToReminder` use case: record the outcome, log the default glass, reschedule.
2. Then it swaps in a short silent confirmation that auto-cancels via `setTimeoutAfter`.

Notification actions are exempt from background-start limits, but no service is needed anyway.

**AlertActivity**
- Manifest flags: `showWhenLocked`, `turnScreenOn`, `excludeFromRecents`, its own `taskAffinity`, `singleTask`.
- Back is handled with `OnBackPressedDispatcher` (`onBackPressed` isn't called at target 36+), and Back means Later (D-25).
- No orientation lock: target 37 ignores it on sw600dp+, so the layout is adaptive.

**Reliability screen rows.** Each row has a live status and a deep link:
- notifications permission/enabled;
- each channel's importance or blocked state;
- exact alarms;
- full-screen intent (shown when a Full-screen or Alarm style or escalation is in use);
- background restriction (`isBackgroundRestricted()`, which defers every alarm except alarm clocks);
- battery optimization (D-14);
- short bundled OEM guidance (Samsung, Xiaomi, OnePlus/OPPO/realme, vivo, Honor/Huawei), chosen by `Build.MANUFACTURER`.

### 5.6 Test-driven development
**Loop for every unit of behavior:**
1. Write the test and run it to see it fail for the expected reason (**red**).
2. Write the minimum code that passes (**green**).
3. Refactor with tests green.

I only commit at green points, so every commit builds and passes. Test names read as the spec, e.g. `snoozeWithinFiveMinutesOfWindowEnd_clampsToWindowEnd`.

| Kind of code | Test written first | Tooling |
|---|---|---|
| Planner, use cases, stats, unit conversion, reducers | Plain JVM unit tests with a fake `Clock` and fake repositories | JUnit 4, Truth, coroutines-test, Turbine |
| ViewModels | Intent in, then state/effect sequence out | Turbine, fake repositories |
| Room DAOs and aggregate SQL | Query results against seeded rows | Robolectric + framework driver |
| Room migrations | v(n) → v(n+1) with `room3-testing`'s `MigrationTestHelper` | Instrumented (it needs `Instrumentation`); Robolectric attempted first |
| DataStore serializer, JSON export/import | Round-trip and corrupt-input tests | JUnit, temp files |
| Receivers, notification factory, scheduler adapter | Receiving an action produces the expected domain call, notification shape and alarm registration | Robolectric (`ShadowAlarmManager`, `ShadowNotificationManager`) |
| User flows (log, undo, snooze from alert, change interval → next reminder) | Compose UI test written before the screen is wired | Compose UI test on Robolectric; instrumented only where Robolectric can't |
| Visual design (Phase 1) | Can't be test-driven. Screenshots are the approval record and then guard against regressions. Component *behavior* (e.g. vessel fill level for a given progress, chart scrub → selected value) is still tested first. | Roborazzi |
| Architecture rules | The import-scanning test from §3 exists before the first feature package | JUnit |

Platform behavior that only a device can prove (Doze, reboot, OEM battery killers, full-screen over the lock screen, Android 17 audio rules) is covered by the manual adb steps in phase summaries, not faked.

---

## 6. Phases

Every phase is built test-first (§5.6). It ends with `assembleDebug`, unit tests, `lint` and `spotlessCheck` green, then a commit, a short summary and exact manual test steps for a device.

**Phase 0: Setup**
- First task: build the real single `:app` module with Hilt + Room 3 + KSP + Compose, and close every ⚪ in §4 that Phase 0 touches.
- Wrapper, catalog and SDK bumps; the package skeleton from §3; `:baselineprofile` stub; Hilt application.
- `MainActivity` with splash, edge-to-edge and predictive back.
- Nav3 shell: four placeholder tabs in the adaptive nav suite, plus an onboarding placeholder. Back-stack rules (D-18) are written test-first.
- The architecture test and `verifyNoInternetPermission`, each shown failing on a deliberate violation before going green.
- Roborazzi writing a sample image to `docs/design/`, plus an **AGSL smoke screenshot**.
- Spotless/ktlint, lint config, stability config, R8 config.
- Manual test: tabs, rotation, rail on a tablet/foldable window, predictive-back animation.

**Phase 1: Design** (two gates, brief §5.6)
- **Step A:** three distinct directions, each rendering Home and Alert in light and dark, in a throwaway `directions` package. Screenshots plus a name and rationale for each in `docs/design/directions/`. **Stop for gate 1.**
- **Step B:**
  - `docs/DESIGN.md`;
  - the real design system in `designsystem`;
  - prototype `XScreen`s on fake state for onboarding, Home, Dashboard (week / month / all-time), History, Settings, Reliability and Alert, plus empty, goal-reached, permission-denied and paused variants;
  - a screenshot matrix (light/dark × phone/foldable/tablet × font 1.0/2.0) in `docs/design/` with a `README.md` index;
  - the debug-only Design Lab with live spring controls;
  - `adb shell screenrecord` clips from the API 37 emulator in `docs/design/motion/`.
- The throwaway direction code is deleted once you choose. **Stop for gate 2 and iterate until you approve.**

**Phase 2: Data**
- Room schema v1 and DAOs, including aggregates (daily totals with goal-in-effect, hour-of-day, outcome breakdown, response time, snoozes per reminder).
- DataStore settings, repositories, use cases (log / undo / edit / delete, goal versioning, respond to reminder, stats).
- Tests for all of it.

**Phase 3: Reminder engine**
- Planner with the full §5.4 matrix; AlarmManager adapter with exact, alarm-clock and window fallback; all receivers and reschedule triggers.
- Channels; all five styles; Drank/Later without opening the app; snooze; nag; sticky re-post and re-peek; insistent alarm with timeout.
- `AlertActivity` built on the approved design; Reliability screen wired to live status.
- Debug tools: fire-now per style, 1-min interval, clock offset, 90-day seeder.
- Summary includes adb steps for:
  - Doze (`dumpsys deviceidle force-idle`), standby buckets and restricted battery;
  - reboot, swipe-from-recents, time and time-zone changes;
  - `dumpsys alarm` checks;
  - Android 17 audio hardening (`cmd audio set-enable-hardening`);
  - the denied-FSI path (`appops set … USE_FULL_SCREEN_INTENT deny`), since Studio installs grant FSI but Play installs won't.

**Phase 4: Screens**
- Wire the approved onboarding (in-context permission flow with graceful degradation), Home (log, quick-add, custom, undo, live countdown, vessel with tilt), History and Settings (ringtone picker with URI validation and default fallback, channel deep links, theme, reset all data, privacy and licenses).
- Compose UI tests.

**Phase 5: Dashboard**
- Wire the approved Dashboard to SQL aggregates: today, week, month and all-time, with every metric in brief §2.5.
- Charts animate in and support scrub-to-inspect.
- Verify with seeded data and a fresh install.

**Phase 6: Polish**
- Daily celebration, shared elements, TalkBack labels, 48 dp targets, 200% font scale, contrast check, reduced-motion paths, window-size adaptivity.
- Design QA pass comparing the running app against `docs/design/`.

**Phase 7: Performance and release**
- Baseline profile; macrobenchmarks (cold start, Home → Dashboard, dashboard scroll) with numbers reported; R8 verified, including minified benchmark builds (D-33); release build verified end to end.
- JSON export/import via SAF.
- `bundleRelease` AAB and a 16 KB alignment check. Store listing and Play Console paperwork are deferred until you ask (§7).

---

## 7. Google Play readiness
**Deferred by you:** the store listing and Play Console forms (Data safety, Health declaration, FSI declaration, closed testing) wait until you ask. The code-side items in this table still apply, so the app stays publishable.

| Requirement | Status for Brim |
|---|---|
| Target API ≥ 36 (required since 2026-08-31) | targetSdk 37 ✔ |
| App Bundle + Play App Signing | `bundleRelease`; upload key via `keystore.properties` (D-20) |
| 16 KB page size (updates blocked from 2027-02-01 if not) | Framework SQLite adds no native code (D-05). The only native libraries are two tiny ones from AndroidX: `libandroidx.graphics.path.so` and `libdatastore_shared_counter.so`. Both passed in Phase 0 (`zipalign -c -P 16`, and ELF `PT_LOAD p_align = 16384` on arm64-v8a and x86_64). Re-checked in Phase 7. |
| Data safety form (mandatory even when nothing is collected) | "No data collected or shared": no network, no SDKs, cloud backup off (D-13) |
| Privacy policy (Console URL **and** in-app) | In-app Privacy screen; you host the URL (D-34) |
| Health apps declaration (mandatory for every app) | Hydration tracking is a health feature. The closest category is "Nutrition and weight management" (unverified; ask Play support if unsure). No medical claims in copy. |
| Full-screen intent declaration | Declare that the app does **not** qualify for auto-grant; use it only with user consent (D-15) |
| Exact alarms | `SCHEDULE_EXACT_ALARM` only (user-granted). No `USE_EXACT_ALARM`, which is restricted to alarm/calendar apps. No declaration found for `SCHEDULE_EXACT_ALARM`. |
| Foreground services | None, so no FGS declaration or video (D-16) |
| Battery optimization | No exemption request (D-14) |
| Android vitals | Wakeup and wake-lock budget (D-29). Crash rate < 1.09% and ANR rate < 0.47% treated as release gates. No disk I/O on the main thread in receivers. |
| New personal developer accounts | If your account is personal and was created after 2023-11-13, Play requires a **closed test with at least 12 testers for 14 days** before production. Plan for that time. |

---

## 8. Open risks and unverified items
These get settled in the phase listed. If any turns out wrong, I'll tell you before changing course.

| # | Item | Settled in |
|---|---|---|
| 1 | ~~Single-module combination (Hilt + Room 3 + KSP + Compose)~~ | **Resolved in Phase 0:** builds and runs its tests |
| 2 | Nav3 `NavDisplay`, decorators and `NavigationSuiteScaffold` now compile and are covered by tests. `hiltViewModel` is still only confirmed from sources, because no ViewModel exists yet. | Phase 4 (first ViewModel) |
| 3 | ~~`spotlessCheck`, `lint`, `assembleRelease` with R8, configuration cache~~ all pass. `:baselineprofile` assembles, but generating a profile needs a device. | Profile generation in Phase 7 |
| 4 | ~~AGSL in Robolectric screenshots~~ | **Resolved in Phase 0:** a pixel-checked smoke test proves shaders render |
| 5 | Baseline-profile plugin vs `optimization {}` DSL: benchmark builds might be unminified | Phase 7 (D-33) |
| 6 | Play reviewer acceptance of FSI for a user-chosen water "alarm" (policy allows it with consent, but it's a judgment call) | At submission; D-15 keeps a fallback |
| 7 | Health-declaration category for hydration | At submission |
| 8 | Whether a manifest receiver gets `ACTION_TIMEZONE_OFFSET_CHANGED` on API 37 | Phase 3 (planner self-heals on app start regardless) |
| 9 | Playing custom ringtones from shared storage in the background. Mitigation: validate the URI when picked, fall back to the default alarm sound. | Phase 4 |
| 10 | Whether tapping notification *action buttons* counts as interaction for standby buckets | Phase 3 (observe the bucket via adb) |
| 11 | `MigrationTestHelper` under Robolectric (documented as instrumented-only) | Phase 2 |
| 12 | Only one emulator API level (37.1). Version-specific paths (API 31–36) rely on Robolectric runs at those SDK levels plus your real device (D-28). | Phases 3–6 |

---

## 9. Later ideas (not in v1)
- Subset or instance Roboto Flex (drop unused axes and glyphs) to cut ~1 MB.
- Compose lint rules (`io.nlopez.compose.rules` ktlint ruleset) in Spotless.
- "Pause reminders once today's goal is reached" toggle.
- Per-weekday goals, and activity- or weather-aware goal suggestions (offline heuristics only).
- Drink types (tea, coffee, juice) with hydration factors.
- Smart interval suggestions learned from response-time stats.
- Per-tab back stacks (`rememberDecoratedNavEntries`) if tabs grow deeper.
- Two-pane History on tablets via `material3-adaptive-navigation3` (experimental today).
- Home-screen widget, Wear OS, Health Connect (brief §10 out of scope; listed so they're not lost).
