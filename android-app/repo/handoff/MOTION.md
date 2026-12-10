# Motion spec (extracted from the prototype code)

Every rule below is copied from the CSS in `/source/*.dc.html`. Selector = the element it animates. Durations in seconds. Videos in `motion/` show each one in use (red circle = tap).


## Home

| Element (CSS selector) | Motion |
|---|---|
| `.hx-st` | `transition:opacity .28s ease` |
| `.hx-dot` | `animation:hx .5s ease-out forwards` |
| `.hx-slide` | `transition:transform .45s cubic-bezier(.34,1.7,.5,1),opacity .3s ease` |
| `.hx-dots i` | `transition:width .2s,background .2s` |
| `.hx-theme` | `animation:hxin .32s cubic-bezier(.34,1.5,.5,1)` |
| `.hx-ctr` | `transition:opacity .28s ease` |


Inline on elements: `transition:opacity .28s`


Keyframes:
- `hx`: `from{transform:scale(.3);opacity:1}to{transform:scale(1.4);opacity:0}`
- `hxin`: `from{transform:translateY(-6px) scale(.96);opacity:0}to{transform:none;opacity:1}`

## Flow

| Element (CSS selector) | Motion |
|---|---|
| `.fx-wrap [data-fx]` | `transition:opacity .35s,filter .35s` |
| `.fx-wrap .fx-band` | `transition:opacity .35s` |
| `.fx-fade` | `animation:fxf .35s ease` |
| `.hx-theme` | `animation:hxin .32s cubic-bezier(.34,1.5,.5,1)` |


Keyframes:
- `fxf`: `from{opacity:0}to{opacity:1}`
- `hxin`: `from{transform:translateY(-6px) scale(.96);opacity:0}to{transform:none;opacity:1}`

## Graph

| Element (CSS selector) | Motion |
|---|---|
| `.hx-theme` | `animation:hxin .32s cubic-bezier(.34,1.5,.5,1)` |


Keyframes:
- `hxin`: `from{transform:translateY(-6px) scale(.96);opacity:0}to{transform:none;opacity:1}`

## Settings

| Element (CSS selector) | Motion |
|---|---|
| `.st-card` | `transition:transform .55s cubic-bezier(.2,.9,.25,1.15),outline-color .2s` |
| `.cf-card` | `transition:transform .55s cubic-bezier(.2,.9,.25,1.15)` |
| `.hx-theme` | `animation:hxin .32s cubic-bezier(.34,1.5,.5,1)` |
| `.cf-plus` | `transition:transform .2s` |


Inline on elements: `animation:adIn .25s ease`; `animation:adUp .38s cubic-bezier(.2,.9,.25,1.1)`; `transition:left .2s`; `transition:opacity .3s`; `transition:width .3s`


Keyframes:
- `hxin`: `from{transform:translateY(-6px) scale(.96);opacity:0}to{transform:none;opacity:1}`
- `adIn`: `from{opacity:0}to{opacity:1}`
- `adUp`: `from{transform:translateY(100%)}to{transform:none}`

Graph rotation (JS, Graph page): auto-spin when "Spinning" is on; drag rotates yaw/pitch by 0.012 rad per px; pitch clamped to ±1.3 rad; force layout cools via `alpha`. Read `step()` / `draw()` in `source/Graph.dc.html` for exact numbers.
