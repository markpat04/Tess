# Website reference parity contract

Source of truth: the owner-supplied `android-app/repo` website. Executable templates, CSS and `class Component` logic take precedence over prose handoff notes. The SHA-256 snapshot is [reference-source-lock.json](reference-source-lock.json); run `python tools/reference_provenance.py` to detect drift. Updating it with `--record` explicitly accepts a changed reference and must be justified in review.

This checklist defines acceptance work, not a completion claim. Record evidence and measured differences before checking an item. An emulator screenshot cannot establish physical Galaxy S22 behavior. Native font rasterization and GPU blur can differ from browser output; disclose such differences instead of claiming an unmeasured 100% match.

## Shared frame and typography

- [ ] Reference frame is 390×844, uniformly fitted and centered using the smaller viewport ratio. Mobile does not add a fake rounded-phone border.
- [ ] Use Instrument Serif 400 for display, IBM Plex Sans 400/500 for body and controls, IBM Plex Mono 400/500 for metadata and amounts, and Blinker 600 where the Home reference ring uses it. Optional Bitcount tokens do not replace the actual runtime typography.
- [ ] Bundle typefaces and retain their licenses. Compare actual template usage rather than assuming every original font serves the same role.
- [ ] Preserve all 14 gradients and lime/blue accent families. Determine ink by sampling the gradient at the element's vertical position, luminance threshold 0.18, rather than checking only the first stop.
- [ ] Shared theme control is 34×34. Theme panel right14/top110/width272, radius20, padding14; swatches30×30, seven columns and gap4. Picking a theme persists the setting and keeps the panel open; an outside tap closes it.
- [ ] Theme pop is 320ms cubic-bezier(.34,1.5,.5,1), from y−6/scale.96/opacity0 to rest.
- [ ] Bottom bar side18/bottom22/height62/radius31/padding7; tabs height48/radius24. Active width weight1.6, inactive1. Active icon+label horizontal15px; inactive icon above11px label. Reproduce SVG icon paths rather than Unicode glyph substitutes.

## Home

- [ ] Header x24/y65, Instrument Serif36/40. Top controls x259/301/343, 34×34. Plus opens Settings; bell and alert pill move to carousel page1.
- [ ] Wheel center196.1/322.1, hit radii48/72/94.5/165. Category angular order begins Home at−2.576rad. Use reference shapes and dynamic ledger values.
- [ ] Reference wheel WebPs contain fixed demo labels and amounts. They may be comparison baselines, never a substitute for live ledger visuals.
- [ ] Center x135/width120/y296; TOTAL Mono500 9/12, amount Serif400 30/28, subtitle Mono500 8.5/11. Alternate AI amount28/24.
- [ ] Center first clears a selection, then toggles TOTAL/AI PAID when no slice is selected. Tapping the same slice clears it. Any ring hit returns carousel to page0.
- [ ] State changes crossfade280ms ease. Tap pulse44px grows scale.3→1.4 while opacity1→0 in500ms ease-out and is removed at520ms.
- [ ] Carousel top490/height218, horizontal padding15.5, slide359×218/gap5/snap stride364. Inactive scale.88/opacity.7; active1/1. Transform450ms cubic(.34,1.7,.5,1), opacity300ms. Dot width5→14 and background200ms.
- [ ] Details, account limits, monthly caps, budgets and alerts derive from the same confirmed ledger and respond to selected slices.

## Flow

- [ ] Header top58/side16/additional title inset6, labelMono11 and main totalSerif36/40. Segment inner height30, padding3, radius15, Sans50012.
- [ ] Chart358×416 atx16, radius26, black background, outline white.08, shadow y18/blur40/.28.
- [ ] Preserve the vertical payer→card→category→shop composition, using `flow-neutral.svg` viewBox `180 193 497 578` as artwork baseline. Data and amounts remain live.
- [ ] Focus transition350ms. Unrelated strands.1, decorations.3, glow.15; focused strands1 with white glow for lime and blue glow for blue themes.
- [ ] Focused pills white.78 for lime or solid blue accent for blue; matching ink dark. Same-node tap and Show all clear focus. Detail rows focus the same underlying node.
- [ ] Description margin top10/side16/bottom12, radius22, padding12/14; titleSerif22/26, amountSerif20/24, metadataMono10.5/1.4, rowsSans40013/1.2 with Mono12 amounts. Rows scroll internally.

## Graph

- [ ] Chart358×416 contains canvas358×360 and ask footer56. Projection center179/172, max sphere radius132, perspective480; initial yaw.4/pitch−.25.
- [ ] Seed3 Park-Miller16807 scatter220×260×220. Force repulsion1100/d², link length40 shops/66 others, spring.03, centering.004, damping.82, cooling.985/min.02.
- [ ] Shop node radius3+sqrt(THB)/14; other node radius5+sqrt(THB)/9. Labels Sans50011/shopSans4009, amountsMono9.
- [ ] Spin yaw+.004/frame while not dragging. Drag threshold5 reference pixels, yaw/pitch+.012rad per reference pixel, pitch clamp±1.3. Node click is not misclassified as drag.
- [ ] Same-node tap clears selection. Ask pauses spin and highlights matching paths. Selecting a node clears an answer. Clear resets query and answer. Reset scatters, restores angles and clears selection.
- [ ] Preserve five-type legend, depth rendering, incident-link amount pills, Spinning/Spin and Reset controls, and real linked-amount detail rows.

## Settings

- [ ] Internal scroller top62/side16/bottom20/gap14. Folder section fixed400px high/paddingbottom30; exact330×250 folder silhouette.
- [ ] Cards270×170/x30/radius16/padding14/16, baseline top20/36/52. Open transforms y−140/rot−5°, y−93/rot1°, y−46/rot6°; selected scale1.04, outline2/offset3. Fan550ms cubic(.2,.9,.25,1.15).
- [ ] Folder close clears card selection. Card click opens folder and toggles selection; selected-card information and agent relevance update together.
- [ ] Goal step500THB/min500/max20000; agent monthly-limit step500/min1000/max20000. Goal progress300ms, switch knob200ms, agent fade300ms; paused.55/unrelated-account.3.
- [ ] Preserve category/account chips, paused policy, spending progress, warning thresholds, and the reference approval threshold over1000THB. Policies govern bookkeeping only, never actual bank purchases.
- [ ] Add-card sheet radius28/padding18/18/26, preview250×150. Name, exactly four sanitized digits, credit line5000..500000 in5000 steps, Physical/Virtual, allowed users, inline validation, agent-account permission updates, toast2600ms.
- [ ] Sheet380ms cubic(.2,.9,.25,1.1), scrim.45/fade250ms. User-entered fields and settings persist appropriately in the native app.

## Native integration and evidence

- [ ] Retain pinned OpenThai 2.0 CPU inference, user-selected album permissions, background/resume scanning, review and duplicate detection.
- [ ] One import changes the same persisted transaction data shown in Home, Flow, Graph, goals, account totals and local agents. No production demo balance is preloaded.
- [ ] Preserve encryption, integer satang accounting, backups, migration and transaction edit/delete behavior.
- [ ] Capture reproducible reference/native screenshots in Mist, Periwinkle, Graphite and Midnight, with identical synthetic data and390×844 reference coordinates. Include selected/focused/sheet states and motion recordings, not only landing screens.
- [ ] Report image comparison method, tolerances, animation timings, device/API and remaining differences. Evidence must contain no real financial data.
- [ ] Validate signed ARM64 release installation, permissions, OCR time, app restart and Samsung battery restrictions on an actual S22. Keep emulator results separate.
- [ ] TESS name and Blue Phoenix identity are user-authorized branding additions. Avoid silently changing copied financial-screen geometry to insert a mascot.

## Build and CI basis

The existing project pins AGP9.4.0/Gradle9.6.0/JDK17 and SDK37.1 with Build Tools36.0.0. The compatibility table confirms the Gradle, JDK and Build Tools requirements: [Android AGP9.4 release notes](https://developer.android.com/build/releases/agp-9-4-0-release-notes). CI installs the configured SDK rather than relying on runner defaults. The workflow uses the official [setup-android](https://github.com/android-actions/setup-android) and [emulator runner](https://github.com/ReactiveCircus/android-emulator-runner) inputs, pinned to resolved commits.

CI compiles public tests and requires executed XML results after instrumentation. The owner's private real-slip test is intentionally skipped on a fresh clone. CI does not sign production releases, provide physical Samsung validation or certify Play Store readiness.

## Evidence status

The [evidence index](evidence/README.md) links actual website captures, native screenshots, a real-clock emulator interaction video, increased-font captures and sanitized test results. The website capture set covers four screens in four themes plus five interaction states. A SHA-256 reference snapshot continues to distinguish the supplied website from its Kotlin reconstruction.

The standard AndroidJUnitRunner suite has20 cases: all20 can execute locally with the two private-fixture cases available; a public clone executes18 and skips those two. The opt-in motion harness is selected only with `-PtessMotionEvidence=true` and does not replace ordinary JUnit coverage. Consult the actual report for each run rather than treating this inventory as its result.

The checklist above remains intentionally unchecked until each exact requirement has been compared and accepted. Existing screenshots demonstrate native rendering and working exercised controls. They do not establish identical pixels, timing, all source interactions or measured smoothness. Full-frame diagnostics must retain live-date, graph-camera and rendering differences, as described in the [comparison method](evidence/comparison-method.md).

Physical Galaxy S22 release validation, daily-use Samsung background behavior and exact visual/motion acceptance remain pending. Release APK/AAB publication and Play Store acceptance are separate from emulator evidence. A release-candidate name is not proof that its assets have been published.
