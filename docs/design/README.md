# Design screenshots

Rendered from the real Compose screens on fake data by Roborazzi (Robolectric, native graphics). They are the visual record of the Glass design built from the canvas and `docs/DESIGN.md`.

Regenerate them all with:

```
./gradlew :app:recordRoborazziDebug --tests "com.vipuljha.brim.screenshots.*"
```

File names follow `<state>-<device>-<theme>[-font2].png`. Devices: phone 412 × 915 dp, foldable 768 × 1024 dp, tablet 1280 × 800 dp. `font2` is the 200% font size.

| Folder | What it shows |
|---|---|
| `screens/home/` | Home: typical, just logged (Undo and "+250 ml"), first day, goal reached, paused, needs attention; Add a drink sheet; foldable and tablet layouts; 200% font |
| `screens/onboarding/` | Welcome, Goal and glass, Reminders, Permissions (granted and denied); 200% font |
| `screens/reminders/` | Time picker sheet |
| `screens/history/` | Day list, empty state, Edit drink sheet, tablet list with edit panel |
| `screens/dashboard/` | Week, first days, Month heat map, All time; tablet; 200% font |
| `screens/settings/` | Settings, Reminders, Reminder style, Pause sheet, Reliability (problem and all set), Privacy |
| `screens/alert/` | Full-screen reminder, Alarm, after "I drank" |
| `setup/` | Phase 0 checks: AGSL smoke test and the app shell on phone and tablet |
| `directions/` | Step A Material 3 directions, rejected in favor of the Glass design (kept for history) |

**Known gaps in JVM renders**
- Screenshots use reduced motion, so the water is a still frame: no wave drift, caustics, droplets or tilt. The AGSL path itself is proven by `setup/agsl-smoke.png`.
- Sheets are drawn with `SheetPreviewFrame`, a static copy of the sheet. In the app they open in a dialog window, which a root capture can't see.
- The tab bar, sheets and toast use the no-blur fallback (stronger glass) everywhere for now. The backdrop blur from DESIGN.md §2.5 is planned for Phase 6.
