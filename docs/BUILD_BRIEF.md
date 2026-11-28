# Build Brief — "Brim": Offline Water Reminder & Tracker (Android)

*Tagline: Fill your day to the brim.*

You are building a production-quality Android app on top of the base project in this repository (a default, empty Jetpack Compose app). Read this entire brief before writing any code.

---

## 0. How to work

1. **Explore first.** Inspect the existing project (Gradle files, package name, `applicationId`, SDK levels, AGP/Kotlin versions). Keep the existing package name and `applicationId`.
2. **Plan, then stop.** Write `docs/PLAN.md` containing: module layout, every dependency with its exact pinned version, the phase breakdown from section 9, and any decision or deviation from this brief with the reason. Then **stop and wait for my approval** before implementing.
3. **Design before features.** After project setup, Phase 1 is a full design pass (section 5.6) with two approval gates. No feature, data-layer or reminder code is written until I've explicitly approved the final design.
4. **Build phase by phase.** At the end of each phase: `./gradlew assembleDebug` succeeds, unit tests pass, lint passes. Commit with a clear message, then give me a short summary plus exactly what to test manually on a device.
5. **Do not trust memory for versions or APIs.** Navigation 3, Material 3 Expressive and recent Compose APIs changed names and signatures across releases. Look up the latest stable (or latest pre-release where no stable exists) on Google Maven / official docs and verify every API you use against the version you pin. If you can't verify something, say so in `PLAN.md`.
6. **Platform beats brief.** If anything here conflicts with an Android platform restriction, follow the platform, implement the closest legitimate behavior, and tell me. Never silently drop a feature.
7. **No scope creep.** Anything not in this brief goes into a "Later ideas" list in `PLAN.md`, not into the code.

---

## 1. Product

**One-liner:** Remind me to drink water, make the reminders hard to ignore, log whether I drank, and show me beautiful stats.

**Core loop:** reminder fires → I tap **Drank** (logs my default glass) or **Later** (snoozes) → event is recorded → dashboard updates.

**Principles**
- It must feel delightful to use, never punishing. Friendly copy, no guilt language, rotating playful reminder messages (bundled locally).
- Persistent but respectful: reminders only fire inside my active hours.
- One tap for everything that happens often.
- **Fully offline.** No network code, no analytics, no crash-reporting SDKs. The merged manifest must not contain `android.permission.INTERNET` — add `tools:node="remove"` in case a library merges it in.

---

## 2. Features

### 2.1 Onboarding (first launch only)
- 2–3 short, animated intro screens max.
- Collect: daily goal (default 2000 ml), default glass size (default 250 ml), reminder interval, active hours (wake/sleep), default alert style.
- In-context permission flow, each with a one-line "why" and graceful degradation if denied: notifications, exact alarms, full-screen intents, battery-optimization exemption.

### 2.2 Reminder schedule
- Interval presets: 30 min, 1 h, 1.5 h, 2 h, 3 h, plus custom (15 min – 4 h).
- Active window with start/end time; must support windows that cross midnight. No reminders outside it.
- Optional day-of-week selection.
- **Reset on drink** (default on): logging water manually restarts the countdown.
- Pause: for 1 h / until tomorrow / until I resume. Plus a master on/off.
- Home shows a live "next reminder in 42 min" countdown.

### 2.3 Alert styles
The user picks one default style. Each style gets its own `NotificationChannel` (channel sound/importance is immutable after creation; provide deep links to channel settings).

| Style | Behavior |
|---|---|
| **Heads-up** | High-importance notification with **Drank** / **Later** actions. |
| **Sticky** | Ongoing notification that stays until acted on; re-posted if dismissed (see 3.3). |
| **Sticky heads-up** | Sticky + re-peeks as heads-up every N minutes until acted on. |
| **Full-screen** | Full-screen intent launches an immersive alert screen, including over the lock screen. When the device is unlocked and in use, Android shows it as a heads-up instead — that's platform behavior, handle it gracefully. |
| **Alarm** | Full-screen alert UI + looping alarm sound (`USAGE_ALARM`) + vibration until **Drank**/**Later**. Auto-stops after a configurable timeout and falls back to a sticky notification. |

**Snooze ("Later"):** configurable durations (5 / 10 / 15 / 30 min, default 10). Notification action uses the default; the full-screen screen offers snooze chips. Snooze must not push a reminder outside the active window without clamping logic (define and test the rule).

**Nag mode (optional, off by default):** if a reminder is ignored for X minutes, re-alert; optionally escalate one level per round (heads-up → full-screen → alarm) up to a max number of rounds. After the final round with no response, mark the reminder **Missed**.

**Actions work without opening the app.**

### 2.4 Logging & tracking
- Home: big one-tap "log default glass" action; quick-add chips for other sizes (user-editable list); custom amount; undo via snackbar.
- History: edit/delete past entries, grouped by day.
- Every reminder becomes a `ReminderEvent` with outcome: `PENDING`, `DRANK`, `SNOOZED`, `MISSED`, `SKIPPED`. Intake entries can come from a reminder or be manual.
- Units: ml / fl oz toggle; store ml internally.
- Day boundary: local midnight.
- Goal changes are versioned, so past days are judged against the goal in effect on that day.

### 2.5 Dashboard
- **Today:** progress vessel, ml vs goal, timeline of entries and reminder outcomes.
- **Ranges:** Week, Month, All-time.
- **Metrics/charts:** daily intake bars with goal line; hour-of-day distribution; reminder response breakdown (drank / snoozed / missed); current and best streak; average daily intake; goal hit rate; average response time to a reminder; average snoozes per reminder; calendar heatmap of goal completion.
- All charts animate in, support tap/scrub to inspect values, and look right in light and dark themes.
- First-day / empty states must look intentional, not broken.

### 2.6 Settings
Goal, glass sizes, units, interval, active hours, days, reset-on-drink, alert style, snooze durations, nag mode, alarm sound (system ringtone picker — works offline), vibration, theme (system/light/dark, dynamic color toggle), a **Reliability** screen (3.6), data export/import as JSON via Storage Access Framework, and reset all data.

### 2.7 Debug-only tools (debug builds only)
"Fire reminder now" per alert style, a 1-minute interval option, a clock-offset control, and a database seeder that generates 90 days of realistic data for dashboard work.

---

## 3. Platform & reliability (critical — read carefully)

### 3.1 Scheduling
- Use **AlarmManager**, not WorkManager (WorkManager is deferrable and inexact).
- Default: `setExactAndAllowWhileIdle()`. For the **Alarm** style use `setAlarmClock()`.
- Request `SCHEDULE_EXACT_ALARM` (not `USE_EXACT_ALARM`, which Play restricts to alarm/calendar apps). Check `canScheduleExactAlarms()`; if denied, fall back to `setWindow()` and flag it on the Reliability screen. Reschedule on `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
- Keep exactly one pending reminder alarm. The scheduler must be **idempotent**: it computes the next trigger purely from persisted state + an injected `Clock`.
- Reschedule on: settings change, drink logged (if reset-on-drink), snooze, `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`.
- Handle DST and timezone changes correctly in active-window math.

### 3.2 Notification actions
- Handle **Drank**/**Later** in a `BroadcastReceiver` using `goAsync()` + a short coroutine that calls a domain use case, then updates/cancels the notification. Stay well within the receiver time limit.
- Don't start activities from receivers (notification trampoline restriction); "open app" uses `PendingIntent.getActivity` directly.
- All `PendingIntent`s are `FLAG_IMMUTABLE` unless mutability is required.

### 3.3 "Cannot be removed" — the honest version
Since Android 14, users can swipe away `FLAG_ONGOING_EVENT` notifications (they still survive the lock screen and "Clear all"), and foreground-service notifications have been dismissible since Android 13. A truly undismissable notification is not available to a normal app. Implement sticky as:
- `setOngoing(true)` + a `setDeleteIntent()` that **re-posts** the notification (short delay) until the user taps Drank or Later.
- Make re-posting a setting. No hacks beyond this.

### 3.4 Full-screen intent
- Declare `USE_FULL_SCREEN_INTENT`. On Android 14+, check `NotificationManager.canUseFullScreenIntent()`; if false, deep-link to `Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`.
- Alert activity: `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, excluded from recents, its own `taskAffinity`. It is a separate Activity, not a Navigation 3 destination.

### 3.5 Alarm playback
- Play with `AudioAttributes.USAGE_ALARM` (respects alarm volume), request audio focus, vibrate via `VibratorManager`, stop on Drank/Later/timeout.
- If a foreground service is needed so ringing survives the activity not being shown, choose the correct `foregroundServiceType` for the pinned target SDK per current docs, and justify the choice in `PLAN.md`. Confirm the background-start exemption you rely on (exact-alarm callback) is valid for that SDK.

### 3.6 Reliability screen
Live status of: notifications permission, exact alarms, full-screen intent, battery optimization (offer `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — this is a personally sideloaded app), per-channel status, and short OEM-specific guidance for aggressive battery killers. Each row deep-links to the right system screen.

### 3.7 Other platform requirements
- Runtime `POST_NOTIFICATIONS` (Android 13+). Create channels at app start.
- Edge-to-edge everywhere; predictive back enabled.
- On Android 16+, evaluate `Notification.ProgressStyle` for the sticky notification to show today's progress — verify availability and requirements first; skip if it adds friction.

---

## 4. Architecture

### 4.1 Stack
Kotlin (latest stable 2.x), Jetpack Compose (BOM), Material 3 Expressive, **Navigation 3**, Hilt (KSP), Room (KSP), DataStore, Coroutines/Flow, kotlinx.serialization, kotlinx.collections.immutable, `java.time`. Version catalog (`libs.versions.toml`) and convention plugins in `build-logic`. No kapt.

minSdk 26, target/compile the latest stable SDK.

### 4.2 Modules
```
:app                  wiring, Application, MainActivity, NavDisplay
:core:model           pure Kotlin models
:core:domain          use cases + repository interfaces (pure Kotlin/JVM)
:core:data            repository implementations
:core:database        Room
:core:datastore       settings
:core:designsystem    theme, motion tokens, components, water visuals, charts
:core:ui              MVI base, shared composables
:core:reminders       scheduler, receivers, channels, notifications, alarm playback
:feature:onboarding
:feature:home
:feature:dashboard
:feature:history
:feature:settings
:feature:alert        full-screen alert activity UI
:baselineprofile
build-logic/
```
Dependency rule: features depend on `domain`, `model`, `designsystem`, `ui` only — never on `data`/`database`. `:app` wires everything.

### 4.3 MVI contract (every screen)
- `UiState`: immutable `data class`, `@Immutable`, collections as `ImmutableList`.
- `Intent`: `sealed interface` of user actions.
- `Effect`: `sealed interface` of one-shot events (navigate, snackbar, haptic, launch permission request), exposed via `Channel(BUFFERED).receiveAsFlow()`.
- ViewModel exposes `state: StateFlow<UiState>` (`stateIn(WhileSubscribed(5_000))`), `effects: Flow<Effect>`, and `fun onIntent(intent: Intent)`.
- State transitions go through a pure, unit-tested reducer.
- Each screen is split into `XRoute` (gets the ViewModel, collects state with `collectAsStateWithLifecycle`, collects effects lifecycle-aware) and a stateless `XScreen(state, onIntent)` with previews.

Keep the MVI base small. No framework.

### 4.4 Navigation 3
- `@Serializable` keys implementing `NavKey`, a back stack from `rememberNavBackStack`, `NavDisplay` with an `entryProvider`.
- Entry decorators for saveable state and per-entry ViewModel scoping (lifecycle-viewmodel-navigation3), Hilt ViewModels per entry.
- Top-level destinations: Home, Dashboard, History, Settings — use an adaptive navigation suite so it works on phone, foldable and tablet.
- Custom `transitionSpec` / `popTransitionSpec` / predictive-pop transitions, and shared element transitions across entries (e.g., Home vessel → Dashboard "Today" card).

### 4.5 Persistence
- **Room** for all tracked data. Suggested tables (refine in `PLAN.md`):
  - `intake_entry(id, amountMl, timestampUtc, zoneId, localEpochDay, source, reminderEventId?)`
  - `reminder_event(id, scheduledAtUtc, firedAtUtc, alertStyle, outcome, respondedAtUtc, snoozeCount, escalationLevel)`
  - `goal_change(id, effectiveFromEpochDay, goalMl)`
- Store `localEpochDay` at write time so daily aggregates are plain SQL `GROUP BY`. Index timestamp/day columns.
- `exportSchema = true`, schemas committed, migrations (AutoMigration where possible) from version 1 onward.
- **DataStore** for settings (typed, kotlinx.serialization-backed). Still 100% local.

---

## 5. UI, UX & motion

The UI must be exceptionally beautiful, modern and smooth — the kind of app I *want* to open. Treat this as the most important quality bar after reliability.

### 5.1 Design language
- `MaterialExpressiveTheme` with the expressive `MotionScheme`. Use Expressive components where they fit: shape morphing (`MaterialShapes` / `androidx.graphics.shapes`), wavy progress indicators, `LoadingIndicator`, button groups, toggle buttons, floating toolbar, FAB menu, large flexible top app bars, emphasized typography.
- Custom water palette (aqua / teal / deep ocean) for light and dark; dynamic color as an optional toggle.
- Bundle a variable font with an open license (e.g., Roboto Flex) for expressive numerals. No downloadable fonts.

### 5.2 Hero visual — the vessel
- Home centerpiece: a glass/bottle that fills to today's progress, with a liquid surface built from layered animated sine waves.
- Gentle slosh driven by device tilt (rotation-vector sensor, low-pass filtered), active only while the screen is visible.
- AGSL `RuntimeShader` caustics/shimmer on API 33+, clean Canvas fallback below.
- On log: water rises with a spring, droplet splash particles, confirm haptic.
- Goal reached: a one-per-day celebration in water colors.

### 5.3 Full-screen alert screen
Immersive, animated droplet/glass, two huge actions — **I drank** (primary, shape-morph press feedback) and **Later** (with snooze chips). Optional swipe-to-confirm. Calm, inviting, not alarming — even in Alarm mode.

### 5.4 Micro-interactions
Animated digit counters, shape-morphing buttons on press, staggered list entrances, charts that draw in, shared element transitions, polished predictive back, animated splash (core-splashscreen), haptics on meaningful actions.

### 5.5 Accessibility & adaptivity
TalkBack labels on everything, 48dp touch targets, font scale up to 200%, sufficient contrast, and a reduced-motion path when system animations are disabled. Layouts adapt to landscape, foldables and tablets via window size classes.

### 5.6 Design deliverables — Phase 1, before any feature code
Design in Compose, not in a separate tool, so approved mockups become the real stateless `XScreen` composables and nothing is thrown away. Everything runs on fake, hard-coded state — no ViewModels, Room or reminders yet.

**Step A — Directions (gate 1)**
- Propose 3 genuinely distinct visual directions (differing in palette, vessel concept, layout density and motion personality), each shown on Home and the full-screen Alert screen only, in light and dark.
- For each: a name, a one-paragraph rationale, and rendered screenshots.
- Stop. I pick one or ask for a mix.

**Step B — Full design (gate 2)**
1. `docs/DESIGN.md` for the chosen direction:
   - Principles and mood.
   - Tokens: color roles for light/dark (hex), typography scale, shape scale (which shapes morph, and between what), spacing, elevation.
   - Motion spec: every animation with its trigger, what moves, spring/easing parameters from the `MotionScheme`, and its reduced-motion fallback.
   - Haptics map, iconography, copy tone with 20+ sample reminder messages.
   - Screen-by-screen spec: layout, every state (empty, typical, goal reached, permission denied, paused) and interactions.
   - Notification design for each alert style: copy, actions, icon, accent color.
   - Navigation map and core flows (reminder → Drank / Later / ignored → nag) as Mermaid diagrams.
2. The real design system (tokens, components, vessel, chart components) implemented in `:core:designsystem`.
3. Prototype screens with fake state: onboarding, Home, Dashboard (week / month / all-time), History, Settings, Reliability, full-screen Alert, plus empty and goal-reached variants.
4. Rendered screenshots committed to `docs/design/` — light and dark, phone and tablet/foldable, font scale 1.0 and 2.0 — generated with a screenshot-testing tool (Roborazzi or Compose Preview Screenshot Testing; pick one and justify it). Add `docs/design/README.md` as an index. JVM renderers may not draw AGSL shaders; note any such gaps.
5. Motion: a debug-only **Design Lab** screen (debug source set) that plays every key animation on demand — vessel fill and slosh, log splash, goal celebration, shape-morph buttons, digit counters, chart draw-in, screen transitions — with live controls for spring stiffness/damping so we can tune the feel on a real device. If an emulator is available, also record short clips with `adb shell screenrecord` into `docs/design/motion/`.

Stop. I review and you iterate on my feedback until I explicitly approve. After approval the design is the source of truth: later phases wire these screens to real ViewModels instead of redesigning them, and any visual deviation needs my sign-off.

---

## 6. Performance — no jank

- Read animated values in the draw/layout phase (`graphicsLayer {}`, `drawBehind`, lambda `offset {}`) so per-frame animation doesn't recompose.
- No allocations in draw: remember `Path`/`Paint`/shaders. Frame loops pause when off-screen or the app is backgrounded.
- Stable/immutable UI models; check Compose compiler reports for unstable classes in hot paths.
- All DB work off the main thread; aggregate in SQL.
- Nothing heavy in `Application.onCreate`.
- Baseline profile + Macrobenchmark covering cold start, Home → Dashboard navigation, and dashboard scrolling. Report numbers.
- R8 full mode for release; verify the release build runs end to end.

---

## 7. Code standards

- **Comments: minimal.** Only where logic is genuinely non-obvious, concise, no filler. Larger/complex functions get a short bullet-point summary above them instead of inline comments throughout. No boilerplate KDoc, no comments restating the code.
- All user-facing strings in resources, with plurals where needed.
- Previews for every screen in light/dark and key states (empty, typical, goal reached).
- Spotless + ktlint formatting.

---

## 8. Testing

- Unit tests: reducers, use cases, and **the scheduler** with a fake `Clock` — midnight-crossing windows, DST transitions, interval boundaries, reset-on-drink, snooze near window end, nag escalation, timezone change.
- Room DAO tests, including aggregate queries and migrations.
- Coroutines/Flow tests with `kotlinx-coroutines-test` + Turbine.
- Compose UI tests for: log a drink, undo, snooze from the alert screen, change interval and see next-reminder update.
- In the phase 2 summary, include manual test steps with adb commands for Doze (`adb shell dumpsys deviceidle force-idle`), reboot, and app-swiped-from-recents scenarios.

---

## 9. Phases

0. **Setup** — build-logic, modules, version catalog, Hilt, Nav3 shell with placeholder screens, screenshot-testing setup, INTERNET permission removed.
1. **Design** (two approval gates, see 5.6) — directions, then full design: `DESIGN.md`, design system, vessel, chart components, prototype screens, screenshots, Design Lab.
2. **Data** — Room schema, DataStore, repositories, use cases, tests.
3. **Reminder engine** — scheduler, receivers, channels, all five alert styles, actions, snooze, nag mode, reschedule triggers, alert activity using the approved Alert design, Reliability screen, debug tools.
4. **Screens** — wire the approved onboarding, Home, History and Settings prototypes to real ViewModels.
5. **Dashboard** — wire the approved Dashboard to real aggregates; verify empty states with seeded and fresh data.
6. **Polish** — celebrations, shared elements, accessibility, reduced motion, and a design QA pass comparing the running app against `docs/design/`.
7. **Performance & release** — baseline profile, macrobenchmark, R8, export/import.

---

## 10. Out of scope for v1

Cloud sync, accounts, any network use, Health Connect, Wear OS, home-screen widgets, ads, analytics.

---

## 11. Definition of done

- Every alert style verified on API 33, 34, 35 and 36 emulators plus a real device: in Doze, after reboot, and with the app swiped from recents.
- Drank/Later from a notification works without opening the app and is reflected on Home and Dashboard.
- Merged release manifest has no INTERNET permission.
- All tests pass, lint clean, release build runs, baseline profile generated, benchmark numbers reported.
