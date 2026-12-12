# Website reference screenshot method

These images were captured from the actual, unmodified owner-supplied files under `android-app/repo`. They are new browser captures, not copies of handoff PNGs and not screenshots of the Android implementation.

## Reproduce

1. Install Node.js20+ and bootstrap the CLI: `npx --yes --package @playwright/cli playwright-cli --help`.
2. From the repository root run `python tools/capture_reference.py`. The script discovers the npm-cached CLI, or accepts `--cli /path/to/@playwright/cli/playwright-cli.js`.
3. The script starts its own HTTP server on127.0.0.1:8733, opens an isolated headless Chromium session, uses a390×844 CSS-pixel viewport, waits for `document.fonts.ready` and image decoding, and captures viewport PNGs at CSS resolution.
4. Raw browser outputs are staged under `output/playwright/reference`. The evidence PNGs and `capture.json` are written here. The browser session and local server close in `finally`.

## State preparation

The shared source theme key `hx-theme-mix` is set to `mist`, `peri`, `graphite` or `midnight` before each page navigation. No HTML, CSS, runtime, data or visual element is patched. At390px viewport width, the source's mobile fitting branch applies (`body.m`) and removes the decorative desktop phone border. The source frame is390×844 at scale1.

Four pages are captured in each of the four themes. Additional Mist states use real input events: Fashion wheel hit at measured reference coordinates(300,420), the alert button, horizontal carousel wheel scrolling, the card-folder button and Add a card button. DOM snapshots precede reference-based control clicks. The original website's fixed synthetic10500THB demonstration data remains intact. Private slips and actual transaction records are never loaded.

Graph auto-spin is stopped through its `Spinning` control, then the capture waits five seconds for force-layout settling. Its camera can rotate between page load and the control click, and force integration depends on rendered frames. Therefore graph node coordinates are a visual diagnostic, not a deterministic pixel-equivalence acceptance result. A native/reference motion comparison needs synchronized simulation time, camera and data.

## Provenance and limitations

`capture.json` records the repository commit, source subtree Git object, capture timestamp, viewport and SHA-256 of each PNG. `docs/reference-source-lock.json` separately locks every supplied reference file. Source browser screenshots contain the prototype's original hard-coded date and example balances. Native screens must use actual ledger dates and amounts, so those dynamic regions require a matching synthetic fixture before interpreting image diffs.

Browser fonts use the source's existing Google Fonts requests. The script waits for font loading rather than substituting the Android fonts. Home wheel states include the source's pre-rendered WebP artwork, while Android draws live values; compare that distinction explicitly. Native font rasterization, shadows, gradients and blur can differ by rendering engine. These captures establish the reference appearance and working controls, not completion of Android parity or physical Samsung validation.

The isolated browser may report a missing `favicon.ico`, which is not part of the supplied reference. It does not affect the captured screens. No user browser tab, account session or source asset license is changed.
