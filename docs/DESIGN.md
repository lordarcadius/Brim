# Brim design

This is the spec for Brim's **Glass** design. The visuals live in the Claude Design canvas (private to the owner): https://claude.ai/artifact/9uxihRsgS9xKyiSxxzDGnu, on the pages "App screens" and "App screens · Dark". The full-screen alert is the "Glass · Reminder" frame on the "Directions" page.

- The **canvas** is the source of truth for how each screen looks.
- **This document** is the source of truth for tokens, motion, haptics, copy, behavior and states the canvas can't show.
- Compose reproduces both. Roborazzi screenshots in `docs/design/` record the result (D-36).

Brim uses its own design system on Compose foundation. Nothing should look like stock Material (D-35).

Contents: 1 Principles · 2 Tokens · 3 Components · 4 Motion · 5 Haptics · 6 Icons · 7 Copy · 8 Screens · 9 Notifications · 10 Navigation and flows · 11 Adaptive layouts and font scale · 12 Changes from the canvas · 13 Open items

---

## 1. Principles and mood

**Mood:** calm, clean, quietly premium. Think a glass of water on a bright windowsill, not a game. It should appeal to almost anyone and offend no one.

1. **Logging is one tap, everywhere.** Home's big button, the quick amounts, the notification's Drank button and the alert screen's I drank button all log in one tap. Undo is always offered.
2. **Say it plainly.** Reminder settings are summed up in one sentence ("Every hour from 07:30 to 22:30, every day. About 15 reminders a day."). No jargon, no settings without an explanation.
3. **Only interrupt when something is wrong.** Banners appear only when reminders are paused or might not arrive. When everything works, the UI stays quiet.
4. **Water is the only decoration.** One accent color, soft frosted cards and a calm background. The moving water is the hero; nothing else competes with it.
5. **Motion explains cause and effect.** Tap Log and the water rises. Nothing moves just to look busy. The water surface is the only thing that moves while you aren't touching anything.
6. **Respect the person.** No guilt, no streak shaming, no medical claims. Missing a reminder is fine.

---

## 2. Tokens

All values are in dp / sp. In code, tokens live in `designsystem` as `BrimColors`, `BrimType`, `BrimShapes`, `BrimSpacing`, `BrimElevation` and `BrimMotion`. They are provided through a `BrimTheme` CompositionLocal, not through `MaterialTheme`.

### 2.1 Color

The palette is one ocean-blue accent with a soft neutral background, in light and dark. Translucent tokens are listed as `rgba(r, g, b, alpha)`.

**Background**

| Token | Light | Dark |
|---|---|---|
| `background` | Top glow `radial(80% × 30% at top center, rgba(150,208,255,0.42) → 0 at 70%)` over a vertical gradient `#F6FAFD → #E9F1F8` | Top glow `rgba(60,140,255,0.20) → 0` over `#0B131D → #0E1A28` |
| `scrim` | `rgba(10,20,32,0.32)` | `rgba(0,0,0,0.50)` |

Dark mode is never pure black, so the frosted cards still read as glass.

**Text**

| Token | Light | Dark | Use |
|---|---|---|---|
| `ink` | `#0F1A24` | `#EEF4F9` | Primary text and icons |
| `ink2` | `#5A6A78` | `#9AAAB8` | Secondary text, captions, unselected icons |
| `onAccent` | `#FFFFFF` | `#FFFFFF` | Text on buttons, the toast and water |

**Surfaces**

| Token | Light | Dark | Use |
|---|---|---|---|
| `glass` | `rgba(255,255,255,0.68)` | `rgba(255,255,255,0.06)` | Default card |
| `glassStrong` | `rgba(255,255,255,0.80)` | `rgba(22,32,45,0.78)` | Tab bar, cards over busy content |
| `glassWeak` | `rgba(255,255,255,0.40)` | `rgba(255,255,255,0.03)` | Nested panels |
| `surface` | `#FFFFFF` | `#22303F` | Solid chips, selected segment, "+250 ml" chip |
| `sheet` | `rgba(248,251,253,0.97)` | `rgba(16,25,36,0.97)` | Bottom sheets |
| `rowBg` | `#FBFDFE` | `#121D29` | List rows inside cards |
| `toast` | `#16222E` | `#2A3B4E` | Undo toast |
| `fill` | `rgba(15,26,36,0.05)` | `rgba(255,255,255,0.06)` | Segmented-control track, inputs |

**Lines and controls**

| Token | Light | Dark | Use |
|---|---|---|---|
| `edge` | `rgba(15,26,36,0.06)` | `rgba(255,255,255,0.08)` | 1 dp border on every glass card |
| `divider` | `rgba(15,26,36,0.07)` | `rgba(255,255,255,0.08)` | Row dividers |
| `line` | `rgba(15,26,36,0.08)` | `rgba(255,255,255,0.10)` | Chart grid lines |
| `track` | `rgba(15,26,36,0.10)` | `rgba(255,255,255,0.12)` | Slider and progress tracks, empty streak dots |
| `switchOff` | `rgba(15,26,36,0.16)` | `rgba(255,255,255,0.20)` | Switch track when off |
| `handle` | `rgba(15,26,36,0.18)` | `rgba(255,255,255,0.24)` | Sheet drag handle |
| `outline` | `rgba(15,26,36,0.20)` | `rgba(255,255,255,0.24)` | Outlined icons (reminder rows), unselected radio |
| `outlineStrong` | `rgba(15,26,36,0.30)` | `rgba(255,255,255,0.30)` | Focus ring base, outlined buttons |

**Accent and status**

| Token | Light | Dark | Use |
|---|---|---|---|
| `button` | `#1F6AD0` | `#2A72DD` | Primary button fill |
| `accent` | `#2F80ED` | `#4C9DFF` | Chart bars, selected switch, active dots |
| `accentText` | `#1B63C6` ¹ | `#7DB8FF` | Links, selected chip text, % badge |
| `accentSoft` | `rgba(47,128,237,0.12)` | `rgba(76,157,255,0.16)` | Selected tab and chip fills, badge fill |
| `good` | `#0F7547` ¹ | `#5BD69B` | "Done", "Goal met", "All set" |
| `goodSoft` | `rgba(30,158,106,0.12)` | `rgba(46,190,128,0.16)` | Their fills |
| `goodBorder` | `rgba(19,128,79,0.14)` | `rgba(91,214,155,0.22)` | Goal card border |
| `warnBg` | `rgba(255,186,73,0.18)` | `rgba(255,186,73,0.13)` | Banner fill |
| `warnBorder` | `rgba(178,106,0,0.16)` | `rgba(255,186,73,0.24)` | Banner border |
| `warnInk` / `warnSub` | `#5E3A00` / `#6E4A10` | `#FFD69A` / `#E9C38A` | Banner title / body |
| `warnIcon` | `#8A5300` | `#FFC266` | Banner icon |
| `danger` | `#C43535` | `#FF8A8A` | "Erase all data", "Delete drink" |

¹ Darkened from the canvas so small text passes 4.5:1. See §12.

**Water**

| Token | Light | Dark | Use |
|---|---|---|---|
| `water1` | `#9BD8FF` | `#5DB8FF` | Surface color; the back wave at 35% opacity |
| `water2` | `#4CA2F2` | `#2C7EE6` | Mid water |
| `water3` | `#2E7FE0` | `#1B57BE` | Deep water |
| `waterDeep` | `#1F63C4` ¹ | `#174A9E` ¹ | Bottom band behind white text (§3.12) |
| `sheen` | white, 45% → 0% | same | 32 dp band just under the surface |
| `heat1..3` | `#E3EFFC` `#B9D8FB` `#7FB6F4` | `#173049` `#1F4673` `#2A62A6` | Month heat-map steps (then `accent` for "goal met") |

**Shadows** (CSS-style: x y blur color)

| Token | Light | Dark |
|---|---|---|
| `shadowCard` | `0 1 2 rgba(15,26,36,0.04)` + `0 10 28 rgba(15,26,36,0.06)` | `0 1 2 rgba(0,0,0,0.30)` + `0 10 28 rgba(0,0,0,0.35)` |
| `shadowButton` | `0 8 20 rgba(31,106,208,0.28)` | `0 8 20 rgba(0,80,200,0.35)` |
| `shadowSegment` | `0 1 3 rgba(15,26,36,0.12)` | `0 1 3 rgba(0,0,0,0.45)` |
| `shadowSheet` | `0 -10 40 rgba(15,26,36,0.18)` | `0 -10 40 rgba(0,0,0,0.50)` |
| `shadowToast` | `0 12 28 rgba(0,0,0,0.30)` | same |

**Match my wallpaper colours** (Settings, off by default). When on, the whole palette follows the wallpaper (the system tonal palettes `system_accent1_*` and `system_neutral2_*`): the accent family, the water, the heatmap, the background and its glow, each at the same tone step as the ocean palette (for example `waterDeep` is tone 40 in light and 30 in dark), so contrast holds. Only status colors (good, warn, danger) keep their meaning. The resulting `accentText` must still pass 4.5:1 on `glass`, and white text must pass 4.5:1 on `waterDeep`; if not, it's adjusted step by step until it does. (Changed at your request: the first version kept the water blue.)

**Measured contrast** (WCAG, glass composited over the background):

| Pair | Light | Dark |
|---|---|---|
| `ink` on glass card | 16.9 | 13.5 |
| `ink2` on glass card / on background | 5.4 / 4.9 | 6.3 / 7.4 |
| `accentText` on glass / on `accentSoft` | 5.5 / 4.8 | 7.2 / 5.6 |
| `good` on `goodSoft` | 4.9 | 6.2 |
| `warnInk` / `warnSub` on banner | 8.2 / 6.4 | 9.9 / 8.1 |
| `danger` on glass | 5.2 | 6.6 |
| white on `button` | 5.2 | 4.6 |
| white on `waterDeep` (white 92% for the sub-line) | 5.8 (5.2) | 8.4 |

### 2.2 Typography

**Font:** Inter, variable (`wght` 100–900 and `opsz` 14–32), bundled under OFL 1.1 in `res/font`, with the license in `assets/licenses/`. It replaces Roboto Flex (D-37). Subset it to Latin, Latin-1 Supplement and Latin Extended-A to keep the APK small.

- **Numbers** that change in place (intake, amounts, times, stats) use tabular figures (`fontFeatureSettings = "tnum"`), so digits don't shift while they animate.
- **Optical size:** sizes of 20 sp and up set `opsz` to 32. Smaller sizes leave it on auto.

| Style | Size / line height | Weight | Tracking | Used for |
|---|---|---|---|---|
| `display` | 60 / 60 | 650 | −0.04 em | Home intake number (tnum) |
| `amount` | 56 / 56 | 650 | −0.04 em | Big amount in Add drink, Edit drink, onboarding goal (tnum) |
| `stat` | 34 / 40 | 650 | −0.03 em | Dashboard headline figure (tnum) |
| `title1` | 30 / 36 | 650 | −0.03 em | Onboarding headlines |
| `title2` | 28 / 34 | 650 | −0.025 em | Screen titles, Home greeting, alert title |
| `title3` | 22 / 28 | 650 | −0.02 em | Stat values, time values (tnum) |
| `headline` | 20 / 26 | 650 | −0.02 em | Sheet titles, time-range values; Home "500 ml to go" uses 600 |
| `heading` | 17 / 22 | 650 | 0 | Card headings ("Your usual glass", "One thing to check") |
| `button` | 17 / 22 | 600 | 0 | Primary button label (the alert's buttons: 18 / 24) |
| `option` | 16 / 22 | 650 | 0 | Option-card titles (style picker, goal card); pause options use 600 |
| `rowTitle` | 15 / 20 | 650 | 0 | Setting and permission row titles |
| `body` | 15 / 22 | 400 | 0 | Paragraphs, list row text |
| `bodyStrong` | 15 / 20 | 600 | 0 | Feature titles, field labels ("When", "Time" use 550) |
| `callout` | 14 / 20 | 400 | 0 | Descriptions under titles, summaries |
| `label` | 14 / 20 | 550 | 0 | Chips and segments; selected: 650 |
| `caption` | 13 / 18 | 500 | 0 | Dates, "Today", row times |
| `captionStrong` | 13 / 18 | 600 | 0 | Badges, status text ("All set") |
| `section` | 13 / 18 | 650 | 0 | Settings group headers |
| `micro` | 12 / 16 | 500 | 0 | Field captions ("From", "To"), chart labels |
| `tag` | 11 / 14 | 600 | 0.01 em | "Recommended", tab labels (500 unselected, 600 selected), chart axes |

Weights like 550 and 650 are possible because Inter is variable. Build every style with `FontVariation.Settings(weight(w), Setting("opsz", …))`.

### 2.3 Shape

Corners are smooth (continuous) rounded rectangles. Nested shapes follow **inner = outer − padding**: a 44 dp segmented track (radius 22) with 4 dp padding holds segments with radius 18.

| Token | Radius | Used for |
|---|---|---|
| `xs` | 4 | Legend dots, thin bars, slider ticks |
| `s` | 10 | Week chart bars (top corners), day badges |
| `m` | 12 | Badges, 36 dp icon tiles, the "+250 ml" chip |
| `l` | 16 | Tips and callouts, small buttons inside 20-radius groups |
| `row` | 20 | Banners, toast, list rows, segmented groups |
| `cardS` | 22 | Stat tiles, rows with icons |
| `card` | 24 | List cards (History days, Settings groups) |
| `cardL` | 28 | Large cards (schedule, charts) |
| `hero` | 32 | Home water card; sheet top corners |
| `full` | height / 2 | Buttons (56 → 28, 60 → 30, 48 → 24), chips, tab bar (72 → 36) |

**Shapes that morph** (the only ones):

- **I drank** on the alert: the 60 dp pill becomes a 60 dp circle holding a check after logging (§4.4, A3).
- **Allow / Check** on onboarding permissions: the pill button becomes the shorter "Allowed" status pill with a check (O4).
- **"%" badge → "Done" badge** on Home: its width resizes to fit the new text (H6).

### 2.4 Spacing and layout

- **Base unit:** 2 dp. Scale: `2, 4, 6, 8, 10, 12, 14, 16, 20, 24, 32, 48`.
- **Page:** 20 dp side gutters. Content starts 16 dp below the status bar inset; the canvas uses 60 dp from the top of an 844 dp phone. Sections are 16 dp apart.
- **Cards:** 16–18 dp padding (hero card: 22 dp sides, 20 dp top and bottom). Grids have 12 dp gaps.
- **Tab bar:** floats 16 dp above the gesture inset, 358 × 72 dp on phones (full width minus 2 × 16 dp), 8 dp inner padding. Screen content gets bottom padding of 72 + 16 + 16 dp so nothing hides under it.

**Control heights:**

| Control | Height |
|---|---|
| Primary button | 56 |
| Alert buttons | 60 |
| Secondary pill | 48 |
| Banner action | 40 |
| Quick-amount chips | 44 |
| Option chips | 40 |
| Filter pills | 32–36 |
| Toast | 56 |
| Switch | 28 × 48 |

**Touch targets:** at least 48 × 48 dp everywhere. Chips and pills drawn smaller than 48 dp keep their drawn size but get a 48 dp touch area (`minimumInteractiveComponentSize` or equivalent padding). Adjacent targets must not overlap.

### 2.5 Elevation and glass

There are no elevation levels. Depth comes from four things:

1. Glass fill plus the 1 dp `edge` border.
2. A shadow token (§2.1), drawn with `Modifier.dropShadow(shape, Shadow(…))`.
3. Progressive blurred edges where content scrolls underneath: under the status bar (20 dp) and in a band at the bottom (40 dp) that the tab bar sits on, so the bar needs no blur pass of its own. Each is the platform's uniform blur faded toward the content by a mask, which looks progressive at a fraction of the cost of a gradient blur shader. Blur runs at a quarter of the resolution, draws only what's under it, and is off when Android turns window blurs off (low-end phones, heat, battery saver, or the developer setting). Built in `designsystem` as `Backdrop` with `Modifier.backdropSource` and `Modifier.backdropBlur`: the background and screens are recorded into a `GraphicsLayer`, and that layer is drawn blurred behind the bar with a `BlurEffect` (available on every supported API, since minSdk is 31). Sheets (97% opaque, in their own window) and the solid toast skip it, since a blur would not show; elsewhere the background is a smooth gradient.
4. Stacking order: background < cards < tab bar < toast < scrim < sheet < dialogs.

**Fallback:** in battery saver mode, when blur can't be used, and in Robolectric screenshots, the tab bar uses `glassStrong` without blur.

---

## 3. Components

Every component lives in `designsystem`. Each is stateless, previewable in light and dark, and handles press, focus, disabled and TalkBack states.

| # | Component | Anatomy and rules |
|---|---|---|
| 3.1 | `PrimaryButton` | 56 dp pill, `button` fill, white `button` text, `shadowButton`, optional leading icon (20 dp). Disabled: 40% opacity, no shadow. One per screen. |
| 3.2 | `GlassButton` | 44–48 dp pill, `glass` fill, `edge` border, `ink` text. For secondary actions (quick amounts, "Other", "Pause today"). |
| 3.3 | `TextButton` | `accentText` text, no fill, 48 dp touch height. For "Skip for now", "Change schedule instead", "Details". `danger` variant for destructive actions. |
| 3.4 | `ChipGroup` | Single-select chips (glass sizes, intervals, snooze lengths). Unselected: `glass` + `edge`, `ink` 550. Selected: `accentSoft` fill, `accentText` 650. Optional "Custom" chip at the end. |
| 3.5 | `SegmentedControl` | `fill` track (radius 22 or 20), 4 dp padding. The selected segment is `surface` with `shadowSegment`. Used for units, theme, Week/Month/All time. |
| 3.6 | `Switch` | 48 × 28 dp. Off: `switchOff` track, white thumb. On: `accent` track. The whole row is the touch target and toggles it. |
| 3.7 | `DayToggles` | Seven 40 dp circles (M T W T F S S). Selected: `accent` fill, white letter. TalkBack reads full day names. |
| 3.8 | `Stepper` | Big `amount` number with − and + round glass buttons (44 dp drawn, 48 dp touch). Step is 250 ml for the goal and 50 ml for drinks. Long-press repeats after 400 ms, then every 80 ms. TalkBack: "Increase goal by 250 ml". |
| 3.9 | `AmountSlider` | 50–1,000 ml, snaps to 50 ml, `track` with an `accent` fill, 28 dp white thumb with `shadowSegment`. End labels "50 ml" and "1,000 ml". TalkBack adjusts in 50 ml steps. |
| 3.9b | `TimeWheel` | Bottom sheet with two wheels (hour, minute in 5-minute steps; an AM/PM wheel when the phone uses 12-hour time). The selected row sits in an `accentSoft` band (radius 16) and uses `amount`-weight 34 sp; neighbors fade to 70% and 35%. Under it: "Common times" chips and PrimaryButton "Set 07:30". "Type a time" swaps the wheels for two number fields (also the TalkBack-friendly path). Canvas: "Reminders · Pick a time". |
| 3.10 | `TimeRangeBar` | A 24 h bar (00 06 12 18 24) with the active window filled in `accentSoft` and two time buttons ("From 07:30", "To 22:30") that open the time picker. Overnight windows wrap. |
| 3.11 | `GlassCard` | `glass` + `edge` + `shadowCard`, radius `cardS` / `card` / `cardL`. Optional header (`heading`) and trailing link. |
| 3.12 | `WaterCard` (the vessel) | The Home hero card: 350 × 320 dp (288 when a banner shows), radius 32. Layers from back to front: glass card, back wave (`water1` 35%), front water (gradient `water1 → water2 → water3` from the surface down, blending into `waterDeep` over the card's bottom 112 dp), sheen band, AGSL caustics (API 33+), text, droplets. The water only rises below the top **118 dp text zone**, so the big number always sits on glass. The bottom text turns white once at least 70 dp of water is under it. |
| 3.13 | `WaterOrb` | The alert's vessel: a 232 dp glass circle with the same water layers clipped to a 212 dp circle, a radial sheen, and the glass amount ("250 ml") in white `title2`. |
| 3.14 | `Banner` | Radius 20, `warnBg` + `warnBorder`, 20 dp icon, title (14 / 600 `warnInk`), optional body (13 `warnSub`), trailing 40 dp `button` pill ("Resume", "Fix"). At most one at a time. |
| 3.15 | `UndoToast` | 56 dp, radius 20, `toast` fill, `shadowToast`, white text ("Added 250 ml") plus an "Undo" text button in `#9FCBFF`. Sits 16 dp above the tab bar. Timeout: `AccessibilityManager.getRecommendedTimeoutMillis(5000, CONTROLS or TEXT)`. Swipe down to dismiss. |
| 3.16 | `Sheet` | Bottom sheet: `sheet` fill, top radius 32, `shadowSheet`, a 36 × 4 dp `handle`, title (`headline`) with a close button. Scrim behind. Dismissed by drag, close, scrim tap or Back. |
| 3.17 | `TabBar` | Floating glass pill with the backdrop blur (§2.4). Four 24 dp icons with `tag` labels: Home, Dashboard, History, Settings. The selected tab gets an `accentSoft` pill (radius 28) and `accentText`; the rest use `ink2`. |
| 3.18 | `NavigationRail` | Expanded widths (§11): the same items, vertical, in a glass column (no blur: content never scrolls under it). |
| 3.19 | `Badge` | Radius 12, `captionStrong`, `accentSoft` / `accentText` or `goodSoft` / `good`. |
| 3.20 | `SettingRow` | 56 dp minimum. Optional 36 dp icon tile (radius 12), title (`rowTitle`), subtitle (`callout`, `ink2`), trailing value, chevron, switch or status. |
| 3.21 | `StreakDots` | Seven 8 dp dots: `accent` = goal met, `track` = not met, an outlined dot for today. |
| 3.22 | `WeekChart` | Seven bars (radius 10 on top) in `accent`; days under the goal at 45% opacity. A dashed goal line labeled "Goal 2,000". Press-and-drag scrubs a label ("Wed · 2,300 ml"). Draws in (§4.4, D1). |
| 3.23 | `MonthHeatmap` | A Monday-first grid of 40 dp day cells. Fill steps `heat1..3` by share of goal; `accent` with a white day number = goal met. Today is ringed. Legend "Less → More, Goal met". |
| 3.24 | `HourChart` | A smooth area chart over 07–22 h, `accent` line with an `accentSoft` fill. The caption names the top two hours. |
| 3.25 | `OutcomeBar` | One stacked bar: Drank (`accent`), Snoozed (`water1`), Missed (`track`), with counts underneath. |
| 3.26 | `DigitCounter` | A text block whose changed digits roll (§4.4, H4). Used for every live number. |

---

## 4. Motion

### 4.1 Principles

- **Physical and calm.** Springs, not fixed durations, so every animation can be interrupted and retargeted (tap Log three times quickly and the water keeps rising smoothly).
- **Restrained bounce.** UI motion barely overshoots (damping 0.9). Only water and two tiny pops use a softer spring.
- **Color and opacity never bounce** (damping 1.0).
- **Short.** UI motion settles within about 500 ms. The goal celebration (about 1.4 s, once a day) is the only longer moment.
- **Only the water moves on its own.**

### 4.2 Motion tokens

Spring values are taken from Material's published motion schemes. We use their numbers, not their components.

| Token | Damping | Stiffness | Source | Used for |
|---|---|---|---|---|
| `spatialFast` | 0.9 | 1400 | Standard scheme, fast spatial | Press feedback, switch thumbs, chip and segment indicators |
| `spatial` | 0.9 | 700 | Standard scheme, default spatial | Sheets, banners, cards, list reflow, screen transitions, digit rolls, chart bars |
| `spatialSlow` | 0.9 | 300 | Standard scheme, slow spatial | Large layout changes (hero card height, onboarding → Home) |
| `water` | 0.8 | 200 | Expressive scheme, slow spatial | Water level changes. About 1.5% overshoot, which reads as liquid settling. |
| `pop` | 0.6 | 800 | Expressive scheme, fast spatial | Only the "+250 ml" chip and today's streak dot |
| `effectsFast` | 1.0 | 3800 | Effects (both schemes) | Pressed overlays, fast fades |
| `effects` | 1.0 | 1600 | Effects | Color changes, crossfades |
| `effectsSlow` | 1.0 | 800 | Effects | Scrims, chart line draw-in, alert background |

**Non-spring curves**, for animations that are time-based by nature:

| Token | Value | Used for |
|---|---|---|
| `easeEmphasized` | cubic-bezier(0.2, 0, 0, 1) | Shimmer sweep (goal celebration) |
| `linear` | — | Wave phase loops |
| `decay` | exponential, time constant 0.9 s | Wave "splash energy" after a log |

Every value marked *tunable* below is exposed in the Design Lab (§4.6). The numbers here are starting points.

### 4.3 Reduced motion

- **Reduced motion is on** when the system's animator duration scale is 0 (Settings › Accessibility › Remove animations). It's read from `Settings.Global.ANIMATOR_DURATION_SCALE` and observed with a `ContentObserver`, then exposed as `LocalReducedMotion`.
- **When it's on:**
  - Spatial movement snaps to its end.
  - Color and opacity changes stay but use `effectsFast` (a crossfade still helps people notice the change).
  - Loops show a still frame.
  - Tilt, particles and staggers are off.
  - Screen transitions become crossfades.
- **Battery saver:** caustics and tilt slosh are off; waves keep moving.

Each animation below lists its reduced-motion behavior.

### 4.4 Animation inventory

**Home**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| H1 | Water surface | Always, while Home is visible | Front and back waves drift sideways. Front: `4·sin(kx + ωt) + 2·sin(2.3kx − 1.6ωt)` dp, with k = 2π / card width and a 6 s period. Back: same shape 8 dp higher, phase +1.9 rad, 8 s period. | `linear` loop, read in the draw phase. Pauses when Home is off-screen or the app is in the background. *Tunable* amplitude and period. | Still frame |
| H2 | Caustics | Always, API 33+ | Soft light pattern inside the water, white at 6% (light) / 8% (dark), drifting slowly | AGSL `RuntimeShader`, time uniform from the same frame clock as H1 | Off (also off in battery saver and on API 31–32) |
| H3 | Tilt slosh | Device tilt, while Home is visible | The surface tilts to stay level with the world, up to ±8°, then sloshes back | Rotation-vector sensor at `SENSOR_DELAY_GAME`, low-pass α = 0.15; the angle follows a spring (damping 0.35, stiffness 50). *Tunable.* Sensor unregistered when not visible. | Off |
| H4 | Digit roll | Any live number changes (intake, %, amounts, stats) | Each changed digit slides out and the new one slides in (up when the number grows, down when it shrinks), moving 60% of the line height, with a fade. Width changes (950 → 1,200) resize smoothly. | `spatial` for movement and width, `effects` for fade. Tabular figures. | Crossfade (`effectsFast`) |
| H5 | Log a drink | Tap Log, a quick amount or Add | 1) Level rises to the new value. 2) Splash energy boosts wave amplitude ×2.5, then decays. 3) Seven droplets (2.5–4 dp, `water1` 90%) leap from the surface near the center (±30 dp): 180–260 dp/s upward, ±35°, gravity 900 dp/s², fading over the last 40% of their life (≤ 700 ms). 4) The "+250 ml" chip pops in by the surface. 5) The intake rolls (H4). 6) The Undo toast slides in (H8). | 1) `water`. 2) `decay`. 3) Simple physics per frame. 4) `pop` (scale 0.6 → 1) plus `effectsFast` fade; after 900 ms it floats up 12 dp and fades (`effects`). *Tunable* droplet count, speed, gravity. | Level and number change with a crossfade; no splash, droplets or float |
| H6 | Goal reached | The first log of the day that reaches the goal, or the first Home visit after the goal was reached from a notification. Once per day (`lastCelebratedEpochDay`). | t = 0: water rises to full (H5 without droplets). t = 250 ms: a diagonal light band (white 35% → 0) sweeps the water left to right in 900 ms. t = 300 ms: twelve droplets burst outward from the badge (24–56 dp, fade within 700 ms); the badge changes "100%" → "Done" (text crossfade, `accent` → `good`, width resizes). t = 450 ms: the stats grid fades out and the "Goal reached" card rises 12 dp into place. Today's streak dot fills. | Sweep: `easeEmphasized`. Badge: `effects` + `spatial`. Card: `spatial` + `effects`. Dot: `pop`. Haptics: §5. Total ≈ 1.4 s. | Water and badge crossfade, the card appears, one Confirm haptic |
| H7 | Undo | Tap Undo on the toast | The level falls back, the number rolls down, the toast slides away | `water`, H4, `spatial` | Crossfade |
| H8 | Undo toast | After any log or delete | Slides up 16 dp and fades in; leaves the same way after the timeout or a swipe down | `spatial` + `effects` | Fade only |
| H9 | Banner in and out | Paused or attention state starts or ends | The banner expands from 0 height and fades in; the hero card's height animates 320 ↔ 288 | Height: `spatialSlow`. Fade: `effects` | Crossfade, no height animation |
| H10 | Catch-up on open | Home appears and intake changed while it was hidden (for example, Drank from a notification) | The water starts at the last shown level and rises to the current one after a 150 ms pause | `water` | Shows the current level directly |
| H11 | Text over water | The water crosses the bottom text | The bottom text changes from `ink` to white | `effects` color | Same |

The next-reminder countdown ("in 1 h 12 min") updates once a minute with no animation, to keep Home calm.

**Sheets and controls**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| S1 | Sheet open | Open Add drink, Edit drink or Pause | Sheet slides up from below; scrim fades in | `spatial`; scrim `effectsSlow` | Fade in place |
| S2 | Sheet dismiss | Drag, close, scrim or Back | Follows the finger 1:1. On release it closes if dragged past 25% of its height or flung faster than 1,200 dp/s; otherwise it settles back. | `spatial`, starting from the release velocity | Fade out |
| S3 | Predictive back on a sheet | Back gesture in progress | The sheet moves down up to 32 dp and scales to 0.95 as the gesture progresses | Follows gesture progress; `spatial` to commit or cancel | Fade on commit |
| S4 | Press feedback | Finger down on any tappable surface | Scale: buttons 0.96, chips and small buttons 0.95, cards and rows 0.97. Pressed overlay: `ink` 5% (light) / white 6% (dark). No ripples. | `spatialFast`; overlay `effectsFast` | Overlay only |
| S5 | Chip or segment selection | Tap | The selection pill slides to the new item; colors swap | `spatialFast` slide, `effects` color | Color only |
| S6 | Switch | Tap row or switch | The thumb slides; the track color changes; the thumb stretches 24 → 28 dp while pressed | `spatialFast`, `effects` | Instant thumb, color fade |
| S7 | Slider and stepper | Drag or tap | The thumb follows the finger and snaps to 50 ml steps; the amount rolls (H4) | Direct manipulation, `spatialFast` to snap | Same, without the roll |
| S8 | Summary text | A reminder setting changes | The plain-language summary crossfades to its new text | `effects` | Same |
| S9 | Time range | Window start or end changes | The filled part of the 24 h bar slides to its new span | `spatial` | Instant |

**Navigation**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| N1 | Tab switch | Tap a tab | Fade-through: the old screen fades out; the new one fades in while scaling 0.98 → 1. The tab pill slides to the new tab. | Fades `effectsFast` / `effects`, scale `spatial`, pill `spatial` | Crossfade, pill jumps |
| N2 | Push and pop | Open Reminders, Reminder style or Reliability; Back | Shared X axis: the incoming screen slides in 24 dp from the right and fades in; the outgoing screen slides 24 dp left and fades out. Pop reverses it. | Slide `spatial`, fade `effects` | Crossfade |
| N3 | Predictive back | Back gesture on a pushed screen | The current screen scales to 0.92, moves up to 24 dp toward the swipe edge and rounds its corners to 32 dp; the previous screen shows behind it | Follows gesture progress (Nav3 `predictivePopTransitionSpec`); `spatial` to commit or cancel | Crossfade on commit |
| N4 | Shared title | Settings row → Reminders or Reliability | The row's title grows into the screen's large title | `sharedBounds` in a `SharedTransitionLayout`, `spatial` | Crossfade |
| N5 | Shared drink | History row → Edit drink | Not built: on phones Edit drink is a sheet in its own window, which a shared element can't cross. The sheet slides up (S1); on wide screens the side pane crossfades. | n/a | Crossfade |
| N6 | Onboarding steps | Continue or Back | Shared X axis as in N2; "1 of 3" crossfades | `spatial`, `effects` | Crossfade |
| N7 | First Home | Finish onboarding | Home's sections (greeting, hero, stats, buttons) rise 12 dp and fade in, 40 ms apart | `spatialSlow` + `effects` | Crossfade |
| N8 | Splash exit | App start | The system splash icon fades and scales to 1.06 | 200 ms via `setOnExitAnimationListener` | Fade only |

**Dashboard and History**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| D1 | Week bars | First show in a session, or week change | Bars grow from the baseline, 30 ms apart left to right; the goal line fades in afterwards. On a week change, bars resize from old to new heights without the stagger. | `spatial`; line `effects` | Final state |
| D2 | Scrub | Press and drag on the week chart | The touched bar brightens; the value label follows the finger | Color `effectsFast`, label `spatialFast` | Same |
| D3 | Month heat map | First show, or month change | Cells fade in row by row, 20 ms apart; a month change crossfades | `effects` | Final state |
| D4 | Hour chart | First show | The line draws in left to right, then the fill fades in | `effectsSlow` on a 0 → 1 progress (no overshoot, so the line never overruns) | Final state |
| D5 | Outcome bar | First show | Segments grow from the left | `spatial` | Final state |
| D6 | Period switch | Week / Month / All time | Content fades through; numbers roll (H4) | `effects` | Crossfade |
| L1 | History entrance | First show in a session | The first 8 rows rise 8 dp and fade in, 25 ms apart; the rest appear at once | `spatial` + `effects` | None |
| L2 | Swipe to delete | Swipe a row left | The row follows the finger and reveals a 96 dp Delete button. Past 40% of the width, release deletes: the row slides out, the gap closes and the Undo toast appears. Otherwise it settles open or closed. | `spatial` from release velocity | Same, without slide-out |
| L3 | Row changed | Save in Edit drink | The changed row flashes `accentSoft` for 600 ms; the day total rolls | `effects` | Same |

**Full-screen alert**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| A1 | Arrive | Alert shown | The background fades in; the orb's water rises from empty to today's level; the title, subtitle and buttons rise 16 dp and fade in, 60 ms apart | Background `effectsSlow`; water `water`; content `spatial` + `effects` | Crossfade |
| A2 | Idle | While shown | Orb waves as in H1, but slower (9 s period) | `linear` | Still frame |
| A3 | I drank | Tap | The orb rises by the glass amount; the button morphs into a 60 dp circle with a check that draws itself in; after 700 ms the screen fades out and closes | `water`; morph `spatial`; check `effects` progress; exit `effects` | Check appears, then a fade-out |
| A4 | Snooze | Tap a snooze length | The chosen chip fills; content slides down 16 dp and fades out; the screen closes | `spatialFast`, `spatial` + `effects` | Fade-out |

**Onboarding**

| ID | Animation | Trigger | What moves | Spec | Reduced motion |
|---|---|---|---|---|---|
| O1 | Welcome | First show | The water card idles (H1); the three feature rows rise and fade in, 60 ms apart | `spatial` + `effects` | Static |
| O2 | Goal stepper | − / + | The amount rolls (H4); the "8 glasses of 250 ml" caption crossfades | H4, `effects` | Crossfade |
| O3 | Reminder window | Times or interval change | Same as S8 and S9 | — | — |
| O4 | Permission granted | Return from the system screen with access granted | The "Allow" pill morphs into a shorter "Allowed" status pill with a check (`goodSoft` / `good`) | Width `spatial`, colors `effects` | Crossfade |

### 4.5 Performance rules

- Animated values are read in the draw or layout phase (`graphicsLayer {}`, `drawBehind`, lambda `offset {}`) so per-frame motion never recomposes.
- `Path`, `Paint`, shaders and particle arrays are remembered; nothing is allocated per frame.
- The wave, caustics and particles share one frame clock. They stop when the screen is not `RESUMED`, and the sensor is unregistered at the same time.
- Particles are skipped if the previous frame took longer than 32 ms.

### 4.6 Design Lab

A debug-only screen (debug source set, opened from a debug-only Settings row) that plays each animation on demand:

- **Water:** fill to a chosen level, log splash, goal celebration, undo, and tilt (with on-screen tilt simulation).
- **Controls:** digit roll, press feedback, chips, switch, morphs (I drank, Allowed).
- **Charts:** draw-in for D1, D3, D4 and D5.
- **Screens:** sheet open and close, tab switch, push and pop, predictive back.

Live controls:

- damping and stiffness for each token in §4.2;
- wave amplitude and period;
- droplet count, speed and gravity;
- slosh spring;
- caustic strength;
- reduced-motion and battery-saver toggles;
- a light/dark switch.

A "Copy values" button copies the current numbers so tuned values can be pasted back into `BrimMotion`. Clips recorded with `adb shell screenrecord` go to `docs/design/motion/`.

---

## 5. Haptics

Haptics use Compose's `LocalHapticFeedback` with `HapticFeedbackType` values. They need no `VIBRATE` permission and follow the system's touch-feedback setting.

| Moment | Type |
|---|---|
| Drink logged (Log, quick amount, Add, I drank) | `Confirm` |
| Goal reached (H6) | `Confirm` at t = 0, then two `SegmentTick` at 120 and 240 ms after t = 300 ms |
| Undo | `SegmentTick` |
| Switch on / off | `ToggleOn` / `ToggleOff` |
| Chip, segment, day toggle, snooze length chosen | `SegmentTick` |
| Stepper step, slider passing a 50 ml step | `SegmentFrequentTick` |
| Chart scrub moves to another bar | `SegmentFrequentTick` |
| Swipe-to-delete crosses the delete threshold | `GestureThresholdActivate` |
| Delete or erase confirmed | `Confirm` |
| Permission granted on return | `Confirm` |
| Permission still denied on return; an action fails (for example, restore) | `Reject` |
| Reminder notifications | Channel vibration only (§9). The Alarm channel pattern is `0, 600, 400, 600, 400` ms, looping while insistent. |

Never: haptics on scroll, on screen open, or for anything that happens without a touch (except notification channel vibration).

---

## 6. Icons

- **Custom line icons**, not Material Symbols, drawn on a 24 dp grid: 2 dp stroke (1.75 dp at 18 dp and smaller), round caps and joins, 2 dp corner radius on rectangles. Icon tiles are 36 dp with radius 12.
- **Color:** `ink2` by default, `accentText` when selected or on accent tiles. Status icons use their status color.
- **Set needed:** home, dashboard (bars), history (clock with list), settings (sliders), plus, minus, close, back chevron, forward chevron, check, clock, bell, pause, play, drop, glass, battery, warning triangle, calendar, trash, undo, lock, shield (privacy), download (backup), upload (restore), sun/moon (theme), vibrate, sound.
- **Tab icons:** the selected tab keeps its stroke icon on the `accentSoft` pill. No filled variants, to keep one style.
- **Launcher icon ✎** (canvas "App icon"): a white frosted glass filled to the brim with white-to-pale-blue water, on a `#63B4FB → #1F63C4` diagonal gradient with a soft top-left glow. The glass stays inside the 66 dp safe zone of the 108 dp adaptive layer. It has a monochrome layer for themed icons (Android 13+): the same glass, one color.
- **Notification small icon:** the same glass glyph (outline plus solid water), white on transparent, 24 dp, with no gradients (the system tints it).
- **Splash:** the launcher icon on `#F6FAFD` (light) or `#0B131D` (dark).
- The Step A Material Symbols drawables and Roboto Flex are deleted together with the Step A code.

---

## 7. Copy and tone

**Voice:** a friendly, practical friend. Plain words, short sentences, numbers up front.

**Rules:**

- Use "drink" and "glass", not "hydrate" or "intake" (the word "intake" stays in code only).
- No guilt and no shame: never "You failed" or "You missed your goal". Missing reminders shows up as neutral facts in History.
- No health or medical claims (Play health policy). Don't promise benefits; just remind.
- No exclamation marks in reminders. At most one per screen elsewhere (onboarding finish).
- No emoji.
- Use sentence case everywhere, including buttons.
- Amounts follow the user's unit (ml or fl oz) and locale grouping ("2,000 ml", "67.6 fl oz"). Times follow the system 12/24 h setting.
- Buttons name the action: "Log 250 ml", "Add 400 ml", "Pause", "Fix", not "OK" or "Submit".
- Reminder titles stay under 40 characters so heads-up notifications don't cut them off.

**Greeting:** "Good morning" from 05:00 to 11:59, "Good afternoon" from 12:00 to 17:59, "Good evening" from 18:00 to 04:59.

**Reminder messages.** The title rotates. The body is always the progress line: "1,250 of 2,000 ml today". The pool is chosen by context, in this priority order, and the same title is never used twice in a row.

| # | Context | Title |
|---|---|---|
| 1 | First reminder of the day | Good morning. Start with a glass of water |
| 2 | First reminder of the day | A glass now is an easy start to the day |
| 3 | General | Time for a glass of water |
| 4 | General | Quick water break? |
| 5 | General | A glass of water, whenever you're ready |
| 6 | General | Your next glass is due |
| 7 | General | Time for a short water break |
| 8 | General | No rush. Have a glass when it suits you |
| 9 | General | Water break: 250 ml |
| 10 | On track (≥ expected share of goal for this time) | Nice pace today. Another glass? |
| 11 | On track | You're on track. Time for the next glass |
| 12 | Behind (< 60% of expected share) | Still time to catch up. How about a glass? |
| 13 | Behind | A little behind today. A glass now helps you catch up |
| 14 | One glass or less to goal | Just 250 ml to your goal |
| 15 | One glass or less to goal | One more glass and you're there |
| 16 | Snoozed reminder returns | Here's the reminder you snoozed |
| 17 | Snoozed reminder returns | Ready now? Your glass is waiting |
| 18 | Last reminder of the window (including the snooze "last call") | Last reminder for today |
| 19 | Last reminder of the window | One last glass before the day winds down |
| 20 | Nag round (re-alert) | Still there? A glass of water is due |
| 21 | Nag round | Just checking in about that glass |
| 22 | After two or more missed today | Missed a few? A glass now counts just the same |
| 23 | Goal already reached | Goal done. This one's a bonus |
| 24 | Goal already reached | You've hit your goal. Another glass is optional |

In the table, 250 ml stands for the user's glass size and unit. The full-screen alert always uses #3 as its title, with the body "You're at 1,250 of 2,000 ml today".

**Other key strings** (as in the canvas):

- Toast: "Added 250 ml" · Undo.
- Goal card: "Goal reached" / "7 days in a row. Nicely done." (with a streak of 1: "Nicely done.").
- Paused banner: "Reminders paused until 15:30" (or "until tomorrow" or "until you turn them back on") · Resume.
- Attention banners (one at a time, in this priority order):
  1. Notifications off: "Reminders can't appear" / "Notifications are turned off for Brim." · Fix
  2. Reminder channel off: "Reminders are muted" / "Reminder alerts are turned off in system settings." · Fix
  3. Exact alarms off: "Reminders may come late" / "On-time reminders are turned off." · Fix
  4. Battery restricted: "Reminders may come late" / "Battery is set to Restricted." · Fix
- Confirmation notification: "Logged 250 ml" / "1,500 of 2,000 ml · next at 15:00".
- Delete confirm (Erase all data): "Erase everything?" / "All drinks, reminders and settings on this phone will be deleted. This can't be undone." · Erase / Cancel.

---

## 8. Screens

Measurements match the canvas on a 390 × 844 dp phone. "States" lists every state the screen must handle; the ones drawn in the canvas are marked ✎.

### 8.1 Onboarding · Welcome ✎

- **Layout:** the water card (WaterCard style, idle waves) at the top; title1 "Drink enough water, without thinking about it"; body text; three feature rows (icon tile, bodyStrong title, callout): "Reminders that fit your day", "One tap to log", "Private by design"; then PrimaryButton "Get started" with the caption "Takes about 30 seconds".
- **States:** only one.
- **Interactions:** Get started → Goal. Back leaves the app.

### 8.2 Onboarding · Goal and glass ✎ (1 of 3)

- **Layout:** Back, then "1 of 3"; title1 "Your daily goal"; callout "2,000 ml suits most adults. You can change it anytime."; Stepper (±250 ml, range 500–6,000 ml) with the caption "8 glasses of 250 ml"; card "Your usual glass" with chips 200 / 250 / 330 / 500 (default 250) and "This is what one tap logs."; Units segmented (ml / fl oz); PrimaryButton "Continue".
- **States:** ml or fl oz (all numbers convert; fl oz steps are 8 fl oz for the goal and 1 fl oz for drinks); goal at minimum or maximum (that button disabled).
- **Interactions:** the stepper supports long-press repeat; changing the unit converts the shown values.

### 8.3 Onboarding · Reminders ✎ (2 of 3)

- **Layout:** title1 "When should we remind you?"; two time buttons "I wake up at 07:30" and "I go to bed at 22:30" (title3 values); the TimeRangeBar; "Remind me every" chips 30 m / 1 h / 1.5 h / 2 h / 3 h (default 1 h); the summary "About 15 reminders a day, every hour from 07:30 to 22:30. None while you sleep."; then "How should reminders appear?" with two option cards, Notification (Recommended, preselected) and Alarm, plus the caption "More styles are in Settings."; PrimaryButton "Continue".
- **States:** window shorter than one interval (summary: "1 reminder a day, at 07:30."); overnight window (for example 22:00–06:00, shown wrapping on the bar); Alarm chosen (Permissions then asks for full-screen access).
- **Interactions:** time buttons open the `TimeWheel` sheet ✎; summary crossfades (S8).

### 8.4 Onboarding · Permissions ✎ (3 of 3)

- **Layout:** title1 "Make sure reminders reach you", callout "Three quick steps. You can skip any of them and come back later." Then three rows, each with icon, title, reason and an action or status:
  1. Notifications: "So reminders can appear at all." → **Allowed** or **Allow**
  2. On-time reminders: "Without it, reminders can come several minutes late." → **Allow** (opens the exact-alarm settings page)
  3. Battery settings: "Some phones close apps in the background. We'll show you what to change." → **Check** (opens Reliability tips for the maker)

  Below them, a note: "Full-screen alerts are only needed for the Alarm style. We'll ask if you pick it." (If Alarm was picked, this is a fourth row with **Allow**.) Then PrimaryButton "Finish" and TextButton "Skip for now".
- **States:**
  - Each row: not asked / allowed (status pill, O4) / denied. When denied, the row stays with **Open settings** and the line "You can turn this on in system settings."
  - After two notification denials the system won't ask again, so the button opens app notification settings.
  - API 31–32 has no notification runtime permission, so row 1 shows Allowed (or "Turned off" with Open settings if notifications are blocked).
- **Interactions:** Finish and Skip both go to Home (Skip doesn't change anything; Home's attention banner then explains what's missing).

### 8.5 Home ✎

- **Layout:**
  - Header: `caption` date ("Sunday, 29 November") and `title2` greeting.
  - Optional banner.
  - WaterCard:
    - top left: "Today" plus `display` intake with "ml";
    - top right: badge (75% or Done);
    - bottom: `headline` "500 ml to go" and "Goal 2,000 ml".
  - Two stat tiles:
    - "Next reminder", 15:00, "in 1 h 12 min" (taps open the Pause sheet);
    - "Streak", 6 days, StreakDots.
  - PrimaryButton "Log 250 ml" with a drop icon.
  - A row of GlassButtons: 150 ml, 330 ml, 500 ml, Other.
  - The tab bar.
- **States:**
  - **First day / empty ✎:** 0 ml, a thin water line at the bottom, "2,000 ml to go", the badge reads 0%, streak "Starts today", next reminder at the window start.
  - **Typical / just logged ✎:** the toast shows "Added 250 ml · Undo" and the "+250 ml" chip sits by the surface.
  - **Goal reached ✎:** the badge reads Done in green; bottom text "Goal reached" / "2,000 of 2,000 ml"; the stat tiles are replaced by the goal card ("Goal reached / 7 days in a row. Nicely done." · "Pause today"). Logging still works and the number keeps counting past the goal; the water stays full.
  - **Paused ✎:** banner "Reminders paused until 15:30 · Resume"; the next-reminder tile reads "Reminders · Paused · until 15:30"; hero 288 dp.
  - **Needs attention ✎:** one banner from §7's list with **Fix** (opens Reliability, or the system page directly for notifications); the next tile shows "may be a few min late" for exact alarms or battery.
  - **Reminders off** (master switch): the tile reads "Reminders · Off" and tapping it opens Reminders. No banner, since it was the user's choice.
  - **Outside active hours:** the tile reads "Next reminder · 07:30 · tomorrow".
  - **Over goal:** intake shows the true total (for example 2,450); the badge stays Done.
- **Interactions:**
  - Log, a quick amount or Other → Add drink sheet (H5).
  - Undo (H7).
  - Resume ends the pause at once; the banner leaves (H9).
  - Pull-to-refresh: none (local data is live).
  - Long-press on a quick amount: none in v1 (quick amounts are edited in Settings).

### 8.6 Add a drink (sheet) ✎

- **Layout:** title "Add a drink" with close; the big `amount` with − / + (50 ml steps); AmountSlider 50–1,000 ml; preset chips 100 / 200 / 330 / 400 / 500 / 750; a "When" row showing "Now · 13:48"; PrimaryButton "Add 400 ml" (the label follows the amount).
- **States:** time = now (default) or an earlier time (the row reads "Today · 11:30" or "Yesterday · 21:15"); it can't be in the future; up to 7 days back.
- **Interactions:** tapping When opens the time picker with Today / Yesterday chips. Add closes the sheet and runs H5 on Home. If the time is earlier than the latest drink, the drink still goes in at that time, and History sorts it.

### 8.7 Reminders ✎

- **Layout:**
  - Back + `title2` "Reminders".
  - Status card: "Reminders are on" with a master switch, "Next at 14:30 · in 42 min", the summary sentence and a "Pause" GlassButton.
  - **Schedule card:**
    - "Remind me every" chips 30 min / 1 hour / 1.5 hours / 2 hours / 3 hours / Custom;
    - "Active hours" (From / To + TimeRangeBar);
    - "Days" DayToggles;
    - "Restart after I drink" switch with "When you log a drink, the next reminder moves to a full hour later." (the sentence follows the interval).
  - **"How reminders appear" card:**
    - "Style" row → Reminder style;
    - '"Later" snoozes for' chips 5 / 10 / 15 / 30 min with the caption "You can still pick another length on the full-screen reminder.";
    - "Remind again if I miss one" switch with "Up to 2 more times, 15 min apart, only during active hours.";
    - "Bring it back if I swipe it away" switch with "Up to 3 times, so a stray swipe doesn't lose it." Shown only for the two sticky styles (D-27);
    - "Sound and vibration" with "Alarm sound" (system ringtone picker; "Used by the Alarm style · Default") and a "Vibrate" switch.
  - Footer status row: "Reminders are set up to arrive on time · Details" → Reliability.
- **States:**
  - On / off: when off, the status reads "Reminders are off" and the schedule cards dim to 50% but stay editable.
  - Paused: the status reads "Paused until 15:30" and the button becomes "Resume".
  - Footer: everything fine (good check) or a problem (warn icon: "Reminders may come late · Fix").
  - Custom interval: chip reads "Every 45 min" (minimum 15 min, D-29).
  - Non-default sound chosen: the row shows its name.
- **Interactions:** every change saves at once and reschedules; the summary crossfades (S8); there's no Save button.

### 8.8 Pause reminders (sheet) ✎

- **Layout:** title "Pause reminders", callout "You can resume anytime from Home."; three large option rows: "For 1 hour · Back at 14:48", "Until tomorrow · Back at 07:30 on Monday", "Until I turn them back on · No reminders until you resume"; TextButtons "Change schedule instead" (→ Reminders) and "Cancel".
- **States:** "Until tomorrow" names the next active day (it skips days that are turned off).
- **Interactions:** tapping an option pauses, closes the sheet and shows the Paused Home state with H9.

### 8.9 Reminder style ✎

- **Layout:** Back + `title2` "Reminder style", callout "Choose how strongly Brim gets your attention. Every style lets you log a glass right from the reminder." Five radio cards:
  1. **Notification** (Recommended): "A banner with Drank and Later. Swipe it away to skip."
  2. **Stays until you answer:** "Stays in your notifications until you tap Drank or Later."
  3. **Stays and nudges:** "Stays, and pops up again every 15 minutes until you answer."
  4. **Full screen:** "Opens over the lock screen, like an incoming call." · Needs one permission
  5. **Alarm:** "Full screen with sound and vibration until you respond. Stops by itself after 2 minutes." · Needs one permission

  Footer: "Reminders only appear during your active hours, whichever style you pick."
- **States:**
  - Full-screen permission granted: the "Needs one permission" tag disappears.
  - Permission denied after trying: the card shows "Without permission this works like 'Stays and nudges'." with an **Allow** link, and stays selectable (D-15).
- **Interactions:** selecting Full screen or Alarm without the permission shows a one-line reason sheet ("To open over the lock screen, Brim needs permission to show full-screen alerts.") · Continue → the system page; on return, O4 or `Reject` haptic.

### 8.10 Dashboard · Week ✎

- **Layout:**
  - `title2` "Dashboard"; segmented Week / Month / All time.
  - Period stepper "This week · 23–29 Nov" with ‹ ›.
  - Hero card: "Daily average", `stat` "2,010 ml", "Goal hit 6 of 6 days", WeekChart with goal line and scrub label.
  - Tiles: Current streak 6 days, Best streak 14 days, Time to respond 3 min avg, Snoozes per reminder 0.2.
  - Reminders card: "98 this week" plus OutcomeBar (Drank 71, Snoozed 17, Missed 10).
  - "When you drink" card: HourChart, "Most often around 10:00 and 15:00".
- **States:**
  - Current week: future days show empty outlined bars.
  - Past week: › enabled.
  - **First days ✎** (under 3 days of data): the average shows "—" with "shows after 3 days"; only days with data get bars; an `accentSoft` callout says "Your stats fill in as you use Brim. Averages and streaks appear after 3 days."; the tiles show what's already known (Today, Yesterday, Reminders so far, Streak "—").
  - No reminders in the period: the Reminders card reads "No reminders this week."
- **Interactions:** ‹ › and horizontal swipe change the week (D1 resize); scrub (D2); TalkBack reads each bar ("Wednesday, 2,300 ml, goal met").

### 8.11 Dashboard · Month ✎

- **Layout:** the same header; "November 2026" with ‹ ›; card "Goal hit 19 of 28 days · 68%" with MonthHeatmap and legend; tiles: Daily average 1,860 ml, This month 53.9 L, Best day 2,650 ml · Tue 17 Nov, Reminders answered 88% · "drank or snoozed".
- **States:** current month (future days blank); a month before the first use (cells hidden, "Brim started on 23 Nov"); a goal changed mid-month (each day is judged against the goal in effect that day).
- **Interactions:** tapping a day shows a small label with that day's total (no navigation in v1).

### 8.12 Dashboard · All time ✎

- **Layout:** the same header. Hero card "Since 12 June 2026" with `stat` "309 L" and "in 171 days", a selected-month chip ("Sep · 2,040 ml"), and a monthly bar chart (average per day, months under goal at 45%, dashed goal line). Six tiles: Days tracked, Goal hit, Best streak, Best day, Time to respond, Reminders answered. A "Daily goal" card lists each goal and its dates ("2,000 ml · since 3 Sep 2026", "1,800 ml · 12 Jun – 2 Sep") with "Each day counts against the goal it had at the time."
- **States:** under one month of data: a single bar and the caption "More to show after your first month."

### 8.13 History ✎

- **Layout:** `title2` "History", callout "Tap a drink to change it. Swipe left to delete." One card per day, newest first: header (Today / Yesterday / weekday + date, total "1,250 of 2,000 ml", badge 63% or Goal met), then rows. A row has a time, an icon tile, a title and a subtitle:
  - **Drink:** filled drop tile, "420 ml", "Added by you" or "From a reminder".
  - **Reminder event:** outlined bell tile in `ink2`: "Missed reminder · No response", "Reminder snoozed · Later · 10 min".

  Drank reminders appear only as their drink ("From a reminder").
- **States:**
  - **Empty ✎:** a frosted glass with a little water, "No drinks yet", "Log one from Home and it shows up here, together with your reminders.", and a GlassButton "Log 250 ml" that logs right there.
  - **Day with only reminder events.**
  - **Swiped row ✎:** the Delete button is revealed.
  - **Long history:** paged by day (Paging is not needed; days load lazily via `LazyColumn` with day keys).
- **Interactions:** tap a drink → Edit drink (N5); swipe left → delete (L2) with Undo; reminder rows aren't tappable.

### 8.14 Edit drink (sheet) ✎

- **Layout:** title "Edit drink" with close; `amount` "330 ml" with − / + (50 ml); rows "Time 09:15" and "Day Today" (each opens a picker); PrimaryButton "Save"; danger TextButton "Delete drink".
- **States:** a drink from a reminder (its link to the reminder stays when edited); no changes made (Save disabled).
- **Interactions:** Save → L3; Delete closes the sheet, removes the row and shows Undo.

### 8.15 Settings ✎

- **Layout:** `title2` "Settings", then section headers (`section`) and cards:
  - **Reminders:**
    - "Reminders · On · every hour, 07:30–22:30" → Reminders;
    - "Reliability · Check that reminders arrive on time · All set" (or a warn status) → Reliability.
  - **Goal and drinks:**
    - Daily goal 2,000 ml (opens a stepper sheet);
    - Usual glass "What one tap logs" 250 ml;
    - Quick amounts 'Buttons under "Log" on Home' 150 · 330 · 500 (sheet with three amount pickers);
    - Units ml / fl oz.
  - **Appearance:** Theme Automatic / Light / Dark; switch "Match my wallpaper colours · Use your phone's colours instead of ocean blue".
  - **Your data:**
    - "Save a backup · Export everything to a file" (opens the system file picker);
    - "Restore from a backup · Replaces what's on this phone" (opens a confirmation first);
    - "Erase all data" in `danger`.
  - **About:** "Privacy · Your data never leaves this phone" (in-app privacy screen, D-34); open-source licenses; Version 0.1.0.
- **States:**
  - Reliability: All set (good) or "1 issue" (warn).
  - Backup in progress (row shows a small spinner) / done (toast "Backup saved") / failed (toast "Couldn't save the backup. Try another folder.").
  - Restore validation failed: "This file isn't a Brim backup."
- **Interactions:**
  - Changing the goal applies from today (past days keep their goal).
  - Erase asks for confirmation (§7), then returns to Welcome.

### 8.16 Reliability ✎

- **Layout:**
  - Back + `title2` "Reliability".
  - A summary card: when there's a problem, "One thing to check / Your phone may delay reminders to save battery. Fixing it takes one tap." with the affected row highlighted; when all is well, "All set / Reminders are set up to arrive on time."
  - Status rows (title, explanation, status or Fix):
    - Battery ("Set to 'Restricted'. Reminders can be late." · Fix);
    - Notifications (On);
    - On-time reminders ("Reminders ring at the exact minute" · On);
    - Reminder sounds and banners ("All reminder types are turned on" · On);
    - Full-screen alerts ("Only needed for Full screen and Alarm styles" · Not needed / On / Fix).
  - Maker tips card ("Tips for Samsung phones…" with numbered steps and "Open battery settings"). Tips exist for Samsung, Xiaomi, OnePlus, Oppo / Realme, Vivo, Huawei / Honor and Google; hidden for unknown makers.
- **States:**
  - Every row: on / off / not needed.
  - Several problems: "2 things to check".
  - Statuses re-check on `ON_RESUME`, so returning from system settings updates them, with O4 on the fixed row.
- **Interactions:** each Fix opens the exact system page (app notification settings, channel settings, exact-alarm page, battery page) per D-14 / D-15.

### 8.17 Full-screen alert ✎ (Directions page, "Glass · Reminder")

- **Layout:**
  - Top: "Reminder · 13:48" pill.
  - WaterOrb 232 dp showing today's level and the glass amount "250 ml".
  - `title2` "Time for a glass of water"; `body` "You're at 1,250 of 2,000 ml today".
  - At the bottom:
    - PrimaryButton (60 dp) "I drank";
    - GlassButton "Snooze for 10 min" (default snooze);
    - a chip row 5 / 10 / 15 / 30 min (picking one snoozes at once).
- **States:**
  - Alarm style: a small "Alarm" pill next to the time and a sound icon; it stops ringing on any action, or by itself after the timeout.
  - Last call (snooze clamped to the window end): the snooze button reads "Remind me at 22:30".
  - No snooze possible (window ends within a minute): only "I drank" and "Not now".
  - Over the lock screen: the activity shows without unlocking; I drank doesn't need an unlock.
- **Interactions:** A1–A4. Back counts as Later with the default snooze (D-25). Swipe-to-confirm is not planned; two large buttons are clearer.

### 8.18 Lock screen and notifications ✎

See §9. The canvas's Notifications frame shows the heads-up notification, the sticky notification and the confirmation.

---

## 9. Notifications

Shared by every style:

- **Small icon:** the drop silhouette (§6).
- **Color:** `setColor(#1F6AD0)` (the system adapts it in dark mode).
- **App name:** Brim.
- **Category:** `CATEGORY_REMINDER`; `CATEGORY_ALARM` for the Alarm style.
- **Title** from §7, body "1,250 of 2,000 ml today".
- **Actions:**
  - **Drank 250 ml** (broadcast, logs the usual glass);
  - **Later · 10 min** (broadcast, default snooze).
- **Tapping the body** opens Home.
- **Visibility:** `VISIBILITY_PUBLIC` with the same content (it holds nothing private), so it shows fully on the lock screen.
- **After Drank or Later:** the reminder is replaced by a silent confirmation, "Logged 250 ml / 1,500 of 2,000 ml · next at 15:00" (or "Snoozed until 14:10"), which removes itself after 4 s (`setTimeoutAfter`).

| Style | Channel (PLAN §5.6) | Look and behavior | Accent |
|---|---|---|---|
| Notification | `reminder_heads_up` (HIGH) | A heads-up banner that collapses into the shade. Swiping it away means Skipped. | Default blue |
| Stays until you answer | `reminder_sticky` (DEFAULT) | Ongoing, alerts once. Shows "Today 1,250 of 2,000 ml" with a progress bar (`ProgressStyle` on API 36+, D-22) and "Reminder waiting". Re-post after swipe only if that setting is on (D-27). | Default blue |
| Stays and nudges | `reminder_sticky_heads_up` (HIGH) | Like Stays, plus a heads-up re-peek every 15 min, at most 3 times | Default blue |
| Full screen | `reminder_full_screen` (HIGH) | Opens the full-screen alert when the screen is off or locked; a heads-up when the phone is in use. Without the permission it acts like Stays and nudges. | Default blue |
| Alarm | `reminder_alarm_v{n}` (HIGH, alarm sound) | Like Full screen, insistent sound and vibration at alarm volume until an action or the timeout (2 min), then it becomes the Stays notification | Default blue |

The progress bar and the progress line both use the user's unit. There are no custom notification layouts, so the system look stays consistent and readable on every device.

---

## 10. Navigation and flows

### 10.1 Navigation map

```mermaid
flowchart TD
    Start([App start]) --> Splash{Onboarding done?}
    Splash -- no --> W[Welcome] --> G[Goal and glass] --> R[Reminders setup] --> P[Permissions] --> Home
    Splash -- yes --> Home

    subgraph Tabs
        Home[Home]
        Dash[Dashboard: Week / Month / All time]
        Hist[History]
        Set[Settings]
    end

    Home --> Add[[Add a drink sheet]]
    Home --> Pause[[Pause sheet]]
    Home -- banner Fix --> Rel[Reliability]
    Hist --> Edit[[Edit drink sheet]]
    Set --> Rem[Reminders]
    Set --> Rel
    Set --> Priv[Privacy] & Lic[Licenses]
    Rem --> Style[Reminder style]
    Rem --> Pause
    Rem --> Rel
    Pause -- Change schedule instead --> Rem

    Notif([Reminder notification]) -- tap --> Home
    Notif -- full screen / alarm --> Alert[Full-screen alert]
    Alert -- I drank / Later / Back --> Done([Closes])
```

Sheets are drawn as `[[ ]]`. Back from any tab returns to Home, and Back on Home leaves the app (D-18).

### 10.2 A reminder's life

```mermaid
stateDiagram-v2
    [*] --> Pending: reminder fires
    Pending --> Drank: Drank / I drank / any drink logged
    Pending --> Snoozed: Later / Back on alert
    Snoozed --> Pending: snooze ends (clamped to window end)
    Snoozed --> SnoozedFinal: no room left in the window
    Pending --> Skipped: swiped away / paused / switched off
    Pending --> Nag: no answer, nag on, rounds left
    Nag --> Pending: re-alert (maybe escalated style)
    Pending --> Missed: no answer and no rounds left / newer reminder / window ends
    Drank --> [*]
    Skipped --> [*]
    Missed --> [*]
    SnoozedFinal --> [*]
```

### 10.3 Logging a drink

```mermaid
flowchart LR
    A[Tap Log 250 ml] --> B[Save drink] --> C[Water rises, number rolls, Confirm haptic]
    C --> D{Goal reached for the first time today?}
    D -- yes --> E[Celebration H6]
    D -- no --> F[Undo toast]
    E --> F
    F -- Undo --> G[Drink removed, water falls]
    F -- timeout --> H[Done]
    B --> I[Open reminder? mark Drank]
    B --> J[Restart after I drink on? reschedule next reminder]
```

### 10.4 Permissions and graceful degradation

```mermaid
flowchart TD
    N{Notifications allowed?} -- no --> N0[Nothing can alert. Home banner: Reminders can't appear]
    N -- yes --> X{Exact alarms allowed?}
    X -- no --> X0[Inexact window alarms. Banner: may come late]
    X -- yes --> B{Battery restricted?}
    B -- yes --> B0[Banner: may come late. Reliability tips]
    B -- no --> S{Style needs full screen?}
    S -- no --> OK[All set]
    S -- yes --> F{Full-screen access granted?}
    F -- yes --> OK
    F -- no --> F0[Works like Stays and nudges. Style card explains]
```

---

## 11. Adaptive layouts and font scale

Drawn in the canvas under "Larger screens" ✎: Foldable · Home (768 × 1024), Tablet · Home (1280 × 800) and Tablet · History (1280 × 800), plus the "Navigation rail" component. Tablet Home uses three columns: the water card, the actions and stats, and today's list.

**Phones (compact width < 600 dp)**

As drawn: single column with the floating tab bar.

**Medium width (600–839 dp: foldables open, small tablets, phones in landscape)**

- The tab bar becomes a floating `NavigationRail` on the left.
- **Home:** two columns. The WaterCard on the left (max 420 dp wide); the stats, Log button and quick amounts on the right.
- **Dashboard:** the hero chart spans both columns; tiles go in a 4-column row.
- **Sheets:** become centered dialogs, max 480 dp wide, radius 32.

**Expanded width (≥ 840 dp)**

- **History:** list on the left; the Edit drink panel shows on the right instead of a sheet.
- **Settings:** list on the left; Reminders and Reliability open in the right pane.

**Height**

Below 480 dp (phones in landscape), the WaterCard shrinks to 240 dp and the greeting hides.

**Font scale up to 200%**

- Text never truncates important numbers. The `display` intake scales up to 1.3× at most, then stays, so it still fits; the toGo text wraps to two lines.
- Chips wrap onto more rows.
- Stat tiles go from 2 columns to 1 at font scale ≥ 1.5.
- The tab bar hides labels at ≥ 1.5 and shows them in a long-press tooltip; icons stay 24 dp.
- Sheets become scrollable.
- Every screen is checked in the screenshot matrix at 1.0 and 2.0.

**TalkBack**

- Every icon-only button has a label (the canvas's aria-labels carry over).
- The WaterCard reads "Today's progress: 1,500 of 2,000 millilitres, 75%".
- Charts expose one node per bar or day.
- Toasts announce themselves ("Added 250 millilitres. Undo available.").
- Focus order follows reading order.

---

## 12. Changes from the canvas

These fixes were applied to the canvas on 2026-11-29, so the canvas and this document now agree.

1. **Contrast fixes.**
   - Light `accentText` changes `#1F6AD0 → #1B63C6` (badges measured 4.36:1, now 4.8:1).
   - Light `good` changes `#13804F → #0F7547` (4.20 → 4.9).
   - **Water depth band:** white text on the water measured 2.7:1 over `water2`. The bottom 112 dp of the WaterCard now blends into `waterDeep` (`#1F63C4` light, `#174A9E` dark), so "500 ml to go" and its sub-line (white at 92%) reach at least 5.2:1. The orb's "250 ml" label gets the same treatment. Deeper water at the bottom also looks more natural.
2. **Fewer sizes.** The 52 dp amount numbers (Edit drink, onboarding goal) join the 56 dp `amount` style. Cards with radius 26 use 28.
3. **Dark water.** Dark mode uses the deeper water set (`water1..3` dark), not the light gradient.

---

## 13. Open items

- Every screen in this document is now drawn in the canvas.
- **Design Lab values** (§4.6) are starting points, to be tuned on the Pixel 10 Pro XL emulator and a real phone.
- **Inter:** download the variable TTF from the official release, subset it, and add its OFL license (Phase 1 build step).
