# AI Spend Tracker — Mobile handoff

Live reference (tap through it on a phone): https://ai-spend-tracker-prototype.vercel.app/
Source of truth for behaviour: the web prototype in this repo (`index.html`, `flow.html`, `graph.html`, `settings.html`). Each page's logic is in its `class Component` (state + `renderVals()`), markup in `<template id="T">`. Stack is the engineer's choice; nothing here assumes a framework.

## Files in `handoff/`
| File | What |
|---|---|
| `design-tokens.json` | Fonts, accents (lime / blue), ink rule, radii, 14 themes with gradient stops, motion specs |
| `sample-data.json` | All demo numbers: payers, cards, categories, shops and the money links between them |
| `motion/*.mp4` | Recordings of every tab (home, flow, graph, settings) in lime (mist) and blue (peri); red circle marks each tap |
| `MOTION.md` | Every transition / animation / keyframe copied from the code, by element |
| `screens@3x/` | 3x PNGs of each tab in 4 themes (mist, graphite, peri, midnight) for pixel matching |
| `screens/*.png` | Static screenshots of each tab |
| `assets/home-wheel/*.webp` | Home wheel images, one per state, lime and blue sets |
| `assets/flow-neutral.svg` | Flow (Sankey) artwork |

Fonts (Google Fonts, OFL): Instrument Serif, IBM Plex Sans, IBM Plex Mono, Blinker.

## Data model
- **Payer**: You (person) · Muse (AI agent) · AI Agent (AI agent)
- **Card**: ••4417, ••0932, ••7781
- **Category**: Food, Home, Fashion, Other — each with a monthly goal
- **Shop**: Taco Bell, GrabFood, IKEA, Uniqlo …
- **Transaction** = payer → card → category → shop, amount in THB. Every screen is a different view of the same transactions. See `sample-data.json` (edges).
- **AI rule**: per agent, per category limit (e.g. max THB per order / per month).

## Global
- Frame 390 × 844, side padding 24.
- Background = selected theme gradient (top → bottom, stops in tokens). Text/icons switch to light when background luminance < 0.18.
- Accent family follows the theme (7 lime themes, 7 blue themes). Accent drives ring highlight, bars, focused strands, CTA.
- Tab bar: Home · Flow · Settings. Glass pill, active tab = dark pill with icon + label, others icon + small label.
- Top-right: theme button (◐) opens the picker (popIn motion), 7 + 7 swatches; choice persists.

## 1. Home — "Am I on track?"
- Header: "Day 29" (Instrument Serif 36), "● 3 ALERTS · TAP TO VIEW" (mono, red dot), buttons: theme, + (add), bell with badge.
- Wheel, 3 rings outside → in:
  1. Categories (Home / Food / Fashion / Other) with % pills and icon discs
  2. Cards (••4417 / ••0932 / ••7781)
  3. Payers (You / Muse / AI Agent)
  Centre: TOTAL 10,500 · "AI paid 64%".
- Tap a category slice → that slice stays, others turn milky grey; the summary card switches to that category ("who paid"). Tap a payer on the inner ring → that payer's share. Tap centre / empty → back to all. Crossfade 280 ms (stateFade).
- Summary card (dark, radius 20) below the wheel: title, total in accent, one hint line, 4 rows (label · bar · amount). Horizontally swipeable pages (dots). cardSlide motion.

## 2. Flow — "Where did the money go?"
- Header "FLOW · NOVEMBER", "THB 10,500". Segmented toggle Flow | Graph.
- Sankey: columns payer → card → category → shops (top shops + "+46 shops"). Every node labelled with THB.
- Tap a pill/node → its strands glow in accent, the rest dim (flowFocus). Tap again → clear.
- "All spending" card below: who paid (Muse / You / AI Agent) with bars; tapping a row = same focus as tapping the node.

## 3. Graph (inside Flow tab)
- Same data as a 3D network. Node size ∝ √amount. Auto-spins ("Spinning" toggle), "Reset".
- Drag to rotate; tap a dot to focus its links and show its name + linked amounts in the header.
- "Ask Muse" input: e.g. "Muse ซื้อ Food ด้วยบัตรไหน?" → highlights the answer path (payer → card → category).

## 4. Settings — Cards & AI rules
- Card folder: stacked cards peeking out of a folder; tap folder → cards fan out (spring). "+" opens Add card sheet (sheetUp + scrim).
- Category goals: each category row with spent / goal, − / + stepper, progress bar; over-goal shown in accent-4. Header "2 over goal".
- AI rules: per agent limits; goals feed the Home alerts.

## Motion checklist
All values are in `design-tokens.json → motion`. Exact per-element values: `MOTION.md`. Watch `motion/*.mp4` for feel. To check pixels, overlay your build on `screens@3x/` at 33% opacity, or open the live link on the same phone side by side. Prefer native springs that match the cubic-beziers (overshoot ~1.15–1.7).

## Not in the prototype (needs product decisions)
Real auth, bank/card linking, agent integration, notifications, empty states, errors, accessibility labels beyond the web ones, Thai copy.
