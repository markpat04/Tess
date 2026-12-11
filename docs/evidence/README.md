# TESS verification evidence

These artifacts distinguish three things: the supplied website reference, the running native Android implementation, and behavior tests. They are review evidence for a release candidate. They do not establish pixel-identical rendering, measured animation smoothness, physical Samsung S22 acceptance or Play Store approval.

## Evidence map

| Artifact | What it establishes |
| --- | --- |
| [reference/](reference/capture-method.md) | Twenty-one actual screenshots of the unmodified website at390×844 CSS pixels, including four screens in Mist, Periwinkle, Graphite and Midnight plus focused/open states |
| [screens/](screens/) | Raw screenshots produced by the running Kotlin/Compose app using a synthetic ledger, not images substituted for app UI |
| [native-motion.mp4](native-motion.mp4) | Actual emulator interaction recording using Android's real frame clock |
| [screens/manual-evidence/](screens/manual-evidence/) | Manually driven native captures at increased system font scale |
| [apk-validation.json](apk-validation.json) | Signed ARM64 package hash, model/font integrity, certificate, permissions and native alignment |
| [release-smoke.json](release-smoke.json) | Signed x86 release: gallery permission, actual private MAKE OCR, confirmation, Home/Flow/Graph totals and cold restart; no private text or photos |
| [test-results.json](test-results.json) | Sanitized JUnit test names and counts, with no private OCR text or financial records |
| [comparison-method.md](comparison-method.md) | Full-frame RGB diagnostics and interpretation limits |

The native four-theme filenames are `<screen>-<theme>.png`, where screen is `home`, `flow`, `graph` or `settings` and theme is `mist`, `peri`, `graphite` or `midnight`. They map to identically named files under `reference/`. Native `settings-open.png` and `add-card.png` were captured in Midnight; the available reference open/sheet captures are Mist, so they are state evidence rather than matching-theme comparison pairs. Native `card-limits.png` and `budgets.png` correspond to the Mist carousel states. Reference card-limit, budget and Fashion states are independently labeled; their presence alone does not prove native state identity.

## Standard acceptance tests

The normal runner is `androidx.test.runner.AndroidJUnitRunner`:

```shell
cd android-app
bash ./gradlew :app:connectedDebugAndroidTest
cd ..
python tools/verify_instrumentation.py
```

The suite contains20 tests. A local run with the owner's private fixture can execute all20. CI explicitly excludes the two private-fixture cases and executes18; a fresh clone without that exclusion may report fixture assumptions as skipped. Read the recorded counts and underlying XML for a particular run; do not treat a Gradle success message or this suite count as proof that tests executed. The XML verifier fails when no tests ran or failures/errors were reported.

Coverage includes pinned CPU OCR, ambiguous-field review, gallery import, repeat-import prevention, explicit automatic-confirmation gates, integer-satang fee/refund arithmetic, query filters, approval thresholds and policies, encrypted persistence/backups, saved-data migration, entry CRUD, reference navigation, theme persistence and live totals. Tests demonstrate the behaviors they exercise, not every possible slip layout or Android configuration.

## Reproduce website captures

```shell
npx --yes --package @playwright/cli playwright-cli --help
python tools/capture_reference.py
```

The tool serves only the reference locally, uses an isolated headless browser and operates real source controls. It waits for fonts and images, captures the actual viewport and closes its browser/server. [capture.json](reference/capture.json) records source-tree provenance and image hashes. The original website remains unchanged. See its [capture method](reference/capture-method.md) for graph camera and fixed-demo-data limitations.

## Opt-in native motion harness

Motion evidence uses a separate, explicit development runner selected only with `-PtessMotionEvidence=true`. It is not a JUnit test case and is not selected by the standard build configuration. The harness and fixture are under `androidTest` and are excluded from release APKs.

On a dedicated Android emulator, with no other connected target selected, build and install the debug app and opt-in test APK:

```shell
cd android-app
bash ./gradlew -PtessMotionEvidence=true :app:assembleDebug :app:assembleDebugAndroidTest
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-x86_64-debug.apk
adb -s emulator-5554 install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s emulator-5554 shell am instrument -w -r th.family.slipledger.test/th.family.slipledger.MotionEvidenceInstrumentation
adb -s emulator-5554 pull /sdcard/Download/TESS-public-evidence/native-motion.mp4 ../docs/evidence/native-motion.mp4
```

Use the actual serial shown by `adb devices` if different. A debug APK cannot replace a differently signed release installation. Use a dedicated emulator rather than uninstalling an app containing personal data.

For increased-font screenshots, invoke the same runner with `-e largeFont true`; pull its app-external `manual-evidence` directory before uninstalling the app. Rebuild without `-PtessMotionEvidence=true` before returning to normal JUnit acceptance testing.

The harness checks that it is on an emulator, disables gallery scanning, waits for pending work, commits the public synthetic fixture before starting the activity, and checks that the capture ledger contains only that fixture. It records18 seconds, waits for the recorder pipe to reach EOF before restoring any previous ledger, finishes the capture activity, restores ledger/preferences/message and system animation/font-scale settings, and reports cleanup failures. No private slip image, OCR output, backup or account identifier belongs in public capture artifacts.

The video shows actual navigation, wallet fan, theme, sheet, focus and graph interactions. It is not a frame-time benchmark. Recording at a specified resolution/bitrate does not prove60FPS, dropped-frame rate, thermal behavior or identical browser/native easing. Such claims require a separate measured performance trace on the target device.

## Remaining acceptance gates

Exact visual and animation parity remains unverified. Native date/ledger values are live, while the website retains fixed sample text. Graph positions depend on camera and simulation time. Native/browser fonts, antialiasing, shadows and blur can differ. Full-frame comparison must expose those differences and must not mask them as a passing score.

A physical Galaxy S22 still needs release installation, permission, actual-gallery OCR speed, restart, background/battery and daily-use validation. Emulator evidence is labeled separately. No published release candidate is implied by this folder. If `v1.1.0-rc.1` is published, its actual GitHub Release assets and checksums should be linked from the PR only after verifying that publication succeeded.
