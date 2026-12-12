# ADR 0002: Production foundation upgrade (visuals frozen)

Status: accepted, 2026-12-12. The questions were settled through a grill-with-docs session. The user delegated every answer: "คุณสามารถตอบคำถามเองทุกอย่างให้เหมาะสมได้เลย".

## Invariant
The visual output stays pixel-identical: themes, colours, fonts (including Bitcount for money), layouts, the 390×844 frame and the reference motion curves. Every refactor ticket proves this with screenshot tests. Added motion may only change how things move between states. It may never change a resting frame.

## Decisions (question → answer)
1. **R8 now or after modularisation?** Now.
   - R8 runs in full mode with resource shrinking.
   - Keep rules cover ONNX Runtime JNI, OpenCV and the JSON codec.
   - A release-variant instrumentation smoke test runs on the minified build.
2. **Baseline profile scope?**
   - Startup, Home scroll, opening the ledger, and the Graph page.
   - A `:baselineprofile` module generates the profiles.
   - A `:macrobenchmark` module reports cold startup and frame timing. CI runs it as non-blocking because emulator numbers are noisy.
3. **Module granularity?** Use the Now-in-Android pattern, but stay pragmatic:
   - `:core:model` holds pure Kotlin: Entry, money and satang helpers, codec.
   - `:core:domain` holds the parser, ImportPolicy, Agents and MoneyGraph. It is pure Kotlin with JVM tests.
   - `:core:data` holds repositories and storage.
   - `:core:ocr` holds the engine interface and the ONNX implementation.
   - `:core:designsystem` holds the theme, fonts and reference motion.
   - `:app` holds the screens.
   - Feature modules are deferred until screens are split out of the 930-line root, to keep the visual risk low. The KMP-readiness rule: `core:model` and `core:domain` must not import `android.*`.
4. **Room or SQLDelight?** Room 3, because it supports KMP and is the Google standard.
   - Amounts are Long satang.
   - There is a unique index on (bank, transRef) when transRef is present.
   - Settings, theme and agent policy move to DataStore.
5. **Database encryption?**
   - The goal is a non-plaintext database at rest without unverified native dependencies.
   - Rows hold AES-GCM-encrypted sensitive columns (amount, payer and memo stay queryable only if needed). For this ledger size, decrypt-on-load is acceptable.
   - Decision: first ship Room storing an AES-GCM-encrypted payload per entry. Index fields are digest, transRef hash, date and kind.
   - SQLCipher is out of scope until its compatibility with Room 3 is verified.
6. **Migration?**
   - On first launch, a one-time importer reads `ledger-v1.enc` with key alias `ledger-v1` through `LedgerCodec`, writes Room and DataStore, verifies the counts, and then renames the old file to `.migrated`.
   - The importer must be idempotent and crash-safe.
7. **DI?** Hilt.
   - Metro and Koin support KMP, but Hilt is the Android standard, with WorkManager and ViewModel integration.
   - The domain modules stay DI-free with constructor injection, so moving to iOS later only swaps the wiring.
8. **Navigation?**
   - Navigation 3 with typed keys replaces the Int `page` and the manual BackHandler.
   - The pager and dialogs keep their exact current visuals.
   - Predictive back is enabled.
9. **State?**
   - One `ViewModel` per screen exposes `StateFlow<UiState>` through `stateIn(WhileSubscribed(5000))`.
   - Screens collect it with `collectAsStateWithLifecycle`.
   - Events go through intent functions, and composables never receive repositories.
10. **OCR?**
    - Interface `SlipReader { suspend fun read(bitmap): List<OcrLine> }` on `Dispatchers.Default`, with a single-thread limited dispatcher for the ONNX session.
    - The engine is preloaded and warmed after the first frame. It is held for the process lifetime and closed on trim-memory.
    - XNNPACK is enabled when a benchmark proves it is faster.
11. **Motion?**
    - A shared `core:designsystem` motion kit: press-scale spring with light haptic, rolling digits, list item placement, chart path reveal, scan shimmer, and save/error haptics.
    - It respects the animator duration scale (0 means no motion).
    - All animated values are read in `graphicsLayer` or draw lambdas.
12. **Security?**
    - `FLAG_SECURE` on all windows. This is a privacy setting that is on by default.
    - Optional biometric app lock with `BIOMETRIC_STRONG`.
    - No financial data in logs; a lint check enforces this.
    - Keystore keys stay non-exportable. StrongBox is used when available.
    - INTERNET permission stays absent; a test asserts this.
13. **CI gates (all required)?**
    - build: assemble debug and release (R8), lint, JVM unit tests, verifyOcr/verifyFonts, provenance.
    - screenshot: Roborazzi verify against recorded baselines.
    - instrumentation: emulator tests on debug and on the minified release.
    - `dependency-guard` style dependency diff, and a check that module boundaries contain no `android.*` in core:model/domain.
    - Auto-merge is enabled when all of these are green.
14. **Before/after evidence?** Each PR attaches Roborazzi images (before = main, after = branch). Motion PRs attach recorded frames or video.
