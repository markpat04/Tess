# Contributing to TESS

TESS is an offline Android ledger for people who want to read their own MAKE by KBank slips. Contributions should keep the app useful without an account, paid service or OCR server.

## Build locally

1. Install JDK 17 and Android SDK platform `android-37.1`, Build Tools `36.0.0`, and Platform Tools. Open `android-app` in Android Studio or set `ANDROID_HOME`.
2. Run `bash ./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest` inside `android-app`. On Windows use `./gradlew.bat`.
3. With an Android 12+ device or Android 15 x86_64 emulator connected, run `:app:connectedDebugAndroidTest`.
4. From the repository root, run `python tools/reference_provenance.py` and `python tools/verify_instrumentation.py` to verify the source snapshot and actual test execution.

The private real-slip fixture is deliberately absent from Git. Its test uses a JUnit assumption and is skipped on a fresh clone. Synthetic OCR, gallery, ledger, UI and policy tests must still execute. A skipped private-fixture test is not evidence of real-bank accuracy. Do not add real customer slips to tests or public artifacts.

## Before a pull request

- Keep application code native Kotlin/Jetpack Compose and keep pinned OpenThai 2.0 inference local. Model changes require an explicit model-lock and license review.
- Use the owner-provided `android-app/repo` folder as the visual and interaction reference. Keep that snapshot unchanged. See [the parity checklist](docs/reference-parity.md).
- Keep UI copy English. Use the reference typefaces, layout and documented motion values.
- Store amounts as integer satang, and require review when OCR cannot establish a reliable transaction.
- Preserve existing data and migration behavior. Verify restart persistence, duplicate import and encrypted backup restoration when touching the ledger.
- Add behavior tests at the highest relevant boundary. For UI changes, include reproducible screenshots or recordings, reference state, device/API, viewport, and remaining differences.
- Use synthetic data in issue attachments and screenshots. Exclude account identifiers, original slips, backups, credentials and signing keys.
- Link the issue, explain the resulting behavior and state what was actually tested. Record physical-device checks separately from emulator checks.

CI uses unprivileged pull-request jobs, read-only repository access and pinned action commits. CI debug artifacts are developer builds, not signed production releases. Never put a release key into a pull request workflow.

## License

Contributions to the Android application are under [Apache-2.0](android-app/LICENSE). Preserve notices for model weights, fonts and third-party code. Add provenance and license details for any new asset. The project owner supplied the website reference; bank names identify supported slip formats and do not imply endorsement.

Public instrumentation excludes the two owner-only slip tests explicitly: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notAnnotation=th.family.slipledger.PrivateFixtureTest`. With the private fixture installed locally, run the full suite without this filter. This keeps missing personal data out of public CI rather than treating assumptions as passing OCR tests.
