# Step A: Visual directions (gate 1)

Three directions, each showing **Home** and the full-screen **Alert** in light and dark. All of them use the same hard-coded day: 1,250 of 2,000 ml, next reminder in 42 minutes, 6-day streak.

- **How they were made:** Compose renders captured with Roborazzi on a medium phone (411 × 914 dp).
- **Motion:** stills freeze it, so each direction's motion personality is described in words.
- **Water shimmer:** the caustics are an AGSL shader (API 33+). On API 31–32 the water shows a plain gradient instead.
- **Code:** throwaway, in `app/src/debug/.../directions/`, and deleted once you choose.

Pick one, or ask for a mix (e.g. "Lagoon's density with Deep Current's water").

## At a glance

| | Still Water | Deep Current | Lagoon |
|---|---|---|---|
| **Feel** | Calm, airy, minimal | Immersive, bold, playful | Crafted, informative, efficient |
| **Palette** | Pale aqua and white, deep teal actions | Light: ocean blue on warm sand. Dark: midnight navy with glowing cyan. Amber accent | Lagoon teal on warm off-white, coral accent |
| **Vessel** | A classic tumbler glass, centred | The whole screen is the vessel; a dashed line marks the goal | A round flask inside a hero card |
| **Density** | Low: one number, one main action | Medium: few controls, big type | High: progress, quick add, week chart and timeline all above the fold |
| **Numerals** (Roboto Flex) | Thin and wide (weight 200, width 112) | Heavy and condensed (weight 900, width 58), changing colour where the water crosses them | Medium, tabular (weight 640, width 92) |
| **Motion** | Slow and serene: slow spatial spring (damping 0.8, stiffness 200); 7 s wave cycle; logging raises the water gently with a single droplet | Bouncy and playful: fast spatial spring (0.6 / 800) on the morphing add button; the water overshoots and sloshes; bubbles and splash particles | Crisp and precise: default spatial spring (0.8 / 380); rolling digit counters, staggered card entrances, wavy progress |
| **Alert** | Calm gradient and glass; large "I drank", tonal "Later" with snooze chips | Flooded screen; extra-large "I drank", connected snooze buttons | A focused card; large "I drank", outlined "Later" with snooze chips |

## Still Water

A quiet tumbler of water in a lot of white space. Home answers one question, "how much so far?", with a single thin numeral and one obvious action. Everything else (stats, timeline) lives on the Dashboard. Its motion is slow and soft, so opening the app feels like a breath rather than a task.

- **Strengths:** the most restful of the three, ages well, and the hardest to make feel naggy.
- **Trade-offs:** the least information at a glance, and the thin numerals carry less punch at small sizes.

| Home (light) | Home (dark) | Alert (light) | Alert (dark) |
|---|---|---|---|
| ![](still-water/home-light.png) | ![](still-water/home-dark.png) | ![](still-water/alert-light.png) | ![](still-water/alert-dark.png) |

## Deep Current

The screen itself fills with water. Its height is today's progress, and a dashed line marks the goal. The giant condensed number sits right on the waterline and changes colour exactly where the waves pass through it. The add button is a Material "cookie" shape that morphs when pressed, with quick amounts in a floating toolbar. The alert floods the screen and offers an extra-large "I drank".

- **Strengths:** instantly recognisable, with the strongest hero moment, and progress you can feel physically.
- **Trade-offs:** the most motion and colour of the three, and the full-screen shader costs more battery and GPU (the brief's frame-loop pausing rules apply).

| Home (light) | Home (dark) | Alert (light) | Alert (dark) |
|---|---|---|---|
| ![](deep-current/home-light.png) | ![](deep-current/home-dark.png) | ![](deep-current/alert-light.png) | ![](deep-current/alert-dark.png) |

## Lagoon

A compact, card-based Home that shows everything at once:
- a round flask with the total and a wavy progress bar;
- one-tap amounts, with the default glass highlighted;
- this week's bars against the goal;
- today's timeline of drinks and reminder outcomes.

Teal with a warm coral accent keeps it friendly rather than clinical. The alert is a single focused card.

- **Strengths:** the most useful at a glance, the closest to a dashboard, and the easiest to extend.
- **Trade-offs:** the vessel is smaller, so less of the app's personality; it's busier, and relies on good typography to stay calm.

| Home (light) | Home (dark) | Alert (light) | Alert (dark) |
|---|---|---|---|
| ![](lagoon/home-light.png) | ![](lagoon/home-dark.png) | ![](lagoon/alert-light.png) | ![](lagoon/alert-dark.png) |
