## Problem Statement

TESS (MeowJot) works and looks the way its owner wants, but its foundations are prototype-grade:
- One module, with a god-object `LedgerModel`.
- The whole ledger is rewritten as one encrypted JSON blob on every save.
- R8 and baseline profiles are off.
- The OCR engine is cold-started and closed after each batch.
- There is no JVM test layer and no screenshot regression guard.

That limits speed, smoothness, safety, future iOS reuse and team scale.

## Solution

Rebuild the foundations without changing a single resting pixel. See ADR 0002 and the visual invariant in CONTEXT.md.
- Speed: R8 and profiles.
- Modules: Now-in-Android style `core:*` modules, with KMP-ready pure-Kotlin domain modules.
- Storage: a Room 3 and DataStore ledger with a safe one-time migration.
- Architecture: a Hilt + ViewModel UDF architecture with Navigation 3 and predictive back.
- OCR: a preloaded `SlipReader` OCR seam.
- Motion: a restrained fintech motion and haptics kit layered onto existing transitions.
- Security: hardening.
- CI: a CI that blocks any visual or functional regression, with auto-merge on green.

## User Stories

1. As a user, I want the app to open faster, so that recording a slip feels instant.
2. As a user, I want scrolling and page swipes at full refresh rate without jank, so that the app feels premium.
3. As a user, I want my existing ledger to appear unchanged after updating, so that I never lose records.
4. As a user, I want the migration to survive a crash mid-way, so that a bad moment never corrupts data.
5. As a user, I want the same slip imported twice to be recorded once, so that totals stay correct.
6. As a user, I want amounts to be exact to the satang, so that totals never drift from rounding.
7. As a user, I want the first slip scan to start without a long pause, so that OCR feels responsive.
8. As a user, I want OCR to never freeze the UI, so that I can keep navigating while slips are read.
9. As a user, I want buttons to respond with a subtle spring and haptic, so that every press feels confirmed.
10. As a user, I want totals to roll to their new value, so that I notice changes.
11. As a user, I want list items to animate in and out with undo on delete, so that edits feel safe.
12. As a user, I want charts to draw in and give haptic ticks while scrubbing, so that data feels tangible.
13. As a user, I want a scan shimmer and an amount highlight, so that I see what OCR read.
14. As a user, I want the system back gesture to preview the previous screen, so that navigation feels native.
15. As a user who enables reduce-motion, I want all of this motion disabled, so that the app stays comfortable.
16. As a user, I want my finances hidden from screenshots and the recents switcher, so that onlookers can't see them.
17. As a user, I want an optional biometric lock, so that someone holding my phone can't open the ledger.
18. As a user, I want the app to never use the internet, so that my financial data stays on the device.
19. As a user, I want every theme, font and colour to stay exactly as it is, so that the app I designed stays mine.
20. As the owner, I want PRs with before/after images, so that I can verify that work really happened.
21. As the owner, I want CI to block any visual, functional or minification regression, so that main is always shippable.
22. As the owner, I want green PRs to merge automatically, so that work flows without babysitting.
23. As a future iOS developer, I want the domain logic in pure-Kotlin modules, so that it can move to KMP unchanged.
24. As a developer, I want the parser and policy covered by fast JVM tests, so that changes are cheap to verify.
25. As a developer, I want screens to receive state rather than repositories, so that UI is testable and predictable.
26. As a developer, I want benchmarks for startup and frame timing, so that performance claims are measured.

## Implementation Decisions

The full list is in ADR 0002. In summary:
- Modules: `core:model`, `core:domain` (both with no `android.*` imports), `core:data`, `core:ocr`, `core:designsystem`, `:app`, `:baselineprofile`, `:macrobenchmark`.
- Room 3 entity rows carry index fields (digest, transRef hash, date, kind) plus an AES-GCM payload under a Keystore key. Settings, theme and policy go to DataStore. A one-time importer reads `ledger-v1.enc`, verifies counts and renames the file to `.migrated`.
- Hilt for DI. One ViewModel per screen exposes `StateFlow<UiState>` and intent functions. Navigation 3 uses typed keys and replaces the Int page and the manual BackHandler.
- `SlipReader` interface. The ONNX implementation is preloaded after the first frame, held for the process lifetime, and confined to a single-threaded dispatcher.
- The motion kit in `core:designsystem` respects the animator scale. Animated reads are deferred to the draw phase.
- FLAG_SECURE is on by default (off in test builds so evidence captures still work). Biometric lock with BIOMETRIC_STRONG. A lint check bans logging. INTERNET is still forbidden.

## Testing Decisions

- Tests check external behaviour only: rendered pixels, persisted data, parsed results.
- Roborazzi screenshot tests are the highest seam for the visual invariant. Baselines are recorded from main before any refactor, and every later ticket must pass `verifyRoborazzi` unchanged. Only motion tickets may add new mid-transition goldens.
- JVM unit tests cover `core:model` and `core:domain` (parser, codec, policy, money graph). The prior art is the existing androidTest suites AgentTest and ApprovalPolicyTest, which move to JVM where possible.
- The data layer gets Room in-memory instrumented tests, plus a migration test from a fixture `ledger-v1.enc`.
- Existing instrumentation suites (ScreenTest, ReferenceParityTest, DeviceTest, GalleryTest) must keep passing. They also run against the minified release.

## Out of Scope

- Any theme, colour, font or layout change.
- iOS app implementation.
- Cloud sync.
- SQLCipher.
- Replacing the OCR models.
- Server-side anything.

## Further Notes

Visual and interaction authority is `android-app/repo` and ADR 0001.
