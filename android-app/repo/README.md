# AI Spend Tracker — Prototype

Live: https://ai-spend-tracker-prototype.vercel.app/

## What's here
- `index.html`, `flow.html`, `graph.html`, `settings.html` — the 4 screens (Home, Flow, Graph, Settings). This is exactly what Vercel serves.
- `runtime.js` — small runtime that turns each page's template (`<template id="T">`) plus its `class Component` into live UI, using Preact.
- `preact.umd.js` — Preact 10 (MIT).
- `img/` — Home wheel images, lime and blue sets.
- `flow-neutral.svg` — the Flow (Sankey) artwork.
- `source/` — the original Claude Design files (`*.dc.html`) the pages were built from.
- `handoff/` — engineer handoff: SPEC.md, design-tokens.json, sample-data.json, motion videos, screenshots, assets. Start here.
- `tools/` — the Python scripts used to merge the lime/blue versions and build the static pages (paths inside point to the old work folder; for reference).

## Run locally
    python3 -m http.server 8000
then open http://localhost:8000

## Deploy
Push to GitHub and import into Vercel. No build step, no framework.

## Theme
14 themes (7 lime, 7 blue) in each page's `this.themes`. Choice is saved in localStorage (`hx-theme-mix`) and shared across pages. Accent colours switch through CSS variables (`--a1`, `--a1r`, …) set from `window.__ACC`.

## Turning it into a real app
Each page is: markup in `<template id="T">` with `{{holes}}`, `<sc-if>`, `<sc-for>`, plus a `class Component` with `renderVals()` and state. To port to React / React Native / Next.js:
1. One component per screen; move `renderVals()` logic into the component, the template into JSX.
2. Replace hard-coded data (amounts, cards, shops) with real data from an API.
3. Shared theme → a context/provider instead of localStorage per page.
4. Navigation → a router / tab navigator instead of page links.
